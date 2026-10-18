package com.sjtu.outcome.service;

import com.sjtu.outcome.domain.OutcomeType;
import com.sjtu.support.config.UploadProperties;
import com.sjtu.support.exception.BusinessException;
import com.sjtu.support.upload.SafeImagePipeline;
import java.awt.image.BufferedImage;
import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.SecureRandom;
import java.util.HexFormat;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

/**
 * 成果文件存储：图片走 SafeImagePipeline 共享管线重编码为 JPEG；
 * PDF / Word 校验文档结构和主动内容，MP4 校验容器头；流式限量写入私有目录，读取需鉴权。
 */
@Service
public class OutcomeFileStorageService {

    private static final long MAX_IMAGE_BYTES = 10L * 1024 * 1024;
    private static final long MAX_PDF_BYTES = 20L * 1024 * 1024;
    private static final long MAX_VIDEO_BYTES = 100L * 1024 * 1024;
    private static final long MAX_COVER_BYTES = 5L * 1024 * 1024;
    private static final int RESOURCE_IMAGE_MAX_DIMENSION = 2400;
    private static final int COVER_MAX_DIMENSION = 1600;
    private static final float JPEG_QUALITY = 0.88F;

    private final Path outcomeDir;
    private final SafeImagePipeline pipeline;
    private final java.util.concurrent.Semaphore documentSlots = new java.util.concurrent.Semaphore(2);
    private final SecureRandom random = new SecureRandom();

    public OutcomeFileStorageService(UploadProperties uploadProperties, SafeImagePipeline pipeline) {
        Path publicDir = Path.of(uploadProperties.dir()).toAbsolutePath().normalize();
        Path privateDir = Path.of(uploadProperties.privateDir())
            .toAbsolutePath()
            .normalize();
        if (privateDir.startsWith(publicDir)) {
            throw new IllegalStateException("app.upload.private-dir must be outside app.upload.dir");
        }
        this.outcomeDir = privateDir.resolve("outcomes");
        this.pipeline = pipeline;
    }

    public StoredFile storeResource(Long outcomeId, OutcomeType type, MultipartFile file) {
        requireFile(file);
        return switch (type) {
            case IMAGE -> storeImage(
                outcomeId,
                file,
                "resource",
                MAX_IMAGE_BYTES,
                RESOURCE_IMAGE_MAX_DIMENSION
            );
            case ARTICLE -> storeDocument(outcomeId, file);
            case TEXT, LINK -> throw invalidFile();
            case VIDEO -> storeRaw(
                outcomeId,
                file,
                "resource",
                MAX_VIDEO_BYTES,
                "video/mp4",
                "mp4"
            );
        };
    }

    public StoredFile storeCover(Long outcomeId, MultipartFile file) {
        requireFile(file);
        return storeImage(outcomeId, file, "cover", MAX_COVER_BYTES, COVER_MAX_DIMENSION);
    }

    public Resource open(String storageKey) {
        if (storageKey == null || !storageKey.matches("^[0-9]+-[a-f0-9]{32}-(resource|cover)\\.(jpg|pdf|mp4|doc|docx)$")) {
            throw fileNotFound();
        }
        Path target = outcomeDir.resolve(storageKey).normalize();
        if (!target.startsWith(outcomeDir) || !Files.isRegularFile(target)) throw fileNotFound();
        return new FileSystemResource(target);
    }

    public void delete(String storageKey) {
        if (storageKey == null) return;
        try {
            Resource resource = open(storageKey);
            Files.deleteIfExists(resource.getFile().toPath());
        } catch (BusinessException | IOException ignored) {
            // File cleanup must not turn a committed business transaction into an error response.
        }
    }

    private StoredFile storeDocument(Long outcomeId, MultipartFile file) {
        String name = originalName(file, "").toLowerCase(java.util.Locale.ROOT);
        String extension = name.substring(name.lastIndexOf('.') + 1);
        String mediaType = switch (extension) {
            case "pdf" -> "application/pdf";
            case "doc" -> "application/msword";
            case "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
            default -> throw invalidFile();
        };
        return storeRaw(outcomeId, file, "resource", MAX_PDF_BYTES, mediaType, extension);
    }

    // Parse only after the bounded upload is complete. Never execute macros or resolve external URLs.
    private String validateDocument(Path path, String extension) {
        if (!java.util.Set.of("doc", "docx", "pdf").contains(extension)) return null;
        if (!documentSlots.tryAcquire()) throw new BusinessException(HttpStatus.TOO_MANY_REQUESTS,
            "OUTCOME_DOCUMENT_PROCESSING_BUSY", "文档处理繁忙，请稍后重试");
        try {
            if ("pdf".equals(extension)) {
                try (var document = org.apache.pdfbox.Loader.loadPDF(path.toFile())) {
                    if (document.isEncrypted() || document.getNumberOfPages() < 1 || document.getNumberOfPages() > 2000) throw invalidFile();
                    validatePdfObjects(document.getDocumentCatalog().getCOSObject());
                }
                return null;
            }
            if ("doc".equals(extension)) {
                try (var fs = new org.apache.poi.poifs.filesystem.POIFSFileSystem(path.toFile(), true)) {
                    rejectActiveEntries(fs.getRoot(), 0, new int[]{0});
                    if (!fs.getRoot().hasEntry("WordDocument")) throw invalidFile();
                    try (var doc = new org.apache.poi.hwpf.HWPFDocument(fs)) {
                        return boundedText(doc.getRange().text());
                    }
                }
            }
            if ("docx".equals(extension)) {
                // Bound uncompressed data and entry count before invoking the document parser.
                try (var zip = new java.util.zip.ZipFile(path.toFile())) {
                    var entries = zip.entries();
                    var names = new java.util.HashSet<String>();
                    long total = 0;
                    while (entries.hasMoreElements()) {
                        var entry = entries.nextElement();
                        String name = entry.getName();
                        String lower = name.toLowerCase(java.util.Locale.ROOT);
                        if (!names.add(name) || names.size() > 2000 || name.contains("..")
                            || lower.contains("vbaproject") || lower.contains("embeddings/")
                            || lower.contains("activex/")) throw invalidFile();
                        try (var in = zip.getInputStream(entry)) {
                            byte[] buffer = new byte[8192];
                            int read;
                            while ((read = in.read(buffer)) != -1) {
                                total += read;
                                if (total > 50L * 1024 * 1024) throw invalidFile();
                            }
                        }
                    }
                    if (!names.contains("word/document.xml") || !names.contains("[Content_Types].xml")) throw invalidFile();
                }
                try (var in = Files.newInputStream(path);
                     var doc = new org.apache.poi.xwpf.usermodel.XWPFDocument(in);
                     var extractor = new org.apache.poi.xwpf.extractor.XWPFWordExtractor(doc)) {
                    for (var part : doc.getPackage().getParts()) {
                        if (part.getContentType().toLowerCase(java.util.Locale.ROOT).contains("macroenabled")) throw invalidFile();
                        if (part.isRelationshipPart()) continue;
                        for (var relation : part.getRelationships()) {
                            if (relation.getTargetMode() == org.apache.poi.openxml4j.opc.TargetMode.EXTERNAL
                                && (!relation.getRelationshipType().endsWith("/hyperlink") || !safeWebUri(relation.getTargetURI().toString()))) throw invalidFile();
                        }
                    }
                    return boundedText(extractor.getText());
                }
            }
            return null;
        } catch (BusinessException exception) { throw exception; }
        catch (Exception exception) { throw invalidFile(); }
        finally { documentSlots.release(); }
    }

    private void rejectActiveEntries(org.apache.poi.poifs.filesystem.DirectoryEntry dir, int depth, int[] count) {
        if (depth > 20) throw invalidFile();
        for (var entry : dir) {
            if (++count[0] > 2000) throw invalidFile();
            String name = entry.getName().toLowerCase(java.util.Locale.ROOT);
            if (name.contains("vba") || name.contains("macros")) throw invalidFile();
            // Word 97 creates an empty ObjectPool even when the document has no embedded objects.
            if (name.equals("objectpool") && (!entry.isDirectoryEntry()
                    || ((org.apache.poi.poifs.filesystem.DirectoryEntry) entry).getEntryCount() > 0)) throw invalidFile();
            if (entry.isDirectoryEntry()) rejectActiveEntries((org.apache.poi.poifs.filesystem.DirectoryEntry) entry, depth + 1, count);
        }
    }

    private void validatePdfObjects(org.apache.pdfbox.cos.COSBase root) {
        var queue = new java.util.ArrayDeque<org.apache.pdfbox.cos.COSBase>();
        var visited = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<org.apache.pdfbox.cos.COSBase, Boolean>());
        var forbidden = java.util.Set.of("JS", "JavaScript", "Launch", "OpenAction", "AA", "EmbeddedFiles", "EF", "RichMedia", "XFA");
        queue.add(root);
        while (!queue.isEmpty()) {
            var object = queue.remove();
            if (!visited.add(object)) continue;
            if (visited.size() > 100000 || queue.size() > 100000) throw invalidFile();
            if (object instanceof org.apache.pdfbox.cos.COSObject reference) {
                if (reference.getObject() != null) queue.add(reference.getObject());
            } else if (object instanceof org.apache.pdfbox.cos.COSDictionary dictionary) {
                for (var entry : dictionary.entrySet()) {
                    if (forbidden.contains(entry.getKey().getName())) throw invalidFile();
                    if (entry.getValue() != null) queue.add(entry.getValue());
                }
                var uri = dictionary.getDictionaryObject(org.apache.pdfbox.cos.COSName.URI);
                if (uri instanceof org.apache.pdfbox.cos.COSString link && !safeWebUri(link.getString())) throw invalidFile();
                String action = dictionary.getNameAsString(org.apache.pdfbox.cos.COSName.S);
                if (action != null && java.util.Set.of("JavaScript", "Launch", "SubmitForm", "ImportData", "GoToR", "GoToE", "Rendition").contains(action)) throw invalidFile();
            } else if (object instanceof org.apache.pdfbox.cos.COSArray array) {
                for (var item : array) if (item != null) queue.add(item);
            }
        }
    }

    private boolean safeWebUri(String value) {
        try {
            var uri = java.net.URI.create(value);
            return ("https".equalsIgnoreCase(uri.getScheme()) || "http".equalsIgnoreCase(uri.getScheme()))
                && uri.getHost() != null && uri.getUserInfo() == null;
        } catch (IllegalArgumentException exception) { return false; }
    }

    private String boundedText(String text) {
        if (text.length() > 100000) throw invalidFile();
        return text.replace("\r\n", "\n").replace("\r", "\n").replaceAll("[\\p{Cntrl}&&[^\\n\\t]]", "");
    }

    private StoredFile storeImage(
        Long outcomeId,
        MultipartFile file,
        String kind,
        long maxBytes,
        int maxDimension
    ) {
        byte[] bytes = pipeline.readBytes(file, maxBytes, this::invalidFile, () -> tooLarge(maxBytes));
        pipeline.requireImageMagicBytes(bytes, this::invalidFile);
        // 抽样密度统一按资源图目标算，封面在归一化阶段再压到 1600，与历史行为一致。
        BufferedImage source = pipeline.decode(
            bytes,
            RESOURCE_IMAGE_MAX_DIMENSION,
            this::invalidFile,
            this::busy
        );
        BufferedImage normalized = pipeline.normalize(source, maxDimension, false);
        String key = storageKey(outcomeId, kind, "jpg");
        long size = pipeline.writeJpegAtomically(normalized, outcomeDir, key, JPEG_QUALITY, this::storeFailed);
        return new StoredFile(key, originalName(file, "image.jpg"), "image/jpeg", size, null);
    }

    private StoredFile storeRaw(
        Long outcomeId,
        MultipartFile file,
        String kind,
        long maxBytes,
        String mediaType,
        String extension
    ) {
        if (file.getSize() > maxBytes) throw tooLarge(maxBytes);
        Path temporary = null;
        try {
            Files.createDirectories(outcomeDir);
            temporary = Files.createTempFile(outcomeDir, ".outcome-", ".tmp");
            long total;
            try (BufferedInputStream input = new BufferedInputStream(file.getInputStream());
                 OutputStream output = Files.newOutputStream(temporary)) {
                byte[] prefix = input.readNBytes(16);
                validateRawPrefix(prefix, extension);
                output.write(prefix);
                total = prefix.length + copyBounded(
                    input,
                    output,
                    maxBytes - prefix.length,
                    maxBytes
                );
            }
            if (total <= 0) throw invalidFile();
            String documentText = validateDocument(temporary, extension);
            String key = storageKey(outcomeId, kind, extension);
            moveAtomically(temporary, outcomeDir.resolve(key));
            temporary = null;
            return new StoredFile(
                key,
                originalName(file, "outcome." + extension),
                mediaType,
                total,
                documentText
            );
        } catch (BusinessException exception) {
            throw exception;
        } catch (IOException exception) {
            throw storeFailed();
        } finally {
            deleteTemporary(temporary);
        }
    }

    private long copyBounded(
        InputStream input,
        OutputStream output,
        long remaining,
        long maxBytes
    ) throws IOException {
        byte[] buffer = new byte[16 * 1024];
        long total = 0;
        int read;
        while ((read = input.read(buffer)) != -1) {
            total += read;
            if (total > remaining) throw tooLarge(maxBytes);
            output.write(buffer, 0, read);
        }
        return total;
    }

    private void requireFile(MultipartFile file) {
        if (file == null || file.isEmpty()) throw invalidFile();
    }

    private void validateRawPrefix(byte[] prefix, String extension) {
        if ("doc".equals(extension)) {
            byte[] magic = {(byte)0xd0, (byte)0xcf, 0x11, (byte)0xe0, (byte)0xa1, (byte)0xb1, 0x1a, (byte)0xe1};
            if (prefix.length < 8 || !java.util.Arrays.equals(magic, java.util.Arrays.copyOf(prefix, 8))) throw invalidFile();
            return;
        }
        if ("docx".equals(extension)) {
            if (prefix.length < 4 || prefix[0] != 'P' || prefix[1] != 'K' || prefix[2] != 3 || prefix[3] != 4) throw invalidFile();
            return;
        }
        if ("pdf".equals(extension)) {
            boolean pdf = prefix.length >= 5
                && prefix[0] == '%' && prefix[1] == 'P' && prefix[2] == 'D'
                && prefix[3] == 'F' && prefix[4] == '-';
            if (!pdf) throw invalidFile();
            return;
        }
        boolean mp4 = prefix.length >= 12
            && prefix[4] == 'f' && prefix[5] == 't' && prefix[6] == 'y' && prefix[7] == 'p';
        long boxSize = prefix.length < 4 ? 0 : ((prefix[0] & 0xFFL) << 24)
            | ((prefix[1] & 0xFFL) << 16)
            | ((prefix[2] & 0xFFL) << 8)
            | (prefix[3] & 0xFFL);
        if (!mp4 || (boxSize != 0 && boxSize < 8)) throw invalidFile();
    }

    private void moveAtomically(Path temporary, Path target) throws IOException {
        try {
            Files.move(temporary, target, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException exception) {
            Files.move(temporary, target);
        }
    }

    private void deleteTemporary(Path temporary) {
        if (temporary == null) return;
        try {
            Files.deleteIfExists(temporary);
        } catch (IOException ignored) {
        }
    }

    private String storageKey(Long outcomeId, String kind, String extension) {
        byte[] bytes = new byte[16];
        random.nextBytes(bytes);
        return outcomeId + "-" + HexFormat.of().formatHex(bytes) + "-" + kind + "." + extension;
    }

    private String originalName(MultipartFile file, String fallback) {
        String name = file.getOriginalFilename();
        if (name == null) return fallback;
        name = name.replace('\\', '/');
        int slash = name.lastIndexOf('/');
        if (slash >= 0) name = name.substring(slash + 1);
        name = name.replaceAll("[\\p{Cntrl}]", "").trim();
        if (name.isBlank()) return fallback;
        return name.length() > 180 ? name.substring(0, 180) : name;
    }

    private BusinessException invalidFile() {
        return new BusinessException(
            HttpStatus.BAD_REQUEST,
            "INVALID_OUTCOME_FILE",
            "成果文件无效或与所选类型不匹配"
        );
    }

    private BusinessException tooLarge(long maxBytes) {
        return new BusinessException(
            HttpStatus.BAD_REQUEST,
            "OUTCOME_FILE_TOO_LARGE",
            "成果文件超过大小限制（最大 " + (maxBytes / 1024 / 1024) + "MB）"
        );
    }

    private BusinessException busy() {
        return new BusinessException(
            HttpStatus.TOO_MANY_REQUESTS,
            "OUTCOME_IMAGE_PROCESSING_BUSY",
            "图片处理繁忙，请稍后重试"
        );
    }

    private BusinessException storeFailed() {
        return new BusinessException(
            HttpStatus.INTERNAL_SERVER_ERROR,
            "OUTCOME_FILE_STORE_FAILED",
            "成果文件保存失败，请稍后重试"
        );
    }

    private BusinessException fileNotFound() {
        return new BusinessException(HttpStatus.NOT_FOUND, "OUTCOME_FILE_NOT_FOUND", "成果文件不存在");
    }

    public record StoredFile(String storageKey, String originalName, String mediaType, long size, String documentText) {
    }
}

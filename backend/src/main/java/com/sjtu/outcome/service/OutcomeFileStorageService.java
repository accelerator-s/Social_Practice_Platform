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
 * PDF / MP4 走流式限量拷贝并校验文件头魔数，存储在公开目录之外，读取需鉴权。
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
            case ARTICLE -> storeRaw(
                outcomeId,
                file,
                "resource",
                MAX_PDF_BYTES,
                "application/pdf",
                "pdf"
            );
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
        if (storageKey == null || !storageKey.matches("^[0-9]+-[a-f0-9]{32}-(resource|cover)\\.(jpg|pdf|mp4)$")) {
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
        return new StoredFile(key, originalName(file, "image.jpg"), "image/jpeg", size);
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
            String key = storageKey(outcomeId, kind, extension);
            moveAtomically(temporary, outcomeDir.resolve(key));
            temporary = null;
            return new StoredFile(
                key,
                originalName(file, "outcome." + extension),
                mediaType,
                total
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

    public record StoredFile(String storageKey, String originalName, String mediaType, long size) {
    }
}

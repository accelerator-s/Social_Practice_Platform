package com.sjtu.outcome.service;

import com.sjtu.outcome.domain.OutcomeType;
import com.sjtu.support.config.UploadProperties;
import com.sjtu.support.exception.BusinessException;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.BufferedInputStream;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.SecureRandom;
import java.util.HexFormat;
import java.util.Iterator;
import java.util.concurrent.Semaphore;
import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageReadParam;
import javax.imageio.ImageReader;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.MemoryCacheImageInputStream;
import javax.imageio.stream.MemoryCacheImageOutputStream;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class OutcomeFileStorageService {

    private static final long MAX_IMAGE_BYTES = 10L * 1024 * 1024;
    private static final long MAX_PDF_BYTES = 20L * 1024 * 1024;
    private static final long MAX_VIDEO_BYTES = 100L * 1024 * 1024;
    private static final long MAX_COVER_BYTES = 5L * 1024 * 1024;
    private static final int MAX_SOURCE_DIMENSION = 4096;
    private static final long MAX_SOURCE_PIXELS = 4096L * 4096L;
    private static final int RESOURCE_IMAGE_MAX_DIMENSION = 2400;
    private static final int COVER_MAX_DIMENSION = 1600;
    private static final int MAX_CONCURRENT_DECODES = 2;
    private static final float JPEG_QUALITY = 0.88F;

    private final Path outcomeDir;
    private final SecureRandom random = new SecureRandom();
    private final Semaphore decodeSlots = new Semaphore(MAX_CONCURRENT_DECODES, true);

    public OutcomeFileStorageService(UploadProperties uploadProperties) {
        Path publicDir = Path.of(uploadProperties.dir()).toAbsolutePath().normalize();
        Path privateDir = Path.of(uploadProperties.privateDir())
            .toAbsolutePath()
            .normalize();
        if (privateDir.startsWith(publicDir)) {
            throw new IllegalStateException("app.upload.private-dir must be outside app.upload.dir");
        }
        this.outcomeDir = privateDir.resolve("outcomes");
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
        byte[] bytes = readBytes(file, maxBytes);
        requireImageMagicBytes(bytes);
        BufferedImage source = decodeSafely(bytes);
        BufferedImage normalized = normalize(source, maxDimension);
        String key = storageKey(outcomeId, kind, "jpg");
        long size = writeJpegAtomically(normalized, key);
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

    private byte[] readBytes(MultipartFile file, long maxBytes) {
        if (file.getSize() > maxBytes) throw tooLarge(maxBytes);
        try {
            byte[] bytes = file.getBytes();
            if (bytes.length == 0) throw invalidFile();
            if (bytes.length > maxBytes) throw tooLarge(maxBytes);
            return bytes;
        } catch (BusinessException exception) {
            throw exception;
        } catch (IOException exception) {
            throw invalidFile();
        }
    }

    private void requireFile(MultipartFile file) {
        if (file == null || file.isEmpty()) throw invalidFile();
    }

    private void requireImageMagicBytes(byte[] bytes) {
        boolean png = bytes.length > 8
            && (bytes[0] & 0xFF) == 0x89 && bytes[1] == 'P' && bytes[2] == 'N' && bytes[3] == 'G';
        boolean jpeg = bytes.length > 3
            && (bytes[0] & 0xFF) == 0xFF && (bytes[1] & 0xFF) == 0xD8 && (bytes[2] & 0xFF) == 0xFF;
        if (!png && !jpeg) throw invalidFile();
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

    private BufferedImage decodeSafely(byte[] bytes) {
        if (!decodeSlots.tryAcquire()) {
            throw new BusinessException(
                HttpStatus.TOO_MANY_REQUESTS,
                "OUTCOME_IMAGE_PROCESSING_BUSY",
                "图片处理繁忙，请稍后重试"
            );
        }
        try {
            return decodeSubsampled(bytes);
        } finally {
            decodeSlots.release();
        }
    }

    private BufferedImage decodeSubsampled(byte[] bytes) {
        try (MemoryCacheImageInputStream input = new MemoryCacheImageInputStream(
            new ByteArrayInputStream(bytes)
        )) {
            Iterator<ImageReader> readers = ImageIO.getImageReaders(input);
            if (!readers.hasNext()) throw invalidFile();
            ImageReader reader = readers.next();
            try {
                reader.setInput(input, true, true);
                int width = reader.getWidth(0);
                int height = reader.getHeight(0);
                if (width <= 0 || height <= 0
                    || width > MAX_SOURCE_DIMENSION || height > MAX_SOURCE_DIMENSION
                    || (long) width * height > MAX_SOURCE_PIXELS) {
                    throw invalidFile();
                }
                int sample = Math.max(
                    1,
                    (Math.max(width, height) + RESOURCE_IMAGE_MAX_DIMENSION - 1)
                        / RESOURCE_IMAGE_MAX_DIMENSION
                );
                ImageReadParam params = reader.getDefaultReadParam();
                params.setSourceSubsampling(sample, sample, 0, 0);
                BufferedImage image = reader.read(0, params);
                if (image == null) throw invalidFile();
                return image;
            } finally {
                reader.dispose();
            }
        } catch (BusinessException exception) {
            throw exception;
        } catch (IOException | RuntimeException exception) {
            throw invalidFile();
        }
    }

    private BufferedImage normalize(BufferedImage source, int maxDimension) {
        int width = source.getWidth();
        int height = source.getHeight();
        int max = Math.max(width, height);
        double scale = max > maxDimension ? (double) maxDimension / max : 1.0;
        int targetWidth = Math.max(1, (int) Math.round(width * scale));
        int targetHeight = Math.max(1, (int) Math.round(height * scale));
        BufferedImage target = new BufferedImage(targetWidth, targetHeight, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = target.createGraphics();
        try {
            graphics.setColor(Color.WHITE);
            graphics.fillRect(0, 0, targetWidth, targetHeight);
            graphics.setRenderingHint(
                RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_BILINEAR
            );
            graphics.drawImage(source, 0, 0, targetWidth, targetHeight, null);
        } finally {
            graphics.dispose();
        }
        return target;
    }

    private long writeJpegAtomically(BufferedImage image, String key) {
        Path temporary = null;
        try {
            Files.createDirectories(outcomeDir);
            temporary = Files.createTempFile(outcomeDir, ".outcome-image-", ".tmp");
            try (OutputStream output = Files.newOutputStream(temporary)) {
                writeJpeg(image, output);
            }
            long size = Files.size(temporary);
            moveAtomically(temporary, outcomeDir.resolve(key));
            temporary = null;
            return size;
        } catch (IOException exception) {
            throw storeFailed();
        } finally {
            deleteTemporary(temporary);
        }
    }

    private void writeJpeg(BufferedImage image, OutputStream output) throws IOException {
        Iterator<ImageWriter> writers = ImageIO.getImageWritersByFormatName("jpeg");
        if (!writers.hasNext()) throw new IOException("JPEG writer unavailable");
        ImageWriter writer = writers.next();
        try (MemoryCacheImageOutputStream imageOutput = new MemoryCacheImageOutputStream(output)) {
            writer.setOutput(imageOutput);
            ImageWriteParam params = writer.getDefaultWriteParam();
            if (params.canWriteCompressed()) {
                params.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
                params.setCompressionQuality(JPEG_QUALITY);
            }
            writer.write(null, new IIOImage(image, null, null), params);
            imageOutput.flush();
        } finally {
            writer.dispose();
        }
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

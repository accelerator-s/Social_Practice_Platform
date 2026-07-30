package com.sjtu.project.service;

import com.sjtu.support.config.UploadProperties;
import com.sjtu.support.exception.BusinessException;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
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
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

/**
 * 项目封面只按文件字节识别，原始文件名、扩展名和 Content-Type 均不可信。
 * 合法图片会被限尺寸解码、缩放并重编码为 JPEG，原始文件不会落盘。
 */
@Service
public class ProjectCoverStorageService {

    private static final long MAX_SIZE_BYTES = 5L * 1024 * 1024;
    private static final int MAX_SOURCE_DIMENSION = 4096;
    private static final long MAX_SOURCE_PIXELS = 4096L * 4096L;
    private static final int TARGET_MAX_DIMENSION = 1600;
    private static final int MAX_CONCURRENT_DECODES = 2;
    private static final float JPEG_QUALITY = 0.85F;
    private static final String PUBLIC_PREFIX = "/uploads/project-covers/";

    private final Path coverDir;
    private final SecureRandom random = new SecureRandom();
    private final Semaphore decodeSlots = new Semaphore(MAX_CONCURRENT_DECODES, true);

    public ProjectCoverStorageService(UploadProperties uploadProperties) {
        this.coverDir = Path.of(uploadProperties.dir())
            .toAbsolutePath()
            .normalize()
            .resolve("project-covers");
    }

    public String store(Long projectId, MultipartFile file) {
        byte[] bytes = readBytes(file);
        requireImageMagicBytes(bytes);
        BufferedImage source = decodeSafely(bytes);
        BufferedImage normalized = normalize(source);
        String fileName = projectId + "-" + randomHex() + ".jpg";
        writeAtomically(normalized, fileName);
        return PUBLIC_PREFIX + fileName;
    }

    public void delete(String coverUrl) {
        if (coverUrl == null || !coverUrl.startsWith(PUBLIC_PREFIX)) return;
        String fileName = coverUrl.substring(PUBLIC_PREFIX.length());
        if (fileName.isBlank() || fileName.contains("/") || fileName.contains("\\")) return;
        Path target = coverDir.resolve(fileName).normalize();
        if (!target.startsWith(coverDir)) return;
        try {
            Files.deleteIfExists(target);
        } catch (IOException ignored) {
            // 文件清理失败不破坏项目保存事务，后续可由孤儿文件清理任务处理。
        }
    }

    private byte[] readBytes(MultipartFile file) {
        if (file == null || file.isEmpty()) throw invalidCover();
        if (file.getSize() > MAX_SIZE_BYTES) {
            throw new BusinessException(
                HttpStatus.BAD_REQUEST,
                "PROJECT_COVER_TOO_LARGE",
                "项目封面不能超过 5MB"
            );
        }
        try {
            return file.getBytes();
        } catch (IOException exception) {
            throw invalidCover();
        }
    }

    private void requireImageMagicBytes(byte[] bytes) {
        boolean png = bytes.length > 8
            && (bytes[0] & 0xFF) == 0x89 && bytes[1] == 'P' && bytes[2] == 'N' && bytes[3] == 'G';
        boolean jpeg = bytes.length > 3
            && (bytes[0] & 0xFF) == 0xFF && (bytes[1] & 0xFF) == 0xD8 && (bytes[2] & 0xFF) == 0xFF;
        if (!png && !jpeg) throw invalidCover();
    }

    private BufferedImage decodeSafely(byte[] bytes) {
        if (!decodeSlots.tryAcquire()) {
            throw new BusinessException(
                HttpStatus.TOO_MANY_REQUESTS,
                "PROJECT_COVER_PROCESSING_BUSY",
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
            if (!readers.hasNext()) throw invalidCover();
            ImageReader reader = readers.next();
            try {
                reader.setInput(input, true, true);
                int width = reader.getWidth(0);
                int height = reader.getHeight(0);
                if (width <= 0 || height <= 0
                    || width > MAX_SOURCE_DIMENSION || height > MAX_SOURCE_DIMENSION
                    || (long) width * height > MAX_SOURCE_PIXELS) {
                    throw invalidCover();
                }
                int sample = Math.max(
                    1,
                    (Math.max(width, height) + TARGET_MAX_DIMENSION - 1) / TARGET_MAX_DIMENSION
                );
                ImageReadParam params = reader.getDefaultReadParam();
                params.setSourceSubsampling(sample, sample, 0, 0);
                BufferedImage image = reader.read(0, params);
                if (image == null) throw invalidCover();
                return image;
            } finally {
                reader.dispose();
            }
        } catch (IOException | RuntimeException exception) {
            if (exception instanceof BusinessException businessException) {
                throw businessException;
            }
            throw invalidCover();
        }
    }

    private BufferedImage normalize(BufferedImage source) {
        int width = source.getWidth();
        int height = source.getHeight();
        int max = Math.max(width, height);
        double scale = max > TARGET_MAX_DIMENSION ? (double) TARGET_MAX_DIMENSION / max : 1.0;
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

    private void writeAtomically(BufferedImage image, String fileName) {
        Path temporary = null;
        try {
            Files.createDirectories(coverDir);
            temporary = Files.createTempFile(coverDir, ".cover-", ".tmp");
            try (OutputStream output = Files.newOutputStream(temporary)) {
                writeJpeg(image, output);
            }
            Path target = coverDir.resolve(fileName);
            try {
                Files.move(temporary, target, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException exception) {
                Files.move(temporary, target);
            }
        } catch (IOException exception) {
            throw new BusinessException(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "PROJECT_COVER_STORE_FAILED",
                "项目封面保存失败，请稍后重试"
            );
        } finally {
            if (temporary != null) {
                try {
                    Files.deleteIfExists(temporary);
                } catch (IOException ignored) {
                    // 临时文件清理由后续磁盘巡检兜底。
                }
            }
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

    private String randomHex() {
        byte[] buffer = new byte[16];
        random.nextBytes(buffer);
        return HexFormat.of().formatHex(buffer);
    }

    private BusinessException invalidCover() {
        return new BusinessException(
            HttpStatus.BAD_REQUEST,
            "INVALID_PROJECT_COVER",
            "项目封面无效，仅支持 PNG 或 JPEG 图片"
        );
    }
}

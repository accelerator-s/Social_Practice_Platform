package com.sjtu.support.upload;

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
import java.util.Iterator;
import java.util.concurrent.Semaphore;
import java.util.function.Supplier;
import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageReadParam;
import javax.imageio.ImageReader;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.MemoryCacheImageInputStream;
import javax.imageio.stream.MemoryCacheImageOutputStream;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

/**
 * 图片上传的共享安全管线。所有图片类上传只认字节内容，不信任文件名、扩展名与 Content-Type。
 * 链路：限量读取 → 魔数校验（仅 PNG/JPEG）→ 只读头部限尺寸、按需抽样解码（防解压炸弹）
 * → 重绘归一化（剥离 EXIF 与嵌入内容）→ 临时文件写入后原子改名落盘。
 * 各接口的错误码、文案与限额由调用方以 Supplier 注入，保持对外契约不变。
 */
@Component
public class SafeImagePipeline {

    private static final int MAX_SOURCE_DIMENSION = 4096;
    private static final long MAX_SOURCE_PIXELS = 4096L * 4096L;
    private static final int MAX_CONCURRENT_DECODES = 2;

    // 全局解码并发上限：解码是唯一可能放大内存的环节，跨接口共享一个闸门。
    private static final Semaphore DECODE_SLOTS = new Semaphore(MAX_CONCURRENT_DECODES, true);

    public byte[] readBytes(
        MultipartFile file,
        long maxBytes,
        Supplier<BusinessException> invalid,
        Supplier<BusinessException> tooLarge
    ) {
        if (file == null || file.isEmpty()) throw invalid.get();
        if (file.getSize() > maxBytes) throw tooLarge.get();
        try {
            byte[] bytes = file.getBytes();
            if (bytes.length == 0) throw invalid.get();
            if (bytes.length > maxBytes) throw tooLarge.get();
            return bytes;
        } catch (IOException exception) {
            throw invalid.get();
        }
    }

    public void requireImageMagicBytes(byte[] bytes, Supplier<BusinessException> invalid) {
        boolean png = bytes.length > 8
            && (bytes[0] & 0xFF) == 0x89 && bytes[1] == 'P' && bytes[2] == 'N' && bytes[3] == 'G';
        boolean jpeg = bytes.length > 3
            && (bytes[0] & 0xFF) == 0xFF && (bytes[1] & 0xFF) == 0xD8 && (bytes[2] & 0xFF) == 0xFF;
        if (!png && !jpeg) throw invalid.get();
    }

    /**
     * 限并发解码。先读头校验源尺寸，再让 ImageReader 直接输出抽样后的像素，
     * 避免在内存中构造完整原图；subsampleTarget 决定抽样密度，与最终归一化尺寸可以不同。
     */
    public BufferedImage decode(
        byte[] bytes,
        int subsampleTarget,
        Supplier<BusinessException> invalid,
        Supplier<BusinessException> busy
    ) {
        if (!DECODE_SLOTS.tryAcquire()) throw busy.get();
        try {
            return decodeSubsampled(bytes, subsampleTarget, invalid);
        } finally {
            DECODE_SLOTS.release();
        }
    }

    private BufferedImage decodeSubsampled(
        byte[] bytes,
        int subsampleTarget,
        Supplier<BusinessException> invalid
    ) {
        try (MemoryCacheImageInputStream input = new MemoryCacheImageInputStream(
            new ByteArrayInputStream(bytes)
        )) {
            Iterator<ImageReader> readers = ImageIO.getImageReaders(input);
            if (!readers.hasNext()) throw invalid.get();
            ImageReader reader = readers.next();
            try {
                reader.setInput(input, true, true);
                int width = reader.getWidth(0);
                int height = reader.getHeight(0);
                if (width <= 0 || height <= 0
                    || width > MAX_SOURCE_DIMENSION || height > MAX_SOURCE_DIMENSION
                    || (long) width * height > MAX_SOURCE_PIXELS) {
                    throw invalid.get();
                }
                int sample = Math.max(
                    1,
                    (Math.max(width, height) + subsampleTarget - 1) / subsampleTarget
                );
                ImageReadParam params = reader.getDefaultReadParam();
                params.setSourceSubsampling(sample, sample, 0, 0);
                BufferedImage image = reader.read(0, params);
                if (image == null) throw invalid.get();
                return image;
            } finally {
                reader.dispose();
            }
        } catch (BusinessException exception) {
            throw exception;
        } catch (IOException | RuntimeException exception) {
            throw invalid.get();
        }
    }

    /** 重绘归一化：限制最长边并剥离元数据；preserveAlpha 供 PNG 输出（头像）保留透明通道。 */
    public BufferedImage normalize(BufferedImage source, int maxDimension, boolean preserveAlpha) {
        int width = source.getWidth();
        int height = source.getHeight();
        int max = Math.max(width, height);
        double scale = max > maxDimension ? (double) maxDimension / max : 1.0;
        int targetWidth = Math.max(1, (int) Math.round(width * scale));
        int targetHeight = Math.max(1, (int) Math.round(height * scale));
        int type = preserveAlpha ? BufferedImage.TYPE_INT_ARGB : BufferedImage.TYPE_INT_RGB;
        BufferedImage target = new BufferedImage(targetWidth, targetHeight, type);
        Graphics2D graphics = target.createGraphics();
        try {
            if (!preserveAlpha) {
                graphics.setColor(Color.WHITE);
                graphics.fillRect(0, 0, targetWidth, targetHeight);
            }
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

    /** 重编码为 JPEG 并原子落盘，返回文件字节数。 */
    public long writeJpegAtomically(
        BufferedImage image,
        Path dir,
        String fileName,
        float quality,
        Supplier<BusinessException> storeFailed
    ) {
        return writeAtomically(dir, fileName, storeFailed, output -> writeJpeg(image, output, quality));
    }

    /** 重编码为 PNG 并原子落盘。 */
    public void writePngAtomically(
        BufferedImage image,
        Path dir,
        String fileName,
        Supplier<BusinessException> storeFailed
    ) {
        writeAtomically(dir, fileName, storeFailed, output -> {
            if (!ImageIO.write(image, "png", output)) throw new IOException("PNG writer unavailable");
        });
    }

    private long writeAtomically(
        Path dir,
        String fileName,
        Supplier<BusinessException> storeFailed,
        ImageOutput writer
    ) {
        Path temporary = null;
        try {
            Files.createDirectories(dir);
            temporary = Files.createTempFile(dir, ".upload-", ".tmp");
            try (OutputStream output = Files.newOutputStream(temporary)) {
                writer.write(output);
            }
            long size = Files.size(temporary);
            Path target = dir.resolve(fileName);
            try {
                Files.move(temporary, target, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException exception) {
                Files.move(temporary, target);
            }
            temporary = null;
            return size;
        } catch (IOException exception) {
            throw storeFailed.get();
        } finally {
            if (temporary != null) {
                try {
                    Files.deleteIfExists(temporary);
                } catch (IOException ignored) {
                    // 清理失败的临时文件留待后续磁盘巡检处理。
                }
            }
        }
    }

    private void writeJpeg(BufferedImage image, OutputStream output, float quality) throws IOException {
        Iterator<ImageWriter> writers = ImageIO.getImageWritersByFormatName("jpeg");
        if (!writers.hasNext()) throw new IOException("JPEG writer unavailable");
        ImageWriter writer = writers.next();
        try (MemoryCacheImageOutputStream imageOutput = new MemoryCacheImageOutputStream(output)) {
            writer.setOutput(imageOutput);
            ImageWriteParam params = writer.getDefaultWriteParam();
            if (params.canWriteCompressed()) {
                params.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
                params.setCompressionQuality(quality);
            }
            writer.write(null, new IIOImage(image, null, null), params);
            imageOutput.flush();
        } finally {
            writer.dispose();
        }
    }

    @FunctionalInterface
    private interface ImageOutput {
        void write(OutputStream output) throws IOException;
    }
}

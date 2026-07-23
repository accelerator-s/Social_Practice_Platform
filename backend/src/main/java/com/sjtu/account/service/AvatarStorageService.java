package com.sjtu.account.service;

import com.sjtu.support.config.UploadProperties;
import com.sjtu.support.exception.BusinessException;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.SecureRandom;
import java.util.HexFormat;
import java.util.Iterator;
import java.util.concurrent.Semaphore;
import javax.imageio.ImageIO;
import javax.imageio.ImageReadParam;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

/**
 * 头像存储：不信任客户端的文件名、Content-Type 与扩展名，只认字节内容。
 * 校验链：大小 → 魔数（仅 PNG/JPEG）→ 只读头部取尺寸（防解压炸弹）→ 完整解码（拒 polyglot）
 * → 缩放并重编码为 PNG 落盘（天然剥离 EXIF 与嵌入内容）。
 * 磁盘上永远只存在服务端自己生成的 PNG，文件名随机不可枚举。
 */
@Service
public class AvatarStorageService {

    private static final long MAX_SIZE_BYTES = 2L * 1024 * 1024;
    private static final int MAX_SOURCE_DIMENSION = 4096;
    private static final long MAX_SOURCE_PIXELS = 4096L * 4096L;
    private static final int TARGET_MAX_DIMENSION = 512;
    private static final int MAX_CONCURRENT_DECODES = 2;
    private static final String PUBLIC_PREFIX = "/uploads/avatars/";

    private final Path avatarDir;
    private final SecureRandom random = new SecureRandom();
    private final Semaphore decodeSlots = new Semaphore(MAX_CONCURRENT_DECODES, true);

    public AvatarStorageService(UploadProperties uploadProperties) {
        this.avatarDir = Path.of(uploadProperties.dir())
            .toAbsolutePath()
            .normalize()
            .resolve("avatars");
    }

    /** 校验并落盘，返回公开访问路径（/uploads/avatars/{userId}-{随机串}.png）。 */
    public String store(Long userId, MultipartFile file) {
        byte[] bytes = readBytes(file);
        requireImageMagicBytes(bytes);
        BufferedImage image = decodeSafely(bytes);
        BufferedImage normalized = downscale(image);

        String fileName = userId + "-" + randomHex() + ".png";
        try {
            Files.createDirectories(avatarDir);
            try (OutputStream out = Files.newOutputStream(avatarDir.resolve(fileName))) {
                ImageIO.write(normalized, "png", out);
            }
        } catch (IOException e) {
            throw new BusinessException(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "AVATAR_STORE_FAILED",
                "\u5934\u50cf\u4fdd\u5b58\u5931\u8d25\uff0c\u8bf7\u7a0d\u540e\u91cd\u8bd5"
            );
        }
        return PUBLIC_PREFIX + fileName;
    }

    /** 删除旧头像文件；解析出的路径必须落在 avatars 目录内，防目录穿越。 */
    public void delete(String avatarUrl) {
        if (avatarUrl == null || !avatarUrl.startsWith(PUBLIC_PREFIX)) return;
        Path target = avatarDir.resolve(avatarUrl.substring(PUBLIC_PREFIX.length())).normalize();
        if (!target.startsWith(avatarDir)) return;
        try {
            Files.deleteIfExists(target);
        } catch (IOException ignored) {
            // 旧文件删不掉不影响主流程，留给下次替换或人工清理。
        }
    }

    private byte[] readBytes(MultipartFile file) {
        if (file == null || file.isEmpty()) throw invalidAvatar();
        if (file.getSize() > MAX_SIZE_BYTES) {
            throw new BusinessException(
                HttpStatus.BAD_REQUEST,
                "AVATAR_TOO_LARGE",
                "\u5934\u50cf\u6587\u4ef6\u4e0d\u80fd\u8d85\u8fc7 2MB"
            );
        }
        try {
            return file.getBytes();
        } catch (IOException e) {
            throw invalidAvatar();
        }
    }

    private void requireImageMagicBytes(byte[] bytes) {
        boolean png = bytes.length > 8
            && (bytes[0] & 0xFF) == 0x89 && bytes[1] == 'P' && bytes[2] == 'N' && bytes[3] == 'G';
        boolean jpeg = bytes.length > 3
            && (bytes[0] & 0xFF) == 0xFF && (bytes[1] & 0xFF) == 0xD8 && (bytes[2] & 0xFF) == 0xFF;
        if (!png && !jpeg) throw invalidAvatar();
    }

    // 先读头校验尺寸，再让 ImageReader 直接输出缩小后的像素，避免构造完整原图。
    private BufferedImage decodeSafely(byte[] bytes) {
        if (!decodeSlots.tryAcquire()) {
            throw new BusinessException(
                HttpStatus.TOO_MANY_REQUESTS,
                "AVATAR_PROCESSING_BUSY",
                "头像处理繁忙，请稍后重试"
            );
        }
        try {
            return decodeSubsampled(bytes);
        } finally {
            decodeSlots.release();
        }
    }

    private BufferedImage decodeSubsampled(byte[] bytes) {
        try (ImageInputStream in = ImageIO.createImageInputStream(new ByteArrayInputStream(bytes))) {
            Iterator<ImageReader> readers = ImageIO.getImageReaders(in);
            if (!readers.hasNext()) throw invalidAvatar();
            ImageReader reader = readers.next();
            try {
                reader.setInput(in, true, true);
                int width = reader.getWidth(0);
                int height = reader.getHeight(0);
                if (width <= 0 || height <= 0
                    || width > MAX_SOURCE_DIMENSION || height > MAX_SOURCE_DIMENSION
                    || (long) width * height > MAX_SOURCE_PIXELS) {
                    throw invalidAvatar();
                }
                int sample = Math.max(1, (Math.max(width, height) + TARGET_MAX_DIMENSION - 1)
                    / TARGET_MAX_DIMENSION);
                ImageReadParam params = reader.getDefaultReadParam();
                params.setSourceSubsampling(sample, sample, 0, 0);
                BufferedImage image = reader.read(0, params);
                if (image == null) throw invalidAvatar();
                return image;
            } finally {
                reader.dispose();
            }
        } catch (IOException e) {
            throw invalidAvatar();
        }
    }

    private BufferedImage downscale(BufferedImage source) {
        int width = source.getWidth();
        int height = source.getHeight();
        int max = Math.max(width, height);
        double scale = max > TARGET_MAX_DIMENSION ? (double) TARGET_MAX_DIMENSION / max : 1.0;
        int targetWidth = Math.max(1, (int) Math.round(width * scale));
        int targetHeight = Math.max(1, (int) Math.round(height * scale));

        BufferedImage target = new BufferedImage(targetWidth, targetHeight, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = target.createGraphics();
        try {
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

    private String randomHex() {
        byte[] buffer = new byte[16];
        random.nextBytes(buffer);
        return HexFormat.of().formatHex(buffer);
    }

    private BusinessException invalidAvatar() {
        return new BusinessException(
            HttpStatus.BAD_REQUEST,
            "INVALID_AVATAR",
            "\u5934\u50cf\u6587\u4ef6\u65e0\u6548\uff0c\u4ec5\u652f\u6301 PNG \u6216 JPEG \u56fe\u7247"
        );
    }
}

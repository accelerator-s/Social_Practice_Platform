package com.sjtu.project.service;

import com.sjtu.support.config.UploadProperties;
import com.sjtu.support.exception.BusinessException;
import com.sjtu.support.upload.SafeImagePipeline;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.SecureRandom;
import java.util.HexFormat;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

/**
 * 管理员上传的地点展示图：与项目封面同一条 SafeImagePipeline 管线，
 * 但目录前缀与错误码独立，避免混淆封面语义。
 */
@Service
public class LocationImageStorageService {

    private static final long MAX_SIZE_BYTES = 5L * 1024 * 1024;
    private static final int TARGET_MAX_DIMENSION = 1600;
    private static final float JPEG_QUALITY = 0.85F;
    private static final String PUBLIC_PREFIX = "/uploads/location-images/";

    private final Path imageDir;
    private final SafeImagePipeline pipeline;
    private final SecureRandom random = new SecureRandom();

    public LocationImageStorageService(UploadProperties uploadProperties, SafeImagePipeline pipeline) {
        this.imageDir = Path.of(uploadProperties.dir())
            .toAbsolutePath()
            .normalize()
            .resolve("location-images");
        this.pipeline = pipeline;
    }

    public String store(Long projectId, int seq, MultipartFile file) {
        byte[] bytes = pipeline.readBytes(file, MAX_SIZE_BYTES, this::invalidImage, this::tooLarge);
        pipeline.requireImageMagicBytes(bytes, this::invalidImage);
        BufferedImage source = pipeline.decode(bytes, TARGET_MAX_DIMENSION, this::invalidImage, this::busy);
        BufferedImage normalized = pipeline.normalize(source, TARGET_MAX_DIMENSION, false);
        String fileName = projectId + "-" + seq + "-" + randomHex() + ".jpg";
        pipeline.writeJpegAtomically(normalized, imageDir, fileName, JPEG_QUALITY, this::storeFailed);
        return PUBLIC_PREFIX + fileName;
    }

    // 只清理本目录的上传文件；挑选的项目图 src 不匹配前缀会被跳过。
    public void delete(String imageUrl) {
        if (imageUrl == null || !imageUrl.startsWith(PUBLIC_PREFIX)) return;
        String fileName = imageUrl.substring(PUBLIC_PREFIX.length());
        if (fileName.isBlank() || fileName.contains("/") || fileName.contains("\\")) return;
        Path target = imageDir.resolve(fileName).normalize();
        if (!target.startsWith(imageDir)) return;
        try {
            Files.deleteIfExists(target);
        } catch (IOException ignored) {
            // 清理失败不影响配置保存，残留文件由孤儿文件清理任务处理。
        }
    }

    private String randomHex() {
        byte[] buffer = new byte[16];
        random.nextBytes(buffer);
        return HexFormat.of().formatHex(buffer);
    }

    private BusinessException invalidImage() {
        return new BusinessException(
            HttpStatus.BAD_REQUEST,
            "INVALID_LOCATION_IMAGE",
            "地点图片无效，仅支持 PNG 或 JPEG 图片"
        );
    }

    private BusinessException tooLarge() {
        return new BusinessException(
            HttpStatus.BAD_REQUEST,
            "LOCATION_IMAGE_TOO_LARGE",
            "地点图片不能超过 5MB"
        );
    }

    private BusinessException busy() {
        return new BusinessException(
            HttpStatus.TOO_MANY_REQUESTS,
            "LOCATION_IMAGE_PROCESSING_BUSY",
            "图片处理繁忙，请稍后重试"
        );
    }

    private BusinessException storeFailed() {
        return new BusinessException(
            HttpStatus.INTERNAL_SERVER_ERROR,
            "LOCATION_IMAGE_STORE_FAILED",
            "地点图片保存失败，请稍后重试"
        );
    }
}

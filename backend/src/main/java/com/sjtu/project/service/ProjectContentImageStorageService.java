package com.sjtu.project.service;

import com.sjtu.support.config.UploadProperties;
import com.sjtu.support.exception.BusinessException;
import com.sjtu.support.upload.SafeImagePipeline;
import java.awt.image.BufferedImage;
import java.nio.file.Path;
import java.security.SecureRandom;
import java.util.HexFormat;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

/**
 * 项目正文插图：走 SafeImagePipeline 共享管线，重编码为 JPEG 后公开可读。
 * 正文修改后不立即删除未引用的图片；这些图片与封面一样，留待磁盘巡检处理。
 */
@Service
public class ProjectContentImageStorageService {

    private static final long MAX_SIZE_BYTES = 5L * 1024 * 1024;
    private static final int TARGET_MAX_DIMENSION = 1600;
    private static final float JPEG_QUALITY = 0.85F;
    private static final String PUBLIC_PREFIX = "/uploads/project-content/";

    private final Path contentDir;
    private final SafeImagePipeline pipeline;
    private final SecureRandom random = new SecureRandom();

    public ProjectContentImageStorageService(UploadProperties uploadProperties, SafeImagePipeline pipeline) {
        this.contentDir = Path.of(uploadProperties.dir())
            .toAbsolutePath()
            .normalize()
            .resolve("project-content");
        this.pipeline = pipeline;
    }

    public String store(Long projectId, MultipartFile file) {
        byte[] bytes = pipeline.readBytes(file, MAX_SIZE_BYTES, this::invalidImage, this::tooLarge);
        pipeline.requireImageMagicBytes(bytes, this::invalidImage);
        BufferedImage source = pipeline.decode(bytes, TARGET_MAX_DIMENSION, this::invalidImage, this::busy);
        BufferedImage normalized = pipeline.normalize(source, TARGET_MAX_DIMENSION, false);
        String fileName = projectId + "-" + randomHex() + ".jpg";
        pipeline.writeJpegAtomically(normalized, contentDir, fileName, JPEG_QUALITY, this::storeFailed);
        return PUBLIC_PREFIX + fileName;
    }

    public void delete(String url) {
        if (url == null || !url.startsWith(PUBLIC_PREFIX)) return;
        Path file = contentDir.resolve(url.substring(PUBLIC_PREFIX.length())).normalize();
        if (!file.getParent().equals(contentDir)) return;
        try { java.nio.file.Files.deleteIfExists(file); }
        catch (java.io.IOException error) { throw new java.io.UncheckedIOException(error); }
    }

    private String randomHex() {
        byte[] buffer = new byte[16];
        random.nextBytes(buffer);
        return HexFormat.of().formatHex(buffer);
    }

    private BusinessException invalidImage() {
        return new BusinessException(
            HttpStatus.BAD_REQUEST,
            "INVALID_CONTENT_IMAGE",
            "图片无效，仅支持 PNG 或 JPEG"
        );
    }

    private BusinessException tooLarge() {
        return new BusinessException(
            HttpStatus.BAD_REQUEST,
            "CONTENT_IMAGE_TOO_LARGE",
            "图片不能超过 5MB"
        );
    }

    private BusinessException busy() {
        return new BusinessException(
            HttpStatus.TOO_MANY_REQUESTS,
            "CONTENT_IMAGE_PROCESSING_BUSY",
            "图片处理繁忙，请稍后重试"
        );
    }

    private BusinessException storeFailed() {
        return new BusinessException(
            HttpStatus.INTERNAL_SERVER_ERROR,
            "CONTENT_IMAGE_STORE_FAILED",
            "图片保存失败，请稍后重试"
        );
    }
}

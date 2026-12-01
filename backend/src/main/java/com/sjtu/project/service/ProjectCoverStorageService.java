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
 * 项目封面：校验与落盘走 SafeImagePipeline 共享管线，本类只保留封面自己的
 * 限额、目标尺寸、错误码与文件名规则。合法图片重编码为 JPEG，原始文件不落盘。
 */
@Service
public class ProjectCoverStorageService {

    private static final long MAX_SIZE_BYTES = 5L * 1024 * 1024;
    private static final int TARGET_MAX_DIMENSION = 1600;
    private static final float JPEG_QUALITY = 0.85F;
    private static final String PUBLIC_PREFIX = "/uploads/project-covers/";

    private final Path coverDir;
    private final SafeImagePipeline pipeline;
    private final SecureRandom random = new SecureRandom();

    public ProjectCoverStorageService(UploadProperties uploadProperties, SafeImagePipeline pipeline) {
        this.coverDir = Path.of(uploadProperties.dir())
            .toAbsolutePath()
            .normalize()
            .resolve("project-covers");
        this.pipeline = pipeline;
    }

    public String store(Long projectId, MultipartFile file) {
        byte[] bytes = pipeline.readBytes(file, MAX_SIZE_BYTES, this::invalidCover, this::tooLarge);
        pipeline.requireImageMagicBytes(bytes, this::invalidCover);
        BufferedImage source = pipeline.decode(bytes, TARGET_MAX_DIMENSION, this::invalidCover, this::busy);
        BufferedImage normalized = pipeline.normalize(source, TARGET_MAX_DIMENSION, false);
        String fileName = projectId + "-" + randomHex() + ".jpg";
        pipeline.writeJpegAtomically(normalized, coverDir, fileName, JPEG_QUALITY, this::storeFailed);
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

    private BusinessException tooLarge() {
        return new BusinessException(
            HttpStatus.BAD_REQUEST,
            "PROJECT_COVER_TOO_LARGE",
            "项目封面不能超过 5MB"
        );
    }

    private BusinessException busy() {
        return new BusinessException(
            HttpStatus.TOO_MANY_REQUESTS,
            "PROJECT_COVER_PROCESSING_BUSY",
            "图片处理繁忙，请稍后重试"
        );
    }

    private BusinessException storeFailed() {
        return new BusinessException(
            HttpStatus.INTERNAL_SERVER_ERROR,
            "PROJECT_COVER_STORE_FAILED",
            "项目封面保存失败，请稍后重试"
        );
    }
}

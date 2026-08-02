package com.sjtu.account.service;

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
 * 头像存储：校验与落盘走 SafeImagePipeline 共享管线，本类只保留头像自己的
 * 限额、目标尺寸、错误码与文件名规则。输出统一为服务端重编码的 PNG，文件名随机不可枚举。
 */
@Service
public class AvatarStorageService {

    private static final long MAX_SIZE_BYTES = 2L * 1024 * 1024;
    private static final int TARGET_MAX_DIMENSION = 512;
    private static final String PUBLIC_PREFIX = "/uploads/avatars/";

    private final Path avatarDir;
    private final SafeImagePipeline pipeline;
    private final SecureRandom random = new SecureRandom();

    public AvatarStorageService(UploadProperties uploadProperties, SafeImagePipeline pipeline) {
        this.avatarDir = Path.of(uploadProperties.dir())
            .toAbsolutePath()
            .normalize()
            .resolve("avatars");
        this.pipeline = pipeline;
    }

    /** 校验并落盘，返回公开访问路径（/uploads/avatars/{userId}-{随机串}.png）。 */
    public String store(Long userId, MultipartFile file) {
        byte[] bytes = pipeline.readBytes(file, MAX_SIZE_BYTES, this::invalidAvatar, this::tooLarge);
        pipeline.requireImageMagicBytes(bytes, this::invalidAvatar);
        BufferedImage image = pipeline.decode(bytes, TARGET_MAX_DIMENSION, this::invalidAvatar, this::busy);
        BufferedImage normalized = pipeline.normalize(image, TARGET_MAX_DIMENSION, true);

        String fileName = userId + "-" + randomHex() + ".png";
        pipeline.writePngAtomically(normalized, avatarDir, fileName, this::storeFailed);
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

    private String randomHex() {
        byte[] buffer = new byte[16];
        random.nextBytes(buffer);
        return HexFormat.of().formatHex(buffer);
    }

    private BusinessException invalidAvatar() {
        return new BusinessException(
            HttpStatus.BAD_REQUEST,
            "INVALID_AVATAR",
            "头像文件无效，仅支持 PNG 或 JPEG 图片"
        );
    }

    private BusinessException tooLarge() {
        return new BusinessException(
            HttpStatus.BAD_REQUEST,
            "AVATAR_TOO_LARGE",
            "头像文件不能超过 2MB"
        );
    }

    private BusinessException busy() {
        return new BusinessException(
            HttpStatus.TOO_MANY_REQUESTS,
            "AVATAR_PROCESSING_BUSY",
            "头像处理繁忙，请稍后重试"
        );
    }

    private BusinessException storeFailed() {
        return new BusinessException(
            HttpStatus.INTERNAL_SERVER_ERROR,
            "AVATAR_STORE_FAILED",
            "头像保存失败，请稍后重试"
        );
    }
}

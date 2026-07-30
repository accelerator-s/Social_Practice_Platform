package com.sjtu.support.config;

import java.nio.file.Path;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * 把上传目录以只读静态资源暴露在 /uploads/** 下。
 * 目录里只会有服务端重编码生成的安全图片，不存在用户原始文件。
 */
@Configuration
public class UploadStaticConfig implements WebMvcConfigurer {

    private final UploadProperties uploadProperties;

    public UploadStaticConfig(UploadProperties uploadProperties) {
        this.uploadProperties = uploadProperties;
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        Path dir = Path.of(uploadProperties.dir()).toAbsolutePath().normalize();
        registry.addResourceHandler("/uploads/**")
            .addResourceLocations(dir.toUri().toString());
    }
}

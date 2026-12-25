package com.example.kb.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * 静态资源映射：把本地 uploads 目录暴露为 /uploads/** 可访问 URL
 */
@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        String os = System.getProperty("os.name").toLowerCase();
        String workDir = System.getProperty("user.dir");
        String filePath;
        if (os.contains("win")) {
            filePath = "file:" + workDir + "/uploads/";
        } else {
            filePath = "file:" + workDir + "/uploads/";
        }
        registry.addResourceHandler("/uploads/**").addResourceLocations(filePath);
    }
}

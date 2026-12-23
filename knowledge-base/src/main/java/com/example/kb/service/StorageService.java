package com.example.kb.service;

import com.example.kb.common.exception.BusinessException;
import com.example.kb.config.properties.MinioProperties;
import io.minio.*;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.InputStream;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class StorageService {

    private final MinioClient minioClient;
    private final MinioProperties props;

    @PostConstruct
    public void init() {
        try {
            boolean exists = minioClient.bucketExists(
                    BucketExistsArgs.builder().bucket(props.getBucket()).build());
            if (!exists) {
                minioClient.makeBucket(MakeBucketArgs.builder().bucket(props.getBucket()).build());
                log.info("MinIO bucket {} 创建成功", props.getBucket());
            }
        } catch (Exception e) {
            log.warn("MinIO 初始化失败（服务可能未启动）: {}", e.getMessage());
        }
    }

    public String upload(String originalFilename, InputStream is, String contentType, long size) {
        String key = UUID.randomUUID() + "_" + originalFilename;
        try {
            minioClient.putObject(PutObjectArgs.builder()
                    .bucket(props.getBucket())
                    .object(key)
                    .stream(is, size, -1)
                    .contentType(contentType)
                    .build());
            return key;
        } catch (Exception e) {
            log.error("文件上传失败: {}", e.getMessage());
            throw new BusinessException("文件上传失败: " + e.getMessage());
        }
    }

    public InputStream download(String key) {
        try {
            return minioClient.getObject(GetObjectArgs.builder()
                    .bucket(props.getBucket())
                    .object(key).build());
        } catch (Exception e) {
            log.error("文件下载失败: {}", e.getMessage());
            throw new BusinessException("文件下载失败: " + e.getMessage());
        }
    }

    public void delete(String key) {
        try {
            minioClient.removeObject(RemoveObjectArgs.builder()
                    .bucket(props.getBucket())
                    .object(key).build());
        } catch (Exception e) {
            log.warn("文件删除失败: {}", e.getMessage());
        }
    }
}

package com.campus.dish.service;

import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

/**
 * 对象存储抽象：实现类可以替换为 MinIO、阿里云 OSS、腾讯云 COS 等。
 */
public interface StorageService {

    /**
     * 存储文件并返回可访问地址。
     */
    StoredFile store(MultipartFile file, String ext) throws IOException;

    /** 配置的存储类型：minio / local */
    String configuredType();

    /** 当前实际生效的存储实现：minio / local */
    String activeProvider();

    record StoredFile(String url, String objectKey, String provider, String originalName, long size) {
    }
}
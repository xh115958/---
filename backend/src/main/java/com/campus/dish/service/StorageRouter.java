package com.campus.dish.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

/**
 * 存储路由器：根据 app.storage.type 选择 MinIO 或本地磁盘；
 * MinIO 异常时自动回退本地存储，保证上传接口在本地开发环境始终可用。
 */
@Service
public class StorageRouter implements StorageService {

    private static final Logger log = LoggerFactory.getLogger(StorageRouter.class);

    private final LocalStorageService local;
    private final MinioStorageService minio;
    private final String type;

    public StorageRouter(LocalStorageService local,
                         MinioStorageService minio,
                         @Value("${app.storage.type:local}") String type) {
        this.local = local;
        this.minio = minio;
        this.type = type == null ? "local" : type.trim().toLowerCase();
    }

    @Override
    public StoredFile store(MultipartFile file, String ext) throws IOException {
        if ("minio".equals(type)) {
            try {
                return minio.store(file, ext);
            } catch (Exception e) {
                log.warn("对象存储上传失败，自动回退本地磁盘：{}", e.getMessage());
            }
        }
        return local.store(file, ext);
    }

    @Override
    public String configuredType() {
        return type;
    }

    @Override
    public String activeProvider() {
        return "minio".equals(type) ? "minio" : "local";
    }
}
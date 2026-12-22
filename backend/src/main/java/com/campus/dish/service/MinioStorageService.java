package com.campus.dish.service;

import io.minio.BucketExistsArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.SetBucketPolicyArgs;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

/**
 * MinIO / S3 兼容对象存储实现。
 * 本地开发可用 moto_server（S3 兼容）或 MinIO 单机版监听 9000 端口；
 * 生产环境只需改 app.storage.minio.* 配置即可直连 MinIO / 兼容 S3 的云对象存储。
 */
@Component
public class MinioStorageService {

    private static final Logger log = LoggerFactory.getLogger(MinioStorageService.class);

    @Value("${app.storage.minio.endpoint:http://127.0.0.1:9000}")
    private String endpoint;

    @Value("${app.storage.minio.access-key:minioadmin}")
    private String accessKey;

    @Value("${app.storage.minio.secret-key:minioadmin}")
    private String secretKey;

    @Value("${app.storage.minio.bucket:campus-dish}")
    private String bucket;

    @Value("${app.storage.minio.region:us-east-1}")
    private String region;

    @Value("${app.storage.public-url:http://localhost:9000}")
    private String publicUrl;

    private volatile MinioClient client;
    private volatile boolean bucketReady = false;

    private MinioClient client() {
        if (client == null) {
            synchronized (this) {
                if (client == null) {
                    client = MinioClient.builder()
                            .endpoint(endpoint)
                            .credentials(accessKey, secretKey)
                            .region(region)
                            .build();
                }
            }
        }
        return client;
    }

    public synchronized void ensureBucket() throws Exception {
        if (bucketReady) {
            return;
        }
        MinioClient c = client();
        boolean exists = c.bucketExists(BucketExistsArgs.builder().bucket(bucket).build());
        if (!exists) {
            c.makeBucket(MakeBucketArgs.builder().bucket(bucket).region(region).build());
            log.info("对象存储桶已创建：{}", bucket);
        }
        try {
            String policy = """
                    {
                      "Version": "2012-10-17",
                      "Statement": [{
                        "Effect": "Allow",
                        "Principal": {"AWS": ["*"]},
                        "Action": ["s3:GetObject"],
                        "Resource": ["arn:aws:s3:::%s/*"]
                      }]
                    }
                    """.formatted(bucket);
            c.setBucketPolicy(SetBucketPolicyArgs.builder().bucket(bucket).config(policy).build());
        } catch (Exception e) {
            // 某些 S3 兼容实现不允许匿名读策略，不影响上传；前端可通过预签名或代理访问
            log.warn("设置桶公开读策略失败（可忽略）：{}", e.getMessage());
        }
        bucketReady = true;
    }

    public StorageService.StoredFile store(MultipartFile file, String ext) throws IOException {
        try {
            ensureBucket();
        } catch (Exception e) {
            throw new IOException("对象存储不可用：" + e.getMessage(), e);
        }
        String datePath = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy/MM"));
        String filename = UUID.randomUUID().toString().replace("-", "") + "." + ext;
        String key = "images/" + datePath + "/" + filename;
        String contentType = StringUtils.hasText(file.getContentType()) ? file.getContentType() : "application/octet-stream";
        try (InputStream in = file.getInputStream()) {
            client().putObject(PutObjectArgs.builder()
                    .bucket(bucket)
                    .object(key)
                    .stream(in, file.getSize(), -1)
                    .contentType(contentType)
                    .build());
        } catch (Exception e) {
            throw new IOException("上传到对象存储失败：" + e.getMessage(), e);
        }
        String base = publicUrl.endsWith("/") ? publicUrl.substring(0, publicUrl.length() - 1) : publicUrl;
        String url = base + "/" + bucket + "/" + key;
        log.debug("文件已上传到对象存储：{}/{}", bucket, key);
        return new StorageService.StoredFile(url, key, "minio", file.getOriginalFilename(), file.getSize());
    }

    public String provider() {
        return "minio";
    }
}
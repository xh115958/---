package com.campus.dish.service;

import com.campus.dish.common.BusinessException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

/**
 * 本地磁盘存储（兜底实现）：文件写入 app.upload.path/yyyy/MM/uuid.ext，
 * 通过 /uploads/** 静态资源映射访问。
 */
@Component
public class LocalStorageService {

    private static final Logger log = LoggerFactory.getLogger(LocalStorageService.class);

    @Value("${app.upload.path}")
    private String uploadPath;

    @Value("${app.upload.url-prefix}")
    private String urlPrefix;

    public StorageService.StoredFile store(MultipartFile file, String ext) throws IOException {
        String datePath = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy/MM"));
        Path dir = Paths.get(uploadPath).toAbsolutePath().normalize().resolve(datePath);
        Files.createDirectories(dir);
        String filename = UUID.randomUUID().toString().replace("-", "") + "." + ext;
        file.transferTo(dir.resolve(filename).toFile());
        String prefix = urlPrefix.endsWith("/") ? urlPrefix.substring(0, urlPrefix.length() - 1) : urlPrefix;
        String key = datePath + "/" + filename;
        log.debug("文件已保存到本地磁盘：{}", dir.resolve(filename));
        return new StorageService.StoredFile(prefix + "/" + key, key, "local", file.getOriginalFilename(), file.getSize());
    }

    public String provider() {
        return "local";
    }

    /** 供 StorageRouter 判断本地目录是否可写 */
    public void ensureWritable() {
        try {
            Path dir = Paths.get(uploadPath).toAbsolutePath().normalize();
            Files.createDirectories(dir);
            if (!Files.isWritable(dir)) {
                throw new BusinessException("本地上传目录不可写：" + dir);
            }
        } catch (IOException e) {
            throw new BusinessException("本地上传目录初始化失败：" + e.getMessage());
        }
    }
}
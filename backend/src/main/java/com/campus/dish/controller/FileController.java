package com.campus.dish.controller;

import com.campus.dish.common.BusinessException;
import com.campus.dish.common.Result;
import com.campus.dish.security.AuditLog;
import com.campus.dish.security.UserContext;
import com.campus.dish.service.StorageService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * 文件上传：存储逻辑委托给 StorageService（minio / local），控制器只负责参数校验与响应组装。
 */
@Tag(name = "文件上传")
@RestController
@RequestMapping("/api/files")
@RequiredArgsConstructor
public class FileController {

    private static final Set<String> ALLOWED_EXT = Set.of("jpg", "jpeg", "png", "webp");
    private static final long MAX_SIZE = 5 * 1024 * 1024L;

    private final StorageService storageService;

    @Operation(summary = "上传图片（multipart/form-data，字段名 file，≤5MB，jpg/jpeg/png/webp）")
    @AuditLog(module = "文件", action = "上传图片", targetType = "FILE")
    @PostMapping("/upload")
    public Result<Map<String, Object>> upload(@RequestParam("file") MultipartFile file) {
        UserContext.require();
        if (file == null || file.isEmpty()) {
            throw BusinessException.of("请选择要上传的文件");
        }
        if (file.getSize() > MAX_SIZE) {
            throw BusinessException.of("文件大小不能超过 5MB");
        }
        String original = file.getOriginalFilename();
        String ext = "";
        if (original != null && original.contains(".")) {
            ext = original.substring(original.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
        }
        if (!ALLOWED_EXT.contains(ext)) {
            throw BusinessException.of("仅支持 jpg / jpeg / png / webp 图片");
        }
        String contentType = file.getContentType();
        // 部分客户端（如 PowerShell -Form）不会带具体 MIME，统一传 application/octet-stream，此时以扩展名为准
        if (contentType != null && !contentType.startsWith("image/")
                && !contentType.equalsIgnoreCase("application/octet-stream")) {
            throw BusinessException.of("仅支持上传图片文件");
        }

        try {
            StorageService.StoredFile stored = storageService.store(file, ext);
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("url", stored.url());
            data.put("name", stored.originalName() != null ? stored.originalName() : original);
            data.put("size", stored.size());
            data.put("provider", stored.provider());
            data.put("objectKey", stored.objectKey());
            return Result.ok(data, "上传成功");
        } catch (IOException e) {
            throw new BusinessException("文件上传失败：" + e.getMessage());
        }
    }
}
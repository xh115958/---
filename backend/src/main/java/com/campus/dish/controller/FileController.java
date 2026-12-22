package com.campus.dish.controller;

import com.campus.dish.common.BusinessException;
import com.campus.dish.common.Result;
import com.campus.dish.security.UserContext;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Tag(name = "文件上传")
@RestController
@RequestMapping("/api/files")
public class FileController {

    private static final Set<String> ALLOWED_EXT = Set.of("jpg", "jpeg", "png", "webp");
    private static final long MAX_SIZE = 5 * 1024 * 1024L;

    @Value("${app.upload.path}")
    private String uploadPath;

    @Value("${app.upload.url-prefix}")
    private String urlPrefix;

    @Operation(summary = "上传图片（multipart/form-data，字段名 file，≤5MB，jpg/jpeg/png/webp）")
    @PostMapping("/upload")
    public Result<Map<String, Object>> upload(@RequestParam("file") MultipartFile file) throws IOException {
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

        String datePath = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy/MM"));
        Path dir = Paths.get(uploadPath).toAbsolutePath().normalize().resolve(datePath);
        Files.createDirectories(dir);
        String filename = UUID.randomUUID().toString().replace("-", "") + "." + ext;
        file.transferTo(dir.resolve(filename).toFile());

        String prefix = urlPrefix.endsWith("/") ? urlPrefix.substring(0, urlPrefix.length() - 1) : urlPrefix;
        String url = prefix + "/" + datePath + "/" + filename;

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("url", url);
        data.put("name", original);
        data.put("size", file.getSize());
        return Result.ok(data, "上传成功");
    }
}
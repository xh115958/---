package com.campus.dish.config;

import com.campus.dish.security.AuditLogInterceptor;
import com.campus.dish.security.JwtInterceptor;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Path;
import java.nio.file.Paths;

@Configuration
@RequiredArgsConstructor
public class WebMvcConfig implements WebMvcConfigurer {

    private final JwtInterceptor jwtInterceptor;
    private final AuditLogInterceptor auditLogInterceptor;

    @Value("${app.upload.path}")
    private String uploadPath;

    /**
     * /api/** 默认要求登录；登录/注册走排除，其余公开接口用 @PublicApi 标注（允许匿名 + 可选登录）。
     */
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(jwtInterceptor)
                .addPathPatterns("/api/**")
                .excludePathPatterns(
                        "/api/auth/login",
                        "/api/auth/register"
                );
        // 审计拦截器在 JwtInterceptor 之后注册：afterCompletion 先执行，可读取 UserContext
        registry.addInterceptor(auditLogInterceptor)
                .addPathPatterns("/api/**");
    }

    /**
     * 上传目录映射为 /uploads/** 静态资源，例如 D:/Projects/campus-dish/backend/uploads/2026/12/x.jpg
     * → http://localhost:8080/uploads/2026/12/x.jpg
     */
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        Path dir = Paths.get(uploadPath).toAbsolutePath().normalize();
        String location = dir.toUri().toString();
        if (!location.endsWith("/")) {
            location = location + "/";
        }
        registry.addResourceHandler("/uploads/**").addResourceLocations(location);
    }

    /**
     * 开发阶段前端跑在 5173，允许跨域；生产环境由 Nginx 同域反代，不依赖此配置。
     */
    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/**")
                .allowedOriginPatterns("http://localhost:*", "http://127.0.0.1:*")
                .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
                .allowedHeaders("*")
                .allowCredentials(true)
                .maxAge(3600);
    }
}
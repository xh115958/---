package com.campus.dish.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Knife4j / OpenAPI 文档信息，访问地址：http://localhost:8080/doc.html
 */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI campusDishOpenApi() {
        final String scheme = "bearerAuth";
        return new OpenAPI()
                .components(new Components().addSecuritySchemes(scheme, new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("bearer")
                        .bearerFormat("JWT")
                        .description("登录接口返回的 token，直接粘贴即可，无需手写 Bearer 前缀")))
                .addSecurityItem(new SecurityRequirement().addList(scheme))
                .info(new Info()
                        .title("校园菜品评价与推荐系统 接口文档")
                        .description("Vue3 + Spring Boot 3 毕业设计。统一响应体 { code, message, data }；需要登录的接口请先调用 /api/auth/login，再点右上角「Authorize」填入 token。")
                        .version("1.0.0")
                        .contact(new Contact().name("campus-dish")));
    }
}
package com.dorm.snack.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI snackOpenAPI() {
        final String scheme = "BearerAuth";
        return new OpenAPI()
                .info(new Info()
                        .title("宿舍零食柜共享系统 API")
                        .version("1.0.0")
                        .description("24 级《软件开发综合训练》选题 19。支付为 Mock 网关，接口契约对齐微信支付 v3，未接入真实商户号。")
                        .contact(new Contact().name("开发阿哲")))
                .components(new Components().addSecuritySchemes(scheme,
                        new SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList(scheme));
    }
}

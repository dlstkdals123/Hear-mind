package com.hearmind.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI customOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Hear Mind API")
                        .version("1.0.0")
                        .description("AI 기반 상담 음성 감정 분석 API 서버")
                        .contact(new Contact()
                                .name("Hear Mind Team")));
    }
}

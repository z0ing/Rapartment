package com.rapartment.web.app.custom.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class Knife4jConfiguration {

    @Bean
    public OpenAPI customOpenAPI() {
        return new OpenAPI().info(new Info()
                .title("移动端 API")
                .version("1.0")
                .description("丛寓移动端接口"));
    }

    @Bean
    public GroupedOpenApi loginAPI() {
        return GroupedOpenApi.builder().group("移动端登录管理")
                .pathsToMatch("/app/login/**", "/app/info")
                .build();
    }

    @Bean
    public GroupedOpenApi findHouseAPI() {
        return GroupedOpenApi.builder().group("移动端找房")
                .pathsToMatch("/app/region/**", "/app/payment/**", "/app/room/**")
                .build();
    }

    @Bean
    public GroupedOpenApi personalAPI() {
        return GroupedOpenApi.builder().group("移动端个人中心")
                .pathsToMatch("/app/history/**", "/app/appointment/**", "/app/agreement/**")
                .build();
    }
}

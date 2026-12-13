package com.rapartment.ai;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration;

/**
 * 排除 DataSource 自动装配：依赖 model 会把 MyBatis-Plus 传递进来，
 * 而本模块要到「审核报告落库」那一步才需要数据库，届时再补 datasource 配置并去掉这个 exclude。
 */
@SpringBootApplication(exclude = DataSourceAutoConfiguration.class)
public class AiApplication {
    public static void main(String[] args) {
        SpringApplication.run(AiApplication.class, args);
    }
}

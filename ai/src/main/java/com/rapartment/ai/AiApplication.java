package com.rapartment.ai;

import com.rapartment.common.exception.GlobalExceptionHandler;
import com.rapartment.common.mybatisplus.MybatisMetaObjectHandler;
import com.rapartment.ai.config.ContractAuditProperties;
import com.rapartment.ai.knowledge.ClauseRuleProperties;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Import;

/**
 * 独立进程（8081），与 web-admin 各起各的：b6 的「加工具不改主流程」这条物证，
 * 边界就画在这里——审核链的代码全在本模块，后台管理端一行不动。
 *
 * 只 @Import core 里确实要用的两件东西，没有 scanBasePackages 扫 com.rapartment：
 * 整包扫描会把 JwtUtil 一起拽进来，而它 @Value("${jwt.secret}")，
 * 等于逼这个用不到登录态的进程再配一份签名密钥。
 */
@SpringBootApplication
@Import({MybatisMetaObjectHandler.class, GlobalExceptionHandler.class})
@EnableConfigurationProperties({ClauseRuleProperties.class, ContractAuditProperties.class})
@MapperScan("com.rapartment.model.mapper")
public class AiApplication {
    public static void main(String[] args) {
        SpringApplication.run(AiApplication.class, args);
    }
}

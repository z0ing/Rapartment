package com.rapartment.ai.knowledge;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.ArrayList;
import java.util.List;

/** 接管 clause-rules.yml 的 contract.rules 段（该文件由 application.yml 的 spring.config.import 导入） */
@Data
@ConfigurationProperties(prefix = "contract")
public class ClauseRuleProperties {
    private List<ClauseRule> rules = new ArrayList<>();
}

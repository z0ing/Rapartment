package com.rapartment.ai.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.math.BigDecimal;

/**
 * b7 审核链阈值与重试配置。
 * 阈值只作用于「已出报告且 confidence 非空」：NULL（无风险点或未产出报告，按 status 区分）
 * 与 0（出了但一条都回指不上）不是一回事，不能混成同一个分支。
 */
@Data
@ConfigurationProperties(prefix = "contract.audit")
public class ContractAuditProperties {
    /** 低于此值转人工；默认 0.90（0.000-1.000） */
    private BigDecimal confidenceThreshold = new BigDecimal("0.900");
    /** 最大重试次数（不含首次尝试）；0 表示不允许重试 */
    private int maxRetry = 2;
}

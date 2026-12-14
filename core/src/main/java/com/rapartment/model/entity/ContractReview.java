package com.rapartment.model.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.rapartment.model.enums.ReviewStatus;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 一次审核的报告行。findings 存解析后的 JSON 文本而不是再拆一张表——
 * b7 的人审与 b8 的评测都整份读它，没有按风险点做关系查询的需求。
 */
@Data
@TableName("contract_review")
public class ContractReview extends BaseEntity {
    private Long contractFileId;
    private ReviewStatus status;
    private String model;
    private String findings;
    /** 可核验依据占比：0.000-1.000。模型自报的把握不算数 */
    private BigDecimal confidence;
    private Integer ruleHits;
    private Integer promptTokens;
    private Integer completionTokens;
    private Long elapsedMs;
    private String errorMsg;
}

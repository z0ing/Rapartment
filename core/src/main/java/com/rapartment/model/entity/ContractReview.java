package com.rapartment.model.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.rapartment.model.enums.ReviewStatus;
import lombok.Data;

import java.math.BigDecimal;
import java.util.Date;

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

    /** b7 幂等键：同一键重复提交返回同一行，不产生第二份报告；默认 contract:<contractFileId> */
    private String idempotencyKey;
    /** b7 已重试次数：失败/续跑递增，上限见 contract.audit.max-retry */
    private Integer retryCount;
    /** b7 中间快照 JSON：正文 + 命中清单 + 模型原文 + findings/confidence，供续跑复用 */
    private String snapshot;
    /** b7 人工审核意见与审核人（通过/驳回时写入） */
    private String humanComment;
    private String humanReviewer;
    private Date reviewedTime;
}

package com.rapartment.model.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * b8 条款级评测结果行：一个样本一次审核一行。
 * 准确率按规则级 TP/FP/FN 汇总，不把模型原文当分数；耗时与 token 来自 contract_review。
 */
@Data
@TableName("contract_eval_result")
public class ContractEvalResult extends BaseEntity {
    private String runId;
    private String sampleName;
    private Long contractFileId;
    private Long reviewId;
    private Integer reviewStatus;
    private Integer expectedCount;
    private Integer predictedCount;
    private Integer matchCount;
    private Integer falsePositiveCount;
    private Integer falseNegativeCount;
    private Integer exactMatch;
    private String expectedRules;
    private String predictedRules;
    private Integer promptTokens;
    private Integer completionTokens;
    private Long elapsedMs;
}

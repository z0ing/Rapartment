package com.rapartment.ai.knowledge;

/**
 * 一次命中：规则元信息 + 合同里对应的那段原文。
 * excerpt 一起带出去，是为了让审核报告里的「涉及条款原文」可直接回溯，不用模型自己复述。
 */
public record ClauseHit(String ruleId, String title, String risk, String excerpt, String basis, String advice) {
}

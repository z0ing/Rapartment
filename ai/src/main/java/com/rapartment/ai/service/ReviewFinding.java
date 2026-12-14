package com.rapartment.ai.service;

/**
 * 模型回的一个风险点。
 * clause 要求是合同原文那句、一字不改——置信度就是拿它回正文里比对算出来的，
 * 模型改写了措辞就计不进依据，这是这条链唯一能自证「没瞎编」的地方。
 */
public record ReviewFinding(String ruleId, String clause, String risk, String reason, String advice) {
}

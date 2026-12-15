package com.rapartment.ai.service;

import com.rapartment.model.entity.ContractEvalResult;

import java.util.List;
import java.util.Map;

public interface ContractEvalService {

    /** 批量落评测结果行（同一 runId） */
    int saveAll(List<ContractEvalResult> results);

    /** 按 runId 从表里重新 aggregate 三数：准确率 / 耗时 / token；runId 为空取最近一批 */
    Map<String, Object> summary(String runId);
}

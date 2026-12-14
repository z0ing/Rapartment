package com.rapartment.ai.service;

import com.rapartment.model.entity.ContractReview;

public interface ContractReviewService {

    /** 取正文 → 检索命中 → 装配 → 调模型 → 解析落库；无论成败都留一行报告 */
    ContractReview audit(Long contractFileId);
}

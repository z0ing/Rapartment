package com.rapartment.ai.service;

import com.rapartment.ai.knowledge.ClauseHit;

import java.math.BigDecimal;
import java.util.List;

/**
 * b7 中间快照：一次审核走到暂停/失败点时，已经做完的那部分状态。
 * 续跑时从快照取正文与命中清单，避免重新从对象存储抽取与检索；findings/confidence 是停下时的模型结果。
 */
public record ContractReviewSnapshot(
        Long contractFileId,
        String text,
        List<ClauseHit> hits,
        List<ReviewFinding> findings,
        String rawOutput,
        BigDecimal confidence,
        BigDecimal threshold,
        Integer retryCount
) {
}

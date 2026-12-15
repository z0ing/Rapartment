package com.rapartment.ai.service;

import com.rapartment.model.entity.ContractReview;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;

public interface ContractReviewService {

    /** 取正文 → 检索命中 → 装配 → 调模型 → 解析落库；无论成败都留一行报告 */
    ContractReview audit(Long contractFileId);

    /**
     * b7 幂等版：idempotencyKey 为空时默认 contract:&lt;contractFileId&gt;；
     * 同一键已有非失败报告直接返回原行，失败行按 max-retry 上限重试同一行，不产生第二份报告。
     */
    ContractReview audit(Long contractFileId, String idempotencyKey);

    /** b7 从快照续跑失败行（不重新抽取/检索）；重试上限内更新同一行，超限报 708 */
    ContractReview resume(Long reviewId);

    /** 某份合同的历史审核行（倒序），供合同审核页回看 */
    List<ContractReview> listByContract(Long contractFileId);

    /**
     * b5⑧ 流式版本：同样一条审核链，但把「阶段、模型增量、最终报告」依次推成 SSE 事件。
     * 落库口径与同步版一致：成败都写一行 contract_review；704/706 没进审核不留痕。
     */
    SseEmitter auditStream(Long contractFileId, String idempotencyKey);
}

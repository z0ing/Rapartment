package com.rapartment.web.admin.service;

import com.rapartment.model.entity.ContractReview;
import com.rapartment.model.enums.ReviewStatus;
import com.rapartment.web.admin.vo.contract.ReviewListItemVo;

import java.util.List;

public interface ContractReviewAdminService {

    /** 人工复核列表：可按状态筛（默认全部），按 id 倒序最多 limit 条 */
    List<ReviewListItemVo> list(ReviewStatus status, int limit);

    /** 人工通过：只允许 PENDING_MANUAL；要求快照存在，通过后保留快照与原 findings 定稿 */
    ContractReview approve(Long id, String comment, String reviewer);

    /** 人工驳回：只允许 PENDING_MANUAL；置 REJECTED 并记录意见 */
    ContractReview reject(Long id, String comment, String reviewer);
}

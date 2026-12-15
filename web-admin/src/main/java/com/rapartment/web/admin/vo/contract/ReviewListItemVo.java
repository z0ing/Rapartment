package com.rapartment.web.admin.vo.contract;

import com.rapartment.model.enums.ReviewStatus;
import lombok.Data;

import java.math.BigDecimal;
import java.util.Date;

/** b7 人工复核列表项：审核行 + 合同原件名（人审列表由 web-admin 读共享表） */
@Data
public class ReviewListItemVo {

    private Long id;
    private Long contractFileId;
    private String originalName;
    private String fileExt;
    private ReviewStatus status;
    private BigDecimal confidence;
    private Integer ruleHits;
    private Integer retryCount;
    private String idempotencyKey;
    private String errorMsg;
    private String humanComment;
    private String humanReviewer;
    private Date reviewedTime;
}

package com.rapartment.web.admin.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.rapartment.common.exception.LeaseException;
import com.rapartment.common.result.ResultCodeEnum;
import com.rapartment.model.entity.ContractFile;
import com.rapartment.model.entity.ContractReview;
import com.rapartment.model.enums.ReviewStatus;
import com.rapartment.model.mapper.ContractFileMapper;
import com.rapartment.model.mapper.ContractReviewMapper;
import com.rapartment.web.admin.service.ContractReviewAdminService;
import com.rapartment.web.admin.vo.contract.ReviewListItemVo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class ContractReviewAdminServiceImpl implements ContractReviewAdminService {

    @Autowired
    private ContractReviewMapper contractReviewMapper;
    @Autowired
    private ContractFileMapper contractFileMapper;

    @Override
    public List<ReviewListItemVo> list(ReviewStatus status, int limit) {
        int safeLimit = Math.max(1, Math.min(limit, 200));
        List<ContractReview> rows = contractReviewMapper.selectList(new LambdaQueryWrapper<ContractReview>()
                .eq(status != null, ContractReview::getStatus, status)
                .orderByDesc(ContractReview::getId)
                .last("limit " + safeLimit));
        if (rows.isEmpty()) return Collections.emptyList();

        List<Long> fileIds = rows.stream().map(ContractReview::getContractFileId)
                .filter(Objects::nonNull).distinct().toList();
        Map<Long, ContractFile> files = fileIds.isEmpty() ? Collections.emptyMap()
                : contractFileMapper.selectBatchIds(fileIds).stream()
                .collect(Collectors.toMap(ContractFile::getId, Function.identity()));

        return rows.stream().map(row -> {
            ReviewListItemVo vo = new ReviewListItemVo();
            vo.setId(row.getId());
            vo.setContractFileId(row.getContractFileId());
            ContractFile file = files.get(row.getContractFileId());
            if (file != null) {
                vo.setOriginalName(file.getOriginalName());
                vo.setFileExt(file.getFileExt());
            }
            vo.setStatus(row.getStatus());
            vo.setConfidence(row.getConfidence());
            vo.setRuleHits(row.getRuleHits());
            vo.setRetryCount(row.getRetryCount());
            vo.setIdempotencyKey(row.getIdempotencyKey());
            vo.setErrorMsg(row.getErrorMsg());
            vo.setHumanComment(row.getHumanComment());
            vo.setHumanReviewer(row.getHumanReviewer());
            vo.setReviewedTime(row.getReviewedTime());
            return vo;
        }).toList();
    }

    @Override
    public ContractReview approve(Long id, String comment, String reviewer) {
        ContractReview row = requirePending(id);
        row.setStatus(ReviewStatus.APPROVED);
        applyHuman(row, comment, reviewer);
        contractReviewMapper.updateById(row);
        return row;
    }

    @Override
    public ContractReview reject(Long id, String comment, String reviewer) {
        ContractReview row = requirePending(id);
        row.setStatus(ReviewStatus.REJECTED);
        applyHuman(row, comment, reviewer);
        contractReviewMapper.updateById(row);
        return row;
    }

    private ContractReview requirePending(Long id) {
        ContractReview row = contractReviewMapper.selectById(id);
        if (row == null) throw new LeaseException(ResultCodeEnum.REVIEW_NOT_FOUND);
        if (row.getStatus() != ReviewStatus.PENDING_MANUAL) {
            throw new LeaseException(ResultCodeEnum.REVIEW_STATUS_CONFLICT);
        }
        // 通过/驳回都要以快照存在为前提：快照是续跑与复核的依据
        if (row.getSnapshot() == null || row.getSnapshot().isBlank()) {
            throw new LeaseException(ResultCodeEnum.REVIEW_SNAPSHOT_MISSING);
        }
        return row;
    }

    private void applyHuman(ContractReview row, String comment, String reviewer) {
        row.setHumanComment(comment);
        row.setHumanReviewer(reviewer);
        row.setReviewedTime(new Date());
    }
}

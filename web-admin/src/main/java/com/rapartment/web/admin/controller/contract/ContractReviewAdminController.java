package com.rapartment.web.admin.controller.contract;

import com.rapartment.common.login.LoginUserHolder;
import com.rapartment.common.result.Result;
import com.rapartment.model.entity.ContractReview;
import com.rapartment.model.enums.ReviewStatus;
import com.rapartment.web.admin.service.ContractReviewAdminService;
import com.rapartment.web.admin.vo.contract.ReviewListItemVo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * b7 人工复核接口（走后台登录拦截器，与 /admin/** 同一套 JWT + Redis 会话）。
 * 合同审核本身在 ai 进程；人审列表读的是 core 里共享的 contract_review 表。
 */
@RestController
@RequestMapping("/admin/contract/review")
public class ContractReviewAdminController {

    @Autowired
    private ContractReviewAdminService contractReviewAdminService;

    @GetMapping("list")
    public Result<List<ReviewListItemVo>> list(@RequestParam(required = false) ReviewStatus status,
                                               @RequestParam(defaultValue = "50") int limit) {
        return Result.ok(contractReviewAdminService.list(status, limit));
    }

    @PostMapping("{id}/approve")
    public Result<ContractReview> approve(@PathVariable Long id,
                                          @RequestParam(required = false) String comment) {
        String reviewer = LoginUserHolder.getLoginUser().getUsername();
        return Result.ok(contractReviewAdminService.approve(id, comment, reviewer));
    }

    @PostMapping("{id}/reject")
    public Result<ContractReview> reject(@PathVariable Long id,
                                         @RequestParam(required = false) String comment) {
        String reviewer = LoginUserHolder.getLoginUser().getUsername();
        return Result.ok(contractReviewAdminService.reject(id, comment, reviewer));
    }
}

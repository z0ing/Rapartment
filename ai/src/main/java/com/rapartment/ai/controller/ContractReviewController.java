package com.rapartment.ai.controller;

import com.rapartment.ai.service.ContractReviewService;
import com.rapartment.common.result.Result;
import com.rapartment.model.entity.ContractReview;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/ai/contract")
public class ContractReviewController {

    @Autowired
    private ContractReviewService contractReviewService;

    /** b5⑦ 出口：一次调用出一行报告。没 key 时这里返 707，但库里照样有失败留痕 */
    @PostMapping("{id}/review")
    public Result<ContractReview> audit(@PathVariable Long id) {
        return Result.ok(contractReviewService.audit(id));
    }
}

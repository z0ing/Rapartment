package com.rapartment.ai.controller;

import com.rapartment.ai.service.ContractReviewService;
import com.rapartment.common.result.Result;
import com.rapartment.model.entity.ContractReview;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;

@RestController
@RequestMapping("/ai/contract")
public class ContractReviewController {

    @Autowired
    private ContractReviewService contractReviewService;

    /**
     * b5⑦ 出口：一次调用出一行报告。没 key 时这里返 707，但库里照样有失败留痕。
     * b7：idempotencyKey 可选；不传默认 contract:&lt;id&gt;，同一合同重复提交返回同一行不产生第二份报告。
     */
    @PostMapping("{id}/review")
    public Result<ContractReview> audit(@PathVariable Long id,
                                        @RequestParam(required = false) String idempotencyKey) {
        return Result.ok(contractReviewService.audit(id, idempotencyKey));
    }

    /** b7：失败行从快照续跑；重试次数受 contract.audit.max-retry 限制 */
    @PostMapping("review/{id}/resume")
    public Result<ContractReview> resume(@PathVariable Long id) {
        return Result.ok(contractReviewService.resume(id));
    }

    /** 某份合同的历史报告行，倒序 */
    @GetMapping("{id}/reviews")
    public Result<List<ContractReview>> reviews(@PathVariable Long id) {
        return Result.ok(contractReviewService.listByContract(id));
    }

    /** b5⑧ 出口：EventSource 只能 GET，所以流式审核单独走 GET；事件名 stage / delta / done / error */
    @GetMapping(value = "{id}/review/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter auditStream(@PathVariable Long id,
                                  @RequestParam(required = false) String idempotencyKey) {
        return contractReviewService.auditStream(id, idempotencyKey);
    }
}

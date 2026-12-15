package com.rapartment.ai.controller;

import com.rapartment.ai.service.ContractEvalService;
import com.rapartment.common.result.Result;
import com.rapartment.model.entity.ContractEvalResult;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/** b8 条款级评测落库与汇总（脚本 deploy/verify/eval.mjs 用） */
@RestController
@RequestMapping("/ai/eval")
public class ContractEvalController {

    @Autowired
    private ContractEvalService contractEvalService;

    @PostMapping("results")
    public Result<Integer> save(@RequestBody List<ContractEvalResult> results) {
        return Result.ok(contractEvalService.saveAll(results));
    }

    @GetMapping("summary")
    public Result<Map<String, Object>> summary(@RequestParam(required = false) String runId) {
        return Result.ok(contractEvalService.summary(runId));
    }
}

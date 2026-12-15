package com.rapartment.ai.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.rapartment.ai.service.ContractEvalService;
import com.rapartment.common.exception.LeaseException;
import com.rapartment.common.result.ResultCodeEnum;
import com.rapartment.model.entity.ContractEvalResult;
import com.rapartment.model.mapper.ContractEvalResultMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class ContractEvalServiceImpl implements ContractEvalService {

    @Autowired
    private ContractEvalResultMapper contractEvalResultMapper;

    @Override
    public int saveAll(List<ContractEvalResult> results) {
        if (results == null || results.isEmpty()) {
            throw new LeaseException(ResultCodeEnum.PARAM_ERROR);
        }
        int count = 0;
        for (ContractEvalResult result : results) {
            if (result.getRunId() == null || result.getRunId().isBlank()
                    || result.getSampleName() == null || result.getSampleName().isBlank()) {
                throw new LeaseException(ResultCodeEnum.PARAM_ERROR);
            }
            contractEvalResultMapper.insert(result);
            count++;
        }
        return count;
    }

    @Override
    public Map<String, Object> summary(String runId) {
        String targetRun = runId;
        if (targetRun == null || targetRun.isBlank()) {
            List<ContractEvalResult> latest = contractEvalResultMapper.selectList(
                    new LambdaQueryWrapper<ContractEvalResult>()
                            .orderByDesc(ContractEvalResult::getId)
                            .last("limit 1"));
            if (latest.isEmpty()) throw new LeaseException(ResultCodeEnum.DATA_ERROR);
            targetRun = latest.get(0).getRunId();
        }
        List<ContractEvalResult> rows = contractEvalResultMapper.selectList(
                new LambdaQueryWrapper<ContractEvalResult>()
                        .eq(ContractEvalResult::getRunId, targetRun)
                        .orderByAsc(ContractEvalResult::getId));
        if (rows.isEmpty()) throw new LeaseException(ResultCodeEnum.DATA_ERROR);

        long tp = 0, fp = 0, fn = 0, exact = 0, expected = 0, predicted = 0;
        long prompt = 0, completion = 0, elapsed = 0;
        for (ContractEvalResult row : rows) {
            tp += nz(row.getMatchCount());
            fp += nz(row.getFalsePositiveCount());
            fn += nz(row.getFalseNegativeCount());
            exact += nz(row.getExactMatch());
            expected += nz(row.getExpectedCount());
            predicted += nz(row.getPredictedCount());
            prompt += nz(row.getPromptTokens());
            completion += nz(row.getCompletionTokens());
            elapsed += nz(row.getElapsedMs());
        }
        int count = rows.size();
        BigDecimal precision = ratio(tp, tp + fp);
        BigDecimal recall = ratio(tp, tp + fn);
        BigDecimal f1 = (precision.signum() == 0 && recall.signum() == 0)
                ? BigDecimal.ZERO.setScale(4, RoundingMode.HALF_UP)
                : precision.multiply(recall).multiply(BigDecimal.valueOf(2))
                .divide(precision.add(recall), 4, RoundingMode.HALF_UP);

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("runId", targetRun);
        out.put("sampleCount", count);
        out.put("expectedRules", expected);
        out.put("predictedRules", predicted);
        out.put("tp", tp);
        out.put("fp", fp);
        out.put("fn", fn);
        // 准确率口径：微平均 precision / recall / F1，另给样本级完全命中率
        out.put("accuracy", precision);
        out.put("precision", precision);
        out.put("recall", recall);
        out.put("f1", f1);
        out.put("exactMatchRate", ratio(exact, count));
        out.put("totalElapsedMs", elapsed);
        out.put("avgElapsedMs", count == 0 ? BigDecimal.ZERO : BigDecimal.valueOf(elapsed)
                .divide(BigDecimal.valueOf(count), 1, RoundingMode.HALF_UP));
        out.put("totalPromptTokens", prompt);
        out.put("totalCompletionTokens", completion);
        out.put("avgPromptTokens", count == 0 ? BigDecimal.ZERO : BigDecimal.valueOf(prompt)
                .divide(BigDecimal.valueOf(count), 1, RoundingMode.HALF_UP));
        out.put("avgCompletionTokens", count == 0 ? BigDecimal.ZERO : BigDecimal.valueOf(completion)
                .divide(BigDecimal.valueOf(count), 1, RoundingMode.HALF_UP));
        return out;
    }

    private static long nz(Number n) {
        return n == null ? 0 : n.longValue();
    }

    private static BigDecimal ratio(long numerator, long denominator) {
        if (denominator == 0) return BigDecimal.ZERO.setScale(4, RoundingMode.HALF_UP);
        return BigDecimal.valueOf(numerator).divide(BigDecimal.valueOf(denominator), 4, RoundingMode.HALF_UP);
    }
}

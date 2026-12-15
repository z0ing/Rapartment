package com.rapartment.ai.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.rapartment.ai.config.ContractAuditProperties;
import com.rapartment.ai.knowledge.ClauseHit;
import com.rapartment.ai.knowledge.ClauseRetriever;
import com.rapartment.ai.service.ContractFileService;
import com.rapartment.ai.service.ContractReviewService;
import com.rapartment.ai.service.ContractReviewSnapshot;
import com.rapartment.ai.service.ReviewFinding;
import com.rapartment.common.exception.LeaseException;
import com.rapartment.common.result.ResultCodeEnum;
import com.rapartment.model.entity.ContractFile;
import com.rapartment.model.entity.ContractReview;
import com.rapartment.model.enums.ReviewStatus;
import com.rapartment.model.mapper.ContractReviewMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.metadata.Usage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.task.TaskExecutor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

@Service
public class ContractReviewServiceImpl implements ContractReviewService {

    private static final Logger log = LoggerFactory.getLogger(ContractReviewServiceImpl.class);

    /** 送进模型的正文上限：样本才 229 字用不到，这条是给几十页的真实合同设的闸 */
    private static final int MAX_BODY_CHARS = 6000;
    /** error_msg 列是 varchar(512)，留点余量 */
    private static final int ERROR_MSG_MAX_CHARS = 480;
    /** SSE 连接上限，略大于模型调用的阻塞上限，保证超时事件由模型这一侧先报出来 */
    private static final long STREAM_TIMEOUT_MS = 180_000L;
    private static final long STREAM_MODEL_TIMEOUT_SECONDS = 150L;
    private static final String DEFAULT_KEY_PREFIX = "contract:";

    @Autowired
    @Qualifier("reviewStreamExecutor")
    private TaskExecutor reviewStreamExecutor;

    @Autowired
    private ContractAuditProperties auditProperties;

    private final ContractFileService contractFileService;
    private final ClauseRetriever clauseRetriever;
    private final ChatClient contractAuditChatClient;
    private final ContractReviewMapper contractReviewMapper;
    private final ObjectMapper objectMapper;

    @Value("${spring.ai.openai.chat.options.model:unknown}")
    private String modelName;

    public ContractReviewServiceImpl(ContractFileService contractFileService,
                                     ClauseRetriever clauseRetriever,
                                     ChatClient contractAuditChatClient,
                                     ContractReviewMapper contractReviewMapper,
                                     ObjectMapper objectMapper) {
        this.contractFileService = contractFileService;
        this.clauseRetriever = clauseRetriever;
        this.contractAuditChatClient = contractAuditChatClient;
        this.contractReviewMapper = contractReviewMapper;
        this.objectMapper = objectMapper;
    }

    private record Prepared(ContractFile file, String text, List<ClauseHit> hits) {
    }

    @Override
    public ContractReview audit(Long contractFileId) {
        return audit(contractFileId, null);
    }

    @Override
    public ContractReview audit(Long contractFileId, String idempotencyKey) {
        long start = System.currentTimeMillis();
        String key = normalizeKey(contractFileId, idempotencyKey);
        ContractReview existing = findByKey(key);
        if (existing != null) {
            return continueOrReturn(existing, start);
        }

        // 704/706 在准备阶段直接抛，不生成报告行：那两种情况根本没进入审核
        Prepared prepared = prepare(contractFileId);
        ContractReview row = newRow(contractFileId, key, prepared);
        row.setSnapshot(toSnapshotJson(prepared, null, null, null, 0));
        try {
            contractReviewMapper.insert(row);
        } catch (DuplicateKeyException e) {
            // 并发同键提交：唯一索引兜底，返回先落库的那行，不产生第二份报告
            ContractReview raced = findByKey(key);
            if (raced != null) return continueOrReturn(raced, start);
            throw e;
        }
        return executeAttempt(row, prepared, start);
    }

    @Override
    public ContractReview resume(Long reviewId) {
        long start = System.currentTimeMillis();
        ContractReview row = contractReviewMapper.selectById(reviewId);
        if (row == null) throw new LeaseException(ResultCodeEnum.REVIEW_NOT_FOUND);
        if (row.getStatus() == ReviewStatus.PENDING_MANUAL) {
            throw new LeaseException(ResultCodeEnum.REVIEW_STATUS_CONFLICT);
        }
        if (row.getStatus() != ReviewStatus.NO_REPORT) return row;

        int retryCount = row.getRetryCount() == null ? 0 : row.getRetryCount();
        if (retryCount >= auditProperties.getMaxRetry()) {
            throw new LeaseException(ResultCodeEnum.REVIEW_RETRY_EXCEEDED);
        }
        Prepared prepared = preparedFromSnapshot(row);
        if (prepared == null) throw new LeaseException(ResultCodeEnum.REVIEW_SNAPSHOT_MISSING);

        row.setRetryCount(retryCount + 1);
        clearAttemptResult(row);
        row.setRuleHits(prepared.hits().size());
        row.setModel(modelName);
        row.setStatus(ReviewStatus.NO_REPORT);
        contractReviewMapper.updateById(row);
        return executeAttempt(row, prepared, start);
    }

    @Override
    public List<ContractReview> listByContract(Long contractFileId) {
        return contractReviewMapper.selectList(new LambdaQueryWrapper<ContractReview>()
                .eq(ContractReview::getContractFileId, contractFileId)
                .orderByDesc(ContractReview::getId));
    }

    @Override
    public SseEmitter auditStream(Long contractFileId, String idempotencyKey) {
        SseEmitter emitter = new SseEmitter(STREAM_TIMEOUT_MS);
        emitter.onTimeout(emitter::complete);
        try {
            reviewStreamExecutor.execute(() -> runStream(contractFileId, idempotencyKey, emitter));
        } catch (Exception e) {
            sendQuietly(emitter, "error", Map.of(
                    "code", ResultCodeEnum.FAIL.getCode(),
                    "message", "审核流排队已满，请稍后再试"));
            emitter.complete();
        }
        return emitter;
    }

    private ContractReview continueOrReturn(ContractReview existing, long start) {
        if (existing.getStatus() != ReviewStatus.NO_REPORT) {
            // 幂等：已出报告/待人工/已人审的行直接返回，不再调一次模型
            return existing;
        }
        int retryCount = existing.getRetryCount() == null ? 0 : existing.getRetryCount();
        if (retryCount >= auditProperties.getMaxRetry()) {
            throw new LeaseException(ResultCodeEnum.REVIEW_RETRY_EXCEEDED);
        }
        Prepared prepared = preparedFromSnapshot(existing);
        if (prepared == null) prepared = prepare(existing.getContractFileId());
        existing.setRetryCount(retryCount + 1);
        clearAttemptResult(existing);
        existing.setRuleHits(prepared.hits().size());
        existing.setModel(modelName);
        existing.setStatus(ReviewStatus.NO_REPORT);
        contractReviewMapper.updateById(existing);
        return executeAttempt(existing, prepared, start);
    }

    private Prepared prepare(Long contractFileId) {
        ContractFile file = contractFileService.requireById(contractFileId);
        String text = contractFileService.extractText(contractFileId);
        List<ClauseHit> hits = clauseRetriever.retrieve(text);
        return new Prepared(file, text, hits);
    }

    private Prepared preparedFromSnapshot(ContractReview row) {
        if (row.getSnapshot() == null || row.getSnapshot().isBlank()) return null;
        try {
            ContractReviewSnapshot snapshot = objectMapper.readValue(row.getSnapshot(), ContractReviewSnapshot.class);
            if (snapshot.text() == null || snapshot.hits() == null) return null;
            ContractFile file = contractFileService.requireById(row.getContractFileId());
            return new Prepared(file, snapshot.text(), snapshot.hits());
        } catch (Exception e) {
            log.warn("审核快照无法解析 reviewId={} reason={}", row.getId(), e.toString());
            return null;
        }
    }

    private ContractReview newRow(Long contractFileId, String key, Prepared prepared) {
        ContractReview row = new ContractReview();
        row.setContractFileId(contractFileId);
        row.setIdempotencyKey(key);
        row.setRetryCount(0);
        row.setStatus(ReviewStatus.NO_REPORT);
        row.setRuleHits(prepared.hits().size());
        row.setModel(modelName);
        return row;
    }

    /** 同步版模型调用与落库；失败行照样更新原行（不新增行），最后统一抛 707 */
    private ContractReview executeAttempt(ContractReview row, Prepared prepared, long start) {
        List<ReviewFinding> findings = null;
        String raw = null;
        try {
            ChatResponse response = contractAuditChatClient.prompt()
                    .user(assemble(prepared.text(), prepared.hits()))
                    .call()
                    .chatResponse();
            raw = response.getResult().getOutput().getText();
            findings = parse(raw);
            BigDecimal confidence = confidence(findings, prepared.hits(), prepared.text());
            row.setStatus(lowConfidence(confidence) ? ReviewStatus.PENDING_MANUAL : ReviewStatus.REPORTED);
            row.setFindings(objectMapper.writeValueAsString(findings));
            row.setConfidence(confidence);
            Usage usage = response.getMetadata() == null ? null : response.getMetadata().getUsage();
            if (usage != null) {
                row.setPromptTokens(usage.getPromptTokens());
                row.setCompletionTokens(usage.getCompletionTokens());
            }
        } catch (Exception e) {
            // 上游报错、返回不带 JSON、JSON 不合规都落这里。堆栈进日志，库里只留一句原因
            log.error("合同审核未产出报告 contractFileId={}", row.getContractFileId(), e);
            row.setStatus(ReviewStatus.NO_REPORT);
            row.setFindings(null);
            row.setConfidence(null);
            row.setPromptTokens(null);
            row.setCompletionTokens(null);
            row.setErrorMsg(brief(e));
        } finally {
            row.setElapsedMs(System.currentTimeMillis() - start);
            row.setSnapshot(toSnapshotJson(prepared, findings, raw, row.getConfidence(), row.getRetryCount()));
            contractReviewMapper.updateById(row);
        }
        if (row.getStatus() == ReviewStatus.NO_REPORT) {
            throw new LeaseException(ResultCodeEnum.REVIEW_NO_REPORT);
        }
        return row;
    }

    private void runStream(Long contractFileId, String idempotencyKey, SseEmitter emitter) {
        long start = System.currentTimeMillis();
        String key = normalizeKey(contractFileId, idempotencyKey);
        ContractReview existing = findByKey(key);
        ContractReview row;
        Prepared prepared;

        if (existing != null && existing.getStatus() != ReviewStatus.NO_REPORT) {
            // 幂等：同一键已经出了报告/已转人工，直接推 done，不重复调模型
            sendQuietly(emitter, "done", existing);
            emitter.complete();
            return;
        }

        if (existing != null) {
            int retryCount = existing.getRetryCount() == null ? 0 : existing.getRetryCount();
            if (retryCount >= auditProperties.getMaxRetry()) {
                sendQuietly(emitter, "error", Map.of(
                        "code", ResultCodeEnum.REVIEW_RETRY_EXCEEDED.getCode(),
                        "message", ResultCodeEnum.REVIEW_RETRY_EXCEEDED.getMessage()));
                emitter.complete();
                return;
            }
            emitStage(emitter, "extract", "从审核快照恢复正文（不重新抽取）");
            emitStage(emitter, "retrieve", "从审核快照恢复命中清单（不重新检索）");
            prepared = preparedFromSnapshot(existing);
            if (prepared == null) {
                // 老数据没有快照时退回实时抽取，仍受同一重试上限约束
                try {
                    ContractFile file = contractFileService.requireById(contractFileId);
                    String text = contractFileService.extractText(contractFileId);
                    prepared = new Prepared(file, text, clauseRetriever.retrieve(text));
                } catch (LeaseException e) {
                    sendBusinessError(emitter, e);
                    return;
                } catch (Exception e) {
                    log.error("审核流重试准备阶段失败 contractFileId={}", contractFileId, e);
                    sendQuietly(emitter, "error", Map.of(
                            "code", ResultCodeEnum.FAIL.getCode(),
                            "message", ResultCodeEnum.FAIL.getMessage()));
                    emitter.complete();
                    return;
                }
            }
            existing.setRetryCount(retryCount + 1);
            clearAttemptResult(existing);
            existing.setRuleHits(prepared.hits().size());
            existing.setModel(modelName);
            existing.setStatus(ReviewStatus.NO_REPORT);
            contractReviewMapper.updateById(existing);
            row = existing;
        } else {
            try {
                emitStage(emitter, "extract", "读取合同登记并抽取正文");
                ContractFile file = contractFileService.requireById(contractFileId);
                String text = contractFileService.extractText(contractFileId);
                emitStage(emitter, "retrieve", "检索风险条款规则库");
                List<ClauseHit> hits = clauseRetriever.retrieve(text);
                prepared = new Prepared(file, text, hits);
            } catch (LeaseException e) {
                // 704/706 与同步版一致：还没进入审核，不往 contract_review 留行
                sendBusinessError(emitter, e);
                return;
            } catch (Exception e) {
                log.error("审核流准备阶段失败 contractFileId={}", contractFileId, e);
                sendQuietly(emitter, "error", Map.of(
                        "code", ResultCodeEnum.FAIL.getCode(),
                        "message", ResultCodeEnum.FAIL.getMessage()));
                emitter.complete();
                return;
            }
            row = newRow(contractFileId, key, prepared);
            row.setSnapshot(toSnapshotJson(prepared, null, null, null, 0));
            try {
                contractReviewMapper.insert(row);
            } catch (DuplicateKeyException e) {
                ContractReview raced = findByKey(key);
                if (raced != null && raced.getStatus() != ReviewStatus.NO_REPORT) {
                    sendQuietly(emitter, "done", raced);
                } else {
                    sendQuietly(emitter, "error", Map.of(
                            "code", ResultCodeEnum.FAIL.getCode(),
                            "message", "并发提交冲突，请重试"));
                }
                emitter.complete();
                return;
            }
        }

        runStreamAttempt(row, prepared, start, emitter);
    }

    private void runStreamAttempt(ContractReview row, Prepared prepared, long start, SseEmitter emitter) {
        List<ReviewFinding> findings = null;
        String raw = null;
        boolean failed = false;
        try {
            emitStage(emitter, "model", "调用模型（规则命中 " + prepared.hits().size() + " 条），输出流式返回");
            StringBuilder rawBuilder = new StringBuilder();
            AtomicReference<Usage> usageRef = new AtomicReference<>();
            contractAuditChatClient.prompt()
                    .user(assemble(prepared.text(), prepared.hits()))
                    // 流式下 token 用量要上游在最后一个 chunk 里回传；显式打开 include_usage
                    .options(OpenAiChatOptions.builder().streamUsage(true).build())
                    .stream()
                    .chatResponse()
                    .doOnNext(response -> {
                        String delta = deltaOf(response);
                        if (delta != null && !delta.isEmpty()) {
                            rawBuilder.append(delta);
                            sendQuietly(emitter, "delta", Map.of("text", delta));
                        }
                        Usage usage = usageOf(response);
                        if (usage != null) usageRef.set(usage);
                    })
                    .blockLast(Duration.ofSeconds(STREAM_MODEL_TIMEOUT_SECONDS));

            raw = rawBuilder.toString();
            findings = parse(raw);
            BigDecimal confidence = confidence(findings, prepared.hits(), prepared.text());
            row.setStatus(lowConfidence(confidence) ? ReviewStatus.PENDING_MANUAL : ReviewStatus.REPORTED);
            row.setFindings(objectMapper.writeValueAsString(findings));
            row.setConfidence(confidence);
            Usage usage = usageRef.get();
            if (usage != null) {
                row.setPromptTokens(usage.getPromptTokens());
                row.setCompletionTokens(usage.getCompletionTokens());
            }
            row.setErrorMsg(null);
        } catch (Exception e) {
            log.error("审核流未产出报告 contractFileId={}", row.getContractFileId(), e);
            row.setStatus(ReviewStatus.NO_REPORT);
            row.setFindings(null);
            row.setConfidence(null);
            row.setPromptTokens(null);
            row.setCompletionTokens(null);
            row.setErrorMsg(brief(e));
            failed = true;
        } finally {
            row.setElapsedMs(System.currentTimeMillis() - start);
            row.setSnapshot(toSnapshotJson(prepared, findings, raw, row.getConfidence(), row.getRetryCount()));
        }

        boolean persisted = true;
        try {
            contractReviewMapper.updateById(row);
        } catch (Exception e) {
            log.error("审核流结果落库失败 reviewId={}", row.getId(), e);
            persisted = false;
        }

        // 无论落库成败都要给流一个终止事件，不能让客户端挂到超时
        if (!persisted) {
            sendQuietly(emitter, "error", Map.of(
                    "code", ResultCodeEnum.DATA_ERROR.getCode(),
                    "message", ResultCodeEnum.DATA_ERROR.getMessage()));
        } else if (failed) {
            sendQuietly(emitter, "error", Map.of(
                    "code", ResultCodeEnum.REVIEW_NO_REPORT.getCode(),
                    "message", ResultCodeEnum.REVIEW_NO_REPORT.getMessage(),
                    "elapsedMs", row.getElapsedMs()));
        } else {
            sendQuietly(emitter, "done", row);
        }
        emitter.complete();
    }

    private void sendBusinessError(SseEmitter emitter, LeaseException e) {
        sendQuietly(emitter, "error", Map.of(
                "code", e.getCode().getCode(),
                "message", e.getCode().getMessage()));
        emitter.complete();
    }

    private String normalizeKey(Long contractFileId, String idempotencyKey) {
        if (idempotencyKey != null && !idempotencyKey.isBlank()) return idempotencyKey.trim();
        return DEFAULT_KEY_PREFIX + contractFileId;
    }

    private ContractReview findByKey(String idempotencyKey) {
        return contractReviewMapper.selectOne(new LambdaQueryWrapper<ContractReview>()
                .eq(ContractReview::getIdempotencyKey, idempotencyKey));
    }

    private boolean lowConfidence(BigDecimal confidence) {
        BigDecimal threshold = auditProperties.getConfidenceThreshold();
        // NULL 不参与阈值判定：findings 为空（无风险点）是 REPORTED，没产出报告是 NO_REPORT；0 才是「出了但全不可信」
        return confidence != null && threshold != null && confidence.compareTo(threshold) < 0;
    }

    private void clearAttemptResult(ContractReview row) {
        row.setFindings(null);
        row.setConfidence(null);
        row.setPromptTokens(null);
        row.setCompletionTokens(null);
        row.setElapsedMs(null);
        row.setErrorMsg(null);
    }

    private String toSnapshotJson(Prepared prepared, List<ReviewFinding> findings, String raw,
                                  BigDecimal confidence, Integer retryCount) {
        try {
            return objectMapper.writeValueAsString(new ContractReviewSnapshot(
                    prepared.file().getId(),
                    prepared.text(),
                    prepared.hits(),
                    findings,
                    raw,
                    confidence,
                    auditProperties.getConfidenceThreshold(),
                    retryCount));
        } catch (Exception e) {
            log.warn("审核快照序列化失败 contractFileId={} reason={}", prepared.file().getId(), e.toString());
            return null;
        }
    }

    private void emitStage(SseEmitter emitter, String stage, String message) {
        sendQuietly(emitter, "stage", Map.of("stage", stage, "message", message));
    }

    /** 浏览器断开/流已关闭时 send 会抛异常；吞掉它让后台链路把报告落完，不因客户端走了产生半截无痕 */
    private void sendQuietly(SseEmitter emitter, String event, Object data) {
        try {
            emitter.send(SseEmitter.event().name(event).data(data, MediaType.APPLICATION_JSON));
        } catch (Exception e) {
            log.debug("SSE 推送跳过 event={} reason={}", event, e.toString());
        }
    }

    private static String deltaOf(ChatResponse response) {
        try {
            if (response == null || response.getResult() == null || response.getResult().getOutput() == null) {
                return null;
            }
            return response.getResult().getOutput().getText();
        } catch (Exception e) {
            return null;
        }
    }

    private static Usage usageOf(ChatResponse response) {
        try {
            if (response == null || response.getMetadata() == null) return null;
            Usage usage = response.getMetadata().getUsage();
            return usage != null && usage.getTotalTokens() != null && usage.getTotalTokens() > 0 ? usage : null;
        } catch (Exception e) {
            return null;
        }
    }

    /** 装配 = 正文 + 命中清单 + 输出契约。规则文本不写进系统提示，改规则不动代码 */
    private String assemble(String text, List<ClauseHit> hits) {
        String body = text.length() > MAX_BODY_CHARS ? text.substring(0, MAX_BODY_CHARS) : text;
        StringBuilder prompt = new StringBuilder()
                .append("合同正文（超过 ").append(MAX_BODY_CHARS).append(" 字已截断）：\n")
                .append(body).append("\n\n规则库命中的风险条款：\n");
        if (hits.isEmpty()) prompt.append("（无命中）\n");
        for (ClauseHit hit : hits) {
            prompt.append("- ruleId=").append(hit.ruleId())
                    .append(" 风险=").append(hit.risk())
                    .append(" 要点=").append(hit.title())
                    .append(" 原文片段=").append(hit.excerpt())
                    .append(" 依据=").append(hit.basis())
                    .append(" 建议=").append(hit.advice()).append('\n');
        }
        return prompt.append("""

                只输出一个 JSON 数组，不要解释文字、不要代码围栏。每个元素形如
                {"ruleId":"来自上面清单的编号；清单外你自己发现的填 extra","clause":"合同中那句原文，一字不改","risk":"高|中|低","reason":"为什么是风险","advice":"怎么改"}。
                指不出原文的风险就不要写。确实没有风险就输出 []。
                """).toString();
    }

    private List<ReviewFinding> parse(String content) throws Exception {
        String json = content == null ? "" : content.replace("```json", "").replace("```", "").trim();
        int begin = json.indexOf('[');
        int end = json.lastIndexOf(']');
        if (begin < 0 || end < begin) throw new IllegalStateException("模型返回里没有 JSON 数组，前 80 字: "
                + (json.length() > 80 ? json.substring(0, 80) : json));
        return objectMapper.readValue(json.substring(begin, end + 1), new TypeReference<List<ReviewFinding>>() {
        });
    }

    /**
     * 置信度不取模型自报的「我有 90% 把握」，而是算出来的：
     * 一条风险点只有「ruleId 在本次检索命中里」且「clause 能在正文里原样找到」才计依据。
     * 没有风险点时留 NULL——「没报风险」和「报的都不靠谱」是两回事，混成一个 0 会误导 b7 的阈值。
     */
    private BigDecimal confidence(List<ReviewFinding> findings, List<ClauseHit> hits, String text) {
        if (findings.isEmpty()) return null;
        List<String> hitIds = hits.stream().map(ClauseHit::ruleId).toList();
        long grounded = findings.stream()
                .filter(f -> hitIds.contains(f.ruleId()) && f.clause() != null && text.contains(f.clause()))
                .count();
        return BigDecimal.valueOf(grounded)
                .divide(BigDecimal.valueOf(findings.size()), 3, RoundingMode.HALF_UP);
    }

    /**
     * 失败原因串整条 cause 链，而不是只取根因。
     * 实测教训：只取根因时库里留下的是孤零零一句「ClosedChannelException」，
     * 看不出打到了哪个地址；「I/O error on POST request for http://…」在中层而不是根因上。
     */
    private static String brief(Throwable e) {
        StringBuilder chain = new StringBuilder();
        Throwable t = e;
        while (t != null && chain.length() < ERROR_MSG_MAX_CHARS) {
            if (chain.length() > 0) chain.append(" ← ");
            chain.append(t.getClass().getSimpleName());
            if (t.getMessage() != null) chain.append(": ").append(t.getMessage());
            t = t.getCause() == t ? null : t.getCause();
        }
        return chain.length() <= ERROR_MSG_MAX_CHARS ? chain.toString() : chain.substring(0, ERROR_MSG_MAX_CHARS);
    }
}

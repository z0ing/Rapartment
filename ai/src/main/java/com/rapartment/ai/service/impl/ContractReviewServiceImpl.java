package com.rapartment.ai.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.rapartment.ai.knowledge.ClauseHit;
import com.rapartment.ai.knowledge.ClauseRetriever;
import com.rapartment.ai.service.ContractFileService;
import com.rapartment.ai.service.ContractReviewService;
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

    @Autowired
    @Qualifier("reviewStreamExecutor")
    private TaskExecutor reviewStreamExecutor;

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

    @Override
    public ContractReview audit(Long contractFileId) {
        long start = System.currentTimeMillis();
        // 取不到合同(704)与抽不出正文(706)直接抛，不生成报告行：那两种情况根本没进入审核
        ContractFile file = contractFileService.requireById(contractFileId);
        String text = contractFileService.extractText(contractFileId);
        List<ClauseHit> hits = clauseRetriever.retrieve(text);

        ContractReview row = new ContractReview();
        row.setContractFileId(file.getId());
        row.setRuleHits(hits.size());
        row.setModel(modelName);
        try {
            ChatResponse response = contractAuditChatClient.prompt()
                    .user(assemble(text, hits))
                    .call()
                    .chatResponse();
            List<ReviewFinding> findings = parse(response.getResult().getOutput().getText());
            row.setStatus(ReviewStatus.REPORTED);
            row.setFindings(objectMapper.writeValueAsString(findings));
            row.setConfidence(confidence(findings, hits, text));
            Usage usage = response.getMetadata().getUsage();
            if (usage != null) {
                row.setPromptTokens(usage.getPromptTokens());
                row.setCompletionTokens(usage.getCompletionTokens());
            }
        } catch (Exception e) {
            // 上游报错、返回不带 JSON、JSON 不合规都落这里。堆栈进日志，库里只留一句原因
            log.error("合同审核未产出报告 contractFileId={}", contractFileId, e);
            row.setStatus(ReviewStatus.NO_REPORT);
            row.setErrorMsg(brief(e));
        } finally {
            row.setElapsedMs(System.currentTimeMillis() - start);
            contractReviewMapper.insert(row);   // 成败都留痕：b7 的重试次数与 b8 的三数全吃这行
        }
        if (row.getStatus() == ReviewStatus.NO_REPORT) throw new LeaseException(ResultCodeEnum.REVIEW_NO_REPORT);
        return row;
    }

    /**
     * 流式版本：事件契约固定四种——stage（阶段进度）、delta（模型增量文本）、done（落库后的报告行）、
     * error（业务码，不透堆栈）。模型走 stream()，但解析/置信度/落库复用同步版同一套私有方法，
     * 避免「同步链改了、流式链忘了改」两套口径。
     */
    @Override
    public List<ContractReview> listByContract(Long contractFileId) {
        return contractReviewMapper.selectList(new LambdaQueryWrapper<ContractReview>()
                .eq(ContractReview::getContractFileId, contractFileId)
                .orderByDesc(ContractReview::getId));
    }

    @Override
    public SseEmitter auditStream(Long contractFileId) {
        SseEmitter emitter = new SseEmitter(STREAM_TIMEOUT_MS);
        emitter.onTimeout(emitter::complete);
        try {
            reviewStreamExecutor.execute(() -> runStream(contractFileId, emitter));
        } catch (Exception e) {
            sendQuietly(emitter, "error", Map.of(
                    "code", ResultCodeEnum.FAIL.getCode(),
                    "message", "审核流排队已满，请稍后再试"));
            emitter.complete();
        }
        return emitter;
    }

    private void runStream(Long contractFileId, SseEmitter emitter) {
        long start = System.currentTimeMillis();
        ContractFile file;
        String text;
        List<ClauseHit> hits;
        try {
            emitStage(emitter, "extract", "读取合同登记并抽取正文");
            file = contractFileService.requireById(contractFileId);
            text = contractFileService.extractText(contractFileId);
            emitStage(emitter, "retrieve", "检索风险条款规则库");
            hits = clauseRetriever.retrieve(text);
        } catch (LeaseException e) {
            // 704/706 与同步版一致：还没进入审核，不往 contract_review 留行
            sendQuietly(emitter, "error", Map.of(
                    "code", e.getCode().getCode(),
                    "message", e.getCode().getMessage()));
            emitter.complete();
            return;
        } catch (Exception e) {
            log.error("审核流准备阶段失败 contractFileId={}", contractFileId, e);
            sendQuietly(emitter, "error", Map.of(
                    "code", ResultCodeEnum.FAIL.getCode(),
                    "message", ResultCodeEnum.FAIL.getMessage()));
            emitter.complete();
            return;
        }

        ContractReview row = new ContractReview();
        row.setContractFileId(file.getId());
        row.setRuleHits(hits.size());
        row.setModel(modelName);
        boolean failed = false;
        try {
            emitStage(emitter, "model", "调用模型（规则命中 " + hits.size() + " 条），输出流式返回");
            StringBuilder raw = new StringBuilder();
            AtomicReference<Usage> usageRef = new AtomicReference<>();
            contractAuditChatClient.prompt()
                    .user(assemble(text, hits))
                    // 流式下 token 用量要上游在最后一个 chunk 里回传；显式打开 include_usage
                    .options(OpenAiChatOptions.builder().streamUsage(true).build())
                    .stream()
                    .chatResponse()
                    .doOnNext(response -> {
                        String delta = deltaOf(response);
                        if (delta != null && !delta.isEmpty()) {
                            raw.append(delta);
                            sendQuietly(emitter, "delta", Map.of("text", delta));
                        }
                        Usage usage = usageOf(response);
                        if (usage != null) usageRef.set(usage);
                    })
                    .blockLast(Duration.ofSeconds(STREAM_MODEL_TIMEOUT_SECONDS));

            List<ReviewFinding> findings = parse(raw.toString());
            row.setStatus(ReviewStatus.REPORTED);
            row.setFindings(objectMapper.writeValueAsString(findings));
            row.setConfidence(confidence(findings, hits, text));
            Usage usage = usageRef.get();
            if (usage != null) {
                row.setPromptTokens(usage.getPromptTokens());
                row.setCompletionTokens(usage.getCompletionTokens());
            }
        } catch (Exception e) {
            log.error("审核流未产出报告 contractFileId={}", contractFileId, e);
            row.setStatus(ReviewStatus.NO_REPORT);
            row.setErrorMsg(brief(e));
            failed = true;
        } finally {
            row.setElapsedMs(System.currentTimeMillis() - start);
            contractReviewMapper.insert(row);
        }

        if (failed) {
            sendQuietly(emitter, "error", Map.of(
                    "code", ResultCodeEnum.REVIEW_NO_REPORT.getCode(),
                    "message", ResultCodeEnum.REVIEW_NO_REPORT.getMessage(),
                    "elapsedMs", row.getElapsedMs()));
        } else {
            sendQuietly(emitter, "done", row);
        }
        emitter.complete();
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

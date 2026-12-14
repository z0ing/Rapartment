package com.rapartment.ai.service.impl;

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
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Service
public class ContractReviewServiceImpl implements ContractReviewService {

    private static final Logger log = LoggerFactory.getLogger(ContractReviewServiceImpl.class);

    /** 送进模型的正文上限：样本才 229 字用不到，这条是给几十页的真实合同设的闸 */
    private static final int MAX_BODY_CHARS = 6000;
    /** error_msg 列是 varchar(512)，留点余量 */
    private static final int ERROR_MSG_MAX_CHARS = 480;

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

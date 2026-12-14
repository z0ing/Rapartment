package com.rapartment.ai.knowledge;

import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

/**
 * 条款检索：把合同正文切成句段，逐条规则做词面命中或正则命中。
 * 没有引号里的「语义相似度」是刻意的——条款风险点本来就写在字面上，
 * 先把可解释、可复现的这条路跑通，漏检率交给 b8 的评测集去量。
 */
@Component
public class ClauseRetriever {

    private static final Logger log = LoggerFactory.getLogger(ClauseRetriever.class);

    private static final int MAX_EXCERPTS_PER_RULE = 3;
    private static final int EXCERPT_MAX_CHARS = 160;
    private static final List<String> RISK_ORDER = List.of("高", "中", "低");

    private final List<ClauseRule> rules;
    private final Map<String, Pattern> patterns = new HashMap<>();

    public ClauseRetriever(ClauseRuleProperties properties) {
        this.rules = List.copyOf(properties.getRules());
    }

    /**
     * 规则库是外部配置，所以这里当边界来校：正则写错、或一条规则既没关键词又没正则
     * （等于永远命中不了）都在启动时炸掉，而不是等线上悄悄漏检。
     */
    @PostConstruct
    public void validateRules() {
        for (ClauseRule rule : rules) {
            boolean hasKeyword = rule.getKeywords() != null && !rule.getKeywords().isEmpty();
            boolean hasPattern = rule.getPattern() != null && !rule.getPattern().isBlank();
            if (rule.getId() == null || rule.getId().isBlank()) {
                throw new IllegalStateException("clause-rules.yml 存在没有 id 的规则");
            }
            if (!hasKeyword && !hasPattern) {
                throw new IllegalStateException("规则 " + rule.getId() + " 既无 keywords 又无 pattern，永远不会命中");
            }
            if (hasPattern) {
                try {
                    patterns.put(rule.getId(), Pattern.compile(rule.getPattern()));
                } catch (PatternSyntaxException e) {
                    throw new IllegalStateException("规则 " + rule.getId() + " 的 pattern 不是合法正则: " + rule.getPattern(), e);
                }
            }
        }
        log.info("条款规则库装载完成，共 {} 条，其中正则 {} 条", rules.size(), patterns.size());
    }

    public List<ClauseHit> retrieve(String contractText) {
        List<String> segments = Arrays.stream(contractText.split("[\\n。；;]+"))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();
        List<ClauseHit> hits = new ArrayList<>();
        for (ClauseRule rule : rules) {
            int taken = 0;
            for (String segment : segments) {
                if (taken >= MAX_EXCERPTS_PER_RULE) break;
                if (!matches(rule, segment)) continue;
                hits.add(new ClauseHit(rule.getId(), rule.getTitle(), rule.getRisk(), excerpt(segment),
                        rule.getBasis(), rule.getAdvice()));
                taken++;
            }
        }
        return hits.stream()
                .sorted(Comparator.comparingInt(h -> riskRank(h.risk())))
                .toList();
    }

    /** 目录：给引擎侧先看库里有哪些条目、再决定检索什么。risk 传空则返回全部 */
    public List<ClauseRule> catalog(String risk) {
        if (risk == null || risk.isBlank()) return rules;
        String want = risk.trim();
        return rules.stream().filter(r -> want.equals(r.getRisk())).toList();
    }

    private boolean matches(ClauseRule rule, String segment) {
        if (rule.getKeywords() != null) {
            String lower = segment.toLowerCase(Locale.ROOT);
            for (String keyword : rule.getKeywords()) {
                if (keyword != null && !keyword.isBlank() && lower.contains(keyword.toLowerCase(Locale.ROOT))) return true;
            }
        }
        Pattern pattern = patterns.get(rule.getId());
        return pattern != null && pattern.matcher(segment).find();
    }

    private static int riskRank(String risk) {
        int index = RISK_ORDER.indexOf(risk);
        return index < 0 ? RISK_ORDER.size() : index;
    }

    /** 只截断不改写：命中的原文要能一字不差地回指到合同 */
    private static String excerpt(String segment) {
        return segment.length() <= EXCERPT_MAX_CHARS ? segment : segment.substring(0, EXCERPT_MAX_CHARS) + "…";
    }
}

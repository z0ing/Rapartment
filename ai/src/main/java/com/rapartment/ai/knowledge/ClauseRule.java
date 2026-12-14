package com.rapartment.ai.knowledge;

import lombok.Data;

import java.util.List;

/**
 * 一条风险条款规则，来自 clause-rules.yml。
 * keywords 是词面判定，pattern 补关键词抓不住的形式（如「每日按 5%」这种带数字的比例）。
 */
@Data
public class ClauseRule {
    private String id;
    private String title;
    /** 高 / 中 / 低，排序用 */
    private String risk;
    private List<String> keywords;
    private String pattern;
    /** 依据要点，交给模型引用，不由模型自己编 */
    private String basis;
    private String advice;
}

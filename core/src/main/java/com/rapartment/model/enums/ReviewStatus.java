package com.rapartment.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;

/**
 * 审核报告的结果态。b7 扩号段：低置信转人工与人工结论独立成态，不与「有没有出报告」混用。
 */
public enum ReviewStatus implements BaseEnum {

    REPORTED(1, "审核成功"),
    NO_REPORT(2, "未产出报告"),
    PENDING_MANUAL(3, "待人工"),
    APPROVED(4, "人工通过"),
    REJECTED(5, "人工驳回");

    @EnumValue
    @JsonValue
    private Integer code;
    private String name;

    ReviewStatus(Integer code, String name) {
        this.code = code;
        this.name = name;
    }

    @Override
    public Integer getCode() {
        return this.code;
    }

    @Override
    public String getName() {
        return this.name;
    }
}

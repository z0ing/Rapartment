package com.rapartment.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;

/**
 * 审核报告的结果态。只有两态是刻意的：模型有没有交出可解析的报告，是机器能自证的；
 * 「低置信转人工」的待人工/通过/驳回属 b7，等那条链落地再扩号段，不在这里预占。
 */
public enum ReviewStatus implements BaseEnum {

    REPORTED(1, "审核成功"),
    NO_REPORT(2, "未产出报告");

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

package com.rapartment.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;

/**
 * 租约状态机。7 个态取自 lease_agreement.status 的库表注释，不是自创口径。
 * 合法流转集中在 canTransferTo，非法跳转在 Service 层就挡住，不靠数据库约束。
 */
public enum LeaseStatus implements BaseEnum {

    PENDING_SIGN(1, "签约待确认"),
    SIGNED(2, "已签约"),
    CANCELLED(3, "已取消"),
    EXPIRED(4, "已到期"),
    CHECKOUT_PENDING(5, "退租待确认"),
    CHECKED_OUT(6, "已退租"),
    RENEW_PENDING(7, "续约待确认");

    @EnumValue
    @JsonValue
    private Integer code;
    private String name;

    LeaseStatus(Integer code, String name) {
        this.code = code;
        this.name = name;
    }

    public boolean canTransferTo(LeaseStatus target) {
        return switch (this) {
            case PENDING_SIGN -> target == SIGNED || target == CANCELLED;
            case SIGNED -> target == EXPIRED || target == CHECKOUT_PENDING || target == RENEW_PENDING;
            case CHECKOUT_PENDING -> target == CHECKED_OUT || target == SIGNED;
            case EXPIRED -> target == CHECKED_OUT || target == RENEW_PENDING;
            case RENEW_PENDING -> target == SIGNED || target == EXPIRED;
            case CANCELLED, CHECKED_OUT -> false;
        };
    }

    /** 仍在占用房间的在途租约，用于「同一房间不得重复签约」的校验 */
    public boolean isOccupying() {
        return this == PENDING_SIGN || this == SIGNED || this == CHECKOUT_PENDING || this == RENEW_PENDING;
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

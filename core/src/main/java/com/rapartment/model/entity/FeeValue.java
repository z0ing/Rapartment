package com.rapartment.model.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("fee_value")
public class FeeValue extends BaseEntity {
    private String name;
    private String unit;
    private Long feeKeyId;
}
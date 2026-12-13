package com.rapartment.model.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName(value = "payment_type")   // 类 ↔ 表
public class PaymentType extends BaseEntity{

    private String name;        // 驼峰自动映射下划线列

    private String payMonthCount;

    private String additionalInfo;

}

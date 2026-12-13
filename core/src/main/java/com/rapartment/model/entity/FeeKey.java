package com.rapartment.model.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("fee_key")
public class FeeKey extends BaseEntity {
    private String name;
}
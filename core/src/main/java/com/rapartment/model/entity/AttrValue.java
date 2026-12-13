package com.rapartment.model.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("attr_value")
public class AttrValue extends BaseEntity {
    private String name;
    private Long attrKeyId;
}

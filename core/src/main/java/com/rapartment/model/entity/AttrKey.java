package com.rapartment.model.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("attr_key")
public class AttrKey extends BaseEntity {
    private String name;
}

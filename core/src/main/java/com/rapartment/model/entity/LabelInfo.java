package com.rapartment.model.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.rapartment.model.enums.ItemType;
import lombok.Data;

@Data
@TableName("label_info")
public class LabelInfo extends BaseEntity{
    public ItemType type;
    public String name;
}

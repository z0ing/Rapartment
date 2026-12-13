package com.rapartment.model.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.rapartment.model.enums.ItemType;
import lombok.Data;

@Data
@TableName("facility_info")
public class FacilityInfo extends BaseEntity{
    public ItemType type;
    public String name;
    public String icon;
}

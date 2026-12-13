package com.rapartment.model.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("district_info")
public class DistrictInfo extends BaseEntity{
    public String name;
    public Integer cityId;
}

package com.rapartment.model.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("province_info")
public class ProvinceInfo extends BaseEntity{
    public String name;
}

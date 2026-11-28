package com.rapartment.model.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("city_info")
public class CityInfo extends BaseEntity{
    public String name;
    public Integer provinceId;
}

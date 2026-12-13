package com.rapartment.model.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("lease_term")
public class LeaseTerm extends BaseEntity {
    private Integer monthCount;
    private String unit;
}

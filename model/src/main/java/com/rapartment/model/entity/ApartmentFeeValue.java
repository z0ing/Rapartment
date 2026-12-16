package com.rapartment.model.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("apartment_fee_value")
public class ApartmentFeeValue extends BaseEntity {
    private Long apartmentId;
    private Long feeValueId;
}

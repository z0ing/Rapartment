package com.rapartment.model.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("apartment_label")
public class ApartmentLabel extends BaseEntity {
    private Long apartmentId;
    private Long labelId;
}

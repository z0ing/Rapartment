package com.rapartment.model.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("apartment_facility")
public class ApartmentFacility extends BaseEntity {
    private Long apartmentId;
    private Long facilityId;
}

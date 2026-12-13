package com.rapartment.model.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.rapartment.model.enums.ReleaseStatus;
import lombok.Data;

import java.math.BigDecimal;

@Data
@TableName("room_info")
public class RoomInfo extends BaseEntity {
    private String roomNumber;
    private BigDecimal rent;
    private Long apartmentId;
    private ReleaseStatus isRelease;
}

package com.rapartment.model.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("room_facility")
public class RoomFacility extends BaseEntity {
    private Long roomId;
    private Long facilityId;
}

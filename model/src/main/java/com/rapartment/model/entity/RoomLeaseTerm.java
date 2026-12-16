package com.rapartment.model.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("room_lease_term")
public class RoomLeaseTerm extends BaseEntity {
    private Long roomId;
    private Long leaseTermId;
}

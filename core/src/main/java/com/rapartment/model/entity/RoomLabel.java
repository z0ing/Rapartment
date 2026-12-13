package com.rapartment.model.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("room_label")
public class RoomLabel extends BaseEntity {
    private Long roomId;
    private Long labelId;
}

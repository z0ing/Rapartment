package com.rapartment.model.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("room_attr_value")
public class RoomAttrValue extends BaseEntity {
    private Long roomId;
    private Long attrValueId;
}

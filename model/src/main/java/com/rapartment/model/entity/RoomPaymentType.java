package com.rapartment.model.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("room_payment_type")
public class RoomPaymentType extends BaseEntity {
    private Long roomId;
    private Long paymentTypeId;
}

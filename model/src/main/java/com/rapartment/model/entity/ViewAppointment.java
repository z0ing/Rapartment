package com.rapartment.model.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.rapartment.model.enums.AppointmentStatus;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("view_appointment")
public class ViewAppointment extends BaseEntity {
    private Long userId;
    private String name;
    private String phone;
    private Long apartmentId;
    /** timestamp ↔ LocalDateTime；连接串 serverTimezone=GMT%2b8，读写同一时区 */
    private LocalDateTime appointmentTime;
    private String additionalInfo;
    private AppointmentStatus appointmentStatus;
}

package com.rapartment.web.app.vo.appointment;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.rapartment.model.enums.AppointmentStatus;
import com.rapartment.web.app.vo.graph.GraphVo;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class AppointmentItemVo {
    private Long id;
    private String apartmentName;
    private List<GraphVo> graphVoList;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime appointmentTime;
    private AppointmentStatus appointmentStatus;
}

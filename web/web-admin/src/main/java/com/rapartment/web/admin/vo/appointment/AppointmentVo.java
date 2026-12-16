package com.rapartment.web.admin.vo.appointment;

import com.rapartment.model.entity.ApartmentInfo;
import com.rapartment.model.entity.ViewAppointment;
import lombok.Data;

@Data
public class AppointmentVo extends ViewAppointment {
    private ApartmentInfo apartmentInfo;
}

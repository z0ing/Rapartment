package com.rapartment.web.app.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.rapartment.model.entity.ViewAppointment;
import com.rapartment.web.app.vo.appointment.AppointmentItemVo;

import java.util.List;

public interface ViewAppointmentService extends IService<ViewAppointment> {

    void saveOrUpdateAppointment(ViewAppointment appointment, Long userId);

    void cancel(Long id, Long userId);

    List<AppointmentItemVo> listItem(Long userId);
}

package com.rapartment.web.admin.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.rapartment.model.entity.ViewAppointment;
import com.rapartment.model.enums.AppointmentStatus;
import com.rapartment.web.admin.vo.appointment.AppointmentQueryVo;
import com.rapartment.web.admin.vo.appointment.AppointmentVo;

public interface ViewAppointmentService extends IService<ViewAppointment> {

    IPage<AppointmentVo> pageItem(Page<AppointmentVo> page, AppointmentQueryVo queryVo);

    void updateStatus(Long id, AppointmentStatus status);
}

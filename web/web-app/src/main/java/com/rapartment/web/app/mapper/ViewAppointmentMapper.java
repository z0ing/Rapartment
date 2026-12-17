package com.rapartment.web.app.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.rapartment.model.entity.ViewAppointment;
import com.rapartment.web.app.vo.appointment.AppointmentItemVo;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface ViewAppointmentMapper extends BaseMapper<ViewAppointment> {

    List<AppointmentItemVo> listItem(@Param("userId") Long userId);
}

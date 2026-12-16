package com.rapartment.web.admin.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.rapartment.model.entity.ViewAppointment;
import com.rapartment.web.admin.vo.appointment.AppointmentQueryVo;
import com.rapartment.web.admin.vo.appointment.AppointmentVo;
import org.apache.ibatis.annotations.Param;

public interface ViewAppointmentMapper extends BaseMapper<ViewAppointment> {

    IPage<AppointmentVo> pageItem(Page<AppointmentVo> page, @Param("queryVo") AppointmentQueryVo queryVo);
}

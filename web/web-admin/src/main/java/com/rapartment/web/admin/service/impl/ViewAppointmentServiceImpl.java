package com.rapartment.web.admin.service.impl;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.rapartment.common.exception.LeaseException;
import com.rapartment.common.result.ResultCodeEnum;
import com.rapartment.model.entity.ViewAppointment;
import com.rapartment.model.enums.AppointmentStatus;
import com.rapartment.web.admin.mapper.ViewAppointmentMapper;
import com.rapartment.web.admin.service.ViewAppointmentService;
import com.rapartment.web.admin.vo.appointment.AppointmentQueryVo;
import com.rapartment.web.admin.vo.appointment.AppointmentVo;
import org.springframework.stereotype.Service;

@Service
public class ViewAppointmentServiceImpl extends ServiceImpl<ViewAppointmentMapper, ViewAppointment>
        implements ViewAppointmentService {

    @Override
    public IPage<AppointmentVo> pageItem(Page<AppointmentVo> page, AppointmentQueryVo queryVo) {
        return baseMapper.pageItem(page, queryVo);
    }

    @Override
    public void updateStatus(Long id, AppointmentStatus status) {
        // UpdateWrapper 条件更新：影响 0 行说明 id 不存在或被并发改过，不静默成功
        boolean updated = this.update(new LambdaUpdateWrapper<ViewAppointment>()
                .eq(ViewAppointment::getId, id)
                .set(ViewAppointment::getAppointmentStatus, status));
        if (!updated) {
            throw new LeaseException(ResultCodeEnum.DATA_ERROR);
        }
    }
}

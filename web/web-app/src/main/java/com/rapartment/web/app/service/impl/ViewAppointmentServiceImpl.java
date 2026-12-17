package com.rapartment.web.app.service.impl;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.rapartment.common.exception.LeaseException;
import com.rapartment.common.result.ResultCodeEnum;
import com.rapartment.model.entity.ViewAppointment;
import com.rapartment.model.enums.AppointmentStatus;
import com.rapartment.web.app.mapper.ViewAppointmentMapper;
import com.rapartment.web.app.service.ViewAppointmentService;
import com.rapartment.web.app.vo.appointment.AppointmentItemVo;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;

@Service
public class ViewAppointmentServiceImpl extends ServiceImpl<ViewAppointmentMapper, ViewAppointment>
        implements ViewAppointmentService {

    @Override
    @Transactional
    public void saveOrUpdateAppointment(ViewAppointment appointment, Long userId) {
        if (appointment.getApartmentId() == null || appointment.getAppointmentTime() == null) {
            throw new LeaseException(ResultCodeEnum.PARAM_ERROR);
        }
        appointment.setUserId(userId);

        if (appointment.getId() == null) {
            appointment.setAppointmentStatus(AppointmentStatus.PENDING);
            this.save(appointment);
            return;
        }

        ViewAppointment db = this.getById(appointment.getId());
        if (db == null || !Objects.equals(db.getUserId(), userId)) {
            // 别人的预约单对当前用户等同不存在
            throw new LeaseException(ResultCodeEnum.DATA_ERROR);
        }
        // 状态只能由 cancel 改，编辑接口不允许顺带改状态
        appointment.setAppointmentStatus(db.getAppointmentStatus());
        this.updateById(appointment);
    }

    @Override
    @Transactional
    public void cancel(Long id, Long userId) {
        ViewAppointment db = this.getById(id);
        if (db == null || !Objects.equals(db.getUserId(), userId)) {
            throw new LeaseException(ResultCodeEnum.DATA_ERROR);
        }
        boolean moved = this.update(new LambdaUpdateWrapper<ViewAppointment>()
                .eq(ViewAppointment::getId, id)
                .eq(ViewAppointment::getAppointmentStatus, AppointmentStatus.PENDING)
                .set(ViewAppointment::getAppointmentStatus, AppointmentStatus.CANCELLED));
        if (!moved) {
            // 已取消/已看房的单子不能再取消
            throw new LeaseException(ResultCodeEnum.DATA_ERROR);
        }
    }

    @Override
    public List<AppointmentItemVo> listItem(Long userId) {
        return baseMapper.listItem(userId);
    }
}

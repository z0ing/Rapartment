package com.rapartment.web.admin.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.rapartment.common.exception.LeaseException;
import com.rapartment.common.result.ResultCodeEnum;
import com.rapartment.model.entity.LeaseAgreement;
import com.rapartment.model.entity.RoomInfo;
import com.rapartment.model.enums.LeaseSourceType;
import com.rapartment.model.enums.LeaseStatus;
import com.rapartment.web.admin.mapper.LeaseAgreementMapper;
import com.rapartment.web.admin.mapper.RoomInfoMapper;
import com.rapartment.web.admin.service.LeaseAgreementService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

@Slf4j
@Service
public class LeaseAgreementServiceImpl extends ServiceImpl<LeaseAgreementMapper, LeaseAgreement> implements LeaseAgreementService {

    @Autowired
    private RoomInfoMapper roomInfoMapper;

    @Override
    @Transactional
    public Long saveAgreement(LeaseAgreement agreement) {
        if (agreement.getRoomId() == null || agreement.getApartmentId() == null) {
            throw new LeaseException(ResultCodeEnum.PARAM_ERROR);
        }
        // 种子数据里 id=1 那条就是反例：结束 2019-12-30 早于开始 2020-12-29，这道校验当场拦下
        LocalDate start = agreement.getLeaseStartDate(), end = agreement.getLeaseEndDate();
        if (start == null || end == null || !end.isAfter(start)) {
            throw new LeaseException(ResultCodeEnum.PARAM_ERROR);
        }

        RoomInfo room = roomInfoMapper.selectById(agreement.getRoomId());
        if (room == null || !Objects.equals(room.getApartmentId(), agreement.getApartmentId())) {
            throw new LeaseException(ResultCodeEnum.DATA_ERROR);
        }

        List<Integer> occupying = Arrays.stream(LeaseStatus.values())
                .filter(LeaseStatus::isOccupying).map(LeaseStatus::getCode).toList();
        Long running = this.baseMapper.selectCount(new LambdaQueryWrapper<LeaseAgreement>()
                .eq(LeaseAgreement::getRoomId, agreement.getRoomId())
                .in(LeaseAgreement::getStatus, occupying));
        if (running != null && running > 0) {
            throw new LeaseException(ResultCodeEnum.REPEAT_SUBMIT);
        }

        agreement.setId(null);
        agreement.setStatus(LeaseStatus.PENDING_SIGN);
        agreement.setSourceType(LeaseSourceType.NEW);
        this.save(agreement);
        return agreement.getId();
    }

    @Override
    @Transactional
    public void transferStatus(Long id, LeaseStatus target) {
        LeaseAgreement db = this.getById(id);
        if (db == null) {
            throw new LeaseException(ResultCodeEnum.DATA_ERROR);
        }
        LeaseStatus from = db.getStatus();
        if (from == null || !from.canTransferTo(target)) {
            log.warn("非法状态流转被拒绝 leaseId={} {} -> {}", id, from, target);
            throw new LeaseException(ResultCodeEnum.PARAM_ERROR);
        }
        // 校验之外还要带条件更新：库里当前状态仍是 from 才改得动，否则说明并发下已被别人改过
        boolean moved = this.update(new LambdaUpdateWrapper<LeaseAgreement>()
                .eq(LeaseAgreement::getId, id)
                .eq(LeaseAgreement::getStatus, from)
                .set(LeaseAgreement::getStatus, target));
        if (!moved) {
            throw new LeaseException(ResultCodeEnum.REPEAT_SUBMIT);
        }
        log.info("租约状态流转成功 leaseId={} {} -> {}", id, from, target);
    }

    @Override
    public int scanExpired() {
        int rows = this.baseMapper.update(null, new LambdaUpdateWrapper<LeaseAgreement>()
                .eq(LeaseAgreement::getStatus, LeaseStatus.SIGNED)
                .lt(LeaseAgreement::getLeaseEndDate, LocalDate.now())
                .set(LeaseAgreement::getStatus, LeaseStatus.EXPIRED));
        log.info("租约到期扫描完成，影响 {} 行", rows);
        return rows;
    }
}

package com.rapartment.web.app.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.rapartment.model.entity.PaymentType;
import com.rapartment.model.entity.RoomPaymentType;
import com.rapartment.web.app.mapper.PaymentTypeMapper;
import com.rapartment.web.app.mapper.RoomPaymentTypeMapper;
import com.rapartment.web.app.service.PaymentTypeService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;

@Service
public class PaymentTypeServiceImpl implements PaymentTypeService {

    @Autowired
    private PaymentTypeMapper paymentTypeMapper;
    @Autowired
    private RoomPaymentTypeMapper roomPaymentTypeMapper;

    @Override
    public List<PaymentType> listAll() {
        return paymentTypeMapper.selectList(null);
    }

    @Override
    public List<PaymentType> listByRoomId(Long roomId) {
        List<Long> paymentTypeIds = roomPaymentTypeMapper.selectList(new LambdaQueryWrapper<RoomPaymentType>()
                        .eq(RoomPaymentType::getRoomId, roomId))
                .stream().map(RoomPaymentType::getPaymentTypeId).toList();
        return paymentTypeIds.isEmpty()
                ? Collections.emptyList()
                : paymentTypeMapper.selectBatchIds(paymentTypeIds);
    }
}

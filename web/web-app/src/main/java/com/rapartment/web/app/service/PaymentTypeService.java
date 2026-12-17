package com.rapartment.web.app.service;

import com.rapartment.model.entity.PaymentType;

import java.util.List;

public interface PaymentTypeService {

    List<PaymentType> listAll();

    List<PaymentType> listByRoomId(Long roomId);
}

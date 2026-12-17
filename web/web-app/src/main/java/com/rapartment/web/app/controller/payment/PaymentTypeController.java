package com.rapartment.web.app.controller.payment;

import com.rapartment.common.result.Result;
import com.rapartment.model.entity.PaymentType;
import com.rapartment.web.app.service.PaymentTypeService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/app/payment")
public class PaymentTypeController {

    @Autowired
    private PaymentTypeService paymentTypeService;

    @GetMapping("list")
    public Result<List<PaymentType>> list() {
        return Result.ok(paymentTypeService.listAll());
    }

    @GetMapping("listByRoomId")
    public Result<List<PaymentType>> listByRoomId(@RequestParam Long id) {
        return Result.ok(paymentTypeService.listByRoomId(id));
    }
}

package com.rapartment.web.app.controller.appointment;

import com.rapartment.common.login.LoginUserHolder;
import com.rapartment.common.result.Result;
import com.rapartment.model.entity.ViewAppointment;
import com.rapartment.web.app.service.ViewAppointmentService;
import com.rapartment.web.app.vo.appointment.AppointmentItemVo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/app/appointment")
public class ViewAppointmentController {

    @Autowired
    private ViewAppointmentService viewAppointmentService;

    @PostMapping("saveOrUpdate")
    public Result<Void> saveOrUpdate(@RequestBody ViewAppointment appointment) {
        viewAppointmentService.saveOrUpdateAppointment(appointment, LoginUserHolder.getLoginUser().getUserId());
        return Result.ok();
    }

    @PostMapping("cancel")
    public Result<Void> cancel(@RequestParam Long id) {
        viewAppointmentService.cancel(id, LoginUserHolder.getLoginUser().getUserId());
        return Result.ok();
    }

    @GetMapping("listItem")
    public Result<List<AppointmentItemVo>> listItem() {
        return Result.ok(viewAppointmentService.listItem(LoginUserHolder.getLoginUser().getUserId()));
    }
}

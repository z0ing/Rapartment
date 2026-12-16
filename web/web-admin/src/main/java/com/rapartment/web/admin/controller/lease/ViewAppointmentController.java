package com.rapartment.web.admin.controller.lease;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.rapartment.model.enums.AppointmentStatus;
import com.rapartment.web.admin.service.ViewAppointmentService;
import com.rapartment.web.admin.vo.appointment.AppointmentQueryVo;
import com.rapartment.web.admin.vo.appointment.AppointmentVo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/admin/appointment")
public class ViewAppointmentController {

    @Autowired
    private ViewAppointmentService viewAppointmentService;

    @GetMapping("page")
    public IPage<AppointmentVo> page(@RequestParam long current,
                                     @RequestParam long size,
                                     AppointmentQueryVo queryVo) {
        return viewAppointmentService.pageItem(new Page<>(current, size), queryVo);
    }

    @PostMapping("updateStatusById")
    public void updateStatusById(@RequestParam Long id, @RequestParam AppointmentStatus status) {
        viewAppointmentService.updateStatus(id, status);
    }
}

package com.rapartment.web.admin.vo.appointment;

import lombok.Data;

@Data
public class AppointmentQueryVo {
    private Long provinceId;
    private Long cityId;
    private Long districtId;
    private Long apartmentId;
    private String name;
    private String phone;
}

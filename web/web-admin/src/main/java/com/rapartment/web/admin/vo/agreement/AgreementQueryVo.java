package com.rapartment.web.admin.vo.agreement;

import lombok.Data;

@Data
public class AgreementQueryVo {
    private Long provinceId;
    private Long cityId;
    private Long districtId;
    private Long apartmentId;
    private String roomNumber;
    private String name;
    private String phone;
}

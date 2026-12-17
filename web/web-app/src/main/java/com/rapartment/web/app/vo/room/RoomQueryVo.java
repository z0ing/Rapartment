package com.rapartment.web.app.vo.room;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class RoomQueryVo {
    private Long provinceId;
    private Long cityId;
    private Long districtId;
    private BigDecimal minRent;
    private BigDecimal maxRent;
    private Long paymentTypeId;
    /** 只接受 asc / desc，XML 里靠条件表达式白名单校验后再拼接 */
    private String orderType;
}

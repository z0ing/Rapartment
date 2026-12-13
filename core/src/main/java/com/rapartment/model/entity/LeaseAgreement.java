package com.rapartment.model.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.rapartment.model.enums.LeaseSourceType;
import com.rapartment.model.enums.LeaseStatus;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
@TableName("lease_agreement")
public class LeaseAgreement extends BaseEntity {
    private String phone;
    private String name;
    private String identificationNumber;
    private Long apartmentId;
    private Long roomId;
    private LocalDate leaseStartDate;
    private LocalDate leaseEndDate;
    private Long leaseTermId;
    private BigDecimal rent;
    private BigDecimal deposit;
    private Long paymentTypeId;
    private LeaseStatus status;
    private LeaseSourceType sourceType;
    private String additionalInfo;
}

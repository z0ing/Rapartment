package com.rapartment.web.admin.vo.agreement;

import com.rapartment.model.entity.ApartmentInfo;
import com.rapartment.model.entity.LeaseAgreement;
import com.rapartment.model.entity.LeaseTerm;
import com.rapartment.model.entity.PaymentType;
import com.rapartment.model.entity.RoomInfo;
import lombok.Data;

@Data
public class AgreementVo extends LeaseAgreement {
    private ApartmentInfo apartmentInfo;
    private RoomInfo roomInfo;
    private PaymentType paymentType;
    private LeaseTerm leaseTerm;
}

package com.rapartment.web.app.vo.agreement;

import com.rapartment.model.entity.LeaseAgreement;
import com.rapartment.web.app.vo.graph.GraphVo;
import lombok.Data;

import java.util.List;

@Data
public class AgreementDetailVo extends LeaseAgreement {
    private String apartmentName;
    private List<GraphVo> apartmentGraphVoList;
    private String roomNumber;
    private List<GraphVo> roomGraphVoList;
    private String paymentTypeName;
    private Integer leaseTermMonthCount;
    private String leaseTermUnit;
}

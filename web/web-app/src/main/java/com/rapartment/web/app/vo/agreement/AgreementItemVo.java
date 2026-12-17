package com.rapartment.web.app.vo.agreement;

import com.rapartment.model.enums.LeaseSourceType;
import com.rapartment.model.enums.LeaseStatus;
import com.rapartment.web.app.vo.graph.GraphVo;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Data
public class AgreementItemVo {
    private Long id;
    private List<GraphVo> roomGraphVoList;
    private String apartmentName;
    private String roomNumber;
    private LeaseStatus leaseStatus;
    private LocalDate leaseStartDate;
    private LocalDate leaseEndDate;
    private LeaseSourceType sourceType;
    private BigDecimal rent;
}

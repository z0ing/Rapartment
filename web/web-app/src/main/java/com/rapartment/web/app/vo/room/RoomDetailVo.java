package com.rapartment.web.app.vo.room;

import com.rapartment.model.entity.FacilityInfo;
import com.rapartment.model.entity.LabelInfo;
import com.rapartment.model.entity.LeaseTerm;
import com.rapartment.model.entity.PaymentType;
import com.rapartment.model.entity.RoomInfo;
import com.rapartment.web.app.vo.apartment.ApartmentItemVo;
import com.rapartment.web.app.vo.attr.AttrValueVo;
import com.rapartment.web.app.vo.fee.FeeValueVo;
import com.rapartment.web.app.vo.graph.GraphVo;
import lombok.Data;

import java.util.List;

@Data
public class RoomDetailVo extends RoomInfo {
    private ApartmentItemVo apartmentItemVo;
    private List<GraphVo> graphVoList;
    private List<AttrValueVo> attrValueVoList;
    private List<FacilityInfo> facilityInfoList;
    private List<LabelInfo> labelInfoList;
    private List<PaymentType> paymentTypeList;
    private List<FeeValueVo> feeValueVoList;
    private List<LeaseTerm> leaseTermList;
}

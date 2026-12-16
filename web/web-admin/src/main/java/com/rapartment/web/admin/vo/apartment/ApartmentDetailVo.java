package com.rapartment.web.admin.vo.apartment;

import com.rapartment.model.entity.ApartmentInfo;
import com.rapartment.model.entity.FacilityInfo;
import com.rapartment.model.entity.LabelInfo;
import com.rapartment.web.admin.vo.fee.FeeValueVo;
import com.rapartment.web.admin.vo.graph.GraphVo;
import lombok.Data;

import java.util.List;

@Data
public class ApartmentDetailVo extends ApartmentInfo {
    private List<GraphVo> graphVoList;
    private List<LabelInfo> labelInfoList;
    private List<FacilityInfo> facilityInfoList;
    private List<FeeValueVo> feeValueVoList;
}

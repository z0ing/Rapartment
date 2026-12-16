package com.rapartment.web.admin.vo.apartment;

import com.rapartment.model.entity.ApartmentInfo;
import com.rapartment.web.admin.vo.graph.GraphVo;
import lombok.Data;

import java.util.List;

@Data
public class ApartmentSubmitVo extends ApartmentInfo {
    private List<Long> facilityInfoIds;
    private List<Long> labelIds;
    private List<Long> feeValueIds;
    private List<GraphVo> graphVoList;
}

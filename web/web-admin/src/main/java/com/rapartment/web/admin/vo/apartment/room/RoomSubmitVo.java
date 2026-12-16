package com.rapartment.web.admin.vo.apartment.room;

import com.rapartment.model.entity.RoomInfo;
import com.rapartment.web.admin.vo.graph.GraphVo;
import lombok.Data;

import java.util.List;

@Data
public class RoomSubmitVo extends RoomInfo {
    private List<GraphVo> graphVoList;
    private List<Long> attrValueIds;
    private List<Long> facilityInfoIds;
    private List<Long> labelInfoIds;
    private List<Long> paymentTypeIds;
    private List<Long> leaseTermIds;
}

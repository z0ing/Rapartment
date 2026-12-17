package com.rapartment.web.app.vo.room;

import com.rapartment.model.entity.ApartmentInfo;
import com.rapartment.model.entity.LabelInfo;
import com.rapartment.web.app.vo.graph.GraphVo;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
public class RoomItemVo {
    private Long id;
    private String roomNumber;
    private BigDecimal rent;
    private List<GraphVo> graphVoList;
    private List<LabelInfo> labelInfoList;
    private ApartmentInfo apartmentInfo;
}

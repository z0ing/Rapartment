package com.rapartment.web.app.vo.apartment;

import com.rapartment.model.entity.ApartmentInfo;
import com.rapartment.model.entity.LabelInfo;
import com.rapartment.web.app.vo.graph.GraphVo;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
public class ApartmentItemVo extends ApartmentInfo {
    private List<LabelInfo> labelInfoList;
    private List<GraphVo> graphVoList;
    /** 该公寓在租房源的最低月租，列表页用来展示「¥xxx 起」 */
    private BigDecimal minRent;
}

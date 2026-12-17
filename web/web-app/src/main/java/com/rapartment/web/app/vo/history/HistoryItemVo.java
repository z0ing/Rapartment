package com.rapartment.web.app.vo.history;

import com.rapartment.web.app.vo.graph.GraphVo;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class HistoryItemVo {
    private Long roomId;
    private String roomNumber;
    private BigDecimal rent;
    private List<GraphVo> graphVoList;
    private String apartmentName;
    private String provinceName;
    private String cityName;
    private String districtName;
    private LocalDateTime browseTime;
}

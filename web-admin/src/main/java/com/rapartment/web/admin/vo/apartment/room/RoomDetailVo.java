package com.rapartment.web.admin.vo.apartment.room;

import com.rapartment.model.entity.FacilityInfo;
import com.rapartment.model.entity.GraphInfo;
import com.rapartment.model.entity.LabelInfo;
import com.rapartment.model.enums.ReleaseStatus;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
public class RoomDetailVo {

    private Long id;
    private String roomNumber;
    private BigDecimal rent;
    private ReleaseStatus isRelease;

    private Long apartmentId;
    private String apartmentName;
    private String introduction;
    private String provinceName;
    private String cityName;
    private String districtName;
    private String addressDetail;
    private String latitude;
    private String longitude;

    private List<LabelInfo> labelInfoList;
    private List<FacilityInfo> facilityInfoList;
    private List<GraphInfo> graphInfoList;
}

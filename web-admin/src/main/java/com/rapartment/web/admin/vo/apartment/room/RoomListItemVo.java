package com.rapartment.web.admin.vo.apartment.room;

import com.rapartment.model.enums.ReleaseStatus;
import lombok.Data;

import java.math.BigDecimal;

/** 房源列表卡片：列表只读摘要，完整聚合仍由详情接口（带缓存）负责 */
@Data
public class RoomListItemVo {

    private Long id;
    private String roomNumber;
    private BigDecimal rent;
    private ReleaseStatus isRelease;

    private Long apartmentId;
    private String apartmentName;
    private String cityName;
    private String districtName;
    private String addressDetail;
    private String coverUrl;
}

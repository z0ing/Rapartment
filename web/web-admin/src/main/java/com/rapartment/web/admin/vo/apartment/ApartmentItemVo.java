package com.rapartment.web.admin.vo.apartment;

import com.rapartment.model.entity.ApartmentInfo;
import lombok.Data;

@Data
public class ApartmentItemVo extends ApartmentInfo {
    private Long totalRoomCount;
    private Long freeRoomCount;
}

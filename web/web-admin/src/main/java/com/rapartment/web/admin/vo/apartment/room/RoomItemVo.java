package com.rapartment.web.admin.vo.apartment.room;

import com.rapartment.model.entity.ApartmentInfo;
import com.rapartment.model.entity.RoomInfo;
import lombok.Data;

import java.time.LocalDate;

@Data
public class RoomItemVo extends RoomInfo {
    private LocalDate leaseEndDate;
    private Boolean isCheckIn;
    private ApartmentInfo apartmentInfo;
}

package com.rapartment.web.admin.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.rapartment.model.entity.RoomInfo;
import com.rapartment.model.enums.ReleaseStatus;
import com.rapartment.web.admin.vo.apartment.room.RoomDetailVo;

public interface RoomInfoService extends IService<RoomInfo> {

    RoomDetailVo getDetailById(Long id);

    void updateReleaseStatus(Long id, ReleaseStatus releaseStatus);
}

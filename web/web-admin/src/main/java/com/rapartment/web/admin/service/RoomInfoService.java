package com.rapartment.web.admin.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.rapartment.model.entity.RoomInfo;
import com.rapartment.model.enums.ReleaseStatus;
import com.rapartment.web.admin.vo.apartment.room.RoomDetailVo;
import com.rapartment.web.admin.vo.apartment.room.RoomItemVo;
import com.rapartment.web.admin.vo.apartment.room.RoomQueryVo;
import com.rapartment.web.admin.vo.apartment.room.RoomSubmitVo;

public interface RoomInfoService extends IService<RoomInfo> {

    RoomDetailVo getDetailById(Long id);

    void updateReleaseStatus(Long id, ReleaseStatus releaseStatus);

    void saveOrUpdateRoom(RoomSubmitVo submitVo);

    IPage<RoomItemVo> pageItem(Page<RoomItemVo> page, RoomQueryVo queryVo);
}

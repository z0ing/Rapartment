package com.rapartment.web.app.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.rapartment.model.entity.RoomInfo;
import com.rapartment.web.app.vo.room.RoomDetailVo;
import com.rapartment.web.app.vo.room.RoomItemVo;
import com.rapartment.web.app.vo.room.RoomQueryVo;

public interface RoomInfoService extends IService<RoomInfo> {

    IPage<RoomItemVo> pageItem(Page<RoomItemVo> page, RoomQueryVo queryVo);

    IPage<RoomItemVo> pageItemByApartmentId(Page<RoomItemVo> page, Long apartmentId);

    RoomDetailVo getDetailById(Long id);
}

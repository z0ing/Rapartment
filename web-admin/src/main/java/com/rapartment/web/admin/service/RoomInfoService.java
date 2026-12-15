package com.rapartment.web.admin.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.rapartment.model.entity.RoomInfo;
import com.rapartment.model.enums.ReleaseStatus;
import com.rapartment.web.admin.vo.apartment.room.RoomDetailVo;
import com.rapartment.web.admin.vo.apartment.room.RoomListItemVo;

import java.util.List;

public interface RoomInfoService extends IService<RoomInfo> {

    RoomDetailVo getDetailById(Long id);

    /** 房源列表页（b9④）：一次批量捞公寓与首图，不走详情缓存，也不逐个房间 N+1 */
    List<RoomListItemVo> listRoomItems();

    void updateReleaseStatus(Long id, ReleaseStatus releaseStatus);
}

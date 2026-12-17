package com.rapartment.web.app.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.rapartment.model.entity.RoomInfo;
import com.rapartment.web.app.vo.history.HistoryItemVo;
import com.rapartment.web.app.vo.room.RoomItemVo;
import com.rapartment.web.app.vo.room.RoomQueryVo;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface RoomInfoMapper extends BaseMapper<RoomInfo> {

    IPage<RoomItemVo> pageItem(Page<RoomItemVo> page, @Param("queryVo") RoomQueryVo queryVo);

    IPage<RoomItemVo> pageItemByApartmentId(Page<RoomItemVo> page, @Param("id") Long id);

    List<HistoryItemVo> selectHistoryItems(@Param("ids") List<Long> ids);
}

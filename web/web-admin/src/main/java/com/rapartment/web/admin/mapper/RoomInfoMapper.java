package com.rapartment.web.admin.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.rapartment.model.entity.RoomInfo;
import com.rapartment.web.admin.vo.apartment.room.RoomItemVo;
import com.rapartment.web.admin.vo.apartment.room.RoomQueryVo;
import org.apache.ibatis.annotations.Param;

public interface RoomInfoMapper extends BaseMapper<RoomInfo> {

    IPage<RoomItemVo> pageItem(Page<RoomItemVo> page, @Param("queryVo") RoomQueryVo queryVo);
}

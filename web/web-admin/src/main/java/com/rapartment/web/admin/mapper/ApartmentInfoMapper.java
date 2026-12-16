package com.rapartment.web.admin.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.rapartment.model.entity.ApartmentInfo;
import com.rapartment.web.admin.vo.apartment.ApartmentItemVo;
import com.rapartment.web.admin.vo.apartment.ApartmentQueryVo;
import org.apache.ibatis.annotations.Param;

public interface ApartmentInfoMapper extends BaseMapper<ApartmentInfo> {

    IPage<ApartmentItemVo> pageItem(Page<ApartmentItemVo> page, @Param("queryVo") ApartmentQueryVo queryVo);
}

package com.rapartment.web.admin.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.rapartment.model.entity.ApartmentInfo;
import com.rapartment.web.admin.vo.apartment.ApartmentDetailVo;
import com.rapartment.web.admin.vo.apartment.ApartmentItemVo;
import com.rapartment.web.admin.vo.apartment.ApartmentQueryVo;
import com.rapartment.web.admin.vo.apartment.ApartmentSubmitVo;

public interface ApartmentInfoService extends IService<ApartmentInfo> {

    void saveOrUpdateApartment(ApartmentSubmitVo submitVo);

    IPage<ApartmentItemVo> pageItem(Page<ApartmentItemVo> page, ApartmentQueryVo queryVo);

    ApartmentDetailVo getDetailById(Long id);
}

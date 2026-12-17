package com.rapartment.web.app.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.rapartment.model.entity.CityInfo;
import com.rapartment.model.entity.DistrictInfo;
import com.rapartment.model.entity.ProvinceInfo;
import com.rapartment.web.app.mapper.CityInfoMapper;
import com.rapartment.web.app.mapper.DistrictInfoMapper;
import com.rapartment.web.app.mapper.ProvinceInfoMapper;
import com.rapartment.web.app.service.RegionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class RegionServiceImpl implements RegionService {

    @Autowired
    private ProvinceInfoMapper provinceInfoMapper;
    @Autowired
    private CityInfoMapper cityInfoMapper;
    @Autowired
    private DistrictInfoMapper districtInfoMapper;

    @Override
    public List<ProvinceInfo> listProvinces() {
        return provinceInfoMapper.selectList(null);
    }

    @Override
    public List<CityInfo> listCitiesByProvinceId(Long provinceId) {
        return cityInfoMapper.selectList(new LambdaQueryWrapper<CityInfo>()
                .eq(CityInfo::getProvinceId, provinceId));
    }

    @Override
    public List<DistrictInfo> listDistrictsByCityId(Long cityId) {
        return districtInfoMapper.selectList(new LambdaQueryWrapper<DistrictInfo>()
                .eq(DistrictInfo::getCityId, cityId));
    }
}

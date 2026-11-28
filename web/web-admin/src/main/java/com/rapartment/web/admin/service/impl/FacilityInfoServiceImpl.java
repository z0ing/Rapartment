package com.rapartment.web.admin.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.rapartment.model.entity.FacilityInfo;
import com.rapartment.web.admin.mapper.FacilityInfoMapper;
import com.rapartment.web.admin.service.FacilityInfoService;
import org.springframework.stereotype.Service;

@Service
public class FacilityInfoServiceImpl extends ServiceImpl<FacilityInfoMapper, FacilityInfo> implements FacilityInfoService {
}

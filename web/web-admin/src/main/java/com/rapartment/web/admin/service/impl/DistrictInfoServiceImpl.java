package com.rapartment.web.admin.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.rapartment.model.entity.DistrictInfo;
import com.rapartment.web.admin.mapper.DistrictInfoMapper;
import com.rapartment.web.admin.service.DistrictInfoService;
import org.springframework.stereotype.Service;

@Service
public class DistrictInfoServiceImpl extends ServiceImpl<DistrictInfoMapper, DistrictInfo> implements DistrictInfoService {
}

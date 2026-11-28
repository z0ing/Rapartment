package com.rapartment.web.admin.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.rapartment.model.entity.ProvinceInfo;
import com.rapartment.web.admin.mapper.ProvinceInfoMapper;
import com.rapartment.web.admin.service.ProvinceInfoService;
import org.springframework.stereotype.Service;

@Service
public class ProvinceInfoServiceImpl extends ServiceImpl<ProvinceInfoMapper, ProvinceInfo> implements ProvinceInfoService {
}

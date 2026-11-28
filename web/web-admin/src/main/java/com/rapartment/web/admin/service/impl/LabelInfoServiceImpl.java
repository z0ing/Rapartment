package com.rapartment.web.admin.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.rapartment.model.entity.LabelInfo;
import com.rapartment.web.admin.mapper.LabelInfoMapper;
import com.rapartment.web.admin.service.LabelInfoService;
import org.springframework.stereotype.Service;

@Service
public class LabelInfoServiceImpl extends ServiceImpl<LabelInfoMapper,LabelInfo> implements LabelInfoService {

}

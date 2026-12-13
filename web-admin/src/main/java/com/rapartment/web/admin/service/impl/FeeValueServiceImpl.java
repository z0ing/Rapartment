package com.rapartment.web.admin.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.rapartment.model.entity.FeeValue;
import com.rapartment.web.admin.mapper.FeeValueMapper;
import com.rapartment.web.admin.service.FeeValueService;
import org.springframework.stereotype.Service;

@Service
public class FeeValueServiceImpl extends ServiceImpl<FeeValueMapper, FeeValue> implements FeeValueService {
}

package com.rapartment.web.admin.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.rapartment.model.entity.FeeKey;
import com.rapartment.web.admin.mapper.FeeKeyMapper;
import com.rapartment.web.admin.service.FeeKeyService;
import org.springframework.stereotype.Service;

@Service
public class FeeKeyServiceImpl extends ServiceImpl<FeeKeyMapper, FeeKey> implements FeeKeyService{
}

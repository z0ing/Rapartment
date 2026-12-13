package com.rapartment.web.admin.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.rapartment.model.entity.AttrValue;
import com.rapartment.web.admin.mapper.AttrValueMapper;
import com.rapartment.web.admin.service.AttrValueService;
import org.springframework.stereotype.Service;

@Service
public class AttrValueServiceImpl extends ServiceImpl<AttrValueMapper, AttrValue> implements AttrValueService {

}

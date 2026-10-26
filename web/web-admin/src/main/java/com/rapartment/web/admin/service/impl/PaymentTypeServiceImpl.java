package com.rapartment.web.admin.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.rapartment.model.entity.PaymentType;
import com.rapartment.web.admin.mapper.PaymentTypeMapper;
import com.rapartment.web.admin.service.PaymentTypeService;
import org.springframework.stereotype.Service;

// ServiceImpl<Mapper, 实体> 白得 service 版 CRUD（内部就是调那个 mapper）
@Service                     // 交给 Spring 容器，Controller 才能 @Autowired 注入
public class PaymentTypeServiceImpl extends ServiceImpl<PaymentTypeMapper, PaymentType> implements PaymentTypeService {
}


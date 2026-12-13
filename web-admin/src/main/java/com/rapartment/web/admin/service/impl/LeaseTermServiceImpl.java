package com.rapartment.web.admin.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.rapartment.model.entity.LeaseTerm;
import com.rapartment.web.admin.mapper.LeaseTermMapper;
import com.rapartment.web.admin.service.LeaseTermService;
import org.springframework.stereotype.Service;

@Service
public class LeaseTermServiceImpl extends ServiceImpl<LeaseTermMapper, LeaseTerm> implements LeaseTermService {
}

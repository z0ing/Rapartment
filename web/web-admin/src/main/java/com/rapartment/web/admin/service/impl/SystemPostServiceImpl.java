package com.rapartment.web.admin.service.impl;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.rapartment.common.exception.LeaseException;
import com.rapartment.common.result.ResultCodeEnum;
import com.rapartment.model.entity.SystemPost;
import com.rapartment.model.enums.BaseStatus;
import com.rapartment.web.admin.mapper.SystemPostMapper;
import com.rapartment.web.admin.service.SystemPostService;
import org.springframework.stereotype.Service;

@Service
public class SystemPostServiceImpl extends ServiceImpl<SystemPostMapper, SystemPost> implements SystemPostService {

    @Override
    public void updateStatus(Long id, BaseStatus status) {
        boolean updated = this.update(new LambdaUpdateWrapper<SystemPost>()
                .eq(SystemPost::getId, id)
                .set(SystemPost::getStatus, status));
        if (!updated) {
            throw new LeaseException(ResultCodeEnum.DATA_ERROR);
        }
    }
}

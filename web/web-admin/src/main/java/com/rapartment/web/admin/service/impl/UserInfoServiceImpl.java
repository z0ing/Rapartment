package com.rapartment.web.admin.service.impl;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.rapartment.common.exception.LeaseException;
import com.rapartment.common.result.ResultCodeEnum;
import com.rapartment.model.entity.UserInfo;
import com.rapartment.model.enums.BaseStatus;
import com.rapartment.web.admin.mapper.UserInfoMapper;
import com.rapartment.web.admin.service.UserInfoService;
import org.springframework.stereotype.Service;

@Service
public class UserInfoServiceImpl extends ServiceImpl<UserInfoMapper, UserInfo> implements UserInfoService {

    @Override
    public void updateStatus(Long id, BaseStatus status) {
        boolean updated = this.update(new LambdaUpdateWrapper<UserInfo>()
                .eq(UserInfo::getId, id)
                .set(UserInfo::getStatus, status));
        if (!updated) {
            throw new LeaseException(ResultCodeEnum.DATA_ERROR);
        }
    }
}

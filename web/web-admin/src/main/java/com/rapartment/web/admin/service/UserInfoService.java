package com.rapartment.web.admin.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.rapartment.model.entity.UserInfo;
import com.rapartment.model.enums.BaseStatus;

public interface UserInfoService extends IService<UserInfo> {

    void updateStatus(Long id, BaseStatus status);
}

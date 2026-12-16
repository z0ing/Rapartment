package com.rapartment.web.admin.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.rapartment.model.entity.SystemPost;
import com.rapartment.model.enums.BaseStatus;

public interface SystemPostService extends IService<SystemPost> {

    void updateStatus(Long id, BaseStatus status);
}

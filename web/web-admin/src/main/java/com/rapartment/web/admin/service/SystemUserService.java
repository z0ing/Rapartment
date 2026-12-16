package com.rapartment.web.admin.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.rapartment.model.entity.SystemUser;
import com.rapartment.model.enums.BaseStatus;
import com.rapartment.web.admin.vo.system.user.SystemUserItemVo;
import com.rapartment.web.admin.vo.system.user.SystemUserQueryVo;

public interface SystemUserService extends IService<SystemUser> {

    IPage<SystemUserItemVo> pageItem(Page<SystemUserItemVo> page, SystemUserQueryVo queryVo);

    SystemUserItemVo getDetailById(Long id);

    void saveOrUpdateUser(SystemUser systemUser);

    boolean isUsernameAvailable(String username);

    void updateStatus(Long id, BaseStatus status);
}

package com.rapartment.web.admin.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.rapartment.common.exception.LeaseException;
import com.rapartment.common.result.ResultCodeEnum;
import com.rapartment.model.entity.SystemPost;
import com.rapartment.model.entity.SystemUser;
import com.rapartment.model.enums.BaseStatus;
import com.rapartment.web.admin.mapper.SystemPostMapper;
import com.rapartment.web.admin.mapper.SystemUserMapper;
import com.rapartment.web.admin.service.SystemUserService;
import com.rapartment.web.admin.vo.system.user.SystemUserItemVo;
import com.rapartment.web.admin.vo.system.user.SystemUserQueryVo;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class SystemUserServiceImpl extends ServiceImpl<SystemUserMapper, SystemUser> implements SystemUserService {

    private static final BCryptPasswordEncoder PASSWORD_ENCODER = new BCryptPasswordEncoder();

    @Autowired
    private SystemPostMapper systemPostMapper;

    @Override
    public IPage<SystemUserItemVo> pageItem(Page<SystemUserItemVo> page, SystemUserQueryVo queryVo) {
        return baseMapper.pageItem(page, queryVo);
    }

    @Override
    public SystemUserItemVo getDetailById(Long id) {
        SystemUser systemUser = this.getById(id);
        if (systemUser == null) {
            return null;
        }
        SystemUserItemVo itemVo = new SystemUserItemVo();
        BeanUtils.copyProperties(systemUser, itemVo);
        // 口令哈希不出接口
        itemVo.setPassword(null);
        if (systemUser.getPostId() != null) {
            SystemPost post = systemPostMapper.selectById(systemUser.getPostId());
            if (post != null) {
                itemVo.setPostName(post.getName());
            }
        }
        return itemVo;
    }

    @Override
    @Transactional
    public void saveOrUpdateUser(SystemUser systemUser) {
        if (!StringUtils.hasText(systemUser.getUsername())) {
            throw new LeaseException(ResultCodeEnum.PARAM_ERROR);
        }
        boolean isUpdate = systemUser.getId() != null;

        long duplicated = this.count(new LambdaQueryWrapper<SystemUser>()
                .eq(SystemUser::getUsername, systemUser.getUsername())
                .ne(isUpdate, SystemUser::getId, systemUser.getId()));
        if (duplicated > 0) {
            throw new LeaseException(ResultCodeEnum.ADMIN_ACCOUNT_EXIST_ERROR);
        }

        if (StringUtils.hasText(systemUser.getPassword())) {
            systemUser.setPassword(PASSWORD_ENCODER.encode(systemUser.getPassword()));
        } else if (!isUpdate) {
            throw new LeaseException(ResultCodeEnum.PARAM_ERROR);
        } else {
            // 编辑时不填口令 = 保持原值，别把 null 写进库
            systemUser.setPassword(null);
        }

        if (isUpdate) {
            this.updateById(systemUser);
        } else {
            this.save(systemUser);
        }
    }

    @Override
    public boolean isUsernameAvailable(String username) {
        return this.count(new LambdaQueryWrapper<SystemUser>().eq(SystemUser::getUsername, username)) == 0;
    }

    @Override
    public void updateStatus(Long id, BaseStatus status) {
        boolean updated = this.update(new LambdaUpdateWrapper<SystemUser>()
                .eq(SystemUser::getId, id)
                .set(SystemUser::getStatus, status));
        if (!updated) {
            throw new LeaseException(ResultCodeEnum.DATA_ERROR);
        }
    }
}

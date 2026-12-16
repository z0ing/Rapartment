package com.rapartment.web.admin.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.rapartment.model.entity.SystemUser;
import com.rapartment.web.admin.vo.system.user.SystemUserItemVo;
import com.rapartment.web.admin.vo.system.user.SystemUserQueryVo;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

public interface SystemUserMapper extends BaseMapper<SystemUser> {

    @Select("SELECT * FROM system_user WHERE username = #{username} AND is_deleted = 0 LIMIT 1")
    SystemUser selectOneByUsername(String username);

    IPage<SystemUserItemVo> pageItem(Page<SystemUserItemVo> page, @Param("queryVo") SystemUserQueryVo queryVo);
}

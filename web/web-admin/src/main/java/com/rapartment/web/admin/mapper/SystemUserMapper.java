package com.rapartment.web.admin.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.rapartment.model.entity.SystemUser;
import org.apache.ibatis.annotations.Select;

public interface SystemUserMapper extends BaseMapper<SystemUser> {

    @Select("SELECT * FROM system_user WHERE username = #{username} AND is_deleted = 0 LIMIT 1")
    SystemUser selectOneByUsername(String username);

}

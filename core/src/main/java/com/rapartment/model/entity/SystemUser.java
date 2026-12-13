package com.rapartment.model.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.rapartment.model.enums.BaseStatus;
import lombok.Data;

@Data
@TableName("system_user")
public class SystemUser extends BaseEntity{

    private String username;

    private String password;

    private String name;

    private Integer type;

    private String phone;

    private String avatarUrl;

    private String additionalInfo;

    private Long postId;

    private BaseStatus status;

}

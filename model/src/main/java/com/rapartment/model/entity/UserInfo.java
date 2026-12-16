package com.rapartment.model.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.rapartment.model.enums.BaseStatus;
import lombok.Data;

@Data
@TableName("user_info")
public class UserInfo extends BaseEntity {
    private String phone;
    @JsonIgnore
    private String password;
    private String avatarUrl;
    private String nickname;
    private BaseStatus status;
}

package com.rapartment.web.app.vo.user;

import com.rapartment.model.enums.BaseStatus;
import lombok.Data;

@Data
public class UserInfoVo {
    private Long id;
    private String phone;
    private String nickname;
    private String avatarUrl;
    private BaseStatus status;
}

package com.rapartment.web.admin.vo.user;

import com.rapartment.model.enums.BaseStatus;
import lombok.Data;

@Data
public class UserInfoQueryVo {
    private String phone;
    private BaseStatus status;
}

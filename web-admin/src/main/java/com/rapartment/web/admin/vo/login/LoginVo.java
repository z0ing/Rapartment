package com.rapartment.web.admin.vo.login;

import lombok.Data;

@Data
public class LoginVo {
    private String username;
    private String password;
    private String captchaKey;
    private String captchaCode;
}

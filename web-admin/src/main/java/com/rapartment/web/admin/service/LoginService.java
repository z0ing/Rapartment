package com.rapartment.web.admin.service;

import com.rapartment.web.admin.vo.login.CaptchaVo;
import com.rapartment.web.admin.vo.login.LoginVo;
import com.rapartment.web.admin.vo.system.user.SystemUserInfoVo;

public interface LoginService {

    CaptchaVo getCaptcha();

    String login(LoginVo loginVo);

    void logout(String token);

    SystemUserInfoVo getUserInfoById(Long userId);
}

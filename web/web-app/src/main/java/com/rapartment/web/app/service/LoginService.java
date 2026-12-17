package com.rapartment.web.app.service;

import com.rapartment.web.app.vo.user.LoginVo;
import com.rapartment.web.app.vo.user.UserInfoVo;
import com.rapartment.web.app.vo.user.UserSubmitVo;

public interface LoginService {

    void sendCode(String phone);

    String login(LoginVo loginVo);

    UserInfoVo getLoginUserInfo(Long userId);

    void updateUserInfo(Long userId, UserSubmitVo submitVo);

    void logout(String token);
}

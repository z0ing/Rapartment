package com.rapartment.web.admin.controller.login;

import com.rapartment.common.login.LoginUserHolder;
import com.rapartment.common.result.Result;
import com.rapartment.model.entity.SystemUser;
import com.rapartment.web.admin.service.LoginService;
import com.rapartment.web.admin.vo.login.CaptchaVo;
import com.rapartment.web.admin.vo.login.LoginVo;
import com.rapartment.web.admin.vo.system.user.SystemUserInfoVo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/admin")
public class LoginController {

    @Autowired
    private LoginService service;

    @GetMapping("login/captcha")
    public Result<CaptchaVo> getCaptcha() {
        return Result.ok(service.getCaptcha());
    }

    @PostMapping("login")
    public Result<String> login(@RequestBody LoginVo loginVo) {
        return Result.ok(service.login(loginVo));
    }

    @PostMapping("login/logout")
    public Result<Void> logout(@RequestHeader(value = "access-token", required = false) String token) {
        service.logout(token);
        return Result.ok();
    }

    @GetMapping("info")
    public Result<SystemUserInfoVo> info() {
        Long userId = LoginUserHolder.getLoginUser().getUserId();
        return Result.ok(service.getUserInfoById(userId));
    }
}

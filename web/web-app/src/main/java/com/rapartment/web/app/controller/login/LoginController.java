package com.rapartment.web.app.controller.login;

import com.rapartment.common.login.LoginUserHolder;
import com.rapartment.common.result.Result;
import com.rapartment.web.app.service.LoginService;
import com.rapartment.web.app.vo.user.LoginVo;
import com.rapartment.web.app.vo.user.UserInfoVo;
import com.rapartment.web.app.vo.user.UserSubmitVo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/app")
public class LoginController {

    @Autowired
    private LoginService loginService;

    @GetMapping("login/getCode")
    public Result<Void> getCode(@RequestParam String phone) {
        loginService.sendCode(phone);
        return Result.ok();
    }

    @PostMapping("login")
    public Result<String> login(@RequestBody LoginVo loginVo) {
        return Result.ok(loginService.login(loginVo));
    }

    @GetMapping("info")
    public Result<UserInfoVo> info() {
        return Result.ok(loginService.getLoginUserInfo(LoginUserHolder.getLoginUser().getUserId()));
    }

    @PostMapping("info")
    public Result<Void> updateInfo(@RequestBody UserSubmitVo submitVo) {
        loginService.updateUserInfo(LoginUserHolder.getLoginUser().getUserId(), submitVo);
        return Result.ok();
    }

    @PostMapping("logout")
    public Result<Void> logout(@RequestHeader(value = "access-token", required = false) String token) {
        loginService.logout(token);
        return Result.ok();
    }
}

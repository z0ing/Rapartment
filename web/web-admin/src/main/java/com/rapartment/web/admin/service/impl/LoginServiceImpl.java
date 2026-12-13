package com.rapartment.web.admin.service.impl;

import com.rapartment.common.constant.RedisConstant;
import com.rapartment.common.exception.LeaseException;
import com.rapartment.common.result.Result;
import com.rapartment.common.result.ResultCodeEnum;
import com.rapartment.common.utils.JwtUtil;
import com.rapartment.model.entity.SystemUser;
import com.rapartment.model.enums.BaseStatus;
import com.rapartment.web.admin.mapper.SystemUserMapper;
import com.rapartment.web.admin.service.LoginService;
import com.rapartment.web.admin.vo.login.CaptchaVo;
import com.rapartment.web.admin.vo.login.LoginVo;
import com.rapartment.web.admin.vo.system.user.SystemUserInfoVo;
import com.wf.captcha.SpecCaptcha;
import io.jsonwebtoken.Claims;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Service
public class LoginServiceImpl implements LoginService {

    private static final BCryptPasswordEncoder PASSWORD_ENCODER = new BCryptPasswordEncoder();

    @Autowired
    private StringRedisTemplate stringRedisTemplate;
    @Autowired
    private SystemUserMapper systemUserMapper;

    @Override
    public CaptchaVo getCaptcha() {
        SpecCaptcha specCaptcha = new SpecCaptcha(130, 48, 4);
        String code = specCaptcha.text().toLowerCase();
        String key = RedisConstant.ADMIN_LOGIN_PREFIX + UUID.randomUUID().toString();

        stringRedisTemplate.opsForValue().set(key, code, 5, TimeUnit.MINUTES);
        String base64Image = specCaptcha.toBase64();
        return new CaptchaVo(base64Image, key);
    }

    @Override
    public String login(LoginVo loginVo) {
        //校验验证码是否传递
        if (!StringUtils.hasLength(loginVo.getCaptchaCode())) {
            throw new LeaseException(ResultCodeEnum.ADMIN_CAPTCHA_CODE_NOT_FOUND);
        }

        //校验Redis中验证码是否过期
        String code = stringRedisTemplate.opsForValue().get(loginVo.getCaptchaKey());
        if(!StringUtils.hasLength(code)){
            throw new LeaseException(ResultCodeEnum.ADMIN_CAPTCHA_CODE_EXPIRED);
        }

        //校验验证码内容是否一致
        if (!code.equals(loginVo.getCaptchaCode().toLowerCase())) {
            throw new LeaseException(ResultCodeEnum.ADMIN_CAPTCHA_CODE_ERROR);
        }

        //校验用户是否存在
        SystemUser systemUser = systemUserMapper.selectOneByUsername(loginVo.getUsername());
        if (systemUser == null) {
            throw new LeaseException(ResultCodeEnum.ADMIN_ACCOUNT_NOT_EXIST_ERROR);
        }

        //校验用户状态与密码
        if (systemUser.getStatus() == BaseStatus.DISABLE) {
            throw new LeaseException(ResultCodeEnum.ADMIN_ACCOUNT_DISABLED_ERROR);
        }

        if (!PASSWORD_ENCODER.matches(loginVo.getPassword(), systemUser.getPassword())) {
            throw new LeaseException(ResultCodeEnum.ADMIN_ACCOUNT_ERROR);
        }

        //签发token
        String token = JwtUtil.createToken(systemUser.getId(), systemUser.getUsername());

        //登录态落 Redis：token 本身撤不掉，靠这个键的存在与否决定它还灵不灵
        stringRedisTemplate.opsForValue().set(RedisConstant.ADMIN_TOKEN_PREFIX + systemUser.getId(),
                token, RedisConstant.ADMIN_SESSION_TTL_SEC, TimeUnit.SECONDS);

        return token;

    }

    @Override
    public void logout(String token) {
        if (!StringUtils.hasLength(token)) {
            return;
        }
        Claims claims = JwtUtil.parseToken(token);
        Long userId = claims.get("userId", Long.class);
        String sessionKey = RedisConstant.ADMIN_TOKEN_PREFIX + userId;
        // 比对后再删：A 设备的登出不能踢掉 B 设备刚签发的新 token
        String cached = stringRedisTemplate.opsForValue().get(sessionKey);
        if (token.equals(cached)) {
            stringRedisTemplate.delete(sessionKey);
        }
    }

    @Override
    public SystemUserInfoVo getUserInfoById(Long userId) {

        SystemUser systemUser = systemUserMapper.selectById(userId);
        SystemUserInfoVo systemUserInfoVo = new SystemUserInfoVo();
        systemUserInfoVo.setName(systemUser.getName());
        systemUserInfoVo.setAvatarUrl(systemUser.getAvatarUrl());
        return systemUserInfoVo;
    }
}

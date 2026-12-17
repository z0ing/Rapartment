package com.rapartment.web.app.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.rapartment.common.constant.RedisConstant;
import com.rapartment.common.exception.LeaseException;
import com.rapartment.common.result.ResultCodeEnum;
import com.rapartment.common.utils.CodeUtil;
import com.rapartment.common.utils.JwtUtil;
import com.rapartment.model.entity.UserInfo;
import com.rapartment.model.enums.BaseStatus;
import com.rapartment.web.app.mapper.UserInfoMapper;
import com.rapartment.web.app.service.LoginService;
import com.rapartment.web.app.service.SmsService;
import com.rapartment.web.app.vo.user.LoginVo;
import com.rapartment.web.app.vo.user.UserInfoVo;
import com.rapartment.web.app.vo.user.UserSubmitVo;
import io.jsonwebtoken.Claims;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;

@Service
public class LoginServiceImpl implements LoginService {

    private static final Pattern PHONE_PATTERN = Pattern.compile("^1\\d{10}$");

    @Autowired
    private SmsService smsService;
    @Autowired
    private StringRedisTemplate stringRedisTemplate;
    @Autowired
    private UserInfoMapper userInfoMapper;

    @Override
    public void sendCode(String phone) {
        if (!StringUtils.hasText(phone) || !PHONE_PATTERN.matcher(phone).matches()) {
            throw new LeaseException(ResultCodeEnum.PARAM_ERROR);
        }
        String key = RedisConstant.APP_LOGIN_PREFIX + phone;
        Long ttl = stringRedisTemplate.getExpire(key, TimeUnit.SECONDS);
        if (ttl != null && ttl > RedisConstant.APP_LOGIN_CODE_TTL_SEC - RedisConstant.APP_LOGIN_CODE_RESEND_SEC) {
            throw new LeaseException(ResultCodeEnum.APP_SEND_SMS_TOO_OFTEN);
        }
        String code = CodeUtil.getRandomCode(6);
        stringRedisTemplate.opsForValue().set(key, code, RedisConstant.APP_LOGIN_CODE_TTL_SEC, TimeUnit.SECONDS);
        smsService.send(phone, code);
    }

    @Override
    public String login(LoginVo loginVo) {
        if (!StringUtils.hasText(loginVo.getPhone())) {
            throw new LeaseException(ResultCodeEnum.APP_LOGIN_PHONE_EMPTY);
        }
        if (!StringUtils.hasText(loginVo.getCode())) {
            throw new LeaseException(ResultCodeEnum.APP_LOGIN_CODE_EMPTY);
        }

        String key = RedisConstant.APP_LOGIN_PREFIX + loginVo.getPhone();
        String code = stringRedisTemplate.opsForValue().get(key);
        if (!StringUtils.hasText(code)) {
            throw new LeaseException(ResultCodeEnum.APP_LOGIN_CODE_EXPIRED);
        }
        if (!loginVo.getCode().equals(code)) {
            throw new LeaseException(ResultCodeEnum.APP_LOGIN_CODE_ERROR);
        }

        UserInfo userInfo = userInfoMapper.selectOne(new LambdaQueryWrapper<UserInfo>()
                .eq(UserInfo::getPhone, loginVo.getPhone()));
        if (userInfo == null) {
            // 首次登录即注册：验证码已经证明手机号归属
            userInfo = new UserInfo();
            userInfo.setPhone(loginVo.getPhone());
            userInfo.setNickname("丛寓-" + loginVo.getPhone().substring(7));
            userInfo.setStatus(BaseStatus.ENABLE);
            userInfoMapper.insert(userInfo);
        } else if (userInfo.getStatus() == BaseStatus.DISABLE) {
            throw new LeaseException(ResultCodeEnum.APP_ACCOUNT_DISABLED_ERROR);
        }

        stringRedisTemplate.delete(key);
        String token = JwtUtil.createToken(userInfo.getId(), loginVo.getPhone());
        stringRedisTemplate.opsForValue().set(RedisConstant.APP_TOKEN_PREFIX + userInfo.getId(),
                token, RedisConstant.APP_SESSION_TTL_SEC, TimeUnit.SECONDS);
        return token;
    }

    @Override
    public UserInfoVo getLoginUserInfo(Long userId) {
        UserInfo userInfo = userInfoMapper.selectById(userId);
        if (userInfo == null) {
            throw new LeaseException(ResultCodeEnum.DATA_ERROR);
        }
        UserInfoVo vo = new UserInfoVo();
        vo.setId(userInfo.getId());
        vo.setPhone(userInfo.getPhone());
        vo.setNickname(userInfo.getNickname());
        vo.setAvatarUrl(userInfo.getAvatarUrl());
        vo.setStatus(userInfo.getStatus());
        return vo;
    }

    @Override
    public void updateUserInfo(Long userId, UserSubmitVo submitVo) {
        if (!StringUtils.hasText(submitVo.getNickname()) && !StringUtils.hasText(submitVo.getAvatarUrl())) {
            throw new LeaseException(ResultCodeEnum.PARAM_ERROR);
        }
        if (submitVo.getNickname() != null && submitVo.getNickname().length() > 20) {
            throw new LeaseException(ResultCodeEnum.PARAM_ERROR);
        }
        UserInfo update = new UserInfo();
        update.setId(userId);
        update.setNickname(submitVo.getNickname());
        update.setAvatarUrl(submitVo.getAvatarUrl());
        userInfoMapper.updateById(update);
    }

    @Override
    public void logout(String token) {
        if (!StringUtils.hasText(token)) {
            return;
        }
        Claims claims = JwtUtil.parseToken(token);
        Long userId = claims.get("userId", Long.class);
        String sessionKey = RedisConstant.APP_TOKEN_PREFIX + userId;
        String cached = stringRedisTemplate.opsForValue().get(sessionKey);
        if (token.equals(cached)) {
            stringRedisTemplate.delete(sessionKey);
        }
    }
}

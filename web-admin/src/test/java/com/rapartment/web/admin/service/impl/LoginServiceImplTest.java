package com.rapartment.web.admin.service.impl;

import com.rapartment.common.constant.RedisConstant;
import com.rapartment.common.exception.LeaseException;
import com.rapartment.common.result.ResultCodeEnum;
import com.rapartment.web.admin.mapper.SystemUserMapper;
import com.rapartment.web.admin.vo.login.LoginVo;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class LoginServiceImplTest {

    @Mock
    private StringRedisTemplate stringRedisTemplate;
    @Mock
    private ValueOperations<String, String> valueOperations;
    @Mock
    private SystemUserMapper systemUserMapper;

    @InjectMocks
    private LoginServiceImpl loginService;

    @Test
    void login_captchaCodeMissing_throwsNotFound(){
        LoginVo vo = new LoginVo();
        vo.setCaptchaCode(null);

        LeaseException e = assertThrows(LeaseException.class,()->loginService.login(vo));
        assertEquals(ResultCodeEnum.ADMIN_CAPTCHA_CODE_NOT_FOUND, e.getCode());
    }

    @Test
    void login_captchaCodeOverdue_throwsCodeExpired(){
        LoginVo vo = new LoginVo();
        vo.setCaptchaCode("1234");
        vo.setCaptchaKey(RedisConstant.ADMIN_LOGIN_PREFIX + "expired");

        when(stringRedisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get(vo.getCaptchaKey())).thenReturn(null);

        LeaseException e = assertThrows(LeaseException.class,()->loginService.login(vo));
        assertEquals(ResultCodeEnum.ADMIN_CAPTCHA_CODE_EXPIRED, e.getCode());
    }
}

package com.rapartment.web.admin.custom.interceptor;

import com.rapartment.common.constant.RedisConstant;
import com.rapartment.common.exception.LeaseException;
import com.rapartment.common.login.LoginUser;
import com.rapartment.common.login.LoginUserHolder;
import com.rapartment.common.result.ResultCodeEnum;
import com.rapartment.common.utils.JwtUtil;
import io.jsonwebtoken.Claims;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.lang.Nullable;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class AuthenticationInterceptor implements HandlerInterceptor {

    @Autowired
    private StringRedisTemplate stringRedisTemplate;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        String token = request.getHeader("access-token");
        Claims claims = JwtUtil.parseToken(token);
        Long userId = claims.get("userId",Long.class);
        String username = claims.get("username", String.class);
        // 验签只证明 token 没被篡改，不证明它还被承认：登出/封号后键一删，旧 token 立刻失效
        String cached = stringRedisTemplate.opsForValue().get(RedisConstant.ADMIN_TOKEN_PREFIX + userId);
        if (!token.equals(cached)) {
            throw new LeaseException(ResultCodeEnum.ADMIN_LOGIN_AUTH);
        }
        LoginUserHolder.setLoginUser(new LoginUser(userId, username));
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, @Nullable Exception ex) {
        LoginUserHolder.clear();
    }
}

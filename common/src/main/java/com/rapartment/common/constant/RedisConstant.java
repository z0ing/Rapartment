package com.rapartment.common.constant;

public class RedisConstant {
    public static final String ADMIN_LOGIN_PREFIX = "admin:login:";
    public static final Integer ADMIN_LOGIN_CAPTCHA_TTL_SEC = 300;

    public static final String ADMIN_TOKEN_PREFIX = "admin:token:";
    // 会话存活期。JWT 本身签一年，真实生命周期由这个 TTL 说了算：删键即失效
    public static final Integer ADMIN_SESSION_TTL_SEC = 24 * 60 * 60;
}

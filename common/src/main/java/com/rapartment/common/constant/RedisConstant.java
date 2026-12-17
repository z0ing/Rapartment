package com.rapartment.common.constant;

public class RedisConstant {
    public static final String ADMIN_LOGIN_PREFIX = "admin:login:";
    public static final Integer ADMIN_LOGIN_CAPTCHA_TTL_SEC = 300;

    public static final String ADMIN_TOKEN_PREFIX = "admin:token:";
    // 会话存活期。JWT 本身签一年，真实生命周期由这个 TTL 说了算：删键即失效
    public static final Integer ADMIN_SESSION_TTL_SEC = 24 * 60 * 60;

    public static final String APP_ROOM_DETAIL_PREFIX = "app:room:";
    public static final Integer APP_ROOM_TTL_MINUTES = 30;
    public static final Integer APP_ROOM_TTL_JITTER_MINUTES = 10;
    public static final Integer APP_ROOM_NULL_TTL_SEC = 60;

    public static final String APP_LOGIN_PREFIX = "app:login:";
    public static final Integer APP_LOGIN_CODE_TTL_SEC = 300;
    public static final Integer APP_LOGIN_CODE_RESEND_SEC = 60;

    public static final String APP_TOKEN_PREFIX = "app:token:";
    public static final Integer APP_SESSION_TTL_SEC = 24 * 60 * 60;

    public static final String APP_HISTORY_PREFIX = "app:history:";
    public static final Integer APP_HISTORY_MAX = 20;
}

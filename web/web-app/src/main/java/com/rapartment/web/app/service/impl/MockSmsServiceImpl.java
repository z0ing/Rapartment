package com.rapartment.web.app.service.impl;

import com.rapartment.web.app.service.SmsService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@ConditionalOnProperty(name = "app.sms.provider", havingValue = "mock", matchIfMissing = true)
public class MockSmsServiceImpl implements SmsService {

    @Override
    public void send(String phone, String code) {
        // 开发降级：不真发短信，验证码只打日志，联调时从日志或 Redis 取
        log.info("mock 短信验证码 phone={} code={}", phone, code);
    }
}

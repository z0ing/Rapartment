package com.rapartment.ai.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.ThreadPoolExecutor;

/**
 * b5⑧ SSE 专用执行器：SseEmitter 要求请求线程先返回、后台线程再持续往流里写，
 * 所以这里必须有线程池。刻意只开 2 个线程 + 小队列、满了直接拒绝——
 * 这是流式输出的载体，不是为并发而并发（审核本身还是同步调上游）。
 */
@Configuration
public class ReviewStreamConfig {

    @Bean(name = "reviewStreamExecutor")
    public ThreadPoolTaskExecutor reviewStreamExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(2);
        executor.setMaxPoolSize(2);
        executor.setQueueCapacity(8);
        executor.setThreadNamePrefix("review-stream-");
        executor.setRejectedExecutionHandler(new ThreadPoolExecutor.AbortPolicy());
        executor.initialize();
        return executor;
    }
}

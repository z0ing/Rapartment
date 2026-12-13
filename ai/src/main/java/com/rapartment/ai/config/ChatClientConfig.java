package com.rapartment.ai.config;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ChatClientConfig {

    /**
     * Builder 由 starter 自动装配，这里只固定审核场景的系统提示。
     * 后续 b5 的规则库（SKILL.md）不写进系统提示，而是走检索装配，避免改一次规则就发一次版。
     */
    @Bean
    public ChatClient contractAuditChatClient(ChatClient.Builder builder) {
        return builder
                .defaultSystem("""
                        你是租房合同审核助手。输出必须包含：风险点、涉及的合同条款原文、风险等级（高/中/低）、依据。
                        检索不到依据时明确说「无依据」，不得编造法条。
                        """)
                .build();
    }
}

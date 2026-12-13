package com.rapartment.ai.controller;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/ai")
public class AiSmokeController {

    @Autowired
    private ChatClient contractAuditChatClient;

    /** 不碰大模型，只验模块与端口通不通 */
    @GetMapping("ping")
    public String ping() {
        return "ai-pong";
    }

    /** 真调一次模型，验 key 与端点配置对不对 */
    @GetMapping("chat")
    public String chat(@RequestParam String q) {
        return contractAuditChatClient.prompt().user(q).call().content();
    }
}

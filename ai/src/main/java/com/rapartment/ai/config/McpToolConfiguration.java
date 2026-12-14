package com.rapartment.ai.config;

import com.rapartment.ai.knowledge.ClauseRetriever;
import com.rapartment.ai.service.ContractFileService;
import com.rapartment.ai.tools.ContractAuditTools;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.ai.tool.method.MethodToolCallbackProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class McpToolConfiguration {

    @Bean
    public ContractAuditTools contractAuditTools(ContractFileService contractFileService, ClauseRetriever clauseRetriever) {
        return new ContractAuditTools(contractFileService, clauseRetriever);
    }

    /**
     * MCP server 的自动装配吃 ToolCallbackProvider（1.0 GA 的形态，不是里程碑版的 @McpTool）：
     * 这个 bean 里的每个 @Tool 方法都会被转成一条 MCP tool 挂到 /sse 服务的 tools/list 上。
     */
    @Bean
    public ToolCallbackProvider contractAuditToolCallbackProvider(ContractAuditTools contractAuditTools) {
        return MethodToolCallbackProvider.builder().toolObjects(contractAuditTools).build();
    }
}

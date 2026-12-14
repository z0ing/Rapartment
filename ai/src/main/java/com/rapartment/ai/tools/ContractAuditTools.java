package com.rapartment.ai.tools;

import com.rapartment.ai.knowledge.ClauseHit;
import com.rapartment.ai.knowledge.ClauseRetriever;
import com.rapartment.ai.service.ContractFileService;
import org.springframework.ai.tool.annotation.Tool;

import java.util.List;

/**
 * 审核链暴露给引擎侧的工具（b6②）。
 * 刻意不做成 @Component：它由 McpToolConfiguration 手工装配，
 * 这样「加一个工具」的改动只落在本类新增一个方法上，注册处与主流程一行不动——
 * 这正是 b6③ 要证的「零改动」，diff 只会有这一个文件。
 *
 * 两个工具都是只读的：正文来自对象存储回读，命中结果来自规则库，
 * 都不写 contract_file，也不碰租约那几张业务表。
 */
public class ContractAuditTools {

    private final ContractFileService contractFileService;
    private final ClauseRetriever clauseRetriever;

    public ContractAuditTools(ContractFileService contractFileService, ClauseRetriever clauseRetriever) {
        this.contractFileService = contractFileService;
        this.clauseRetriever = clauseRetriever;
    }

    @Tool(description = "按合同编号取回合同正文纯文本。编号来自上传接口返回的 id，取不到正文会直接报错而不是返回空串")
    public String contractText(long contractId) {
        return contractFileService.extractText(contractId);
    }

    @Tool(description = "在合同正文里检索风险条款，返回命中的条款、原文片段、风险等级、法律依据要点与修改建议。检索只做词面与正则匹配，未命中不等于无风险")
    public List<ClauseHit> riskClauseHits(String contractText) {
        return clauseRetriever.retrieve(contractText);
    }
}

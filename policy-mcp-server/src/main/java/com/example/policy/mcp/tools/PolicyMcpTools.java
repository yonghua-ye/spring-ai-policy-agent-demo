package com.example.policy.mcp.tools;

import com.example.policy.mcp.service.PolicyService;
import org.springframework.ai.document.Document;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * MCP 工具 - 暴露政策检索能力给 Agent
 */
@Component
public class PolicyMcpTools {

    private final PolicyService policyService;

    public PolicyMcpTools(PolicyService policyService) {
        this.policyService = policyService;
    }

    @Tool(description = "检索与查询词最相关的政策文档，返回 Top-K 匹配结果")
    public List<Document> searchPolicy(
            @ToolParam(description = "用户查询关键词") String query,
            @ToolParam(description = "返回结果数量，默认 50") int topK) {
        return policyService.search(query, topK);
    }
}

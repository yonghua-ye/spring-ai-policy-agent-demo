package com.example.policy.mcp.model;

/**
 * 政策条款输入 - 参考 spring-ai-multi-agent-demo
 */
public class PolicyClauseInput {

    private String clause;
    private String content;

    public String getClause() {
        return clause;
    }

    public void setClause(String clause) {
        this.clause = clause;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }
}

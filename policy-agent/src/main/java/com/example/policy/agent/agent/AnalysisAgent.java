package com.example.policy.agent.agent;

import com.example.policy.agent.model.PolicyContext;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Component;

/**
 * 节点 3: AnalysisAgent - 条款分析
 * 输入: policyOriginalText, question
 * 输出: analysis, workflow += "analysis-agent: clauses=N"
 */
@Component
public class AnalysisAgent {

    private final ChatClient chatClient;

    public AnalysisAgent(ChatClient.Builder chatClientBuilder) {
        this.chatClient = chatClientBuilder.build();
    }

    public PolicyContext process(PolicyContext context) {
        String policyText = context.getPolicyOriginalText();
        String question = context.getQuestion();
        if (policyText == null || policyText.isBlank()) {
            context.setAnalysis("未找到相关政策，请尝试其他表述");
            context.getWorkflow().add("analysis-agent: clauses=0");
            return context;
        }
        String prompt = """
            请分析以下政策文本，提取与用户问题相关的关键条款，并生成分析摘要。
            用户问题：%s
            
            政策原文：
            %s
            
            请输出：1) 相关条款列表 2) 关键要点摘要
            """.formatted(question, policyText);
        String analysis = chatClient.prompt().user(prompt).call().content();
        context.setAnalysis(analysis);
        context.getWorkflow().add("analysis-agent: clauses=analyzed");
        return context;
    }
}

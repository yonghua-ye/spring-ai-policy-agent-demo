package com.example.policy.agent.agent;

import com.example.policy.agent.model.PolicyContext;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Component;

/**
 * 节点 4: WritingAgent - 流式生成报告
 * 输入: analysis, question, policyOriginalText
 * 输出: interpretationDraft, finalReport, workflow += "writing-agent: tokens=N"
 */
@Component
public class WritingAgent {

    private final ChatClient chatClient;

    public WritingAgent(ChatClient.Builder chatClientBuilder) {
        this.chatClient = chatClientBuilder.build();
    }

    public PolicyContext process(PolicyContext context) {
        String analysis = context.getAnalysis();
        String question = context.getQuestion();
        String prompt = """
            请根据以下分析结果，生成结构化的政策解读报告。
            用户问题：%s
            
            分析结果：
            %s
            
            报告结构要求：【政策依据】【申报条件/关键条款】【解读说明】【注意事项】
            """.formatted(question, analysis);
        String report = chatClient.prompt().user(prompt).call().content();
        context.setInterpretationDraft(report);
        context.setFinalReport(report);
        context.getWorkflow().add("writing-agent: tokens=" + report.length());
        return context;
    }
}

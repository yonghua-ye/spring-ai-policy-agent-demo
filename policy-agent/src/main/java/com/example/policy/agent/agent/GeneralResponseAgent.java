package com.example.policy.agent.agent;

import com.example.policy.agent.model.PolicyContext;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Component;

/**
 * 节点 6: GeneralResponseAgent - 通用问答
 * 输入: question
 * 输出: finalReport, workflow += "general-agent: direct-response"
 */
@Component
public class GeneralResponseAgent {

    private final ChatClient chatClient;

    public GeneralResponseAgent(ChatClient.Builder chatClientBuilder) {
        this.chatClient = chatClientBuilder.build();
    }

    public PolicyContext process(PolicyContext context) {
        String question = context.getQuestion();
        String response = chatClient.prompt().user(question).call().content();
        context.setFinalReport(response);
        context.getWorkflow().add("general-agent: direct-response");
        return context;
    }
}

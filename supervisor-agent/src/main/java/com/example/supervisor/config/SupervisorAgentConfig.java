package com.example.supervisor.config;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * LlmRoutingAgent 路由配置 - 根据用户问题路由到合适的 Agent
 */
@Configuration
public class SupervisorAgentConfig {

    @Bean
    public LlmRoutingAgent llmRoutingAgent(ChatClient.Builder chatClientBuilder) {
        return new LlmRoutingAgent(chatClientBuilder.build());
    }

    /**
     * 简单的路由 Agent - 使用 LLM 判断问题类型并路由
     * 当前只支持 policy-agent，预留 order-agent、hr-agent 等扩展能力
     */
    public static class LlmRoutingAgent {

        private final ChatClient chatClient;

        public LlmRoutingAgent(ChatClient chatClient) {
            this.chatClient = chatClient;
        }

        /**
         * 根据问题路由到合适的 Agent
         *
         * @param question 用户问题
         * @return 目标 Agent 标识：policy-agent 或 general
         */
        public String route(String question) {
            String prompt = """
                判断以下用户问题属于哪个类别：
                - policy: 政策相关（补贴、税收、申报、规定、合规等）
                - general: 通用闲聊或其他

                用户问题：%s

                只返回类别名称（policy 或 general）：
                """.formatted(question);

            String category = chatClient.prompt()
                    .user(prompt)
                    .call()
                    .content()
                    .trim()
                    .toLowerCase();

            return "policy".equals(category) ? "policy-agent" : "general";
        }
    }
}

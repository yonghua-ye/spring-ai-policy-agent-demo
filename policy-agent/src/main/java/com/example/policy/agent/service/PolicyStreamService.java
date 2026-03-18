package com.example.policy.agent.service;

import com.example.policy.agent.agent.*;
import com.example.policy.agent.model.PolicyContext;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

/**
 * 政策流式处理服务 - 最后一步使用 LLM 流式输出
 * LLM 调用失败时降级到 GeneralResponseAgent 直接回答
 */
@Service
public class PolicyStreamService {

    private final PlanningAgent planningAgent;
    private final PolicyRetrievalAgent policyRetrievalAgent;
    private final AnalysisAgent analysisAgent;
    private final GeneralResponseAgent generalResponseAgent;
    private final ChatClient chatClient;

    public PolicyStreamService(PlanningAgent planningAgent,
                               PolicyRetrievalAgent policyRetrievalAgent,
                               AnalysisAgent analysisAgent,
                               GeneralResponseAgent generalResponseAgent,
                               ChatClient.Builder chatClientBuilder) {
        this.planningAgent = planningAgent;
        this.policyRetrievalAgent = policyRetrievalAgent;
        this.analysisAgent = analysisAgent;
        this.generalResponseAgent = generalResponseAgent;
        this.chatClient = chatClientBuilder.build();
    }

    private static final String LLM_ERROR_MSG = """
        服务暂时不可用。请检查：
        1) 环境变量 LLM_API_KEY 是否已设置（启动前执行 $env:LLM_API_KEY=\"sk-xxx\"）
        2) DeepSeek API Key 是否有效、未过期
        3) 若为 401 错误，多为 API Key 无效或未正确传递
        """;

    /**
     * 流式执行，返回 Flux 供 SSE 推送
     */
    public Flux<String> executeStream(String question) {
        PolicyContext context = new PolicyContext();
        context.setQuestion(question);

        planningAgent.process(context);

        Flux<String> mainFlux;
        try {
            if (context.isPolicyQuestion()) {
                policyRetrievalAgent.process(context);
                try {
                    analysisAgent.process(context);
                } catch (Exception e) {
                    context.setAnalysis("LLM 分析调用失败：" + e.getMessage());
                }
                String analysis = context.getAnalysis();
                String q = context.getQuestion();
                String prompt = """
                    请根据以下分析结果，生成结构化的政策解读报告。
                    用户问题：%s
                    
                    分析结果：
                    %s
                    
                    报告结构要求：【政策依据】【申报条件/关键条款】【解读说明】【注意事项】
                    """.formatted(q, analysis);
                mainFlux = chatClient.prompt().user(prompt).stream().content();
            } else {
                mainFlux = chatClient.prompt().user(question).stream().content();
            }
        } catch (Exception e) {
            return Flux.just(LLM_ERROR_MSG);
        }

        // LLM 调用失败时降级到 GeneralResponseAgent 或返回友好提示
        return mainFlux.onErrorResume(e -> {
            try {
                generalResponseAgent.process(context);
                String fallback = context.getFinalReport();
                return Flux.just(fallback != null ? fallback : LLM_ERROR_MSG);
            } catch (Exception ex) {
                return Flux.just(LLM_ERROR_MSG);
            }
        });
    }
}

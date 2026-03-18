package com.example.policy.agent.config;

import com.example.policy.agent.agent.*;
import com.example.policy.agent.model.PolicyContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Graph 编排定义
 * PlanningAgent -> (policyQuestion?) -> PolicyRetrievalAgent -> AnalysisAgent -> WritingAgent -> ReviewAgent
 *              -> (else) -> GeneralResponseAgent
 */
@Configuration
public class PolicyAgentConfig {

    @Bean
    public PolicyGraph policyGraph(PlanningAgent planningAgent,
                                   PolicyRetrievalAgent policyRetrievalAgent,
                                   AnalysisAgent analysisAgent,
                                   WritingAgent writingAgent,
                                   ReviewAgent reviewAgent,
                                   GeneralResponseAgent generalResponseAgent) {
        return new PolicyGraph(planningAgent, policyRetrievalAgent, analysisAgent,
                writingAgent, reviewAgent, generalResponseAgent);
    }

    /**
     * 政策处理 Graph 编排
     */
    public static class PolicyGraph {

        private static final Logger log = LoggerFactory.getLogger(PolicyGraph.class);

        private final PlanningAgent planningAgent;
        private final PolicyRetrievalAgent policyRetrievalAgent;
        private final AnalysisAgent analysisAgent;
        private final WritingAgent writingAgent;
        private final ReviewAgent reviewAgent;
        private final GeneralResponseAgent generalResponseAgent;

        public PolicyGraph(PlanningAgent planningAgent, PolicyRetrievalAgent policyRetrievalAgent,
                          AnalysisAgent analysisAgent, WritingAgent writingAgent,
                          ReviewAgent reviewAgent, GeneralResponseAgent generalResponseAgent) {
            this.planningAgent = planningAgent;
            this.policyRetrievalAgent = policyRetrievalAgent;
            this.analysisAgent = analysisAgent;
            this.writingAgent = writingAgent;
            this.reviewAgent = reviewAgent;
            this.generalResponseAgent = generalResponseAgent;
        }

        public String execute(String question) {
            PolicyContext context = new PolicyContext();
            context.setQuestion(question);

            // 节点 1: 问题分类
            planningAgent.process(context);

            try {
                if (context.isPolicyQuestion()) {
                    // 政策问题流程
                    policyRetrievalAgent.process(context);
                    analysisAgent.process(context);
                    writingAgent.process(context);
                    reviewAgent.process(context);
                } else {
                    // 通用问答
                    generalResponseAgent.process(context);
                }
            } catch (Exception e) {
                // LLM 调用失败 - 降级到 GeneralResponseAgent 直接回答
                log.warn("Policy flow failed, fallback to GeneralResponseAgent: {}", e.getMessage());
                try {
                    generalResponseAgent.process(context);
                } catch (Exception ex) {
                    log.error("Fallback also failed", ex);
                    return "服务暂时不可用，请稍后重试。请检查 DEEPSEEK_API_KEY 是否已设置。";
                }
            }

            return context.getFinalReport() != null ? context.getFinalReport() : "暂无结果";
        }
    }
}

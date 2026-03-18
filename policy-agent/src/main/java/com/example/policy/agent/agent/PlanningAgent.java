package com.example.policy.agent.agent;

import com.example.policy.agent.model.PolicyContext;
import org.springframework.stereotype.Component;

/**
 * 节点 1: PlanningAgent - 政策问题分类器
 * 输入: messages = ["用户问题"]
 * 输出: policyQuestion = true/false, workflow += "planning-agent: classification=xxx"
 */
@Component
public class PlanningAgent {

    private static final String[] POLICY_KEYWORDS = {"政策", "规定", "补贴", "税收", "合规", "申报", "认定", "办法", "条例"};

    public PolicyContext process(PolicyContext context) {
        String question = context.getQuestion();
        boolean isPolicy = containsPolicyKeyword(question);
        context.setPolicyQuestion(isPolicy);
        context.getWorkflow().add("planning-agent: classification=" + (isPolicy ? "policy" : "general"));
        return context;
    }

    private boolean containsPolicyKeyword(String text) {
        if (text == null) return false;
        for (String kw : POLICY_KEYWORDS) {
            if (text.contains(kw)) return true;
        }
        return false;
    }
}

package com.example.policy.agent.agent;

import com.example.policy.agent.model.PolicyContext;
import org.springframework.stereotype.Component;

/**
 * 节点 5: ReviewAgent - 质量审核
 * 输入: finalReport
 * 输出: workflow += "review-agent: passed=true"
 */
@Component
public class ReviewAgent {

    public PolicyContext process(PolicyContext context) {
        String report = context.getFinalReport();
        boolean passed = report != null && !report.isBlank() && report.length() > 50;
        context.getWorkflow().add("review-agent: passed=" + passed);
        return context;
    }
}

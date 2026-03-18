package com.example.policy.agent.agent;

import com.example.policy.agent.model.PolicyContext;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 节点 2: PolicyRetrievalAgent - 调用 policy-mcp-server 检索
 * 输入: question
 * 输出: matchedPolicies, policyOriginalText, workflow += "retrieval-agent: matched=N"
 */
@Component
public class PolicyRetrievalAgent {

    private final RestTemplate restTemplate = new RestTemplate();

    @Value("${policy.mcp-server.url:http://localhost:8081}")
    private String mcpServerUrl;

    public PolicyContext process(PolicyContext context) {
        String query = context.getQuestion();
        String url = mcpServerUrl + "/api/policy/search?q=" + URLEncoder.encode(query, StandardCharsets.UTF_8) + "&topK=50";
        try {
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> policies = restTemplate.getForObject(url, List.class);
            if (policies != null && !policies.isEmpty()) {
                context.getMatchedPolicies().addAll(policies);
                String originalText = policies.stream()
                        .map(p -> {
                            Object c = p.get("content");
                            if (c == null) c = p.get("text");
                            return c != null ? String.valueOf(c) : "";
                        })
                        .filter(s -> !s.isEmpty())
                        .collect(Collectors.joining("\n\n"));
                context.setPolicyOriginalText(originalText);
            } else {
                context.setPolicyOriginalText("");
            }
            context.getWorkflow().add("retrieval-agent: matched=" + (policies != null ? policies.size() : 0));
        } catch (Exception e) {
            context.setPolicyOriginalText("");
            context.getWorkflow().add("retrieval-agent: error=" + e.getMessage());
        }
        return context;
    }
}

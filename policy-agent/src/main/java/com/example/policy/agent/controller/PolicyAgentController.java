package com.example.policy.agent.controller;

import com.example.policy.agent.config.PolicyAgentConfig;
import com.example.policy.agent.service.PolicyStreamService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;

/**
 * 政策 Agent 内部 API - 供 supervisor-agent 调用
 */
@RestController
@RequestMapping("/api/agent")
public class PolicyAgentController {

    private static final Logger log = LoggerFactory.getLogger(PolicyAgentController.class);

    private final PolicyAgentConfig.PolicyGraph policyGraph;
    private final PolicyStreamService policyStreamService;

    public PolicyAgentController(PolicyAgentConfig.PolicyGraph policyGraph,
                                 PolicyStreamService policyStreamService) {
        this.policyGraph = policyGraph;
        this.policyStreamService = policyStreamService;
    }

    @PostMapping("/process")
    public String process(@RequestBody ProcessRequest request) {
        return policyGraph.execute(request.question());
    }

    @PostMapping(value = "/process/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter processStream(@RequestBody ProcessRequest request) {
        SseEmitter emitter = new SseEmitter(120000L);
        policyStreamService.executeStream(request.question())
                .doOnNext(chunk -> {
                    try {
                        emitter.send(SseEmitter.event().data(chunk));
                    } catch (IOException e) {
                        emitter.completeWithError(e);
                    }
                })
                .doOnComplete(() -> {
                    log.info("Stream completed successfully");
                    emitter.complete();
                })
                .doOnError(e -> {
                    log.error("Stream error: {}", e.getMessage());
                    emitter.completeWithError(e);
                })
                .subscribe();
        emitter.onCompletion(() -> log.info("SSE connection closed"));
        emitter.onTimeout(() -> {
            log.warn("SSE timeout - connection timed out after 120s");
            try {
                emitter.send(SseEmitter.event().data("\n\n[响应超时，请重试]"));
            } catch (IOException ignored) {
            }
            emitter.complete();
        });
        return emitter;
    }

    public record ProcessRequest(String question) {}
}

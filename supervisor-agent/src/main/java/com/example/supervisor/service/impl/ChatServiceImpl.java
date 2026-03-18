package com.example.supervisor.service.impl;

import com.example.supervisor.service.ChatService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.scheduler.Schedulers;

import java.util.Map;

/**
 * 聊天服务实现 - 调用 policy-agent（支持流式）
 */
@Service
public class ChatServiceImpl implements ChatService {

    private static final Logger log = LoggerFactory.getLogger(ChatServiceImpl.class);

    @Value("${policy-agent.url:http://localhost:8082}")
    private String policyAgentUrl;

    private final WebClient webClient = WebClient.builder().build();

    @Override
    public String chat(String userId, String chatId, String message, String agentId) {
        String url = policyAgentUrl + "/api/agent/process";
        return webClient.post()
                .uri(url)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("question", message))
                .retrieve()
                .bodyToMono(String.class)
                .block();
    }

    @Override
    public void chatStream(String userId, String chatId, String message, String agentId,
                           java.util.function.Consumer<String> onChunk,
                           Runnable onComplete,
                           java.util.function.Consumer<Throwable> onError) {
        String url = policyAgentUrl + "/api/agent/process/stream";
        webClient.post()
                .uri(url)
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.TEXT_EVENT_STREAM)
                .bodyValue(Map.of("question", message))
                .retrieve()
                .onStatus(status -> status.is5xxServerError(), resp ->
                        resp.bodyToMono(String.class)
                                .map(body -> new RuntimeException("policy-agent 500: " + body)))
                .bodyToFlux(new ParameterizedTypeReference<ServerSentEvent<String>>() {})
                .filter(sse -> sse.data() != null)
                .map(ServerSentEvent::data)
                .doOnNext(onChunk)
                .doOnComplete(onComplete)
                .doOnError(e -> {
                    log.warn("SSE stream error (500 from policy-agent), falling back to sync call: {}", e.getMessage());
                    Schedulers.boundedElastic().schedule(() -> {
                        try {
                            String fallback = chat(userId, chatId, message, agentId);
                            if (fallback != null && !fallback.isEmpty()) {
                                onChunk.accept(fallback);
                            }
                        } catch (Exception ex) {
                            log.error("Fallback sync call failed: {}", ex.getMessage());
                            onError.accept(ex);
                        }
                        onComplete.run();
                    });
                })
                .doOnCancel(() -> {
                    log.info("SSE stream cancelled by client");
                    onComplete.run();
                })
                .subscribe();
    }
}

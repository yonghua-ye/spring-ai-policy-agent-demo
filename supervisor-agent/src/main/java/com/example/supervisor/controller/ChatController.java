package com.example.supervisor.controller;

import com.example.supervisor.service.ChatService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;

/**
 * 聊天 API
 * GET /api/chat - SSE 流式输出
 * GET /api/health - 健康检查
 */
@RestController
@RequestMapping("/api")
public class ChatController {

    private static final Logger log = LoggerFactory.getLogger(ChatController.class);

    private final ChatService chatService;

    public ChatController(ChatService chatService) {
        this.chatService = chatService;
    }

    @GetMapping(value = "/chat", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter chat(@RequestParam(defaultValue = "user_001") String userId,
                           @RequestParam(defaultValue = "chat_001") String chatId,
                           @RequestParam String message,
                           @RequestParam(required = false) String agent_id) {
        SseEmitter emitter = new SseEmitter(120000L);
        chatService.chatStream(userId, chatId, message, agent_id,
                chunk -> {
                    try {
                        emitter.send(SseEmitter.event().data(chunk));
                    } catch (IOException e) {
                        emitter.completeWithError(e);
                    }
                },
                () -> {
                    log.info("Chat completed for user={}", userId);
                    emitter.complete();
                },
                e -> {
                    log.error("Chat error: {}", e.getMessage());
                    emitter.completeWithError(e);
                });
        emitter.onCompletion(() -> log.info("SSE connection closed"));
        emitter.onTimeout(() -> {
            log.warn("SSE timeout for user={}", userId);
            emitter.complete();
        });
        return emitter;
    }

    @PostMapping("/chat/sync")
    public java.util.Map<String, String> chatSync(@RequestParam(defaultValue = "user_001") String userId,
                                                  @RequestParam(defaultValue = "chat_001") String chatId,
                                                  @RequestParam String message,
                                                  @RequestParam(required = false) String agent_id) {
        String content = chatService.chat(userId, chatId, message, agent_id);
        return java.util.Map.of("content", content != null ? content : "");
    }

    @GetMapping("/health")
    public String health() {
        return "OK";
    }
}

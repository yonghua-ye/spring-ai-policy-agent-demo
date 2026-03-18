package com.example.supervisor.service;

/**
 * 聊天服务 - 调用 policy-agent
 */
public interface ChatService {

    /**
     * 处理用户消息，返回完整响应
     *
     * @param agentId 可选，指定 Agent（policy_agent/order_agent/hr_agent），预留扩展
     */
    String chat(String userId, String chatId, String message, String agentId);

    /**
     * 流式处理用户消息 (SSE)
     *
     * @param agentId 可选，指定 Agent，预留扩展
     */
    void chatStream(String userId, String chatId, String message, String agentId,
                    java.util.function.Consumer<String> onChunk,
                    Runnable onComplete,
                    java.util.function.Consumer<Throwable> onError);
}

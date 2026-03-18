<template>
  <div class="chat-interface">
    <div class="agent-selector">
      <div class="agent-label">
        <svg width="16" height="16" viewBox="0 0 24 24" fill="none" xmlns="http://www.w3.org/2000/svg">
          <circle cx="12" cy="12" r="3" stroke="currentColor" stroke-width="2"/>
          <path d="M12 2C6.48 2 2 6.48 2 12s4.48 10 10 10 10-4.48 10-10S17.52 2 12 2zm0 18c-4.42 0-8-3.58-8-8s3.58-8 8-8 8 3.58 8 8-3.58 8-8 8z" fill="currentColor"/>
        </svg>
        <span>选择助手</span>
      </div>
      <select v-model="selectedAgentId" class="agent-select">
        <option value="policy_agent">🏛️ 政策问答助手</option>
        <option value="order_agent" disabled>📦 订单助手 (开发中)</option>
        <option value="hr_agent" disabled>👥 HR 助手 (开发中)</option>
      </select>
    </div>
    <div class="chat-messages" ref="messagesRef">
      <div v-if="messages.length === 0" class="empty-state">
        <div class="empty-state-wrapper">
          <div class="empty-icon-wrapper">
            <div class="empty-icon">💬</div>
            <div class="icon-ring"></div>
            <div class="icon-glow"></div>
          </div>
          <p class="empty-title">政策智能问答</p>
          <p class="empty-hint">输入您的问题，例如：<span class="example-question">供水条例第四条的规定是什么？</span></p>
          <div class="quick-questions">
            <span class="quick-label">试试这些问题：</span>
            <div class="quick-list">
              <button class="quick-btn" @click="quickAsk('什么是政策问答系统？')">什么是政策问答系统？</button>
              <button class="quick-btn" @click="quickAsk('如何使用这个系统查询政策？')">如何查询政策？</button>
            </div>
          </div>
        </div>
      </div>
      <div
        v-for="(msg, i) in messages"
        :key="i"
        :class="['message', msg.role]"
      >
        <div class="message-avatar">
          <span class="avatar-icon">{{ msg.role === 'user' ? '👤' : '🤖' }}</span>
        </div>
        <div class="message-body">
          <div class="message-sender">{{ msg.role === 'user' ? '您' : 'AI 助手' }}</div>
          <div class="content">{{ msg.content }}</div>
        </div>
      </div>
      <div v-if="loading" class="message assistant">
        <div class="message-avatar">
          <span class="avatar-icon">🤖</span>
        </div>
        <div class="message-body">
          <div class="message-sender">AI 助手</div>
          <div class="content typing-indicator">
            <span class="dot"></span>
            <span class="dot"></span>
            <span class="dot"></span>
          </div>
        </div>
      </div>
    </div>
    <div class="chat-input-wrap">
      <div class="chat-input">
        <div class="input-wrapper">
          <input
            v-model="inputText"
            placeholder="输入您的问题，按 Enter 发送..."
            @keydown.enter.prevent="send"
            :disabled="loading"
            class="input-field"
          />
          <button class="send-btn" @click="send" :disabled="loading || !inputText.trim()">
            <svg v-if="!loading" width="20" height="20" viewBox="0 0 24 24" fill="none" xmlns="http://www.w3.org/2000/svg">
              <path d="M22 2L11 13" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"/>
              <path d="M22 2L15 22L11 13L2 9L22 2Z" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"/>
            </svg>
            <span v-else class="btn-loading"></span>
          </button>
        </div>
      </div>
      <p class="input-hint">AI 生成的内容仅供参考，请核实重要信息</p>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, nextTick } from 'vue'
import { chatStream } from '../api/chat'

const selectedAgentId = ref('policy_agent')
const messages = ref<{ role: string; content: string }[]>([])
const inputText = ref('')
const loading = ref(false)
const messagesRef = ref<HTMLElement>()

function quickAsk(question: string) {
  inputText.value = question
  send()
}

async function send() {
  const text = inputText.value.trim()
  if (!text || loading.value) return

  messages.value.push({ role: 'user', content: text })
  inputText.value = ''
  loading.value = true

  let assistantContent = ''
  messages.value.push({ role: 'assistant', content: '' })
  const assistantIdx = messages.value.length - 1

  try {
    await chatStream(text, {
      agentId: selectedAgentId.value,
      onChunk: (chunk) => {
        assistantContent += chunk
        messages.value[assistantIdx].content = assistantContent
        nextTick(() => {
          messagesRef.value?.scrollTo(0, messagesRef.value.scrollHeight)
        })
      },
      onDone: () => {
        loading.value = false
      },
      onError: (err) => {
        messages.value[assistantIdx].content = '错误：' + err.message
        loading.value = false
      },
    })
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.chat-interface {
  display: flex;
  flex-direction: column;
  height: 100%;
  min-height: 0;
  max-width: 900px;
  margin: 0 auto;
  width: 100%;
  background: var(--bg-card);
  box-shadow: var(--shadow-lg);
  border-radius: var(--radius-lg);
  overflow: hidden;
}

.agent-selector {
  display: flex;
  align-items: center;
  gap: 0.75rem;
  padding: 1rem 1.5rem;
  background: linear-gradient(135deg, var(--primary-subtle) 0%, var(--bg-card) 100%);
  border-bottom: 1px solid var(--border);
}

.agent-label {
  display: flex;
  align-items: center;
  gap: 0.5rem;
  font-size: 0.85rem;
  color: var(--text-secondary);
  font-weight: 500;
}

.agent-label svg {
  color: var(--primary);
}

.agent-select {
  padding: 0.5rem 1rem;
  border: 1px solid var(--border);
  border-radius: var(--radius-full);
  font-size: 0.9rem;
  font-weight: 500;
  cursor: pointer;
  background: var(--bg-input);
  color: var(--text);
  transition: all var(--transition);
  box-shadow: var(--shadow-sm);
}

.agent-select:hover {
  border-color: var(--primary);
}

.agent-select:focus {
  outline: none;
  border-color: var(--primary);
  box-shadow: 0 0 0 3px var(--border-focus);
}

.chat-messages {
  flex: 1;
  overflow-y: auto;
  padding: 1.5rem;
  background: var(--bg-chat);
  scroll-behavior: smooth;
}

.empty-state {
  display: flex;
  align-items: center;
  justify-content: center;
  min-height: 100%;
  padding: 2rem;
}

.empty-state-wrapper {
  text-align: center;
  max-width: 500px;
}

.empty-icon-wrapper {
  position: relative;
  display: inline-block;
  margin-bottom: 1.5rem;
}

.empty-icon {
  font-size: 4rem;
  display: inline-block;
  animation: float 3s ease-in-out infinite;
  filter: drop-shadow(0 4px 8px rgba(0, 0, 0, 0.1));
}

.icon-ring {
  position: absolute;
  top: 50%;
  left: 50%;
  transform: translate(-50%, -50%);
  width: 100px;
  height: 100px;
  border: 2px dashed var(--border);
  border-radius: 50%;
  animation: rotate 20s linear infinite;
}

.icon-glow {
  position: absolute;
  top: 50%;
  left: 50%;
  transform: translate(-50%, -50%);
  width: 80px;
  height: 80px;
  background: radial-gradient(circle, rgba(99, 102, 241, 0.2) 0%, transparent 70%);
  border-radius: 50%;
  animation: pulse 2s ease-in-out infinite;
}

@keyframes float {
  0%, 100% { transform: translateY(0); }
  50% { transform: translateY(-10px); }
}

@keyframes rotate {
  to { transform: translate(-50%, -50%) rotate(360deg); }
}

@keyframes pulse {
  0%, 100% { opacity: 0.5; transform: translate(-50%, -50%) scale(1); }
  50% { opacity: 0.8; transform: translate(-50%, -50%) scale(1.1); }
}

.empty-title {
  font-size: 1.5rem;
  font-weight: 700;
  color: var(--text);
  margin: 0 0 0.5rem 0;
  background: linear-gradient(135deg, var(--primary) 0%, var(--primary-dark) 100%);
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
  background-clip: text;
}

.empty-hint {
  font-size: 0.95rem;
  color: var(--text-muted);
  margin: 0 0 1.5rem 0;
}

.example-question {
  color: var(--primary);
  font-weight: 500;
  background: var(--primary-subtle);
  padding: 0.2rem 0.5rem;
  border-radius: var(--radius-sm);
}

.quick-questions {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 0.75rem;
}

.quick-label {
  font-size: 0.85rem;
  color: var(--text-muted);
  font-weight: 500;
}

.quick-list {
  display: flex;
  flex-wrap: wrap;
  gap: 0.5rem;
  justify-content: center;
}

.quick-btn {
  padding: 0.5rem 1rem;
  background: var(--bg-card);
  border: 1px solid var(--border);
  border-radius: var(--radius-full);
  font-size: 0.85rem;
  color: var(--text-secondary);
  cursor: pointer;
  transition: all var(--transition);
  font-weight: 500;
}

.quick-btn:hover {
  border-color: var(--primary);
  color: var(--primary);
  background: var(--primary-subtle);
  transform: translateY(-2px);
  box-shadow: var(--shadow);
}

.message {
  display: flex;
  gap: 0.875rem;
  margin-bottom: 1.5rem;
  align-items: flex-start;
  animation: messageSlideIn 0.3s var(--ease-bounce);
}

@keyframes messageSlideIn {
  from {
    opacity: 0;
    transform: translateY(10px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

.message.user {
  flex-direction: row-reverse;
}

.message:last-child {
  margin-bottom: 0;
}

.message-avatar {
  width: 40px;
  height: 40px;
  border-radius: var(--radius);
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  font-size: 1.25rem;
  background: var(--bg-card);
  box-shadow: var(--shadow);
  border: 1px solid var(--border);
}

.message.user .message-avatar {
  background: linear-gradient(135deg, var(--primary) 0%, var(--primary-dark) 100%);
  border: none;
}

.message-body {
  max-width: 75%;
  display: flex;
  flex-direction: column;
  gap: 0.375rem;
}

.message.user .message-body {
  align-items: flex-end;
}

.message-sender {
  font-size: 0.8rem;
  font-weight: 600;
  color: var(--text-secondary);
  padding: 0 0.25rem;
}

.message.user .message-sender {
  color: var(--primary);
}

.content {
  padding: 0.875rem 1.125rem;
  border-radius: var(--radius);
  white-space: pre-wrap;
  font-size: 0.95rem;
  line-height: 1.65;
  word-break: break-word;
}

.message.user .content {
  background: linear-gradient(135deg, var(--primary) 0%, var(--primary-dark) 100%);
  color: white;
  border-bottom-right-radius: 4px;
  box-shadow: var(--shadow-md);
}

.message.assistant .content {
  background: var(--bg-card);
  color: var(--text);
  box-shadow: var(--shadow);
  border: 1px solid var(--border);
  border-bottom-left-radius: 4px;
}

.typing-indicator {
  display: flex;
  align-items: center;
  gap: 0.25rem;
  padding: 0.75rem 1rem !important;
  background: var(--bg-card) !important;
}

.typing-indicator .dot {
  width: 8px;
  height: 8px;
  background: var(--text-muted);
  border-radius: 50%;
  animation: typing 1.4s ease-in-out infinite;
}

.typing-indicator .dot:nth-child(2) {
  animation-delay: 0.2s;
}

.typing-indicator .dot:nth-child(3) {
  animation-delay: 0.4s;
}

@keyframes typing {
  0%, 60%, 100% {
    transform: translateY(0);
    opacity: 0.4;
  }
  30% {
    transform: translateY(-8px);
    opacity: 1;
  }
}

.chat-input-wrap {
  padding: 1rem 1.5rem 1.25rem;
  background: var(--bg-card);
  border-top: 1px solid var(--border);
}

.chat-input {
  display: flex;
  gap: 0.75rem;
}

.input-wrapper {
  flex: 1;
  display: flex;
  align-items: center;
  background: var(--bg-input);
  border: 2px solid var(--border);
  border-radius: var(--radius-full);
  padding: 0.375rem;
  transition: all var(--transition);
  box-shadow: var(--shadow-sm);
}

.input-wrapper:focus-within {
  border-color: var(--primary);
  box-shadow: 0 0 0 4px var(--border-focus), var(--shadow-md);
}

.input-field {
  flex: 1;
  padding: 0.625rem 1rem;
  border: none;
  background: transparent;
  font-size: 0.95rem;
  font-family: inherit;
  color: var(--text);
}

.input-field:focus {
  outline: none;
}

.input-field::placeholder {
  color: var(--text-muted);
}

.send-btn {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 42px;
  height: 42px;
  background: linear-gradient(135deg, var(--primary) 0%, var(--primary-dark) 100%);
  color: white;
  border: none;
  border-radius: var(--radius-full);
  cursor: pointer;
  transition: all var(--transition);
  flex-shrink: 0;
}

.send-btn:hover:not(:disabled) {
  transform: scale(1.05);
  box-shadow: var(--shadow-md), var(--glow);
}

.send-btn:active:not(:disabled) {
  transform: scale(0.95);
}

.send-btn:disabled {
  opacity: 0.4;
  cursor: not-allowed;
}

.btn-loading {
  display: inline-block;
  width: 20px;
  height: 20px;
  border: 2px solid rgba(255, 255, 255, 0.3);
  border-top-color: white;
  border-radius: 50%;
  animation: spin 0.7s linear infinite;
}

@keyframes spin {
  to { transform: rotate(360deg); }
}

.input-hint {
  text-align: center;
  font-size: 0.75rem;
  color: var(--text-muted);
  margin-top: 0.625rem;
}

@media (max-width: 640px) {
  .chat-interface {
    border-radius: 0;
    box-shadow: none;
  }

  .agent-selector {
    padding: 0.75rem 1rem;
    flex-wrap: wrap;
  }

  .chat-messages {
    padding: 1rem;
  }

  .message-body {
    max-width: 85%;
  }

  .empty-icon {
    font-size: 3rem;
  }

  .empty-title {
    font-size: 1.25rem;
  }

  .chat-input-wrap {
    padding: 0.75rem 1rem 1rem;
  }

  .input-hint {
    font-size: 0.7rem;
  }
}
</style>

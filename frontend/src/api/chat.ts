/**
 * SSE 流式聊天 API
 */

import { getApiBaseUrl, getDefaultChatId, getDefaultUserId } from '../stores/config'

const API_BASE = getApiBaseUrl()
const DEFAULT_CHAT_ID = getDefaultChatId()
const DEFAULT_USER_ID = getDefaultUserId()

export interface ChatStreamOptions {
  userId?: string
  chatId?: string
  agentId?: string
  onChunk?: (chunk: string) => void
  onDone?: () => void
  onError?: (err: Error) => void
}

/**
 * 发送消息，通过 SSE 流式接收回复
 */
export async function chatStream(
  message: string,
  options: ChatStreamOptions = {}
): Promise<void> {
  const userId = options.userId ?? DEFAULT_USER_ID
  const chatId = options.chatId ?? DEFAULT_CHAT_ID
  const params = new URLSearchParams({ userId, chatId, message })
  if (options.agentId) {
    params.set('agent_id', options.agentId)
  }
  const url = `${API_BASE}/api/chat?${params}`

  const response = await fetch(url, {
    method: 'GET',
    headers: { Accept: 'text/event-stream' },
  })

  if (!response.ok) {
    options.onError?.(new Error(`HTTP ${response.status}`))
    return
  }

  const reader = response.body?.getReader()
  if (!reader) {
    options.onError?.(new Error('No response body'))
    return
  }

  const decoder = new TextDecoder('utf-8')
  let buffer = ''

  try {
    while (true) {
      const { done, value } = await reader.read()
      if (done) break
      buffer += decoder.decode(value, { stream: true })
      const lines = buffer.split(/\r?\n/)
      buffer = lines.pop() ?? ''
      for (const line of lines) {
        if (line.startsWith('data:')) {
          const data = line.slice(5).replace(/^\s+/, '')
          if (data !== '[DONE]' && data.length > 0) {
            options.onChunk?.(data)
          }
        }
      }
    }
    options.onDone?.()
  } catch (e) {
    options.onError?.(e instanceof Error ? e : new Error(String(e)))
  }
}

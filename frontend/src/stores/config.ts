/**
 * 前端配置
 *
 * 统一管理系统配置项，优先使用环境变量，回退到默认值
 */

const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || 'http://localhost:10008'
const DEFAULT_CHAT_ID = import.meta.env.VITE_DEFAULT_CHAT_ID || 'chat_001'
const DEFAULT_USER_ID = import.meta.env.VITE_DEFAULT_USER_ID || 'user_001'

/**
 * 获取 API 基础 URL
 */
export function getApiBaseUrl(): string {
  return API_BASE_URL
}

/**
 * 获取默认聊天 ID
 */
export function getDefaultChatId(): string {
  return DEFAULT_CHAT_ID
}

/**
 * 获取默认用户 ID
 */
export function getDefaultUserId(): string {
  return DEFAULT_USER_ID
}

/**
 * 构建完整的 API 路径
 * @param path API 端点路径
 * @returns 完整的 URL
 */
export function buildApiUrl(path: string): string {
  const cleanPath = path.startsWith('/') ? path.slice(1) : path
  return `${API_BASE_URL}/${cleanPath}`
}

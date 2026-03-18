# Spring AI 政策智能问答系统

基于开发文档设计的政策智能问答系统骨架，包含多模块 Maven 工程和 Vue3 前端。

## 项目结构

```
spring-ai-policy-agent-demo/
├── policy-mcp-server/     # 政策数据服务 (8081)
├── policy-agent/         # 政策处理 Agent (8082)
├── supervisor-agent/     # 总控服务 (10008)
├── frontend/             # Vue3 前端
└── docs/ARCHITECTURE.md   # 架构文档
```

## 快速开始

### 1. 环境要求
****
- JDK 17
- PostgreSQL (含 pgvector 扩展)
- Node.js 18+

### 2. 配置

- **policy-mcp-server**: 需本地运行 Ollama，执行 `ollama pull bge-m3`；可配置 `OLLAMA_BASE_URL`（默认 `http://localhost:11434`）
- **policy-agent / supervisor-agent**: 配置 `DEEPSEEK_API_KEY`（DeepSeek API Key）
- 前端 `.env` 中配置 `VITE_API_BASE_URL=http://localhost:10008`

### 3. 启动顺序

```bash
# 1. 启动 PostgreSQL (需 pgvector)
# 2. 编译并启动后端
./mvnw clean install
./mvnw -pl policy-mcp-server spring-boot:run &
./mvnw -pl policy-agent spring-boot:run &
./mvnw -pl supervisor-agent spring-boot:run

# 4. 启动前端
cd frontend && npm install && npm run dev
```

### 4. 访问

- 前端: http://localhost:5173
- 健康检查: http://localhost:10008/api/health

## 待实现

- policy-mcp-server: `importPolicy` 文件解析与向量化
- policy-mcp-server: `policy_document` 表及 pgvector 初始化

## 模型配置

| 用途 | 模型 | 说明 |
|------|------|------|
| LLM (对话/分析/报告) | DeepSeek | 需配置 `DEEPSEEK_API_KEY` |
| Embedding (向量化) | Ollama bge-m3 | 需本地 Ollama，`ollama pull bge-m3` |

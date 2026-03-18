# 政策智能问答系统 - 架构文档

## 项目结构

```
spring-ai-policy-agent-demo/
├── pom.xml                    # 父工程
├── policy-mcp-server/         # 政策数据服务 (端口: 8081)
├── policy-agent/              # 政策处理 Agent (端口: 8082)
├── supervisor-agent/           # 总控服务 (端口: 10008)
├── frontend/                  # Vue3 前端
└── docs/
    └── ARCHITECTURE.md        # 本文档
```

## 服务说明

### policy-mcp-server (8081)

- **职责**: 政策文件解析、向量化存储、向量检索、MCP 工具暴露
- **API**:
  - `POST /api/policy/import` - 文件上传解析
  - `GET /api/policy/search?q=xxx&topK=5` - 向量检索
  - `GET /mcp/tools` - MCP 工具发现

### policy-agent (8082)

- **职责**: Graph 编排、问题分类、条款分析、报告生成
- **Agent 流程**: PlanningAgent → PolicyRetrievalAgent → AnalysisAgent → WritingAgent → ReviewAgent
- **API**: `POST /api/agent/process` - 处理用户问题 (供 supervisor 调用)

### supervisor-agent (10008)

- **职责**: 总控、路由、SSE 流式聊天
- **API**:
  - `GET /api/chat?userId=&chatId=&message=` - SSE 流式聊天
  - `GET /api/health` - 健康检查

### frontend

- Vue3 + Vite
- 配置: `.env` 中 `VITE_API_BASE_URL=http://localhost:10008`

## 数据流

```
用户 → 前端 → supervisor-agent → policy-agent → policy-mcp-server (检索)
                                    ↓
                               DashScope LLM (分析/生成)
```

## 启动顺序

1. PostgreSQL (含 pgvector 扩展)
2. policy-mcp-server
3. policy-agent
4. supervisor-agent
5. frontend: `npm run dev`

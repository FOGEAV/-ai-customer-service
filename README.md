# AI Customer Service

企业级智能客服系统 - 基于 RAG、MCP 和 Skills 技术栈

## 技术栈

- **后端框架:** Spring Boot 3.x
- **AI 框架:** LangChain4j
- **向量数据库:** Qdrant
- **关系数据库:** MySQL 8.x
- **LLM:** 多模型支持（Mimo、DeepSeek、通义千问、OpenAI、智谱）- 动态配置
- **工具协议:** MCP (Model Context Protocol)
- **前端:** Vue3 + Element Plus
- **流式通信:** SSE (Server-Sent Events)

## 核心功能

1. **知识库管理** - 文档上传、切分、向量化
2. **RAG 检索** - 向量检索 + 混合检索（RRF 算法）
3. **MCP 工具协议** - 标准化工具暴露
4. **Skills 技能系统** - 复杂业务逻辑封装
5. **多轮对话** - 上下文管理
6. **流式输出** - SSE 实现

## 快速开始

### 1. 启动依赖服务

```bash
docker-compose up -d
```

### 2. 配置环境变量

```bash
export QWEN_API_KEY=your-api-key
export OPENAI_API_KEY=your-api-key
export ZHIPU_API_KEY=your-api-key
```

### 3. 启动后端

```bash
cd backend
mvn spring-boot:run
```

### 4. 启动前端

```bash
cd frontend
npm install
npm run dev
```

## API 文档

### 对话 API

- `POST /api/chat/session` - 创建新会话
- `POST /api/chat/send` - 发送消息
- `GET /api/chat/stream` - 流式对话（SSE）
- `GET /api/chat/history` - 获取历史记录

### 知识库 API

- `POST /api/knowledge/base` - 创建知识库
- `GET /api/knowledge/base/list` - 知识库列表
- `POST /api/knowledge/document/upload` - 上传文档
- `GET /api/knowledge/document/status` - 文档状态
- `DELETE /api/knowledge/document/{id}` - 删除文档

### LLM 配置 API

- `GET /api/llm/providers` - 获取供应商列表
- `GET /api/llm/templates` - 获取预置模板
- `POST /api/llm/providers` - 保存/更新供应商
- `DELETE /api/llm/providers/{id}` - 删除供应商
- `POST /api/llm/switch` - 切换当前供应商
- `GET /api/llm/current` - 获取当前供应商

### MCP 端点

- `GET /mcp/sse` - SSE 端点
- `POST /mcp/jsonrpc` - JSON-RPC 端点

## 项目结构

```
ai-customer-service/
├── backend/                    # Spring Boot 后端
│   ├── src/main/java/
│   │   └── com/example/aicustomer/
│   │       ├── config/         # 配置类
│   │       ├── controller/     # REST API
│   │       ├── service/        # 业务逻辑
│   │       │   ├── chat/       # 对话服务
│   │       │   ├── knowledge/  # 知识库服务
│   │       │   ├── agent/      # Agent 引擎
│   │       │   ├── skill/      # Skills 技能系统
│   │       │   └── mcp/        # MCP 服务
│   │       ├── model/          # 实体类
│   │       └── repository/     # 数据访问
│   └── pom.xml
├── frontend/                   # Vue3 前端
├── mcp-server/                 # MCP Server（独立模块）
└── docker-compose.yml          # Qdrant + MySQL
```

## 简历亮点

- 基于 RAG 技术实现企业知识库问答
- 实现混合检索（向量 + BM25），通过 RRF 算法融合排序
- 基于 MCP 协议实现标准化工具集成
- 设计 Skills 技能系统，支持复杂工作流编排
- 采用 SSE 实现流式输出
- 支持多模型切换

## License

MIT

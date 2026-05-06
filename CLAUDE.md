# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project Overview

Enterprise AI Customer Service system with RAG (Retrieval-Augmented Generation), MCP (Model Context Protocol), and a skill-based agent architecture. Built with Spring Boot 3.2.5, Java 17, LangChain4j 0.36.0.

## Build & Run Commands

```bash
# Build (from ai-customer-service/backend/)
./mvnw clean package -DskipTests

# Run tests
./mvnw test

# Run single test class
./mvnw test -Dtest=ClassName

# Start infrastructure (from ai-customer-service/)
docker-compose up -d    # MySQL 8.0 + Qdrant vector DB

# Run application
./mvnw spring-boot:run
# Application starts on port 8080
```

## Architecture

### Core Agent Pipeline (request flow)

`ChatController` → `ChatService` → `AgentEngine` → `SkillRegistry` → `Skill.execute()`

**AgentEngine** (`service/agent/AgentEngine.java`) is the central orchestrator:
1. Uses LLM to perform intent recognition (with keyword fallback)
2. Matches intent to a registered `Skill` via `SkillRegistry`
3. Builds `SkillContext` and executes the matched skill
4. Returns `AgentResponse` with the skill's output

### Skill System

`Skill` interface (`service/skill/Skill.java`) — all capabilities implement this. Skills self-describe via `SkillDescriptor` (name, description, examples, parameters) which the AgentEngine exposes to the LLM for intent matching.

Built-in skills in `service/skill/skills/`:
- `KnowledgeQaSkill` — RAG-based knowledge base Q&A (default fallback)
- `OrderQuerySkill`, `LogisticsQuerySkill` — business query skills
- `FaqQuerySkill` — FAQ matching
- `ChitchatSkill` — casual conversation
- `HumanTransferSkill` — escalate to human agent

Skills auto-register via `SkillConfig` scanning all Spring `@Component` beans implementing `Skill`.

### RAG Pipeline

`KnowledgeController` → `KnowledgeService` → `DocumentProcessor` + `EmbeddingService` + `VectorStoreService`

- Documents are chunked (`DocumentProcessor`), embedded (`EmbeddingService`), and stored in Qdrant (`VectorStoreService` uses Qdrant REST API directly, not the gRPC client)
- `RagService` performs vector search + LLM answer generation. Supports hybrid search (vector + keyword via RRF), though keyword search is a stub (`TODO` in `RagService.java:80`)
- Vector dimension: 512, distance: Cosine
- Collection name configured via `app.knowledge.collection`

### LLM Layer

`LlmServiceImpl` (`service/llm/LlmServiceImpl.java`):
- Provider configs stored in DB (`LlmProvider` entity), loaded at startup
- Uses LangChain4j `OpenAiChatModel` — compatible with OpenAI-format APIs (DeepSeek, Qwen, Zhipu, Mimo)
- Switch providers at runtime via `LlmController`
- Streaming is simulated (fetches full response, then emits character-by-character)

### MCP (Model Context Protocol)

Full MCP server implementation in `service/mcp/`:
- `McpServer` handles JSON-RPC 2.0 protocol (initialize, tools/list, tools/call, ping)
- `McpToolRegistry` discovers tools via `@McpTool` annotation on methods, `@McpParam` on parameters
- `McpController` exposes two transports: SSE (`/mcp/sse` + `/mcp/message`) and HTTP (`/mcp/jsonrpc`)
- MCP tools live in `service/mcp/tools/` (OrderQueryTool, LogisticsQueryTool, KnowledgeSearchTool, ChitchatTool)

### API Endpoints

| Path | Purpose |
|------|---------|
| `POST /api/chat/send` | Synchronous chat |
| `GET /api/chat/stream` | SSE streaming chat |
| `POST /api/chat/session` | Create session |
| `GET /api/knowledge/base/list` | List knowledge bases |
| `POST /api/knowledge/document/upload` | Upload document |
| `GET/POST /mcp/sse`, `/mcp/message` | MCP SSE transport |
| `POST /mcp/jsonrpc` | MCP HTTP transport |

## Configuration

- `application.yml` — main config (server, DB, LLM providers, Qdrant, app settings)
- `AppConfig` — app-level config (`app.chat.*`, `app.knowledge.*`)
- `LlmConfig` — LLM provider config (`llm.*`)
- Environment variables for API keys: `MIMO_API_KEY`, `DEEPSEEK_API_KEY`, `QWEN_API_KEY`, `OPENAI_API_KEY`, `ZHIPU_API_KEY`

## Key Dependencies

- **Spring Boot 3.2.5** — web, JPA, validation
- **LangChain4j 0.36.0** — LLM integration (OpenAI-compatible)
- **Qdrant** — vector database (REST API on port 6333, gRPC on 6334)
- **MySQL 8.0** — relational storage
- **Lombok** — boilerplate reduction

## Conventions

- Entities use JPA + Lombok `@Data`
- REST responses wrapped in `Result<T>` (`common/Result.java`)
- Chinese comments and user-facing strings throughout
- No test files currently exist in the project

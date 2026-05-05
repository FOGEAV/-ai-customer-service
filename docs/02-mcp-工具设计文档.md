# MCP 工具实现设计文档

## 1. 概述

### 1.1 什么是 MCP

MCP (Model Context Protocol) 是 Anthropic 提出的标准化协议，用于 AI 应用与外部工具的集成。

### 1.2 目标

实现 MCP Server，将系统能力暴露为标准化工具，支持：
- 被其他 AI 应用（如 Claude Desktop）调用
- 工具标准化、可复用
- 展示协议实现能力（简历亮点）

### 1.3 当前状态

| 组件 | 状态 |
|------|------|
| MCP 注解框架 | ✅ 已有 |
| MCP Server | ⚠️ 基础框架 |
| MCP 工具实现 | ❌ 未实现 |
| MCP 客户端 | ❌ 未实现 |

---

## 2. MCP 协议规范

### 2.1 核心概念

```
┌─────────────────┐     ┌─────────────────┐
│   MCP Client    │────▶│   MCP Server    │
│  (AI 应用)      │◀────│  (工具提供方)    │
└─────────────────┘     └─────────────────┘
        │                       │
        │   JSON-RPC 2.0        │
        │   + SSE/stdio         │
        ▼                       ▼
┌─────────────────┐     ┌─────────────────┐
│   工具调用       │     │   工具执行       │
│   资源访问       │     │   资源返回       │
│   Prompt 模板    │     │   模板渲染       │
└─────────────────┘     └─────────────────┘
```

### 2.2 支持的功能

- **Tools**：可调用的函数
- **Resources**：可读取的数据源
- **Prompts**：预定义的 Prompt 模板

---

## 3. 工具设计

### 3.1 工具列表

| 工具名 | 描述 | 参数 |
|--------|------|------|
| query_order | 查询订单状态 | order_no: string |
| query_logistics | 查询物流信息 | order_no: string |
| search_knowledge | 搜索知识库 | query: string |
| create_session | 创建对话会话 | 无 |
| send_message | 发送消息 | session_id, message |
| list_knowledge_bases | 列出知识库 | 无 |
| upload_document | 上传文档 | kb_id, content, filename |

### 3.2 工具定义示例

```json
{
  "name": "query_order",
  "description": "查询订单状态和详情",
  "inputSchema": {
    "type": "object",
    "properties": {
      "order_no": {
        "type": "string",
        "description": "订单号"
      }
    },
    "required": ["order_no"]
  }
}
```

---

## 4. 实现方案

### 4.1 工具注册

```java
@Component
public class McpTools {

    @McpTool(name = "query_order", description = "查询订单状态")
    public OrderInfo queryOrder(
            @McpParam(name = "order_no", description = "订单号") String orderNo) {
        // 实现查询逻辑
    }

    @McpTool(name = "search_knowledge", description = "搜索知识库")
    public SearchResult searchKnowledge(
            @McpParam(name = "query", description = "搜索关键词") String query) {
        // 调用 RAG 检索
    }

    @McpTool(name = "create_session", description = "创建对话会话")
    public String createSession() {
        // 创建新会话
    }

    @McpTool(name = "send_message", description = "发送消息并获取回复")
    public ChatResponse sendMessage(
            @McpParam(name = "session_id") String sessionId,
            @McpParam(name = "message") String message) {
        // 发送消息
    }
}
```

### 4.2 MCP Server 端点

```java
@RestController
@RequestMapping("/mcp")
public class McpController {

    // SSE 端点 - 流式通信
    @GetMapping(value = "/sse", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter sseEndpoint() { ... }

    // JSON-RPC 端点 - 请求/响应
    @PostMapping("/jsonrpc")
    public McpResponse jsonRpcEndpoint(@RequestBody McpRequest request) { ... }
}
```

### 4.3 通信流程

```
1. Client 连接 /mcp/sse
2. Server 发送 initialized 事件
3. Client 发送 tools/list 请求
4. Server 返回工具列表
5. Client 发送 tools/call 请求
6. Server 执行工具并返回结果
```

---

## 5. MCP 客户端实现

### 5.1 Java 客户端

```java
public class McpClient {

    private final HttpClient httpClient;
    private final String serverUrl;

    public McpClient(String serverUrl) {
        this.serverUrl = serverUrl;
        this.httpClient = HttpClient.newHttpClient();
    }

    public List<Tool> listTools() {
        McpRequest request = new McpRequest("tools/list", null);
        McpResponse response = sendRequest(request);
        // 解析工具列表
    }

    public Object callTool(String name, Map<String, Object> args) {
        McpRequest request = new McpRequest("tools/call",
            Map.of("name", name, "arguments", args));
        McpResponse response = sendRequest(request);
        // 返回结果
    }
}
```

### 5.2 使用示例

```java
McpClient client = new McpClient("http://localhost:8080/mcp");

// 列出工具
List<Tool> tools = client.listTools();

// 调用工具
Object result = client.callTool("query_order",
    Map.of("order_no", "ORD20260101001"));
```

---

## 6. 与 Claude Desktop 集成

### 6.1 配置文件

```json
// ~/.claude/claude_desktop_config.json
{
  "mcpServers": {
    "ai-customer-service": {
      "url": "http://localhost:8080/mcp/sse"
    }
  }
}
```

### 6.2 使用方式

配置后，Claude Desktop 可以直接调用系统工具：
- "帮我查一下订单 ORD20260101001 的状态"
- "搜索知识库中关于退款的信息"

---

## 7. 测试方案

### 7.1 单元测试

```java
@Test
void testQueryOrder() {
    McpClient client = new McpClient("http://localhost:8080/mcp");
    Object result = client.callTool("query_order",
        Map.of("order_no", "ORD20260101001"));
    assertNotNull(result);
}
```

### 7.2 集成测试

使用 MCP Inspector 测试：
```bash
npx @modelcontextprotocol/inspector http://localhost:8080/mcp/sse
```

---

## 8. 实施计划

| 阶段 | 任务 | 工时 |
|------|------|------|
| 1 | MCP Server 框架完善 | 4h |
| 2 | 工具实现（订单、物流、知识库） | 6h |
| 3 | MCP 客户端实现 | 4h |
| 4 | SSE 通信实现 | 4h |
| 5 | 测试与调试 | 4h |
| 6 | Claude Desktop 集成测试 | 2h |

**总计：约 3 天**

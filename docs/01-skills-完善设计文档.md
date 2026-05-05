# Skills 技能完善设计文档

## 1. 概述

### 1.1 目标
将现有模拟数据的 Skills 改造为真实业务逻辑，提升项目的实际可用性和简历含金量。

### 1.2 当前状态

| 技能 | 当前实现 | 目标实现 |
|------|----------|----------|
| order_query | 固定返回模拟数据 | 查询真实订单数据 |
| logistics_query | 固定返回模拟物流 | 查询真实物流信息 |
| chitchat | 固定回复 | 调用 LLM 自由对话 |
| human_transfer | 固定回复 | 记录转人工请求 |
| knowledge_qa | RAG 检索 | ✅ 已完成 |

---

## 2. 订单查询技能

### 2.1 数据库设计

```sql
-- 订单表
CREATE TABLE orders (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    order_no VARCHAR(50) NOT NULL UNIQUE,
    user_id BIGINT,
    status VARCHAR(20) NOT NULL,  -- PENDING/PAID/SHIPPED/COMPLETED/CANCELLED
    total_amount DECIMAL(10,2),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);

-- 订单明细表
CREATE TABLE order_items (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    order_id BIGINT NOT NULL,
    product_name VARCHAR(200),
    quantity INT,
    price DECIMAL(10,2),
    FOREIGN KEY (order_id) REFERENCES orders(id)
);
```

### 2.2 实现方案

```java
@Service
public class OrderQuerySkill implements Skill {

    private final OrderRepository orderRepository;

    @Override
    public SkillResult execute(SkillContext context) {
        String input = context.getInput();
        String orderNo = extractOrderNo(input);

        if (orderNo == null) {
            return SkillResult.error("请提供订单号");
        }

        Order order = orderRepository.findByOrderNo(orderNo);
        if (order == null) {
            return SkillResult.success("未找到订单：" + orderNo);
        }

        String response = String.format(
            "订单 %s 状态：%s\n金额：%.2f 元\n下单时间：%s",
            order.getOrderNo(),
            getStatusText(order.getStatus()),
            order.getTotalAmount(),
            order.getCreatedAt()
        );

        return SkillResult.success(response);
    }
}
```

### 2.3 测试数据

```sql
INSERT INTO orders (order_no, status, total_amount) VALUES
('ORD20260101001', 'SHIPPED', 299.00),
('ORD20260101002', 'PAID', 1599.00),
('ORD20260101003', 'COMPLETED', 49.90);
```

---

## 3. 物流查询技能

### 3.1 数据库设计

```sql
-- 物流表
CREATE TABLE logistics (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    order_no VARCHAR(50) NOT NULL,
    tracking_no VARCHAR(50),
    carrier VARCHAR(50),  -- SF/YTO/ZTO/STO
    status VARCHAR(20),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP
);

-- 物流轨迹表
CREATE TABLE logistics_tracking (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    logistics_id BIGINT NOT NULL,
    description VARCHAR(500),
    location VARCHAR(200),
    tracked_at DATETIME,
    FOREIGN KEY (logistics_id) REFERENCES logistics(id)
);
```

### 3.2 实现方案

```java
@Service
public class LogisticsQuerySkill implements Skill {

    private final LogisticsRepository logisticsRepository;

    @Override
    public SkillResult execute(SkillContext context) {
        String input = context.getInput();
        String orderNo = extractOrderNo(input);

        if (orderNo == null) {
            return SkillResult.error("请提供订单号");
        }

        Logistics logistics = logisticsRepository.findByOrderNo(orderNo);
        if (logistics == null) {
            return SkillResult.success("未找到物流信息");
        }

        List<LogisticsTracking> trackings =
            logisticsRepository.findTrackings(logistics.getId());

        StringBuilder sb = new StringBuilder();
        sb.append("物流单号：").append(logistics.getTrackingNo()).append("\n");
        sb.append("承运商：").append(logistics.getCarrier()).append("\n");
        sb.append("状态：").append(logistics.getStatus()).append("\n\n");
        sb.append("物流轨迹：\n");

        for (LogisticsTracking t : trackings) {
            sb.append(String.format("%s - %s [%s]\n",
                t.getTrackedAt(), t.getDescription(), t.getLocation()));
        }

        return SkillResult.success(sb.toString());
    }
}
```

### 3.3 测试数据

```sql
INSERT INTO logistics (order_no, tracking_no, carrier, status) VALUES
('ORD20260101001', 'SF1234567890', '顺丰速运', '运输中');

INSERT INTO logistics_tracking (logistics_id, description, location, tracked_at) VALUES
(1, '包裹已揽收', '上海浦东', '2026-01-15 10:00:00'),
(1, '包裹已发出', '上海转运中心', '2026-01-15 18:00:00'),
(1, '包裹到达', '北京转运中心', '2026-01-16 10:30:00');
```

---

## 4. 闲聊技能

### 4.1 实现方案

```java
@Service
public class ChitchatSkill implements Skill {

    private final LlmService llmService;

    @Override
    public SkillResult execute(SkillContext context) {
        String input = context.getInput();

        // 构建闲聊 prompt
        String prompt = "你是一个友好的客服助手。用户想和你闲聊，请自然地回应。" +
                        "保持简洁、友好、专业。\n\n用户说：" + input;

        // 调用 LLM
        String response = llmService.chat(prompt, new ArrayList<>());

        return SkillResult.success(response);
    }

    @Override
    public boolean canHandle(String input) {
        // 作为兜底技能
        return true;
    }
}
```

---

## 5. 转人工技能

### 5.1 数据库设计

```sql
-- 转人工记录表
CREATE TABLE human_transfer_log (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    session_id VARCHAR(50) NOT NULL,
    reason VARCHAR(500),
    status VARCHAR(20),  -- PENDING/ACCEPTED/COMPLETED
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP
);
```

### 5.2 实现方案

```java
@Service
public class HumanTransferSkill implements Skill {

    private final HumanTransferRepository transferRepository;

    @Override
    public SkillResult execute(SkillContext context) {
        // 记录转人工请求
        HumanTransferLog log = new HumanTransferLog();
        log.setSessionId(context.getSessionId());
        log.setReason(context.getInput());
        log.setStatus("PENDING");
        transferRepository.save(log);

        String response = "已记录您的转人工请求，工单号：" + log.getId() + "\n\n" +
                         "当前排队人数：3人\n" +
                         "预计等待时间：5分钟\n\n" +
                         "请您耐心等待，客服人员将尽快为您服务。";

        return SkillResult.success(response);
    }

    @Override
    public boolean canHandle(String input) {
        return input.contains("人工") || input.contains("转接") ||
               input.contains("客服") || input.contains("投诉");
    }
}
```

---

## 6. 意图识别优化

### 6.1 当前问题

使用简单关键词匹配，容易误判。

### 6.2 优化方案

使用 LLM 进行意图识别：

```java
private String recognizeIntent(String input, List<SkillContext.ChatMessage> history) {
    String prompt = """
        请分析用户意图，返回以下类别之一：
        - order_query: 查询订单
        - logistics_query: 查询物流
        - human_transfer: 转人工
        - knowledge_qa: 知识库问答
        - chitchat: 闲聊

        用户输入：""" + input;

    String intent = llmService.chat(prompt, new ArrayList<>());
    return intent.trim().toLowerCase();
}
```

---

## 7. 实施计划

| 阶段 | 任务 | 工时 |
|------|------|------|
| 1 | 数据库表设计与创建 | 2h |
| 2 | 订单查询技能实现 | 4h |
| 3 | 物流查询技能实现 | 4h |
| 4 | 闲聊技能实现 | 2h |
| 5 | 转人工技能实现 | 2h |
| 6 | 意图识别优化 | 4h |
| 7 | 测试与调试 | 4h |

**总计：约 2.5 天**

package com.example.aicustomer.service.mcp.tools;

import com.example.aicustomer.service.mcp.McpParam;
import com.example.aicustomer.service.mcp.McpTool;
import com.example.aicustomer.service.skill.SkillContext;
import com.example.aicustomer.service.skill.SkillResult;
import com.example.aicustomer.service.skill.skills.OrderQuerySkill;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * MCP 工具 - 订单查询
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OrderQueryTool {

    private final OrderQuerySkill orderQuerySkill;

    @McpTool(name = "query_order", description = "查询订单状态信息")
    public Map<String, Object> queryOrder(
            @McpParam(name = "orderId", description = "订单号") String orderId) {
        log.info("MCP tool call: query_order, orderId={}", orderId);

        SkillContext context = new SkillContext();
        context.setInput("订单 " + orderId);

        SkillResult result = orderQuerySkill.execute(context);

        if (result.isSuccess()) {
            return Map.of(
                    "success", true,
                    "orderId", orderId,
                    "message", result.getResponse()
            );
        } else {
            return Map.of(
                    "success", false,
                    "orderId", orderId,
                    "error", result.getError() != null ? result.getError() : "查询失败"
            );
        }
    }
}

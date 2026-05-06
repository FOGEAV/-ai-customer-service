package com.example.aicustomer.service.mcp.tools;

import com.example.aicustomer.service.mcp.McpParam;
import com.example.aicustomer.service.mcp.McpTool;
import com.example.aicustomer.service.skill.SkillContext;
import com.example.aicustomer.service.skill.SkillResult;
import com.example.aicustomer.service.skill.skills.LogisticsQuerySkill;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * MCP 工具 - 物流查询
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class LogisticsQueryTool {

    private final LogisticsQuerySkill logisticsQuerySkill;

    @McpTool(name = "query_logistics", description = "查询物流信息")
    public Map<String, Object> queryLogistics(
            @McpParam(name = "trackingNumber", description = "快递单号") String trackingNumber) {
        log.info("MCP tool call: query_logistics, trackingNumber={}", trackingNumber);

        SkillContext context = new SkillContext();
        context.setInput("物流 " + trackingNumber);

        SkillResult result = logisticsQuerySkill.execute(context);

        if (result.isSuccess()) {
            return Map.of(
                    "success", true,
                    "trackingNumber", trackingNumber,
                    "message", result.getResponse()
            );
        } else {
            return Map.of(
                    "success", false,
                    "trackingNumber", trackingNumber,
                    "error", result.getError() != null ? result.getError() : "查询失败"
            );
        }
    }
}

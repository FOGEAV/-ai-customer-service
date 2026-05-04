package com.example.aicustomer.config;

import com.example.aicustomer.service.mcp.McpToolRegistry;
import com.example.aicustomer.service.skill.Skill;
import com.example.aicustomer.service.skill.SkillRegistry;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;

import jakarta.annotation.PostConstruct;
import java.util.List;

/**
 * 技能和 MCP 工具配置
 */
@Configuration
@RequiredArgsConstructor
public class SkillConfig {

    private final SkillRegistry skillRegistry;
    private final McpToolRegistry mcpToolRegistry;
    private final List<Skill> skills;
    private final List<Object> mcpTools;

    @PostConstruct
    public void init() {
        // 注册所有技能
        for (Skill skill : skills) {
            skillRegistry.registerSkill(skill);
        }

        // 注册所有 MCP 工具
        for (Object tool : mcpTools) {
            mcpToolRegistry.registerTool(tool);
        }
    }
}

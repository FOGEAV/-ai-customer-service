package com.example.aicustomer.config;

import com.example.aicustomer.service.mcp.McpTool;
import com.example.aicustomer.service.mcp.McpToolRegistry;
import com.example.aicustomer.service.skill.Skill;
import com.example.aicustomer.service.skill.SkillRegistry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Configuration;

import jakarta.annotation.PostConstruct;
import java.util.List;
import java.util.Map;

/**
 * 技能和 MCP 工具配置
 */
@Slf4j
@Configuration
@RequiredArgsConstructor
public class SkillConfig {

    private final SkillRegistry skillRegistry;
    private final McpToolRegistry mcpToolRegistry;
    private final List<Skill> skills;
    private final ApplicationContext applicationContext;

    @PostConstruct
    public void init() {
        // 注册所有技能
        for (Skill skill : skills) {
            skillRegistry.registerSkill(skill);
        }
        log.info("Registered {} skills", skills.size());

        // 扫描并注册所有 MCP 工具（包含 @McpTool 注解方法的 Bean）
        Map<String, Object> beans = applicationContext.getBeansWithAnnotation(org.springframework.stereotype.Component.class);
        int toolCount = 0;
        for (Object bean : beans.values()) {
            if (hasMcpToolMethods(bean)) {
                mcpToolRegistry.registerTool(bean);
                toolCount++;
            }
        }
        log.info("Registered {} MCP tools", toolCount);
    }

    /**
     * 检查对象是否包含 @McpTool 注解的方法
     */
    private boolean hasMcpToolMethods(Object bean) {
        for (java.lang.reflect.Method method : bean.getClass().getDeclaredMethods()) {
            if (method.isAnnotationPresent(McpTool.class)) {
                return true;
            }
        }
        return false;
    }
}

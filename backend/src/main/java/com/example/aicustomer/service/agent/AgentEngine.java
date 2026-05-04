package com.example.aicustomer.service.agent;

import com.example.aicustomer.service.llm.LlmService;
import com.example.aicustomer.service.skill.Skill;
import com.example.aicustomer.service.skill.SkillContext;
import com.example.aicustomer.service.skill.SkillRegistry;
import com.example.aicustomer.service.skill.SkillResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Agent 引擎
 * 负责意图识别、技能路由和执行
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AgentEngine {

    private final SkillRegistry skillRegistry;
    private final LlmService llmService;

    /**
     * 处理用户输入
     */
    public AgentResponse process(String input, String sessionId, List<SkillContext.ChatMessage> history) {
        log.info("Processing input: {}", input);

        // 1. 意图识别
        String intent = recognizeIntent(input, history);
        log.info("Recognized intent: {}", intent);

        // 2. 技能匹配
        Skill skill = matchSkill(intent, input);
        log.info("Matched skill: {}", skill.getName());

        // 3. 构建上下文
        SkillContext context = buildContext(input, sessionId, history);

        // 4. 执行技能
        SkillResult result = skill.execute(context);

        // 5. 构建响应
        return new AgentResponse(
                result.getResponse(),
                skill.getName(),
                result.isSuccess()
        );
    }

    /**
     * 意图识别
     */
    private String recognizeIntent(String input, List<SkillContext.ChatMessage> history) {
        // 简化实现：使用关键词匹配
        // TODO: 使用 LLM 进行更准确的意图识别

        if (input.contains("订单") || input.contains("order")) {
            return "order_query";
        }
        if (input.contains("物流") || input.contains("快递") || input.contains("配送")) {
            return "logistics_query";
        }
        if (input.contains("人工") || input.contains("转接") || input.contains("客服")) {
            return "human_transfer";
        }

        // 默认使用知识库问答
        return "knowledge_qa";
    }

    /**
     * 技能匹配
     */
    private Skill matchSkill(String intent, String input) {
        // 1. 先按意图匹配
        Skill skill = skillRegistry.getSkill(intent);
        if (skill != null) {
            return skill;
        }

        // 2. 按输入匹配
        skill = skillRegistry.matchSkill(input);
        if (skill != null) {
            return skill;
        }

        // 3. 使用默认技能（知识库问答）
        return skillRegistry.getSkill("knowledge_qa");
    }

    private SkillContext buildContext(String input, String sessionId, List<SkillContext.ChatMessage> history) {
        SkillContext context = new SkillContext();
        context.setInput(input);
        context.setSessionId(sessionId);
        context.setHistory(history);
        return context;
    }

    /**
     * Agent 响应
     */
    @lombok.Data
    @lombok.AllArgsConstructor
    public static class AgentResponse {
        private String response;
        private String skillName;
        private boolean success;
    }
}

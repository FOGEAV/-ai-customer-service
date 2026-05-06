package com.example.aicustomer.service.agent;

import com.example.aicustomer.service.llm.LlmService;
import com.example.aicustomer.service.skill.Skill;
import com.example.aicustomer.service.skill.SkillContext;
import com.example.aicustomer.service.skill.SkillDescriptor;
import com.example.aicustomer.service.skill.SkillRegistry;
import com.example.aicustomer.service.skill.SkillResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.*;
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

        // 1. 使用 LLM 进行意图识别
        String intent = recognizeIntentWithLlm(input, history);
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
     * 使用 LLM 进行意图识别
     */
    private String recognizeIntentWithLlm(String input, List<SkillContext.ChatMessage> history) {
        try {
            // 1. 获取所有技能描述
            String skillDescriptions = buildSkillDescriptions();

            // 2. 构建意图识别 Prompt
            String prompt = buildIntentRecognitionPrompt(input, skillDescriptions, history);

            // 3. 调用 LLM
            String llmResponse = llmService.chat(prompt, new ArrayList<>());
            log.info("LLM intent recognition response: {}", llmResponse);

            // 4. 解析意图
            return parseIntent(llmResponse);
        } catch (Exception e) {
            log.error("LLM intent recognition failed, falling back to keyword matching", e);
            return recognizeIntentByKeyword(input);
        }
    }

    /**
     * 构建技能描述
     */
    private String buildSkillDescriptions() {
        StringBuilder sb = new StringBuilder();
        List<Skill> skills = skillRegistry.getAllSkills();

        for (Skill skill : skills) {
            SkillDescriptor descriptor = skill.getSkillDescriptor();
            sb.append("## ").append(descriptor.getName()).append("\n");
            sb.append("描述：").append(descriptor.getDescription()).append("\n");

            if (descriptor.getExamples() != null && !descriptor.getExamples().isEmpty()) {
                sb.append("示例：\n");
                for (String example : descriptor.getExamples()) {
                    sb.append("- ").append(example).append("\n");
                }
            }
            sb.append("\n");
        }

        return sb.toString();
    }

    /**
     * 构建意图识别 Prompt
     */
    private String buildIntentRecognitionPrompt(String input, String skillDescriptions, List<SkillContext.ChatMessage> history) {
        StringBuilder prompt = new StringBuilder();

        prompt.append("你是一个智能客服系统的意图识别模块。请根据用户输入识别最匹配的技能。\n\n");
        prompt.append("## 可用技能\n\n");
        prompt.append(skillDescriptions);
        prompt.append("## 用户输入\n\n");
        prompt.append(input).append("\n\n");

        if (history != null && !history.isEmpty()) {
            prompt.append("## 对话历史\n\n");
            for (SkillContext.ChatMessage msg : history) {
                prompt.append(msg.getRole()).append(": ").append(msg.getContent()).append("\n");
            }
            prompt.append("\n");
        }

        prompt.append("## 输出要求\n\n");
        prompt.append("请只输出技能名称（如 order_query、logistics_query 等），不要输出其他内容。\n");
        prompt.append("如果无法确定意图，请输出 knowledge_qa。\n");

        return prompt.toString();
    }

    /**
     * 解析 LLM 返回的意图
     */
    private String parseIntent(String llmResponse) {
        if (llmResponse == null || llmResponse.isBlank()) {
            return "knowledge_qa";
        }

        // 清理响应，提取技能名称
        String intent = llmResponse.trim().toLowerCase();

        // 验证是否是有效的技能名称
        if (skillRegistry.getSkill(intent) != null) {
            return intent;
        }

        // 尝试从响应中提取技能名称
        for (Skill skill : skillRegistry.getAllSkills()) {
            if (intent.contains(skill.getName())) {
                return skill.getName();
            }
        }

        return "knowledge_qa";
    }

    /**
     * 基于关键词的意图识别（降级方案）
     */
    private String recognizeIntentByKeyword(String input) {
        if (input.contains("订单") || input.contains("order")) {
            return "order_query";
        }
        if (input.contains("物流") || input.contains("快递") || input.contains("配送")) {
            return "logistics_query";
        }
        if (input.contains("人工") || input.contains("转接") || input.contains("客服")) {
            return "human_transfer";
        }

        // 检查FAQ关键词
        if (input.contains("退货") || input.contains("退款") || input.contains("换货") ||
                input.contains("支付") || input.contains("发票") || input.contains("保修") ||
                input.contains("密码") || input.contains("注册") || input.contains("投诉")) {
            return "faq_query";
        }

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

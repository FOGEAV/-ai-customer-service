package com.example.aicustomer.service.skill.skills;

import com.example.aicustomer.service.skill.Skill;
import com.example.aicustomer.service.skill.SkillContext;
import com.example.aicustomer.service.skill.SkillDescriptor;
import com.example.aicustomer.service.skill.SkillResult;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * 闲聊技能
 */
@Slf4j
@Component
public class ChitchatSkill implements Skill {

    @Override
    public String getName() {
        return "chitchat";
    }

    @Override
    public String getDescription() {
        return "闲聊对话和问候";
    }

    @Override
    public SkillResult execute(SkillContext context) {
        String input = context.getInput();

        // 简单的闲聊响应
        // TODO: 调用 LLM 进行更自然的对话
        String response;
        if (input.contains("你好") || input.contains("hi") || input.contains("hello")) {
            response = "你好！有什么可以帮助您的吗？";
        } else if (input.contains("谢谢") || input.contains("感谢")) {
            response = "不客气！还有其他问题吗？";
        } else if (input.contains("再见") || input.contains("拜拜")) {
            response = "再见！祝您生活愉快！";
        } else {
            response = "我是智能客服助手，可以帮您查询订单、物流、解答问题。请问有什么需要帮助的？";
        }

        return SkillResult.success(response);
    }

    @Override
    public boolean canHandle(String input) {
        // 作为兜底技能
        return true;
    }

    @Override
    public SkillDescriptor getSkillDescriptor() {
        return SkillDescriptor.builder()
                .name(getName())
                .description(getDescription())
                .examples(Arrays.asList(
                        "你好",
                        "你是谁",
                        "谢谢",
                        "再见"
                ))
                .parameters(Collections.emptyList())
                .build();
    }

    @Override
    public int getPriority() {
        return -10;
    }
}

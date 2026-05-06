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
 * 转人工技能
 */
@Slf4j
@Component
public class HumanTransferSkill implements Skill {

    @Override
    public String getName() {
        return "human_transfer";
    }

    @Override
    public String getDescription() {
        return "转接人工客服";
    }

    @Override
    public SkillResult execute(SkillContext context) {
        // 模拟转人工
        // TODO: 实现真实的人工转接逻辑
        String response = "正在为您转接人工客服，请稍候...\n\n" +
                "当前排队人数：2人\n" +
                "预计等待时间：3分钟";

        return SkillResult.success(response);
    }

    @Override
    public boolean canHandle(String input) {
        return input.contains("人工") || input.contains("转接") || input.contains("客服");
    }

    @Override
    public SkillDescriptor getSkillDescriptor() {
        return SkillDescriptor.builder()
                .name(getName())
                .description(getDescription())
                .examples(Arrays.asList(
                        "转人工客服",
                        "我要找人工",
                        "转接客服"
                ))
                .parameters(Collections.emptyList())
                .build();
    }

    @Override
    public int getPriority() {
        return 20;
    }
}

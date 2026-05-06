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
 * 物流查询技能
 */
@Slf4j
@Component
public class LogisticsQuerySkill implements Skill {

    @Override
    public String getName() {
        return "logistics_query";
    }

    @Override
    public String getDescription() {
        return "查询物流配送信息";
    }

    @Override
    public SkillResult execute(SkillContext context) {
        String input = context.getInput();

        // 模拟查询物流
        // TODO: 调用真实的物流服务
        String response = "物流信息：\n" +
                "2024-01-15 10:30 - 包裹已到达北京分拨中心\n" +
                "2024-01-14 18:00 - 包裹已从上海发出\n" +
                "2024-01-14 15:00 - 包裹已揽收";

        return SkillResult.success(response);
    }

    @Override
    public boolean canHandle(String input) {
        return input.contains("物流") || input.contains("快递") || input.contains("配送");
    }

    @Override
    public SkillDescriptor getSkillDescriptor() {
        return SkillDescriptor.builder()
                .name(getName())
                .description(getDescription())
                .examples(Arrays.asList(
                        "我的快递到哪了",
                        "查询物流信息",
                        "包裹配送进度"
                ))
                .parameters(Collections.emptyList())
                .build();
    }

    @Override
    public int getPriority() {
        return 10;
    }
}

package com.example.aicustomer.service.skill;

import java.util.Collections;
import java.util.List;

/**
 * 技能接口
 * 所有技能都需要实现此接口
 */
public interface Skill {

    /**
     * 获取技能名称
     */
    String getName();

    /**
     * 获取技能描述
     */
    String getDescription();

    /**
     * 执行技能
     */
    SkillResult execute(SkillContext context);

    /**
     * 判断是否可以处理该输入
     */
    boolean canHandle(String input);

    /**
     * 获取技能结构化描述
     * 用于LLM理解技能能力和参数
     */
    default SkillDescriptor getSkillDescriptor() {
        return SkillDescriptor.builder()
                .name(getName())
                .description(getDescription())
                .examples(Collections.emptyList())
                .parameters(Collections.emptyList())
                .build();
    }

    /**
     * 获取技能优先级
     * 数值越大优先级越高，默认为0
     */
    default int getPriority() {
        return 0;
    }
}

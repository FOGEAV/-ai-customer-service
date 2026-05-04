package com.example.aicustomer.service.skill;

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
}

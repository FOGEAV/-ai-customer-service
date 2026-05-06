package com.example.aicustomer.service.skill;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 技能注册中心
 */
@Slf4j
@Component
public class SkillRegistry {

    private final Map<String, Skill> skills = new ConcurrentHashMap<>();

    /**
     * 注册技能
     */
    public void registerSkill(Skill skill) {
        skills.put(skill.getName(), skill);
        log.info("Registered skill: {} with priority: {}", skill.getName(), skill.getPriority());
    }

    /**
     * 获取技能
     */
    public Skill getSkill(String name) {
        return skills.get(name);
    }

    /**
     * 获取所有技能（按优先级降序排序）
     */
    public List<Skill> getAllSkills() {
        return skills.values().stream()
                .sorted(Comparator.comparingInt(Skill::getPriority).reversed())
                .toList();
    }

    /**
     * 根据输入匹配技能
     */
    public Skill matchSkill(String input) {
        return skills.values().stream()
                .filter(skill -> skill.canHandle(input))
                .max(Comparator.comparingInt(Skill::getPriority))
                .orElse(null);
    }
}

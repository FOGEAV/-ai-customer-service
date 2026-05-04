package com.example.aicustomer.service.skill;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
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
        log.info("Registered skill: {}", skill.getName());
    }

    /**
     * 获取技能
     */
    public Skill getSkill(String name) {
        return skills.get(name);
    }

    /**
     * 获取所有技能
     */
    public List<Skill> getAllSkills() {
        return new ArrayList<>(skills.values());
    }

    /**
     * 根据输入匹配技能
     */
    public Skill matchSkill(String input) {
        for (Skill skill : skills.values()) {
            if (skill.canHandle(input)) {
                return skill;
            }
        }
        return null;
    }
}

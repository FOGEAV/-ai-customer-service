package com.example.aicustomer.service.skill;

import lombok.Builder;
import lombok.Data;

import java.util.List;

/**
 * 技能结构化描述
 * 用于LLM理解技能能力和参数
 */
@Data
@Builder
public class SkillDescriptor {

    /**
     * 技能名称
     */
    private String name;

    /**
     * 技能描述
     */
    private String description;

    /**
     * 触发示例
     */
    private List<String> examples;

    /**
     * 所需参数
     */
    private List<ParameterInfo> parameters;

    /**
     * 参数信息
     */
    @Data
    @Builder
    public static class ParameterInfo {
        private String name;
        private String description;
        private String type;
        private boolean required;
    }
}

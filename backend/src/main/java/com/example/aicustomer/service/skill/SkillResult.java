package com.example.aicustomer.service.skill;

import lombok.Data;

import java.util.HashMap;
import java.util.Map;

/**
 * 技能执行结果
 */
@Data
public class SkillResult {
    /**
     * 是否成功
     */
    private boolean success;

    /**
     * 响应内容
     */
    private String response;

    /**
     * 额外数据
     */
    private Map<String, Object> data = new HashMap<>();

    /**
     * 错误信息
     */
    private String error;

    public static SkillResult success(String response) {
        SkillResult result = new SkillResult();
        result.setSuccess(true);
        result.setResponse(response);
        return result;
    }

    public static SkillResult success(String response, Map<String, Object> data) {
        SkillResult result = new SkillResult();
        result.setSuccess(true);
        result.setResponse(response);
        result.setData(data);
        return result;
    }

    public static SkillResult error(String error) {
        SkillResult result = new SkillResult();
        result.setSuccess(false);
        result.setError(error);
        return result;
    }
}

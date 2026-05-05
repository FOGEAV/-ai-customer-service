package com.example.aicustomer.service.skill.skills;

import com.example.aicustomer.service.knowledge.RagService;
import com.example.aicustomer.service.skill.Skill;
import com.example.aicustomer.service.skill.SkillContext;
import com.example.aicustomer.service.skill.SkillResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 知识库问答技能
 * 使用 RAG 检索回答用户问题
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class KnowledgeQaSkill implements Skill {

    private final RagService ragService;

    @Override
    public String getName() {
        return "knowledge_qa";
    }

    @Override
    public String getDescription() {
        return "基于知识库回答用户问题";
    }

    @Override
    public SkillResult execute(SkillContext context) {
        String input = context.getInput();

        try {
            // 使用 RAG 查询
            String answer = ragService.query(input);
            return SkillResult.success(answer);
        } catch (Exception e) {
            log.error("Knowledge QA failed", e);
            return SkillResult.error("知识库查询失败：" + e.getMessage());
        }
    }

    @Override
    public boolean canHandle(String input) {
        // 作为默认技能，处理所有未匹配的输入
        return true;
    }
}

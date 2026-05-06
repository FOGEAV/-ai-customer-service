package com.example.aicustomer.service.skill.skills;

import com.example.aicustomer.service.knowledge.RagService;
import com.example.aicustomer.service.skill.Skill;
import com.example.aicustomer.service.skill.SkillContext;
import com.example.aicustomer.service.skill.SkillDescriptor;
import com.example.aicustomer.service.skill.SkillResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.List;

/**
 * 知识库问答技能
 * 基于 RAG 技术实现企业知识库问答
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
        return "基于企业知识库的智能问答";
    }

    @Override
    public SkillResult execute(SkillContext context) {
        String input = context.getInput();
        log.info("Executing knowledge QA skill for input: {}", input);

        try {
            // 使用 RAG 服务查询知识库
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

    @Override
    public SkillDescriptor getSkillDescriptor() {
        return SkillDescriptor.builder()
                .name(getName())
                .description(getDescription())
                .examples(Arrays.asList(
                        "公司的退货政策是什么",
                        "如何申请售后服务",
                        "产品的保修期是多久"
                ))
                .parameters(List.of(
                        SkillDescriptor.ParameterInfo.builder()
                                .name("question")
                                .description("用户问题")
                                .type("string")
                                .required(true)
                                .build()
                ))
                .build();
    }

    @Override
    public int getPriority() {
        return 0;
    }
}

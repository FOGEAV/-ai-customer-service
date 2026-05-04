package com.example.aicustomer.service.skill.skills;

import com.example.aicustomer.service.knowledge.RagService;
import com.example.aicustomer.service.skill.Skill;
import com.example.aicustomer.service.skill.SkillContext;
import com.example.aicustomer.service.skill.SkillResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.stream.Collectors;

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

        // 1. RAG 检索
        List<RagService.SearchResult> results = ragService.hybridSearch(input, 5);

        if (results.isEmpty()) {
            return SkillResult.success("抱歉，我没有找到相关信息。");
        }

        // 2. 构建上下文
        String contextText = results.stream()
                .map(RagService.SearchResult::getContent)
                .collect(Collectors.joining("\n\n"));

        // 3. 生成回答（这里简化处理，实际应该调用 LLM）
        String response = "根据知识库信息：\n\n" + contextText;

        return SkillResult.success(response);
    }

    @Override
    public boolean canHandle(String input) {
        // 简单判断：如果没有匹配到其他技能，就使用知识库问答
        return true; // 默认技能
    }
}

package com.example.aicustomer.service.skill.skills;

import com.example.aicustomer.service.skill.Skill;
import com.example.aicustomer.service.skill.SkillContext;
import com.example.aicustomer.service.skill.SkillDescriptor;
import com.example.aicustomer.service.skill.SkillResult;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 订单查询技能
 */
@Slf4j
@Component
public class OrderQuerySkill implements Skill {

    private static final Pattern ORDER_PATTERN = Pattern.compile("(?:订单|order)[\\s:：]*(\\w+)", Pattern.CASE_INSENSITIVE);

    @Override
    public String getName() {
        return "order_query";
    }

    @Override
    public String getDescription() {
        return "查询订单状态和物流信息";
    }

    @Override
    public SkillResult execute(SkillContext context) {
        String input = context.getInput();

        // 提取订单号
        String orderId = extractOrderId(input);
        if (orderId == null) {
            return SkillResult.error("请提供订单号");
        }

        // 模拟查询订单
        // TODO: 调用真实的订单服务
        String response = String.format("订单 %s 的状态：已发货，预计明天送达。", orderId);

        return SkillResult.success(response);
    }

    @Override
    public boolean canHandle(String input) {
        return input.contains("订单") || input.toLowerCase().contains("order");
    }

    @Override
    public SkillDescriptor getSkillDescriptor() {
        return SkillDescriptor.builder()
                .name(getName())
                .description(getDescription())
                .examples(Arrays.asList(
                        "查询订单 123456 的状态",
                        "我的订单 order789 到哪了",
                        "订单号是多少"
                ))
                .parameters(List.of(
                        SkillDescriptor.ParameterInfo.builder()
                                .name("orderId")
                                .description("订单编号")
                                .type("string")
                                .required(true)
                                .build()
                ))
                .build();
    }

    @Override
    public int getPriority() {
        return 10;
    }

    private String extractOrderId(String input) {
        Matcher matcher = ORDER_PATTERN.matcher(input);
        if (matcher.find()) {
            return matcher.group(1);
        }
        return null;
    }
}

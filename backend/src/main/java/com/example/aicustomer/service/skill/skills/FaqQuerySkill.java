package com.example.aicustomer.service.skill.skills;

import com.example.aicustomer.service.skill.Skill;
import com.example.aicustomer.service.skill.SkillContext;
import com.example.aicustomer.service.skill.SkillDescriptor;
import com.example.aicustomer.service.skill.SkillResult;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.*;

/**
 * FAQ 查询技能
 * 处理常见问题的快速查询
 */
@Slf4j
@Component
public class FaqQuerySkill implements Skill {

    /**
     * FAQ 数据库（简化实现）
     * 实际项目中应该从数据库或配置文件加载
     */
    private static final Map<String, String> FAQ_DATABASE = new LinkedHashMap<>();

    static {
        // 退货相关
        FAQ_DATABASE.put("退货", "退货政策：\n1. 收货后7天内可申请无理由退货\n2. 商品需保持原包装完好\n3. 退货运费由买家承担（质量问题除外）\n4. 退款将在收到退货后3个工作日内处理");
        FAQ_DATABASE.put("退款", "退款说明：\n1. 退款将在收到退货后3个工作日内处理\n2. 原路退回至付款账户\n3. 如有疑问请联系客服");
        FAQ_DATABASE.put("换货", "换货政策：\n1. 收货后15天内可申请换货\n2. 商品需保持原包装完好\n3. 仅支持同款商品换货\n4. 换货运费由买家承担");

        // 配送相关
        FAQ_DATABASE.put("配送", "配送说明：\n1. 一般订单1-3个工作日内发货\n2. 偏远地区可能需要额外1-2天\n3. 支持顺丰、京东、中通等快递\n4. 可在订单详情查看物流信息");
        FAQ_DATABASE.put("包邮", "包邮政策：\n1. 订单满99元包邮\n2. 部分特殊商品不参与包邮\n3. 偏远地区需额外收取运费");

        // 支付相关
        FAQ_DATABASE.put("支付", "支付方式：\n1. 支持支付宝、微信支付\n2. 支持银行卡支付\n3. 支持花呗分期\n4. 企业用户可申请月结");
        FAQ_DATABASE.put("发票", "发票说明：\n1. 订单完成后可申请电子发票\n2. 发票将在3个工作日内发送至邮箱\n3. 如需纸质发票请联系客服");

        // 账户相关
        FAQ_DATABASE.put("注册", "注册流程：\n1. 点击首页注册按钮\n2. 输入手机号获取验证码\n3. 设置密码完成注册\n4. 注册即享新人优惠");
        FAQ_DATABASE.put("密码", "密码找回：\n1. 点击登录页面忘记密码\n2. 输入注册手机号\n3. 获取验证码重置密码\n4. 新密码需包含字母和数字");

        // 售后相关
        FAQ_DATABASE.put("保修", "保修政策：\n1. 电子产品享受1年质保\n2. 配件享受6个月质保\n3. 人为损坏不在保修范围内\n4. 保修需提供购买凭证");
        FAQ_DATABASE.put("投诉", "投诉渠道：\n1. 在线客服：7x24小时\n2. 客服电话：400-xxx-xxxx\n3. 邮箱：service@example.com\n4. 投诉将在24小时内处理");
    }

    @Override
    public String getName() {
        return "faq_query";
    }

    @Override
    public String getDescription() {
        return "查询常见问题";
    }

    @Override
    public SkillResult execute(SkillContext context) {
        String input = context.getInput();
        log.info("Executing FAQ query skill for input: {}", input);

        // 匹配 FAQ
        String answer = matchFaq(input);
        if (answer != null) {
            return SkillResult.success(answer);
        }

        return SkillResult.error("未找到相关的FAQ");
    }

    @Override
    public boolean canHandle(String input) {
        // 检查是否包含FAQ关键词
        return matchFaq(input) != null;
    }

    @Override
    public SkillDescriptor getSkillDescriptor() {
        return SkillDescriptor.builder()
                .name(getName())
                .description(getDescription())
                .examples(Arrays.asList(
                        "怎么退货",
                        "配送要多久",
                        "支持什么支付方式",
                        "保修期是多久"
                ))
                .parameters(List.of(
                        SkillDescriptor.ParameterInfo.builder()
                                .name("keyword")
                                .description("问题关键词")
                                .type("string")
                                .required(true)
                                .build()
                ))
                .build();
    }

    @Override
    public int getPriority() {
        return 5;
    }

    /**
     * 匹配 FAQ
     */
    private String matchFaq(String input) {
        String lowerInput = input.toLowerCase();

        // 精确匹配
        for (Map.Entry<String, String> entry : FAQ_DATABASE.entrySet()) {
            if (lowerInput.contains(entry.getKey().toLowerCase())) {
                return entry.getValue();
            }
        }

        // 模糊匹配
        for (Map.Entry<String, String> entry : FAQ_DATABASE.entrySet()) {
            String keyword = entry.getKey().toLowerCase();
            // 检查同义词
            if (isSynonym(lowerInput, keyword)) {
                return entry.getValue();
            }
        }

        return null;
    }

    /**
     * 简单的同义词匹配
     */
    private boolean isSynonym(String input, String keyword) {
        Map<String, List<String>> synonyms = Map.of(
                "退货", Arrays.asList("退", "退回", "退货"),
                "配送", Arrays.asList("发货", "快递", "物流", "配送"),
                "支付", Arrays.asList("付款", "付钱", "支付"),
                "保修", Arrays.asList("质保", "保修", "维修")
        );

        List<String> synonymList = synonyms.get(keyword);
        if (synonymList != null) {
            for (String synonym : synonymList) {
                if (input.contains(synonym)) {
                    return true;
                }
            }
        }
        return false;
    }
}

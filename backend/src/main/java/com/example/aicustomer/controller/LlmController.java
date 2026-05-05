package com.example.aicustomer.controller;

import com.example.aicustomer.common.Result;
import com.example.aicustomer.model.entity.LlmProvider;
import com.example.aicustomer.repository.LlmProviderRepository;
import com.example.aicustomer.service.llm.LlmServiceImpl;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;

@RestController
@RequestMapping("/api/llm")
@RequiredArgsConstructor
public class LlmController {

    private final LlmServiceImpl llmService;
    private final LlmProviderRepository providerRepository;

    /**
     * 获取所有供应商（不含 apiKey）
     */
    @GetMapping("/providers")
    public Result<List<LlmProvider>> getProviders() {
        List<LlmProvider> providers = providerRepository.findAll();
        // 隐藏 apiKey
        providers.forEach(p -> {
            if (p.getApiKey() != null && p.getApiKey().length() > 8) {
                p.setApiKey(p.getApiKey().substring(0, 4) + "****" + p.getApiKey().substring(p.getApiKey().length() - 4));
            }
        });
        return Result.success(providers);
    }

    /**
     * 获取供应商模板（预置的供应商列表）
     */
    @GetMapping("/templates")
    public Result<List<ProviderTemplate>> getTemplates() {
        return Result.success(List.of(
                new ProviderTemplate("mimo", "Mimo", "https://token-plan-cn.xiaomimimo.com/anthropic/v1", "mimo-v2.5-pro"),
                new ProviderTemplate("deepseek", "DeepSeek", "https://api.deepseek.com/v1", "deepseek-chat"),
                new ProviderTemplate("qwen", "通义千问", "https://dashscope.aliyuncs.com/compatible-mode/v1", "qwen-turbo"),
                new ProviderTemplate("openai", "OpenAI", "https://api.openai.com/v1", "gpt-4o-mini"),
                new ProviderTemplate("zhipu", "智谱", "https://open.bigmodel.cn/api/paas/v4", "glm-4-flash")
        ));
    }

    /**
     * 保存/更新供应商配置
     */
    @PostMapping("/providers")
    public Result<LlmProvider> saveProvider(@RequestBody SaveProviderRequest request) {
        LlmProvider provider = providerRepository.findByName(request.getName())
                .orElse(new LlmProvider());

        provider.setName(request.getName());
        provider.setDisplayName(request.getDisplayName());
        provider.setBaseUrl(request.getBaseUrl());
        provider.setModel(request.getModel());

        // 只有传了 apiKey 才更新
        if (request.getApiKey() != null && !request.getApiKey().isEmpty()) {
            provider.setApiKey(request.getApiKey());
        }

        // 如果设为默认，取消其他默认
        if (Boolean.TRUE.equals(request.getIsDefault())) {
            providerRepository.findByIsDefaultTrue()
                    .ifPresent(p -> {
                        p.setIsDefault(false);
                        providerRepository.save(p);
                    });
            provider.setIsDefault(true);
        }

        provider = providerRepository.save(provider);
        llmService.loadProviders(); // 重新加载

        return Result.success(provider);
    }

    /**
     * 删除供应商
     */
    @DeleteMapping("/providers/{id}")
    public Result<Void> deleteProvider(@PathVariable Long id) {
        providerRepository.deleteById(id);
        llmService.loadProviders();
        return Result.success(null);
    }

    /**
     * 切换当前使用的供应商
     */
    @PostMapping("/switch")
    public Result<Void> switchProvider(@RequestBody SwitchRequest request) {
        llmService.switchProvider(request.getProvider());
        return Result.success(null);
    }

    @PostMapping("/test")
    public Result<String> testConnection() {
        try {
            String response = llmService.chat("请回复：连接成功", new ArrayList<>());
            return Result.success(response);
        } catch (Exception e) {
            return Result.error(500, "连接失败: " + e.getMessage());
        }
    }

    /**
     * 获取当前使用的供应商
     */
    @GetMapping("/current")
    public Result<String> getCurrentProvider() {
        return Result.success(llmService.getModelName());
    }

    @Data
    public static class SaveProviderRequest {
        private String name;
        private String displayName;
        private String baseUrl;
        private String apiKey;
        private String model;
        private Boolean isDefault;
    }

    @Data
    public static class SwitchRequest {
        private String provider;
    }

    @Data
    @lombok.AllArgsConstructor
    public static class ProviderTemplate {
        private String name;
        private String displayName;
        private String defaultBaseUrl;
        private String defaultModel;
    }
}

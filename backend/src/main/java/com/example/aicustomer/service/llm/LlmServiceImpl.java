package com.example.aicustomer.service.llm;

import com.example.aicustomer.model.entity.LlmProvider;
import com.example.aicustomer.repository.LlmProviderRepository;
import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.model.chat.ChatLanguageModel;
import dev.langchain4j.model.chat.request.ChatRequest;
import dev.langchain4j.model.chat.response.ChatResponse;
import dev.langchain4j.model.openai.OpenAiChatModel;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.CompletableFuture;

@Slf4j
@Service
@RequiredArgsConstructor
public class LlmServiceImpl implements LlmService {

    private final LlmProviderRepository providerRepository;
    private final Map<String, ChatLanguageModel> models = new HashMap<>();
    private final Map<String, LlmProvider> providerConfigs = new HashMap<>();
    private String activeProvider;

    @PostConstruct
    public void init() {
        loadProviders();
    }

    /**
     * 从数据库加载所有供应商配置
     */
    public void loadProviders() {
        models.clear();
        providerConfigs.clear();

        List<LlmProvider> providers = providerRepository.findAll();
        for (LlmProvider provider : providers) {
            if (provider.getApiKey() != null && !provider.getApiKey().isEmpty()) {
                try {
                    ChatLanguageModel model = createModel(provider);
                    models.put(provider.getName(), model);
                    providerConfigs.put(provider.getName(), provider);
                    log.info("Loaded LLM provider: {}", provider.getName());
                } catch (Exception e) {
                    log.error("Failed to load provider: {}", provider.getName(), e);
                }
            }
        }

        // 设置默认供应商
        providerRepository.findByIsDefaultTrue()
                .ifPresentOrElse(
                        p -> activeProvider = p.getName(),
                        () -> activeProvider = models.keySet().stream().findFirst().orElse(null)
                );

        log.info("Active LLM provider: {}", activeProvider);
    }

    private ChatLanguageModel createModel(LlmProvider provider) {
        return OpenAiChatModel.builder()
                .apiKey(provider.getApiKey())
                .modelName(provider.getModel())
                .baseUrl(provider.getBaseUrl())
                .build();
    }

    @Override
    public String chat(String prompt, List<Message> history) {
        ChatLanguageModel model = getActiveModel();
        List<ChatMessage> messages = buildMessages(prompt, history);
        ChatRequest request = ChatRequest.builder().messages(messages).build();
        ChatResponse response = model.chat(request);
        return response.aiMessage().text();
    }

    @Override
    public void chatStream(String prompt, List<Message> history, StreamCallback callback) {
        // 使用异步方式模拟流式输出
        CompletableFuture.runAsync(() -> {
            try {
                String fullResponse = chat(prompt, history);

                // 模拟流式输出：按字符发送
                StringBuilder buffer = new StringBuilder();
                for (int i = 0; i < fullResponse.length(); i++) {
                    buffer.append(fullResponse.charAt(i));
                    callback.onToken(String.valueOf(fullResponse.charAt(i)));

                    // 模拟打字延迟
                    if (i % 3 == 0) {
                        Thread.sleep(30);
                    }
                }

                callback.onComplete(fullResponse);
            } catch (Exception e) {
                callback.onError(e);
            }
        });
    }

    @Override
    public String getModelName() {
        return activeProvider;
    }

    public void switchProvider(String provider) {
        if (models.containsKey(provider)) {
            this.activeProvider = provider;
            log.info("Switched LLM provider to: {}", provider);
        } else {
            throw new IllegalArgumentException("Provider not available: " + provider);
        }
    }

    public List<String> getAvailableProviders() {
        return new ArrayList<>(models.keySet());
    }

    public Map<String, LlmProvider> getProviderConfigs() {
        return providerConfigs;
    }

    private ChatLanguageModel getActiveModel() {
        ChatLanguageModel model = models.get(activeProvider);
        if (model == null) {
            throw new IllegalStateException("No LLM provider available");
        }
        return model;
    }

    private List<ChatMessage> buildMessages(String prompt, List<Message> history) {
        List<ChatMessage> messages = new ArrayList<>();
        for (Message msg : history) {
            if ("user".equals(msg.role())) {
                messages.add(UserMessage.from(msg.content()));
            } else if ("assistant".equals(msg.role())) {
                messages.add(AiMessage.from(msg.content()));
            }
        }
        messages.add(UserMessage.from(prompt));
        return messages;
    }
}

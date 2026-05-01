package com.example.aicodehubbackend.asset.config;

import dev.langchain4j.model.openai.OpenAiChatModel;
import dev.langchain4j.model.openai.OpenAiEmbeddingModel;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.StringUtils;

@Configuration
public class LangChainConfig {

    @Bean
    @ConditionalOnProperty(name = "app.langchain.chat-enabled", havingValue = "true")
    public OpenAiChatModel assetChatModel(@Value("${app.langchain.chat-api-key:${app.langchain.api-key:}}") String apiKey,
                                          @Value("${app.langchain.chat-base-url:${app.langchain.base-url:https://api.openai.com/v1}}") String baseUrl,
                                          @Value("${app.langchain.chat-model:gpt-4o-mini}") String modelName) {
        if (!StringUtils.hasText(apiKey)) {
            throw new IllegalStateException("app.langchain.chat-api-key is required when app.langchain.chat-enabled=true");
        }
        return OpenAiChatModel.builder()
                .apiKey(apiKey)
                .baseUrl(baseUrl)
                .modelName(modelName)
                .temperature(0.2)
                .build();
    }

    @Bean
    @ConditionalOnProperty(name = "app.langchain.embedding-enabled", havingValue = "true")
    public OpenAiEmbeddingModel assetEmbeddingModel(@Value("${app.langchain.embedding-api-key:}") String apiKey,
                                                    @Value("${app.langchain.embedding-base-url:https://dashscope.aliyuncs.com/compatible-mode/v1}") String baseUrl,
                                                    @Value("${app.langchain.embedding-model:text-embedding-v3}") String modelName) {
        if (!StringUtils.hasText(apiKey)) {
            throw new IllegalStateException("app.langchain.embedding-api-key is required when app.langchain.embedding-enabled=true");
        }
        return OpenAiEmbeddingModel.builder()
                .apiKey(apiKey)
                .baseUrl(baseUrl)
                .modelName(modelName)
                .build();
    }
}

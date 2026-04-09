package com.zhuofeng.ai_consult_backend.service.llm;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Component
public class OpenApiClient implements LLMClient {
    private final WebClient webClient;
    private final String apiKey;
    private final String defaultModel;

    public OpenApiClient(
            @Value("${openapi.api.url:https://api.openai.com/v1}") String apiUrl,
            @Value("${openapi.api.key:}") String apiKey,
            @Value("${openapi.model:gpt-3.5-turbo}") String defaultModel) {
        this.apiKey = apiKey;
        this.defaultModel = defaultModel;
        this.webClient = WebClient.builder()
                .baseUrl(apiUrl)
                .defaultHeader("Authorization", "Bearer " + apiKey)
                .build();
        log.info("OpenApiClient initialized with API URL: {}, default model: {}", apiUrl, defaultModel);
    }

    @Override
    public Mono<String> chat(String prompt) {
        return chat(prompt, null);
    }

    @Override
    public Mono<String> chat(String prompt, String systemPrompt) {
        Map<String, Object> request = new HashMap<>();
        request.put("model", defaultModel);
        request.put("stream", false);

        List<Map<String, String>> messages = new ArrayList<>();
        if (systemPrompt != null && !systemPrompt.isEmpty()) {
            Map<String, String> systemMessage = new HashMap<>();
            systemMessage.put("role", "system");
            systemMessage.put("content", systemPrompt);
            messages.add(systemMessage);
        }

        Map<String, String> userMessage = new HashMap<>();
        userMessage.put("role", "user");
        userMessage.put("content", prompt);
        messages.add(userMessage);

        request.put("messages", messages);

        log.info("Sending request to OpenAI compatible API with model: {}", defaultModel);

        return webClient.post()
                .uri("/chat/completions")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(request)
                .retrieve()
                .onStatus(status -> !status.is2xxSuccessful(), response -> {
                    return response.bodyToMono(String.class)
                            .flatMap(body -> {
                                log.error("OpenAPI call failed with status: {}, response: {}", response.statusCode(), body);
                                return Mono.error(new RuntimeException("OpenAPI call failed: " + body));
                            });
                })
                .bodyToMono(Map.class)
                .map(response -> {
                    List<Map<String, Object>> choices = (List<Map<String, Object>>) response.get("choices");
                    if (choices != null && !choices.isEmpty()) {
                        Map<String, Object> firstChoice = choices.get(0);
                        Map<String, Object> message = (Map<String, Object>) firstChoice.get("message");
                        return message != null ? (String) message.get("content") : "";
                    }
                    return "";
                })
                .doOnSuccess(result -> log.info("Received response from OpenAPI, length: {}", result != null ? result.length() : 0));
    }

    @Override
    public LLMProvider getProvider() {
        return LLMProvider.COMPATIBLE_API;
    }
}

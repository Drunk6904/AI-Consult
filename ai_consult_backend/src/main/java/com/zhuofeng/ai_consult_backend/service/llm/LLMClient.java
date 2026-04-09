package com.zhuofeng.ai_consult_backend.service.llm;

import reactor.core.publisher.Mono;

public interface LLMClient {
    Mono<String> chat(String prompt);
    Mono<String> chat(String prompt, String systemPrompt);
    LLMProvider getProvider();
}

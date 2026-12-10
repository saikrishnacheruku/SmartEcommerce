package com.saikrishna.smartshop.assistant.llm;

import reactor.core.publisher.Flux;

/**
 * Everything the app needs from the LLM, behind one small interface.
 * Business logic depends on this, not on Spring AI directly, so it can be unit-tested with a fake
 * and the model/provider can change without touching AssistantService.
 */
public interface LlmGateway {

    String chat(String systemPrompt, String context, String question, String conversationId);

    Flux<String> stream(String systemPrompt, String context, String question, String conversationId);
}

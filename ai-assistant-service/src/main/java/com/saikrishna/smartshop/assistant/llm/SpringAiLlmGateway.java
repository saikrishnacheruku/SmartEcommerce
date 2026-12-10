package com.saikrishna.smartshop.assistant.llm;

import com.saikrishna.smartshop.assistant.tools.ShopTools;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;

/**
 * Spring AI implementation:
 * - MessageChatMemoryAdvisor keeps the last messages per conversationId, so follow-ups like
 *   "and the cheaper one?" work.
 * - ShopTools are registered as tools; the model decides when to call product search / order status,
 *   Spring AI executes the Java method and sends the result back to the model.
 */
@Component
public class SpringAiLlmGateway implements LlmGateway {

    private final ChatClient chatClient;

    public SpringAiLlmGateway(ChatClient.Builder builder, ChatMemory chatMemory, ShopTools tools) {
        this.chatClient = builder
                .defaultAdvisors(MessageChatMemoryAdvisor.builder(chatMemory).build())
                .defaultTools(tools)
                .build();
    }

    @Override
    public String chat(String systemPrompt, String context, String question, String conversationId) {
        return request(systemPrompt, context, question, conversationId).call().content();
    }

    @Override
    public Flux<String> stream(String systemPrompt, String context, String question, String conversationId) {
        return request(systemPrompt, context, question, conversationId).stream().content();
    }

    private ChatClient.ChatClientRequestSpec request(String systemPrompt, String context, String question,
                                                     String conversationId) {
        return chatClient.prompt()
                .system(s -> s.text(systemPrompt).param("context", context))
                .user(u -> u.text("{question}").param("question", question))
                .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, conversationId));
    }
}

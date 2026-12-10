package com.saikrishna.smartshop.assistant.web;

import com.saikrishna.smartshop.assistant.guard.InputGuard;
import com.saikrishna.smartshop.assistant.llm.LlmGateway;
import com.saikrishna.smartshop.assistant.llm.SystemPrompt;
import com.saikrishna.smartshop.assistant.rag.ContextBuilder;
import com.saikrishna.smartshop.assistant.rag.KnowledgeBase;
import com.saikrishna.smartshop.assistant.rag.RetrievedChunk;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * The RAG pipeline for one question:
 * 1. guard the input  2. retrieve policy chunks  3. build a numbered context
 * 4. ask the LLM (with memory + tools)  5. return the answer with its sources.
 */
@Service
public class AssistantService {

    private static final Logger log = LoggerFactory.getLogger(AssistantService.class);
    private static final int SNIPPET = 200;

    private final InputGuard guard;
    private final KnowledgeBase knowledgeBase;
    private final LlmGateway llm;

    public AssistantService(InputGuard guard, KnowledgeBase knowledgeBase, LlmGateway llm) {
        this.guard = guard;
        this.knowledgeBase = knowledgeBase;
        this.llm = llm;
    }

    public ChatAnswer chat(ChatRequest request) {
        String conversationId = conversationId(request);
        Optional<String> blocked = guard.check(request.message());
        if (blocked.isPresent()) {
            return new ChatAnswer(conversationId, blocked.get(), List.of(), true);
        }
        List<RetrievedChunk> chunks = retrieve(request.message());
        try {
            String answer = llm.chat(SystemPrompt.TEXT, ContextBuilder.build(chunks), request.message(),
                    conversationId);
            return new ChatAnswer(conversationId, answer, citations(chunks), false);
        } catch (RuntimeException e) {
            log.error("LLM call failed", e);
            throw new AssistantUnavailableException("The assistant is temporarily unavailable. Please try again.", e);
        }
    }

    public Flux<String> stream(ChatRequest request) {
        String conversationId = conversationId(request);
        Optional<String> blocked = guard.check(request.message());
        if (blocked.isPresent()) {
            return Flux.just(blocked.get());
        }
        List<RetrievedChunk> chunks = retrieve(request.message());
        return llm.stream(SystemPrompt.TEXT, ContextBuilder.build(chunks), request.message(), conversationId);
    }

    /** Retrieval failure should not kill the chat: the model can still use tools or say it doesn't know. */
    private List<RetrievedChunk> retrieve(String question) {
        try {
            return knowledgeBase.retrieve(question);
        } catch (RuntimeException e) {
            log.warn("Retrieval failed, answering without policy context: {}", e.getMessage());
            return List.of();
        }
    }

    static List<ChatAnswer.Citation> citations(List<RetrievedChunk> chunks) {
        List<ChatAnswer.Citation> out = new ArrayList<>();
        for (int i = 0; i < chunks.size(); i++) {
            RetrievedChunk c = chunks.get(i);
            String text = c.text().strip();
            String snippet = text.length() > SNIPPET ? text.substring(0, SNIPPET) + "..." : text;
            out.add(new ChatAnswer.Citation(i + 1, c.source(), snippet, c.score()));
        }
        return out;
    }

    private static String conversationId(ChatRequest request) {
        return request.conversationId() == null || request.conversationId().isBlank()
                ? UUID.randomUUID().toString()
                : request.conversationId();
    }
}

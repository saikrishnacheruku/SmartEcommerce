package com.saikrishna.smartshop.assistant;

import com.saikrishna.smartshop.assistant.rag.KnowledgeBase;
import com.saikrishna.smartshop.assistant.web.AssistantController;
import com.saikrishna.smartshop.assistant.web.AssistantService;
import com.saikrishna.smartshop.assistant.web.AssistantUnavailableException;
import com.saikrishna.smartshop.assistant.web.ChatAnswer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AssistantController.class)
class AssistantControllerTest {

    @Autowired
    MockMvc mvc;
    @MockitoBean
    AssistantService assistant;
    @MockitoBean
    KnowledgeBase knowledgeBase;

    @Test
    void chatReturnsAnswerAndSources() throws Exception {
        when(assistant.chat(any())).thenReturn(new ChatAnswer("c1", "Return within 10 days [1].",
                List.of(new ChatAnswer.Citation(1, "returns-policy.md", "Most products...", 0.8)), false));

        mvc.perform(post("/api/assistant/chat").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\":\"Can I return shoes?\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.conversationId").value("c1"))
                .andExpect(jsonPath("$.sources[0].source").value("returns-policy.md"));
    }

    @Test
    void blankMessageIs400() throws Exception {
        mvc.perform(post("/api/assistant/chat").contentType(MediaType.APPLICATION_JSON).content("{\"message\":\"\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void modelDownIs503() throws Exception {
        when(assistant.chat(any())).thenThrow(new AssistantUnavailableException("down", null));
        mvc.perform(post("/api/assistant/chat").contentType(MediaType.APPLICATION_JSON).content("{\"message\":\"hi\"}"))
                .andExpect(status().isServiceUnavailable());
    }

    @Test
    void uploadIngestsDocument() throws Exception {
        when(knowledgeBase.ingest(eq("gift-cards.md"), any())).thenReturn(3);
        mvc.perform(multipart("/api/assistant/documents")
                        .file(new MockMultipartFile("file", "gift-cards.md", "text/markdown", "Gift cards...".getBytes())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.chunks").value(3));
    }
}

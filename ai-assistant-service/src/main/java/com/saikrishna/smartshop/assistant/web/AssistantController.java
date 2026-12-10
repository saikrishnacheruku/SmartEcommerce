package com.saikrishna.smartshop.assistant.web;

import com.saikrishna.smartshop.assistant.rag.KnowledgeBase;
import com.saikrishna.smartshop.assistant.rag.RetrievedChunk;
import jakarta.validation.Valid;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import reactor.core.publisher.Flux;

import java.io.IOException;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/assistant")
public class AssistantController {

    private final AssistantService assistant;
    private final KnowledgeBase knowledgeBase;

    public AssistantController(AssistantService assistant, KnowledgeBase knowledgeBase) {
        this.assistant = assistant;
        this.knowledgeBase = knowledgeBase;
    }

    @PostMapping("/chat")
    public ChatAnswer chat(@Valid @RequestBody ChatRequest request) {
        return assistant.chat(request);
    }

    /** Token-by-token answer as Server-Sent Events, like ChatGPT typing. */
    @PostMapping(value = "/chat/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<String> stream(@Valid @RequestBody ChatRequest request) {
        return assistant.stream(request);
    }

    /** Add a document (PDF, DOCX, MD, TXT...) to the assistant's knowledge. */
    @PostMapping(value = "/documents", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Map<String, Object> upload(@RequestParam("file") MultipartFile file) throws IOException {
        String name = file.getOriginalFilename() == null ? "upload" : file.getOriginalFilename();
        ByteArrayResource resource = new ByteArrayResource(file.getBytes()) {
            @Override
            public String getFilename() {
                return name;
            }
        };
        int chunks = knowledgeBase.ingest(name, resource);
        return Map.of("source", name, "chunks", chunks);
    }

    /** Debug view of retrieval: which chunks would be given to the model, with similarity scores. */
    @GetMapping("/knowledge/search")
    public List<RetrievedChunk> search(@RequestParam String q) {
        return knowledgeBase.retrieve(q);
    }
}

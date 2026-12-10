package com.saikrishna.smartshop.assistant;

import com.saikrishna.smartshop.assistant.rag.KnowledgeBase;
import com.saikrishna.smartshop.assistant.rag.RetrievedChunk;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class KnowledgeBaseTest {

    private final VectorStore vectorStore = mock(VectorStore.class);
    private final KnowledgeBase knowledgeBase = new KnowledgeBase(vectorStore);

    @Test
    @SuppressWarnings("unchecked")
    void splitsLongDocumentsIntoChunksWithStableIdsAndSource() {
        String longText = "Returns are accepted within 10 days of delivery for most products. ".repeat(200);

        int chunks = knowledgeBase.ingestText("returns-policy.md", longText);
        knowledgeBase.ingestText("returns-policy.md", longText); // re-ingest

        ArgumentCaptor<List<Document>> captor = ArgumentCaptor.forClass(List.class);
        verify(vectorStore, times(2)).add(captor.capture());
        List<Document> first = captor.getAllValues().get(0);
        List<Document> second = captor.getAllValues().get(1);

        assertThat(chunks).isGreaterThan(1);
        assertThat(first).allSatisfy(d -> {
            assertThat(d.getMetadata()).containsEntry("source", "returns-policy.md");
            assertThat(UUID.fromString(d.getId())).isNotNull(); // pgvector needs UUID ids
        });
        // same ids both times -> upsert, no duplicates
        assertThat(second).extracting(Document::getId).containsExactlyElementsOf(first.stream().map(Document::getId).toList());
    }

    @Test
    void retrieveMapsSourceTextAndScore() {
        Document doc = Document.builder()
                .id(UUID.randomUUID().toString())
                .text("Free delivery on orders of INR 499 or more.")
                .metadata(Map.of("source", "shipping-policy.md"))
                .score(0.77)
                .build();
        when(vectorStore.similaritySearch(any(SearchRequest.class))).thenReturn(List.of(doc));

        List<RetrievedChunk> chunks = knowledgeBase.retrieve("is delivery free?");

        assertThat(chunks).containsExactly(
                new RetrievedChunk("shipping-policy.md", "Free delivery on orders of INR 499 or more.", 0.77));
    }
}

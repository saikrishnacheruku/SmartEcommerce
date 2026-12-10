package com.saikrishna.smartshop.assistant.rag;

import org.springframework.ai.document.Document;
import org.springframework.ai.reader.tika.TikaDocumentReader;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The "R" in RAG.
 * Ingest (ETL): read document -> split into ~400-token chunks with overlap -> embed -> store in pgvector.
 * Retrieve: embed the question -> top-K nearest chunks above a similarity threshold.
 */
@Service
public class KnowledgeBase {

    static final int TOP_K = 4;
    static final double SIMILARITY_THRESHOLD = 0.5;

    private final VectorStore vectorStore;
    private final TokenTextSplitter splitter;

    public KnowledgeBase(VectorStore vectorStore) {
        this.vectorStore = vectorStore;
        // ~400 tokens per chunk: big enough to keep a full policy rule together, small enough to be precise.
        this.splitter = TokenTextSplitter.builder()
                .withChunkSize(400)
                .withMinChunkSizeChars(200)
                .withMinChunkLengthToEmbed(10)
                .withMaxNumChunks(1000)
                .withKeepSeparator(true)
                .build();
    }

    /** Ingests any file type Tika understands (PDF, DOCX, HTML, Markdown, TXT...). Returns chunks stored. */
    public int ingest(String source, Resource file) {
        List<Document> raw = new TikaDocumentReader(file).get();
        return store(source, raw);
    }

    public int ingestText(String source, String text) {
        return store(source, List.of(new Document(text)));
    }

    public List<RetrievedChunk> retrieve(String question) {
        List<Document> docs = vectorStore.similaritySearch(SearchRequest.builder()
                .query(question)
                .topK(TOP_K)
                .similarityThreshold(SIMILARITY_THRESHOLD)
                .build());
        if (docs == null) {
            return List.of();
        }
        return docs.stream()
                .map(d -> new RetrievedChunk(String.valueOf(d.getMetadata().getOrDefault("source", "unknown")),
                        d.getText(), d.getScore() == null ? 0.0 : d.getScore()))
                .toList();
    }

    private int store(String source, List<Document> raw) {
        List<Document> chunks = splitter.apply(raw);
        List<Document> toStore = new ArrayList<>();
        for (int i = 0; i < chunks.size(); i++) {
            Map<String, Object> metadata = new HashMap<>(chunks.get(i).getMetadata());
            metadata.put("source", source);
            metadata.put("chunk", i);
            // Same source + chunk number -> same id, so re-ingesting a file updates instead of duplicating.
            toStore.add(new Document(chunkId(source, i), chunks.get(i).getText(), metadata));
        }
        if (!toStore.isEmpty()) {
            vectorStore.add(toStore);
        }
        return toStore.size();
    }

    static String chunkId(String source, int index) {
        return UUID.nameUUIDFromBytes((source + "#" + index).getBytes(StandardCharsets.UTF_8)).toString();
    }
}

package com.saikrishna.smartshop.assistant.rag;

/** A piece of a policy document returned by vector search, with its similarity score (0..1). */
public record RetrievedChunk(String source, String text, double score) {
}

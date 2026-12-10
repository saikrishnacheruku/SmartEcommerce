package com.saikrishna.smartshop.assistant.rag;

import java.util.List;

/**
 * Turns retrieved chunks into the numbered context block placed in the prompt.
 * Numbers let the model cite sources as [1], [2], and let the API return those sources to the user.
 */
public final class ContextBuilder {

    public static final String NO_CONTEXT = "(No policy documents matched this question.)";

    private ContextBuilder() {
    }

    public static String build(List<RetrievedChunk> chunks) {
        if (chunks == null || chunks.isEmpty()) {
            return NO_CONTEXT;
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < chunks.size(); i++) {
            RetrievedChunk c = chunks.get(i);
            sb.append('[').append(i + 1).append("] source: ").append(c.source()).append('\n')
                    .append(c.text().strip()).append("\n\n");
        }
        return sb.toString().strip();
    }
}

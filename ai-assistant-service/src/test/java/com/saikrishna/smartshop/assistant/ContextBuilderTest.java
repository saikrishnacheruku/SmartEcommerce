package com.saikrishna.smartshop.assistant;

import com.saikrishna.smartshop.assistant.rag.ContextBuilder;
import com.saikrishna.smartshop.assistant.rag.RetrievedChunk;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ContextBuilderTest {

    @Test
    void numbersChunksWithTheirSource() {
        String context = ContextBuilder.build(List.of(
                new RetrievedChunk("returns-policy.md", "Return within 10 days.", 0.81),
                new RetrievedChunk("shipping-policy.md", "Free delivery above INR 499.", 0.66)));

        assertThat(context).startsWith("[1] source: returns-policy.md\nReturn within 10 days.");
        assertThat(context).contains("[2] source: shipping-policy.md\nFree delivery above INR 499.");
    }

    @Test
    void saysSoWhenNothingMatched() {
        assertThat(ContextBuilder.build(List.of())).isEqualTo(ContextBuilder.NO_CONTEXT);
    }
}

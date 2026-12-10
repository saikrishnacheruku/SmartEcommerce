package com.saikrishna.smartshop.assistant;

import com.saikrishna.smartshop.assistant.web.AssistantService;
import com.saikrishna.smartshop.assistant.web.ChatAnswer;
import com.saikrishna.smartshop.assistant.web.ChatRequest;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Small "golden set" evaluation of the RAG answers against a REAL model and vector store.
 * Skipped in CI. Run locally with Ollama + Postgres up (docker compose up postgres ollama):
 *   RUN_LLM_EVAL=true mvn -pl ai-assistant-service test -Dtest=RagEvaluationIT
 * Re-run it whenever you change the prompt, chunk size, top-K or model, to catch regressions.
 */
@EnabledIfEnvironmentVariable(named = "RUN_LLM_EVAL", matches = "true")
@SpringBootTest(properties = {"eureka.client.enabled=false"})
class RagEvaluationIT {

    @Autowired
    AssistantService assistant;

    @ParameterizedTest(name = "{0}")
    @CsvSource(delimiter = '|', value = {
            "How many days do I have to return a shirt? | 15 | returns-policy.md",
            "Is delivery free for a 300 rupee order? | 40 | shipping-policy.md",
            "How long does a UPI refund take? | 24 | refunds-and-payments.md",
            "Can I return earbuds after opening them? | not | returns-policy.md",
            "Is cash on delivery available for a 60000 rupee laptop? | 50,000 | refunds-and-payments.md"})
    void answersAreGroundedInTheRightDocument(String question, String expectedFact, String expectedSource) {
        ChatAnswer answer = assistant.chat(new ChatRequest(null, question));

        assertThat(answer.answer().toLowerCase(Locale.ROOT)).contains(expectedFact.toLowerCase(Locale.ROOT));
        assertThat(answer.sources()).anySatisfy(s -> assertThat(s.source()).isEqualTo(expectedSource));
    }
}

package com.saikrishna.smartshop.assistant.rag;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;

/** Loads the store's policy documents (src/main/resources/knowledge/*.md) into the vector store at startup. */
@Component
public class KnowledgeLoader implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(KnowledgeLoader.class);

    private final KnowledgeBase knowledgeBase;
    private final boolean enabled;

    public KnowledgeLoader(KnowledgeBase knowledgeBase, @Value("${app.knowledge.load-on-startup:true}") boolean enabled) {
        this.knowledgeBase = knowledgeBase;
        this.enabled = enabled;
    }

    @Override
    public void run(ApplicationArguments args) throws Exception {
        if (!enabled) {
            return;
        }
        Resource[] files = new PathMatchingResourcePatternResolver().getResources("classpath:knowledge/*.md");
        for (Resource file : files) {
            try {
                String text = file.getContentAsString(StandardCharsets.UTF_8);
                int chunks = knowledgeBase.ingestText(file.getFilename(), text);
                log.info("Loaded {} ({} chunks)", file.getFilename(), chunks);
            } catch (RuntimeException e) {
                log.warn("Could not load {} yet ({}). POST it to /api/assistant/documents later.",
                        file.getFilename(), e.getMessage());
            }
        }
    }
}

package com.saikrishna.smartshop.product.ai;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.saikrishna.smartshop.product.domain.Product;
import com.saikrishna.smartshop.product.domain.ProductRepository;
import com.saikrishna.smartshop.product.web.ProductRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.InputStream;
import java.util.List;

/**
 * Loads a demo catalogue on first start and builds the embeddings, so search and recommendations work
 * right after "docker compose up". Indexing failures (model still downloading) are logged, not fatal.
 */
@Component
public class CatalogSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(CatalogSeeder.class);

    private final ProductRepository products;
    private final ProductIndexer indexer;
    private final ObjectMapper json;
    private final boolean seed;
    private final boolean indexOnStartup;

    public CatalogSeeder(ProductRepository products, ProductIndexer indexer, ObjectMapper json,
                         @Value("${app.catalog.seed:true}") boolean seed,
                         @Value("${app.catalog.index-on-startup:true}") boolean indexOnStartup) {
        this.products = products;
        this.indexer = indexer;
        this.json = json;
        this.seed = seed;
        this.indexOnStartup = indexOnStartup;
    }

    @Override
    public void run(ApplicationArguments args) throws Exception {
        if (seed && products.count() == 0) {
            try (InputStream in = new ClassPathResource("catalog.json").getInputStream()) {
                List<ProductRequest> items = json.readValue(in, new TypeReference<>() {
                });
                products.saveAll(items.stream()
                        .map(r -> new Product(r.name(), r.brand(), r.category(), r.description(), r.price(),
                                r.stock(), r.rating()))
                        .toList());
                log.info("Seeded {} demo products", items.size());
            }
        }
        if (indexOnStartup) {
            try {
                indexer.indexAll(products.findAll());
            } catch (RuntimeException e) {
                log.warn("Startup indexing skipped ({}). Call POST /api/products/reindex when Ollama is ready.",
                        e.getMessage());
            }
        }
    }
}

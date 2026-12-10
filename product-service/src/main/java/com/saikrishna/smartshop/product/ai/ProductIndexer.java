package com.saikrishna.smartshop.product.ai;

import com.saikrishna.smartshop.product.domain.Product;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Keeps the vector store in sync with the product table. Embeddings are created by the configured
 * EmbeddingModel (Ollama nomic-embed-text by default) when documents are added.
 */
@Component
public class ProductIndexer {

    private static final Logger log = LoggerFactory.getLogger(ProductIndexer.class);
    private static final int BATCH = 32;

    private final VectorStore vectorStore;

    public ProductIndexer(VectorStore vectorStore) {
        this.vectorStore = vectorStore;
    }

    public void index(Product product) {
        vectorStore.add(List.of(ProductDocuments.toDocument(product)));
    }

    /** @return number of products indexed */
    public int indexAll(List<Product> products) {
        for (int i = 0; i < products.size(); i += BATCH) {
            List<Document> batch = products.subList(i, Math.min(i + BATCH, products.size())).stream()
                    .map(ProductDocuments::toDocument)
                    .toList();
            vectorStore.add(batch);
        }
        log.info("Indexed {} products into the vector store", products.size());
        return products.size();
    }

    public void remove(Long productId) {
        vectorStore.delete(List.of(ProductDocuments.documentId(productId)));
    }
}

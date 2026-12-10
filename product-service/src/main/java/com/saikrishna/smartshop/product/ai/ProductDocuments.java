package com.saikrishna.smartshop.product.ai;

import com.saikrishna.smartshop.product.domain.Product;
import org.springframework.ai.document.Document;

import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.UUID;

/** Maps products to vector-store documents and back. */
public final class ProductDocuments {

    private ProductDocuments() {
    }

    /**
     * pgvector stores document ids as UUID. A name-based UUID from the product id is always the same,
     * so re-indexing a product overwrites its old embedding (upsert) instead of creating a duplicate.
     */
    public static String documentId(Long productId) {
        return UUID.nameUUIDFromBytes(("product-" + productId).getBytes(StandardCharsets.UTF_8)).toString();
    }

    public static Document toDocument(Product p) {
        Map<String, Object> metadata = Map.of(
                "productId", p.getId(),
                "category", p.getCategory(),
                "brand", p.getBrand(),
                "price", p.getPrice().doubleValue());
        return new Document(documentId(p.getId()), p.searchText(), metadata);
    }

    public static Long productId(Document document) {
        Object value = document.getMetadata().get("productId");
        if (value instanceof Number n) {
            return n.longValue();
        }
        return Long.valueOf(String.valueOf(value));
    }
}

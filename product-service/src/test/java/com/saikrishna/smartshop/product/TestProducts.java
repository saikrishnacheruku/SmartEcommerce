package com.saikrishna.smartshop.product;

import com.saikrishna.smartshop.product.ai.ProductDocuments;
import com.saikrishna.smartshop.product.domain.Product;
import org.springframework.ai.document.Document;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.Map;

/** Small helpers to build products with ids and matching vector-store documents. */
final class TestProducts {

    private TestProducts() {
    }

    static Product product(long id, String name, String category, int price) {
        Product p = new Product(name, "Brand" + id, category, name + " description", BigDecimal.valueOf(price), 10,
                4.0 + id / 10.0);
        ReflectionTestUtils.setField(p, "id", id);
        return p;
    }

    static Document doc(Product p) {
        return new Document(ProductDocuments.documentId(p.getId()), p.searchText(), Map.of("productId", p.getId()));
    }
}

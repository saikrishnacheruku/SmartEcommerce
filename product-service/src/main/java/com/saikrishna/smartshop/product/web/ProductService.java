package com.saikrishna.smartshop.product.web;

import com.saikrishna.smartshop.common.ProductView;
import com.saikrishna.smartshop.product.ai.ProductIndexer;
import com.saikrishna.smartshop.product.domain.Product;
import com.saikrishna.smartshop.product.domain.ProductRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Product CRUD. Every write also updates the vector index. If the embedding model is down the product is
 * still saved (the catalogue must not depend on AI); run POST /api/products/reindex later to catch up.
 */
@Service
public class ProductService {

    private static final Logger log = LoggerFactory.getLogger(ProductService.class);

    private final ProductRepository products;
    private final ProductIndexer indexer;

    public ProductService(ProductRepository products, ProductIndexer indexer) {
        this.products = products;
        this.indexer = indexer;
    }

    @Transactional(readOnly = true)
    public Page<ProductView> list(String category, Pageable pageable) {
        Page<Product> page = (category == null || category.isBlank())
                ? products.findAll(pageable)
                : products.findByCategoryIgnoreCase(category, pageable);
        return page.map(Product::toView);
    }

    @Transactional(readOnly = true)
    public ProductView get(Long id) {
        return find(id).toView();
    }

    @Transactional
    public ProductView create(ProductRequest r) {
        Product p = products.save(new Product(r.name(), r.brand(), r.category(), r.description(), r.price(),
                r.stock(), r.rating()));
        safeIndex(p);
        return p.toView();
    }

    @Transactional
    public ProductView update(Long id, ProductRequest r) {
        Product p = find(id);
        p.update(r.name(), r.brand(), r.category(), r.description(), r.price(), r.stock(), r.rating());
        safeIndex(p);
        return p.toView();
    }

    @Transactional
    public void delete(Long id) {
        Product p = find(id);
        products.delete(p);
        try {
            indexer.remove(id);
        } catch (RuntimeException e) {
            log.warn("Could not remove embedding for product {}: {}", id, e.getMessage());
        }
    }

    @Transactional(readOnly = true)
    public int reindexAll() {
        return indexer.indexAll(products.findAll());
    }

    private Product find(Long id) {
        return products.findById(id).orElseThrow(() -> new ProductNotFoundException(id));
    }

    private void safeIndex(Product p) {
        try {
            indexer.index(p);
        } catch (RuntimeException e) {
            log.warn("Product {} saved but not indexed (embedding model unavailable): {}", p.getId(), e.getMessage());
        }
    }
}

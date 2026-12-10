package com.saikrishna.smartshop.product.web;

import com.saikrishna.smartshop.common.ProductView;
import com.saikrishna.smartshop.product.recommend.RecommendationService;
import com.saikrishna.smartshop.product.search.HybridSearchService;
import com.saikrishna.smartshop.product.search.SearchHit;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/products")
@Validated
public class ProductController {

    private final ProductService products;
    private final HybridSearchService search;
    private final RecommendationService recommendations;

    public ProductController(ProductService products, HybridSearchService search,
                             RecommendationService recommendations) {
        this.products = products;
        this.search = search;
        this.recommendations = recommendations;
    }

    @GetMapping
    public Page<ProductView> list(@RequestParam(required = false) String category,
                                  @PageableDefault(size = 20) Pageable pageable) {
        return products.list(category, pageable);
    }

    @GetMapping("/{id}")
    public ProductView get(@PathVariable Long id) {
        return products.get(id);
    }

    /** Hybrid (keyword + semantic) search, e.g. /api/products/search?q=gift for a coffee lover&maxPrice=3000 */
    @GetMapping("/search")
    public List<SearchHit> search(@RequestParam @NotBlank String q,
                                  @RequestParam(required = false) String category,
                                  @RequestParam(required = false) BigDecimal maxPrice,
                                  @RequestParam(defaultValue = "10") @Min(1) @Max(50) int limit) {
        return search.search(q, category, maxPrice, limit);
    }

    @GetMapping("/{id}/similar")
    public List<ProductView> similar(@PathVariable Long id,
                                     @RequestParam(defaultValue = "6") @Min(1) @Max(20) int limit) {
        return recommendations.similarTo(id, limit);
    }

    @GetMapping("/recommendations")
    public List<ProductView> forUser(@RequestParam @NotBlank String userId,
                                     @RequestParam(defaultValue = "8") @Min(1) @Max(20) int limit) {
        return recommendations.forUser(userId, limit);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ProductView create(@Valid @RequestBody ProductRequest request) {
        return products.create(request);
    }

    @PutMapping("/{id}")
    public ProductView update(@PathVariable Long id, @Valid @RequestBody ProductRequest request) {
        return products.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        products.delete(id);
    }

    /** Re-creates all embeddings, e.g. after changing the embedding model. */
    @PostMapping("/reindex")
    public Map<String, Integer> reindex() {
        return Map.of("indexed", products.reindexAll());
    }
}

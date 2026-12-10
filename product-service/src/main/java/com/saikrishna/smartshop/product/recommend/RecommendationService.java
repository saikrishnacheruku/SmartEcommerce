package com.saikrishna.smartshop.product.recommend;

import com.saikrishna.smartshop.common.ProductView;
import com.saikrishna.smartshop.product.ai.ProductDocuments;
import com.saikrishna.smartshop.product.domain.Product;
import com.saikrishna.smartshop.product.domain.ProductRepository;
import com.saikrishna.smartshop.product.domain.UserPurchase;
import com.saikrishna.smartshop.product.domain.UserPurchaseRepository;
import com.saikrishna.smartshop.product.search.RankFusion;
import com.saikrishna.smartshop.product.web.ProductNotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Content-based recommendations using embeddings.
 * - "Similar products": nearest neighbours of a product's embedding.
 * - "For you": take the user's recent purchases (learned from Kafka order events), find neighbours of each,
 *   fuse the lists with RRF and remove what the user already bought.
 * Cold start (no history) or vector store down: fall back to top-rated products.
 */
@Service
public class RecommendationService {

    private static final Logger log = LoggerFactory.getLogger(RecommendationService.class);
    static final int RECENT_PURCHASES = 5;

    private final ProductRepository products;
    private final UserPurchaseRepository purchases;
    private final VectorStore vectorStore;

    public RecommendationService(ProductRepository products, UserPurchaseRepository purchases,
                                 VectorStore vectorStore) {
        this.products = products;
        this.purchases = purchases;
        this.vectorStore = vectorStore;
    }

    @Transactional(readOnly = true)
    public List<ProductView> similarTo(Long productId, int limit) {
        Product product = products.findById(productId).orElseThrow(() -> new ProductNotFoundException(productId));
        try {
            List<Long> ids = neighbours(product, limit + 1).stream()
                    .filter(id -> !id.equals(productId))
                    .limit(limit)
                    .toList();
            return load(ids);
        } catch (RuntimeException e) {
            log.warn("Vector search failed, falling back to same-category products: {}", e.getMessage());
            return products.findTop20ByCategoryInOrderByRatingDesc(List.of(product.getCategory())).stream()
                    .filter(p -> !p.getId().equals(productId))
                    .limit(limit)
                    .map(Product::toView)
                    .toList();
        }
    }

    @Transactional(readOnly = true)
    public List<ProductView> forUser(String userId, int limit) {
        List<UserPurchase> history = purchases.findByUserIdOrderByPurchasedAtDesc(userId);
        Set<Long> bought = history.stream().map(UserPurchase::getProductId)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        if (bought.isEmpty()) {
            return topRated(Set.of(), limit);
        }
        List<Product> recent = products.findAllById(bought.stream().limit(RECENT_PURCHASES).toList());
        try {
            List<List<Long>> rankings = new ArrayList<>();
            for (Product p : recent) {
                rankings.add(neighbours(p, 10));
            }
            List<Long> ids = RankFusion.fuse(rankings, RankFusion.DEFAULT_K).keySet().stream()
                    .filter(id -> !bought.contains(id))
                    .limit(limit)
                    .toList();
            if (!ids.isEmpty()) {
                return load(ids);
            }
        } catch (RuntimeException e) {
            log.warn("Vector search failed, using category fallback: {}", e.getMessage());
            List<String> categories = recent.stream().map(Product::getCategory).distinct().toList();
            return products.findTop20ByCategoryInOrderByRatingDesc(categories).stream()
                    .filter(p -> !bought.contains(p.getId()))
                    .limit(limit)
                    .map(Product::toView)
                    .toList();
        }
        return topRated(bought, limit);
    }

    private List<Long> neighbours(Product product, int topK) {
        List<Document> docs = vectorStore.similaritySearch(SearchRequest.builder()
                .query(product.searchText())
                .topK(topK)
                .build());
        return docs == null ? List.of() : docs.stream().map(ProductDocuments::productId).distinct().toList();
    }

    private List<ProductView> topRated(Set<Long> exclude, int limit) {
        return products.findTop20ByOrderByRatingDesc().stream()
                .filter(p -> !exclude.contains(p.getId()))
                .limit(limit)
                .map(Product::toView)
                .toList();
    }

    /** Loads products and keeps the ranking order (findAllById does not preserve order). */
    private List<ProductView> load(List<Long> ids) {
        Map<Long, Product> byId = products.findAllById(ids).stream()
                .collect(Collectors.toMap(Product::getId, Function.identity()));
        return ids.stream().map(byId::get).filter(p -> p != null).map(Product::toView).toList();
    }
}

package com.saikrishna.smartshop.product.search;

import com.saikrishna.smartshop.product.ai.ProductDocuments;
import com.saikrishna.smartshop.product.domain.Product;
import com.saikrishna.smartshop.product.domain.ProductRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Hybrid product search = keyword search + semantic (vector) search, merged with Reciprocal Rank Fusion.
 *
 * Why both? Keyword search is exact ("iPhone 15", a brand, a model number). Semantic search understands
 * meaning ("something to keep my coffee hot" finds a thermos flask). Together they beat either one alone.
 * If the embedding model or vector store is down, search degrades to keyword-only instead of failing.
 */
@Service
public class HybridSearchService {

    private static final Logger log = LoggerFactory.getLogger(HybridSearchService.class);
    private static final int CANDIDATES = 20;
    static final double SIMILARITY_THRESHOLD = 0.35;

    private final ProductRepository products;
    private final VectorStore vectorStore;

    public HybridSearchService(ProductRepository products, VectorStore vectorStore) {
        this.products = products;
        this.vectorStore = vectorStore;
    }

    @Transactional(readOnly = true)
    public List<SearchHit> search(String query, String category, BigDecimal maxPrice, int limit) {
        List<Long> keywordRanked = keywordRanking(query, category, maxPrice);
        List<Long> semanticRanked = semanticRanking(query, category, maxPrice);

        LinkedHashMap<Long, Double> fused = RankFusion.fuse(List.of(keywordRanked, semanticRanked),
                RankFusion.DEFAULT_K);
        List<Long> topIds = fused.keySet().stream().limit(limit).toList();

        Map<Long, Product> byId = products.findAllById(topIds).stream()
                .collect(Collectors.toMap(Product::getId, Function.identity()));
        Set<Long> keywordSet = Set.copyOf(keywordRanked);
        Set<Long> semanticSet = Set.copyOf(semanticRanked);

        List<SearchHit> hits = new ArrayList<>();
        for (Long id : topIds) {
            Product p = byId.get(id);
            if (p == null) {
                continue; // embedding exists for a product that was deleted
            }
            Set<String> matchedBy = new LinkedHashSet<>();
            if (keywordSet.contains(id)) {
                matchedBy.add("KEYWORD");
            }
            if (semanticSet.contains(id)) {
                matchedBy.add("SEMANTIC");
            }
            hits.add(new SearchHit(p.toView(), fused.get(id), matchedBy));
        }
        return hits;
    }

    /** Scores each product by how many query terms it contains, weighting name and brand higher. */
    List<Long> keywordRanking(String query, String category, BigDecimal maxPrice) {
        List<String> terms = terms(query);
        Map<Long, Product> candidates = new HashMap<>();
        for (String term : terms) {
            products.keywordMatches(term).forEach(p -> candidates.putIfAbsent(p.getId(), p));
        }
        return candidates.values().stream()
                .filter(p -> matchesFilters(p, category, maxPrice))
                .map(p -> Map.entry(p.getId(), keywordScore(p, terms)))
                .filter(e -> e.getValue() > 0)
                .sorted(Map.Entry.<Long, Integer>comparingByValue().reversed().thenComparing(Map.Entry::getKey))
                .limit(CANDIDATES)
                .map(Map.Entry::getKey)
                .toList();
    }

    List<Long> semanticRanking(String query, String category, BigDecimal maxPrice) {
        try {
            SearchRequest.Builder request = SearchRequest.builder()
                    .query(query)
                    .topK(CANDIDATES)
                    .similarityThreshold(SIMILARITY_THRESHOLD);
            String filter = filterExpression(category, maxPrice);
            if (filter != null) {
                request.filterExpression(filter);
            }
            List<Document> docs = vectorStore.similaritySearch(request.build());
            return docs == null ? List.of() : docs.stream().map(ProductDocuments::productId).distinct().toList();
        } catch (RuntimeException e) {
            log.warn("Semantic search unavailable, using keyword search only: {}", e.getMessage());
            return List.of();
        }
    }

    /** Metadata filter pushed down to pgvector, e.g. category == 'Electronics' && price <= 50000.0 */
    static String filterExpression(String category, BigDecimal maxPrice) {
        List<String> parts = new ArrayList<>();
        if (category != null && !category.isBlank()) {
            parts.add("category == '" + category.replaceAll("[^A-Za-z0-9 &-]", "") + "'");
        }
        if (maxPrice != null) {
            parts.add("price <= " + maxPrice.doubleValue());
        }
        return parts.isEmpty() ? null : String.join(" && ", parts);
    }

    static List<String> terms(String query) {
        return Arrays.stream(query.toLowerCase(Locale.ROOT).split("[^a-z0-9]+"))
                .filter(t -> t.length() >= 2)
                .distinct()
                .limit(6)
                .toList();
    }

    static int keywordScore(Product p, List<String> terms) {
        String name = p.getName().toLowerCase(Locale.ROOT);
        String brand = p.getBrand().toLowerCase(Locale.ROOT);
        String category = p.getCategory().toLowerCase(Locale.ROOT);
        String description = p.getDescription().toLowerCase(Locale.ROOT);
        int score = 0;
        for (String t : terms) {
            if (name.contains(t)) {
                score += 3;
            }
            if (brand.contains(t)) {
                score += 2;
            }
            if (category.contains(t)) {
                score += 2;
            }
            if (description.contains(t)) {
                score += 1;
            }
        }
        return score;
    }

    private static boolean matchesFilters(Product p, String category, BigDecimal maxPrice) {
        boolean categoryOk = category == null || category.isBlank() || p.getCategory().equalsIgnoreCase(category);
        boolean priceOk = maxPrice == null || p.getPrice().compareTo(maxPrice) <= 0;
        return categoryOk && priceOk;
    }
}

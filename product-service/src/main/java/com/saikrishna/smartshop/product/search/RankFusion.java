package com.saikrishna.smartshop.product.search;

import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Reciprocal Rank Fusion (RRF): merges several ranked lists into one.
 * score(item) = sum over lists of 1 / (k + rank), rank starting at 1.
 * It only uses positions, not raw scores, so keyword scores and cosine similarities
 * (which are on different scales) can be combined safely. k = 60 is the value from the original paper.
 */
public final class RankFusion {

    public static final int DEFAULT_K = 60;

    private RankFusion() {
    }

    public static <T> LinkedHashMap<T, Double> fuse(List<List<T>> rankings, int k) {
        Map<T, Double> scores = new HashMap<>();
        Map<T, Integer> firstSeen = new HashMap<>();
        int order = 0;
        for (List<T> ranking : rankings) {
            for (int i = 0; i < ranking.size(); i++) {
                T item = ranking.get(i);
                scores.merge(item, 1.0 / (k + i + 1), Double::sum);
                firstSeen.putIfAbsent(item, order++);
            }
        }
        LinkedHashMap<T, Double> sorted = new LinkedHashMap<>();
        scores.entrySet().stream()
                .sorted(Comparator.<Map.Entry<T, Double>>comparingDouble(Map.Entry::getValue).reversed()
                        .thenComparing(e -> firstSeen.get(e.getKey())))
                .forEach(e -> sorted.put(e.getKey(), e.getValue()));
        return sorted;
    }
}

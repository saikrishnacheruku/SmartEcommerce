package com.saikrishna.smartshop.product.search;

import com.saikrishna.smartshop.common.ProductView;

import java.util.Set;

/**
 * One search result. matchedBy tells you which retriever found it: KEYWORD, SEMANTIC or both.
 * Useful when debugging why a product showed up.
 */
public record SearchHit(ProductView product, double score, Set<String> matchedBy) {
}

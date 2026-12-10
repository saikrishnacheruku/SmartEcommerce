package com.saikrishna.smartshop.product.domain;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ProductRepository extends JpaRepository<Product, Long> {

    Page<Product> findByCategoryIgnoreCase(String category, Pageable pageable);

    /** Plain keyword match on one search term. Ranking is done in Java (see HybridSearchService). */
    @Query("""
            select p from Product p
            where lower(p.name) like lower(concat('%', :term, '%'))
               or lower(p.brand) like lower(concat('%', :term, '%'))
               or lower(p.category) like lower(concat('%', :term, '%'))
               or lower(p.description) like lower(concat('%', :term, '%'))
            """)
    List<Product> keywordMatches(@Param("term") String term);

    List<Product> findTop20ByOrderByRatingDesc();

    List<Product> findTop20ByCategoryInOrderByRatingDesc(List<String> categories);
}

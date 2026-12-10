package com.saikrishna.smartshop.product;

import com.saikrishna.smartshop.common.ProductView;
import com.saikrishna.smartshop.product.domain.Product;
import com.saikrishna.smartshop.product.domain.ProductRepository;
import com.saikrishna.smartshop.product.domain.UserPurchase;
import com.saikrishna.smartshop.product.domain.UserPurchaseRepository;
import com.saikrishna.smartshop.product.recommend.RecommendationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.StreamSupport;

import static com.saikrishna.smartshop.product.TestProducts.doc;
import static com.saikrishna.smartshop.product.TestProducts.product;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class RecommendationServiceTest {

    private final ProductRepository products = mock(ProductRepository.class);
    private final UserPurchaseRepository purchases = mock(UserPurchaseRepository.class);
    private final VectorStore vectorStore = mock(VectorStore.class);
    private final RecommendationService service = new RecommendationService(products, purchases, vectorStore);

    private final Product phone = product(1, "Smartphone", "Electronics", 20000);
    private final Product earbuds = product(2, "Wireless Earbuds", "Audio", 1299);
    private final Product charger = product(3, "Fast Charger", "Electronics", 999);
    private final List<Product> all = List.of(phone, earbuds, charger);

    @BeforeEach
    void setUp() {
        when(products.findById(1L)).thenReturn(Optional.of(phone));
        // findAllById returns items in a different order than asked, like a real database can
        when(products.findAllById(any())).thenAnswer(inv -> {
            Iterable<Long> ids = inv.getArgument(0);
            List<Long> wanted = StreamSupport.stream(ids.spliterator(), false).toList();
            List<Product> found = new ArrayList<>(all.stream().filter(p -> wanted.contains(p.getId())).toList());
            java.util.Collections.reverse(found);
            return found;
        });
        when(products.findTop20ByOrderByRatingDesc()).thenReturn(List.of(charger, earbuds, phone));
    }

    @Test
    void similarProductsExcludeTheProductItselfAndKeepRanking() {
        when(vectorStore.similaritySearch(any(SearchRequest.class)))
                .thenReturn(List.of(doc(phone), doc(earbuds), doc(charger)));

        List<ProductView> similar = service.similarTo(1L, 5);

        assertThat(similar).extracting(ProductView::id).containsExactly(2L, 3L);
    }

    @Test
    void newUserGetsTopRatedProducts() {
        when(purchases.findByUserIdOrderByPurchasedAtDesc("new-user")).thenReturn(List.of());

        assertThat(service.forUser("new-user", 2)).extracting(ProductView::id).containsExactly(3L, 2L);
    }

    @Test
    void returningUserGetsNeighboursOfPurchasesButNotWhatTheyBought() {
        when(purchases.findByUserIdOrderByPurchasedAtDesc("sai")).thenReturn(List.of(new UserPurchase("sai", 1L, 10L)));
        when(vectorStore.similaritySearch(any(SearchRequest.class)))
                .thenReturn(List.of(doc(phone), doc(charger), doc(earbuds)));

        assertThat(service.forUser("sai", 5)).extracting(ProductView::id).containsExactly(3L, 2L);
    }

    @Test
    void vectorStoreFailureFallsBackToSameCategory() {
        when(vectorStore.similaritySearch(any(SearchRequest.class))).thenThrow(new RuntimeException("down"));
        when(products.findTop20ByCategoryInOrderByRatingDesc(List.of("Electronics"))).thenReturn(List.of(charger, phone));

        assertThat(service.similarTo(1L, 5)).extracting(ProductView::id).containsExactly(3L);
    }
}

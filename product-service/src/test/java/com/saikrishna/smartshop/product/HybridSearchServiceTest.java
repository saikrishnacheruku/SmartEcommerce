package com.saikrishna.smartshop.product;

import com.saikrishna.smartshop.product.domain.Product;
import com.saikrishna.smartshop.product.domain.ProductRepository;
import com.saikrishna.smartshop.product.search.HybridSearchService;
import com.saikrishna.smartshop.product.search.SearchHit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;

import java.math.BigDecimal;
import java.util.List;

import static com.saikrishna.smartshop.product.TestProducts.doc;
import static com.saikrishna.smartshop.product.TestProducts.product;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class HybridSearchServiceTest {

    private final ProductRepository products = mock(ProductRepository.class);
    private final VectorStore vectorStore = mock(VectorStore.class);
    private final HybridSearchService service = new HybridSearchService(products, vectorStore);

    private final Product flask = product(1, "Thermosteel Flask", "Home & Kitchen", 899);
    private final Product kettle = product(2, "Electric Kettle", "Home & Kitchen", 1199);

    @BeforeEach
    void setUp() {
        when(products.findAllById(any())).thenReturn(List.of(flask, kettle));
    }

    @Test
    void fusesKeywordAndSemanticResults() {
        when(products.keywordMatches("flask")).thenReturn(List.of(flask));
        when(vectorStore.similaritySearch(any(SearchRequest.class))).thenReturn(List.of(doc(kettle), doc(flask)));

        List<SearchHit> hits = service.search("flask", null, null, 10);

        assertThat(hits).extracting(h -> h.product().id()).containsExactly(1L, 2L);
        assertThat(hits.get(0).matchedBy()).containsExactly("KEYWORD", "SEMANTIC");
        assertThat(hits.get(1).matchedBy()).containsExactly("SEMANTIC");
    }

    @Test
    void semanticSearchFindsMeaningWithoutKeywordMatch() {
        // "keep my coffee hot" shares no keyword with "Thermosteel Flask", only meaning.
        when(vectorStore.similaritySearch(any(SearchRequest.class))).thenReturn(List.of(doc(flask)));

        List<SearchHit> hits = service.search("keep my coffee hot", null, null, 10);

        assertThat(hits).extracting(h -> h.product().name()).containsExactly("Thermosteel Flask");
    }

    @Test
    void fallsBackToKeywordSearchWhenVectorStoreIsDown() {
        when(products.keywordMatches("kettle")).thenReturn(List.of(kettle));
        when(vectorStore.similaritySearch(any(SearchRequest.class))).thenThrow(new RuntimeException("Ollama down"));

        List<SearchHit> hits = service.search("kettle", null, null, 10);

        assertThat(hits).extracting(h -> h.product().id()).containsExactly(2L);
        assertThat(hits.get(0).matchedBy()).containsExactly("KEYWORD");
    }

    @Test
    void filtersArePushedDownToTheVectorStore() {
        when(vectorStore.similaritySearch(any(SearchRequest.class))).thenReturn(List.of());
        service.search("gift", "Home & Kitchen", new BigDecimal("1000"), 5);

        ArgumentCaptor<SearchRequest> captor = ArgumentCaptor.forClass(SearchRequest.class);
        verify(vectorStore).similaritySearch(captor.capture());
        assertThat(captor.getValue().getFilterExpression()).isNotNull();
        assertThat(captor.getValue().getTopK()).isEqualTo(20);
    }

    @Test
    void keywordSearchRespectsPriceFilter() {
        when(products.keywordMatches("kitchen")).thenReturn(List.of(flask, kettle));
        when(vectorStore.similaritySearch(any(SearchRequest.class))).thenReturn(List.of());

        List<SearchHit> hits = service.search("kitchen", null, new BigDecimal("1000"), 10);

        assertThat(hits).extracting(h -> h.product().id()).containsExactly(1L);
    }
}

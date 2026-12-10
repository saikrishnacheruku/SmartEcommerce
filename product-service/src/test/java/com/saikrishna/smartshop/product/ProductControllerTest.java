package com.saikrishna.smartshop.product;

import com.saikrishna.smartshop.common.ProductView;
import com.saikrishna.smartshop.product.recommend.RecommendationService;
import com.saikrishna.smartshop.product.search.HybridSearchService;
import com.saikrishna.smartshop.product.search.SearchHit;
import com.saikrishna.smartshop.product.web.ProductController;
import com.saikrishna.smartshop.product.web.ProductNotFoundException;
import com.saikrishna.smartshop.product.web.ProductService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ProductController.class)
class ProductControllerTest {

    @Autowired
    MockMvc mvc;
    @MockitoBean
    ProductService products;
    @MockitoBean
    HybridSearchService search;
    @MockitoBean
    RecommendationService recommendations;

    private final ProductView flask = new ProductView(1L, "Thermosteel Flask", "Milton", "Home & Kitchen",
            "Keeps coffee hot", new BigDecimal("899"), 10, 4.5);

    @Test
    void searchReturnsHitsWithMatchInfo() throws Exception {
        when(search.search(eq("keep coffee hot"), any(), any(), eq(10)))
                .thenReturn(List.of(new SearchHit(flask, 0.03, Set.of("SEMANTIC"))));

        mvc.perform(get("/api/products/search").param("q", "keep coffee hot"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].product.name").value("Thermosteel Flask"))
                .andExpect(jsonPath("$[0].matchedBy[0]").value("SEMANTIC"));
    }

    @Test
    void unknownProductIs404() throws Exception {
        when(products.get(99L)).thenThrow(new ProductNotFoundException(99L));
        mvc.perform(get("/api/products/99")).andExpect(status().isNotFound());
    }

    @Test
    void invalidProductIs400() throws Exception {
        mvc.perform(post("/api/products").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"\",\"brand\":\"x\",\"category\":\"y\",\"description\":\"z\",\"price\":-1}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void recommendationsForUser() throws Exception {
        when(recommendations.forUser("sai", 8)).thenReturn(List.of(flask));
        mvc.perform(get("/api/products/recommendations").param("userId", "sai"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1));
    }
}

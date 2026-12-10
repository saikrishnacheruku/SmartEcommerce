package com.saikrishna.smartshop.product;

import com.saikrishna.smartshop.product.search.RankFusion;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class RankFusionTest {

    @Test
    void itemsHighInBothListsWin() {
        var fused = RankFusion.fuse(List.of(List.of(1L, 2L, 3L), List.of(3L, 1L, 4L)), 60);
        assertThat(fused.keySet()).containsExactly(1L, 3L, 2L, 4L);
        assertThat(fused.get(1L)).isEqualTo(1.0 / 61 + 1.0 / 62);
    }

    @Test
    void singleListKeepsItsOrder() {
        var fused = RankFusion.fuse(List.of(List.of("b", "a", "c")), 60);
        assertThat(fused.keySet()).containsExactly("b", "a", "c");
    }

    @Test
    void emptyInputGivesEmptyResult() {
        assertThat(RankFusion.fuse(List.of(List.<Long>of(), List.<Long>of()), 60)).isEmpty();
    }
}

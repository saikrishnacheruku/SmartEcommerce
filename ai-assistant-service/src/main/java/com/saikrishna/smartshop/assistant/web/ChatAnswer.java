package com.saikrishna.smartshop.assistant.web;

import java.util.List;

public record ChatAnswer(String conversationId, String answer, List<Citation> sources, boolean blocked) {

    /** index matches the [n] the model uses in its answer. */
    public record Citation(int index, String source, String snippet, double score) {
    }
}

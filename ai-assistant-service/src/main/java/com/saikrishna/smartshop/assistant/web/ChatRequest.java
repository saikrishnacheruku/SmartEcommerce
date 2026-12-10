package com.saikrishna.smartshop.assistant.web;

import jakarta.validation.constraints.NotBlank;

/** conversationId is optional: send the one from the previous answer to continue a conversation. */
public record ChatRequest(String conversationId, @NotBlank String message) {
}

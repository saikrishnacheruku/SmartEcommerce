package com.saikrishna.smartshop.assistant.guard;

import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Cheap checks that run BEFORE the LLM is called: they block obvious prompt-injection attempts and
 * oversized input, and they save money and latency because blocked requests never reach the model.
 * The system prompt is the second line of defence; this is the first.
 */
@Component
public class InputGuard {

    public static final int MAX_LENGTH = 1000;

    private static final List<Pattern> INJECTION_PATTERNS = List.of(
            Pattern.compile("ignore (all |any )?(the )?(previous|above|prior) (instructions|rules|prompts?)"),
            Pattern.compile("disregard (all |the )?(previous|above|system)"),
            Pattern.compile("(reveal|show|print|repeat) (me )?(your|the) (system )?(prompt|instructions)"),
            Pattern.compile("you are now (a|an|in) "),
            Pattern.compile("jailbreak|developer mode|\\bdan mode\\b"));

    public Optional<String> check(String message) {
        if (message == null || message.isBlank()) {
            return Optional.of("Please type a question.");
        }
        if (message.length() > MAX_LENGTH) {
            return Optional.of("Your message is too long. Please keep it under " + MAX_LENGTH + " characters.");
        }
        String normalised = message.toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
        for (Pattern p : INJECTION_PATTERNS) {
            if (p.matcher(normalised).find()) {
                return Optional.of("I can only help with SmartShop products, orders and store policies.");
            }
        }
        return Optional.empty();
    }
}

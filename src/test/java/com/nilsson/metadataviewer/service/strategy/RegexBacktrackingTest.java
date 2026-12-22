package com.nilsson.metadataviewer.service.strategy;

import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

/**
 * Pathological inputs that made regexes backtrack quadratically. Each parse must finish well inside the budget.
 */
class RegexBacktrackingTest {

    private static final Duration BUDGET = Duration.ofSeconds(2);
    private static final int SIZE = 200_000;

    @Test
    void commonParse_longTextWithoutColon_finishesQuickly() {
        String text = "a".repeat(SIZE);
        assertTimeoutPreemptively(BUDGET, () -> new CommonStrategy().parse(text));
    }

    @Test
    void commonParse_longParamBlockWithoutColon_finishesQuickly() {
        String text = "prompt\nNegative prompt: bad\nSteps: 20, " + "b".repeat(SIZE);
        assertTimeoutPreemptively(BUDGET, () -> new CommonStrategy().parse(text));
    }

    @Test
    void commonParse_manyUnclosedLoraTags_finishesQuickly() {
        String text = "<lora:x".repeat(SIZE / 7);
        assertTimeoutPreemptively(BUDGET, () -> new CommonStrategy().parse(text));
    }
}

package com.nilsson.metadataviewer.service.strategy;

import org.junit.jupiter.api.Test;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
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

    @Test
    void commonParse_manyUnclosedCivitaiBlocks_finishesQuickly() {
        String text = "p\nSteps: 20, " + "Civitai resources: [ Civitai metadata: { ".repeat(SIZE / 40);
        assertTimeoutPreemptively(BUDGET, () -> new CommonStrategy().parse(text));
    }

    @Test
    void comfyParse_manyUnclosedLoraTags_finishesQuickly() {
        String prompt = "<lora:a".repeat(SIZE / 7);
        assertTimeoutPreemptively(BUDGET, () -> comfyLoras(prompt));
    }

    @Test
    void comfyLoraTags_keepNameAndStrengthNextToUnclosedOnes() {
        assertEquals(comfyLoras("<lora:one:0.5> <lora:two> <lora:three:0.7:0.9>"),
                comfyLoras("<lora:one:0.5>, text <lora:two>, <lora:three:0.7:0.9> <lora:unclosed"));
    }

    private String comfyLoras(String prompt) {
        JsonNode root = new ObjectMapper().valueToTree(Map.of("nodes", List.of(Map.of(
                "id", 6, "type", "CLIPTextEncode", "widgets_values", List.of(prompt), "mode", 0))));
        Map<String, String> results = new HashMap<>();
        new ComfyUIStrategy().extract("nodes", root.get("nodes"), root, results);
        return results.get("Loras");
    }
}

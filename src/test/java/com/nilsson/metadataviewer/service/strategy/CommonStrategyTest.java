package com.nilsson.metadataviewer.service.strategy;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class CommonStrategyTest {

    private final CommonStrategy strategy = new CommonStrategy();

    @Test
    void parse_extractsA1111Params() {
        String text = """
                a photo of a cat
                Negative prompt: blurry, low quality
                Steps: 24, Sampler: DPM++ 2M Karras, CFG scale: 6.5, Seed: 987654321, \
                Size: 768x1152, Model: sd_xl_base_1.0, Model hash: 31e35c80fc, \
                Denoising strength: 0.4, Hires upscale: 2""";

        Map<String, String> result = strategy.parse(text);

        assertEquals("24", result.get("Steps"));
        assertEquals("DPM++ 2M Karras", result.get("Sampler"));
        assertEquals("6.5", result.get("CFG"));
        assertEquals("987654321", result.get("Seed"));
        assertEquals("sd_xl_base_1.0", result.get("Model"));
        assertTrue(result.get("Prompt").contains("a photo of a cat"));
        assertTrue(result.get("Negative").contains("blurry"));
    }

    @Test
    void parse_readsStepsWithoutTrailingSpace() {
        Map<String, String> result = strategy.parse("a cat\nNegative prompt: blurry\nSteps:20, Sampler: Euler, Seed: 5");

        assertEquals("blurry", result.get("Negative"));
        assertEquals("20", result.get("Steps"));
        assertEquals("Euler", result.get("Sampler"));
    }

    @Test
    void parse_readsStepsWithoutTrailingSpaceAndNoNegative() {
        Map<String, String> result = strategy.parse("a cat\nSteps:20, Sampler: Euler, Seed: 5");

        assertEquals("a cat", result.get("Prompt"));
        assertEquals("20", result.get("Steps"));
        assertEquals("Euler", result.get("Sampler"));
    }

    @Test
    void parse_readsModelAndLorasFromCivitaiResources() {
        String text = """
                inksketch, a lively piece of cheese
                Negative prompt:\s
                Steps: 25, Sampler: Undefined, CFG scale: 3.5, Seed: 445954347, Size: 1024x1024, Clip skip: 2, \
                Civitai resources: [{"type":"checkpoint","modelVersionId":691639,"modelName":"FLUX","modelVersionName":"Dev"},\
                {"type":"lora","weight":0.55,"modelVersionId":978472,"modelName":"OB Portrait","modelVersionName":"v2.0"}]""";

        Map<String, String> result = strategy.parse(text);

        assertEquals("FLUX (Dev)", result.get("Model"));
        assertEquals("25", result.get("Steps"));
        assertEquals("1024", result.get("Width"));
        assertTrue(result.get("Loras").contains("<lora:OB Portrait:0.55>"), result.get("Loras"));
    }

    @Test
    void parse_readsParametersAfterJunk() {
        Map<String, String> result = strategy.parse(
                "x\nSteps: 20, junk, :, a:, Sampler: Euler, Size:512x768, Model: a:b, Seed:   7");

        assertEquals("20", result.get("Steps"));
        assertEquals("Euler", result.get("Sampler"));
        assertEquals("512", result.get("Width"));
        assertEquals("768", result.get("Height"));
        assertEquals("a:b", result.get("Model"));
        assertEquals("7", result.get("Seed"));
    }
}

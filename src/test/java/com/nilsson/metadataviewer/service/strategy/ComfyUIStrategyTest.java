package com.nilsson.metadataviewer.service.strategy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class ComfyUIStrategyTest {

    private final ComfyUIStrategy strategy = new ComfyUIStrategy();
    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    void extract_resolvesParamsFromApiSchemaKSampler() throws Exception {
        // Minimal ComfyUI API-schema graph: CLIPTextEncode -> KSampler
        String json = """
                {
                  "1": {
                    "class_type": "CLIPTextEncode",
                    "inputs": { "text": "a neon city at night" }
                  },
                  "2": {
                    "class_type": "KSampler",
                    "inputs": {
                      "seed": 123456789,
                      "steps": 30,
                      "cfg": 7.5,
                      "sampler_name": "dpmpp_2m",
                      "scheduler": "karras",
                      "positive": ["1", 0]
                    }
                  }
                }
                """;

        JsonNode root = mapper.readTree(json);
        Map<String, String> results = new HashMap<>();

        Iterator<Map.Entry<String, JsonNode>> fields = root.fields();
        while (fields.hasNext()) {
            Map.Entry<String, JsonNode> nodeEntry = fields.next();
            JsonNode node = nodeEntry.getValue();
            Iterator<Map.Entry<String, JsonNode>> nodeFields = node.fields();
            while (nodeFields.hasNext()) {
                Map.Entry<String, JsonNode> field = nodeFields.next();
                strategy.extract(field.getKey(), field.getValue(), node, results);
            }
        }

        assertEquals("30", results.get("Steps"));
        assertEquals("7.5", results.get("CFG"));
        assertEquals("dpmpp_2m", results.get("Sampler"));
    }

    @Test
    void extract_storesWorkflowNegativePromptUnderNegative() throws Exception {
        // Workflow-only image (UI nodes/links, no API graph). The UI reads "Negative" only.
        String json = """
                {
                  "nodes": [
                    { "id": 6, "type": "CLIPTextEncode", "widgets_values": ["A beautiful galaxy, nebula, stars"], "mode": 0 },
                    { "id": 7, "type": "CLIPTextEncode", "widgets_values": ["blurry, lowres, watermark"], "mode": 0 },
                    {
                      "id": 3,
                      "type": "KSampler",
                      "inputs": [
                        { "name": "positive", "type": "CONDITIONING", "link": 1 },
                        { "name": "negative", "type": "CONDITIONING", "link": 2 }
                      ],
                      "widgets_values": [12345678, "randomize", 20, 7.0, "euler", "normal", 1.0],
                      "mode": 0
                    }
                  ],
                  "links": [
                    [1, 6, 0, 3, 0, "CONDITIONING"],
                    [2, 7, 0, 3, 1, "CONDITIONING"]
                  ]
                }
                """;
        JsonNode root = mapper.readTree(json);
        Map<String, String> results = new HashMap<>();

        strategy.extract("nodes", root.get("nodes"), root, results);

        assertEquals("A beautiful galaxy, nebula, stars", results.get("Prompt"));
        assertEquals("blurry, lowres, watermark", results.get("Negative"));
        assertFalse(results.containsKey("Negative Prompt"));
    }
}

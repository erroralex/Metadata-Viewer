package com.nilsson.metadataviewer.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Holds the parsers to their recorded output, so a change to them cannot silently alter what
 * existing images show. The samples are synthetic raw metadata strings.
 * <p>
 * If a change in output is intended, update the affected lines of {@code golden/metadata.jsonl}, or
 * record everything again with {@code mvn test -Dtest=RecordedMetadataTest -Dgolden.record=true}
 * and review the diff.
 */
class RecordedMetadataTest {

    private static final Path RECORDINGS = Path.of("src/test/resources/golden/metadata.jsonl");

    /** The text after this prefix comes from the JSON library and may differ between versions. */
    private static final String JSON_ERROR = "Error parsing JSON: ";

    private final ObjectMapper mapper = new ObjectMapper();
    private final MetadataService service = new MetadataService();

    @Test
    @DisplayName("Parser output matches the recordings")
    void parsersMatchRecordedOutput() throws IOException {
        List<String> lines = Files.readAllLines(RECORDINGS, StandardCharsets.UTF_8);
        if (Boolean.getBoolean("golden.record")) {
            recordOutputs(lines);
            return;
        }

        List<String> differences = new ArrayList<>();
        for (String line : lines) {
            JsonNode recording = mapper.readTree(line);
            Map<String, String> expected = mapper.convertValue(recording.get("parsed"), new TypeReference<>() {
            });
            compare(recording.get("sample").asText(), expected, parse(recording.path("raw").asText("")), differences);
        }

        assertTrue(lines.size() > 250, "Only " + lines.size() + " recordings");
        assertEquals("", String.join("\n", differences));
    }

    private void recordOutputs(List<String> lines) throws IOException {
        List<String> recorded = new ArrayList<>();
        for (String line : lines) {
            JsonNode recording = mapper.readTree(line);
            Map<String, Object> entry = new TreeMap<>();
            entry.put("sample", recording.get("sample").asText());
            entry.put("raw", recording.path("raw").asText(""));
            entry.put("parsed", new TreeMap<>(parse(recording.path("raw").asText(""))));
            recorded.add(mapper.writeValueAsString(entry));
        }
        Files.write(RECORDINGS, recorded, StandardCharsets.UTF_8);
    }

    private Map<String, String> parse(String raw) {
        try {
            return service.processRawMetadata(raw);
        } catch (Exception e) {
            return Map.of("error", e.getClass().getSimpleName() + ": " + e.getMessage());
        }
    }

    private void compare(String sample, Map<String, String> expected, Map<String, String> actual,
                         List<String> differences) {
        TreeSet<String> names = new TreeSet<>(expected.keySet());
        names.addAll(actual.keySet());
        for (String name : names) {
            String before = comparable(expected.get(name));
            String after = comparable(actual.get(name));
            if (!Objects.equals(before, after)) {
                differences.add(sample + " " + name + ": recorded " + before + ", now " + after);
            }
        }
    }

    private String comparable(String value) {
        return value != null && value.contains(JSON_ERROR) ? JSON_ERROR : value;
    }
}

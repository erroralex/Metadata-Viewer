package com.nilsson.metadataviewer.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Reads real images from a local folder and holds their extracted metadata to what was recorded.
 * The images are not ours to publish, so the folder and the recording are gitignored and the test is
 * skipped where the folder is absent (as in CI).
 * <p>
 * The folder is {@code test-images/} at the repository root, or whatever {@code -Dimages.dir} names. The
 * recording is always {@code test-images/recorded.json}, so a folder of someone's output is never written to.
 * After adding images, or after an intended change in parser output, record again with
 * {@code mvn test -Dtest=LocalImagesTest -Dimages.dir=D:\AI\Output -Dimages.record=true}.
 */
class LocalImagesTest {

    private static final File FOLDER = new File(System.getProperty("images.dir", "test-images"));
    private static final File RECORDED = new File("test-images/recorded.json");

    private final ObjectMapper mapper = new ObjectMapper().enable(SerializationFeature.INDENT_OUTPUT);
    private final MetadataService service = new MetadataService();

    @Test
    @DisplayName("Local images keep their recorded metadata")
    void localImagesMatchRecordings() throws IOException {
        File[] images = FOLDER.listFiles((dir, name) -> name.toLowerCase().matches(".*\\.(png|jpe?g|webp)"));
        assumeTrue(images != null && images.length > 0, "No images in " + FOLDER.getAbsolutePath());
        Arrays.sort(images, Comparator.comparing(File::getName));

        Map<String, Map<String, String>> actual = new TreeMap<>();
        for (File image : images) {
            actual.put(image.getName(), extract(image));
        }

        if (Boolean.getBoolean("images.record")) {
            RECORDED.getParentFile().mkdirs();
            mapper.writeValue(RECORDED, actual);
            return;
        }
        assertTrue(RECORDED.isFile(), "Nothing recorded yet, run with -Dimages.record=true");
        assertEquals("", String.join("\n", compare(actual)));
    }

    private Map<String, String> extract(File image) {
        try {
            Map<String, String> metadata = new TreeMap<>(service.getExtractedData(image));
            metadata.remove("FileSize"); // formatted in the machine's locale
            return metadata;
        } catch (RuntimeException e) {
            return Map.of("error", e.getClass().getSimpleName() + ": " + e.getMessage());
        }
    }

    private List<String> compare(Map<String, Map<String, String>> actual) throws IOException {
        Map<String, Map<String, String>> expected = mapper.readValue(RECORDED, new TypeReference<>() {
        });
        List<String> differences = new ArrayList<>();
        TreeSet<String> files = new TreeSet<>(expected.keySet());
        files.addAll(actual.keySet());
        for (String file : files) {
            Map<String, String> before = expected.getOrDefault(file, Map.of());
            Map<String, String> after = actual.getOrDefault(file, Map.of());
            TreeSet<String> names = new TreeSet<>(before.keySet());
            names.addAll(after.keySet());
            for (String name : names) {
                if (!Objects.equals(before.get(name), after.get(name))) {
                    differences.add(file + " " + name + ": recorded " + before.get(name) + ", now " + after.get(name));
                }
            }
        }
        return differences;
    }
}

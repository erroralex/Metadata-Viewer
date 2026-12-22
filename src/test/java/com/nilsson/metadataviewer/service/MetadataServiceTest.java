package com.nilsson.metadataviewer.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageTypeSpecifier;
import javax.imageio.ImageWriter;
import javax.imageio.metadata.IIOMetadata;
import javax.imageio.metadata.IIOMetadataNode;
import javax.imageio.stream.ImageOutputStream;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class MetadataServiceTest {

    private final MetadataService service = new MetadataService();

    @Test
    void getExtractedData_throwsForMissingFile() {
        File missing = new File("does-not-exist.png");
        assertThrows(MetadataExtractionException.class, () -> service.getExtractedData(missing));
    }

    @Test
    void processRawMetadata_handlesNullRawData() {
        Map<String, String> result = service.processRawMetadata(null);
        assertEquals("No metadata found in this image.", result.get("Prompt"));
    }

    @Test
    void processRawMetadata_detectsA1111TextBlock(@TempDir Path tempDir) {
        String raw = "a cat on a windowsill\nSteps: 15, Sampler: Euler a, CFG scale: 6, Seed: 1";
        Map<String, String> result = service.processRawMetadata(raw);

        assertEquals("A1111 / Forge", result.get("Software"));
        assertEquals("15", result.get("Steps"));
    }

    @Test
    void getRawMetadata_readsUnicodeCommentsInEitherByteOrder(@TempDir Path folder) throws IOException {
        String text = "a \u201cred\u201d fox, \u72d0, \uD83E\uDD8A\nSteps: 20, Sampler: Euler, Version: 1b";
        for (Charset order : List.of(StandardCharsets.UTF_16BE, StandardCharsets.UTF_16LE)) {
            Path file = folder.resolve(order.name() + ".jpg");
            Files.write(file, jpegWithComment(text.getBytes(order)));

            assertEquals(text, service.getRawMetadata(file.toFile()), order.name());
        }
    }

    /** A JPEG whose only content is an EXIF UserComment marked as UNICODE. */
    private static byte[] jpegWithComment(byte[] encoded) throws IOException {
        byte[] name = "UNICODE\0".getBytes(StandardCharsets.US_ASCII);
        ByteBuffer exif = ByteBuffer.allocate(44 + name.length + encoded.length);
        exif.put("MM".getBytes(StandardCharsets.US_ASCII)).putShort((short) 42).putInt(8);
        // The main directory points to the EXIF directory, which holds the comment.
        exif.putShort((short) 1).putShort((short) 0x8769).putShort((short) 4).putInt(1).putInt(26).putInt(0);
        exif.putShort((short) 1).putShort((short) 0x9286).putShort((short) 7)
                .putInt(name.length + encoded.length).putInt(44).putInt(0);
        exif.put(name).put(encoded);

        ByteArrayOutputStream file = new ByteArrayOutputStream();
        file.write(new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE1});
        file.write(ByteBuffer.allocate(2).putShort((short) (exif.capacity() + 8)).array());
        file.write("Exif\0\0".getBytes(StandardCharsets.US_ASCII));
        file.write(exif.array());
        file.write(new byte[]{(byte) 0xFF, (byte) 0xD9});
        return file.toByteArray();
    }

    @Test
    void getRawMetadata_leavesPngChunkNameOutOfA1111Prompt(@TempDir Path folder) throws IOException {
        Path png = folder.resolve("a1111.png");
        writePngWithText(png, "parameters", "a red apple\nNegative prompt: blur\nSteps: 20, Sampler: Euler a");

        assertTrue(service.getRawMetadata(png.toFile()).startsWith("a red apple"), service.getRawMetadata(png.toFile()));
        assertEquals("a red apple", service.getExtractedData(png.toFile()).get("Prompt"));
    }

    private static void writePngWithText(Path file, String keyword, String text) throws IOException {
        BufferedImage image = new BufferedImage(8, 8, BufferedImage.TYPE_INT_RGB);
        ImageWriter writer = ImageIO.getImageWritersByFormatName("png").next();
        IIOMetadata metadata = writer.getDefaultImageMetadata(new ImageTypeSpecifier(image), null);
        IIOMetadataNode entry = new IIOMetadataNode("tEXtEntry");
        entry.setAttribute("keyword", keyword);
        entry.setAttribute("value", text);
        IIOMetadataNode chunk = new IIOMetadataNode("tEXt");
        chunk.appendChild(entry);
        IIOMetadataNode root = new IIOMetadataNode(metadata.getNativeMetadataFormatName());
        root.appendChild(chunk);
        metadata.mergeTree(metadata.getNativeMetadataFormatName(), root);

        try (ImageOutputStream out = ImageIO.createImageOutputStream(file.toFile())) {
            writer.setOutput(out);
            writer.write(new IIOImage(image, null, metadata));
        } finally {
            writer.dispose();
        }
    }
}

package com.chikitsaspace.aiservice.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class TextChunkerTest {
    @Test
    void splitsTextIntoBoundedChunksWithConfiguredOverlap() {
        TextChunker chunker = new TextChunker(10, 2);

        List<String> chunks = chunker.split("abcdefghijklmnopqrstuvwxyz");

        assertEquals(3, chunks.size());
        assertTrue(chunks.stream().allMatch(chunk -> chunk.length() <= 10));
        assertEquals(chunks.get(0).substring(8), chunks.get(1).substring(0, 2));
    }

    @Test
    void returnsNoChunksForBlankText() {
        assertEquals(List.of(), new TextChunker(10, 2).split("   "));
    }

    @Test
    void rejectsInvalidChunkSettings() {
        assertThrows(IllegalArgumentException.class, () -> new TextChunker(10, 10));
    }
}

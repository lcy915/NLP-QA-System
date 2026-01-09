package com.utar.nlpqa.nlp;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for RetrievedParagraph focusing on content, relevance score, and similarity.
 */
class RetrievedParagraphTest {

    @Test
    void testGetContentAndRelevanceScore() {
        RetrievedParagraph paragraph = new RetrievedParagraph(
                "This is a sample content",
                "Sample snippet",
                0.85f,
                "source.pdf",
                "http://example.com",
                1,
                "Sample Document",
                "Introduction",
                null
        );

        assertEquals("This is a sample content", paragraph.getContent(),
                "getContent() should return the content string");
        assertEquals(0.85f, paragraph.getRelevanceScore(), 0.0001,
                "getRelevanceScore() should return the correct score");
    }

    @Test
    void testGetAndSetSimilarity() {
        RetrievedParagraph paragraph = new RetrievedParagraph(
                "Another test content",
                "Snippet",
                0.5f,
                null, null, 0,
                null, null, null
        );

        assertNull(paragraph.getSimilarity(), "Similarity should be null by default");

        paragraph.setSimilarity(0.75);
        assertNotNull(paragraph.getSimilarity(), "Similarity should not be null after setting");
        assertEquals(0.75, paragraph.getSimilarity(), 0.0001,
                "getSimilarity() should return the value set by setSimilarity()");
    }

    @Test
    void testAlternateConstructorDefaults() {
        RetrievedParagraph paragraph = new RetrievedParagraph("Content only", "Snippet", 0.4);

        assertEquals("Content only", paragraph.getContent());
        assertEquals(0.4f, paragraph.getRelevanceScore(), 0.0001);
        assertNull(paragraph.getSimilarity(), "Similarity should be null by default with alternate constructor");
    }
}

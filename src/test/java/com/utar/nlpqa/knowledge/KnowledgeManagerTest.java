package com.utar.nlpqa.knowledge;

import com.utar.nlpqa.reranker.SemanticReranker;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for KnowledgeManager using mocks.
 */
public class KnowledgeManagerTest {

    private LocalKnowledgeBase mockLocalKB;
    private WikipediaConnector mockWiki;
    private SemanticReranker mockReranker;
    private KnowledgeManager knowledgeManager;

    @BeforeEach
    void setup() {
        mockLocalKB = mock(LocalKnowledgeBase.class);
        mockWiki = mock(WikipediaConnector.class);
        mockReranker = mock(SemanticReranker.class);

        // Use the special constructor with mocks
        knowledgeManager = new KnowledgeManager(mockLocalKB, mockWiki, mockReranker);
    }

    @Test
    void testGetLocalKnowledgeBaseReturnsMock() {
        assertSame(mockLocalKB, knowledgeManager.getLocalKnowledgeBase(),
                "Should return the mocked LocalKnowledgeBase");
    }

    @Test
    void testGetRerankerReturnsMock() {
        assertSame(mockReranker, knowledgeManager.getReranker(),
                "Should return the mocked SemanticReranker");
    }

    @Test
    void testNoNullsReturned() {
        assertNotNull(knowledgeManager.getLocalKnowledgeBase(), "LocalKnowledgeBase should not be null");
        assertNotNull(knowledgeManager.getReranker(), "Reranker should not be null");
    }
}

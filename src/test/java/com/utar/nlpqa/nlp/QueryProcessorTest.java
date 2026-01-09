package com.utar.nlpqa.nlp;

import com.utar.nlpqa.knowledge.KnowledgeManager;
import com.utar.nlpqa.nlp.models.ProcessedQuery;
import com.utar.nlpqa.reranker.SemanticReranker;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for QueryProcessor
 */
class QueryProcessorTest {

    private NLPPipeline nlpPipelineMock;
    private QueryProcessor queryProcessor;

    @BeforeEach
    void setup() {
        nlpPipelineMock = mock(NLPPipeline.class);
        KnowledgeManager mockKM = mock(KnowledgeManager.class);
        SemanticReranker mockReranker = mock(SemanticReranker.class);

        when(nlpPipelineMock.annotate(anyString()))
                .thenAnswer(invocation -> {
                    String input = invocation.getArgument(0, String.class);
                    ProcessedQuery pq = new ProcessedQuery();
                    pq.setOriginalText(input);
                    pq.setTokens(input.isBlank() ? List.of() : List.of(input.split("\\s+")));

                    // Add some fake weighted terms for testing
                    if (!input.isBlank()) {
                        pq.addWeightedTerm("natural language processing", 3.0);
                        pq.addWeightedTerm("processing", 1.0);
                    }

                    return pq;
                });

        queryProcessor = new QueryProcessor(nlpPipelineMock, mockKM, mockReranker);
    }

    @Test
    void testProcessReturnsProcessedQuery() {
        String input = "What is software engineering?";
        ProcessedQuery pq = queryProcessor.process(input);

        assertNotNull(pq, "ProcessedQuery should not be null");
        assertEquals(input, pq.getOriginalText(), "Original text should match input");
        assertFalse(pq.getTokens().isEmpty(), "Tokens should not be empty");
    }

    @Test
    void testProcessHandlesEmptyInput() {
        ProcessedQuery pq = queryProcessor.process(" ");
        assertNotNull(pq, "ProcessedQuery should not be null");
        assertTrue(pq.getTokens().isEmpty(), "Tokens should be empty for blank input");
    }

    @Test
    void testProcessGeneratesWeightedTerms() {
        String input = "Natural Language Processing";
        ProcessedQuery pq = queryProcessor.process(input);

        assertNotNull(pq.getWeightedTerms(), "Weighted terms should not be null");
        boolean hasWeighted = pq.getWeightedTerms().size() > 0;
        assertTrue(hasWeighted, "Should have some weighted terms");
    }

    @Test
    void testProcessDelegatesToNLPPipelineAnnotate() {
        String query = "test query";
        queryProcessor.process(query);

        verify(nlpPipelineMock, times(1)).annotate(query);
    }
}

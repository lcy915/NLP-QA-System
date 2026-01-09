package com.utar.nlpqa;

import com.utar.nlpqa.knowledge.KnowledgeManager;
import com.utar.nlpqa.knowledge.LocalKnowledgeBase;
import com.utar.nlpqa.nlp.NLPPipeline;
import com.utar.nlpqa.nlp.QueryProcessor;
import com.utar.nlpqa.nlp.RetrievedParagraph;
import com.utar.nlpqa.nlp.models.ProcessedQuery;
import com.utar.nlpqa.reranker.SemanticReranker;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

public class NLPControllerTest {

    private NLPController controller;
    private LocalKnowledgeBase mockKB;
    private QueryProcessor mockQueryProcessor;
    private NLPPipeline mockPipeline;

    @BeforeEach
    public void setUp() throws Exception {
        // Mocks
        mockPipeline = Mockito.mock(NLPPipeline.class);
        KnowledgeManager mockManager = Mockito.mock(KnowledgeManager.class);
        mockKB = Mockito.mock(LocalKnowledgeBase.class);
        mockQueryProcessor = Mockito.mock(QueryProcessor.class);

        // Fake reranker
        SemanticReranker mockReranker = Mockito.mock(SemanticReranker.class);

        // Setup KnowledgeManager behavior
        when(mockManager.getLocalKnowledgeBase()).thenReturn(mockKB);
        when(mockManager.getReranker()).thenReturn(mockReranker);

        // We must inject QueryProcessor manually into NLPController
        // easiest way: subclass NLPController to override the constructor
        controller = new NLPController(mockPipeline, mockManager) {
            {
                // overwrite the private field
                try {
                    java.lang.reflect.Field qpField =
                            NLPController.class.getDeclaredField("queryProcessor");
                    qpField.setAccessible(true);
                    qpField.set(this, mockQueryProcessor);
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            }
        };

        // ProcessedQuery dummy
        ProcessedQuery fakePQ = new ProcessedQuery();
        fakePQ.setOriginalText("test query");
        fakePQ.addWeightedTerm("test", 1.0);

        when(mockQueryProcessor.process(any(String.class))).thenReturn(fakePQ);

        // Fake results
        RetrievedParagraph para1 = new RetrievedParagraph("This is test paragraph 1", "src1", 0.8);
        RetrievedParagraph para2 = new RetrievedParagraph("This is test paragraph 2", "src2", 0.6);

        List<RetrievedParagraph> baseline = List.of(para1, para2);
        List<RetrievedParagraph> enhanced = List.of(para1);

        // Mock KB retrieval
        when(mockKB.searchWithReranking(any(ProcessedQuery.class), Mockito.eq(5), Mockito.eq(false)))
                .thenReturn(baseline);
        when(mockKB.searchWithReranking(any(ProcessedQuery.class), Mockito.eq(5), Mockito.eq(true)))
                .thenReturn(enhanced);
    }

    @Test
    public void testRetrieveWithComparisonReturnsResults() {
        Map<String, List<RetrievedParagraph>> results =
                controller.retrieveWithComparison("test query", 5);

        assertNotNull(results);
        assertTrue(results.containsKey("baseline"));
        assertTrue(results.containsKey("enhanced"));
        assertEquals(2, results.get("baseline").size());
        assertEquals(1, results.get("enhanced").size());
    }

    @Test
    public void testDeduplicate() throws Exception {
        // Access private method with reflection
        java.lang.reflect.Method dedupMethod = NLPController.class.getDeclaredMethod("deduplicate", List.class);
        dedupMethod.setAccessible(true);

        RetrievedParagraph p1 = new RetrievedParagraph("Duplicate", "src1", 0.8);
        RetrievedParagraph p2 = new RetrievedParagraph("Duplicate", "src2", 0.6);
        RetrievedParagraph p3 = new RetrievedParagraph("Unique", "src3", 0.9);

        List<RetrievedParagraph> deduped =
                (List<RetrievedParagraph>) dedupMethod.invoke(controller, List.of(p1, p2, p3));

        assertEquals(2, deduped.size());
    }

    @Test
    public void testComputeMAP() throws Exception {
        java.lang.reflect.Method computeMap = NLPController.class.getDeclaredMethod("computeMAP", Map.class);
        computeMap.setAccessible(true);

        Map<String, Double> apMap = new HashMap<>();
        apMap.put("q1", 0.5);
        apMap.put("q2", 0.9);

        double result = (double) computeMap.invoke(controller, apMap);
        assertEquals(0.7, result, 0.0001);
    }
}

package com.utar.nlpqa.nlp.models;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for ProcessedQuery focusing only on methods actually used.
 */
class ProcessedQueryTest {

    @Test
    void testSetAndGetOriginalText() {
        ProcessedQuery pq = new ProcessedQuery();
        pq.setOriginalText("What is Software Engineering?");
        assertEquals("What is Software Engineering?", pq.getOriginalText(),
                "Original text should match the value set");
    }

    @Test
    void testTokensAndLemmas() {
        ProcessedQuery pq = new ProcessedQuery();
        pq.setTokens(List.of("What", "is", "software", "engineering"));
        pq.setLemmas(List.of("what", "be", "software", "engineering"));

        assertEquals(4, pq.getTokens().size(), "Tokens should contain 4 elements");
        assertTrue(pq.getLemmas().contains("software"), "Lemmas should contain 'software'");
    }

    @Test
    void testNamedEntitiesAndFilteredTokens() {
        ProcessedQuery pq = new ProcessedQuery();
        pq.setNamedEntities(List.of("UTAR (ORG)", "Malaysia (LOC)"));
        pq.setFilteredTokens(List.of("utar", "university", "malaysia"));

        assertTrue(pq.getNamedEntities().get(0).contains("UTAR"),
                "Named entities should contain UTAR");
        assertEquals("utar university malaysia", pq.getFilteredQuestion(),
                "Filtered question should join filtered tokens");
    }

    @Test
    void testWeightedTermsAddAndRetrieve() {
        ProcessedQuery pq = new ProcessedQuery();
        pq.addWeightedTerm("software", 1.0);
        pq.addWeightedTerm("software engineering", 3.0);

        Map<String, Double> weighted = pq.getWeightedTerms();
        assertTrue(weighted.containsKey("software engineering"), "Weighted terms should contain multi-word term");
        assertTrue(weighted.get("software engineering") > weighted.get("software"),
                "Multi-word term weight should be greater than single word weight");
    }

    @Test
    void testSemanticVectorSetAndGet() {
        ProcessedQuery pq = new ProcessedQuery();
        double[] vector = {0.1, 0.2, 0.3};
        pq.setSemanticVector(vector);

        assertNotNull(pq.getSemanticVector(), "Semantic vector should not be null after setting");
        assertEquals(3, pq.getSemanticVector().length, "Semantic vector should have 3 elements");
    }

    @Test
    void testExpandedTermsSetAndGet() {
        ProcessedQuery pq = new ProcessedQuery();
        pq.setExpandedTerms(List.of("definition of software engineering", "software engineering types"));

        assertEquals(2, pq.getExpandedTerms().size(), "Expanded terms should contain 2 items");
        assertTrue(pq.getExpandedTerms().get(0).contains("definition"),
                "Expanded terms should contain definition variant");
    }

    @Test
    void testToStringDoesNotThrow() {
        ProcessedQuery pq = new ProcessedQuery();
        pq.setOriginalText("Sample");
        pq.setTokens(List.of("Sample"));
        pq.addWeightedTerm("sample", 1.0);

        assertDoesNotThrow(pq::toString, "toString() should not throw exceptions");
        assertTrue(pq.toString().contains("Sample"), "toString() should include original text");
    }
}

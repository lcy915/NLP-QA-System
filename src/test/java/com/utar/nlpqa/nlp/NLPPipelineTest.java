package com.utar.nlpqa.nlp;

import com.utar.nlpqa.nlp.models.ProcessedQuery;
import com.utar.nlpqa.reranker.SemanticReranker;
import edu.stanford.nlp.pipeline.StanfordCoreNLP;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Properties;

import static org.junit.jupiter.api.Assertions.*;

class NLPPipelineTest {

    private NLPPipeline nlpPipeline;

    @BeforeEach
    void setUp() {
        // Set up a minimal CoreNLP pipeline for tests
        Properties props = new Properties();
        props.setProperty("annotators", "tokenize,ssplit,pos,lemma,ner,depparse");
        StanfordCoreNLP pipeline = new StanfordCoreNLP(props);

        // Use a mocked or lightweight SemanticReranker (null for now)
        SemanticReranker reranker = null;

        nlpPipeline = new NLPPipeline(pipeline, reranker);
    }

    @Test
    void testAnnotateExtractsTokens() {
        ProcessedQuery pq = nlpPipeline.annotate("What is Software Engineering?");
        assertNotNull(pq, "ProcessedQuery should not be null");
        assertFalse(pq.getTokens().isEmpty(), "Tokens should not be empty");
        assertTrue(pq.getTokens().contains("Software") || pq.getTokens().contains("software"));
    }

    @Test
    void testAnnotateExtractsLemmas() {
        ProcessedQuery pq = nlpPipeline.annotate("Developing applications involves coding.");
        assertNotNull(pq.getLemmas());
        assertTrue(pq.getLemmas().contains("develop"), "Lemmas should contain 'develop'");
    }

    @Test
    void testAnnotateExtractsNamedEntities() {
        ProcessedQuery pq = nlpPipeline.annotate("UTAR is a university in Malaysia.");
        assertNotNull(pq.getNamedEntities());
        assertTrue(pq.getNamedEntities().stream().anyMatch(ne -> ne.toLowerCase().contains("utar")),
                "Named entities should include UTAR");
    }

    @Test
    void testAnnotateMultiWordPhrasesWeightedHigher() {
        ProcessedQuery pq = nlpPipeline.annotate("Natural Language Processing is a field of AI.");
        double multiWordWeight = pq.getWeightedTerms().getOrDefault("natural language processing", 0.0);
        double singleWordWeight = pq.getWeightedTerms().getOrDefault("processing", 0.0);
        assertTrue(multiWordWeight > singleWordWeight,
                "Multi-word terms should have higher weight than single terms");
    }

    @Test
    void testExpandSearchTermsGeneratesVariations() {
        // directly test private expandSearchTerms through annotation
        ProcessedQuery pq = nlpPipeline.annotate("Artificial Intelligence");
        assertTrue(pq.getExpandedTerms().stream()
                        .anyMatch(t -> t.contains("definition of artificial intelligence")),
                "Expanded terms should include definition variants");
        assertTrue(pq.getExpandedTerms().stream().anyMatch(t -> t.contains("artificial intelligences")),
                "Expanded terms should include plural variant");
    }

    @Test
    void testAnnotateHandlesEmptyInputGracefully() {
        ProcessedQuery pq = nlpPipeline.annotate("");
        assertNotNull(pq);
        assertTrue(pq.getTokens().isEmpty(), "Tokens should be empty for empty input");
    }
}

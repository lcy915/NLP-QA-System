package com.utar.nlpqa.knowledge;

import com.utar.nlpqa.nlp.RetrievedParagraph;
import com.utar.nlpqa.nlp.models.ProcessedQuery;
import com.utar.nlpqa.reranker.SemanticReranker;
import org.apache.lucene.document.Document;
import org.apache.lucene.index.IndexReader;
import org.apache.lucene.search.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class LocalKnowledgeBaseTest {

    private IndexReader mockReader;
    private IndexSearcher mockSearcher;
    private SemanticReranker mockReranker;
    private WikipediaConnector mockWiki;
    private LocalKnowledgeBase localKnowledgeBase;

    @BeforeEach
    void setup() {
        mockReader = mock(IndexReader.class);
        mockSearcher = mock(IndexSearcher.class);
        mockReranker = mock(SemanticReranker.class);
        mockWiki = mock(WikipediaConnector.class);

        // Use test constructor with mocks
        localKnowledgeBase = new LocalKnowledgeBase(mockReader, mockSearcher, mockReranker, mockWiki);
    }

    @Test
    void testSearchWithRerankingReturnsBaselineResults() throws Exception {
        // Mock a Lucene doc result
        Document doc = new Document();
        doc.add(new org.apache.lucene.document.TextField("contents", "This is a test paragraph.", org.apache.lucene.document.Field.Store.YES));
        doc.add(new org.apache.lucene.document.StoredField("filename", "test.pdf"));

        ScoreDoc scoreDoc = new ScoreDoc(1, 1.0f);
        TopDocs topDocs = new TopDocs(
                new TotalHits(1, TotalHits.Relation.EQUAL_TO),
                new ScoreDoc[]{scoreDoc}
        );

        when(mockSearcher.search(any(Query.class), anyInt())).thenReturn(topDocs);
        when(mockSearcher.doc(1)).thenReturn(doc);

        // ProcessedQuery with some weighted terms
        ProcessedQuery pq = new ProcessedQuery();
        pq.addWeightedTerm("test", 1.0);

        List<RetrievedParagraph> results = localKnowledgeBase.searchWithReranking(pq, 5, false);

        assertNotNull(results, "Results should not be null");
        assertFalse(results.isEmpty(), "Results should not be empty");
        assertEquals("This is a test paragraph.", results.get(0).getContent());
    }

    @Test
    void testSearchWithRerankingEnhancedCallsReranker() throws Exception {
        // Mock Lucene doc
        Document doc = new Document();
        doc.add(new org.apache.lucene.document.TextField(
                "contents", "Natural language processing is a field.", org.apache.lucene.document.Field.Store.YES));
        doc.add(new org.apache.lucene.document.StoredField("filename", "nlp.pdf"));

        ScoreDoc scoreDoc = new ScoreDoc(1, 1.0f);
        TopDocs topDocs = new TopDocs(
                new TotalHits(1, TotalHits.Relation.EQUAL_TO),
                new ScoreDoc[]{scoreDoc}
        );

        when(mockSearcher.search(any(Query.class), anyInt())).thenReturn(topDocs);
        when(mockSearcher.doc(1)).thenReturn(doc);

        // Mock reranker similarity
        when(mockReranker.computeSemanticSimilarity(any(), anyString())).thenReturn(0.9);

        // Mock vectorizer inside reranker
        var mockVectorizer = mock(com.utar.nlpqa.reranker.Vectorizer.class);
        when(mockVectorizer.getSentenceVector(anyString()))
                .thenReturn(org.nd4j.linalg.factory.Nd4j.create(new double[]{0.1, 0.2}));
        when(mockReranker.getVectorizer()).thenReturn(mockVectorizer);

        // Prepare query
        ProcessedQuery pq = new ProcessedQuery();
        pq.addWeightedTerm("natural language processing", 3.0);
        pq.setSemanticVector(new double[]{0.1, 0.2}); // triggers reranker

        List<RetrievedParagraph> results = localKnowledgeBase.searchWithReranking(pq, 5, true);

        assertNotNull(results);
        assertFalse(results.isEmpty(), "Results should not be empty");
        verify(mockReranker, atLeastOnce()).computeSemanticSimilarity(any(), anyString());
    }

    @Test
    void testSearchWithRerankingHandlesNoTermsGracefully() {
        ProcessedQuery pq = new ProcessedQuery();
        List<RetrievedParagraph> results = localKnowledgeBase.searchWithReranking(pq, 5, false);
        assertNotNull(results);
        assertTrue(results.isEmpty(), "Should return empty list for no query terms");
    }

    @Test
    void testSearchWithRerankingAddsWikipediaFallback() throws Exception {
        // Mock Lucene to return no docs
        TopDocs emptyTopDocs = new TopDocs(
                new TotalHits(0, TotalHits.Relation.EQUAL_TO),
                new ScoreDoc[] {}
        );
        when(mockSearcher.search(any(Query.class), anyInt())).thenReturn(emptyTopDocs);

        // Stub WikipediaConnector to return dummy wiki text
        when(mockWiki.search(anyString())).thenReturn("Dummy Wikipedia content");

        ProcessedQuery pq = new ProcessedQuery();
        pq.addWeightedTerm("artificial intelligence", 3.0);

        // Call searchWithReranking in enhanced mode
        List<RetrievedParagraph> results = localKnowledgeBase.searchWithReranking(pq, 5, true);

        verify(mockWiki, atLeastOnce()).search(anyString());

        boolean hasWiki = results.stream().anyMatch(r ->
                "Wikipedia".equals(r.getSourceFilename())
                        || (r.getSourceUrl() != null && r.getSourceUrl().contains("wikipedia.org")));

        assertTrue(hasWiki, "Results should contain a Wikipedia fallback paragraph");
    }
}

package com.utar.nlpqa.knowledge;

import com.utar.nlpqa.reranker.SemanticReranker;

import java.io.IOException;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Manages access to the local knowledge base and Wikipedia.
 */
public class KnowledgeManager {
    private static final Logger LOGGER = Logger.getLogger(KnowledgeManager.class.getName());

    private final LocalKnowledgeBase localKnowledgeBase;
    private final WikipediaConnector wikipediaConnector;
    private final SemanticReranker reranker;

    /**
     * Constructs the KnowledgeManager with semantic reranking enabled by default.
     */
    public KnowledgeManager(String indexPath, String word2VecModelPath) throws IOException {
        this(indexPath, word2VecModelPath, true);
    }

    /**
     * Constructs the KnowledgeManager with optional semantic reranking.
     */
    public KnowledgeManager(String indexPath, String word2VecModelPath, boolean enableReranking) throws IOException {
        this.wikipediaConnector = new WikipediaConnector();

        SemanticReranker loadedReranker = null;
        if (enableReranking) {
            try {
                loadedReranker = new SemanticReranker(word2VecModelPath);
                LOGGER.info("SemanticReranker initialized successfully.");
            } catch (Exception e) {
                LOGGER.log(Level.WARNING, "Failed to initialize SemanticReranker. Falling back to TF-IDF only.", e);
            }
        }

        this.reranker = loadedReranker;
        this.localKnowledgeBase = new LocalKnowledgeBase(indexPath, this.reranker, this.wikipediaConnector);
    }

    // Extra constructor for testing with mocks:
    KnowledgeManager(LocalKnowledgeBase mockLocalKB, WikipediaConnector mockWiki, SemanticReranker mockReranker) {
        this.localKnowledgeBase = mockLocalKB;
        this.wikipediaConnector = mockWiki;
        this.reranker = mockReranker;
    }

    public LocalKnowledgeBase getLocalKnowledgeBase() {
        return localKnowledgeBase;
    }

    public SemanticReranker getReranker() {
        return reranker;
    }

}

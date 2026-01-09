package com.utar.nlpqa.nlp;

import com.utar.nlpqa.knowledge.KnowledgeManager;
import com.utar.nlpqa.nlp.models.ProcessedQuery;
import com.utar.nlpqa.reranker.SemanticReranker;

/**
 * Handles processing user queries
 */
public class QueryProcessor {

    private final NLPPipeline nlpPipeline;
    private final KnowledgeManager knowledgeManager;
    private final SemanticReranker semanticReranker;

    public QueryProcessor(NLPPipeline pipeline, KnowledgeManager knowledgeManager, SemanticReranker reranker) {
        this.nlpPipeline = pipeline;
        this.knowledgeManager = knowledgeManager;
        this.semanticReranker = reranker;
    }

    /**
     * Annotates and processes a user query into a structured format.
     */
    public ProcessedQuery process(String userQuery) {
        return nlpPipeline.annotate(userQuery);
    }

}

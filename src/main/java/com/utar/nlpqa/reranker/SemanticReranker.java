package com.utar.nlpqa.reranker;

import org.deeplearning4j.models.word2vec.Word2Vec;
import org.nd4j.linalg.api.ndarray.INDArray;

import java.util.*;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Collectors;

public class SemanticReranker {

    private static final Logger LOGGER = Logger.getLogger(SemanticReranker.class.getName());

    private final EmbeddingModel embeddingModel;
    private final Vectorizer vectorizer;
    private final Word2Vec word2Vec;

    public SemanticReranker(String modelPath) {
        try {
            this.embeddingModel = new EmbeddingModel(modelPath);
            this.word2Vec = embeddingModel.getModel();
            this.vectorizer = new Vectorizer(word2Vec);
        } catch (Exception e) {
            LOGGER.log(Level.SEVERE, "Failed to load Word2Vec model: " + e.getMessage(), e);
            throw new RuntimeException("Failed to load Word2Vec model: " + e.getMessage(), e);
        }
    }

    /**
     * Expand a term with semantically similar words from the Word2Vec model.
     * Returns a list of topN terms meeting the minSimilarity threshold.
     */
    public List<String> getSimilarTerms(String term, int topN, double minSimilarity) {
        if (term == null || term.isBlank() || word2Vec == null) return List.of();

        try {
            String[] tokens = term.toLowerCase().split("\\s+");
            Set<String> expansions = new LinkedHashSet<>();
            expansions.add(term); // always include the original term

            for (String token : tokens) {
                if (!word2Vec.hasWord(token)) continue;

                Collection<String> candidates = word2Vec.wordsNearest(token, topN * 3);
                for (String candidate : candidates) {
                    double sim = word2Vec.similarity(token, candidate);
                    if (sim >= minSimilarity &&
                            !candidate.equalsIgnoreCase(token) &&
                            candidate.matches("^[a-zA-Z]{3,}$") &&
                            !expansions.contains(candidate)) {
                        expansions.add(candidate);
                    }
                }
            }

            return expansions.stream()
                    .distinct()
                    .sorted((a, b) -> Double.compare(averageSimilarity(tokens, b), averageSimilarity(tokens, a)))
                    .limit(topN)
                    .collect(Collectors.toList());

        } catch (Exception e) {
            LOGGER.log(Level.WARNING, "Error in getSimilarTerms for term: " + term, e);
            return List.of(term); // fallback to original term
        }
    }

    /**
     * Computes semantic similarity between a query and a candidate sentence.
     *
     * @param queryVector precomputed vector of the user query
     * @param sentence candidate sentence to compare
     * @return cosine similarity score (0.0 to 1.0)
     */
    public double computeSemanticSimilarity(INDArray queryVector, String sentence) {
        if (queryVector == null) return 0.0;

        // Convert the sentence to a vector
        INDArray sentenceVector = vectorizer.getSentenceVector(sentence);

        // Compute cosine similarity
        return vectorizer.cosineSimilarity(queryVector, sentenceVector);
    }

    private double averageSimilarity(String[] tokens, String candidate) {
        double totalSim = 0.0;
        int count = 0;
        for (String token : tokens) {
            if (word2Vec.hasWord(token) && word2Vec.hasWord(candidate)) {
                totalSim += word2Vec.similarity(token, candidate);
                count++;
            }
        }
        return count > 0 ? totalSim / count : 0.0;
    }

    public Vectorizer getVectorizer() {
        return vectorizer;
    }
}

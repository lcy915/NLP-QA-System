package com.utar.nlpqa.reranker;

import org.deeplearning4j.models.word2vec.Word2Vec;
import org.nd4j.linalg.api.buffer.DataType;
import org.nd4j.linalg.api.ndarray.INDArray;
import org.nd4j.linalg.factory.Nd4j;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Converts sentences into vector representations using a Word2Vec model,
 * and computes cosine similarity between sentence vectors.
 */
public class Vectorizer {
    private final Word2Vec word2Vec;
    private final Set<String> stopWords;

    /**
     * Constructs a Vectorizer with the given Word2Vec model.
     *
     * @param word2Vec Word2Vec model
     */
    public Vectorizer(Word2Vec word2Vec) {
        this.word2Vec = word2Vec;
        this.stopWords = loadDefaultStopWords(); // optional
    }

    /**
     * Converts a sentence to an average word vector.
     *
     * @param sentence input sentence
     * @return INDArray vector representation
     */
    public INDArray getSentenceVector(String sentence) {
        List<String> tokens = tokenize(sentence);

        List<INDArray> vectors = tokens.stream()
                .filter(word -> word2Vec.hasWord(word) && !stopWords.contains(word))
                .map(word2Vec::getWordVectorMatrix)
                .collect(Collectors.toList());

        if (vectors.isEmpty()) {
            return Nd4j.zeros(word2Vec.lookupTable().layerSize());
        }

        return Nd4j.vstack(vectors).mean(0);
    }

    /**
     * Computes cosine similarity between two vectors.
     *
     * @param vec1 first vector
     * @param vec2 second vector
     * @return cosine similarity score
     */
    public double cosineSimilarity(INDArray vec1, INDArray vec2) {
        // ensure both are DOUBLE
        INDArray v1 = vec1.castTo(DataType.DOUBLE);
        INDArray v2 = vec2.castTo(DataType.DOUBLE);

        double dotProduct = Nd4j.getBlasWrapper().dot(v1, v2);
        double normProduct = v1.norm2Number().doubleValue() * v2.norm2Number().doubleValue();
        return (normProduct == 0.0) ? 0.0 : dotProduct / normProduct;
    }


    /**
     * Tokenizes a sentence into lower-case words without punctuation.
     *
     * @param sentence input text
     * @return list of tokens
     */
    private List<String> tokenize(String sentence) {
        return Arrays.stream(sentence.toLowerCase().replaceAll("[^a-z0-9\\s]", "").split("\\s+"))
                .filter(token -> !token.isBlank())
                .collect(Collectors.toList());
    }

    /**
     * Loads a simple stop word list (extendable).
     *
     * @return Set of stop words
     */
    private Set<String> loadDefaultStopWords() {
        return new HashSet<>(Arrays.asList(
                "a", "an", "the", "is", "are", "of", "in", "on", "and", "or", "this", "that", "to", "with"
        ));
    }
}

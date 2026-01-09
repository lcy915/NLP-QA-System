package com.utar.nlpqa.reranker;

import org.deeplearning4j.models.embeddings.loader.WordVectorSerializer;
import org.deeplearning4j.models.word2vec.Word2Vec;

import java.io.File;
import java.io.IOException;

/**
 * Loads a pre-trained Word2Vec model from the given file path.
 */
public class EmbeddingModel {
    private final Word2Vec word2Vec;

    /**
     * Constructs an EmbeddingModel with the Word2Vec model loaded from disk.
     *
     * @param modelPath path to the Word2Vec model file
     * @throws IOException if the model file cannot be read
     */
    public EmbeddingModel(String modelPath) throws IOException {
        File modelFile = new File(modelPath);
        if (!modelFile.exists()) {
            throw new IOException("Word2Vec model file not found at: " + modelPath);
        }

        this.word2Vec = WordVectorSerializer.readWord2VecModel(modelFile);
    }

    /**
     * Returns the loaded Word2Vec model.
     *
     * @return Word2Vec model instance
     */
    public Word2Vec getModel() {
        return word2Vec;
    }
}

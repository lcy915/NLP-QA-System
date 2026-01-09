package com.utar.nlpqa.reranker;

import org.deeplearning4j.models.embeddings.loader.WordVectorSerializer;
import org.deeplearning4j.models.word2vec.Word2Vec;
import org.deeplearning4j.text.sentenceiterator.CollectionSentenceIterator;
import org.deeplearning4j.text.tokenization.tokenizer.preprocessor.CommonPreprocessor;
import org.deeplearning4j.text.tokenization.tokenizerfactory.DefaultTokenizerFactory;
import org.junit.jupiter.api.Test;
import org.nd4j.linalg.api.ndarray.INDArray;

import java.io.IOException;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.*;

class VectorizerTest {

    /**
     * Helper: trains a tiny Word2Vec model and saves it to a temp file.
     */
    private Word2Vec createDummyWord2VecModel() throws IOException {
        var sentences = Arrays.asList(
                "this is a test",
                "another test sentence",
                "word2vec embedding test",
                "machine learning is fun",
                "deep learning with word embeddings"
        );

        var iter = new CollectionSentenceIterator(sentences);
        var tokenizerFactory = new DefaultTokenizerFactory();
        tokenizerFactory.setTokenPreProcessor(new CommonPreprocessor());

        Word2Vec word2Vec = new Word2Vec.Builder()
                .minWordFrequency(1)
                .iterations(1)
                .layerSize(10)
                .seed(42)
                .windowSize(5)
                .iterate(iter)
                .tokenizerFactory(tokenizerFactory)
                .build();

        word2Vec.fit();

        return word2Vec;
    }

    @Test
    void testGetSentenceVector() throws IOException {
        Word2Vec word2Vec = createDummyWord2VecModel();
        Vectorizer vectorizer = new Vectorizer(word2Vec);

        INDArray vec = vectorizer.getSentenceVector("this is a test");
        assertNotNull(vec, "Vector should not be null");
        assertEquals(word2Vec.lookupTable().layerSize(), vec.columns(), "Vector size should match model layer size");

        // If sentence has unknown words only, should return zeros
        INDArray unknownVec = vectorizer.getSentenceVector("qwertyuiop");
        assertEquals(0.0, unknownVec.norm2Number().doubleValue(), "Unknown words should return zero vector");
    }

    @Test
    void testCosineSimilarity() throws IOException {
        Word2Vec word2Vec = createDummyWord2VecModel();
        Vectorizer vectorizer = new Vectorizer(word2Vec);

        INDArray v1 = vectorizer.getSentenceVector("machine learning");
        INDArray v2 = vectorizer.getSentenceVector("deep learning with embeddings");
        INDArray v3 = vectorizer.getSentenceVector("random unrelated words");

        double sim1 = vectorizer.cosineSimilarity(v1, v2);
        double sim2 = vectorizer.cosineSimilarity(v1, v3);

        assertTrue(sim1 > sim2, "Related sentences should have higher similarity than unrelated ones");
        assertTrue(sim1 >= 0.0 && sim1 <= 1.0, "Similarity should be between 0 and 1");
    }
}

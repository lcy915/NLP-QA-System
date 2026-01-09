package com.utar.nlpqa.reranker;

import org.deeplearning4j.models.embeddings.loader.WordVectorSerializer;
import org.deeplearning4j.models.word2vec.Word2Vec;
import org.deeplearning4j.text.sentenceiterator.CollectionSentenceIterator;
import org.deeplearning4j.text.tokenization.tokenizer.preprocessor.CommonPreprocessor;
import org.deeplearning4j.text.tokenization.tokenizerfactory.DefaultTokenizerFactory;
import org.junit.jupiter.api.Test;
import org.nd4j.linalg.api.ndarray.INDArray;

import java.io.File;
import java.io.IOException;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class SemanticRerankerTest {

    /**
     * Helper: trains a tiny Word2Vec model and saves it to a temp file.
     */
    private File createDummyWord2VecModel() throws IOException {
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

        File tempFile = File.createTempFile("word2vec-test", ".bin");
        tempFile.deleteOnExit();
        WordVectorSerializer.writeWord2VecModel(word2Vec, tempFile);

        return tempFile;
    }

    @Test
    void testGetSimilarTerms() throws IOException {
        File dummyModel = createDummyWord2VecModel();
        SemanticReranker reranker = new SemanticReranker(dummyModel.getAbsolutePath());

        List<String> similarTerms = reranker.getSimilarTerms("test", 5, 0.0);

        assertNotNull(similarTerms, "List of similar terms should not be null");
        assertTrue(similarTerms.contains("test"), "Should always include original term");
        assertFalse(similarTerms.isEmpty(), "Similar terms list should not be empty");
    }

    @Test
    void testComputeSemanticSimilarity() throws IOException {
        File dummyModel = createDummyWord2VecModel();
        SemanticReranker reranker = new SemanticReranker(dummyModel.getAbsolutePath());

        INDArray queryVec = reranker.getVectorizer().getSentenceVector("machine learning");
        double sim1 = reranker.computeSemanticSimilarity(queryVec, "deep learning with embeddings");
        double sim2 = reranker.computeSemanticSimilarity(queryVec, "random unrelated words");

        assertTrue(sim1 > sim2, "Related sentence should have higher similarity than unrelated one");
    }
}

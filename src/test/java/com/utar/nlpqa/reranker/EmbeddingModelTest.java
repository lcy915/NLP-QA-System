package com.utar.nlpqa.reranker;

import org.deeplearning4j.models.embeddings.loader.WordVectorSerializer;
import org.deeplearning4j.models.word2vec.Word2Vec;
import org.deeplearning4j.text.sentenceiterator.CollectionSentenceIterator;
import org.deeplearning4j.text.tokenization.tokenizer.preprocessor.CommonPreprocessor;
import org.deeplearning4j.text.tokenization.tokenizerfactory.DefaultTokenizerFactory;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.IOException;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.*;

class EmbeddingModelTest {

    /**
     * Helper: trains a tiny Word2Vec model and saves it to a temp file.
     */
    private File createDummyWord2VecModel() throws IOException {
        var sentences = Arrays.asList(
                "this is a test",
                "another test sentence",
                "word2vec embedding test"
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

        // save to temp file
        File tempFile = File.createTempFile("word2vec-test", ".bin");
        tempFile.deleteOnExit();
        WordVectorSerializer.writeWord2VecModel(word2Vec, tempFile);

        return tempFile;
    }

    @Test
    void testLoadValidModel() throws IOException {
        File dummyModel = createDummyWord2VecModel();

        EmbeddingModel embeddingModel = new EmbeddingModel(dummyModel.getAbsolutePath());
        Word2Vec loadedModel = embeddingModel.getModel();

        assertNotNull(loadedModel, "Loaded Word2Vec model should not be null");
        assertTrue(loadedModel.hasWord("test"), "Model should contain 'test'");
        assertTrue(loadedModel.getWordVector("test").length > 0, "Word vector should not be empty");
    }

    @Test
    void testInvalidModelPath() {
        String invalidPath = "non_existent_model.bin";
        assertThrows(IOException.class, () -> new EmbeddingModel(invalidPath));
    }
}

package com.utar.nlpqa;

import com.utar.nlpqa.knowledge.KnowledgeManager;
import com.utar.nlpqa.nlp.NLPPipeline;
import com.utar.nlpqa.reranker.SemanticReranker;
import com.utar.nlpqa.ui.LoginScreen;
import edu.stanford.nlp.pipeline.StanfordCoreNLP;
import javafx.application.Application;
import javafx.stage.Stage;

import java.util.Properties;

public class Main extends Application {

    // Centralized config
    private static final String WORD2VEC_MODEL_PATH = "src/main/java/com/utar/nlpqa/nlp/models/word2vec.txt";
    private static final String LUCENE_INDEX_DIR   = "LuceneIndex";

    private NLPController controller;

    @Override
    public void start(Stage primaryStage) {
        try {
            System.out.println("🚀 Initializing system...");

            // Build pipeline
            StanfordCoreNLP stanfordPipeline = buildStanfordPipeline();
            SemanticReranker reranker = new SemanticReranker(WORD2VEC_MODEL_PATH);
            NLPPipeline nlpPipeline = new NLPPipeline(stanfordPipeline, reranker);

            // Knowledge manager
            KnowledgeManager knowledgeManager = new KnowledgeManager(LUCENE_INDEX_DIR, WORD2VEC_MODEL_PATH);

            // Controller (shared across all screens)
            controller = new NLPController(nlpPipeline, knowledgeManager);

            // Launch Login Screen (controller will be reused in later UIs)
            LoginScreen loginScreen = new LoginScreen(controller, getHostServices());
            loginScreen.start(primaryStage);

            System.out.println("✅ System initialized successfully.");

        } catch (Exception e) {
            System.err.println("❌ Fatal error during startup:");
            e.printStackTrace();
        }
    }

    private StanfordCoreNLP buildStanfordPipeline() {
        Properties props = new Properties();
        props.setProperty("annotators", "tokenize,ssplit,pos,lemma,ner,parse");
        props.setProperty("parse.maxlen", "50");
        return new StanfordCoreNLP(props);
    }

    public static void main(String[] args) {
        launch(args);
    }
}

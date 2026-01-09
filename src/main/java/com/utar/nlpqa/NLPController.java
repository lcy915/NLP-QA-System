package com.utar.nlpqa;

import com.utar.nlpqa.knowledge.KnowledgeManager;
import com.utar.nlpqa.knowledge.LocalKnowledgeBase;
import com.utar.nlpqa.nlp.NLPPipeline;
import com.utar.nlpqa.nlp.QueryProcessor;
import com.utar.nlpqa.nlp.RetrievedParagraph;
import com.utar.nlpqa.nlp.models.ProcessedQuery;
import com.utar.nlpqa.reranker.SemanticReranker;

import java.io.*;
import java.util.*;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Collectors;

public class NLPController {
    private static final Logger LOGGER = Logger.getLogger(KnowledgeManager.class.getName());
    private final NLPPipeline nlpPipeline;
    private final LocalKnowledgeBase knowledgeBase;
    private final QueryProcessor queryProcessor;

    private final Map<String, Double> baselineAPMap = new LinkedHashMap<>();
    private final Map<String, Double> enhancedAPMap = new LinkedHashMap<>();

    private static final Set<String> STOPWORDS = Set.of(
            "a","an","the","is","are","was","were","be","to","of","in","on","and","or","for","with","what","how"
    );

    public NLPController(NLPPipeline nlpPipeline, KnowledgeManager knowledgeManager) throws Exception {
        this.nlpPipeline = nlpPipeline;
        this.knowledgeBase = knowledgeManager.getLocalKnowledgeBase();
        SemanticReranker reranker = knowledgeManager.getReranker();
        this.queryProcessor = new QueryProcessor(this.nlpPipeline, knowledgeManager, reranker);
    }

    public Map<String, List<RetrievedParagraph>> retrieveWithComparison(String query, int topK) {
        Map<String, Map<String, List<RetrievedParagraph>>> batchResults =
                retrieveWithComparison(List.of(query), topK);
        return batchResults.get(query);
    }

    public Map<String, Map<String, List<RetrievedParagraph>>> retrieveWithComparison(List<String> queries, int topK) {
        Map<String, Map<String, List<RetrievedParagraph>>> batchResults = new LinkedHashMap<>();

        for (String userQuery : queries) {
            ProcessedQuery processedQuery = queryProcessor.process(userQuery);

            List<RetrievedParagraph> baselineResults =
                    knowledgeBase.searchWithReranking(processedQuery, topK, false);
            List<RetrievedParagraph> enhancedResults =
                    knowledgeBase.searchWithReranking(processedQuery, topK, true);

            Map<String, List<RetrievedParagraph>> resultsMap = new HashMap<>();
            resultsMap.put("baseline", baselineResults);
            resultsMap.put("enhanced", enhancedResults);
            batchResults.put(userQuery, resultsMap);

            // Filter stopwords
            Set<String> queryTerms = processedQuery.getWeightedTerms().keySet().stream()
                    .filter(t -> !STOPWORDS.contains(t.toLowerCase()))
                    .collect(Collectors.toSet());

            // Deduplicate paragraphs before metrics
            baselineResults = deduplicate(baselineResults);
            enhancedResults = deduplicate(enhancedResults);

            double baselinePrecision = computePrecision(baselineResults, queryTerms, topK, false);
            double enhancedPrecision = computePrecision(enhancedResults, queryTerms, topK, true);

            double baselineAP = computeAveragePrecision(baselineResults, queryTerms, false);
            double enhancedAP = computeAveragePrecision(enhancedResults, queryTerms, true);

            baselineAPMap.put(userQuery, baselineAP);
            enhancedAPMap.put(userQuery, enhancedAP);

            String metricLine = String.format(
                    "[QUERY] %s | Precision - Baseline: %.2f%%, Enhanced: %.2f%% | AP - Baseline: %.4f, Enhanced: %.4f",
                    userQuery, baselinePrecision * 100, enhancedPrecision * 100, baselineAP, enhancedAP);
            System.out.println(metricLine);
            LOGGER.info(metricLine);

            logMetricsToCSV(userQuery, baselinePrecision, baselineAP, enhancedPrecision, enhancedAP);
        }

        double baselineMAP = computeMAP(baselineAPMap);
        double enhancedMAP = computeMAP(enhancedAPMap);

        String mapLine = String.format("[MAP] Baseline MAP: %.4f | Enhanced MAP: %.4f", baselineMAP, enhancedMAP);
        System.out.println(mapLine);
        LOGGER.info(mapLine);
        logMAPToCSV(baselineMAP, enhancedMAP);

        return batchResults;
    }

    // Deduplicate exact paragraphs
    private List<RetrievedParagraph> deduplicate(List<RetrievedParagraph> paragraphs) {
        Set<String> seen = new HashSet<>();
        List<RetrievedParagraph> deduped = new ArrayList<>();
        for (RetrievedParagraph p : paragraphs) {
            String content = p.getContent().trim();
            if (!seen.contains(content)) {
                seen.add(content);
                deduped.add(p);
            }
        }
        return deduped;
    }

    // Sentence-level graded relevance
    private double paragraphRelevanceScore(RetrievedParagraph p, Set<String> queryTerms) {
        String content = p.getContent().toLowerCase();
        String[] sentences = content.split("[.!?]\\s+");
        if (sentences.length == 0) return 0.0;

        double sumSentenceScores = 0.0;
        for (String sentence : sentences) {
            long matches = queryTerms.stream().filter(sentence::contains).count();
            double sentenceScore = (double) matches / queryTerms.size(); // fractional score
            sumSentenceScores += sentenceScore;
        }
        return sumSentenceScores / sentences.length; // 0.0 - 1.0
    }

    private boolean isRelevant(RetrievedParagraph p, Set<String> queryTerms, boolean isEnhanced) {
        double score = paragraphRelevanceScore(p, queryTerms);
        if (isEnhanced) {
            return p.getRelevanceScore() >= 0.5 && score >= 0.5;
        } else {
            return score > 0.0;
        }
    }

    private double computePrecision(List<RetrievedParagraph> results, Set<String> queryTerms, int topK, boolean isEnhanced) {
        if (results == null || results.isEmpty()) return 0.0;
        List<RetrievedParagraph> topResults = results.stream().limit(topK).toList();
        double sum = 0.0;
        for (RetrievedParagraph p : topResults) {
            sum += isRelevant(p, queryTerms, isEnhanced) ? 1.0 : 0.0;
        }
        return sum / topResults.size();
    }

    private double computeAveragePrecision(List<RetrievedParagraph> results, Set<String> queryTerms, boolean isEnhanced) {
        if (results == null || results.isEmpty()) return 0.0;

        int numRelevant = 0;
        double sumPrecision = 0.0;
        for (int i = 0; i < results.size(); i++) {
            RetrievedParagraph p = results.get(i);
            double relevance = paragraphRelevanceScore(p, queryTerms);
            if (relevance > 0) {
                numRelevant++;
                sumPrecision += (numRelevant / (double)(i + 1)) * relevance;
            }
        }
        return numRelevant > 0 ? sumPrecision / numRelevant : 0.0;
    }

    private double computeMAP(Map<String, Double> apMap) {
        if (apMap.isEmpty()) return 0.0;
        return apMap.values().stream().mapToDouble(Double::doubleValue).average().orElse(0.0);
    }

    private void logMetricsToCSV(String query, double baseline, double baselineAP, double enhanced, double enhancedAP) {
        String filePath = "results_metrics.csv";
        File file = new File(filePath);
        boolean writeHeader = !file.exists() || file.length() == 0;

        try (FileWriter fw = new FileWriter(file, true);
             PrintWriter pw = new PrintWriter(fw)) {

            if (writeHeader) {
                pw.println("Query,BaselinePrecision,BaselineAP,EnhancedPrecision,EnhancedAP");
            }
            pw.printf("\"%s\",%.4f,%.4f,%.4f,%.4f%n",
                    query.replace("\"", "'"), baseline, baselineAP, enhanced, enhancedAP);
        } catch (IOException e) {
            LOGGER.log(Level.SEVERE, "Error writing metrics to CSV", e);
        }
    }

    private void logMAPToCSV(double baselineMAP, double enhancedMAP) {
        String filePath = "results_metrics.csv";
        try (FileWriter fw = new FileWriter(filePath, true);
             PrintWriter pw = new PrintWriter(fw)) {
            pw.printf("Overall MAP,%.4f,%.4f%n", baselineMAP, enhancedMAP);
        } catch (IOException e) {
            LOGGER.log(Level.SEVERE, "Error writing MAP to CSV", e);
        }
    }
}

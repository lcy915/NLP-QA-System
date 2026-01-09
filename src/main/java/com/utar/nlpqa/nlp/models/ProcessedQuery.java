package com.utar.nlpqa.nlp.models;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * A model representing the processed form of a natural language query.
 * It includes linguistic features such as tokens, POS tags, named entities,
 * and semantic details like question type and main subject.
 */
public class ProcessedQuery {

    private String originalText;
    private List<String> tokens = new ArrayList<>();
    private List<String> posTags = new ArrayList<>();
    private List<String> lemmas = new ArrayList<>();
    private List<String> namedEntities = new ArrayList<>();
    private List<String> nounPhrases = new ArrayList<>();
    private List<String> filteredTokens = new ArrayList<>();
    private String questionType;
    private String mainSubject;
    private String bestQueryTerm;
    private Map<String, Double> weightedTerms = new HashMap<>();

    private double[] semanticVector;
    private List<String> expandedTerms = new ArrayList<>();
    private List<String> dependencyTriples = new ArrayList<>();

    // Weighted Terms Handling
    public Map<String, Double> getWeightedTerms() {
        return weightedTerms;
    }

    public void addWeightedTerm(String term, double weight) {
        weightedTerms.put(term, weight);
    }

    // Getters and Setters
    public String getOriginalText() {
        return originalText;
    }

    public void setOriginalText(String originalText) {
        this.originalText = originalText;
    }

    public List<String> getTokens() {
        return tokens;
    }

    public void setTokens(List<String> tokens) {
        this.tokens = tokens != null ? tokens : new ArrayList<>();
    }

    public List<String> getPosTags() {
        return posTags;
    }

    public void setPosTags(List<String> posTags) {
        this.posTags = posTags != null ? posTags : new ArrayList<>();
    }

    public List<String> getLemmas() {
        return lemmas;
    }

    public void setLemmas(List<String> lemmas) {
        this.lemmas = lemmas != null ? lemmas : new ArrayList<>();
    }

    public List<String> getNamedEntities() {
        return namedEntities;
    }

    public void setNamedEntities(List<String> namedEntities) {
        this.namedEntities = namedEntities != null ? namedEntities : new ArrayList<>();
    }

    public List<String> getNounPhrases() {
        return nounPhrases;
    }

    public void setNounPhrases(List<String> nounPhrases) {
        this.nounPhrases = nounPhrases != null ? nounPhrases : new ArrayList<>();
    }

    public List<String> getFilteredTokens() {
        return filteredTokens;
    }

    public void setFilteredTokens(List<String> filteredTokens) {
        this.filteredTokens = filteredTokens != null ? filteredTokens : new ArrayList<>();
    }

    public String getFilteredQuestion() {
        return String.join(" ", filteredTokens);
    }

    public String getQuestionType() {
        return questionType;
    }

    public void setQuestionType(String questionType) {
        this.questionType = questionType;
    }

    public String getMainSubject() {
        return mainSubject;
    }

    public void setMainSubject(String mainSubject) {
        this.mainSubject = mainSubject;
    }

    public String getBestQueryTerm() {
        return bestQueryTerm;
    }

    public void setBestQueryTerm(String bestQueryTerm) {
        this.bestQueryTerm = bestQueryTerm;
    }

    public double[] getSemanticVector() {
        return semanticVector;
    }

    public void setSemanticVector(double[] semanticVector) {
        this.semanticVector = semanticVector;
    }

    public List<String> getExpandedTerms() {
        return expandedTerms;
    }

    public void setExpandedTerms(List<String> expandedTerms) {
        this.expandedTerms = expandedTerms != null ? expandedTerms : new ArrayList<>();
    }

    public void addExpandedTerm(String term) {
        if (term != null && !term.trim().isEmpty()) {
            expandedTerms.add(term);
        }
    }

    public List<String> getDependencyTriples() {
        return dependencyTriples;
    }

    public void setDependencyTriples(List<String> dependencyTriples) {
        this.dependencyTriples = dependencyTriples != null ? dependencyTriples : new ArrayList<>();
    }

    public void addDependencyTriple(String triple) {
        if (triple != null && !triple.trim().isEmpty()) {
            dependencyTriples.add(triple);
        }
    }

    @Override
    public String toString() {
        return "ProcessedQuery{" +
                "\n  Original Text: '" + originalText + '\'' +
                ",\n  Tokens: " + tokens +
                ",\n  POS Tags: " + posTags +
                ",\n  Lemmas: " + lemmas +
                ",\n  Named Entities: " + namedEntities +
                ",\n  Noun Phrases: " + nounPhrases +
                ",\n  Question Type: '" + questionType + '\'' +
                ",\n  Main Subject: '" + mainSubject + '\'' +
                ",\n  Best Query Term: '" + bestQueryTerm + '\'' +
                ",\n  Weighted Terms: " + weightedTerms +
                ",\n  Semantic Vector: " + (semanticVector != null ? "[Vector length=" + semanticVector.length + "]" : "null") +
                ",\n  Expanded Terms: " + expandedTerms +
                ",\n  Dependency Triples: " + dependencyTriples +
                "\n}";
    }
}

package com.utar.nlpqa.nlp;

import com.utar.nlpqa.nlp.models.ProcessedQuery;
import com.utar.nlpqa.reranker.SemanticReranker;
import edu.stanford.nlp.pipeline.*;
import edu.stanford.nlp.ling.CoreAnnotations;
import edu.stanford.nlp.ling.CoreLabel;
import edu.stanford.nlp.semgraph.SemanticGraph;
import edu.stanford.nlp.semgraph.SemanticGraphCoreAnnotations;
import edu.stanford.nlp.util.CoreMap;
import org.nd4j.linalg.api.ndarray.INDArray;

import java.util.*;
import java.util.regex.Pattern;

public class NLPPipeline {

    private final StanfordCoreNLP pipeline;
    private final SemanticReranker semanticReranker;

    public NLPPipeline(StanfordCoreNLP pipeline, SemanticReranker semanticReranker) {
        this.pipeline = pipeline;
        this.semanticReranker = semanticReranker;
    }

    public ProcessedQuery annotate(String text) {
        ProcessedQuery processed = new ProcessedQuery();
        processed.setOriginalText(text);

        if (text == null || text.trim().isEmpty()) {
            return processed;
        }

        // Run StanfordCoreNLP
        Annotation annotation = new Annotation(text);
        pipeline.annotate(annotation);

        List<String> dependencyTriples = new ArrayList<>();
        List<String> nounPhrases = new ArrayList<>();
        List<String> namedEntities = new ArrayList<>();
        List<String> tokens = new ArrayList<>();
        List<String> lemmas = new ArrayList<>();
        List<String> filteredTokens = new ArrayList<>();
        List<String> multiWordPhrases = new ArrayList<>();

        for (CoreMap sentence : annotation.get(CoreAnnotations.SentencesAnnotation.class)) {
            SemanticGraph dependencies = sentence.get(SemanticGraphCoreAnnotations.EnhancedDependenciesAnnotation.class);
            List<String> currentNounSequence = new ArrayList<>();

            for (CoreLabel token : sentence.get(CoreAnnotations.TokensAnnotation.class)) {
                String word = token.word();
                String lemma = token.get(CoreAnnotations.LemmaAnnotation.class);
                String pos = token.get(CoreAnnotations.PartOfSpeechAnnotation.class);
                String ner = token.get(CoreAnnotations.NamedEntityTagAnnotation.class);

                tokens.add(word);
                lemmas.add(lemma);

                if (!"O".equals(ner)) {
                    namedEntities.add(word + " (" + ner + ")");
                }

                if (word.matches("[\\w-]+")) {
                    filteredTokens.add(lemma.toLowerCase());
                }

                // Contiguous noun sequences
                if (pos.startsWith("NN")) {
                    currentNounSequence.add(word);
                } else if (!currentNounSequence.isEmpty()) {
                    String phrase = String.join(" ", currentNounSequence);
                    nounPhrases.addAll(currentNounSequence);
                    multiWordPhrases.add(phrase.toLowerCase());
                    currentNounSequence.clear();
                }

            }

            if (!currentNounSequence.isEmpty()) {
                String phrase = String.join(" ", currentNounSequence);
                nounPhrases.add(phrase);   // store as phrase
                multiWordPhrases.add(phrase.toLowerCase());
                nounPhrases.addAll(currentNounSequence); // still keep single words
                currentNounSequence.clear();
            }

            dependencies.edgeIterable().forEach(edge -> {
                String gov = edge.getGovernor().lemma();
                String dep = edge.getDependent().lemma();
                if (gov.matches("\\w+") && dep.matches("\\w+")) {
                    String triple = gov + " - " + edge.getRelation().toString() + " -> " + dep;
                    dependencyTriples.add(triple);
                }
            });
        }

        processed.setTokens(tokens);
        processed.setLemmas(lemmas);
        processed.setFilteredTokens(filteredTokens);

        // Weighted terms
        for (String ft : filteredTokens) {
            processed.addWeightedTerm(ft, 1.0);
        }
        for (String phrase : multiWordPhrases) {
            processed.addWeightedTerm(phrase, 3.0); // give higher priority to multi-word terms
        }
        for (String ne : namedEntities) {
            String entity = ne.split("\\s*\\(")[0].trim().toLowerCase();
            processed.addWeightedTerm(entity, 2.5); // NER between tokens and phrases
        }

        try {
            INDArray vec = semanticReranker.getVectorizer().getSentenceVector(text);
            if (vec != null) {
                processed.setSemanticVector(vec.toDoubleVector()); //store it in ProcessedQuery
            }
        } catch (Exception e) {
            System.err.println("Vectorization failed for query: " + text + " | " + e.getMessage());
        }

        // Expanded terms
        processed.setExpandedTerms(expandSearchTerms(text, multiWordPhrases));

        processed.setDependencyTriples(dependencyTriples);
        processed.setNounPhrases(nounPhrases);
        processed.setNamedEntities(namedEntities);

        return processed;
    }

    private List<String> expandSearchTerms(String base, List<String> multiWordPhrases) {
        Set<String> expanded = new LinkedHashSet<>();
        if (base == null || base.trim().isEmpty()) return new ArrayList<>();

        String original = base.trim().toLowerCase();
        expanded.add(original);

        expanded.addAll(multiWordPhrases);

        // Plural/singular
        if (original.endsWith("s")) {
            expanded.add(original.substring(0, original.length() - 1));
        } else {
            expanded.add(original + "s");
        }

        // Query forms
        expanded.add(original.replace("what is", "").trim());
        expanded.add("introduction to " + original);
        expanded.add("concept of " + original);
        expanded.add("characteristics of " + original);
        expanded.add("types of " + original);
        expanded.add("definition of " + original);
        expanded.add("meaning of " + original);
        expanded.add("overview of " + original);
        expanded.add("history of " + original);

        // Controlled synonyms
        Map<String, String[]> synonymMap = new HashMap<>();
        synonymMap.put("dns", new String[]{"domain name system"});
        synonymMap.put("dos", new String[]{"denial of service"});
        synonymMap.put("trojan", new String[]{"trojan horse"});
        synonymMap.put("ai", new String[]{"artificial intelligence"});
        synonymMap.put("ml", new String[]{"machine learning"});
        synonymMap.put("nlp", new String[]{"natural language processing"});

        for (Map.Entry<String, String[]> entry : synonymMap.entrySet()) {
            String key = entry.getKey();
            if (original.contains(key)) {
                for (String syn : entry.getValue()) {
                    String replaced = original.replaceAll("\\b" + Pattern.quote(key) + "\\b", syn);
                    expanded.add(replaced);
                }
            }
        }

        return new ArrayList<>(expanded);
    }
}

package com.utar.nlpqa.knowledge;

import com.utar.nlpqa.nlp.RetrievedParagraph;
import com.utar.nlpqa.nlp.models.ProcessedQuery;
import com.utar.nlpqa.reranker.SemanticReranker;
import org.apache.lucene.document.Document;
import org.apache.lucene.index.*;
import org.apache.lucene.search.*;
import org.apache.lucene.analysis.standard.StandardAnalyzer;
import org.apache.lucene.store.FSDirectory;
import org.nd4j.linalg.api.ndarray.INDArray;
import org.nd4j.linalg.factory.Nd4j;

import java.io.IOException;
import java.nio.file.Paths;
import java.util.*;
import java.util.regex.Pattern;

public class LocalKnowledgeBase {

    private final IndexReader reader;
    private final IndexSearcher searcher;
    private final StandardAnalyzer analyzer;
    private final SemanticReranker reranker;
    private final WikipediaConnector wikiConnector;

    private static final Set<String> STOPWORDS = Set.of(
            "processedquery","vector","length","pos","tags","null","original","text","term","terms",
            "tokens","semantic","definition","question","best","main","subject"
            // add more irrelevant internal terms here
    );

    public LocalKnowledgeBase(String indexDirPath,
                              SemanticReranker reranker,
                              WikipediaConnector wikiConnector) throws IOException {
        this.reader = DirectoryReader.open(FSDirectory.open(Paths.get(indexDirPath)));
        this.searcher = new IndexSearcher(reader);
        this.analyzer = new StandardAnalyzer();
        this.reranker = reranker;
        this.wikiConnector = wikiConnector;
    }

    LocalKnowledgeBase(IndexReader reader, IndexSearcher searcher, SemanticReranker reranker, WikipediaConnector wikiConnector) {
        this.reader = reader;
        this.searcher = searcher;
        this.analyzer = new StandardAnalyzer();
        this.reranker = reranker;
        this.wikiConnector = wikiConnector;
    }

    /**
     * Main retrieval with Lucene + semantic reranking + Wikipedia fallback.
     */
    public List<RetrievedParagraph> searchWithReranking(ProcessedQuery query, int topK, boolean enhanced) {
        List<RetrievedParagraph> results = new ArrayList<>();
        try {
            // Extract & expand query terms
            Map<String, Set<String>> termsMap = expandQueryTerms(extractQueryTerms(query));
            Set<String> singleTerms = new LinkedHashSet<>(termsMap.getOrDefault("single", Set.of()));
            Set<String> multiWordTerms = new LinkedHashSet<>(termsMap.getOrDefault("multi", Set.of()));

            // Add expanded terms to single/multi-word sets
            if (enhanced && query.getExpandedTerms() != null) {
                for (String term : query.getExpandedTerms()) {
                    if (term.contains(" ")) multiWordTerms.add(term);
                    else singleTerms.add(term);
                }
            }

            // Filter stopwords (relaxed for enhanced mode)
            singleTerms.removeIf(t -> STOPWORDS.contains(t) || t.length() < 2 || t.matches("^[\\d\\W]+$"));
            multiWordTerms.removeIf(t -> STOPWORDS.contains(t) || t.length() < 2);

            if (singleTerms.isEmpty() && multiWordTerms.isEmpty()) {
                System.out.println("[DEBUG] No valid query terms extracted.");
                return results;
            }

            System.out.println("[DEBUG] Single terms: " + singleTerms);
            System.out.println("[DEBUG] Multi-word phrases: " + multiWordTerms);

            // Build Lucene query
            BooleanQuery.Builder builder = new BooleanQuery.Builder();
            for (String phrase : multiWordTerms) {
                builder.add(new BoostQuery(new PhraseQuery("contents", phrase.split("\\s+")), 5.0f),
                        BooleanClause.Occur.SHOULD);
            }
            for (String term : singleTerms) {
                builder.add(new TermQuery(new Term("contents", term)), BooleanClause.Occur.SHOULD);
            }
            BooleanQuery luceneQuery = builder.build();

            // Search Lucene
            TopDocs topDocs = searcher.search(luceneQuery, topK * 10);
            System.out.println("[INFO] Lucene returned " + topDocs.scoreDocs.length + " candidate docs");

            // === BASELINE MODE (Lucene only) ===
            if (!enhanced) {
                for (int i = 0; i < Math.min(topK, topDocs.scoreDocs.length); i++) {
                    ScoreDoc sd = topDocs.scoreDocs[i];
                    Document doc = searcher.doc(sd.doc);
                    String content = doc.get("contents");
                    if (content == null || content.isBlank()) continue;

                    results.add(new RetrievedParagraph(
                            content, content, sd.score,
                            doc.get("filename"), doc.get("source_url"),
                            0, null, null, null
                    ));
                }
                System.out.println("[INFO] Returned " + results.size() + " baseline paragraphs (no reranking).");
                return results;
            }

            // === ENHANCED MODE (reranking + deduplication + Wikipedia fallback) ===
            INDArray queryVectorND = null;
            if (query.getSemanticVector() != null) {
                queryVectorND = Nd4j.create(query.getSemanticVector())
                        .castTo(org.nd4j.linalg.api.buffer.DataType.DOUBLE);
            }

            Map<RetrievedParagraph, Double> scoredSentences = new LinkedHashMap<>();
            int skippedCount = 0;

            for (ScoreDoc sd : topDocs.scoreDocs) {
                Document doc = searcher.doc(sd.doc);
                String content = doc.get("contents");
                if (content == null || content.isBlank()) continue;

                String filename = doc.get("filename");
                String sourceUrl = doc.get("source_url");
                int paragraphId = 0;
                try { paragraphId = Integer.parseInt(doc.get("paragraph_id_display")); } catch (NumberFormatException ignored) {}

                String[] sentences = content.split("(?<=[.!?])\\s+(?=[A-Z])");
                for (String sentence : sentences) {
                    if (isLikelyIndexOrGlossaryContent(sentence)) {
                        skippedCount++;
                        continue;
                    }

                    // Compute semantic similarity over original + expanded phrases
                    double semScore = 0.0;
                    if (reranker != null) {
                        semScore = reranker.computeSemanticSimilarity(queryVectorND, sentence);
                        for (String phrase : multiWordTerms) {
                            INDArray phraseVec = reranker.getVectorizer().getSentenceVector(phrase);
                            if (phraseVec != null) {
                                double sim = reranker.computeSemanticSimilarity(phraseVec, sentence);
                                semScore = Math.max(semScore, sim);
                            }
                        }
                    }

                    // Term score
                    long matches = singleTerms.stream().filter(sentence.toLowerCase()::contains).count();
                    double termScore = singleTerms.isEmpty() ? 0.0 : matches / (double) singleTerms.size();

                    // Dynamic weighting
                    double totalScore = (multiWordTerms.size() > 2 || singleTerms.isEmpty()) ? semScore : 0.6 * semScore + 0.4 * termScore;

                    // Additive multi-word boost
                    double phraseBoost = multiWordTerms.stream().filter(sentence.toLowerCase()::contains).count() * 0.2;
                    totalScore += phraseBoost;

                    // Bonus for explicit definitions
                    String lower = sentence.toLowerCase();
                    if (lower.contains("is a") || lower.contains("refers to") || lower.contains("focuses on")) totalScore += 0.1;

                    scoredSentences.put(new RetrievedParagraph(sentence, sentence, (float) totalScore,
                            filename, sourceUrl, paragraphId, null, null, null), totalScore);
                }
            }

            System.out.println("[INFO] Skipped " + skippedCount + " docs (filtered junk)");

            // Sort & deduplicate
            Set<String> seen = new HashSet<>();
            scoredSentences.entrySet().stream()
                    .sorted(Map.Entry.<RetrievedParagraph, Double>comparingByValue().reversed())
                    .filter(entry -> {
                        String norm = entry.getKey().getContent().replaceAll("\\s+", " ").trim().toLowerCase();
                        if (seen.contains(norm)) return false;
                        seen.add(norm);
                        return true;
                    })
                    .limit(topK)
                    .forEach(entry -> results.add(entry.getKey()));

            System.out.println("[INFO] Returned " + results.size() + " enhanced paragraphs after reranking.");

            // Wikipedia fallback (even if partial results exist)
            if (wikiConnector != null) {
                for (String fallbackTerm : multiWordTerms.isEmpty() ? singleTerms : multiWordTerms) {
                    if (fallbackTerm.length() > 2 && fallbackTerm.length() < 25) {
                        String wikiSummary = wikiConnector.search(fallbackTerm);
                        if (wikiSummary != null && !wikiSummary.isBlank()) {
                            results.add(new RetrievedParagraph(
                                    wikiSummary, wikiSummary, 0.5f,
                                    "Wikipedia", "https://en.wikipedia.org/wiki/" + fallbackTerm.replace(" ", "_"),
                                    0, null, null, null
                            ));
                            System.out.println("[INFO] Wikipedia fallback added for: " + fallbackTerm);
                            break;
                        }
                    }
                }
            }

        } catch (Exception e) {
            e.printStackTrace();
        }

        return results;
    }

    private Map<String, Set<String>> extractQueryTerms(ProcessedQuery query) {
        Set<String> singleTerms = new LinkedHashSet<>();
        Set<String> multiWordTerms = new LinkedHashSet<>();

        if (query.getWeightedTerms() != null && !query.getWeightedTerms().isEmpty()) {
            for (String term : query.getWeightedTerms().keySet()) {
                String cleanTerm = term.toLowerCase().trim();
                if (STOPWORDS.contains(cleanTerm)) continue;
                if (cleanTerm.isBlank() || cleanTerm.matches("^[\\d\\W]+$")) continue;
                if (cleanTerm.contains(" ")) multiWordTerms.add(cleanTerm);
                else singleTerms.add(cleanTerm);
            }
        }

        if (singleTerms.isEmpty() && query.getFilteredTokens() != null) {
            for (String token : query.getFilteredTokens()) {
                String cleanToken = token.toLowerCase().trim();
                if (STOPWORDS.contains(cleanToken)) continue;
                if (cleanToken.isBlank() || cleanToken.matches("^[\\d\\W]+$")) continue;
                singleTerms.add(cleanToken);
            }
        }

        if (singleTerms.isEmpty() && query.getLemmas() != null) {
            for (String lemma : query.getLemmas()) {
                String cleanLemma = lemma.toLowerCase().trim();
                if (STOPWORDS.contains(cleanLemma)) continue;
                if (cleanLemma.isBlank() || cleanLemma.matches("^[\\d\\W]+$")) continue;
                singleTerms.add(cleanLemma);
            }
        }

        Map<String, Set<String>> result = new HashMap<>();
        result.put("single", singleTerms);
        result.put("multi", multiWordTerms);
        return result;
    }

    private Map<String, Set<String>> expandQueryTerms(Map<String, Set<String>> termsMap) {
        Set<String> expandedSingle = new LinkedHashSet<>(termsMap.getOrDefault("single", Set.of()));
        Set<String> expandedMulti = new LinkedHashSet<>(termsMap.getOrDefault("multi", Set.of()));

        if (reranker != null) {
            for (String term : termsMap.getOrDefault("single", Set.of())) {
                for (String s : reranker.getSimilarTerms(term, 3, 0.6)) {
                    String clean = s.toLowerCase().trim();
                    if (!clean.isBlank() && !STOPWORDS.contains(clean) && !clean.matches("^[\\d\\W]+$")) {
                        expandedSingle.add(clean);
                    }
                }
            }

            for (String phrase : termsMap.getOrDefault("multi", Set.of())) {
                for (String s : reranker.getSimilarTerms(phrase, 2, 0.6)) {
                    String clean = s.toLowerCase().trim();
                    if (!clean.isBlank() && !STOPWORDS.contains(clean)) expandedMulti.add(clean);
                }
            }
        }

        Map<String, Set<String>> expandedMap = new HashMap<>();
        expandedMap.put("single", expandedSingle);
        expandedMap.put("multi", expandedMulti);
        return expandedMap;
    }

    private boolean isLikelyIndexOrGlossaryContent(String text) {
        if (text == null) return true;
        String cleaned = text.trim();
        if (cleaned.isEmpty()) return true;

        cleaned = cleaned.replaceAll("\\.{2,}\\s*\\d+$", "");
        cleaned = cleaned.replaceAll("\\bPage\\s+\\d+\\b", "");
        cleaned = cleaned.replaceAll("^\\d+\\s+", "");

        List<Pattern> patterns = Arrays.asList(
                Pattern.compile("\\b(index|glossary|appendix|abbreviations|acronyms)\\b", Pattern.CASE_INSENSITIVE),
                Pattern.compile("^[A-Za-z0-9\\-\\s]+,\\s*\\d+(?:[-–]\\d+)?$", Pattern.CASE_INSENSITIVE),
                Pattern.compile("^see also\\b", Pattern.CASE_INSENSITIVE),
                Pattern.compile("^(?:[^,]+,){3,}.*\\d+.*$"),
                Pattern.compile("^[^a-zA-Z]*$"),
                Pattern.compile("^[A-Z\\d\\s\\-]{1,15}$")
        );

        for (Pattern p : patterns) if (p.matcher(cleaned).find()) return true;
        if (cleaned.length() < 15 && !cleaned.matches(".*\\b(is|are|was|were|refers|means|defines)\\b.*")) return true;

        long digits = cleaned.chars().filter(Character::isDigit).count();
        return digits > 0 && ((double) digits / cleaned.length()) > 0.5;
    }

}

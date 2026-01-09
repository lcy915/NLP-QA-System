package com.utar.nlpqa.knowledge;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * WikipediaConnector retrieves short summaries from Wikipedia.
 * Only sends plain text queries to prevent URL-length issues.
 */
public class WikipediaConnector {

    private static final String SUMMARY_API_URL = "https://en.wikipedia.org/api/rest_v1/page/summary/";
    private static final String SEARCH_API_URL = "https://en.wikipedia.org/w/api.php";
    private static final int MAX_RETRIES = 3;
    private static final int RETRY_DELAY_MS = 2000;

    private final Map<String, String> cache = new HashMap<>();

    /**
     * Search for a Wikipedia summary based on a user query.
     * @param queryTerm plain text of user question (not full ProcessedQuery)
     * @return short summary or null if not found
     */
    public String search(String queryTerm) {
        if (queryTerm == null || queryTerm.isBlank()) return null;

        queryTerm = queryTerm.trim();

        // Return cached result if available
        if (cache.containsKey(queryTerm)) return cache.get(queryTerm);

        try {
            // Resolve Wikipedia title safely
            String resolvedTitle = resolveWikipediaTitle(queryTerm);
            if (resolvedTitle == null || resolvedTitle.isBlank()) return null;

            // Fetch summary
            String summary = fetchSummary(resolvedTitle);
            if (summary != null && !summary.isBlank()) {
                cache.put(queryTerm, summary);
                cache.put(resolvedTitle, summary); // also cache by resolved title
            }

            return summary;

        } catch (Exception e) {
            System.err.println("WikipediaConnector search failed: " + e.getMessage());
            return null;
        }
    }

    /** Resolve the most relevant Wikipedia page title for the given term. */
    String resolveWikipediaTitle(String queryTerm) {
        try {
            String url = SEARCH_API_URL
                    + "?action=opensearch"
                    + "&search=" + URLEncoder.encode(queryTerm, StandardCharsets.UTF_8)
                    + "&limit=1"
                    + "&namespace=0"
                    + "&format=json";

            Document doc = Jsoup.connect(url)
                    .ignoreContentType(true)
                    .userAgent("Mozilla/5.0 (NLP_QA_System)")
                    .timeout(5000)
                    .get();

            String json = doc.body().text();
            JsonArray jsonArray = JsonParser.parseString(json).getAsJsonArray();

            if (jsonArray.size() >= 2) {
                JsonArray titlesArray = jsonArray.get(1).getAsJsonArray();
                if (!titlesArray.isEmpty()) {
                    return titlesArray.get(0).getAsString();
                }
            }
        } catch (IOException e) {
            System.err.println("Failed to resolve Wikipedia title: " + e.getMessage());
        }
        return null;
    }

    /** Fetch the summary of a Wikipedia article by its resolved title. */
    String fetchSummary(String title) throws InterruptedException {
        String encodedTitle = URLEncoder.encode(title.replace(" ", "_"), StandardCharsets.UTF_8);
        String summaryUrl = SUMMARY_API_URL + encodedTitle;

        for (int attempt = 1; attempt <= MAX_RETRIES; attempt++) {
            try {
                Document doc = Jsoup.connect(summaryUrl)
                        .ignoreContentType(true)
                        .userAgent("Mozilla/5.0 (NLP_QA_System)")
                        .timeout(10000)
                        .get();

                String json = doc.body().text();
                JsonObject jsonObject = JsonParser.parseString(json).getAsJsonObject();

                if (jsonObject.has("extract")) {
                    return jsonObject.get("extract").getAsString();
                }
                return null;

            } catch (IOException e) {
                if (e.getMessage().contains("Status=429")) {
                    // Rate limited
                    Thread.sleep(RETRY_DELAY_MS);
                } else {
                    System.err.println("Wikipedia fetch error: " + e.getMessage());
                    return null;
                }
            }
        }
        return null;
    }
}

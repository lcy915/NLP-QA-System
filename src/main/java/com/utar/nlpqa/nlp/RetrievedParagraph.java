package com.utar.nlpqa.nlp;

public class RetrievedParagraph {
    private final String content;
    private final String highlightedSnippet;
    private final float relevanceScore;
    private final String sourceFilename;
    private final String sourceUrl;
    private final int paragraphId;
    private final String documentTitle;
    private final String sectionTitle;
    private Double similarity;

    public RetrievedParagraph(String content, String highlightedSnippet, float relevanceScore,
                              String sourceFilename, String sourceUrl, int paragraphId,
                              String documentTitle, String sectionTitle, Double similarity) {
        this.content = content;
        this.highlightedSnippet = highlightedSnippet;
        this.relevanceScore = relevanceScore;
        this.sourceFilename = sourceFilename;
        this.sourceUrl = sourceUrl;
        this.paragraphId = paragraphId;
        this.documentTitle = documentTitle;
        this.sectionTitle = sectionTitle;
        this.similarity = similarity;
    }

    public RetrievedParagraph(String content, String highlightedSnippet, double score) {
        this(content, highlightedSnippet, (float)score, null, null, 0, null, null, null);
    }

    public String getContent() {
        return content;
    }

    public String getHighlightedSnippet() {
        return highlightedSnippet;
    }

    public float getRelevanceScore() {
        return relevanceScore;
    }

    public String getSource() {
        return sourceUrl != null && !sourceUrl.isEmpty() ? sourceUrl : sourceFilename;
    }

    public String getSourceFilename() {
        return sourceFilename;
    }

    public String getSourceUrl() {
        return sourceUrl;
    }

    public String getParagraph() {
        return getContent();  // semantic alias
    }

    public int getParagraphId() {
        return paragraphId;
    }

    public String getDocumentTitle() {
        return documentTitle;
    }

    public String getSectionTitle() {
        return sectionTitle;
    }

    public Double getSimilarity() {
        return similarity;
    }

    public void setSimilarity(Double similarity) {
        this.similarity = similarity;
    }

    @Override
    public String toString() {
        return String.format(
                "Paragraph ID: %d\nDocument: %s\nSection: %s\nFilename: %s\nScore: %.3f\nSimilarity: %s\nSnippet: %s\nSource: %s",
                paragraphId,
                documentTitle != null ? documentTitle : "N/A",
                sectionTitle != null ? sectionTitle : "N/A",
                sourceFilename,
                relevanceScore,
                similarity != null ? String.format("%.3f", similarity) : "N/A",
                highlightedSnippet,
                sourceUrl
        );
    }
}

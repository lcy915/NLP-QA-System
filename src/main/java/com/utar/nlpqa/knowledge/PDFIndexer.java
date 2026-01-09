package com.utar.nlpqa.knowledge;

import org.apache.lucene.analysis.standard.StandardAnalyzer;
import org.apache.lucene.document.*;
import org.apache.lucene.index.*;
import org.apache.lucene.store.FSDirectory;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;

import java.io.*;
import java.nio.file.Paths;
import java.util.*;
import java.util.regex.Pattern;
import java.util.concurrent.atomic.AtomicInteger;

public class PDFIndexer {
    private final IndexWriter writer;
    private final boolean enableFiltering;
    private final AtomicInteger filteredCount = new AtomicInteger(0);

    private static final Pattern[] SKIP_SECTION_PATTERNS = {
            Pattern.compile("^\\s*glossary\\s*$", Pattern.CASE_INSENSITIVE),
            Pattern.compile("^\\s*index\\s*$", Pattern.CASE_INSENSITIVE),
            Pattern.compile("^\\s*references\\s*$", Pattern.CASE_INSENSITIVE),
            Pattern.compile("^\\s*appendix(\\s+[A-Z])?$", Pattern.CASE_INSENSITIVE),
            Pattern.compile("^Table\\s+of\\s+Contents$", Pattern.CASE_INSENSITIVE)
    };

    private static final Pattern[] EXTRA_JUNK_PATTERNS = {
            Pattern.compile("^[A-Za-z]\\s+\\d+$"),                // Index-like "Term 123"
            Pattern.compile("^.{0,20}\\.{3,}\\s*\\d+$"),          // Dotted leader lines
            Pattern.compile("^[0-9]+\\s+[A-Za-z]"),               // Page num + term
            Pattern.compile("^\\d+$")                             // Just a page number
    };

    public PDFIndexer(String indexDir) throws IOException {
        this(indexDir, true);
    }

    public PDFIndexer(String indexDir, boolean enableFiltering) throws IOException {
        FSDirectory dir = FSDirectory.open(Paths.get(indexDir));
        IndexWriterConfig config = new IndexWriterConfig(new StandardAnalyzer());
        this.writer = new IndexWriter(dir, config);
        this.enableFiltering = enableFiltering;
    }

    private boolean shouldSkipParagraph(String paragraph) {
        if (!enableFiltering) return false;
        String trimmed = paragraph.trim();

        if (trimmed.isEmpty())
            return true;

        // Always skip obvious section headers
        for (Pattern pattern : SKIP_SECTION_PATTERNS) {
            if (pattern.matcher(trimmed).matches()) {
                return true;
            }
        }

        // Skip obvious junk patterns
        for (Pattern pattern : EXTRA_JUNK_PATTERNS) {
            if (pattern.matcher(trimmed).matches()) {
                return true;
            }
        }

        // Skip if extremely short and no sentence punctuation (likely a term)
        if (trimmed.length() < 40 && !trimmed.matches(".*[.!?]$")) {
            return true;
        }

        // Skip if more than 80% of chars are digits (page numbers, numeric tables)
        long digitCount = trimmed.chars().filter(Character::isDigit).count();
        if ((double) digitCount / trimmed.length() > 0.8) {
            return true;
        }

        // Skip if it looks like a Table of Contents entry
        if (trimmed.matches("^.{0,40}\\.{3,}\\s*\\d+$")) {
            return true;
        }

        return false; // Keep otherwise
    }

    public void indexPDF(File pdfFile, String sourceUrl) throws IOException {
        try (PDDocument document = PDDocument.load(pdfFile)) {
            PDFTextStripper stripper = new PDFTextStripper();
            String content = stripper.getText(document);

            String[] rawLines = content.split("\\r?\\n");
            StringBuilder paragraphBuilder = new StringBuilder();
            List<String> paragraphs = new ArrayList<>();

            for (String line : rawLines) {
                line = line.trim();
                if (line.isEmpty()) {
                    if (paragraphBuilder.length() > 0) {
                        paragraphs.add(paragraphBuilder.toString().trim());
                        paragraphBuilder.setLength(0);
                    }
                    continue;
                }

                if (paragraphBuilder.length() > 0 &&
                        !paragraphBuilder.toString().matches(".*[.!?;:]$")) {
                    paragraphBuilder.append(" ").append(line);
                } else {
                    if (paragraphBuilder.length() > 0) {
                        paragraphs.add(paragraphBuilder.toString().trim());
                    }
                    paragraphBuilder.setLength(0);
                    paragraphBuilder.append(line);
                }
            }
            if (paragraphBuilder.length() > 0) {
                paragraphs.add(paragraphBuilder.toString().trim());
            }

            int paraIndex = 1;
            for (String paragraph : paragraphs) {
                if (shouldSkipParagraph(paragraph)) {
                    filteredCount.incrementAndGet();
                    continue;
                }

                Document luceneDoc = new Document();
                luceneDoc.add(new TextField("contents", paragraph, Field.Store.YES));
                luceneDoc.add(new StringField("filename", pdfFile.getName(), Field.Store.YES));
                luceneDoc.add(new StringField("path", pdfFile.getAbsolutePath(), Field.Store.YES));
                luceneDoc.add(new StoredField("source_url", sourceUrl));
                luceneDoc.add(new IntPoint("paragraph_id", paraIndex));
                luceneDoc.add(new StoredField("paragraph_id_display", paraIndex));

                // ===== New is_glossary_index flag =====
                boolean isGlossaryIndex = false;
                for (Pattern pattern : SKIP_SECTION_PATTERNS) {
                    if (pattern.matcher(paragraph.trim()).matches()) { isGlossaryIndex = true; break; }
                }
                if (!isGlossaryIndex) {
                    for (Pattern pattern : EXTRA_JUNK_PATTERNS) {
                        if (pattern.matcher(paragraph.trim()).matches()) { isGlossaryIndex = true; break; }
                    }
                }
                luceneDoc.add(new StringField("is_glossary_index", Boolean.toString(isGlossaryIndex), Field.Store.YES));

                // Skip if flagged as glossary/index and filtering is enabled
                if (isGlossaryIndex && enableFiltering) {
                    filteredCount.incrementAndGet();
                    continue;
                }

                paraIndex++;
                writer.addDocument(luceneDoc);
            }

            System.out.println("Indexed " + (paraIndex - 1) +
                    " paragraph(s) from " + pdfFile.getName() +
                    ", skipped " + filteredCount.get());
        }
    }

    public void indexPdfDirectory(String folderPath, Map<String, String> urlMap) throws IOException {
        File folder = new File(folderPath);
        File[] files = folder.listFiles((dir, name) -> name.toLowerCase().endsWith(".pdf"));

        if (files != null) {
            Arrays.sort(files);
            for (File pdfFile : files) {
                String sourceUrl = urlMap.getOrDefault(pdfFile.getName(), "unknown");
                indexPDF(pdfFile, sourceUrl);
            }
        }
    }

    public int getFilteredCount() {
        return filteredCount.get();
    }

    public void indexPdfFile(File file) throws IOException {
        indexPDF(file, "unknown");
    }

    public void indexPdfDirectory(String folderPath) throws IOException {
        indexPdfDirectory(folderPath, new HashMap<>()); // No URL map
    }

    public void close() throws IOException {
        writer.close();
    }
}

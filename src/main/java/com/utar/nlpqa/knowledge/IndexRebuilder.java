package com.utar.nlpqa.knowledge;

import java.io.IOException;

public class IndexRebuilder {
    public static void main(String[] args) {
        String pdfDirectoryPath = "src/main/resources/pdfs"; // adjust this
        String indexDirectoryPath = "LuceneIndex"; // adjust this
        boolean enableFiltering = true; // toggle

        try {
            PDFIndexer indexer = new PDFIndexer(indexDirectoryPath, enableFiltering);
            indexer.indexPdfDirectory(pdfDirectoryPath);
            indexer.close();

            System.out.println("Lucene index rebuilt successfully.");
            if (enableFiltering) {
                System.out.println("[INFO] Filtered out " + indexer.getFilteredCount() + " paragraphs during indexing.");
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}

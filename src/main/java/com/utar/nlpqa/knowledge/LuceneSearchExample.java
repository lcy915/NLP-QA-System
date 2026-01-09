package com.utar.nlpqa.knowledge;

import org.apache.lucene.analysis.standard.StandardAnalyzer;
import org.apache.lucene.document.Document;
import org.apache.lucene.index.DirectoryReader;
import org.apache.lucene.queryparser.classic.QueryParser;
import org.apache.lucene.search.*;
import org.apache.lucene.store.FSDirectory;

import java.nio.file.Paths;

public class LuceneSearchExample {

    public static void main(String[] args) {
        try {
            String indexPath = "LuceneIndex"; // Your index path
            String queryStr = "Query expansion reformulates"; // Change this to any word known to exist in your PDF

            DirectoryReader reader = DirectoryReader.open(FSDirectory.open(Paths.get(indexPath)));
            IndexSearcher searcher = new IndexSearcher(reader);
            StandardAnalyzer analyzer = new StandardAnalyzer();

            QueryParser parser = new QueryParser("contents", analyzer); // "contents" is the field that holds text
            Query query = parser.parse(queryStr);

            TopDocs results = searcher.search(query, 10);
            System.out.println("Found " + results.totalHits + " matching document(s):");

            for (ScoreDoc hit : results.scoreDocs) {
                Document doc = searcher.doc(hit.doc);
                String filename = doc.get("filename");
                String path = doc.get("path");
                System.out.println("File: " + filename + " | Path: " + path);
            }

            reader.close();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}

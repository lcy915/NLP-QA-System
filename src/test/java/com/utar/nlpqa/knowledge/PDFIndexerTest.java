package com.utar.nlpqa.knowledge;

import org.apache.lucene.index.DirectoryReader;
import org.apache.lucene.store.FSDirectory;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.junit.jupiter.api.*;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;

import static org.junit.jupiter.api.Assertions.*;

class PDFIndexerTest {

    private Path tempIndexDir;
    private PDFIndexer pdfIndexer;

    @BeforeEach
    void setUp() throws Exception {
        tempIndexDir = Files.createTempDirectory("index");
        pdfIndexer = new PDFIndexer(tempIndexDir.toString(), true);
    }

    @AfterEach
    void tearDown() throws Exception {
        pdfIndexer.close();
        if (Files.exists(tempIndexDir)) {
            tempIndexDir.toFile().deleteOnExit();
        }
    }

    private File createTempPdf(String text) throws Exception {
        File tempPdf = Files.createTempFile("testpdf", ".pdf").toFile();
        try (PDDocument doc = new PDDocument()) {
            PDPage page = new PDPage(PDRectangle.A4);
            doc.addPage(page);
            PDPageContentStream content = new PDPageContentStream(doc, page);
            content.beginText();
            content.setFont(PDType1Font.HELVETICA, 12);
            content.newLineAtOffset(50, 750);
            content.showText(text);
            content.endText();
            content.close();
            doc.save(tempPdf);
        }
        return tempPdf;
    }

    @Test
    void testIndexPDFAddsDocuments() throws Exception {
        File pdf = createTempPdf("This is a test paragraph with a sentence.");
        pdfIndexer.indexPDF(pdf, "http://example.com");
        pdfIndexer.close();

        // Open index to verify doc count > 0
        try (DirectoryReader reader = DirectoryReader.open(FSDirectory.open(tempIndexDir))) {
            assertTrue(reader.numDocs() > 0, "Index should contain at least one doc");
        }
    }

    @Test
    void testIndexPDFStoresExpectedFields() throws Exception {
        // Create a test PDF with known content
        String paragraph = "This is a test paragraph with Lucene fields.";
        File pdf = createTempPdf(paragraph);
        pdfIndexer.indexPDF(pdf, "http://example.com/source");
        pdfIndexer.close();

        try (DirectoryReader reader = DirectoryReader.open(FSDirectory.open(tempIndexDir))) {
            assertTrue(reader.numDocs() > 0, "Index should have docs");

            // Get the first document
            org.apache.lucene.document.Document doc = reader.document(0);

            // Verify fields stored
            String contents = doc.get("contents");
            String filename = doc.get("filename");
            String path = doc.get("path");
            String sourceUrl = doc.get("source_url");
            String paragraphId = doc.get("paragraph_id_display");
            String glossaryFlag = doc.get("is_glossary_index");

            assertNotNull(contents, "Contents field should be stored");
            assertTrue(contents.contains("test paragraph"), "Contents should match PDF text");

            assertEquals(pdf.getName(), filename, "Filename should match PDF file name");
            assertEquals(pdf.getAbsolutePath(), path, "Path should match PDF absolute path");
            assertEquals("http://example.com/source", sourceUrl, "Source URL should match");
            assertNotNull(paragraphId, "Paragraph ID should be stored");
            assertEquals("false", glossaryFlag, "Glossary flag should be false for normal paragraph");
        }
    }

    @Test
    void testFilteringSkipsGlossary() throws Exception {
        File pdf = createTempPdf("Glossary"); // triggers skip pattern
        pdfIndexer.indexPDF(pdf, "http://example.com");

        assertTrue(pdfIndexer.getFilteredCount() > 0, "Filtered count should increase for glossary content");
    }

    @Test
    void testIndexPdfDirectoryWorks() throws Exception {
        File pdf = createTempPdf("Some valid content here.");
        Path folder = Files.createTempDirectory("pdfs");
        File target = new File(folder.toFile(), "test.pdf");
        Files.copy(pdf.toPath(), target.toPath());

        pdfIndexer.indexPdfDirectory(folder.toString(), new HashMap<>());
        pdfIndexer.close();

        try (DirectoryReader reader = DirectoryReader.open(FSDirectory.open(tempIndexDir))) {
            assertTrue(reader.numDocs() > 0, "Index should have docs after indexing directory");
        }
    }

    @Test
    void testCloseDoesNotThrow() throws Exception {
        assertDoesNotThrow(() -> pdfIndexer.close(), "Close should not throw exceptions");
    }
}

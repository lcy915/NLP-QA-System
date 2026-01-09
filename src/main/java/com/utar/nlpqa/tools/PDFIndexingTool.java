package com.utar.nlpqa.tools;

import com.utar.nlpqa.knowledge.PDFIndexer;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.VBox;
import javafx.stage.*;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class PDFIndexingTool extends Application {

    private ListView<File> pdfFilesListView;
    private List<File> selectedPDFFiles = new ArrayList<>();
    private TextField indexDirField;
    private Label statusLabel;

    @Override
    public void start(Stage stage) {
        // ListView to display selected files
        pdfFilesListView = new ListView<>();
        pdfFilesListView.setPlaceholder(new Label("No PDF files selected"));
        setupContextMenu();

        // Button to select multiple PDF files
        Button browsePDFsBtn = new Button("Browse PDF Files");
        browsePDFsBtn.setOnAction(e -> choosePDFFiles(stage));

        // TextField and button to choose index directory
        indexDirField = new TextField();
        indexDirField.setPromptText("Select folder to store Lucene index");

        Button browseIndexBtn = new Button("Browse Index Folder");
        browseIndexBtn.setOnAction(e -> chooseIndexDirectory(stage));

        // Button to start indexing
        Button indexButton = new Button("Index PDFs");
        indexButton.setOnAction(e -> indexPDFs());

        // Status label
        statusLabel = new Label();

        // Layout
        VBox root = new VBox(10, pdfFilesListView, browsePDFsBtn, indexDirField, browseIndexBtn, indexButton, statusLabel);
        root.setPadding(new javafx.geometry.Insets(15));

        // Scene
        Scene scene = new Scene(root, 500, 350);
        stage.setTitle("PDF Indexing Tool");
        stage.setScene(scene);
        stage.show();
    }

    private void choosePDFFiles(Stage stage) {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Select PDF Files");
        fileChooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("PDF Files", "*.pdf"));

        List<File> files = fileChooser.showOpenMultipleDialog(stage);
        if (files != null && !files.isEmpty()) {
            for (File file : files) {
                if (!selectedPDFFiles.contains(file)) {
                    selectedPDFFiles.add(file);
                    pdfFilesListView.getItems().add(file);
                }
            }
        }
    }

    private void chooseIndexDirectory(Stage stage) {
        DirectoryChooser directoryChooser = new DirectoryChooser();
        File selectedDir = directoryChooser.showDialog(stage);
        if (selectedDir != null) {
            indexDirField.setText(selectedDir.getAbsolutePath());
        }
    }

    private void indexPDFs() {
        String indexDir = indexDirField.getText();

        if (selectedPDFFiles.isEmpty() || indexDir.isEmpty()) {
            statusLabel.setText("Please select PDF files and index directory.");
            return;
        }

        try {
            PDFIndexer indexer = new PDFIndexer(indexDir);
            for (File pdf : selectedPDFFiles) {
                indexer.indexPdfFile(pdf); // Make sure this method exists in your PDFIndexer
            }
            indexer.close();
            statusLabel.setText("Indexing complete!");
        } catch (Exception e) {
            e.printStackTrace();
            statusLabel.setText("Failed to index PDFs: " + e.getMessage());
        }
    }

    private void setupContextMenu() {
        pdfFilesListView.setCellFactory(lv -> {
            ListCell<File> cell = new ListCell<>() {
                @Override
                protected void updateItem(File item, boolean empty) {
                    super.updateItem(item, empty);
                    setText(empty || item == null ? null : item.getAbsolutePath());
                }
            };

            ContextMenu contextMenu = new ContextMenu();
            MenuItem removeItem = new MenuItem("Remove");
            removeItem.setOnAction(e -> {
                File file = cell.getItem();
                if (file != null) {
                    selectedPDFFiles.remove(file);
                    pdfFilesListView.getItems().remove(file);
                }
            });
            contextMenu.getItems().add(removeItem);

            cell.setOnMouseClicked(event -> {
                if (event.getButton() == MouseButton.SECONDARY && !cell.isEmpty()) {
                    contextMenu.show(cell, event.getScreenX(), event.getScreenY());
                }
            });

            return cell;
        });
    }

    public static void main(String[] args) {
        launch(args);
    }
}

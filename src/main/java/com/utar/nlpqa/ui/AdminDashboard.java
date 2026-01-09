package com.utar.nlpqa.ui;

import com.utar.nlpqa.NLPController;
import com.utar.nlpqa.knowledge.PDFIndexer;
import com.utar.nlpqa.auth.User;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.stage.*;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class AdminDashboard {

    private final NLPController controller;
    private final User currentUser;

    private final List<File> selectedPDFFiles = new ArrayList<>();
    private TextField indexDirField;
    private Label statusLabel;
    private ListView<File> pdfFilesListView;

    public AdminDashboard(NLPController controller, User currentUser) {
        this.controller = controller;
        this.currentUser = currentUser;
    }

    public void start(Stage stage) {
        BorderPane root = new BorderPane();

        // Background image
        BackgroundImage backgroundImage = new BackgroundImage(
                new Image("images/admin_home.png", 1000, 700, false, true),
                BackgroundRepeat.NO_REPEAT,
                BackgroundRepeat.NO_REPEAT,
                BackgroundPosition.CENTER,
                new BackgroundSize(BackgroundSize.AUTO, BackgroundSize.AUTO,
                        false, false, true, true)
        );
        root.setBackground(new Background(backgroundImage));

        // Header
        root.setTop(buildHeader(stage));

        // Center card layout
        root.setCenter(buildCenter(stage));

        // Scene
        Scene scene = new Scene(root, 1000, 700);
        stage.setTitle("Admin Dashboard – Local Index Management");
        stage.setScene(scene);
        stage.show();
    }

    private HBox buildHeader(Stage stage) {
        HBox headerBox = new HBox(15);
        headerBox.setPadding(new Insets(20));
        headerBox.setAlignment(Pos.CENTER_LEFT);

        Label titleLabel = new Label("Admin Dashboard – Local Index Management");
        titleLabel.setStyle("-fx-font-size: 22px; -fx-font-weight: bold; -fx-text-fill: #1a237e;");

        Label userLabel = new Label("Logged in as: " + currentUser.getUsername() +
                " (" + currentUser.getRole() + ")");
        userLabel.setStyle("-fx-text-fill: #1a237e; -fx-font-size: 14px;");

        Button logoutButton = new Button("Logout");
        logoutButton.setStyle(
                "-fx-background-color: #d32f2f; -fx-text-fill: white; -fx-font-weight: bold; " +
                        "-fx-padding: 8px 20px; -fx-background-radius: 6; -fx-font-size: 13px;"
        );
        logoutButton.setOnMouseEntered(e -> logoutButton.setStyle(
                "-fx-background-color: #b71c1c; -fx-text-fill: white; -fx-font-weight: bold; " +
                        "-fx-padding: 8px 20px; -fx-background-radius: 6; -fx-font-size: 13px;"
        ));
        logoutButton.setOnMouseExited(e -> logoutButton.setStyle(
                "-fx-background-color: #d32f2f; -fx-text-fill: white; -fx-font-weight: bold; " +
                        "-fx-padding: 8px 20px; -fx-background-radius: 6; -fx-font-size: 13px;"
        ));

        logoutButton.setOnAction(e -> {
            stage.close();
            javafx.application.Platform.runLater(() -> {
                Stage loginStage = new Stage();
                LoginScreen loginScreen = new LoginScreen(controller, null);
                loginScreen.start(loginStage);
            });
        });

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        headerBox.getChildren().addAll(titleLabel, spacer, userLabel, logoutButton);

        return headerBox;
    }

    private VBox buildCenter(Stage stage) {
        VBox cardBox = new VBox(15);
        cardBox.setAlignment(Pos.CENTER);
        cardBox.setPadding(new Insets(30));
        cardBox.setMaxWidth(700);
        cardBox.setStyle(
                "-fx-background-color: rgba(255,255,255,0.92); -fx-background-radius: 12; -fx-padding: 25;"
        );

        // PDF list
        pdfFilesListView = new ListView<>();
        pdfFilesListView.setPlaceholder(new Label("No PDF files selected"));
        pdfFilesListView.setPrefHeight(250);

        pdfFilesListView.setCellFactory(listView -> createPDFListCell());

        Button browsePDFsBtn = new Button("Browse PDF Files");
        browsePDFsBtn.setStyle("-fx-background-color: #1976d2; -fx-text-fill: white; -fx-font-weight: bold; -fx-font-size: 14px;");
        browsePDFsBtn.setOnAction(e -> choosePDFFiles(stage));

        indexDirField = new TextField();
        indexDirField.setPromptText("Select folder to store Lucene index");
        indexDirField.setStyle("-fx-font-size: 13px;");

        Button browseIndexBtn = new Button("Browse Index Folder");
        browseIndexBtn.setStyle("-fx-background-color: #388e3c; -fx-text-fill: white; -fx-font-weight: bold; -fx-font-size: 14px;");
        browseIndexBtn.setOnAction(e -> chooseIndexDirectory(stage));

        Button indexButton = new Button("Index PDFs");
        indexButton.setStyle("-fx-background-color: #f57c00; -fx-text-fill: white; -fx-font-weight: bold; -fx-font-size: 14px;");
        indexButton.setOnAction(e -> indexPDFs());

        statusLabel = new Label();
        statusLabel.setStyle("-fx-text-fill: #1a237e; -fx-font-weight: bold; -fx-font-size: 13px;");

        cardBox.getChildren().addAll(pdfFilesListView, browsePDFsBtn, indexDirField,
                browseIndexBtn, indexButton, statusLabel);

        VBox centerWrapper = new VBox(cardBox);
        centerWrapper.setAlignment(Pos.CENTER);
        return centerWrapper;
    }

    private ListCell<File> createPDFListCell() {
        return new ListCell<>() {
            private final HBox content;
            private final Label fileName;
            private final Button deleteBtn;

            {
                ImageView icon = new ImageView(new Image("images/pdf_icon.png"));
                icon.setFitWidth(22);
                icon.setFitHeight(22);

                fileName = new Label();
                fileName.setStyle("-fx-font-size: 14px; -fx-text-fill: #333333; -fx-font-weight: bold;");

                ImageView trashIcon = new ImageView(new Image("images/trash_icon.png"));
                trashIcon.setFitWidth(18);
                trashIcon.setFitHeight(18);

                deleteBtn = new Button();
                deleteBtn.setGraphic(trashIcon);
                deleteBtn.setStyle("-fx-background-color: transparent; -fx-cursor: hand;");
                deleteBtn.setOnMouseEntered(e -> deleteBtn.setStyle("-fx-background-color: #ffeeee; -fx-cursor: hand;"));
                deleteBtn.setOnMouseExited(e -> deleteBtn.setStyle("-fx-background-color: transparent; -fx-cursor: hand;"));

                content = new HBox(12, icon, fileName, deleteBtn);
                content.setAlignment(Pos.CENTER_LEFT);
                content.setPadding(new Insets(5, 10, 5, 10));
                HBox.setHgrow(fileName, Priority.ALWAYS);
            }

            @Override
            protected void updateItem(File item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                } else {
                    fileName.setText(item.getName());
                    deleteBtn.setOnAction(e -> {
                        selectedPDFFiles.remove(item);
                        pdfFilesListView.getItems().remove(item);
                    });
                    setGraphic(content);
                }
            }
        };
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
            statusLabel.setText("⚠ Please select PDF files and index directory.");
            return;
        }

        try {
            PDFIndexer indexer = new PDFIndexer(indexDir);
            for (File pdf : selectedPDFFiles) {
                indexer.indexPdfFile(pdf);
            }
            indexer.close();
            statusLabel.setText("✅ Indexing complete!");
        } catch (Exception e) {
            e.printStackTrace();
            statusLabel.setText("❌ Failed to index PDFs: " + e.getMessage());
        }
    }
}

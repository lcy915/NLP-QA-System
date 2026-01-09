package com.utar.nlpqa.ui;

import com.utar.nlpqa.NLPController;
import com.utar.nlpqa.auth.User;
import com.utar.nlpqa.nlp.RetrievedParagraph;
import javafx.application.HostServices;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Stage;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class NLPQuestionAnsweringUI {

    private final NLPController controller;
    private final HostServices hostServices;
    private final User currentUser;

    private TextArea queryInput;
    private TextArea baselineTextArea;
    private TextArea enhancedTextArea;
    private Label statusLabel;

    public NLPQuestionAnsweringUI(NLPController controller, HostServices hostServices, User currentUser) {
        if (controller == null || hostServices == null || currentUser == null) {
            throw new IllegalArgumentException("Controller, HostServices, and User must not be null");
        }
        this.controller = controller;
        this.hostServices = hostServices;
        this.currentUser = currentUser;
    }

    public void start(Stage primaryStage) {
        BorderPane root = new BorderPane();
        root.setPadding(new Insets(15));

        // Header
        root.setTop(buildHeader(primaryStage));

        // Center content
        root.setCenter(buildMainContent());

        // Status bar
        root.setBottom(buildStatusBar());

        Scene scene = new Scene(root, 1100, 650);
        scene.getStylesheets().add(getClass().getResource("/styles/app.css").toExternalForm());

        primaryStage.setTitle("Java-Based NLP Question Answering System");
        primaryStage.setScene(scene);
        primaryStage.show();
    }

    private HBox buildHeader(Stage primaryStage) {
        Label titleLabel = new Label("UTAR SE Academic Question Answering System");
        titleLabel.getStyleClass().add("app-title");

        Label userLabel = new Label("Logged in as: " + currentUser.getUsername() +
                " (" + currentUser.getRole() + ")");
        userLabel.getStyleClass().add("user-label");

        Button logoutButton = new Button("Logout");
        logoutButton.getStyleClass().add("logout-button");
        logoutButton.setOnAction(e -> handleLogout(primaryStage));

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox header = new HBox(15, titleLabel, spacer, userLabel, logoutButton);
        header.setPadding(new Insets(0, 0, 15, 0));
        header.setAlignment(Pos.CENTER_LEFT);

        return header;
    }

    private VBox buildMainContent() {
        Label queryLabel = new Label("Enter your academic question:");
        queryInput = new TextArea();
        queryInput.setPromptText("Type your software engineering question here...");
        queryInput.setPrefRowCount(3);
        queryInput.setWrapText(true);

        Button submitButton = new Button("Submit Query");
        submitButton.getStyleClass().add("submit-button");
        submitButton.setDefaultButton(true);
        submitButton.setOnAction(e -> handleQuestionSubmission());

        Label responseLabel = new Label("Comparison of Results:");

        // Output areas
        baselineTextArea = createOutputArea();
        enhancedTextArea = createOutputArea();

        VBox baselineBox = new VBox(5, new Label("Baseline (Lucene only)"), baselineTextArea);
        baselineBox.getStyleClass().add("result-box");

        VBox enhancedBox = new VBox(5, new Label("Enhanced (Lucene + Semantic Reranking)"), enhancedTextArea);
        enhancedBox.getStyleClass().add("result-box");

        SplitPane resultsPane = new SplitPane(baselineBox, enhancedBox);
        resultsPane.setDividerPositions(0.5);

        VBox centerBox = new VBox(12, queryLabel, queryInput, submitButton, responseLabel, resultsPane);
        centerBox.setFillWidth(true);

        return centerBox;
    }

    private HBox buildStatusBar() {
        statusLabel = new Label("Ready");
        statusLabel.getStyleClass().add("status-label");

        HBox statusBar = new HBox(statusLabel);
        statusBar.setPadding(new Insets(10, 0, 0, 0));
        return statusBar;
    }

    private TextArea createOutputArea() {
        TextArea textArea = new TextArea();
        textArea.setEditable(false);
        textArea.setWrapText(true);
        textArea.setPrefHeight(350);
        textArea.getStyleClass().add("result-text");
        return textArea;
    }

    private void handleLogout(Stage primaryStage) {
        primaryStage.close();
        javafx.application.Platform.runLater(() -> {
            Stage loginStage = new Stage();
            LoginScreen loginScreen = new LoginScreen(controller, hostServices);
            loginScreen.start(loginStage);
        });
    }

    private void handleQuestionSubmission() {
        String question = queryInput.getText().trim();

        if (question.isEmpty()) {
            showAlert("Input Error", "Please enter a question before submitting.");
            return;
        }

        if (question.length() > 500) {
            showAlert("Input Error", "Please simplify your question (max 500 characters).");
            return;
        }

        statusLabel.setText("Processing your question...");

        new Thread(() -> {
            try {
                List<String> singleQueryList = java.util.Collections.singletonList(question);

                Map<String, Map<String, List<RetrievedParagraph>>> batchResults =
                        controller.retrieveWithComparison(singleQueryList, 5);

                Map<String, List<RetrievedParagraph>> results = batchResults.get(question);

                String baselineText = results.get("baseline").stream()
                        .map(RetrievedParagraph::getContent)
                        .collect(Collectors.joining("\n\n"));

                String enhancedText = results.get("enhanced").stream()
                        .map(RetrievedParagraph::getContent)
                        .collect(Collectors.joining("\n\n"));

                javafx.application.Platform.runLater(() -> {
                    baselineTextArea.setText(baselineText.isEmpty() ? "No baseline results." : baselineText);
                    enhancedTextArea.setText(enhancedText.isEmpty() ? "No enhanced results." : enhancedText);
                    statusLabel.setText("Comparison ready.");
                });

            } catch (Exception e) {
                javafx.application.Platform.runLater(() -> {
                    showAlert("Processing Error", "Failed to process question: " + e.getMessage());
                    statusLabel.setText("Error occurred");
                });
            }
        }).start();
    }

    private void showAlert(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.WARNING);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}

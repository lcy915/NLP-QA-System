package com.utar.nlpqa.ui;

import com.utar.nlpqa.NLPController;
import com.utar.nlpqa.auth.User;
import javafx.application.Application;
import javafx.application.HostServices;
import javafx.beans.binding.Bindings;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Stage;

public class LoginScreen extends Application {

    private final NLPController controller;
    private final HostServices hostServices;

    public LoginScreen(NLPController controller, HostServices hostServices) {
        this.controller = controller;
        this.hostServices = hostServices;
    }

    @Override
    public void start(Stage primaryStage) {
        primaryStage.setTitle("Login - UTAR SE Academic Q&A System");

        // === Root with background image ===
        StackPane root = new StackPane();
        String imageUrl = getClass().getResource("/images/background.png").toExternalForm();
        root.setStyle(
                "-fx-background-image: url('" + imageUrl + "');" +
                        "-fx-background-repeat: no-repeat;" +
                        "-fx-background-size: cover;"
        );

        // === Card box for login ===
        VBox card = new VBox(15);
        card.setPadding(new Insets(25));
        card.setAlignment(Pos.CENTER);
        card.setStyle(
                "-fx-background-color: rgba(255, 255, 255, 0.9);" +
                        "-fx-background-radius: 12;" +
                        "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.3), 15, 0.5, 0, 0);"
        );

        // Bind card width to 40% of root width (min 300, max 600)
        card.maxWidthProperty().bind(Bindings.createDoubleBinding(
                () -> Math.max(300, Math.min(root.getWidth() * 0.4, 600)),
                root.widthProperty()
        ));

        Label titleLabel = new Label("UTAR SE Academic Q&A System");
        titleLabel.setStyle("-fx-font-size: 20px; -fx-font-weight: bold; -fx-text-fill: #2C3E50;");

        Label subtitleLabel = new Label("Please log in to continue");
        subtitleLabel.setStyle("-fx-font-size: 13px; -fx-text-fill: #555;");

        GridPane grid = new GridPane();
        grid.setAlignment(Pos.CENTER);
        grid.setHgap(10);
        grid.setVgap(10);

        Label userNameLabel = new Label("Username:");
        TextField userNameField = new TextField();
        userNameField.setPromptText("Enter username");

        Label pwLabel = new Label("Password:");
        PasswordField pwBox = new PasswordField();
        pwBox.setPromptText("Enter password");

        TextField pwVisibleBox = new TextField();
        pwVisibleBox.setManaged(false);
        pwVisibleBox.setVisible(false);
        pwVisibleBox.setPromptText("Enter password");
        pwVisibleBox.textProperty().bindBidirectional(pwBox.textProperty());

        CheckBox showPassword = new CheckBox("Show Password");
        showPassword.setOnAction(e -> {
            boolean show = showPassword.isSelected();
            pwVisibleBox.setManaged(show);
            pwVisibleBox.setVisible(show);
            pwBox.setManaged(!show);
            pwBox.setVisible(!show);
        });

        Label messageLabel = new Label();
        messageLabel.setStyle("-fx-text-fill: red; -fx-font-size: 12px;");

        Button btn = new Button("Sign in");
        btn.setStyle("-fx-font-size: 14px; -fx-padding: 8 20; -fx-background-color: #2E86C1; -fx-text-fill: white;");
        btn.setDefaultButton(true);

        // Arrange form
        grid.add(userNameLabel, 0, 0);
        grid.add(userNameField, 1, 0);
        grid.add(pwLabel, 0, 1);
        grid.add(pwBox, 1, 1);
        grid.add(pwVisibleBox, 1, 1);
        grid.add(showPassword, 1, 2);
        grid.add(btn, 1, 3);
        grid.add(messageLabel, 1, 4);

        card.getChildren().addAll(titleLabel, subtitleLabel, grid);
        root.getChildren().add(card);
        StackPane.setAlignment(card, Pos.CENTER);
        StackPane.setMargin(card, new Insets(20));
        VBox.setVgrow(card, Priority.NEVER);

        // Button action
        btn.setOnAction(e -> {
            String username = userNameField.getText().trim();
            String password = pwBox.isVisible() ? pwBox.getText().trim() : pwVisibleBox.getText().trim();

            if (username.isEmpty() || password.isEmpty()) {
                messageLabel.setText("Please enter username and password.");
                return;
            }

            if ("admin".equalsIgnoreCase(username) && "admin123".equals(password)) {
                User adminUser = new User(username, "Admin");
                Stage adminStage = new Stage();
                AdminDashboard adminUI = new AdminDashboard(controller, adminUser);
                adminUI.start(adminStage);
                primaryStage.close();
                messageLabel.setText("");

            } else if ("student".equalsIgnoreCase(username) && "student123".equals(password)) {
                User studentUser = new User(username, "Student");
                Stage mainStage = new Stage();
                NLPQuestionAnsweringUI mainUI =
                        new NLPQuestionAnsweringUI(controller, hostServices, studentUser);
                mainUI.start(mainStage);
                primaryStage.close();
                messageLabel.setText("");

            } else {
                messageLabel.setText("Invalid credentials.");
            }
        });

        Scene scene = new Scene(root, 800, 500);
        primaryStage.setScene(scene);
        primaryStage.show();
    }
}

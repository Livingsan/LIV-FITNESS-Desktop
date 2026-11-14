package org.example.gymmanagementapp;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

import java.io.IOException;

public class LoginController {

    @FXML private TextField usernameField;
    @FXML private PasswordField passwordField;
    @FXML private Label messageLabel;

    @FXML
    private void handleLoginButton(ActionEvent event) {
        String username = usernameField.getText() != null ? usernameField.getText().trim() : "";
        String password = passwordField.getText() != null ? passwordField.getText() : "";

        if (username.isEmpty() || password.isEmpty()) {
            messageLabel.setText("Enter both username and password.");
            messageLabel.setTextFill(javafx.scene.paint.Color.RED);
            return;
        }

        try {
            SessionContext.logout();
            AuthApiService.LoginResponse response = new AuthApiService().login(username, password);
            String role = response.role();
            SessionContext.loginFromApi(response.username(), role, response.loginId(), response.memberId(), response.token());
            navigateToMainMenu(event, role);
        } catch (Exception e) {
            String err = e.getMessage();
            if (err != null && (err.contains("401") || err.toLowerCase().contains("unauthorized") || err.toLowerCase().contains("invalid username"))) {
                messageLabel.setText("Invalid username or password. Please verify credentials or create an account.");
            } else {
                messageLabel.setText(err == null ? "Unable to sign in." : err);
            }
            messageLabel.setTextFill(javafx.scene.paint.Color.RED);
        }
    }

    // Scene Switching Logic
    private void navigateToMainMenu(ActionEvent event, String role) {
        try {
            String fxmlFile = "";
            String title = "";

            if ("ADMIN".equalsIgnoreCase(role)) {
                fxmlFile = "admin-main-menu.fxml";
                title = "LIVFitness - Admin Dashboard";
            } else if ("MEMBER".equalsIgnoreCase(role)) {
                fxmlFile = "member-main-menu.fxml";
                title = "LIVFitness - Member Portal";
            } else {
                messageLabel.setText("Unknown user role: " + role);
                return;
            }

            FXMLLoader loader = new FXMLLoader(getClass().getResource("/" + fxmlFile));
            Parent root = loader.load();

            Stage stage = (Stage)((Node)event.getSource()).getScene().getWindow();
            stage.setScene(new Scene(root, 950, 650));
            stage.setTitle(title);
            stage.show();

        } catch (IOException e) {
            e.printStackTrace();
            messageLabel.setText("Error loading main menu: " + e.getMessage());
        }
    }

    @FXML
    private void handleRegisterButton(ActionEvent event) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/register-view.fxml"));
            Parent root = loader.load();

            Stage stage = (Stage)((Node)event.getSource()).getScene().getWindow();
            stage.setScene(new Scene(root, 800, 600));
            stage.setTitle("LIVFitness - Create Account");
            stage.show();
        } catch (IOException e) {
            e.printStackTrace();
            messageLabel.setText("Error loading registration form: " + e.getMessage());
        }
    }

    @FXML
    private void handleHomeButton(ActionEvent event) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/landing-view.fxml"));
            Parent root = loader.load();

            Stage stage = (Stage)((Node)event.getSource()).getScene().getWindow();
            stage.setScene(new Scene(root, 980, 680));
            stage.setTitle("LIVFitness");
            stage.show();
        } catch (IOException e) {
            e.printStackTrace();
            messageLabel.setText("Error returning to landing page: " + e.getMessage());
        }
    }

    @FXML
    private void handleExitButton() {
        SessionContext.logout();
        Stage stage = (Stage) usernameField.getScene().getWindow();
        stage.close();
    }
}

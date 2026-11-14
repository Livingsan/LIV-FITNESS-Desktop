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

public class RegisterController {

    @FXML private TextField regUsernameField;
    @FXML private PasswordField regPasswordField;
    @FXML private PasswordField confirmPasswordField;
    @FXML private TextField firstNameField;
    @FXML private TextField lastNameField;
    @FXML private TextField emailField;
    @FXML private TextField contactField;
    @FXML private TextField addressField;
    @FXML private Label regMessageLabel;

    @FXML
    private void handleRegisterNewUser() {
        String username = regUsernameField.getText() != null ? regUsernameField.getText().trim() : "";
        String password = regPasswordField.getText() != null ? regPasswordField.getText() : "";
        String confirmPassword = confirmPasswordField.getText() != null ? confirmPasswordField.getText() : "";
        String firstName = firstNameField.getText() != null ? firstNameField.getText().trim() : "";
        String lastName = lastNameField.getText() != null ? lastNameField.getText().trim() : "";
        String email = emailField.getText() != null ? emailField.getText().trim() : "";
        String contact = contactField.getText() != null ? contactField.getText().trim() : "";
        String address = addressField.getText() != null ? addressField.getText().trim() : "";

        // 1. Empty fields validation
        if (username.isBlank() || password.isBlank() || confirmPassword.isBlank() ||
            firstName.isBlank() || lastName.isBlank() || email.isBlank() || contact.isBlank()) {
            regMessageLabel.setText("Please complete all required fields (*).");
            regMessageLabel.setTextFill(javafx.scene.paint.Color.RED);
            return;
        }

        // 2. Email & phone format validation
        if (!ValidationUtils.isValidEmail(email)) {
            regMessageLabel.setText("Please enter a valid email address.");
            regMessageLabel.setTextFill(javafx.scene.paint.Color.RED);
            return;
        }

        if (!ValidationUtils.isValidPhone(contact)) {
            regMessageLabel.setText("Please enter a valid contact number (9-11 digits).");
            regMessageLabel.setTextFill(javafx.scene.paint.Color.RED);
            return;
        }

        // 3. Password mismatch validation
        if (!password.equals(confirmPassword)) {
            regMessageLabel.setText("Passwords do not match.");
            regMessageLabel.setTextFill(javafx.scene.paint.Color.RED);
            return;
        }
        if (password.length() < 10) {
            regMessageLabel.setText("Password must be at least 10 characters.");
            regMessageLabel.setTextFill(javafx.scene.paint.Color.RED);
            return;
        }

        try {
            SessionContext.logout();
            new AuthApiService().register(new AuthApiService.RegistrationRequest(
                    username, password, firstName, lastName, email, contact, address));

            regMessageLabel.setText("Registration successful! You can now log in.");
            regMessageLabel.setTextFill(javafx.scene.paint.Color.GREEN);

            // Clear input fields
            regUsernameField.clear();
            regPasswordField.clear();
            confirmPasswordField.clear();
            firstNameField.clear();
            lastNameField.clear();
            emailField.clear();
            contactField.clear();
            addressField.clear();

        } catch (Exception e) {
            e.printStackTrace();
            String errorMsg = e.getMessage() != null ? e.getMessage() : "Unable to register.";
            if (errorMsg.contains("409") || errorMsg.toLowerCase().contains("already taken") || errorMsg.toLowerCase().contains("already registered")) {
                regMessageLabel.setText("Registration failed: Username or email is already registered.");
            } else if (errorMsg.contains("401")) {
                regMessageLabel.setText("Registration failed: Unauthorized. Please check connection and try again.");
            } else {
                regMessageLabel.setText("Registration failed: " + errorMsg);
            }
            regMessageLabel.setTextFill(javafx.scene.paint.Color.RED);
        }
    }

    @FXML
    private void handleBackToLogin(ActionEvent event) throws IOException {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/login-view.fxml"));
        Parent root = loader.load();

        Stage stage = (Stage)((Node)event.getSource()).getScene().getWindow();
        stage.setScene(new Scene(root, 950, 650));
        stage.setTitle("LIVFitness - Sign In");
        stage.show();
    }
}

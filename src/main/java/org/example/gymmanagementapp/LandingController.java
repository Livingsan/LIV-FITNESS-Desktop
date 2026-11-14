package org.example.gymmanagementapp;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;

public class LandingController {

    private void navigateTo(ActionEvent event, String fxmlFile, String title) throws IOException {
        FXMLLoader loader = new FXMLLoader(getClass().getResource(fxmlFile));
        Parent root = loader.load();
        Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
        stage.setScene(new Scene(root, 980, 680));
        stage.setTitle(title);
        stage.show();
    }

    @FXML
    private void handleLogin(ActionEvent event) throws IOException {
        navigateTo(event, "/login-view.fxml", "LIVFitness - Sign In");
    }

    @FXML
    private void handleSignUp(ActionEvent event) throws IOException {
        navigateTo(event, "/register-view.fxml", "LIVFitness - Join Now");
    }

    @FXML
    private void handleExplorePrograms(ActionEvent event) throws IOException {
        // Members or public guests can navigate to view programs
        navigateTo(event, "/view-programs-view.fxml", "LIVFitness - Training Programs");
    }
}

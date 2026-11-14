package org.example.gymmanagementapp;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Label;
import javafx.stage.Stage;
import java.io.IOException;

public class MemberMenuController {

    @FXML private Label welcomeLabel;

    @FXML
    public void initialize() {
        if (welcomeLabel != null && SessionContext.getCurrentUser() != null) {
            welcomeLabel.setText("Welcome, " + SessionContext.getCurrentUser() + "!");
        }
    }

    private void navigateTo(ActionEvent event, String fxmlFile, String title) throws IOException {
        FXMLLoader loader = new FXMLLoader(getClass().getResource(fxmlFile));
        Parent root = loader.load();
        Stage stage = (Stage)((Node)event.getSource()).getScene().getWindow();
        stage.setScene(new Scene(root, 900, 600));
        stage.setTitle(title);
        stage.show();
    }

    @FXML
    private void handleHome(ActionEvent event) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Member Home");
        alert.setHeaderText("LIVFitness Portal");
        alert.setContentText("Welcome back, " + SessionContext.getCurrentUser() + "!\nUse your member portal to manage session bookings, check training programs, or inspect your membership status.");
        alert.showAndWait();
    }

    @FXML
    private void handleMyProfile(ActionEvent event) throws IOException {
        navigateTo(event, "/member-profile-view.fxml", "LIVFitness - My Profile & Membership");
    }

    @FXML
    private void handleMyMembership(ActionEvent event) throws IOException {
        navigateTo(event, "/member-profile-view.fxml", "LIVFitness - My Profile & Membership");
    }

    @FXML
    private void handleViewPrograms(ActionEvent event) throws IOException {
        navigateTo(event, "/view-programs-view.fxml", "LIVFitness - Available Programs");
    }

    @FXML
    private void handleMyBookings(ActionEvent event) throws IOException {
        navigateTo(event, "/manage-bookings-view.fxml", "LIVFitness - My Bookings");
    }

    // Backward-compatible handler
    @FXML
    private void handleManageBookings(ActionEvent event) throws IOException {
        handleMyBookings(event);
    }

    @FXML
    private void handleLogout(ActionEvent event) throws IOException {
        SessionContext.logout();
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/landing-view.fxml"));
        Parent root = loader.load();

        Stage stage = (Stage)((Node)event.getSource()).getScene().getWindow();
        stage.setScene(new Scene(root, 980, 680));
        stage.setTitle("LIVFitness");
        stage.show();
    }
}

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

public class AdminMenuController {

    @FXML private Label welcomeLabel;

    @FXML
    public void initialize() {
        if (welcomeLabel != null && SessionContext.getCurrentUser() != null) {
            welcomeLabel.setText("Logged in as: " + SessionContext.getCurrentUser() + " (ADMIN)");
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
    private void handleDashboard(ActionEvent event) throws IOException {
        navigateTo(event, "/admin-dashboard-view.fxml", "LIVFitness - Admin Dashboard");
    }

    @FXML
    private void handleManageMembers(ActionEvent event) throws IOException {
        navigateTo(event, "/member-view.fxml", "LIVFitness - Manage Members");
    }

    @FXML
    private void handleManageStaff(ActionEvent event) throws IOException {
        navigateTo(event, "/manage-staff-view.fxml", "LIVFitness - Manage Staff");
    }

    @FXML
    private void handleManagePrograms(ActionEvent event) throws IOException {
        navigateTo(event, "/manage-programs-view.fxml", "LIVFitness - Manage Programs");
    }

    @FXML
    private void handleManageBookings(ActionEvent event) throws IOException {
        navigateTo(event, "/manage-bookings-view.fxml", "LIVFitness - Manage Bookings");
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

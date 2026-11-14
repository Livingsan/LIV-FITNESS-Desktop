package org.example.gymmanagementapp;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.stage.Stage;
import java.io.IOException;

public class MainMenuController {

    /**
     * Helper method to change the scene of the current window.
     */
    private void changeScene(javafx.event.ActionEvent event, String fxmlFile, String title) throws IOException {
        // Use the event source (the button clicked) to get the current window (Stage)
        Stage stage = (Stage) ((Button) event.getSource()).getScene().getWindow();

        FXMLLoader fxmlLoader = new FXMLLoader(getClass().getResource("/" + fxmlFile));
        Scene scene = new Scene(fxmlLoader.load());

        stage.setTitle(title);
        stage.setScene(scene);
        stage.show();
    }

    // ----------------------------------------------------------------------
    // --- ADMIN BUTTON HANDLERS (Linked from admin-main-menu.fxml) ---
    // ----------------------------------------------------------------------

    @FXML
    public void handleManageStaff(javafx.event.ActionEvent event) throws IOException {
        System.out.println("Navigating to Manage Staff form...");
        // TODO: Implement navigation to manage-staff-view.fxml later
    }

    @FXML
    public void handleManagePrograms(javafx.event.ActionEvent event) throws IOException {
        System.out.println("Navigating to Manage Programs form...");
        // TODO: Implement navigation to manage-programs-view.fxml later
    }

    // ----------------------------------------------------------------------
    // --- MEMBER BUTTON HANDLERS (Linked from member-main-menu.fxml) ---
    // ----------------------------------------------------------------------

    @FXML
    public void handleManageBookings(javafx.event.ActionEvent event) throws IOException {
        // Loads the Manage Bookings form
        changeScene(event, "manage-bookings-view.fxml", "FitLife Gym - Manage Bookings");
    }

    @FXML
    public void handleViewPrograms(javafx.event.ActionEvent event) throws IOException {
        // *** FIX APPLIED HERE ***
        // This now loads the View Programs form (Requirement 4)
        changeScene(event, "view-programs-view.fxml", "FitLife Gym - Available Programs");
    }
}
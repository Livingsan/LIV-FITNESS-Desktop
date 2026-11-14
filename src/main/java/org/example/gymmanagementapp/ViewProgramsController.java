package org.example.gymmanagementapp;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.stage.Stage;

import java.io.IOException;

/**
 * Controller for Screen 1 of Member Program Viewing: Program Catalog, Filtering, and Quick Previews.
 */
public class ViewProgramsController {

    @FXML private TableView<Program> programTable;
    @FXML private TableColumn<Program, String> nameColumn;
    @FXML private TableColumn<Program, String> trainerColumn;
    @FXML private TableColumn<Program, String> scheduleColumn;
    @FXML private TableColumn<Program, Double> feeColumn;
    @FXML private TableColumn<Program, String> capacityColumn;
    @FXML private TableColumn<Program, String> descriptionColumn;

    @FXML private TextField searchField;
    @FXML private Label messageLabel;

    // Selected Program Preview Card
    @FXML private Label previewTitleLabel;
    @FXML private Label previewTrainerLabel;
    @FXML private Label previewFeeLabel;
    @FXML private Label previewScheduleLabel;
    @FXML private Button viewDetailsButton;
    @FXML private Button bookButton;

    private ProgramApiService programService;
    private ObservableList<Program> programList;
    private Program selectedProgram;

    @FXML
    public void initialize() {
        try {
            this.programService = new ProgramApiService();

            nameColumn.setCellValueFactory(new PropertyValueFactory<>("name"));
            trainerColumn.setCellValueFactory(new PropertyValueFactory<>("trainer"));
            scheduleColumn.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getScheduleDisplay()));
            scheduleColumn.setCellFactory(col -> new TableCell<Program, String>() {
                {
                    setWrapText(true);
                    setPrefHeight(Control.USE_COMPUTED_SIZE);
                }

                @Override
                protected void updateItem(String value, boolean empty) {
                    super.updateItem(value, empty);
                    setText(empty ? null : value);
                }
            });
            feeColumn.setCellValueFactory(new PropertyValueFactory<>("fee"));
            capacityColumn.setCellValueFactory(cell -> {
                Program p = cell.getValue();
                AvailabilityResult availability = programService.getAvailability(p);
                int capacity = availability.capacity > 0 ? availability.capacity : p.getMaxCapacity();
                return new SimpleStringProperty(availability.remaining + " / " + capacity);
            });
            descriptionColumn.setCellValueFactory(new PropertyValueFactory<>("description"));

            setupSelectionListener();
            loadPrograms();

            FilteredList<Program> filteredData = new FilteredList<>(programList, p -> true);

            searchField.textProperty().addListener((observable, oldValue, newValue) -> {
                filteredData.setPredicate(program -> {
                    if (newValue == null || newValue.isBlank()) {
                        return true;
                    }

                    String lowerCaseFilter = newValue.toLowerCase().trim();

                    return (program.getName() != null && program.getName().toLowerCase().contains(lowerCaseFilter))
                            || (program.getTrainer() != null && program.getTrainer().toLowerCase().contains(lowerCaseFilter))
                            || (program.getSchedule() != null && program.getSchedule().toLowerCase().contains(lowerCaseFilter))
                            || (program.getDescription() != null && program.getDescription().toLowerCase().contains(lowerCaseFilter));
                });
            });

            SortedList<Program> sortedData = new SortedList<>(filteredData);
            sortedData.comparatorProperty().bind(programTable.comparatorProperty());
            programTable.setItems(sortedData);

        } catch (Exception e) {
            e.printStackTrace();
            if (messageLabel != null) messageLabel.setText("System initialization failed: " + e.getMessage());
        }
    }

    private void setupSelectionListener() {
        programTable.getSelectionModel().selectedItemProperty().addListener((obs, oldSel, newSel) -> {
            if (newSel != null) {
                selectedProgram = newSel;
                if (previewTitleLabel != null) previewTitleLabel.setText(newSel.getName());
                if (previewTrainerLabel != null) previewTrainerLabel.setText("Coach: " + (newSel.getTrainer() != null ? newSel.getTrainer() : "Assigned"));
                if (previewFeeLabel != null) previewFeeLabel.setText(String.format("LKR %.2f", newSel.getFee()));
                if (previewScheduleLabel != null) previewScheduleLabel.setText(newSel.getScheduleDisplay());
                if (viewDetailsButton != null) viewDetailsButton.setDisable(false);
                if (bookButton != null) bookButton.setDisable(false);
            } else {
                selectedProgram = null;
                if (previewTitleLabel != null) previewTitleLabel.setText("Select a program to preview timetable and booking options.");
                if (previewTrainerLabel != null) previewTrainerLabel.setText("Coach: —");
                if (previewFeeLabel != null) previewFeeLabel.setText("Fee: —");
                if (previewScheduleLabel != null) previewScheduleLabel.setText("Schedule: —");
                if (viewDetailsButton != null) viewDetailsButton.setDisable(true);
                if (bookButton != null) bookButton.setDisable(true);
            }
        });
    }

    private void loadPrograms() {
        if (programService == null) {
            if (messageLabel != null) messageLabel.setText("Error: service not initialized. Cannot load programs.");
            return;
        }

        programList = FXCollections.observableArrayList(programService.findAllActive());

        if (programList.isEmpty()) {
            if (messageLabel != null) messageLabel.setText("No active programs are currently available.");
        } else {
            if (messageLabel != null) messageLabel.setText("Loaded " + programList.size() + " active program(s).");
        }
    }

    @FXML
    private void handleViewDetails(ActionEvent event) throws IOException {
        if (selectedProgram == null) return;
        ProgramDetailsController.selectedProgram = selectedProgram;

        FXMLLoader loader = new FXMLLoader(getClass().getResource("/program-details-view.fxml"));
        Parent root = loader.load();
        Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
        stage.setScene(new Scene(root, 950, 650));
        stage.setTitle("LIVFitness - Program Timetable: " + selectedProgram.getName());
        stage.show();
    }

    @FXML
    private void handleBookSession(ActionEvent event) throws IOException {
        // Direct jump to booking
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/manage-bookings-view.fxml"));
        Parent root = loader.load();
        Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
        stage.setScene(new Scene(root, 980, 700));
        stage.setTitle("LIVFitness - Book a Session");
        stage.show();
    }

    @FXML
    private void handleBackToMenu(ActionEvent event) throws IOException {
        String fxml;
        String title;
        if (SessionContext.isAdmin()) {
            fxml = "/admin-main-menu.fxml";
            title = "LIVFitness - Admin Dashboard";
        } else if (SessionContext.isMember()) {
            fxml = "/member-main-menu.fxml";
            title = "LIVFitness - Member Portal";
        } else {
            fxml = "/landing-view.fxml";
            title = "LIVFitness";
        }

        FXMLLoader loader = new FXMLLoader(getClass().getResource(fxml));
        Parent root = loader.load();

        Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
        stage.setScene(new Scene(root, 950, 650));
        stage.setTitle(title);
        stage.show();
    }
}

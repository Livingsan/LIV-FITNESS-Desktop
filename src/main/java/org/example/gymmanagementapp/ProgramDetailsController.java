package org.example.gymmanagementapp;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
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
 * Controller for Screen 2 of Member Program Viewing: Dedicated Program Timetable & Details.
 */
public class ProgramDetailsController {

    public static Program selectedProgram;

    @FXML private Label programNameLabel;
    @FXML private Label trainerLabel;
    @FXML private Label feeLabel;
    @FXML private Label capacityLabel;
    @FXML private Label datesLabel;
    @FXML private Label descriptionLabel;

    @FXML private TableView<ProgramSchedule> timetableTable;
    @FXML private TableColumn<ProgramSchedule, String> dayColumn;
    @FXML private TableColumn<ProgramSchedule, String> startTimeColumn;
    @FXML private TableColumn<ProgramSchedule, String> endTimeColumn;
    @FXML private TableColumn<ProgramSchedule, Integer> capacityColumn;

    private final ObservableList<ProgramSchedule> scheduleList = FXCollections.observableArrayList();

    @FXML
    public void initialize() {
        if (timetableTable != null) {
            dayColumn.setCellValueFactory(new PropertyValueFactory<>("dayOfWeek"));
            startTimeColumn.setCellValueFactory(new PropertyValueFactory<>("startTime"));
            endTimeColumn.setCellValueFactory(new PropertyValueFactory<>("endTime"));
            capacityColumn.setCellValueFactory(new PropertyValueFactory<>("capacity"));
            timetableTable.setItems(scheduleList);
        }

        if (selectedProgram != null) {
            if (programNameLabel != null) programNameLabel.setText(selectedProgram.getName());
            if (trainerLabel != null) trainerLabel.setText("Trainer: " + (selectedProgram.getTrainer() != null ? selectedProgram.getTrainer() : "Certified Coach"));
            if (feeLabel != null) feeLabel.setText(String.format("LKR %.2f / Session", selectedProgram.getFee()));
            if (capacityLabel != null) capacityLabel.setText(selectedProgram.getMaxCapacity() + " Total Capacity");

            String start = selectedProgram.getStartDate() != null ? selectedProgram.getStartDate().toString() : "Immediate";
            String end = selectedProgram.getEndDate() != null ? selectedProgram.getEndDate().toString() : "Ongoing";
            if (datesLabel != null) datesLabel.setText(start + " to " + end);

            if (descriptionLabel != null) {
                String desc = selectedProgram.getDescription();
                descriptionLabel.setText(desc != null && !desc.isBlank() ? desc : "No additional description provided for this workout program.");
            }

            scheduleList.clear();
            if (selectedProgram.getSchedules() != null && !selectedProgram.getSchedules().isEmpty()) {
                scheduleList.addAll(selectedProgram.getSchedules());
            } else if (selectedProgram.getScheduleDay() != null) {
                scheduleList.add(new ProgramSchedule(selectedProgram.getScheduleDay(), selectedProgram.getStartTime(), selectedProgram.getEndTime(), selectedProgram.getMaxCapacity()));
            }
        }
    }

    @FXML
    private void handleBookNow(ActionEvent event) throws IOException {
        // Navigate directly to Manage Bookings view where member can book this class
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/manage-bookings-view.fxml"));
        Parent root = loader.load();
        Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
        stage.setScene(new Scene(root, 980, 700));
        stage.setTitle("LIVFitness - Book a Session");
        stage.show();
    }

    @FXML
    private void handleBackToCatalog(ActionEvent event) throws IOException {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/view-programs-view.fxml"));
        Parent root = loader.load();
        Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
        stage.setScene(new Scene(root, 950, 650));
        stage.setTitle("LIVFitness - Available Programs");
        stage.show();
    }
}

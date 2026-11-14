package org.example.gymmanagementapp;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.stage.Stage;

import java.io.IOException;
import java.time.LocalDate;
public class BookingController { // This is likely the MEMBER-SIDE booking form controller

    @FXML private TextField fullNameField;
    @FXML private TextField contactNumberField;
    @FXML private ChoiceBox<String> membershipTypeChoiceBox;
    @FXML private ChoiceBox<String> programChoiceBox;
    @FXML private DatePicker startDatePicker;
    @FXML private TextField sessionsField;
    @FXML private TextField totalCostField;
    @FXML private Button bookButton;
    @FXML private Label messageLabel;

    private BookingApiService bookingService;
    private ProgramApiService programService;

    @FXML
    public void initialize() {
        try {
            this.bookingService = new BookingApiService();
            this.programService = new ProgramApiService();

            loadProgramsIntoChoiceBox();
            loadMembershipTypes();

            // NEW: Add listener to sessionsField for real-time cost calculation
            sessionsField.textProperty().addListener((obs, oldVal, newVal) -> calculateAndUpdateCost());

            // Ensure totalCostField is read-only
            totalCostField.setEditable(false);

        } catch (Exception e) {
            e.printStackTrace();
            messageLabel.setText("System initialization failed.");
        }
    }

    private void loadMembershipTypes() {
        membershipTypeChoiceBox.getItems().addAll("Monthly", "Quarterly", "Annual", "Trial");
        membershipTypeChoiceBox.setValue("Monthly");
    }

    private void loadProgramsIntoChoiceBox() {
        if (programService != null) {
            programChoiceBox.getItems().clear();
            programService.findAllActive().forEach(program -> programChoiceBox.getItems().add(program.getName()));
            if (!programChoiceBox.getItems().isEmpty()) {
                programChoiceBox.setValue(programChoiceBox.getItems().get(0));
            }
        }
    }

    // NEW HELPER FUNCTION: Calculates cost based on sessions
    private double calculateTotalCost(int sessions) {
        double costPerSession = 0.0;

        if (sessions <= 0) {
            costPerSession = 0.0;
        } else if (sessions <= 10) {
            costPerSession = 1000.0;
        } else if (sessions <= 30) {
            costPerSession = 800.0;
        } else if (sessions <= 50) {
            costPerSession = 600.0;
        } else {
            costPerSession = 500.0;
        }

        return sessions * costPerSession;
    }

    // NEW: Handles the real-time update of the totalCostField
    private void calculateAndUpdateCost() {
        try {
            // Safely parse sessions from the text field
            int sessions = Integer.parseInt(sessionsField.getText());
            double cost = calculateTotalCost(sessions);
            totalCostField.setText(String.format("%.2f", cost));
            messageLabel.setText(""); // Clear message if successful

        } catch (NumberFormatException e) {
            // If the field is empty or non-numeric, clear cost and show warning
            totalCostField.setText("0.00");
            if (!sessionsField.getText().isEmpty()) {
                messageLabel.setText("Please enter a valid number for sessions.");
                messageLabel.setTextFill(javafx.scene.paint.Color.ORANGE);
            } else {
                messageLabel.setText("");
            }
        }
    }


    @FXML
    private void handleBookAction(ActionEvent event) {
        if (bookingService == null) {
            messageLabel.setText("Error: API connection not active.");
            return;
        }

        try {
            String fullName = fullNameField.getText().trim();
            String contactNumber = contactNumberField.getText().trim();
            String membershipType = membershipTypeChoiceBox.getValue();
            String program = programChoiceBox.getValue();
            LocalDate startDate = startDatePicker.getValue();

            // Input validation and conversion
            int sessions = Integer.parseInt(sessionsField.getText());

            // NEW: Recalculate cost one last time to ensure accuracy before saving
            double totalCost = calculateTotalCost(sessions);

            if (fullName.isEmpty() || contactNumber.isEmpty() || membershipType == null || program == null || startDate == null || sessions <= 0) {
                messageLabel.setText("Please fill all fields correctly, including sessions (>0).");
                messageLabel.setTextFill(javafx.scene.paint.Color.RED);
                return;
            }

            Booking newBooking = new Booking(fullName, contactNumber, membershipType, program, startDate, sessions, totalCost);
            Program selected = programService.findByName(program);
            ProgramSchedule selectedSlot = selected == null ? null : selected.getSchedulesForDay(startDate.getDayOfWeek().name())
                    .stream().filter(slot -> !bookingService.isCapacityReached(selected.getId(), selected.getName(),
                            startDate, slot.getTimeRange(), null)).findFirst().orElse(null);
            if (selected == null || selectedSlot == null) {
                messageLabel.setText("No available program session for the selected date.");
                messageLabel.setTextFill(javafx.scene.paint.Color.RED);
                return;
            }
            newBooking.setProgramId(selected.getId());
            newBooking.setTrainer(selected.getTrainer());
            newBooking.setTimeSlot(selectedSlot.getTimeRange());

            if (bookingService.save(newBooking)) {
                messageLabel.setText("Booking successfully recorded! Total Cost: Rs. " + String.format("%.2f", totalCost));
                messageLabel.setTextFill(javafx.scene.paint.Color.GREEN);
                clearForm();
            } else {
                messageLabel.setText("Booking failed. Please try again.");
                messageLabel.setTextFill(javafx.scene.paint.Color.RED);
            }

        } catch (NumberFormatException e) {
            messageLabel.setText("Sessions must be a valid number.");
            messageLabel.setTextFill(javafx.scene.paint.Color.RED);
        }
    }

    private void clearForm() {
        fullNameField.clear();
        contactNumberField.clear();
        startDatePicker.setValue(null);
        sessionsField.clear();
        totalCostField.setText("0.00");
        messageLabel.setText("");
    }


    @FXML
    private void handleBackToMenu(ActionEvent event) throws IOException {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/member-main-menu.fxml"));
        Parent root = loader.load();

        Stage stage = (Stage)((Node)event.getSource()).getScene().getWindow();
        stage.setScene(new Scene(root, 600, 400));
        stage.setTitle("Member Main Menu");
        stage.show();
    }
}
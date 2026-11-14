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
 * Controller for Screen 1 of Admin Program Management: Program Catalog, Filtering, and Actions.
 */
public class ManageProgramsController {

    // Table
    @FXML private TableView<Program> programsTable;
    @FXML private TableColumn<Program, String> idColumn;
    @FXML private TableColumn<Program, String> nameColumn;
    @FXML private TableColumn<Program, String> trainerColumn;
    @FXML private TableColumn<Program, String> scheduleColumn;
    @FXML private TableColumn<Program, Double> feeColumn;
    @FXML private TableColumn<Program, String> capacityColumn;
    @FXML private TableColumn<Program, String> statusColumn;

    // Search and Preview controls
    @FXML private TextField searchField;
    @FXML private Label previewTitleLabel;
    @FXML private Label previewTrainerLabel;
    @FXML private Label previewFeeLabel;
    @FXML private Label previewCapacityLabel;
    @FXML private Label previewStatusLabel;
    @FXML private Label previewDatesLabel;

    // Buttons & label
    @FXML private Button editButton;
    @FXML private Button deactivateButton;
    @FXML private Button deleteButton;
    @FXML private Label messageLabel;

    private ProgramApiService programService;
    private ObservableList<Program> programList;
    private FilteredList<Program> filteredList;
    private Program selectedProgram;

    @FXML
    public void initialize() {
        try {
            this.programService = new ProgramApiService();

            setupTableColumns();
            setupSearch();
            setupSelectionListener();
            loadPrograms();

        } catch (Exception e) {
            e.printStackTrace();
            setError("API setup failed: " + e.getMessage());
        }
    }

    private void setupTableColumns() {
        idColumn.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getIdHex()));
        nameColumn.setCellValueFactory(new PropertyValueFactory<>("name"));
        trainerColumn.setCellValueFactory(new PropertyValueFactory<>("trainer"));
        scheduleColumn.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getScheduleDisplay()));
        feeColumn.setCellValueFactory(new PropertyValueFactory<>("fee"));
        capacityColumn.setCellValueFactory(cell -> {
            Program p = cell.getValue();
            int slots = programService.getAvailableSlots(p);
            return new SimpleStringProperty(slots + " / " + p.getMaxCapacity());
        });
        statusColumn.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getStatus()));
    }

    private void setupSearch() {
        programList = FXCollections.observableArrayList();
        filteredList = new FilteredList<>(programList, p -> true);

        searchField.textProperty().addListener((obs, oldVal, newVal) -> {
            filteredList.setPredicate(program -> {
                if (newVal == null || newVal.isBlank()) return true;
                String filter = newVal.toLowerCase().trim();
                return (program.getName() != null && program.getName().toLowerCase().contains(filter))
                        || (program.getTrainer() != null && program.getTrainer().toLowerCase().contains(filter))
                        || (program.getStatus() != null && program.getStatus().toLowerCase().contains(filter))
                        || (program.getIdHex() != null && program.getIdHex().toLowerCase().contains(filter));
            });
        });

        SortedList<Program> sortedList = new SortedList<>(filteredList);
        sortedList.comparatorProperty().bind(programsTable.comparatorProperty());
        programsTable.setItems(sortedList);
    }

    private void setupSelectionListener() {
        programsTable.getSelectionModel().selectedItemProperty().addListener((obs, oldSel, newSel) -> {
            if (newSel != null) {
                selectedProgram = newSel;
                updatePreviewCard(newSel);
                if (editButton != null) editButton.setDisable(false);
                if (deactivateButton != null) deactivateButton.setDisable("INACTIVE".equalsIgnoreCase(newSel.getStatus()));
                if (deleteButton != null) deleteButton.setDisable(false);
            } else {
                selectedProgram = null;
                resetPreviewCard();
                if (editButton != null) editButton.setDisable(true);
                if (deactivateButton != null) deactivateButton.setDisable(true);
                if (deleteButton != null) deleteButton.setDisable(true);
            }
        });
    }

    private void updatePreviewCard(Program p) {
        if (previewTitleLabel != null) previewTitleLabel.setText(p.getName() + " (" + p.getScheduleDisplay() + ")");
        if (previewTrainerLabel != null) previewTrainerLabel.setText("Trainer: " + (p.getTrainer() != null ? p.getTrainer() : "Unassigned"));
        if (previewFeeLabel != null) previewFeeLabel.setText("Fee: LKR " + String.format("%.2f", p.getFee()));
        if (previewCapacityLabel != null) previewCapacityLabel.setText("Cap: " + p.getMaxCapacity() + " slots");
        if (previewStatusLabel != null) previewStatusLabel.setText("Status: " + p.getStatus());
        if (previewDatesLabel != null) {
            String start = p.getStartDate() != null ? p.getStartDate().toString() : "Anytime";
            String end = p.getEndDate() != null ? p.getEndDate().toString() : "Ongoing";
            previewDatesLabel.setText("Dates: " + start + " to " + end);
        }
    }

    private void resetPreviewCard() {
        if (previewTitleLabel != null) previewTitleLabel.setText("Select a program above to view details, edit, or manage slots.");
        if (previewTrainerLabel != null) previewTrainerLabel.setText("Trainer: —");
        if (previewFeeLabel != null) previewFeeLabel.setText("Fee: —");
        if (previewCapacityLabel != null) previewCapacityLabel.setText("Capacity: —");
        if (previewStatusLabel != null) previewStatusLabel.setText("Status: —");
        if (previewDatesLabel != null) previewDatesLabel.setText("Dates: —");
    }

    private void loadPrograms() {
        if (programService == null) { setError("Program service not initialized."); return; }
        try {
            programList.clear();
            java.util.List<Program> allPrograms = programService.findAll();
            programList.addAll(allPrograms);
            programsTable.refresh();
            setSuccess("Loaded " + allPrograms.size() + " program(s).");
        } catch (Exception e) {
            e.printStackTrace();
            setError("Error loading programs: " + e.getMessage());
        }
    }

    @FXML
    private void handleOpenAddProgram(ActionEvent event) throws IOException {
        ProgramFormController.programToEdit = null;
        navigateTo(event, "/program-form-view.fxml", "LIVFitness - Create Program");
    }

    @FXML
    private void handleOpenEditProgram(ActionEvent event) throws IOException {
        if (selectedProgram == null) {
            setError("Please select a program from the table to edit.");
            return;
        }
        ProgramFormController.programToEdit = selectedProgram;
        navigateTo(event, "/program-form-view.fxml", "LIVFitness - Edit Program: " + selectedProgram.getName());
    }

    @FXML
    private void handleDeactivateProgram() {
        if (selectedProgram == null) {
            setError("Please select a program to deactivate.");
            return;
        }
        if ("INACTIVE".equalsIgnoreCase(selectedProgram.getStatus())) {
            setError("Program is already inactive.");
            return;
        }

        Alert alert = new Alert(Alert.AlertType.CONFIRMATION,
                "Deactivate '" + selectedProgram.getName() + "'?\n" +
                        "Existing bookings will be preserved. Members won't see this program for new bookings.",
                ButtonType.YES, ButtonType.NO);
        alert.setTitle("Confirm Deactivation");
        alert.showAndWait();

        if (alert.getResult() == ButtonType.YES) {
            if (programService.deactivate(selectedProgram.getId())) {
                setSuccess("Program '" + selectedProgram.getName() + "' deactivated.");
                loadPrograms();
            } else {
                setError("Failed to deactivate program.");
            }
        }
    }

    @FXML
    private void handleDeleteProgram() {
        if (selectedProgram == null) {
            setError("Please select a program to delete.");
            return;
        }

        if (programService.hasBookings(selectedProgram.getName())) {
            setError("Cannot delete '" + selectedProgram.getName() +
                    "' — it has existing bookings. Use Deactivate instead.");
            return;
        }

        Alert alert = new Alert(Alert.AlertType.CONFIRMATION,
                "Permanently delete '" + selectedProgram.getName() + "'? This cannot be undone.",
                ButtonType.YES, ButtonType.NO);
        alert.setTitle("Confirm Deletion");
        alert.showAndWait();

        if (alert.getResult() == ButtonType.YES) {
            if (programService.delete(selectedProgram.getId())) {
                setSuccess("Program '" + selectedProgram.getName() + "' deleted successfully.");
                selectedProgram = null;
                resetPreviewCard();
                loadPrograms();
            } else {
                setError("Failed to delete program.");
            }
        }
    }

    @FXML
    private void handleBackToMenu(ActionEvent event) throws IOException {
        navigateTo(event, "/admin-main-menu.fxml", "LIVFitness - Admin Dashboard");
    }

    private void navigateTo(ActionEvent event, String fxmlFile, String title) throws IOException {
        FXMLLoader loader = new FXMLLoader(getClass().getResource(fxmlFile));
        Parent root = loader.load();
        Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
        stage.setScene(new Scene(root, 980, 700));
        stage.setTitle(title);
        stage.show();
    }

    private void setError(String msg) {
        if (messageLabel != null) {
            messageLabel.setText(msg);
            messageLabel.setStyle("-fx-text-fill: #EF4444; -fx-font-weight: bold;");
        }
    }

    private void setSuccess(String msg) {
        if (messageLabel != null) {
            messageLabel.setText(msg);
            messageLabel.setStyle("-fx-text-fill: #16A34A; -fx-font-weight: bold;");
        }
    }
}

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
import java.time.LocalDate;
import java.util.List;

/**
 * Controller for the dedicated Program Editor form (Screen 2 of Admin Program Management).
 */
public class ProgramFormController {

    public static Program programToEdit;

    @FXML private Label formHeaderLabel;
    @FXML private TextField nameField;
    @FXML private ComboBox<String> trainerComboBox;
    @FXML private TextField feeField;
    @FXML private TextField capacityField;
    @FXML private ChoiceBox<String> statusChoiceBox;
    @FXML private TextField descriptionField;
    @FXML private DatePicker startDatePicker;
    @FXML private DatePicker endDatePicker;

    // Weekly Schedule Slot controls
    @FXML private ComboBox<String> dayComboBox;
    @FXML private TextField startTimeField;
    @FXML private TextField endTimeField;
    @FXML private TextField slotCapacityField;
    @FXML private TableView<ProgramSchedule> schedulesTable;
    @FXML private TableColumn<ProgramSchedule, String> slotDayColumn;
    @FXML private TableColumn<ProgramSchedule, String> slotStartColumn;
    @FXML private TableColumn<ProgramSchedule, String> slotEndColumn;
    @FXML private TableColumn<ProgramSchedule, Integer> slotCapacityColumn;

    @FXML private Button saveButton;
    @FXML private Label messageLabel;

    private ProgramApiService programService;
    private StaffApiService staffService;
    private final ObservableList<ProgramSchedule> scheduleList = FXCollections.observableArrayList();
    private List<Staff> trainerStaffList;

    private static final String[] DAYS = {
            "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday"
    };

    @FXML
    public void initialize() {
        try {
            this.programService = new ProgramApiService();
            this.staffService = new StaffApiService();

            setupScheduleTableColumns();
            setupDropdowns();

            if (programToEdit != null) {
                if (formHeaderLabel != null) {
                    formHeaderLabel.setText("EDIT PROGRAM: " + programToEdit.getName().toUpperCase());
                }
                if (saveButton != null) {
                    saveButton.setText("Update Program");
                }
                populateForm(programToEdit);
            } else {
                if (formHeaderLabel != null) {
                    formHeaderLabel.setText("CREATE NEW TRAINING PROGRAM");
                }
                if (saveButton != null) {
                    saveButton.setText("Create Program");
                }
                clearForm();
            }

        } catch (Exception e) {
            e.printStackTrace();
            setError("Initialization failed: " + e.getMessage());
        }
    }

    private void setupScheduleTableColumns() {
        if (schedulesTable != null) {
            slotDayColumn.setCellValueFactory(new PropertyValueFactory<>("dayOfWeek"));
            slotStartColumn.setCellValueFactory(new PropertyValueFactory<>("startTime"));
            slotEndColumn.setCellValueFactory(new PropertyValueFactory<>("endTime"));
            slotCapacityColumn.setCellValueFactory(new PropertyValueFactory<>("capacity"));
            schedulesTable.setItems(scheduleList);

            schedulesTable.getSelectionModel().selectedItemProperty().addListener((obs, oldV, newV) -> {
                if (newV != null) {
                    dayComboBox.setValue(newV.getDayOfWeek());
                    startTimeField.setText(newV.getStartTime());
                    endTimeField.setText(newV.getEndTime());
                    slotCapacityField.setText(String.valueOf(newV.getCapacity()));
                }
            });
        }
    }

    private void setupDropdowns() {
        dayComboBox.getItems().setAll(DAYS);
        dayComboBox.setValue("Monday");

        statusChoiceBox.getItems().setAll("ACTIVE", "INACTIVE");
        statusChoiceBox.setValue("ACTIVE");

        refreshTrainerComboBox();
    }

    private void refreshTrainerComboBox() {
        trainerComboBox.getItems().clear();
        trainerStaffList = staffService.findAllTrainers();
        if (trainerStaffList == null || trainerStaffList.isEmpty()) {
            trainerComboBox.setPromptText("No trainers found");
        } else {
            for (Staff t : trainerStaffList) {
                trainerComboBox.getItems().add(t.getName());
            }
            trainerComboBox.setValue(trainerStaffList.get(0).getName());
        }
    }

    private void populateForm(Program p) {
        nameField.setText(p.getName());
        feeField.setText(String.valueOf(p.getFee()));
        capacityField.setText(String.valueOf(p.getMaxCapacity()));
        statusChoiceBox.setValue(p.getStatus() != null ? p.getStatus() : "ACTIVE");
        descriptionField.setText(p.getDescription() != null ? p.getDescription() : "");

        if (startDatePicker != null) {
            startDatePicker.setValue(p.getStartDate() != null ? p.getStartDate() : LocalDate.now());
        }
        if (endDatePicker != null) {
            endDatePicker.setValue(p.getEndDate() != null ? p.getEndDate() : LocalDate.now().plusDays(30));
        }

        if (p.getTrainer() != null) {
            trainerComboBox.setValue(p.getTrainer());
        }

        scheduleList.clear();
        if (p.getSchedules() != null && !p.getSchedules().isEmpty()) {
            scheduleList.addAll(p.getSchedules());
        } else if (p.getScheduleDay() != null) {
            scheduleList.add(new ProgramSchedule(p.getScheduleDay(), p.getStartTime(), p.getEndTime(), p.getMaxCapacity()));
        }

        if (!scheduleList.isEmpty()) {
            ProgramSchedule first = scheduleList.get(0);
            dayComboBox.setValue(first.getDayOfWeek());
            startTimeField.setText(first.getStartTime());
            endTimeField.setText(first.getEndTime());
            if (slotCapacityField != null) slotCapacityField.setText(String.valueOf(first.getCapacity()));
        }
    }

    @FXML
    private void handleClearForm() {
        clearForm();
    }

    private void clearForm() {
        nameField.clear();
        feeField.clear();
        startTimeField.setText("06:00 PM");
        endTimeField.setText("07:00 PM");
        capacityField.clear();
        if (slotCapacityField != null) slotCapacityField.clear();
        descriptionField.clear();
        dayComboBox.setValue("Monday");
        statusChoiceBox.setValue("ACTIVE");
        if (startDatePicker != null) startDatePicker.setValue(LocalDate.now());
        if (endDatePicker != null) endDatePicker.setValue(LocalDate.now().plusDays(30));
        scheduleList.clear();
        if (!trainerComboBox.getItems().isEmpty()) {
            trainerComboBox.setValue(trainerComboBox.getItems().get(0));
        }
        setSuccess("Form cleared.");
    }

    @FXML
    private void handleAddScheduleSlot() {
        String day = dayComboBox.getValue();
        String start = startTimeField.getText() != null ? startTimeField.getText().trim() : "";
        String end = endTimeField.getText() != null ? endTimeField.getText().trim() : "";
        String capStr = slotCapacityField.getText() != null ? slotCapacityField.getText().trim() : "";

        if (day == null || day.isBlank() || start.isBlank() || end.isBlank()) {
            setError("Day, Start Time, and End Time are required for a slot.");
            return;
        }

        int slotCap;
        try {
            slotCap = capStr.isBlank() ? Integer.parseInt(capacityField.getText().trim()) : Integer.parseInt(capStr);
            if (slotCap <= 0) throw new NumberFormatException();
        } catch (NumberFormatException e) {
            setError("Slot capacity must be a positive integer.");
            return;
        }

        ProgramSchedule newSlot = new ProgramSchedule(day, start, end, slotCap);

        if (!newSlot.isValidTimeRange()) {
            setError("Invalid time range: End time must be strictly after start time.");
            return;
        }

        for (ProgramSchedule existing : scheduleList) {
            if (existing.overlapsWith(newSlot)) {
                setError("Slot overlaps with existing slot: " + existing.getFormatted());
                return;
            }
        }

        scheduleList.add(newSlot);
        setSuccess("Slot added: " + newSlot.getFormatted());
    }

    @FXML
    private void handleRemoveScheduleSlot() {
        ProgramSchedule selected = schedulesTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            setError("Select a schedule slot from the table to remove.");
            return;
        }
        scheduleList.remove(selected);
        setSuccess("Removed slot: " + selected.getFormatted());
    }

    @FXML
    private void handleSaveProgram(ActionEvent event) {
        String name = nameField.getText() != null ? nameField.getText().trim() : "";
        String trainerName = trainerComboBox.getValue();
        String feeStr = feeField.getText() != null ? feeField.getText().trim() : "";
        String capStr = capacityField.getText() != null ? capacityField.getText().trim() : "";
        String status = statusChoiceBox.getValue() != null ? statusChoiceBox.getValue() : "ACTIVE";
        String description = descriptionField.getText() != null ? descriptionField.getText().trim() : "";
        LocalDate start = startDatePicker != null ? startDatePicker.getValue() : LocalDate.now();
        LocalDate end = endDatePicker != null ? endDatePicker.getValue() : LocalDate.now().plusDays(30);

        if (name.isBlank() || trainerName == null || feeStr.isBlank() || capStr.isBlank()) {
            setError("Name, Trainer, Fee, and Capacity are required.");
            return;
        }

        double fee;
        int capacity;
        try {
            fee = Double.parseDouble(feeStr);
            if (fee < 0) throw new NumberFormatException();
        } catch (NumberFormatException e) {
            setError("Fee must be a non-negative number.");
            return;
        }

        try {
            capacity = Integer.parseInt(capStr);
            if (capacity <= 0) throw new NumberFormatException();
        } catch (NumberFormatException e) {
            setError("Overall capacity must be a positive integer.");
            return;
        }

        if (end != null && start != null && end.isBefore(start)) {
            setError("Schedule End Date cannot be before Start Date.");
            return;
        }

        if (scheduleList.isEmpty()) {
            setError("Please add at least one weekly schedule slot.");
            return;
        }

        Program program = programToEdit != null ? programToEdit : new Program();
        program.setName(name);
        program.setTrainer(trainerName);
        program.setFee(fee);
        program.setMaxCapacity(capacity);
        program.setStatus(status);
        program.setDescription(description);
        program.setStartDate(start);
        program.setEndDate(end);

        // Find trainerId from trainerStaffList
        if (trainerStaffList != null) {
            for (Staff s : trainerStaffList) {
                if (trainerName.equals(s.getName())) {
                    program.setTrainerId(s.getId());
                    break;
                }
            }
        }

        program.setSchedules(new java.util.ArrayList<>(scheduleList));
        if (!scheduleList.isEmpty()) {
            program.setScheduleDay(scheduleList.get(0).getDayOfWeek());
            program.setStartTime(scheduleList.get(0).getStartTime());
            program.setEndTime(scheduleList.get(0).getEndTime());
        }

        String validationError = ProgramApiService.validateForPersistence(program);
        if (validationError != null) {
            setError(validationError);
            return;
        }

        boolean ok;
        if (programToEdit != null) {
            ok = programService.update(program);
        } else {
            ok = programService.save(program);
        }

        if (ok) {
            programToEdit = null;
            try {
                navigateTo(event, "/manage-programs-view.fxml", "LIVFitness - Manage Programs");
            } catch (IOException e) {
                e.printStackTrace();
                setSuccess("Program saved successfully! Return to programs catalog.");
            }
        } else {
            setError("Failed to save program to FitLife API. Check connection.");
        }
    }

    @FXML
    private void handleCancel(ActionEvent event) throws IOException {
        programToEdit = null;
        navigateTo(event, "/manage-programs-view.fxml", "LIVFitness - Manage Programs");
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

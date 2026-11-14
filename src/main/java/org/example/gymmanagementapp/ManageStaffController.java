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
import java.util.Map;

public class ManageStaffController {

    // FXML elements
    @FXML private TableView<Staff> staffTable;
    @FXML private TableColumn<Staff, String> idColumn;
    @FXML private TableColumn<Staff, String> nameColumn;
    @FXML private TableColumn<Staff, String> genderColumn;
    @FXML private TableColumn<Staff, String> positionColumn;
    @FXML private TableColumn<Staff, Double> salaryColumn;
    @FXML private TableColumn<Staff, String> contactColumn;
    @FXML private TableColumn<Staff, String> emailColumn;

    @FXML private TextField searchField;
    @FXML private TextField nameField;
    @FXML private ComboBox<String> genderComboBox;
    @FXML private ChoiceBox<String> roleChoiceBox;
    @FXML private TextField salaryField;
    @FXML private TextField contactField;
    @FXML private TextField emailField;

    @FXML private Button updateButton;
    @FXML private Button deleteButton;
    @FXML private Label messageLabel;

    private StaffApiService staffService;
    private ObservableList<Staff> staffList;
    private FilteredList<Staff> filteredList;
    private Staff selectedStaff;

    // Salary map for automatic standard salary assignment
    private static final Map<String, Double> SALARY_MAP = Map.of(
            "TRAINER", 70000.00,
            "RECEPTION", 40000.00,
            "CLEANER", 30000.00,
            "NUTRITIONIST", 60000.00
    );

    @FXML
    public void initialize() {
        try {
            this.staffService = new StaffApiService();

            // Table Columns
            idColumn.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getIdHex()));
            nameColumn.setCellValueFactory(new PropertyValueFactory<>("name"));
            genderColumn.setCellValueFactory(new PropertyValueFactory<>("gender"));
            positionColumn.setCellValueFactory(new PropertyValueFactory<>("position"));
            salaryColumn.setCellValueFactory(new PropertyValueFactory<>("salary"));
            contactColumn.setCellValueFactory(new PropertyValueFactory<>("contactNumber"));
            emailColumn.setCellValueFactory(new PropertyValueFactory<>("email"));

            // Dropdown items
            genderComboBox.getItems().addAll("Male", "Female", "Other");
            genderComboBox.setValue("Male");

            roleChoiceBox.getItems().addAll(SALARY_MAP.keySet());
            roleChoiceBox.setValue("TRAINER");

            salaryField.setText(String.format("%.2f", SALARY_MAP.get("TRAINER")));

            // Listener to automatically set salary when role changes
            roleChoiceBox.getSelectionModel().selectedItemProperty().addListener((obs, oldRole, newRole) -> {
                if (newRole != null && SALARY_MAP.containsKey(newRole)) {
                    salaryField.setText(String.format("%.2f", SALARY_MAP.get(newRole)));
                }
            });

            // Search filter by Name or Role
            staffList = FXCollections.observableArrayList();
            filteredList = new FilteredList<>(staffList, p -> true);

            searchField.textProperty().addListener((obs, oldVal, newVal) -> {
                filteredList.setPredicate(staff -> {
                    if (newVal == null || newVal.isBlank()) return true;
                    String filter = newVal.toLowerCase().trim();
                    return (staff.getName() != null && staff.getName().toLowerCase().contains(filter))
                            || (staff.getPosition() != null && staff.getPosition().toLowerCase().contains(filter))
                            || (staff.getIdHex() != null && staff.getIdHex().toLowerCase().contains(filter));
                });
            });

            SortedList<Staff> sortedList = new SortedList<>(filteredList);
            sortedList.comparatorProperty().bind(staffTable.comparatorProperty());
            staffTable.setItems(sortedList);

            // Row selection listener
            staffTable.getSelectionModel().selectedItemProperty().addListener((obs, oldSelection, newSelection) -> {
                if (newSelection != null) {
                    selectedStaff = newSelection;
                    populateForm(newSelection);
                    updateButton.setDisable(false);
                    deleteButton.setDisable(false);
                }
            });

            loadStaff();

        } catch (Exception e) {
            e.printStackTrace();
            messageLabel.setText("API setup failed: " + e.getMessage());
            messageLabel.setTextFill(javafx.scene.paint.Color.RED);
        }
    }

    private void loadStaff() {
        staffList.clear();
        staffList.addAll(staffService.findAll());
        messageLabel.setText("Loaded " + staffList.size() + " staff member(s).");
        messageLabel.setTextFill(javafx.scene.paint.Color.GREEN);
    }

    private void populateForm(Staff staff) {
        nameField.setText(staff.getName());
        genderComboBox.setValue(staff.getGender() != null ? staff.getGender() : "Male");
        roleChoiceBox.setValue(staff.getPosition() != null ? staff.getPosition().toUpperCase() : "TRAINER");
        salaryField.setText(String.format("%.2f", staff.getSalary()));
        contactField.setText(staff.getContactNumber());
        emailField.setText(staff.getEmail() != null ? staff.getEmail() : "");
    }

    private void clearForm() {
        nameField.clear();
        genderComboBox.setValue("Male");
        roleChoiceBox.setValue("TRAINER");
        salaryField.setText(String.format("%.2f", SALARY_MAP.get("TRAINER")));
        contactField.clear();
        emailField.clear();
        selectedStaff = null;
        staffTable.getSelectionModel().clearSelection();
        updateButton.setDisable(true);
        deleteButton.setDisable(true);
        messageLabel.setText("Form cleared.");
        messageLabel.setTextFill(javafx.scene.paint.Color.GRAY);
    }

    @FXML
    private void handleClearForm() {
        clearForm();
    }

    @FXML
    private void handleAddStaff() {
        try {
            String name = nameField.getText() != null ? nameField.getText().trim() : "";
            String gender = genderComboBox.getValue();
            String position = roleChoiceBox.getValue();
            String contactNumber = contactField.getText() != null ? contactField.getText().trim() : "";
            String email = emailField.getText() != null ? emailField.getText().trim() : "";

            if (name.isEmpty() || position == null || contactNumber.isEmpty()) {
                messageLabel.setText("Validation error: Name, Role, and Contact Number are required.");
                messageLabel.setTextFill(javafx.scene.paint.Color.RED);
                return;
            }

            if (!ValidationUtils.isValidPhone(contactNumber)) {
                messageLabel.setText("Validation error: Please enter a valid contact number (9-11 digits).");
                messageLabel.setTextFill(javafx.scene.paint.Color.RED);
                return;
            }

            if (!email.isEmpty() && !ValidationUtils.isValidEmail(email)) {
                messageLabel.setText("Validation error: Please enter a valid email address.");
                messageLabel.setTextFill(javafx.scene.paint.Color.RED);
                return;
            }

            double salary = SALARY_MAP.getOrDefault(position, 50000.00);
            try {
                if (salaryField.getText() != null && !salaryField.getText().isBlank()) {
                    salary = Double.parseDouble(salaryField.getText().trim());
                    if (salary < 0) {
                        messageLabel.setText("Validation error: Salary cannot be negative.");
                        messageLabel.setTextFill(javafx.scene.paint.Color.RED);
                        return;
                    }
                }
            } catch (NumberFormatException e) {
                messageLabel.setText("Validation error: Salary must be a valid number.");
                messageLabel.setTextFill(javafx.scene.paint.Color.RED);
                return;
            }

            Staff newStaff = new Staff(name, gender, position, salary, contactNumber, email);

            if (staffService.save(newStaff)) {
                loadStaff();
                clearForm();
                messageLabel.setText("Staff member '" + name + "' added successfully!");
                messageLabel.setTextFill(javafx.scene.paint.Color.GREEN);
            } else {
                messageLabel.setText("Failed to add staff member.");
                messageLabel.setTextFill(javafx.scene.paint.Color.RED);
            }
        } catch (Exception e) {
            messageLabel.setText("Error adding staff: " + e.getMessage());
            messageLabel.setTextFill(javafx.scene.paint.Color.RED);
        }
    }

    @FXML
    private void handleUpdateStaff() {
        if (selectedStaff == null) {
            messageLabel.setText("Please select a staff member to update.");
            messageLabel.setTextFill(javafx.scene.paint.Color.RED);
            return;
        }

        try {
            String name = nameField.getText() != null ? nameField.getText().trim() : "";
            String gender = genderComboBox.getValue();
            String position = roleChoiceBox.getValue();
            String contactNumber = contactField.getText() != null ? contactField.getText().trim() : "";
            String email = emailField.getText() != null ? emailField.getText().trim() : "";

            if (name.isEmpty() || position == null || contactNumber.isEmpty()) {
                messageLabel.setText("Validation error: Name, Role, and Contact Number are required.");
                messageLabel.setTextFill(javafx.scene.paint.Color.RED);
                return;
            }

            if (!ValidationUtils.isValidPhone(contactNumber)) {
                messageLabel.setText("Validation error: Please enter a valid contact number (9-11 digits).");
                messageLabel.setTextFill(javafx.scene.paint.Color.RED);
                return;
            }

            if (!email.isEmpty() && !ValidationUtils.isValidEmail(email)) {
                messageLabel.setText("Validation error: Please enter a valid email address.");
                messageLabel.setTextFill(javafx.scene.paint.Color.RED);
                return;
            }

            double salary = selectedStaff.getSalary();
            try {
                if (salaryField.getText() != null && !salaryField.getText().isBlank()) {
                    salary = Double.parseDouble(salaryField.getText().trim());
                    if (salary < 0) {
                        messageLabel.setText("Validation error: Salary cannot be negative.");
                        messageLabel.setTextFill(javafx.scene.paint.Color.RED);
                        return;
                    }
                }
            } catch (NumberFormatException e) {
                messageLabel.setText("Validation error: Salary must be a valid number.");
                messageLabel.setTextFill(javafx.scene.paint.Color.RED);
                return;
            }

            selectedStaff.setName(name);
            selectedStaff.setGender(gender);
            selectedStaff.setPosition(position);
            selectedStaff.setSalary(salary);
            selectedStaff.setContactNumber(contactNumber);
            selectedStaff.setEmail(email);

            if (staffService.update(selectedStaff)) {
                loadStaff();
                clearForm();
                messageLabel.setText("Staff member updated successfully!");
                messageLabel.setTextFill(javafx.scene.paint.Color.GREEN);
            } else {
                messageLabel.setText("Failed to update staff member.");
                messageLabel.setTextFill(javafx.scene.paint.Color.RED);
            }
        } catch (Exception e) {
            messageLabel.setText("Error updating staff: " + e.getMessage());
            messageLabel.setTextFill(javafx.scene.paint.Color.RED);
        }
    }

    @FXML
    private void handleDeleteStaff() {
        if (selectedStaff == null) {
            messageLabel.setText("Please select a staff member to delete.");
            messageLabel.setTextFill(javafx.scene.paint.Color.RED);
            return;
        }

        // Data Safety Guard: Block deletion if staff is a trainer assigned to programs
        if (staffService.isTrainerAssignedToPrograms(selectedStaff.getId(), selectedStaff.getName())) {
            messageLabel.setText("Safety Error: Cannot delete '" + selectedStaff.getName()
                    + "' — this trainer is assigned to one or more programs. Reassign the program trainer first.");
            messageLabel.setTextFill(javafx.scene.paint.Color.RED);
            return;
        }

        Alert alert = new Alert(Alert.AlertType.CONFIRMATION, "Are you sure you want to delete " + selectedStaff.getName() + "?", ButtonType.YES, ButtonType.NO);
        alert.setTitle("Confirm Deletion");
        alert.showAndWait();

        if (alert.getResult() == ButtonType.YES) {
            if (staffService.delete(selectedStaff.getId())) {
                loadStaff();
                clearForm();
                messageLabel.setText("Staff member deleted successfully!");
                messageLabel.setTextFill(javafx.scene.paint.Color.GREEN);
            } else {
                messageLabel.setText("Failed to delete staff member.");
                messageLabel.setTextFill(javafx.scene.paint.Color.RED);
            }
        }
    }

    @FXML
    private void handleBackToMenu(ActionEvent event) throws IOException {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/admin-main-menu.fxml"));
        Parent root = loader.load();

        Stage stage = (Stage)((Node)event.getSource()).getScene().getWindow();
        stage.setScene(new Scene(root, 950, 650));
        stage.setTitle("LIVFitness - Admin Dashboard");
        stage.show();
    }
}
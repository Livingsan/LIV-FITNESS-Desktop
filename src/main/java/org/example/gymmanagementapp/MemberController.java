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
import java.time.LocalDate;
import java.util.regex.Pattern;

public class MemberController {

    @FXML private TableView<Member> memberTable;
    @FXML private TableColumn<Member, String> idColumn;
    @FXML private TableColumn<Member, String> fullNameColumn;
    @FXML private TableColumn<Member, String> genderColumn;
    @FXML private TableColumn<Member, String> contactColumn;
    @FXML private TableColumn<Member, String> emailColumn;
    @FXML private TableColumn<Member, String> membershipTypeColumn;
    @FXML private TableColumn<Member, LocalDate> endDateColumn;
    @FXML private TableColumn<Member, String> statusColumn;

    @FXML private TextField searchField;
    @FXML private TextField fullNameField;
    @FXML private ComboBox<String> genderComboBox;
    @FXML private TextField contactField;
    @FXML private TextField emailField;
    @FXML private TextField ageField;
    @FXML private TextField addressField;
    @FXML private ChoiceBox<String> membershipTypeChoiceBox;
    @FXML private DatePicker startDatePicker;
    @FXML private DatePicker endDatePicker;
    @FXML private TextField priceField;
    @FXML private ChoiceBox<String> statusChoiceBox;

    @FXML private Button updateButton;
    @FXML private Button deactivateButton;
    @FXML private Button deleteButton;
    @FXML private Label statusLabel;

    private MemberApiService memberService;
    private ObservableList<Member> memberList;
    private FilteredList<Member> filteredList;
    private Member selectedMember;

    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$");

    @FXML
    public void initialize() {
        try {
            memberService = new MemberApiService();
            memberList = FXCollections.observableArrayList();

            // 1. Table columns setup
            idColumn.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getIdHex()));
            fullNameColumn.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getFullName()));
            genderColumn.setCellValueFactory(new PropertyValueFactory<>("gender"));
            contactColumn.setCellValueFactory(new PropertyValueFactory<>("contactNumber"));
            emailColumn.setCellValueFactory(new PropertyValueFactory<>("email"));
            membershipTypeColumn.setCellValueFactory(new PropertyValueFactory<>("membershipType"));
            endDateColumn.setCellValueFactory(new PropertyValueFactory<>("membershipEndDate"));
            statusColumn.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getCalculatedStatus()));

            // 2. Populate Dropdowns
            genderComboBox.getItems().addAll("Male", "Female", "Other");
            genderComboBox.setValue("Male");

            membershipTypeChoiceBox.getItems().addAll("MONTHLY", "QUARTERLY", "ANNUAL");
            membershipTypeChoiceBox.setValue("MONTHLY");

            statusChoiceBox.getItems().addAll("ACTIVE", "EXPIRED", "SUSPENDED");
            statusChoiceBox.setValue("ACTIVE");

            startDatePicker.setValue(LocalDate.now());
            updateCalculatedDatesAndPrice();

            // 3. Automatic calculation listeners for membership type & start date
            membershipTypeChoiceBox.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
                if (newVal != null) updateCalculatedDatesAndPrice();
            });

            startDatePicker.valueProperty().addListener((obs, oldVal, newVal) -> {
                if (newVal != null) updateCalculatedDatesAndPrice();
            });

            // 4. Setup search filter
            filteredList = new FilteredList<>(memberList, p -> true);
            searchField.textProperty().addListener((obs, oldVal, newVal) -> {
                filteredList.setPredicate(member -> {
                    if (newVal == null || newVal.isBlank()) return true;
                    String filter = newVal.toLowerCase().trim();

                    return (member.getFullName() != null && member.getFullName().toLowerCase().contains(filter))
                            || (member.getIdHex() != null && member.getIdHex().toLowerCase().contains(filter))
                            || (member.getContactNumber() != null && member.getContactNumber().toLowerCase().contains(filter))
                            || (member.getEmail() != null && member.getEmail().toLowerCase().contains(filter))
                            || (member.getMembershipType() != null && member.getMembershipType().toLowerCase().contains(filter))
                            || (member.getCalculatedStatus() != null && member.getCalculatedStatus().toLowerCase().contains(filter));
                });
            });

            SortedList<Member> sortedList = new SortedList<>(filteredList);
            sortedList.comparatorProperty().bind(memberTable.comparatorProperty());
            memberTable.setItems(sortedList);

            // 5. Table row selection listener
            memberTable.getSelectionModel().selectedItemProperty().addListener((obs, oldSel, newSel) -> {
                if (newSel != null) {
                    selectedMember = newSel;
                    populateForm(newSel);
                    if (updateButton != null) updateButton.setDisable(false);
                    if (deactivateButton != null) deactivateButton.setDisable(false);
                    if (deleteButton != null) deleteButton.setDisable(false);
                }
            });

            loadMembers();

        } catch (Exception e) {
            e.printStackTrace();
            statusLabel.setText("Initialization error: " + e.getMessage());
            statusLabel.setStyle("-fx-text-fill: red;");
        }
    }

    private void updateCalculatedDatesAndPrice() {
        String type = membershipTypeChoiceBox.getValue();
        LocalDate start = startDatePicker.getValue() != null ? startDatePicker.getValue() : LocalDate.now();

        LocalDate end = Membership.calculateEndDate(start, type);
        endDatePicker.setValue(end);

        double price = Membership.getDefaultPrice(type);
        priceField.setText(String.format("%.2f", price));
    }

    private void loadMembers() {
        memberList.clear();
        memberList.addAll(memberService.findAll());
        statusLabel.setText("Loaded " + memberList.size() + " member(s).");
        statusLabel.setStyle("-fx-text-fill: green;");
    }

    private void populateForm(Member m) {
        fullNameField.setText(m.getFullName());
        genderComboBox.setValue(m.getGender() != null ? m.getGender() : "Male");
        contactField.setText(m.getContactNumber());
        emailField.setText(m.getEmail());
        ageField.setText(m.getAge() > 0 ? String.valueOf(m.getAge()) : "");
        addressField.setText(m.getAddress() != null ? m.getAddress() : "");
        membershipTypeChoiceBox.setValue(m.getMembershipType() != null ? m.getMembershipType().toUpperCase() : "MONTHLY");
        startDatePicker.setValue(m.getMembershipStartDate() != null ? m.getMembershipStartDate() : LocalDate.now());
        endDatePicker.setValue(m.getMembershipEndDate() != null ? m.getMembershipEndDate() : Membership.calculateEndDate(startDatePicker.getValue(), membershipTypeChoiceBox.getValue()));
        priceField.setText(String.format("%.2f", m.getMembershipPrice() > 0 ? m.getMembershipPrice() : Membership.getDefaultPrice(membershipTypeChoiceBox.getValue())));
        statusChoiceBox.setValue(m.getCalculatedStatus());
    }

    @FXML
    private void handleClearForm() {
        clearForm();
    }

    private void clearForm() {
        fullNameField.clear();
        genderComboBox.setValue("Male");
        contactField.clear();
        emailField.clear();
        ageField.clear();
        addressField.clear();
        membershipTypeChoiceBox.setValue("MONTHLY");
        startDatePicker.setValue(LocalDate.now());
        updateCalculatedDatesAndPrice();
        statusChoiceBox.setValue("ACTIVE");

        selectedMember = null;
        memberTable.getSelectionModel().clearSelection();

        if (updateButton != null) updateButton.setDisable(true);
        if (deactivateButton != null) deactivateButton.setDisable(true);
        if (deleteButton != null) deleteButton.setDisable(true);
        statusLabel.setText("Form cleared.");
        statusLabel.setStyle("-fx-text-fill: gray;");
    }

    @FXML
    public void handleAddMember() {
        try {
            String fullName = fullNameField.getText() != null ? fullNameField.getText().trim() : "";
            String gender = genderComboBox.getValue();
            String contact = contactField.getText() != null ? contactField.getText().trim() : "";
            String email = emailField.getText() != null ? emailField.getText().trim() : "";
            String address = addressField.getText() != null ? addressField.getText().trim() : "";
            String type = membershipTypeChoiceBox.getValue();
            LocalDate start = startDatePicker.getValue();
            LocalDate end = endDatePicker.getValue();
            String status = statusChoiceBox.getValue();

            // Validations
            if (fullName.isBlank() || contact.isBlank() || email.isBlank()) {
                statusLabel.setText("Validation error: Full Name, Contact, and Email are required.");
                statusLabel.setStyle("-fx-text-fill: red;");
                return;
            }

            if (!ValidationUtils.isValidEmail(email)) {
                statusLabel.setText("Validation error: Invalid email format.");
                statusLabel.setStyle("-fx-text-fill: red;");
                return;
            }

            if (!ValidationUtils.isValidPhone(contact)) {
                statusLabel.setText("Validation error: Invalid contact number format (9-11 digits).");
                statusLabel.setStyle("-fx-text-fill: red;");
                return;
            }

            if (memberService.findByEmail(email) != null) {
                statusLabel.setText("Validation error: A member with this email already exists.");
                statusLabel.setStyle("-fx-text-fill: red;");
                return;
            }

            int age = 0;
            if (ageField.getText() != null && !ageField.getText().isBlank()) {
                try {
                    age = Integer.parseInt(ageField.getText().trim());
                    if (age < 0 || age > 120) {
                        statusLabel.setText("Validation error: Age must be between 0 and 120.");
                        statusLabel.setStyle("-fx-text-fill: red;");
                        return;
                    }
                } catch (NumberFormatException e) {
                    statusLabel.setText("Validation error: Age must be a valid integer number.");
                    statusLabel.setStyle("-fx-text-fill: red;");
                    return;
                }
            }

            double price = Membership.getDefaultPrice(type);
            if (priceField.getText() != null && !priceField.getText().isBlank()) {
                try {
                    price = Double.parseDouble(priceField.getText().trim());
                } catch (NumberFormatException ignored) { }
            }

            Member newMember = new Member();
            newMember.setFullName(fullName);
            newMember.setGender(gender);
            newMember.setContactNumber(contact);
            newMember.setEmail(email);
            newMember.setAge(age);
            newMember.setAddress(address);
            newMember.setMembershipType(type);
            newMember.setMembershipStartDate(start);
            newMember.setMembershipEndDate(end);
            newMember.setMembershipPrice(price);
            newMember.setStatus(status);

            if (memberService.save(newMember)) {
                loadMembers();
                clearForm();
                statusLabel.setText("Member '" + fullName + "' added successfully!");
                statusLabel.setStyle("-fx-text-fill: green;");
            } else {
                statusLabel.setText("Failed to save member to FitLife API.");
                statusLabel.setStyle("-fx-text-fill: red;");
            }

        } catch (Exception e) {
            statusLabel.setText("Error adding member: " + e.getMessage());
            statusLabel.setStyle("-fx-text-fill: red;");
            e.printStackTrace();
        }
    }

    // Retain compatibility with existing FXML method binding
    @FXML
    protected void onAddMemberButtonClick() {
        handleAddMember();
    }

    @FXML
    public void handleUpdateMember() {
        if (selectedMember == null) {
            statusLabel.setText("Please select a member from the table to update.");
            statusLabel.setStyle("-fx-text-fill: red;");
            return;
        }

        try {
            String fullName = fullNameField.getText() != null ? fullNameField.getText().trim() : "";
            String contact = contactField.getText() != null ? contactField.getText().trim() : "";
            String email = emailField.getText() != null ? emailField.getText().trim() : "";

            if (fullName.isBlank() || contact.isBlank() || email.isBlank()) {
                statusLabel.setText("Validation error: Full Name, Contact, and Email cannot be empty.");
                statusLabel.setStyle("-fx-text-fill: red;");
                return;
            }

            if (!ValidationUtils.isValidEmail(email)) {
                statusLabel.setText("Validation error: Invalid email format.");
                statusLabel.setStyle("-fx-text-fill: red;");
                return;
            }

            if (!ValidationUtils.isValidPhone(contact)) {
                statusLabel.setText("Validation error: Invalid contact number format (9-11 digits).");
                statusLabel.setStyle("-fx-text-fill: red;");
                return;
            }

            // Check if email changed and belongs to someone else
            Member existingWithEmail = memberService.findByEmail(email);
            if (existingWithEmail != null && !existingWithEmail.getId().equals(selectedMember.getId())) {
                statusLabel.setText("Validation error: Email is already used by another member.");
                statusLabel.setStyle("-fx-text-fill: red;");
                return;
            }

            int age = 0;
            if (ageField.getText() != null && !ageField.getText().isBlank()) {
                try {
                    age = Integer.parseInt(ageField.getText().trim());
                } catch (NumberFormatException e) {
                    statusLabel.setText("Validation error: Age must be a number.");
                    statusLabel.setStyle("-fx-text-fill: red;");
                    return;
                }
            }

            double price = selectedMember.getMembershipPrice();
            if (priceField.getText() != null && !priceField.getText().isBlank()) {
                try {
                    price = Double.parseDouble(priceField.getText().trim());
                } catch (NumberFormatException ignored) { }
            }

            selectedMember.setFullName(fullName);
            selectedMember.setGender(genderComboBox.getValue());
            selectedMember.setContactNumber(contact);
            selectedMember.setEmail(email);
            selectedMember.setAge(age);
            selectedMember.setAddress(addressField.getText() != null ? addressField.getText().trim() : "");
            selectedMember.setMembershipType(membershipTypeChoiceBox.getValue());
            selectedMember.setMembershipStartDate(startDatePicker.getValue());
            selectedMember.setMembershipEndDate(endDatePicker.getValue());
            selectedMember.setMembershipPrice(price);
            selectedMember.setStatus(statusChoiceBox.getValue());

            if (memberService.update(selectedMember)) {
                loadMembers();
                clearForm();
                statusLabel.setText("Member updated successfully!");
                statusLabel.setStyle("-fx-text-fill: green;");
            } else {
                statusLabel.setText("Failed to update member.");
                statusLabel.setStyle("-fx-text-fill: red;");
            }

        } catch (Exception e) {
            statusLabel.setText("Error updating member: " + e.getMessage());
            statusLabel.setStyle("-fx-text-fill: red;");
            e.printStackTrace();
        }
    }

    @FXML
    public void handleDeactivateMember() {
        if (selectedMember == null) {
            statusLabel.setText("Please select a member to deactivate.");
            statusLabel.setStyle("-fx-text-fill: red;");
            return;
        }

        Alert alert = new Alert(Alert.AlertType.CONFIRMATION, "Deactivate (Suspend) member " + selectedMember.getFullName() + "?", ButtonType.YES, ButtonType.NO);
        alert.setHeaderText("Confirm Deactivation");
        alert.showAndWait();

        if (alert.getResult() == ButtonType.YES) {
            if (memberService.deactivate(selectedMember.getId())) {
                loadMembers();
                clearForm();
                statusLabel.setText("Member suspended successfully.");
                statusLabel.setStyle("-fx-text-fill: green;");
            } else {
                statusLabel.setText("Failed to deactivate member.");
                statusLabel.setStyle("-fx-text-fill: red;");
            }
        }
    }

    @FXML
    public void handleDeleteMember() {
        if (selectedMember == null) {
            statusLabel.setText("Please select a member to delete.");
            statusLabel.setStyle("-fx-text-fill: red;");
            return;
        }

        // Safe deletion check: does this member have bookings?
        boolean hasBookings = memberService.hasBookings(selectedMember.getId(), selectedMember.getFullName());

        if (hasBookings) {
            Alert alert = new Alert(Alert.AlertType.WARNING);
            alert.setTitle("Data Safety Warning");
            alert.setHeaderText("Cannot Delete Member with Booking History");
            alert.setContentText("Member '" + selectedMember.getFullName() + "' has existing bookings. To protect data integrity and financial records, this member cannot be permanently deleted.\n\nWould you like to Deactivate (Suspend) this member instead?");
            ButtonType suspendButton = new ButtonType("Deactivate Member");
            ButtonType cancelButton = new ButtonType("Cancel", ButtonBar.ButtonData.CANCEL_CLOSE);
            alert.getButtonTypes().setAll(suspendButton, cancelButton);

            alert.showAndWait().ifPresent(response -> {
                if (response == suspendButton) {
                    memberService.deactivate(selectedMember.getId());
                    loadMembers();
                    clearForm();
                    statusLabel.setText("Member suspended instead of deleted.");
                    statusLabel.setStyle("-fx-text-fill: orange;");
                }
            });
            return;
        }

        // Normal safe deletion
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION, "Are you sure you want to permanently delete member " + selectedMember.getFullName() + "?", ButtonType.YES, ButtonType.NO);
        confirm.setTitle("Confirm Deletion");
        confirm.showAndWait();

        if (confirm.getResult() == ButtonType.YES) {
            if (memberService.delete(selectedMember.getId())) {
                loadMembers();
                clearForm();
                statusLabel.setText("Member deleted successfully.");
                statusLabel.setStyle("-fx-text-fill: green;");
            } else {
                statusLabel.setText("Failed to delete member.");
                statusLabel.setStyle("-fx-text-fill: red;");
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
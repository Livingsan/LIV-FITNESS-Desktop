package org.example.gymmanagementapp;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import java.io.IOException;

public class MemberProfileController {

    // Profile Details
    @FXML private Label memberIdLabel;
    @FXML private Label usernameLabel;
    @FXML private TextField fullNameField;
    @FXML private Label genderLabel;
    @FXML private TextField ageField;
    @FXML private TextField contactField;
    @FXML private TextField emailField;
    @FXML private TextField addressField;
    @FXML private Label joinDateLabel;

    // Membership Details
    @FXML private Label membershipTypeLabel;
    @FXML private Label membershipStatusLabel;
    @FXML private Label startDateLabel;
    @FXML private Label endDateLabel;
    @FXML private Label priceLabel;

    @FXML private Label messageLabel;

    private Member currentMember;
    private final MemberProfileApiService profileService = new MemberProfileApiService();

    @FXML
    public void initialize() {
        try {
            loadMemberProfile();

        } catch (Exception e) {
            e.printStackTrace();
            setError("Error loading profile: " + e.getMessage());
        }
    }

    private void loadMemberProfile() {
        try {
            currentMember = profileService.load();
        } catch (Exception e) {
            setError(e.getMessage() == null ? "Unable to load member profile." : e.getMessage());
            return;
        }

        // Populate fields
        memberIdLabel.setText(currentMember.getIdHex());
        usernameLabel.setText(currentMember.getUsername() != null ? currentMember.getUsername() : SessionContext.getCurrentUser());
        fullNameField.setText(currentMember.getFullName() != null ? currentMember.getFullName() : "");
        genderLabel.setText(currentMember.getGender() != null ? currentMember.getGender() : "Not specified");
        ageField.setText(currentMember.getAge() > 0 ? String.valueOf(currentMember.getAge()) : "");
        contactField.setText(currentMember.getContactNumber() != null ? currentMember.getContactNumber() : "");
        emailField.setText(currentMember.getEmail() != null ? currentMember.getEmail() : "");
        addressField.setText(currentMember.getAddress() != null ? currentMember.getAddress() : "");
        joinDateLabel.setText(currentMember.getJoinDate() != null ? currentMember.getJoinDate().toString() : "N/A");

        // Membership info
        membershipTypeLabel.setText(currentMember.getMembershipType() != null ? currentMember.getMembershipType() : "MONTHLY");

        String status = currentMember.getCalculatedStatus();
        membershipStatusLabel.setText(status);
        if ("ACTIVE".equalsIgnoreCase(status)) {
            membershipStatusLabel.setTextFill(javafx.scene.paint.Color.web("#2e7d32"));
        } else if ("EXPIRED".equalsIgnoreCase(status)) {
            membershipStatusLabel.setTextFill(javafx.scene.paint.Color.web("#c62828"));
        } else {
            membershipStatusLabel.setTextFill(javafx.scene.paint.Color.web("#e65100"));
        }

        startDateLabel.setText(currentMember.getMembershipStartDate() != null ? currentMember.getMembershipStartDate().toString() : "N/A");
        endDateLabel.setText(currentMember.getMembershipEndDate() != null ? currentMember.getMembershipEndDate().toString() : "N/A");
        priceLabel.setText(String.format("Rs. %,.2f", currentMember.getMembershipPrice()));

        setSuccess("Profile loaded successfully.");
    }

    @FXML
    private void handleSaveProfile() {
        if (currentMember == null) {
            setError("No active member profile to update.");
            return;
        }

        try {
            String fullName = fullNameField.getText() != null ? fullNameField.getText().trim() : "";
            String contact = contactField.getText() != null ? contactField.getText().trim() : "";
            String email = emailField.getText() != null ? emailField.getText().trim() : "";
            String address = addressField.getText() != null ? addressField.getText().trim() : "";

            if (fullName.isEmpty() || contact.isEmpty() || email.isEmpty()) {
                setError("Full Name, Contact Number, and Email Address are required.");
                return;
            }

            int age = currentMember.getAge();
            if (ageField.getText() != null && !ageField.getText().isBlank()) {
                try {
                    age = Integer.parseInt(ageField.getText().trim());
                    if (age < 10 || age > 120) {
                        setError("Age must be between 10 and 120.");
                        return;
                    }
                } catch (NumberFormatException e) {
                    setError("Age must be a valid number.");
                    return;
                }
            }

            // Update member object
            currentMember.setFullName(fullName);
            currentMember.setContactNumber(contact);
            currentMember.setEmail(email);
            currentMember.setAddress(address);
            currentMember.setAge(age);

            profileService.update(new MemberProfileApiService.ProfileUpdate(fullName, contact, email, address, age));
            setSuccess("Your profile details have been successfully updated!");

        } catch (Exception e) {
            setError("Error updating profile: " + e.getMessage());
        }
    }

    @FXML
    private void handleBackToMenu(ActionEvent event) throws IOException {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/member-main-menu.fxml"));
        Parent root = loader.load();
        Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
        stage.setScene(new Scene(root, 950, 650));
        stage.setTitle("LIVFitness - Member Portal");
        stage.show();
    }

    private void setSuccess(String msg) {
        messageLabel.setText(msg);
        messageLabel.setTextFill(javafx.scene.paint.Color.GREEN);
    }

    private void setError(String msg) {
        messageLabel.setText(msg);
        messageLabel.setTextFill(javafx.scene.paint.Color.RED);
    }
}

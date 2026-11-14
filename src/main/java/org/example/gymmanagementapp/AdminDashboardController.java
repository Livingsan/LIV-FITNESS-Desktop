package org.example.gymmanagementapp;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.stage.Stage;

import java.io.IOException;
import java.time.LocalDate;
import java.util.List;

public class AdminDashboardController {

    // Metric Labels
    @FXML private Label activeMembersLabel;
    @FXML private Label totalMembersLabel;
    @FXML private Label totalStaffLabel;
    @FXML private Label totalTrainersLabel;
    @FXML private Label activeProgramsLabel;
    @FXML private Label totalProgramsLabel;
    @FXML private Label confirmedBookingsLabel;
    @FXML private Label totalBookingsLabel;
    @FXML private Label totalRevenueLabel;
    @FXML private Label statusLabel;

    // Recent Bookings Table
    @FXML private TableView<Booking> recentBookingsTable;
    @FXML private TableColumn<Booking, String> colMember;
    @FXML private TableColumn<Booking, String> colProgram;
    @FXML private TableColumn<Booking, String> colTrainer;
    @FXML private TableColumn<Booking, LocalDate> colStartDate;
    @FXML private TableColumn<Booking, Double> colCost;
    @FXML private TableColumn<Booking, String> colStatus;
    @FXML private TableColumn<Booking, String> colPayment;

    private ObservableList<Booking> recentBookingsList;

    @FXML
    public void initialize() {
        try {
            setupTable();
            loadDashboardData();

        } catch (Exception e) {
            e.printStackTrace();
            statusLabel.setText("Failed to load dashboard: " + e.getMessage());
            statusLabel.setTextFill(javafx.scene.paint.Color.RED);
        }
    }

    private void setupTable() {
        colMember.setCellValueFactory(new PropertyValueFactory<>("fullName"));
        colProgram.setCellValueFactory(new PropertyValueFactory<>("program"));
        colTrainer.setCellValueFactory(new PropertyValueFactory<>("trainer"));
        colStartDate.setCellValueFactory(new PropertyValueFactory<>("startDate"));
        colCost.setCellValueFactory(new PropertyValueFactory<>("totalCost"));
        colStatus.setCellValueFactory(new PropertyValueFactory<>("bookingStatus"));
        colPayment.setCellValueFactory(cell -> {
            Booking b = cell.getValue();
            String pStatus = b.getPaymentStatus();
            String pMethod = b.getPaymentMethod();
            return new SimpleStringProperty(pStatus + (pMethod != null && !pMethod.isBlank() ? " (" + pMethod + ")" : ""));
        });

        recentBookingsList = FXCollections.observableArrayList();
        recentBookingsTable.setItems(recentBookingsList);
    }

    private void loadDashboardData() {
        try {
            DashboardMetrics metrics = new DashboardApiService().getMetrics();
            activeMembersLabel.setText(String.valueOf(metrics.activeMembers));
            totalMembersLabel.setText("Total: " + metrics.totalMembers);
            totalStaffLabel.setText(String.valueOf(metrics.totalStaff));
            totalTrainersLabel.setText("Trainers: " + metrics.totalTrainers);
            activeProgramsLabel.setText(String.valueOf(metrics.activePrograms));
            totalProgramsLabel.setText("Total: " + metrics.totalPrograms);
            confirmedBookingsLabel.setText(String.valueOf(metrics.confirmedBookings));
            totalBookingsLabel.setText("Total: " + metrics.totalBookings);
            totalRevenueLabel.setText(String.format("Rs. %,.2f", metrics.totalRevenue));
            recentBookingsList.clear();
            if (metrics.recentBookings != null) recentBookingsList.addAll(metrics.recentBookings);

            statusLabel.setText("Dashboard refreshed successfully.");
            statusLabel.setTextFill(javafx.scene.paint.Color.GREEN);

        } catch (Exception e) {
            e.printStackTrace();
            statusLabel.setText("Error loading metrics: " + e.getMessage());
            statusLabel.setTextFill(javafx.scene.paint.Color.RED);
        }
    }

    @FXML
    private void handleRefresh(ActionEvent event) {
        loadDashboardData();
    }

    @FXML
    private void handleBackToMenu(ActionEvent event) throws IOException {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/admin-main-menu.fxml"));
        Parent root = loader.load();
        Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
        stage.setScene(new Scene(root, 950, 650));
        stage.setTitle("LIVFitness - Admin Dashboard");
        stage.show();
    }
}

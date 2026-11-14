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
import javafx.scene.text.Text;
import javafx.stage.Stage;

import java.io.IOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ManageBookingsController {

    @FXML private Text headerTitle;
    @FXML private ChoiceBox<String> statusFilterChoiceBox;
    @FXML private TextField searchField;

    // FXML Table Elements
    @FXML private TableView<Booking> bookingsTable;
    @FXML private TableColumn<Booking, String> fullNameColumn;
    @FXML private TableColumn<Booking, String> contactColumn;
    @FXML private TableColumn<Booking, String> membershipColumn;
    @FXML private TableColumn<Booking, String> programColumn;
    @FXML private TableColumn<Booking, String> trainerColumn;
    @FXML private TableColumn<Booking, LocalDate> startDateColumn;
    @FXML private TableColumn<Booking, String> timeSlotColumn;
    @FXML private TableColumn<Booking, Integer> sessionsColumn;
    @FXML private TableColumn<Booking, Double> costColumn;
    @FXML private TableColumn<Booking, String> bookingStatusColumn;
    @FXML private TableColumn<Booking, String> paymentStatusColumn;
    @FXML private TableColumn<Booking, String> paymentMethodColumn;

    // FXML Form Elements
    @FXML private TextField fullNameField;
    @FXML private TextField contactNumberField;
    @FXML private ChoiceBox<String> membershipChoiceBox;
    @FXML private ChoiceBox<String> programChoiceBox;
    @FXML private TextField trainerField;
    @FXML private DatePicker startDatePicker;
    @FXML private ComboBox<String> timeSlotComboBox;
    @FXML private TextField sessionsField;
    @FXML private TextField totalCostField;
    @FXML private ChoiceBox<String> bookingStatusChoiceBox;
    @FXML private ChoiceBox<String> paymentStatusChoiceBox;
    @FXML private ChoiceBox<String> paymentMethodChoiceBox;

    @FXML private Button updateButton;
    @FXML private Button cancelButton;
    @FXML private Button deleteButton;
    @FXML private Label messageLabel;

    private BookingApiService bookingService;
    private ProgramApiService programService;
    private ObservableList<Booking> bookingList;
    private FilteredList<Booking> filteredList;
    private Booking selectedBooking;

    // Program cache to get Program ID, Trainer, and Cost Per Session easily
    private final Map<String, Program> programMap = new HashMap<>();

    @FXML
    public void initialize() {
        try {
            this.bookingService = new BookingApiService();
            this.programService = new ProgramApiService();

            // Configure title depending on user role
            if (headerTitle != null) {
                if (SessionContext.isMember()) {
                    headerTitle.setText("LIVFitness - My Bookings");
                } else {
                    headerTitle.setText("LIVFitness - Manage Bookings");
                }
            }

            setupTableColumns();
            loadDropdowns();
            setupCostCalculationListeners();
            setupFilterAndSearch();
            setupSelectionListener();

            // If a member is logged in, default the name field to their username
            if (SessionContext.isMember() && SessionContext.getCurrentUser() != null) {
                fullNameField.setText(SessionContext.getCurrentUser());
            }

            loadBookings();

        } catch (Exception e) {
            e.printStackTrace();
            setError("API setup failed during initialization: " + e.getMessage());
        }
    }

    private void setupTableColumns() {
        fullNameColumn.setCellValueFactory(new PropertyValueFactory<>("fullName"));
        contactColumn.setCellValueFactory(new PropertyValueFactory<>("contactNumber"));
        membershipColumn.setCellValueFactory(new PropertyValueFactory<>("membershipType"));
        programColumn.setCellValueFactory(new PropertyValueFactory<>("program"));
        trainerColumn.setCellValueFactory(new PropertyValueFactory<>("trainer"));
        startDateColumn.setCellValueFactory(new PropertyValueFactory<>("startDate"));
        if (timeSlotColumn != null) {
            timeSlotColumn.setCellValueFactory(new PropertyValueFactory<>("timeSlot"));
        }
        sessionsColumn.setCellValueFactory(new PropertyValueFactory<>("numberOfSessions"));
        costColumn.setCellValueFactory(new PropertyValueFactory<>("totalCost"));
        bookingStatusColumn.setCellValueFactory(new PropertyValueFactory<>("bookingStatus"));
        paymentStatusColumn.setCellValueFactory(new PropertyValueFactory<>("paymentStatus"));
        paymentMethodColumn.setCellValueFactory(new PropertyValueFactory<>("paymentMethod"));
    }

    private void loadDropdowns() {
        // Membership types
        membershipChoiceBox.getItems().clear();
        membershipChoiceBox.getItems().addAll("MONTHLY", "QUARTERLY", "ANNUAL", "Trial");
        membershipChoiceBox.setValue("MONTHLY");

        // Booking status choices
        bookingStatusChoiceBox.getItems().clear();
        bookingStatusChoiceBox.getItems().addAll("CONFIRMED", "CANCELLED", "COMPLETED");
        bookingStatusChoiceBox.setValue("CONFIRMED");

        // Payment status choices
        paymentStatusChoiceBox.getItems().clear();
        paymentStatusChoiceBox.getItems().addAll("PENDING", "PAID");
        paymentStatusChoiceBox.setValue("PENDING");

        // Payment method choices
        paymentMethodChoiceBox.getItems().clear();
        paymentMethodChoiceBox.getItems().addAll("CASH", "CARD", "BANK_TRANSFER");
        paymentMethodChoiceBox.setValue("CASH");

        // Filter choice box
        statusFilterChoiceBox.getItems().clear();
        statusFilterChoiceBox.getItems().addAll("ALL", "CONFIRMED", "CANCELLED", "COMPLETED");
        statusFilterChoiceBox.setValue("ALL");

        // Load active programs into program choice box
        loadProgramsIntoChoiceBox();
    }

    private void loadProgramsIntoChoiceBox() {
        if (programService != null) {
            programChoiceBox.getItems().clear();
            programMap.clear();

            List<Program> activePrograms = programService.findAllActive();
            for (Program p : activePrograms) {
                String key = getOfferingDisplayKey(p);
                programChoiceBox.getItems().add(key);
                programMap.put(key, p);
            }

            if (!programChoiceBox.getItems().isEmpty()) {
                programChoiceBox.setValue(programChoiceBox.getItems().get(0));
                updateProgramDetails(programChoiceBox.getItems().get(0));
            }
        }
    }

    private String getOfferingDisplayKey(Program p) {
        if (p == null) return "";
        String trainer = p.getTrainer() != null ? p.getTrainer() : "Unassigned";
        String idSuffix = p.getIdHex() != null && !p.getIdHex().isBlank() ? " [" + p.getIdHex() + "]" : "";
        return p.getName() + " — " + trainer + idSuffix;
    }

    private Program findSelectedProgram() {
        String selectedKey = programChoiceBox.getValue();
        if (selectedKey != null && programMap.containsKey(selectedKey)) {
            return programMap.get(selectedKey);
        }
        return null;
    }

    private void updateProgramDetails(String offeringKey) {
        if (offeringKey != null && programMap.containsKey(offeringKey)) {
            Program p = programMap.get(offeringKey);
            trainerField.setText(p.getTrainer());
            configureDatePickerForProgram(p);
        } else {
            trainerField.clear();
            startDatePicker.setDayCellFactory(null);
            if (timeSlotComboBox != null) timeSlotComboBox.getItems().clear();
        }
        calculateAndUpdateCost();
    }

    /**
     * Restricts startDatePicker to upcoming matching schedule dates up to 30 days ahead
     * and strictly within the offering's availability dates.
     */
    private void configureDatePickerForProgram(Program program) {
        if (program == null) return;
        List<LocalDate> validDates = program.getUpcomingDates(30);
        List<LocalDate> bookableDates = validDates.stream()
                .filter(date -> !getAvailableTimeSlots(program, date).isEmpty())
                .toList();

        startDatePicker.setDayCellFactory(picker -> new DateCell() {
            @Override
            public void updateItem(LocalDate item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setDisable(true);
                } else if (!bookableDates.contains(item)) {
                    setDisable(true);
                    setStyle("-fx-text-fill: #555e68; -fx-background-color: transparent;");
                } else {
                    setDisable(false);
                    setStyle("-fx-font-weight: bold; -fx-text-fill: #B8F34A;");
                }
            }
        });

        // If current picker value is null or invalid for this program, default to the next available date
        if (startDatePicker.getValue() == null || !bookableDates.contains(startDatePicker.getValue())) {
            if (!bookableDates.isEmpty()) {
                startDatePicker.setValue(bookableDates.get(0));
            } else {
                startDatePicker.setValue(null);
            }
        }

        // Dynamically refresh time slots for the chosen date
        refreshTimeSlotsForSelectedDate(program, startDatePicker.getValue());
    }

    /**
     * Dynamically populates the time-slot ComboBox with scheduled slots that still have capacity.
     */
    private void refreshTimeSlotsForSelectedDate(Program program, LocalDate selectedDate) {
        if (timeSlotComboBox == null) return;
        timeSlotComboBox.getItems().clear();

        if (program == null || selectedDate == null) {
            timeSlotComboBox.setPromptText("Select Date First");
            return;
        }

        List<String> availableSlots = getAvailableTimeSlots(program, selectedDate);

        if (!availableSlots.isEmpty()) {
            timeSlotComboBox.getItems().addAll(availableSlots);
            timeSlotComboBox.setValue(availableSlots.get(0));
        } else {
            timeSlotComboBox.setPromptText("No Slots with Capacity");
        }
    }

    private List<String> getAvailableTimeSlots(Program program, LocalDate selectedDate) {
        List<String> availableSlots = new ArrayList<>();
        if (program == null || selectedDate == null) return availableSlots;

        for (ProgramSchedule slot : program.getSchedulesForDay(selectedDate.getDayOfWeek().name())) {
            String slotRange = slot.getTimeRange();
            if (bookingService == null || !bookingService.isCapacityReached(program.getId(), program.getName(), selectedDate, slotRange, selectedBooking != null ? selectedBooking.getId() : null)) {
                availableSlots.add(slotRange);
            }
        }
        return availableSlots;
    }

    private void setupCostCalculationListeners() {
        programChoiceBox.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
            updateProgramDetails(newVal);
        });

        startDatePicker.valueProperty().addListener((obs, oldVal, newVal) -> {
            String offeringKey = programChoiceBox.getValue();
            if (offeringKey != null && programMap.containsKey(offeringKey)) {
                refreshTimeSlotsForSelectedDate(programMap.get(offeringKey), newVal);
            }
        });

        sessionsField.textProperty().addListener((obs, oldVal, newVal) -> {
            calculateAndUpdateCost();
        });
    }

    /**
     * Option A rule: 1 session per booking. Total Cost = Cost Per Session * Number of Sessions
     */
    private void calculateAndUpdateCost() {
        try {
            int sessions = 1;
            String text = sessionsField.getText();
            if (text != null && !text.isBlank()) {
                sessions = Integer.parseInt(text.trim());
            } else {
                sessions = 1;
            }

            String selectedProgName = programChoiceBox.getValue();
            double costPerSession = 1000.0; // fallback default
            if (selectedProgName != null && programMap.containsKey(selectedProgName)) {
                costPerSession = programMap.get(selectedProgName).getCostPerSession();
            }

            double total = Math.max(0, sessions) * costPerSession;
            totalCostField.setText(String.format("%.2f", total));
        } catch (NumberFormatException e) {
            totalCostField.setText("0.00");
        }
    }

    private void setupFilterAndSearch() {
        bookingList = FXCollections.observableArrayList();
        filteredList = new FilteredList<>(bookingList, b -> true);

        // Combined filter predicate
        Runnable updatePredicate = () -> {
            String filterStatus = statusFilterChoiceBox.getValue();
            String query = searchField.getText() != null ? searchField.getText().toLowerCase().trim() : "";

            filteredList.setPredicate(booking -> {
                // Status match
                boolean statusMatch = "ALL".equalsIgnoreCase(filterStatus)
                        || (booking.getBookingStatus() != null && booking.getBookingStatus().equalsIgnoreCase(filterStatus));

                if (!statusMatch) return false;

                // Search query match
                if (query.isEmpty()) return true;

                return (booking.getFullName() != null && booking.getFullName().toLowerCase().contains(query))
                        || (booking.getProgram() != null && booking.getProgram().toLowerCase().contains(query))
                        || (booking.getTrainer() != null && booking.getTrainer().toLowerCase().contains(query))
                        || (booking.getContactNumber() != null && booking.getContactNumber().contains(query))
                        || (booking.getPaymentStatus() != null && booking.getPaymentStatus().toLowerCase().contains(query));
            });
        };

        statusFilterChoiceBox.getSelectionModel().selectedItemProperty().addListener((obs, o, n) -> updatePredicate.run());
        searchField.textProperty().addListener((obs, o, n) -> updatePredicate.run());

        SortedList<Booking> sortedList = new SortedList<>(filteredList);
        sortedList.comparatorProperty().bind(bookingsTable.comparatorProperty());
        bookingsTable.setItems(sortedList);
    }

    private void setupSelectionListener() {
        bookingsTable.getSelectionModel().selectedItemProperty().addListener((obs, oldSelection, newSelection) -> {
            if (newSelection != null) {
                selectedBooking = newSelection;
                populateForm(newSelection);

                boolean isCompleted = newSelection.isCompleted();
                boolean isCancelled = newSelection.isCancelled();

                if (isCompleted) {
                    setFormEditable(false);
                    updateButton.setDisable(true);
                    cancelButton.setDisable(true);
                    deleteButton.setDisable(!SessionContext.isAdmin());
                    setError("Completed booking: Finalized and strictly read-only.");
                } else if (isCancelled) {
                    setFormEditable(false);
                    updateButton.setDisable(true);
                    cancelButton.setDisable(true);
                    deleteButton.setDisable(false);
                    messageLabel.setText("Cancelled booking: Read-only history record.");
                    messageLabel.setTextFill(javafx.scene.paint.Color.GRAY);
                } else {
                    setFormEditable(true);
                    updateButton.setDisable(false);
                    cancelButton.setDisable(false);
                    deleteButton.setDisable(false);
                    messageLabel.setText("Active booking selected.");
                    messageLabel.setTextFill(javafx.scene.paint.Color.web("#B8F34A"));
                }
            }
        });
    }

    private void setFormEditable(boolean editable) {
        fullNameField.setDisable(!editable);
        contactNumberField.setDisable(!editable);
        membershipChoiceBox.setDisable(!editable);
        programChoiceBox.setDisable(!editable);
        startDatePicker.setDisable(!editable);
        if (timeSlotComboBox != null) timeSlotComboBox.setDisable(!editable);
        sessionsField.setDisable(!editable);
        bookingStatusChoiceBox.setDisable(!editable);
        paymentStatusChoiceBox.setDisable(!editable);
        paymentMethodChoiceBox.setDisable(!editable);
    }

    private void loadBookings() {
        if (bookingService == null) {
            setError("Error: Booking service not initialized.");
            return;
        }

        bookingList.clear();
        if (SessionContext.isMember()) {
            String currentMemberId = SessionContext.getMemberId();
            if (currentMemberId == null) {
                setSuccess("No member profile linked to this account. No bookings found.");
                return;
            }
            bookingList.addAll(bookingService.findByMemberId(currentMemberId));
        } else {
            bookingList.addAll(bookingService.findAll());
        }

        if (bookingList.isEmpty()) {
            setSuccess(SessionContext.isMember() ? "You have no bookings recorded." : "No bookings found in FitLife API.");
        } else {
            setSuccess("Loaded " + bookingList.size() + " booking(s).");
        }
    }

    private void populateForm(Booking booking) {
        fullNameField.setText(booking.getFullName());
        contactNumberField.setText(booking.getContactNumber());
        if (booking.getMembershipType() != null) {
            membershipChoiceBox.setValue(booking.getMembershipType());
        }

        // Match offering in choice box by programId or name + trainer
        String matchedKey = null;
        for (Map.Entry<String, Program> entry : programMap.entrySet()) {
            Program p = entry.getValue();
            if (booking.getProgramId() != null && booking.getProgramId().equals(p.getId())) {
                matchedKey = entry.getKey();
                break;
            }
            if (booking.getProgram() != null && booking.getProgram().equalsIgnoreCase(p.getName())) {
                if (booking.getTrainer() == null || booking.getTrainer().isBlank() || booking.getTrainer().equalsIgnoreCase(p.getTrainer())) {
                    matchedKey = entry.getKey();
                    break;
                }
            }
        }
        if (matchedKey != null) {
            programChoiceBox.setValue(matchedKey);
        } else if (booking.getProgram() != null) {
            programChoiceBox.setValue(booking.getProgram());
        }

        trainerField.setText(booking.getTrainer());
        startDatePicker.setValue(booking.getStartDate());

        if (timeSlotComboBox != null) {
            String bSlot = booking.getTimeSlot();
            if (bSlot != null && !bSlot.isBlank()) {
                if (!timeSlotComboBox.getItems().contains(bSlot)) {
                    timeSlotComboBox.getItems().add(bSlot);
                }
                timeSlotComboBox.setValue(bSlot);
            }
        }

        sessionsField.setText(String.valueOf(booking.getNumberOfSessions()));
        totalCostField.setText(String.format("%.2f", booking.getTotalCost()));
        bookingStatusChoiceBox.setValue(booking.getBookingStatus());
        paymentStatusChoiceBox.setValue(booking.getPaymentStatus());
        paymentMethodChoiceBox.setValue(booking.getPaymentMethod());
    }

    private void clearForm() {
        setFormEditable(true);
        if (!SessionContext.isMember()) {
            fullNameField.clear();
        } else {
            fullNameField.setText(SessionContext.getCurrentUser());
        }
        contactNumberField.clear();
        membershipChoiceBox.setValue("MONTHLY");
        if (!programChoiceBox.getItems().isEmpty()) {
            programChoiceBox.setValue(programChoiceBox.getItems().get(0));
            updateProgramDetails(programChoiceBox.getItems().get(0));
        }
        sessionsField.setText("1");
        totalCostField.setText("0.00");
        bookingStatusChoiceBox.setValue("CONFIRMED");
        paymentStatusChoiceBox.setValue("PENDING");
        paymentMethodChoiceBox.setValue("CASH");

        selectedBooking = null;
        bookingsTable.getSelectionModel().clearSelection();
        updateButton.setDisable(true);
        cancelButton.setDisable(true);
        deleteButton.setDisable(true);
        messageLabel.setText("Form cleared.");
        messageLabel.setTextFill(javafx.scene.paint.Color.GRAY);
    }

    @FXML
    private void handleClearForm() {
        clearForm();
    }

    @FXML
    private void handleAddBooking() {
        try {
            String fullName = fullNameField.getText() != null ? fullNameField.getText().trim() : "";
            String contactNumber = contactNumberField.getText() != null ? contactNumberField.getText().trim() : "";
            String membershipType = membershipChoiceBox.getValue();
            String offeringKey = programChoiceBox.getValue();
            LocalDate startDate = startDatePicker.getValue();
            String timeSlot = timeSlotComboBox != null ? timeSlotComboBox.getValue() : null;
            String bookingStatus = bookingStatusChoiceBox.getValue() != null ? bookingStatusChoiceBox.getValue() : "CONFIRMED";
            String paymentStatus = paymentStatusChoiceBox.getValue() != null ? paymentStatusChoiceBox.getValue() : "PENDING";
            String paymentMethod = paymentMethodChoiceBox.getValue() != null ? paymentMethodChoiceBox.getValue() : "CASH";

            int sessions = 1;
            try {
                if (sessionsField.getText() != null && !sessionsField.getText().isBlank()) {
                    sessions = Integer.parseInt(sessionsField.getText().trim());
                }
                if (sessions <= 0) {
                    setError("Sessions must be greater than 0.");
                    return;
                }
            } catch (Exception e) {
                setError("Sessions must be a valid positive integer.");
                return;
            }

            if (fullName.isEmpty() || contactNumber.isEmpty() || membershipType == null || offeringKey == null || startDate == null) {
                setError("Please fill all required fields (Name, Contact, Tier, Program, Date).");
                return;
            }

            if (timeSlot == null || timeSlot.isBlank()) {
                setError("Please select a scheduled time slot with available capacity.");
                return;
            }

            // Retrieve selected Program Offering
            Program prog = findSelectedProgram();
            if (prog == null && programService != null) {
                prog = programService.findByName(offeringKey);
            }
            if (prog == null) {
                setError("Selected program offering was not found.");
                return;
            }

            String programName = prog.getName();
            String progId = prog.getId();
            String trainer = prog.getTrainer() != null ? prog.getTrainer() : trainerField.getText();

            // Date & slot capacity check
            if (bookingService.isCapacityReached(progId, programName, startDate, timeSlot, null)) {
                setError("Booking not allowed: Program '" + programName + "' has reached maximum capacity on " + startDate + " at " + timeSlot + ".");
                return;
            }

            // Duplicate booking check for this member
            String memberId = SessionContext.isMember() ? SessionContext.getMemberId() : null;
            if (bookingService.hasDuplicateBooking(memberId, fullName, progId, programName, startDate, timeSlot, null)) {
                setError("Duplicate booking: A booking already exists for " + fullName + " on " + startDate + " at " + timeSlot + ".");
                return;
            }

            double costPerSession = prog.getCostPerSession();
            double totalCost = sessions * costPerSession;

            LocalDate paymentDate = "PAID".equalsIgnoreCase(paymentStatus) ? LocalDate.now() : null;
            double amountPaid = "PAID".equalsIgnoreCase(paymentStatus) ? totalCost : 0.0;

            Booking newBooking = new Booking(
                    null,
                    memberId,
                    progId,
                    fullName,
                    contactNumber,
                    membershipType,
                    programName,
                    trainer,
                    startDate,
                    timeSlot,
                    sessions,
                    totalCost,
                    bookingStatus,
                    paymentStatus,
                    paymentMethod,
                    paymentDate,
                    amountPaid
            );

            if (bookingService.save(newBooking)) {
                loadBookings();
                clearForm();
                setSuccess("Booking created successfully! Total Cost: Rs. " + String.format("%.2f", totalCost));
            } else {
                setError("Failed to create booking: Slot capacity reached, duplicate booking, or date outside schedule.");
            }
        } catch (Exception e) {
            setError("Error creating booking: " + e.getMessage());
        }
    }

    @FXML
    private void handleUpdateBooking() {
        if (selectedBooking == null) {
            setError("Please select a booking from the table to update.");
            return;
        }

        // Rule: Completed bookings are strictly read-only
        if (selectedBooking.isCompleted()) {
            setError("Completed bookings are finalized and read-only. Edits are not permitted.");
            return;
        }

        // Rule: Members cannot edit cancelled bookings
        if (SessionContext.isMember() && selectedBooking.isCancelled()) {
            setError("Cancelled bookings cannot be modified.");
            return;
        }

        // Ownership validation at Controller layer
        if (SessionContext.isMember()) {
            String currentMemberId = SessionContext.getMemberId();
            if (currentMemberId == null || !currentMemberId.equals(selectedBooking.getMemberId())) {
                setError("Unauthorized: You can only edit your own bookings.");
                return;
            }
        }

        try {
            String fullName = fullNameField.getText() != null ? fullNameField.getText().trim() : "";
            String contactNumber = contactNumberField.getText() != null ? contactNumberField.getText().trim() : "";
            String membershipType = membershipChoiceBox.getValue();
            String offeringKey = programChoiceBox.getValue();
            LocalDate startDate = startDatePicker.getValue();
            String timeSlot = timeSlotComboBox != null ? timeSlotComboBox.getValue() : selectedBooking.getTimeSlot();

            int sessions = 1;
            try {
                if (sessionsField.getText() != null && !sessionsField.getText().isBlank()) {
                    sessions = Integer.parseInt(sessionsField.getText().trim());
                }
                if (sessions <= 0) {
                    setError("Sessions must be greater than 0.");
                    return;
                }
            } catch (Exception e) {
                setError("Sessions must be a valid positive integer.");
                return;
            }

            if (fullName.isEmpty() || contactNumber.isEmpty() || membershipType == null || offeringKey == null || startDate == null) {
                setError("Please fill all required fields.");
                return;
            }

            Program prog = findSelectedProgram();
            if (prog == null && programService != null) {
                prog = programService.findByName(offeringKey);
            }

            String programName = prog != null ? prog.getName() : selectedBooking.getProgram();
            String progId = prog != null ? prog.getId() : selectedBooking.getProgramId();
            String trainer = prog != null ? prog.getTrainer() : (selectedBooking.getTrainer() != null ? selectedBooking.getTrainer() : trainerField.getText());
            double costPerSession = prog != null ? prog.getCostPerSession() : (selectedBooking.getTotalCost() / Math.max(1, selectedBooking.getNumberOfSessions()));
            double totalCost = sessions * costPerSession;

            String bookingStatus = bookingStatusChoiceBox.getValue() != null ? bookingStatusChoiceBox.getValue() : selectedBooking.getBookingStatus();
            String paymentStatus = paymentStatusChoiceBox.getValue() != null ? paymentStatusChoiceBox.getValue() : selectedBooking.getPaymentStatus();
            String paymentMethod = paymentMethodChoiceBox.getValue() != null ? paymentMethodChoiceBox.getValue() : selectedBooking.getPaymentMethod();

            selectedBooking.setFullName(fullName);
            selectedBooking.setContactNumber(contactNumber);
            selectedBooking.setMembershipType(membershipType);
            selectedBooking.setProgram(programName);
            selectedBooking.setProgramId(progId);
            selectedBooking.setTrainer(trainer);
            selectedBooking.setStartDate(startDate);
            selectedBooking.setTimeSlot(timeSlot != null ? timeSlot : "");
            selectedBooking.setNumberOfSessions(sessions);
            selectedBooking.setTotalCost(totalCost);
            selectedBooking.setBookingStatus(bookingStatus);
            selectedBooking.setPaymentStatus(paymentStatus);
            selectedBooking.setPaymentMethod(paymentMethod);

            if ("PAID".equalsIgnoreCase(paymentStatus) && selectedBooking.getPaymentDate() == null) {
                selectedBooking.setPaymentDate(LocalDate.now());
                selectedBooking.setAmountPaid(totalCost);
            }

            if (bookingService.update(selectedBooking)) {
                loadBookings();
                clearForm();
                setSuccess("Booking updated successfully!");
            } else {
                setError("Failed to update booking. Check slot capacity and schedule.");
            }
        } catch (Exception e) {
            setError("Error updating booking: " + e.getMessage());
        }
    }

    @FXML
    private void handleCancelBooking() {
        if (selectedBooking == null) {
            setError("Please select a booking to cancel.");
            return;
        }

        if (selectedBooking.isCompleted()) {
            setError("Cannot cancel: Completed bookings are finalized and cannot be modified.");
            return;
        }

        if (selectedBooking.isCancelled()) {
            setError("This booking is already cancelled.");
            return;
        }

        if (SessionContext.isMember()) {
            String currentMemberId = SessionContext.getMemberId();
            if (currentMemberId == null || !currentMemberId.equals(selectedBooking.getMemberId())) {
                setError("Unauthorized: You can only cancel your own bookings.");
                return;
            }
        }

        Alert alert = new Alert(Alert.AlertType.CONFIRMATION,
                "Are you sure you want to cancel the booking for " + selectedBooking.getFullName() + "?",
                ButtonType.YES, ButtonType.NO);
        alert.setTitle("Confirm Cancellation");
        alert.showAndWait();

        if (alert.getResult() == ButtonType.YES) {
            if (bookingService.cancel(selectedBooking.getId())) {
                loadBookings();
                clearForm();
                setSuccess("Booking has been successfully cancelled.");
            } else {
                setError("Failed to cancel booking.");
            }
        }
    }

    @FXML
    private void handleDeleteBooking() {
        if (selectedBooking == null) {
            setError("Please select a booking to delete.");
            return;
        }

        // Ownership validation at Controller layer
        if (SessionContext.isMember()) {
            String currentMemberId = SessionContext.getMemberId();
            if (currentMemberId == null || !currentMemberId.equals(selectedBooking.getMemberId())) {
                setError("Unauthorized: You can only delete your own bookings.");
                return;
            }
        }

        Alert alert = new Alert(Alert.AlertType.CONFIRMATION,
                "Are you sure you want to delete this booking record? (Consider 'Cancel' instead to retain history)",
                ButtonType.YES, ButtonType.NO);
        alert.setTitle("Confirm Booking Deletion");
        alert.showAndWait();

        if (alert.getResult() == ButtonType.YES) {
            if (bookingService.delete(selectedBooking.getId())) {
                loadBookings();
                clearForm();
                setSuccess("Booking record deleted successfully.");
            } else {
                setError("Failed to delete booking.");
            }
        }
    }

    @FXML
    private void handleBackToMenu(ActionEvent event) throws IOException {
        String fxml = SessionContext.isAdmin() ? "/admin-main-menu.fxml" : "/member-main-menu.fxml";
        String title = SessionContext.isAdmin() ? "LIVFitness - Admin Dashboard" : "LIVFitness - Member Portal";
        FXMLLoader loader = new FXMLLoader(getClass().getResource(fxml));
        Parent root = loader.load();

        Stage stage = (Stage)((Node)event.getSource()).getScene().getWindow();
        stage.setScene(new Scene(root, 950, 650));
        stage.setTitle(title);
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

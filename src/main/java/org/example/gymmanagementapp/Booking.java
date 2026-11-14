package org.example.gymmanagementapp;

import java.time.LocalDate;

public class Booking {

    private String id;
    private String memberId;    // Stable reference to the member who owns this booking
    private String programId;   // Stable reference to Program
    private String fullName;
    private String contactNumber;
    private String membershipType;
    private String program;       // Program Name
    private String trainer;       // Trainer Name
    private LocalDate startDate;
    private String timeSlot;      // e.g. "06:00 PM - 07:00 PM"
    private int numberOfSessions;
    private double totalCost;

    // Phase 4: Booking Status & Simple Payment Information
    private String bookingStatus; // CONFIRMED, CANCELLED, COMPLETED
    private String paymentStatus; // PENDING, PAID
    private String paymentMethod; // CASH, CARD, BANK_TRANSFER
    private LocalDate paymentDate;
    private double amountPaid;

    // --- Default Constructor ---
    public Booking() {
        this.bookingStatus = "CONFIRMED";
        this.paymentStatus = "PENDING";
        this.paymentMethod = "CASH";
    }

    // --- Full Constructor with timeSlot ---
    public Booking(String id, String memberId, String programId, String fullName, String contactNumber,
                   String membershipType, String program, String trainer, LocalDate startDate, String timeSlot,
                   int numberOfSessions, double totalCost, String bookingStatus,
                   String paymentStatus, String paymentMethod, LocalDate paymentDate, double amountPaid) {
        this.id = id;
        this.memberId = memberId;
        this.programId = programId;
        this.fullName = fullName;
        this.contactNumber = contactNumber;
        this.membershipType = membershipType;
        this.program = program;
        this.trainer = trainer;
        this.startDate = startDate;
        this.timeSlot = timeSlot != null ? timeSlot.trim() : "";
        this.numberOfSessions = numberOfSessions;
        this.totalCost = totalCost;
        this.bookingStatus = bookingStatus != null ? bookingStatus.toUpperCase() : "CONFIRMED";
        this.paymentStatus = paymentStatus != null ? paymentStatus.toUpperCase() : "PENDING";
        this.paymentMethod = paymentMethod != null ? paymentMethod.toUpperCase() : "CASH";
        this.paymentDate = paymentDate;
        this.amountPaid = amountPaid;
    }

    // --- Backward-compatible Constructor without timeSlot ---
    public Booking(String id, String memberId, String programId, String fullName, String contactNumber,
                   String membershipType, String program, String trainer, LocalDate startDate,
                   int numberOfSessions, double totalCost, String bookingStatus,
                   String paymentStatus, String paymentMethod, LocalDate paymentDate, double amountPaid) {
        this(id, memberId, programId, fullName, contactNumber, membershipType, program, trainer,
                startDate, "", numberOfSessions, totalCost, bookingStatus, paymentStatus, paymentMethod, paymentDate, amountPaid);
    }

    // --- Backward-compatible Constructor with String and MemberId ---
    public Booking(String id, String memberId, String fullName, String contactNumber,
                   String membershipType, String program, LocalDate startDate,
                   int numberOfSessions, double totalCost) {
        this(id, memberId, null, fullName, contactNumber, membershipType, program, null,
                startDate, numberOfSessions, totalCost, "CONFIRMED", "PENDING", "CASH", null, 0.0);
    }

    // --- Backward-compatible Constructor for existing code/retrieval without memberId ---
    public Booking(String id, String fullName, String contactNumber, String membershipType,
                   String program, LocalDate startDate, int numberOfSessions, double totalCost) {
        this(id, null, null, fullName, contactNumber, membershipType, program, null,
                startDate, numberOfSessions, totalCost, "CONFIRMED", "PENDING", "CASH", null, 0.0);
    }

    // --- Backward-compatible Constructor for new booking without memberId ---
    public Booking(String fullName, String contactNumber, String membershipType,
                   String program, LocalDate startDate, int numberOfSessions, double totalCost) {
        this(null, null, null, fullName, contactNumber, membershipType, program, null,
                startDate, numberOfSessions, totalCost, "CONFIRMED", "PENDING", "CASH", null, 0.0);
    }

    // --- GETTERS AND SETTERS ---

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getIdHex() {
        if (id == null) return "";
        String hex = id;
        return hex.length() > 8 ? hex.substring(hex.length() - 8).toUpperCase() : hex.toUpperCase();
    }

    public String getMemberId() {
        return memberId;
    }

    public void setMemberId(String memberId) {
        this.memberId = memberId;
    }

    public String getProgramId() {
        return programId;
    }

    public void setProgramId(String programId) {
        this.programId = programId;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getContactNumber() {
        return contactNumber;
    }

    public void setContactNumber(String contactNumber) {
        this.contactNumber = contactNumber;
    }

    public String getMembershipType() {
        return membershipType;
    }

    public void setMembershipType(String membershipType) {
        this.membershipType = membershipType;
    }

    public String getProgram() {
        return program;
    }

    public void setProgram(String program) {
        this.program = program;
    }

    public String getTrainer() {
        return trainer != null ? trainer : "";
    }

    public void setTrainer(String trainer) {
        this.trainer = trainer;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public void setStartDate(LocalDate startDate) {
        this.startDate = startDate;
    }

    public String getTimeSlot() {
        return timeSlot != null ? timeSlot : "";
    }

    public void setTimeSlot(String timeSlot) {
        this.timeSlot = timeSlot != null ? timeSlot.trim() : "";
    }

    public int getNumberOfSessions() {
        return numberOfSessions;
    }

    public void setNumberOfSessions(int numberOfSessions) {
        this.numberOfSessions = numberOfSessions;
    }

    public double getTotalCost() {
        return totalCost;
    }

    public void setTotalCost(double totalCost) {
        this.totalCost = totalCost;
    }

    public String getBookingStatus() {
        return bookingStatus != null ? bookingStatus.toUpperCase() : "CONFIRMED";
    }

    public void setBookingStatus(String bookingStatus) {
        this.bookingStatus = bookingStatus != null ? bookingStatus.toUpperCase() : "CONFIRMED";
    }

    public boolean isConfirmed() {
        return "CONFIRMED".equalsIgnoreCase(bookingStatus);
    }

    public boolean isCancelled() {
        return "CANCELLED".equalsIgnoreCase(bookingStatus);
    }

    public boolean isCompleted() {
        return "COMPLETED".equalsIgnoreCase(bookingStatus);
    }

    public String getPaymentStatus() {
        return paymentStatus != null ? paymentStatus.toUpperCase() : "PENDING";
    }

    public void setPaymentStatus(String paymentStatus) {
        this.paymentStatus = paymentStatus != null ? paymentStatus.toUpperCase() : "PENDING";
    }

    public boolean isPaid() {
        return "PAID".equalsIgnoreCase(paymentStatus);
    }

    public String getPaymentMethod() {
        return paymentMethod != null ? paymentMethod.toUpperCase() : "CASH";
    }

    public void setPaymentMethod(String paymentMethod) {
        this.paymentMethod = paymentMethod != null ? paymentMethod.toUpperCase() : "CASH";
    }

    public LocalDate getPaymentDate() {
        return paymentDate;
    }

    public void setPaymentDate(LocalDate paymentDate) {
        this.paymentDate = paymentDate;
    }

    public double getAmountPaid() {
        return amountPaid;
    }

    public void setAmountPaid(double amountPaid) {
        this.amountPaid = amountPaid;
    }
}
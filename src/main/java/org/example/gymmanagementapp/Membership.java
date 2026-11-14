package org.example.gymmanagementapp;

import java.time.LocalDate;

public class Membership {

    private String id;
    private String memberId;
    private String membershipType; // MONTHLY, QUARTERLY, ANNUAL
    private LocalDate startDate;
    private LocalDate endDate;
    private double price;
    private String status; // ACTIVE, EXPIRED, SUSPENDED

    public Membership() {
        this.status = "ACTIVE";
        this.startDate = LocalDate.now();
        this.membershipType = "MONTHLY";
        this.endDate = calculateEndDate(this.startDate, this.membershipType);
        this.price = getDefaultPrice(this.membershipType);
    }

    public Membership(String id, String memberId, String membershipType, LocalDate startDate, LocalDate endDate, double price, String status) {
        this.id = id;
        this.memberId = memberId;
        this.membershipType = membershipType != null ? membershipType.toUpperCase() : "MONTHLY";
        this.startDate = startDate != null ? startDate : LocalDate.now();
        this.endDate = endDate != null ? endDate : calculateEndDate(this.startDate, this.membershipType);
        this.price = price;
        this.status = status != null ? status.toUpperCase() : "ACTIVE";
    }

    public Membership(String memberId, String membershipType, LocalDate startDate, LocalDate endDate, double price, String status) {
        this(null, memberId, membershipType, startDate, endDate, price, status);
    }

    /**
     * Calculates the standard end date based on membership type.
     */
    public static LocalDate calculateEndDate(LocalDate start, String type) {
        if (start == null) start = LocalDate.now();
        if (type == null) type = "MONTHLY";

        return switch (type.toUpperCase()) {
            case "QUARTERLY" -> start.plusMonths(3);
            case "ANNUAL" -> start.plusYears(1);
            default -> start.plusMonths(1);
        };
    }

    /**
     * Standard default pricing based on membership tier.
     */
    public static double getDefaultPrice(String type) {
        if (type == null) return 5000.0;
        return switch (type.toUpperCase()) {
            case "QUARTERLY" -> 13500.0;
            case "ANNUAL" -> 48000.0;
            default -> 5000.0;
        };
    }

    /**
     * Determines whether the membership has passed its end date.
     */
    public boolean isExpired() {
        return endDate != null && LocalDate.now().isAfter(endDate);
    }

    /**
     * Returns dynamic status taking current date into account:
     * If SUSPENDED, remains SUSPENDED.
     * If past end date, returns EXPIRED.
     * Otherwise returns ACTIVE.
     */
    public String getCalculatedStatus() {
        if ("SUSPENDED".equalsIgnoreCase(status)) {
            return "SUSPENDED";
        }
        if (isExpired()) {
            return "EXPIRED";
        }
        return "ACTIVE";
    }

    // Getters and Setters
    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getMemberId() {
        return memberId;
    }

    public void setMemberId(String memberId) {
        this.memberId = memberId;
    }

    public String getMembershipType() {
        return membershipType;
    }

    public void setMembershipType(String membershipType) {
        this.membershipType = membershipType;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public void setStartDate(LocalDate startDate) {
        this.startDate = startDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public void setEndDate(LocalDate endDate) {
        this.endDate = endDate;
    }

    public double getPrice() {
        return price;
    }

    public void setPrice(double price) {
        this.price = price;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}

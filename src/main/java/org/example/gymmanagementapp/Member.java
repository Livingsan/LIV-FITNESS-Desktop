package org.example.gymmanagementapp;

import java.time.LocalDate;

public class Member {

    private String id;
    private String fullName;
    private String firstName;
    private String lastName;
    private String gender; // Male, Female, Other
    private int age;
    private LocalDate dob;
    private String contactNumber;
    private String email;
    private String address;
    private String username;
    private String loginId;
    private LocalDate joinDate;
    private String status; // ACTIVE, EXPIRED, SUSPENDED

    // Membership details embedded for quick reference and legacy compatibility
    private String membershipType; // MONTHLY, QUARTERLY, ANNUAL
    private LocalDate membershipStartDate;
    private LocalDate membershipEndDate;
    private double membershipPrice;
    private boolean active; // Legacy boolean compatibility

    public Member() {
        this.status = "ACTIVE";
        this.active = true;
        this.joinDate = LocalDate.now();
        this.gender = "Male";
        this.membershipType = "MONTHLY";
        this.membershipStartDate = LocalDate.now();
        this.membershipEndDate = Membership.calculateEndDate(this.membershipStartDate, this.membershipType);
        this.membershipPrice = Membership.getDefaultPrice(this.membershipType);
    }

    public Member(String firstName, String lastName, String email, String membershipType) {
        this();
        this.firstName = firstName;
        this.lastName = lastName;
        this.fullName = (firstName != null ? firstName : "") + (lastName != null && !lastName.isBlank() ? " " + lastName : "");
        this.email = email;
        this.membershipType = (membershipType != null && !membershipType.isBlank()) ? membershipType.toUpperCase() : "MONTHLY";
        this.membershipEndDate = Membership.calculateEndDate(this.membershipStartDate, this.membershipType);
        this.membershipPrice = Membership.getDefaultPrice(this.membershipType);
    }

    public Member(String firstName, String lastName, String email, String contactNumber, String address, String loginId) {
        this(firstName, lastName, email, "MONTHLY");
        this.contactNumber = contactNumber;
        this.address = address;
        this.loginId = loginId;
    }

    public Member(String id, String fullName, String gender, int age, String contactNumber, String email,
                  String address, String username, String loginId, LocalDate joinDate, String status,
                  String membershipType, LocalDate membershipStartDate, LocalDate membershipEndDate, double membershipPrice) {
        this.id = id;
        this.fullName = fullName;
        this.gender = gender != null ? gender : "Male";
        this.age = age;
        this.contactNumber = contactNumber;
        this.email = email;
        this.address = address;
        this.username = username;
        this.loginId = loginId;
        this.joinDate = joinDate != null ? joinDate : LocalDate.now();
        this.status = status != null ? status.toUpperCase() : "ACTIVE";
        this.membershipType = membershipType != null ? membershipType.toUpperCase() : "MONTHLY";
        this.membershipStartDate = membershipStartDate != null ? membershipStartDate : LocalDate.now();
        this.membershipEndDate = membershipEndDate != null ? membershipEndDate : Membership.calculateEndDate(this.membershipStartDate, this.membershipType);
        this.membershipPrice = membershipPrice;
        this.active = !"SUSPENDED".equalsIgnoreCase(this.status);
    }

    /**
     * Calculates the member's current status:
     * - If explicitly SUSPENDED, returns SUSPENDED.
     * - If membershipEndDate is in the past, returns EXPIRED.
     * - Otherwise returns ACTIVE.
     */
    public String getCalculatedStatus() {
        if ("SUSPENDED".equalsIgnoreCase(status)) {
            return "SUSPENDED";
        }
        if (membershipEndDate != null && LocalDate.now().isAfter(membershipEndDate)) {
            return "EXPIRED";
        }
        return (status != null && !status.isBlank()) ? status.toUpperCase() : "ACTIVE";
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

    public String getFullName() {
        if (fullName != null && !fullName.isBlank()) {
            return fullName;
        }
        String first = firstName != null ? firstName.trim() : "";
        String last = lastName != null ? lastName.trim() : "";
        String combined = (first + " " + last).trim();
        return combined.isEmpty() ? (username != null ? username : "Member") : combined;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getFirstName() {
        return firstName;
    }

    public void setFirstName(String firstName) {
        this.firstName = firstName;
    }

    public String getLastName() {
        return lastName;
    }

    public void setLastName(String lastName) {
        this.lastName = lastName;
    }

    public String getGender() {
        return gender != null ? gender : "Male";
    }

    public void setGender(String gender) {
        this.gender = gender;
    }

    public int getAge() {
        return age;
    }

    public void setAge(int age) {
        this.age = age;
    }

    public LocalDate getDob() {
        return dob;
    }

    public void setDob(LocalDate dob) {
        this.dob = dob;
    }

    public String getContactNumber() {
        return contactNumber;
    }

    public void setContactNumber(String contactNumber) {
        this.contactNumber = contactNumber;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getLoginId() {
        return loginId;
    }

    public void setLoginId(String loginId) {
        this.loginId = loginId;
    }

    public LocalDate getJoinDate() {
        return joinDate != null ? joinDate : LocalDate.now();
    }

    public void setJoinDate(LocalDate joinDate) {
        this.joinDate = joinDate;
    }

    public String getStatus() {
        return getCalculatedStatus();
    }

    public void setStatus(String status) {
        this.status = status;
        this.active = !"SUSPENDED".equalsIgnoreCase(status);
    }

    public String getMembershipType() {
        return membershipType != null ? membershipType : "MONTHLY";
    }

    public void setMembershipType(String membershipType) {
        this.membershipType = membershipType;
    }

    public LocalDate getMembershipStartDate() {
        return membershipStartDate;
    }

    public void setMembershipStartDate(LocalDate membershipStartDate) {
        this.membershipStartDate = membershipStartDate;
    }

    public LocalDate getMembershipEndDate() {
        return membershipEndDate;
    }

    public void setMembershipEndDate(LocalDate membershipEndDate) {
        this.membershipEndDate = membershipEndDate;
    }

    public double getMembershipPrice() {
        return membershipPrice;
    }

    public void setMembershipPrice(double membershipPrice) {
        this.membershipPrice = membershipPrice;
    }

    public boolean isActive() {
        return "ACTIVE".equalsIgnoreCase(getCalculatedStatus());
    }

    public void setActive(boolean active) {
        this.active = active;
        this.status = active ? "ACTIVE" : "SUSPENDED";
    }

    @Override
    public String toString() {
        return "Member [Name=" + getFullName() + ", Email=" + email + ", Status=" + getCalculatedStatus() + "]";
    }
}

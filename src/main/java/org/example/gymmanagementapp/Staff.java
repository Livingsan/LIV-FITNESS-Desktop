package org.example.gymmanagementapp;


public class Staff {

    private String id;
    private String name;
    private String gender; // Male, Female, Other
    private String position; // TRAINER, RECEPTION, CLEANER, NUTRITIONIST
    private double salary;
    private String contactNumber;
    private String email;

    public Staff() {
        this.gender = "Male";
        this.position = "TRAINER";
    }

    // Full Constructor
    public Staff(String id, String name, String gender, String position, double salary, String contactNumber, String email) {
        this.id = id;
        this.name = name;
        this.gender = gender != null ? gender : "Male";
        this.position = position != null ? position.toUpperCase() : "TRAINER";
        this.salary = salary;
        this.contactNumber = contactNumber;
        this.email = email;
    }

    // Constructor for new staff without ID
    public Staff(String name, String gender, String position, double salary, String contactNumber, String email) {
        this(null, name, gender, position, salary, contactNumber, email);
    }

    // Backward-compatible constructor
    public Staff(String id, String name, String position, double salary, String contactNumber) {
        this(id, name, "Male", position, salary, contactNumber, "");
    }

    // Backward-compatible constructor for new staff
    public Staff(String name, String position, double salary, String contactNumber) {
        this(null, name, "Male", position, salary, contactNumber, "");
    }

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

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getGender() {
        return gender != null ? gender : "Male";
    }

    public void setGender(String gender) {
        this.gender = gender;
    }

    public String getPosition() {
        return position != null ? position.toUpperCase() : "TRAINER";
    }

    public void setPosition(String position) {
        this.position = position != null ? position.toUpperCase() : "TRAINER";
    }

    public double getSalary() {
        return salary;
    }

    public void setSalary(double salary) {
        this.salary = salary;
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

    public boolean isTrainer() {
        return "TRAINER".equalsIgnoreCase(position);
    }

    @Override
    public String toString() {
        return name + " (" + getPosition() + ")";
    }
}
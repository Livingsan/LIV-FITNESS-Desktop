package org.example.gymmanagementapp;

import javafx.application.Application;

public class MainApp {
    // This is now the ONLY place with a main method in your entire project.
    public static void main(String[] args) {
        // This command correctly launches the JavaFX application class (GymApp)
        Application.launch(GymApp.class, args);
    }
}
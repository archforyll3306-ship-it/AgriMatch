package com.mycompany.agrimatch.controller;

import com.mycompany.agrimatch.AgriMatch;
import com.mycompany.agrimatch.db.AuthService;
import java.sql.SQLException;
import javafx.fxml.FXML;
import javafx.scene.control.ToggleButton; 
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

public class LoginController {

    @FXML private TextField usernameField;
    @FXML private PasswordField passwordField;
    @FXML private TextField passwordText;      // shows the same password as plain text
    @FXML private ToggleButton showPassword;
    @FXML private Label statusLabel;

    @FXML
    public void initialize() {
        statusLabel.visibleProperty().bind(statusLabel.textProperty().isNotEmpty());
        statusLabel.managedProperty().bind(statusLabel.visibleProperty());

        // the checkbox inside the field shows or hides the password
        PasswordReveal.install(passwordField, passwordText, showPassword);
    }   

    @FXML
    private void onSignup() {
        try {
            AgriMatch.showScreen("signup");
        } catch (Exception e) {
            setStatus("Could not open sign up: " + e.getMessage());
        }
    }

    @FXML
    private void onLogin() {
        try {
            AuthService.login(usernameField.getText(), passwordField.getText());
            passwordField.clear();                 // never keep the password around
            AgriMatch.showScreen("main");
        } catch (IllegalStateException e) {
            setStatus(e.getMessage());             // e.g. "Wrong username or password."
        } catch (SQLException e) {
            setStatus("Database error: " + e.getMessage());
        } catch (Exception e) {
            setStatus("Could not open the app: " + e.getMessage());
        }
    }

    private void setStatus(String message) {
        statusLabel.getStyleClass().setAll("label", "status-label", "status-error");
        statusLabel.setText(message);
    }
}
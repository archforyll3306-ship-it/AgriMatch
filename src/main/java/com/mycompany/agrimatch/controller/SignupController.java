package com.mycompany.agrimatch.controller;

import com.mycompany.agrimatch.AgriMatch;
import com.mycompany.agrimatch.db.AuthService;
import com.mycompany.agrimatch.db.Phone;
import com.mycompany.agrimatch.db.Repository;
import com.mycompany.agrimatch.db.SignupService;
import com.mycompany.agrimatch.model.Barangay;
import java.sql.SQLException;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.control.TextFormatter;
import javafx.util.StringConverter;

public class SignupController {

    @FXML private ComboBox<String> roleBox;
    @FXML private ComboBox<Barangay> barangayBox;
    @FXML private TextField nameField;
    @FXML private TextField contactField;
    @FXML private TextField usernameField;
    @FXML private PasswordField passwordField;
    @FXML private PasswordField confirmField;
    @FXML private TextField passwordText;      // plain-text twin of passwordField (for show/hide)
    @FXML private TextField confirmText;       // plain-text twin of confirmField
    @FXML private ToggleButton showPassword;
    @FXML private ToggleButton showConfirm;
    @FXML private Label contactError;          // red message right under the phone field
    @FXML private Label statusLabel;

    @FXML
    public void initialize() {
        roleBox.setItems(FXCollections.observableArrayList("Farmer", "Buyer"));   // staff roles are not offered
        barangayBox.setConverter(new StringConverter<Barangay>() {
            @Override public String toString(Barangay b) { return b == null ? "" : b.name(); }
            @Override public Barangay fromString(String s) { return null; }
        });
        statusLabel.visibleProperty().bind(statusLabel.textProperty().isNotEmpty());
        statusLabel.managedProperty().bind(statusLabel.visibleProperty());

        contactError.visibleProperty().bind(contactError.textProperty().isNotEmpty());
        contactError.managedProperty().bind(contactError.visibleProperty());

        // phone: only digits, + and separators can be typed; the message goes away when they start fixing it
        contactField.setTextFormatter(new TextFormatter<String>(change ->
                change.getControlNewText().matches("[0-9+\\- ]{0,16}") ? change : null));
        contactField.textProperty().addListener((obs, was, now) -> clearContactError());

        PasswordReveal.install(passwordField, passwordText, showPassword);
        PasswordReveal.install(confirmField, confirmText, showConfirm);

        try {
            barangayBox.setItems(FXCollections.observableArrayList(Repository.barangays()));
        } catch (SQLException e) {
            setStatus("Database error: " + e.getMessage());
        }
    }

    @FXML
    private void onSignup() {
        statusLabel.setText("");
        clearContactError();
        String roleLabel = roleBox.getValue();
        if (roleLabel == null) { setStatus("Choose whether you are a farmer or a buyer."); return; }
        if (!passwordField.getText().equals(confirmField.getText())) {
            setStatus("The two passwords do not match.");
            return;
        }
        Barangay b = barangayBox.getValue();
        try {
            Phone.normalize(contactField.getText());   // check the number first, so its message shows under the field
            SignupService.signUp(roleLabel.equals("Farmer") ? "FARMER" : "BUYER",
                    nameField.getText(), contactField.getText(), b == null ? -1 : b.id(),
                    usernameField.getText(), passwordField.getText());
            // account created: sign the new user in straight away
            AuthService.login(usernameField.getText(), passwordField.getText());
            passwordField.clear();
            confirmField.clear();
            AgriMatch.showScreen("main");
        } catch (Phone.PhoneException e) {
            setContactError(e.getMessage());        // bad format, or the number belongs to someone already
        } catch (IllegalStateException e) {
            setStatus(e.getMessage());              // e.g. "That username is already taken."
        } catch (SQLException e) {
            setStatus("Database error: " + e.getMessage());
        } catch (Exception e) {
            setStatus("Could not open the app: " + e.getMessage());
        }
    }

    @FXML
    private void onBack() {
        try {
            AgriMatch.showScreen("login");
        } catch (Exception e) {
            setStatus("Could not open the login screen: " + e.getMessage());
        }
    }

    private void setContactError(String message) {
        contactError.setText(message);
        if (!contactField.getStyleClass().contains("field-error")) contactField.getStyleClass().add("field-error");
    }

    private void clearContactError() {
        contactError.setText("");
        contactField.getStyleClass().remove("field-error");
    }

    private void setStatus(String message) {
        statusLabel.getStyleClass().setAll("label", "status-error");
        statusLabel.setText(message);
    }
}
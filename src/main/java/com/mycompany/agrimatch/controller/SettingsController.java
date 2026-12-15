package com.mycompany.agrimatch.controller;

import com.mycompany.agrimatch.db.ClearanceService;
import com.mycompany.agrimatch.model.ClearanceRuleRow;
import javafx.beans.property.SimpleStringProperty;
import javafx.scene.control.Button;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import com.mycompany.agrimatch.AgriMatch;
import com.mycompany.agrimatch.db.AccountService;
import com.mycompany.agrimatch.db.AuthService;
import com.mycompany.agrimatch.db.Phone;
import com.mycompany.agrimatch.db.Repository;
import com.mycompany.agrimatch.model.Barangay;
import java.sql.SQLException;
import java.util.Optional;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.control.TextFormatter;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;

/** Settings: edit my details, change my password, delete my account. Works only on the logged-in user. */
public class SettingsController {

    @FXML private VBox personFields;           // name, phone, barangay: farmers and buyers only
    @FXML private VBox deleteCard;             // not shown for staff accounts
    @FXML private TextField nameField;
    @FXML private TextField contactField;
    @FXML private TextField usernameField;
    @FXML private ComboBox<Barangay> barangayBox;
    @FXML private Label contactError;
    @FXML private Label detailsStatus;

    @FXML private PasswordField currentField;
    @FXML private PasswordField newField;
    @FXML private PasswordField confirmField;
    @FXML private TextField currentText;
    @FXML private TextField newText;
    @FXML private TextField confirmText;
    @FXML private ToggleButton showCurrent;
    @FXML private ToggleButton showNew;
    @FXML private ToggleButton showConfirm;
    @FXML private Label passwordStatus;
    @FXML private Label deleteStatus;
    @FXML private VBox clearanceCard;          // staff only
    @FXML private TextField ruleDaysField;
    @FXML private TextField ruleDiscountField;
    @FXML private Button deleteRuleButton;
    @FXML private TableView<ClearanceRuleRow> ruleTable;
    @FXML private TableColumn<ClearanceRuleRow, String> ruleDaysCol;
    @FXML private TableColumn<ClearanceRuleRow, String> ruleDiscountCol;
    @FXML private Label ruleStatus;

    @FXML
    public void initialize() {
        for (Label l : new Label[] { detailsStatus, passwordStatus, deleteStatus, contactError, ruleStatus}) {
            l.visibleProperty().bind(l.textProperty().isNotEmpty());
            l.managedProperty().bind(l.visibleProperty());
        }

        barangayBox.setConverter(new StringConverter<Barangay>() {
            @Override public String toString(Barangay b) { return b == null ? "" : b.name(); }
            @Override public Barangay fromString(String s) { return null; }
        });
        contactField.setTextFormatter(new TextFormatter<String>(change ->
                change.getControlNewText().matches("[0-9+\\- ]{0,16}") ? change : null));
        contactField.textProperty().addListener((obs, was, now) -> clearContactError());

        PasswordReveal.install(currentField, currentText, showCurrent);
        PasswordReveal.install(newField, newText, showNew);
        PasswordReveal.install(confirmField, confirmText, showConfirm);

        AuthService.User u = AuthService.current();
        boolean staff = u == null || u.isStaff();
        personFields.setVisible(!staff);
        personFields.setManaged(!staff);
        deleteCard.setVisible(!staff);              // staff accounts are not deleted from the app
        deleteCard.setManaged(!staff);

                clearanceCard.setVisible(staff);            // only the coordinator edits pricing rules
        clearanceCard.setManaged(staff);
        ruleDaysCol.setCellValueFactory(cd ->
                new SimpleStringProperty(String.valueOf(cd.getValue().maxDaysLeft())));
        ruleDiscountCol.setCellValueFactory(cd ->
                new SimpleStringProperty(String.format("%.2f%%", cd.getValue().discountPct())));
        deleteRuleButton.disableProperty().bind(
                ruleTable.getSelectionModel().selectedItemProperty().isNull());
        if (staff) loadRules(); 
        try {
            if (!staff) barangayBox.setItems(FXCollections.observableArrayList(Repository.barangays()));
            showProfile(AccountService.load());
        } catch (IllegalStateException e) {
            showMessage(detailsStatus, e.getMessage(), false);
        } catch (SQLException e) {
            showMessage(detailsStatus, "Database error: " + e.getMessage(), false);
        }
    }

    private void showProfile(AccountService.Profile p) {
        usernameField.setText(p.username());
        if (p.fullName() == null) return;           // staff: nothing more to show
        nameField.setText(p.fullName());
        contactField.setText(p.contact());
        barangayBox.getSelectionModel().clearSelection();
        for (Barangay b : barangayBox.getItems())
            if (p.barangayId() != null && b.id() == p.barangayId()) barangayBox.getSelectionModel().select(b);
    }

    // ---------------------------------------------------------------- details

    @FXML
    private void onSaveDetails() {
        detailsStatus.setText("");
        clearContactError();
        Barangay b = barangayBox.getValue();
        try {
            AccountService.updateProfile(nameField.getText(), contactField.getText(),
                    b == null ? -1 : b.id(), usernameField.getText());
            showProfile(AccountService.load());     // show the saved (cleaned-up) values
            MainController.refreshUserLabel();      // the sidebar shows the username
            showMessage(detailsStatus, "Your details were saved.", true);
        } catch (Phone.PhoneException e) {
            setContactError(e.getMessage());
        } catch (IllegalStateException e) {
            showMessage(detailsStatus, e.getMessage(), false);
        } catch (SQLException e) {
            showMessage(detailsStatus, "Database error: " + e.getMessage(), false);
        }
    }

    // ---------------------------------------------------------------- password

    @FXML
    private void onChangePassword() {
        passwordStatus.setText("");
        try {
            AccountService.changePassword(currentField.getText(), newField.getText(), confirmField.getText());
            currentField.clear();
            newField.clear();
            confirmField.clear();
            showMessage(passwordStatus, "Your password was changed.", true);
        } catch (IllegalStateException e) {
            showMessage(passwordStatus, e.getMessage(), false);
        } catch (SQLException e) {
            showMessage(passwordStatus, "Database error: " + e.getMessage(), false);
        }
    }

    // ---------------------------------------------------------------- delete

    @FXML
    private void onDelete() {
        deleteStatus.setText("");

        Label warning = new Label("This permanently deletes your account. Enter your password to confirm.");
        warning.setWrapText(true);
        warning.setMaxWidth(360);
        PasswordField password = new PasswordField();
        password.setPromptText("Your password");
        VBox box = new VBox(10, warning, password);

        ButtonType delete = new ButtonType("Delete account", ButtonBar.ButtonData.OK_DONE);
        Alert dialog = new Alert(Alert.AlertType.CONFIRMATION);
        dialog.setTitle("Delete account");
        dialog.setHeaderText("Delete your account?");
        dialog.getDialogPane().setContent(box);
        dialog.getButtonTypes().setAll(delete, ButtonType.CANCEL);

        Optional<ButtonType> answer = dialog.showAndWait();
        if (answer.isEmpty() || answer.get() != delete) return;

        try {
            AccountService.deleteAccount(password.getText());
            AgriMatch.showScreen("login");           // the account is gone: back to the login screen
        } catch (IllegalStateException e) {
            showMessage(deleteStatus, e.getMessage(), false);   // e.g. "Wrong password." or reservations in progress
        } catch (SQLException e) {
            showMessage(deleteStatus, "Database error: " + e.getMessage(), false);
        } catch (Exception e) {
            showMessage(deleteStatus, "Could not open the login screen: " + e.getMessage(), false);
        }
    }

        // ---------------------------------------------------------------- clearance rules

    private void loadRules() {
        try {
            ruleTable.setItems(FXCollections.observableArrayList(ClearanceService.list()));
        } catch (SQLException e) {
            showMessage(ruleStatus, "Database error: " + e.getMessage(), false);
        }
    }

    @FXML
    private void onAddRule() {
        ruleStatus.setText("");
        int days;
        double pct;
        try {
            days = Integer.parseInt(ruleDaysField.getText().trim());
            pct = Double.parseDouble(ruleDiscountField.getText().trim());
        } catch (NumberFormatException e) {
            showMessage(ruleStatus, "Enter whole days and a number for the discount.", false);
            return;
        }
        try {
            ClearanceService.add(days, pct);
            ruleDaysField.clear();
            ruleDiscountField.clear();
            loadRules();
            showMessage(ruleStatus, "Rule added.", true);
        } catch (IllegalStateException e) {
            showMessage(ruleStatus, e.getMessage(), false);
        } catch (SQLException e) {
            showMessage(ruleStatus, "Database error: " + e.getMessage(), false);
        }
    }

    @FXML
    private void onDeleteRule() {
        ClearanceRuleRow r = ruleTable.getSelectionModel().getSelectedItem();
        if (r == null) return;
        ruleStatus.setText("");
        try {
            ClearanceService.delete(r.id());
            loadRules();
            showMessage(ruleStatus, "Rule deleted.", true);
        } catch (IllegalStateException e) {
            showMessage(ruleStatus, e.getMessage(), false);
        } catch (SQLException e) {
            showMessage(ruleStatus, "Database error: " + e.getMessage(), false);
        }
    }
    // ---------------------------------------------------------------- helpers

    private void setContactError(String message) {
        contactError.setText(message);
        if (!contactField.getStyleClass().contains("field-error")) contactField.getStyleClass().add("field-error");
    }

    private void clearContactError() {
        contactError.setText("");
        contactField.getStyleClass().remove("field-error");
    }

    private static void showMessage(Label label, String message, boolean ok) {
        label.getStyleClass().setAll("label", ok ? "status-success" : "status-error");
        label.setText(message);
    }
}
package com.mycompany.agrimatch.controller;

import com.mycompany.agrimatch.db.Repository;
import com.mycompany.agrimatch.db.SaleService;
import com.mycompany.agrimatch.db.StockService;
import com.mycompany.agrimatch.model.ReservationRow;
import java.sql.SQLException;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import com.mycompany.agrimatch.db.AuthService;
import javafx.collections.ObservableList;
import javafx.scene.layout.GridPane;

public class ReservationsController {

    @FXML private Label statusLabel;
    @FXML private Button confirmButton, completeButton, cancelButton, spoilButton;
    @FXML private TextField searchField;
    @FXML private ComboBox<String> statusFilter;
    @FXML private Label countLabel;
    @FXML private TableView<ReservationRow> dataTable;
    @FXML private TableColumn<ReservationRow, String> idCol, buyerCol, farmerCol, cropCol, qtyCol, priceCol, distCol, statusCol;
    
    private final ObservableList<ReservationRow> data = FXCollections.observableArrayList();

    @FXML
    public void initialize() {
        idCol.setCellValueFactory(cd -> new SimpleStringProperty("#" + cd.getValue().id()));
        buyerCol.setCellValueFactory(cd -> new SimpleStringProperty(cd.getValue().buyer()));
        farmerCol.setCellValueFactory(cd -> new SimpleStringProperty(cd.getValue().farmer()));
        cropCol.setCellValueFactory(cd -> new SimpleStringProperty(cd.getValue().crop()));
        qtyCol.setCellValueFactory(cd -> new SimpleStringProperty(String.format("%.0f kg", cd.getValue().qty())));
        priceCol.setCellValueFactory(cd -> new SimpleStringProperty(String.format("P%.2f", cd.getValue().price())));
        distCol.setCellValueFactory(cd -> new SimpleStringProperty(cd.getValue().km() == null
                ? "?" : String.format("%.1f km", cd.getValue().km())));
        statusCol.setCellValueFactory(cd -> new SimpleStringProperty(cd.getValue().status()));
        
        // sort numbers as numbers (9 before 100), not as text
        idCol.setComparator(TableSearch.byNumber());
        qtyCol.setComparator(TableSearch.byNumber());
        priceCol.setComparator(TableSearch.byNumber());
        distCol.setComparator(TableSearch.byNumber());

        statusFilter.setItems(FXCollections.observableArrayList(
                TableSearch.ALL, "PENDING", "CONFIRMED", "COMPLETED", "CANCELLED"));
        statusFilter.setValue(TableSearch.ALL);
        TableSearch.install(dataTable, data, searchField,
                r -> r.buyer() + " " + r.farmer() + " " + r.crop() + " " + r.id() + " " + r.status(),
                statusFilter, ReservationRow::status, countLabel);

        // buttons only enabled when the selected reservation is in a state they apply to
        dataTable.getSelectionModel().selectedItemProperty().addListener((o, a, r) -> updateButtons(r));
        updateButtons(null);
        // only the coordinator confirms, completes, cancels or marks spoilage
        AuthService.User u = AuthService.current();
        boolean staff = u == null || u.isStaff();
        for (Button b : new Button[]{confirmButton, completeButton, cancelButton, spoilButton}) {
            b.setVisible(staff);
            b.setManaged(staff);
        }
        statusLabel.visibleProperty().bind(statusLabel.textProperty().isNotEmpty());
        statusLabel.managedProperty().bind(statusLabel.visibleProperty());
        loadData();
    }

    private void updateButtons(ReservationRow r) {
        String s = r == null ? "" : r.status();
        confirmButton.setDisable(!s.equals("PENDING"));
        completeButton.setDisable(!s.equals("CONFIRMED"));
        cancelButton.setDisable(!(s.equals("PENDING") || s.equals("CONFIRMED")));
    }

    private void loadData() {
        try {
            data.setAll(Repository.reservationRows());
            updateButtons(null);
        } catch (SQLException e) {
            setStatus("Database error: " + e.getMessage(), true);
        }
    }

    @FXML private void onRefresh() { loadData(); setStatus("", false); }

    @FXML
    private void onConfirm() {
        ReservationRow r = dataTable.getSelectionModel().getSelectedItem();
        if (r == null) return;
        run(() -> SaleService.confirm(r.id()), "Reservation #" + r.id() + " confirmed.");
    }

    @FXML
    private void onComplete() {
        ReservationRow r = dataTable.getSelectionModel().getSelectedItem();
        if (r == null) return;

        TextField kgField = new TextField(String.format("%.2f", r.qty()));
        TextField priceField = new TextField(String.format("%.2f", r.price()));
        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.addRow(0, new Label("Kg actually sold (max " + String.format("%.2f", r.qty()) + "):"), kgField);
        grid.addRow(1, new Label("Final price per kg:"), priceField);

        Dialog<ButtonType> d = new Dialog<>();
        d.setTitle("Complete sale");
        d.setHeaderText("Complete sale of " + r.crop() + " (reserved " + String.format("%.2f", r.qty()) + " kg)");
        d.getDialogPane().setContent(grid);
        d.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        if (d.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) return;

        final double kg, price;
        try {
            kg = Double.parseDouble(kgField.getText().trim());
            price = Double.parseDouble(priceField.getText().trim());
        } catch (NumberFormatException e) {
            setStatus("Kilograms and price must be numbers.", true);
            return;
        }
        run(() -> {
            int tx = SaleService.complete(r.id(), price, kg);
            setStatus(String.format("Sale recorded (transaction #%d, P%.2f for %.2f kg).", tx, price * kg, kg), false);
        }, null);
    }

    @FXML
    private void onCancel() {
        ReservationRow r = dataTable.getSelectionModel().getSelectedItem();
        if (r == null) return;
        Alert a = new Alert(Alert.AlertType.CONFIRMATION, "Cancel reservation #" + r.id() + "?",
                ButtonType.OK, ButtonType.CANCEL);
        a.setHeaderText("Cancel reservation");
        if (a.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) return;
        run(() -> StockService.cancel(r.id()), "Reservation #" + r.id() + " cancelled.");
    }

    @FXML
    private void onMarkSpoiled() {
        run(() -> {
            int n = StockService.markSpoiled();
            setStatus(n + " expired batch(es) marked as spoiled.", false);
        }, null);
    }

    private interface Action { void run() throws SQLException; }

    /** Runs a database action, reloads the table, and shows success or the error message. */
    private void run(Action action, String successMessage) {
        try {
            action.run();
            loadData();
            if (successMessage != null) setStatus(successMessage, false);
        } catch (IllegalStateException e) {
            setStatus(e.getMessage(), true);
        } catch (SQLException e) {
            setStatus("Database error: " + e.getMessage(), true);
        }
    }

    private void setStatus(String message, boolean error) {
        statusLabel.getStyleClass().setAll("label", "status-label");
        if (!message.isEmpty()) statusLabel.getStyleClass().add(error ? "status-error" : "status-success");
        statusLabel.setText(message);
    }
}
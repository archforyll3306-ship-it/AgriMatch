package com.mycompany.agrimatch.controller;

import com.mycompany.agrimatch.db.RequestService;
import com.mycompany.agrimatch.db.Repository;
import com.mycompany.agrimatch.model.Buyer;
import com.mycompany.agrimatch.model.Crop;
import com.mycompany.agrimatch.model.RequestRow;
import java.sql.SQLException;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.util.StringConverter;
import com.mycompany.agrimatch.db.AuthService;
import java.util.List;
import javafx.collections.ObservableList;
import javafx.beans.binding.Bindings;
import javafx.geometry.Insets;
import javafx.scene.layout.GridPane;

public class RequestsController {

    @FXML private ComboBox<Buyer> buyerBox;
    @FXML private ComboBox<Crop> cropBox;
    @FXML private TextField qtyField;
    @FXML private TextField maxPriceField;
    @FXML private Label statusLabel;
    @FXML private Button cancelButton;
    @FXML private Button editButton;
    @FXML private TextField searchField;
    @FXML private ComboBox<String> statusFilter;
    @FXML private Label countLabel;
    @FXML private TableView<RequestRow> dataTable;
    @FXML private TableColumn<RequestRow, String> idCol, buyerCol, cropCol, qtyCol, priceCol, reservedCol, statusCol;
    
    private final ObservableList<RequestRow> data = FXCollections.observableArrayList();

    @FXML
    public void initialize() {
        idCol.setCellValueFactory(cd -> new SimpleStringProperty("#" + cd.getValue().id()));
        buyerCol.setCellValueFactory(cd -> new SimpleStringProperty(cd.getValue().buyer()));
        cropCol.setCellValueFactory(cd -> new SimpleStringProperty(cd.getValue().crop()));
        qtyCol.setCellValueFactory(cd -> new SimpleStringProperty(String.format("%.0f kg", cd.getValue().qty())));
        priceCol.setCellValueFactory(cd -> new SimpleStringProperty(cd.getValue().maxPrice() == null
                ? "no limit" : String.format("P%.2f", cd.getValue().maxPrice())));
        reservedCol.setCellValueFactory(cd -> new SimpleStringProperty(String.format("%.0f kg", cd.getValue().reserved())));
        statusCol.setCellValueFactory(cd -> new SimpleStringProperty(cd.getValue().status()));
        
        // sort numbers as numbers (9 before 100), not as text
        idCol.setComparator(TableSearch.byNumber());
        qtyCol.setComparator(TableSearch.byNumber());
        priceCol.setComparator(TableSearch.byNumber());
        reservedCol.setComparator(TableSearch.byNumber());

        statusFilter.setItems(FXCollections.observableArrayList(
                TableSearch.ALL, "OPEN", "PARTIALLY_FULFILLED", "FULFILLED", "CANCELLED"));
        statusFilter.setValue(TableSearch.ALL);
        TableSearch.install(dataTable, data, searchField,
                r -> r.buyer() + " " + r.crop() + " " + r.id() + " " + r.status(),
                statusFilter, RequestRow::status, countLabel);

        buyerBox.setConverter(new StringConverter<Buyer>() {
            @Override public String toString(Buyer b) { return b == null ? "" : b.name(); }
            @Override public Buyer fromString(String s) { return null; }
        });
        cropBox.setConverter(new StringConverter<Crop>() {
            @Override public String toString(Crop c) { return c == null ? "" : c.name(); }
            @Override public Crop fromString(String s) { return null; }
        });
        cancelButton.disableProperty().bind(dataTable.getSelectionModel().selectedItemProperty().isNull());
                // only requests that are still open can be edited
        editButton.disableProperty().bind(Bindings.createBooleanBinding(() -> {
            RequestRow r = dataTable.getSelectionModel().getSelectedItem();
            return r == null || !(r.status().equals("OPEN") || r.status().equals("PARTIALLY_FULFILLED"));
        }, dataTable.getSelectionModel().selectedItemProperty()));
        statusLabel.visibleProperty().bind(statusLabel.textProperty().isNotEmpty());
        statusLabel.managedProperty().bind(statusLabel.visibleProperty());
        loadData();
    }

    private void loadData() {
        try {
            List<Buyer> buyers = Repository.buyers();
            AuthService.User u = AuthService.current();
            boolean isBuyer = u != null && u.isBuyer();
            if (isBuyer) buyers = buyers.stream().filter(b -> b.id() == u.buyerId()).toList();
            buyerBox.setItems(FXCollections.observableArrayList(buyers));
            if (isBuyer) {                                    // a buyer can only request for themselves
                buyerBox.getSelectionModel().selectFirst();
                buyerBox.setDisable(true);
            }
            cropBox.setItems(FXCollections.observableArrayList(Repository.crops()));
            data.setAll(Repository.requestRows());
        } catch (SQLException e) {
            setStatus("Database error: " + e.getMessage(), true);
        }
    }

    @FXML private void onRefresh() { loadData(); setStatus("", false); }

    @FXML
    private void onClear() {
        if (!buyerBox.isDisabled()) buyerBox.getSelectionModel().clearSelection();
        cropBox.getSelectionModel().clearSelection();
        qtyField.clear();
        maxPriceField.clear();
        setStatus("", false);
    }

    @FXML
    private void onAdd() {
        Buyer b = buyerBox.getValue();
        Crop c = cropBox.getValue();
        if (b == null || c == null) { setStatus("Choose a buyer and a crop.", true); return; }
        double qty;
        Double max = null;
        try {
            qty = Double.parseDouble(qtyField.getText().trim());
            String m = maxPriceField.getText().trim();
            if (!m.isEmpty()) max = Double.parseDouble(m);
        } catch (NumberFormatException e) {
            setStatus("Quantity and max price must be numbers.", true);
            return;
        }
        try {
            int id = RequestService.addRequest(b.id(), c.id(), qty, max);
            onClear();
            loadData();
            setStatus("Request #" + id + " added.", false);
        } catch (IllegalStateException e) {
            setStatus(e.getMessage(), true);
        } catch (SQLException e) {
            setStatus("Database error: " + e.getMessage(), true);
        }
    }

    @FXML
    private void onCancel() {
        RequestRow r = dataTable.getSelectionModel().getSelectedItem();
        if (r == null) return;
        Alert a = new Alert(Alert.AlertType.CONFIRMATION, "Cancel request #" + r.id() + "?",
                ButtonType.OK, ButtonType.CANCEL);
        a.setHeaderText("Cancel request");
        if (a.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) return;
        try {
            RequestService.cancelRequest(r.id());
            loadData();
            setStatus("Request #" + r.id() + " cancelled.", false);
        } catch (IllegalStateException e) {
            setStatus(e.getMessage(), true);
        } catch (SQLException e) {
            setStatus("Database error: " + e.getMessage(), true);
        }
    }

    /** Opens a small form for the selected request: quantity and max price (empty = no limit). */
    @FXML
    private void onEdit() {
        RequestRow r = dataTable.getSelectionModel().getSelectedItem();
        if (r == null) return;

        TextField qty = new TextField(plain(r.qty()));
        TextField max = new TextField(r.maxPrice() == null ? "" : String.format("%.2f", r.maxPrice()));
        max.setPromptText("empty = no limit");

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(14));
        grid.addRow(0, new Label("Quantity wanted (kg)"), qty);
        grid.addRow(1, new Label("Max price per kg"), max);

        Dialog<ButtonType> d = new Dialog<>();
        d.setTitle("Edit request");
        d.setHeaderText("Request #" + r.id() + ": " + r.crop() + " for " + r.buyer());
        d.getDialogPane().setContent(grid);
        d.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        if (d.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) return;

        double q;
        Double m = null;
        try {
            q = Double.parseDouble(qty.getText().trim());
            String text = max.getText().trim();
            if (!text.isEmpty()) m = Double.parseDouble(text);
        } catch (NumberFormatException e) {
            setStatus("Quantity and max price must be numbers.", true);
            return;
        }
        try {
            RequestService.updateRequest(r.id(), q, m);
            loadData();
            setStatus("Request #" + r.id() + " updated.", false);
        } catch (IllegalStateException e) {
            setStatus(e.getMessage(), true);
        } catch (SQLException e) {
            setStatus("Database error: " + e.getMessage(), true);
        }
    }

    /** 100.0 shows as "100", 12.5 as "12.5". */
    private static String plain(double v) {
        return v == Math.rint(v) ? String.valueOf((long) v) : String.valueOf(v);
    }
    
    private void setStatus(String message, boolean error) {
        statusLabel.getStyleClass().setAll("label", "status-label");
        if (!message.isEmpty()) statusLabel.getStyleClass().add(error ? "status-error" : "status-success");
        statusLabel.setText(message);
    }
}
package com.mycompany.agrimatch.controller;

import com.mycompany.agrimatch.db.BatchService;
import com.mycompany.agrimatch.db.Repository;
import com.mycompany.agrimatch.model.BatchRow;
import com.mycompany.agrimatch.model.Crop;
import com.mycompany.agrimatch.model.Farmer;
import java.sql.SQLException;
import java.time.LocalDate;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.util.StringConverter;
import com.mycompany.agrimatch.db.AuthService;
import java.util.List;
import com.mycompany.agrimatch.db.CropService;
import javafx.collections.ObservableList;
import javafx.beans.binding.Bindings;
import javafx.geometry.Insets;
import javafx.scene.layout.GridPane;

public class BatchesController {

    @FXML private ComboBox<Farmer> farmerBox;
    @FXML private ComboBox<Crop> cropBox;
    @FXML private TextField qtyField;
    @FXML private TextField priceField;
    @FXML private TextField newCropField;
    @FXML private TextField newShelfField;
    @FXML private DatePicker harvestPicker;
    @FXML private Label statusLabel;
    @FXML private Button editButton, deleteButton;
    @FXML private TextField searchField;
    @FXML private ComboBox<String> statusFilter;
    @FXML private Label countLabel;
    @FXML private TableView<BatchRow> dataTable;
    @FXML private TableColumn<BatchRow, String> idCol, farmerCol, cropCol, qtyCol, priceCol, harvestCol, statusCol;
    
    private final ObservableList<BatchRow> data = FXCollections.observableArrayList();
    
    @FXML
    public void initialize() {
        idCol.setCellValueFactory(cd -> new SimpleStringProperty("#" + cd.getValue().id()));
        farmerCol.setCellValueFactory(cd -> new SimpleStringProperty(cd.getValue().farmer()));
        cropCol.setCellValueFactory(cd -> new SimpleStringProperty(cd.getValue().crop()));
        qtyCol.setCellValueFactory(cd -> new SimpleStringProperty(String.format("%.0f kg", cd.getValue().qty())));
        priceCol.setCellValueFactory(cd -> new SimpleStringProperty(String.format("P%.2f", cd.getValue().price())));
        harvestCol.setCellValueFactory(cd -> new SimpleStringProperty(cd.getValue().harvest().toString()));
        statusCol.setCellValueFactory(cd -> new SimpleStringProperty(cd.getValue().status()));
        
        // sort numbers as numbers (9 before 100), not as text
        idCol.setComparator(TableSearch.byNumber());
        qtyCol.setComparator(TableSearch.byNumber());
        priceCol.setComparator(TableSearch.byNumber());

        statusFilter.setItems(FXCollections.observableArrayList(
                TableSearch.ALL, "HARVESTED", "LISTED", "RESERVED", "IN_TRANSIT", "SOLD", "SPOILED"));
        statusFilter.setValue(TableSearch.ALL);
        TableSearch.install(dataTable, data, searchField,
                r -> r.farmer() + " " + r.crop() + " " + r.id() + " " + r.status() + " " + r.harvest(),
                statusFilter, BatchRow::status, countLabel);
        
            // Edit only for batches that are still on the market; Delete needs any selection (the service checks the rest)
        editButton.disableProperty().bind(Bindings.createBooleanBinding(() -> {
            BatchRow r = dataTable.getSelectionModel().getSelectedItem();
            return r == null || !(r.status().equals("LISTED") || r.status().equals("RESERVED"));
        }, dataTable.getSelectionModel().selectedItemProperty()));
        deleteButton.disableProperty().bind(dataTable.getSelectionModel().selectedItemProperty().isNull());

        farmerBox.setConverter(new StringConverter<Farmer>() {
            @Override public String toString(Farmer f) { return f == null ? "" : f.name(); }
            @Override public Farmer fromString(String s) { return null; }
        });
        cropBox.setConverter(new StringConverter<Crop>() {
            @Override public String toString(Crop c) {
                return c == null ? "" : c.name() + " (" + c.shelfLifeDays() + " days)";   // shows the shelf-life estimate
            }
            @Override public Crop fromString(String s) { return null; }
        });
        harvestPicker.setValue(LocalDate.now());
        statusLabel.visibleProperty().bind(statusLabel.textProperty().isNotEmpty());
        statusLabel.managedProperty().bind(statusLabel.visibleProperty());
        loadData();
    }

    private void loadData() {
        try {
            List<Farmer> farmers = Repository.farmers();
            AuthService.User u = AuthService.current();
            boolean isFarmer = u != null && u.isFarmer();
            if (isFarmer) farmers = farmers.stream().filter(f -> f.id() == u.farmerId()).toList();
            farmerBox.setItems(FXCollections.observableArrayList(farmers));
            if (isFarmer) {                                   // a farmer can only list their own batches
                farmerBox.getSelectionModel().selectFirst();
                farmerBox.setDisable(true);
            }
            cropBox.setItems(FXCollections.observableArrayList(Repository.crops()));
            data.setAll(Repository.batchRows());
        } catch (SQLException e) {
            setStatus("Database error: " + e.getMessage(), true);
        }
    }
    
        /** Adds a new crop with its shelf-life estimate, then selects it in the crop list. */
    @FXML
    private void onAddCrop() {
        int days;
        try {
            days = Integer.parseInt(newShelfField.getText().trim());
        } catch (NumberFormatException e) {
            setStatus("Shelf life must be a whole number of days.", true);
            return;
        }
        try {
            int id = CropService.addCrop(newCropField.getText(), days);
            newCropField.clear();
            newShelfField.clear();
            loadData();
            for (Crop c : cropBox.getItems()) if (c.id() == id) cropBox.setValue(c);
            setStatus("Crop added and selected in the list above.", false);
        } catch (IllegalStateException e) {
            setStatus(e.getMessage(), true);
        } catch (SQLException e) {
            setStatus("Database error: " + e.getMessage(), true);
        }
    }
    
    @FXML private void onRefresh() { loadData(); setStatus("", false); }

    @FXML
    private void onClear() {
        if (!farmerBox.isDisabled()) farmerBox.getSelectionModel().clearSelection();
        cropBox.getSelectionModel().clearSelection();
        qtyField.clear();
        priceField.clear();
        harvestPicker.setValue(LocalDate.now());
        setStatus("", false);
    }

    @FXML
    private void onAdd() {
        Farmer f = farmerBox.getValue();
        Crop c = cropBox.getValue();
        if (f == null || c == null) { setStatus("Choose a farmer and a crop.", true); return; }
        double qty, price;
        try {
            qty = Double.parseDouble(qtyField.getText().trim());
            price = Double.parseDouble(priceField.getText().trim());
        } catch (NumberFormatException e) {
            setStatus("Quantity and price must be numbers.", true);
            return;
        }
        try {
            int id = BatchService.addBatch(f.id(), c.id(), qty, price, harvestPicker.getValue());
            onClear();
            loadData();
            setStatus("Batch #" + id + " listed.", false);
        } catch (IllegalStateException e) {
            setStatus(e.getMessage(), true);
        } catch (SQLException e) {
            setStatus("Database error: " + e.getMessage(), true);
        }
    }

    /** Opens a small form for the selected batch: quantity, price and harvest date. */
    @FXML
    private void onEdit() {
        BatchRow r = dataTable.getSelectionModel().getSelectedItem();
        if (r == null) return;

        TextField qty = new TextField(plain(r.qty()));
        TextField price = new TextField(String.format("%.2f", r.price()));
        DatePicker harvest = new DatePicker(r.harvest());

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(14));
        grid.addRow(0, new Label("Quantity (kg)"), qty);
        grid.addRow(1, new Label("Price per kg"), price);
        grid.addRow(2, new Label("Harvest date"), harvest);

        Dialog<ButtonType> d = new Dialog<>();
        d.setTitle("Edit batch");
        d.setHeaderText("Batch #" + r.id() + ": " + r.crop() + " from " + r.farmer());
        d.getDialogPane().setContent(grid);
        d.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        if (d.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) return;

        double q, p;
        try {
            q = Double.parseDouble(qty.getText().trim());
            p = Double.parseDouble(price.getText().trim());
        } catch (NumberFormatException e) {
            setStatus("Quantity and price must be numbers.", true);
            return;
        }
        try {
            BatchService.updateBatch(r.id(), q, p, harvest.getValue());
            loadData();
            setStatus("Batch #" + r.id() + " updated.", false);
        } catch (IllegalStateException e) {
            setStatus(e.getMessage(), true);
        } catch (SQLException e) {
            setStatus("Database error: " + e.getMessage(), true);
        }
    }

    /** Deletes the selected batch if it never had a reservation. */
    @FXML
    private void onDelete() {
        BatchRow r = dataTable.getSelectionModel().getSelectedItem();
        if (r == null) return;
        Alert a = new Alert(Alert.AlertType.CONFIRMATION,
                "Delete batch #" + r.id() + " (" + r.crop() + ")? This cannot be undone.",
                ButtonType.OK, ButtonType.CANCEL);
        a.setHeaderText("Delete batch");
        if (a.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) return;
        try {
            BatchService.deleteBatch(r.id());
            loadData();
            setStatus("Batch #" + r.id() + " deleted.", false);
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
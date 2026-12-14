package com.mycompany.agrimatch.controller;

import com.mycompany.agrimatch.matching.ShelfLifeQueue;
import com.mycompany.agrimatch.db.Repository;
import com.mycompany.agrimatch.model.AvailableBatch;
import com.mycompany.agrimatch.model.Farmer;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import com.mycompany.agrimatch.model.BatchRow;
import java.util.LinkedHashMap;
import javafx.geometry.Pos;
import javafx.scene.chart.PieChart;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;

public class DashboardController {

    @FXML private Label farmersCount;
    @FXML private Label buyersCount;
    @FXML private Label batchesCount;
    @FXML private Label requestsCount;
    @FXML private Label statusLabel;

    @FXML private PieChart statusChart;
    @FXML private VBox legendBox;
    @FXML private Label chartCaption, chartEmpty;

    // the order batches are listed in the legend, and the colour of each status
    private static final Map<String, String> STATUS_COLOR = new LinkedHashMap<>();
    static {
        STATUS_COLOR.put("LISTED",     "#3a8556");
        STATUS_COLOR.put("RESERVED",   "#e0a526");
        STATUS_COLOR.put("IN_TRANSIT", "#3b82c4");
        STATUS_COLOR.put("SOLD",       "#285038");
        STATUS_COLOR.put("SPOILED",    "#c0392b");
        STATUS_COLOR.put("HARVESTED",  "#9aa5a0");
    }
    
    @FXML private TableView<AvailableBatch> expiringTable;
    @FXML private TableColumn<AvailableBatch, String> cropCol;
    @FXML private TableColumn<AvailableBatch, String> farmerCol;
    @FXML private TableColumn<AvailableBatch, String> qtyCol;
    @FXML private TableColumn<AvailableBatch, String> priceCol;
    @FXML private TableColumn<AvailableBatch, String> expiryCol;
    @FXML private TableColumn<AvailableBatch, Integer> daysCol;

    private final Map<Integer, String> farmerNames = new HashMap<>();

    /** JavaFX calls this automatically after the screen is loaded. */
    @FXML
    public void initialize() {
        cropCol.setCellValueFactory(cd -> new SimpleStringProperty(cd.getValue().cropName()));
        farmerCol.setCellValueFactory(cd -> new SimpleStringProperty(
                farmerNames.getOrDefault(cd.getValue().farmerId(), "?")));
        qtyCol.setCellValueFactory(cd -> new SimpleStringProperty(
                String.format("%.0f kg", cd.getValue().remainingQty())));
        priceCol.setCellValueFactory(cd -> new SimpleStringProperty(
                String.format("P%.2f", cd.getValue().pricePerKg())));
        expiryCol.setCellValueFactory(cd -> new SimpleStringProperty(
                cd.getValue().expiryDate().toString()));

        // "Time left" shown as a colored badge: red <= 2 days, amber <= 5, green otherwise
        daysCol.setCellValueFactory(cd -> new SimpleObjectProperty<>(cd.getValue().daysLeft()));
        daysCol.setCellFactory(col -> new TableCell<>() {
            @Override protected void updateItem(Integer days, boolean empty) {
                super.updateItem(days, empty);
                if (empty || days == null) { setGraphic(null); setText(null); return; }
                Label badge = new Label(days == 0 ? "Today" : days + (days == 1 ? " day" : " days"));
                badge.getStyleClass().addAll("badge",
                        days <= 2 ? "badge-danger" : days <= 5 ? "badge-warning" : "badge-ok");
                setGraphic(badge);
                setText(null);
            }
        });
        statusChart.setAnimated(false);
        loadData();
    }

        /**
     * Pie of batches by status. batchRows() already limits it to the logged-in role (a farmer sees their own,
     * staff see all, a buyer has no batches), so the chart never shows more than the Batches screen would.
     */
    private void loadChart() throws SQLException {
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (String status : STATUS_COLOR.keySet()) counts.put(status, 0);
        for (BatchRow b : Repository.batchRows()) counts.merge(b.status(), 1, Integer::sum);
        int total = counts.values().stream().mapToInt(Integer::intValue).sum();

        statusChart.getData().clear();
        legendBox.getChildren().clear();
        statusChart.setVisible(total > 0);
        chartEmpty.setVisible(total == 0);
        chartCaption.setText(total == 1 ? "1 batch" : total + " batches");

        for (Map.Entry<String, Integer> e : counts.entrySet()) {
            if (e.getValue() == 0) continue;                       // no slice, no legend line
            String color = STATUS_COLOR.get(e.getKey());
            String name = nice(e.getKey());

            PieChart.Data slice = new PieChart.Data(name, e.getValue());
            slice.nodeProperty().addListener((obs, old, node) -> {
                if (node != null) node.setStyle("-fx-pie-color: " + color + ";");
            });
            statusChart.getData().add(slice);
            if (slice.getNode() != null) slice.getNode().setStyle("-fx-pie-color: " + color + ";");

            Label line = new Label(name + "  " + e.getValue());
            HBox row = new HBox(8, new Circle(5, Color.web(color)), line);
            row.setAlignment(Pos.CENTER_LEFT);
            legendBox.getChildren().add(row);
        }
    }

    /** IN_TRANSIT becomes "In transit". */
    private static String nice(String status) {
        return status.charAt(0) + status.substring(1).toLowerCase().replace('_', ' ');
    }
    
    @FXML
    private void onRefresh() {
        loadData();
    }

    private void loadData() {
        try {
            List<Farmer> farmers = Repository.farmers();
            farmerNames.clear();
            for (Farmer f : farmers) farmerNames.put(f.id(), f.name());

            List<AvailableBatch> batches = Repository.availableBatches();   

            farmersCount.setText(String.valueOf(farmers.size()));
            buyersCount.setText(String.valueOf(Repository.buyers().size()));
            batchesCount.setText(String.valueOf(batches.size()));
            requestsCount.setText(String.valueOf(Repository.openRequests().size()));

            expiringTable.setItems(FXCollections.observableArrayList(
            ShelfLifeQueue.mostUrgent(batches, 10)));

            loadChart();
            statusLabel.getStyleClass().setAll("label", "status-label", "status-success");
            statusLabel.setText("Connected to database.");
        } catch (SQLException e) {
            statusLabel.getStyleClass().setAll("label", "status-label", "status-error");
            statusLabel.setText("Database error: " + e.getMessage());
        }
    }
}

package com.mycompany.agrimatch.controller;

import com.mycompany.agrimatch.db.ReportService;
import com.mycompany.agrimatch.model.ReportSummary;
import com.mycompany.agrimatch.model.SaleRow;
import com.mycompany.agrimatch.model.SpoiledRow;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.format.DateTimeFormatter;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;

public class ReportsController {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    @FXML private Label salesCount, kgSold, revenue, fulfillment;
    @FXML private Label spoiledCount, kgLost, valueLost, avgDistance;
    @FXML private Label statusLabel;

    @FXML private TableView<SaleRow> salesTable;
    @FXML private TableColumn<SaleRow, String> saleIdCol, saleDateCol, saleBuyerCol, saleFarmerCol,
            saleCropCol, saleQtyCol, salePriceCol, saleTotalCol;

    @FXML private TableView<SpoiledRow> lossTable;
    @FXML private TableColumn<SpoiledRow, String> lossIdCol, lossFarmerCol, lossCropCol, lossQtyCol,
            lossSoldCol, lossLostCol, lossValueCol, lossExpiryCol;

    @FXML
    public void initialize() {
        saleIdCol.setCellValueFactory(cd -> text("#" + cd.getValue().id()));
        saleDateCol.setCellValueFactory(cd -> text(cd.getValue().date().format(DATE)));
        saleBuyerCol.setCellValueFactory(cd -> text(cd.getValue().buyer()));
        saleFarmerCol.setCellValueFactory(cd -> text(cd.getValue().farmer()));
        saleCropCol.setCellValueFactory(cd -> text(cd.getValue().crop()));
        saleQtyCol.setCellValueFactory(cd -> text(kg(cd.getValue().qty())));
        salePriceCol.setCellValueFactory(cd -> text(peso(cd.getValue().price())));
        saleTotalCol.setCellValueFactory(cd -> text(peso(cd.getValue().total())));

        lossIdCol.setCellValueFactory(cd -> text("#" + cd.getValue().batchId()));
        lossFarmerCol.setCellValueFactory(cd -> text(cd.getValue().farmer()));
        lossCropCol.setCellValueFactory(cd -> text(cd.getValue().crop()));
        lossQtyCol.setCellValueFactory(cd -> text(kg(cd.getValue().quantity())));
        lossSoldCol.setCellValueFactory(cd -> text(kg(cd.getValue().soldQty())));
        lossLostCol.setCellValueFactory(cd -> text(kg(cd.getValue().lostQty())));
        lossValueCol.setCellValueFactory(cd -> text(peso(cd.getValue().lostValue())));
        lossExpiryCol.setCellValueFactory(cd -> text(cd.getValue().expiry().toString()));

        statusLabel.visibleProperty().bind(statusLabel.textProperty().isNotEmpty());
        statusLabel.managedProperty().bind(statusLabel.visibleProperty());
        loadData();
    }

    @FXML private void onRefresh() { loadData(); }

    /** The three backend calls already return only what the logged-in role may see. */
    private void loadData() {
        try {
            ReportSummary s = ReportService.summary();
            salesCount.setText(String.valueOf(s.salesCount()));
            kgSold.setText(kg(s.kgSold()));
            revenue.setText(peso(s.revenue()));
            spoiledCount.setText(String.valueOf(s.spoiledBatches()));
            kgLost.setText(kg(s.kgLost()));
            valueLost.setText(peso(s.valueLost()));
            fulfillment.setText(String.format("%.0f%%  (%d of %d)", s.fulfillmentRate() * 100,
                    s.requestsFulfilled(), s.requestsTotal()));
            avgDistance.setText(s.avgDistanceKm() == null ? "n/a" : String.format("%.1f km", s.avgDistanceKm()));

            salesTable.setItems(FXCollections.observableArrayList(ReportService.sales()));
            lossTable.setItems(FXCollections.observableArrayList(ReportService.spoiledBatches()));
            setStatus("", false);
        } catch (SQLException e) {
            setStatus("Database error: " + e.getMessage(), true);
        }
    }

    private static SimpleStringProperty text(String s) { return new SimpleStringProperty(s); }
    private static String kg(BigDecimal v)   { return String.format("%,.2f kg", v); }
    private static String peso(BigDecimal v) { return String.format("P%,.2f", v); }

    private void setStatus(String message, boolean error) {
        statusLabel.getStyleClass().setAll("label", "status-label");
        if (!message.isEmpty()) statusLabel.getStyleClass().add(error ? "status-error" : "status-success");
        statusLabel.setText(message);
    }
}
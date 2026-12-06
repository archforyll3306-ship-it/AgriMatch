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
import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import javafx.stage.FileChooser;
import com.mycompany.agrimatch.db.AuthService;
import javafx.scene.Node;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

public class ReportsController {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
     
    /** Which version of the page to show: "FARMER", "BUYER" or "ALL". MainController sets it before loading;
     *  farmer and buyer accounts always get their own version. */
    static String view = "ALL";

    @FXML private Label salesCount, kgSold, revenue, fulfillment;
    @FXML private Label spoiledCount, kgLost, valueLost, avgDistance;
    @FXML private Label statusLabel;

    // what the tables currently show, kept so the Export buttons save exactly that
    private List<SaleRow> sales = List.of();
    private List<SpoiledRow> losses = List.of();
    private static File lastFolder;
    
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
        applyView();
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

            sales = ReportService.sales();
            losses = ReportService.spoiledBatches();
            salesTable.setItems(FXCollections.observableArrayList(sales));
            lossTable.setItems(FXCollections.observableArrayList(losses));
            setStatus("", false);
        } catch (SQLException e) {
            setStatus("Database error: " + e.getMessage(), true);
        }
    }
    
    // ---------------------------------------------------------------- export to CSV

    /** Saves the sales table as a CSV file (the backend already limited it to what this role may see). */
    @FXML
    private void onExportSales() {
        if (sales.isEmpty()) { setStatus("There are no sales to export yet.", true); return; }
        Path file = chooseFile("sales");
        if (file == null) return;

        List<Object[]> rows = new ArrayList<>();
        for (SaleRow r : sales)
            rows.add(new Object[]{r.id(), r.date(), r.buyer(), r.farmer(), r.crop(), r.qty(), r.price(), r.total()});
        export(file, new String[]{"Sale ID", "Date", "Buyer", "Farmer", "Crop", "Qty (kg)",
                                  "Price per kg (PHP)", "Total (PHP)"}, rows);
    }

    /** Saves the spoiled-batches table as a CSV file. */
    @FXML
    private void onExportLosses() {
        if (losses.isEmpty()) { setStatus("There are no spoiled batches to export.", true); return; }
        Path file = chooseFile("losses");
        if (file == null) return;

        List<Object[]> rows = new ArrayList<>();
        for (SpoiledRow r : losses)
            rows.add(new Object[]{r.batchId(), r.farmer(), r.crop(), r.quantity(), r.soldQty(), r.lostQty(),
                                  r.pricePerKg(), r.lostValue(), r.expiry()});
        export(file, new String[]{"Batch ID", "Farmer", "Crop", "Harvested (kg)", "Sold (kg)", "Lost (kg)",
                                  "Price per kg (PHP)", "Value lost (PHP)", "Expired on"}, rows);
    }

    /** Asks where to save, suggesting e.g. sales-2026-12-02.csv. Returns null if the person cancels. */
    private Path chooseFile(String name) {
        FileChooser fc = new FileChooser();
        fc.setTitle("Save " + name + " as CSV");
        fc.setInitialFileName(name + "-" + LocalDate.now() + ".csv");
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV files (*.csv)", "*.csv"));
        if (lastFolder != null && lastFolder.isDirectory()) fc.setInitialDirectory(lastFolder);

        File chosen = fc.showSaveDialog(salesTable.getScene().getWindow());
        if (chosen == null) return null;
        lastFolder = chosen.getParentFile();
        return chosen.toPath();
    }

    private void export(Path file, String[] header, List<Object[]> rows) {
        try {
            Csv.write(file, header, rows);
            setStatus("Saved " + rows.size() + " rows to " + file, false);
        } catch (IOException e) {
            setStatus("Could not save the file (if it is open in Excel, close it first): " + e.getMessage(), true);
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
    
        /** Buyers see purchases only: no spoilage boxes, no losses table, "Buyer" column hidden. */
    private void applyView() {
        AuthService.User u = AuthService.current();
        String v = view;
        if (u != null && u.isFarmer()) v = "FARMER";
        else if (u != null && u.isBuyer()) v = "BUYER";
        if (!v.equals("BUYER")) return;              // the farmer and general versions keep the full page

        caption(salesCount, "Purchases");
        caption(kgSold, "Kg bought");
        caption(revenue, "Total spent");
        hide(spoiledCount.getParent());              // the three spoilage boxes (average distance stays)
        hide(kgLost.getParent());
        hide(valueLost.getParent());
        hide(lossTable.getParent());                 // the whole "Losses" card
        saleBuyerCol.setVisible(false);

        // page title, subtitle and sales card title (found through their parents, so the FXML stays untouched)
        VBox root = (VBox) salesCount.getParent().getParent().getParent();
        VBox titles = (VBox) ((HBox) root.getChildren().get(0)).getChildren().get(0);
        ((Label) titles.getChildren().get(0)).setText("My purchases");
        ((Label) titles.getChildren().get(1)).setText("What was bought and how well requests were served");
        HBox salesHeader = (HBox) ((VBox) salesTable.getParent()).getChildren().get(0);
        ((Label) salesHeader.getChildren().get(0)).setText("Purchases");
    }

    private static void caption(Label value, String text) {
        ((Label) ((VBox) value.getParent()).getChildren().get(0)).setText(text);
    }

    private static void hide(Node n) {
        n.setVisible(false);
        n.setManaged(false);
    }
}
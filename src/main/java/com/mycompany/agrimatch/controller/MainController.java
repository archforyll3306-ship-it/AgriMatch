package com.mycompany.agrimatch.controller;

import com.mycompany.agrimatch.AgriMatch;
import com.mycompany.agrimatch.db.AuthService;
import java.util.List;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

public class MainController {

    private static final String ACTIVE = "nav-active";
    private static final String CLOSED = "\u25B8";   // ▸
    private static final String OPEN   = "\u25BE";   // ▾

    @FXML private StackPane content;
    @FXML private Label userLabel;
    @FXML private Button navDashboard;
    @FXML private Button navFarmers;
    @FXML private Button navBuyers;
    @FXML private Button navBatches;
    @FXML private Button navRequests;
    @FXML private Button navMatches;
    @FXML private Button navFarmerRes;
    @FXML private Button navBuyerRes;
    @FXML private Button navReports;
    @FXML private Button navSettings;
    @FXML private Button farmerHeader;
    @FXML private Button buyerHeader;
    @FXML private VBox farmerGroup;
    @FXML private VBox buyerGroup;

    private static MainController instance;      // so Settings can refresh the "Signed in as" label
    private List<Button> allButtons;

    @FXML
    public void initialize() {
        instance = this;
                allButtons = List.of(navDashboard, navFarmers, navBuyers, navBatches,
                navRequests, navMatches, navReports, navSettings,
                navFarmerRes, navBuyerRes);

        AuthService.User u = AuthService.current();
        boolean staff  = u == null || u.isStaff();     // nobody logged in = treated as staff (dev only)
        boolean farmer = u != null && u.isFarmer();
        boolean buyer  = u != null && u.isBuyer();

        // hide what the role does not need (the database layer enforces the real rules)
        setShown(navDashboard, staff);
        setShown(navFarmers, staff);
        setShown(navBuyers, staff);
        setShown(navBatches, staff || farmer);
        setShown(navRequests, staff || buyer);
        setShown(navMatches, staff || buyer);
        setShown(navReports, true);                  // everyone has Reports; the data shown depends on the account                 // general reports: admin only (others have them in their own list)
        setShown(navFarmerRes, staff || farmer);              // admin finds Reservations under Buyer
        setShown(navBuyerRes, staff || buyer);
        setShown(navSettings, u != null);            // every logged-in user has Settings

        if (staff) {
            // admin / coordinator: two collapsible groups
            setShown(farmerHeader, true);
            setShown(buyerHeader, true);
            setGroupOpen(farmerGroup, farmerHeader, "Farmer", false);
            setGroupOpen(buyerGroup, buyerHeader, "Buyer", false);
        } else {
            // farmer / buyer: no groups, just their own plain list of buttons
            setShown(farmerHeader, false);
            setShown(buyerHeader, false);
            for (Button b : allButtons) b.getStyleClass().remove("nav-sub");
            setShown(farmerGroup, farmer);
            setShown(buyerGroup, buyer);
        }
        updateUserLabel();

        // first screen: Dashboard for staff, Batches for a farmer, Requests for a buyer
        if (staff)       show("dashboard", navDashboard);
        else if (farmer) show("batches", navBatches);
        else             show("requests", navRequests);
    }

    private static void setShown(Node n, boolean shown) {
        n.setVisible(shown);
        n.setManaged(shown);
    }

    private static void setGroupOpen(VBox group, Button header, String title, boolean open) {
        setShown(group, open);
        header.setText(title + "  " + (open ? OPEN : CLOSED));
    }

    @FXML private void toggleFarmerGroup() {
        setGroupOpen(farmerGroup, farmerHeader, "Farmer", !farmerGroup.isVisible());
    }

    @FXML private void toggleBuyerGroup() {
        setGroupOpen(buyerGroup, buyerHeader, "Buyer", !buyerGroup.isVisible());
    }

    private void updateUserLabel() {
        AuthService.User u = AuthService.current();
        userLabel.setText(u == null ? "" : "Signed in as " + u.username() + " (" + u.role() + ")");
    }

    /** Called by Settings after the username changes. */
    static void refreshUserLabel() {
        if (instance != null) instance.updateUserLabel();
    }

    @FXML private void showDashboard()    { show("dashboard", navDashboard); }
    @FXML private void showFarmers()      { show("farmers", navFarmers); }
    @FXML private void showBuyers()       { show("buyers", navBuyers); }
    @FXML private void showBatches()      { show("batches", navBatches); }
    @FXML private void showRequests()     { show("requests", navRequests); }
    @FXML private void showMatches()      { show("matches", navMatches); }
    @FXML private void showFarmerRes()    { show("reservations", navFarmerRes); }
    @FXML private void showBuyerRes()     { show("reservations", navBuyerRes); }
    @FXML private void showSettings()     { show("settings", navSettings); }
    @FXML private void showReports()      { ReportsController.view = "ALL";    show("reports", navReports); }

    @FXML
    private void onLogout() {
        AuthService.logout();
        try {
            AgriMatch.showScreen("login");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /** Loads /fxml/<name>.fxml into the center area and highlights its menu button. */
    private void show(String name, Button active) {
        for (Button b : allButtons) b.getStyleClass().remove(ACTIVE);
        active.getStyleClass().add(ACTIVE);
        try {
            Node view = FXMLLoader.load(getClass().getResource(
                    "/com/mycompany/agrimatch/fxml/" + name + ".fxml"));
            content.getChildren().setAll(view);
        } catch (Exception e) {
            e.printStackTrace();
            Throwable root = e;
            while (root.getCause() != null) root = root.getCause();   // the real reason
            Label err = new Label("Could not load " + name + ":\n" + e.getMessage()
                    + "\n\nCause: " + root);
            err.setWrapText(true);
            err.setMaxWidth(650);
            err.getStyleClass().add("status-error");
            content.getChildren().setAll(err);
        }
    }
}
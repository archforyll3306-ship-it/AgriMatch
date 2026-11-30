package com.mycompany.agrimatch.controller;

import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.Tooltip;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Ellipse;
import javafx.scene.shape.Line;

/**
 * Show/hide for a password field, with an eye icon like Facebook's. The FXML stacks a PasswordField,
 * a plain TextField and a small ToggleButton on top of each other; both fields always hold the same text
 * and the button picks the visible one. Hidden = eye with a slash, shown = plain eye.
 */
final class PasswordReveal {

    private static final Color ICON = Color.web("#6a7a70");

    private PasswordReveal() {}

    static void install(PasswordField hidden, TextField shown, ToggleButton toggle) {
        shown.textProperty().bindBidirectional(hidden.textProperty());
        shown.visibleProperty().bind(toggle.selectedProperty());
        hidden.visibleProperty().bind(toggle.selectedProperty().not());

        toggle.setFocusTraversable(false);          // Tab goes field to field, not onto the icon
        toggle.setTooltip(new Tooltip("Show password"));
        toggle.setGraphic(eye(true));
        toggle.selectedProperty().addListener((obs, was, now) -> {
            toggle.setGraphic(eye(!now));
            toggle.getTooltip().setText(now ? "Hide password" : "Show password");
            TextField active = now ? shown : hidden;
            active.requestFocus();
            active.positionCaret(active.getText().length());
        });
    }

    /** A small eye drawn from shapes (no image files needed); slashed = password is hidden. */
    private static Node eye(boolean slashed) {
        Ellipse outline = new Ellipse(9, 6);
        outline.setFill(Color.TRANSPARENT);
        outline.setStroke(ICON);
        outline.setStrokeWidth(1.6);

        Circle pupil = new Circle(2.6);
        pupil.setFill(ICON);

        Group icon = new Group(outline, pupil);
        if (slashed) {
            Line slash = new Line(-8, -8, 8, 8);
            slash.setStroke(ICON);
            slash.setStrokeWidth(1.8);
            icon.getChildren().add(slash);
        }
        return icon;
    }
}
package com.mycompany.agrimatch.controller;

import java.util.Comparator;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.beans.binding.Bindings;
import javafx.scene.control.TableColumn;

/**
 * Search box (plus an optional status filter) for a table. Column headers still sort the table,
 * and the "x of y" label always matches what is on screen.
 */
final class TableSearch {

    static final String ALL = "All";

    private static final Pattern NUMBER = Pattern.compile("-?\\d+(\\.\\d+)?");

    private TableSearch() {}

    /**
     * Wires table, search box, optional status box and optional count label to the data list.
     * searchText gives the text a row is searched on; statusOf gives its status (needed only with statusBox).
     * After this, change the table by changing the data list (data.setAll(...)), never by table.setItems.
     */
    static <T> void install(TableView<T> table, ObservableList<T> data, TextField searchField,
                            Function<T, String> searchText, ComboBox<String> statusBox,
                            Function<T, String> statusOf, Label countLabel) {

        FilteredList<T> filtered = new FilteredList<>(data, r -> true);
        SortedList<T> sorted = new SortedList<>(filtered);
        sorted.comparatorProperty().bind(table.comparatorProperty());
        table.setItems(sorted);

        Runnable refilter = () -> {
            String q = searchField.getText() == null ? "" : searchField.getText().trim().toLowerCase();
            String status = statusBox == null ? ALL : statusBox.getValue();
            filtered.setPredicate(r -> {
                boolean textOk = q.isEmpty() || searchText.apply(r).toLowerCase().contains(q);
                boolean statusOk = status == null || status.equals(ALL) || status.equals(statusOf.apply(r));
                return textOk && statusOk;
            });
        };
        searchField.textProperty().addListener((obs, o, n) -> refilter.run());
        if (statusBox != null) {
            statusBox.valueProperty().addListener((obs, o, n) -> refilter.run());
        }

        if (countLabel != null) {
            Runnable count = () -> countLabel.setText(filtered.size() + " of " + data.size());
            filtered.addListener((javafx.collections.ListChangeListener<T>) c -> count.run());
            data.addListener((javafx.collections.ListChangeListener<T>) c -> count.run());
            count.run();
        }
                markSortable(table);
    }

    /**
     * Shows a faint up-down marker on every sortable column header that is not currently sorted,
     * so it is clear the header can be clicked. Once a column is sorted the marker hides and
     * JavaFX's own up or down arrow takes over.
     */
    static void markSortable(TableView<?> table) {
        for (TableColumn<?, ?> col : table.getColumns()) {
            if (!col.isSortable()) continue;
            Label hint = new Label("\u2195");
            hint.getStyleClass().add("sort-hint");
            hint.visibleProperty().bind(Bindings.createBooleanBinding(
                    () -> !table.getSortOrder().contains(col), table.getSortOrder()));
            hint.managedProperty().bind(hint.visibleProperty());
            col.setGraphic(hint);
        }
    }
    
    /**
     * Sorts text like "#12", "P45.00" or "100 kg" by the number inside, so 9 comes before 100.
     * Text with no number ("no limit", "?") goes last.
     */
    static Comparator<String> byNumber() {
        return Comparator.comparingDouble(TableSearch::numberIn);
    }

    private static double numberIn(String s) {
        if (s == null) return Double.POSITIVE_INFINITY;
        Matcher m = NUMBER.matcher(s);
        return m.find() ? Double.parseDouble(m.group()) : Double.POSITIVE_INFINITY;
    }
}
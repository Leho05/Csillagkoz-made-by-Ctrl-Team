package org.csillagkoz.visual;

import javafx.beans.value.ChangeListener;
import javafx.beans.value.ObservableValue;
import javafx.css.PseudoClass;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBoxBase;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.RadioButton;
import javafx.scene.control.TextInputControl;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.text.TextAlignment;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Makes the existing FXML controls fit the space theme while keeping their handlers. */
final class SpaceFormStyle {
    private static final PseudoClass VALIDATION_ERROR = PseudoClass.getPseudoClass("visual-error");
    private static final Map<String, String> ERROR_FIELD_IDS = Map.ofEntries(
            Map.entry("departureComboBox", "departureErrorLabel"),
            Map.entry("destinationComboBox", "destinationErrorLabel"),
            Map.entry("flightDatePicker", "dateErrorLabel"),
            Map.entry("passengerTypeComboBox", "passengerErrorLabel"),
            Map.entry("lastNameField", "lastNameErrorLabel"),
            Map.entry("firstNameField", "firstNameErrorLabel"),
            Map.entry("birthDatePicker", "birthDateErrorLabel"),
            Map.entry("fullNameField", "fullNameErrorLabel"),
            Map.entry("passportField", "passportErrorLabel"),
            Map.entry("emailField", "emailErrorLabel"),
            Map.entry("phoneField", "phoneErrorLabel"),
            Map.entry("cardHolderField", "errorLabel"),
            Map.entry("cardNumberField", "errorLabel"),
            Map.entry("expiryField", "errorLabel"),
            Map.entry("cvcField", "errorLabel"));

    private SpaceFormStyle() {}

    static Button takeReportButton(Parent root) {
        Button report = SpaceView.find(root, "errorReportButton", Button.class);
        if (report != null && report.getParent() instanceof StackPane) {
            ((StackPane) report.getParent()).getChildren().remove(report);
            StackPane.setMargin(report, null);
            report.getStyleClass().add("report-button");
            return report;
        }
        return null;
    }

    static List<Runnable> apply(Parent root, boolean wide) {
        List<Runnable> detach = new ArrayList<>();
        root.getStyleClass().add("space-form");
        VBox form = root instanceof VBox ? (VBox) root : firstForm(root);
        if (form != null) {
            form.getStyleClass().add("form-content");
            form.setPadding(new Insets(20, wide ? 24 : 16, 20, wide ? 24 : 16));
            form.setSpacing(wide ? 10 : 9);
        }
        styleChildren(root, detach);
        addSeatLegend(root);
        ERROR_FIELD_IDS.forEach((fieldId, labelId) -> {
            Node field = SpaceView.find(root, fieldId, Node.class);
            Label error = SpaceView.find(root, labelId, Label.class);
            if (field instanceof TextInputControl) {
                clearOnEdit(((TextInputControl) field).textProperty(), field, error, detach);
            } else if (field instanceof ComboBoxBase<?>) {
                clearOnEdit(((ComboBoxBase<?>) field).valueProperty(), field, error, detach);
                if (field instanceof DatePicker) {
                    clearOnEdit(((DatePicker) field).getEditor().textProperty(), field, error, detach);
                }
            }
        });

        VBox radios = SpaceView.find(root, "radioContainer", VBox.class);
        if (radios != null) {
            ChangeListener<String> error = (o, a, b) -> radios.pseudoClassStateChanged(
                    VALIDATION_ERROR, b != null && b.contains("#fff0f0"));
            error.changed(radios.styleProperty(), null, radios.getStyle());
            radios.styleProperty().addListener(error);
            detach.add(() -> radios.styleProperty().removeListener(error));
            RadioButton radio = SpaceView.find(root, "economyRadioButton", RadioButton.class);
            if (radio != null && radio.getToggleGroup() != null) {
                clearOnEdit(radio.getToggleGroup().selectedToggleProperty(), radios,
                        SpaceView.find(root, "classErrorLabel", Label.class), detach);
            }
        }
        return detach;
    }

    private static void clearOnEdit(ObservableValue<?> value, Node field, Label error, List<Runnable> detach) {
        if (error == null) return;
        ChangeListener<Object> listener = (o, previous, current) -> {
            if (!error.isVisible()) return;
            error.setVisible(false);
            if (field.getStyle().contains("#ff4d4d")) field.setStyle("");
        };
        value.addListener(listener);
        detach.add(() -> value.removeListener(listener));
    }

    private static VBox firstForm(Parent root) {
        for (Node node : root.getChildrenUnmodifiable()) {
            if (node instanceof VBox) return (VBox) node;
        }
        return null;
    }

    private static void styleChildren(Parent parent, List<Runnable> detach) {
        for (Node node : new ArrayList<>(parent.getChildrenUnmodifiable())) {
            if (node instanceof Button) styleButton((Button) node);
            if (node instanceof Label) styleLabel((Label) node, detach);
            if (node instanceof ListView<?> && !"cartListView".equals(node.getId())) styleList((ListView<?>) node);
            if (node instanceof HBox && parent instanceof Pane) {
                node = allowButtonWrapping((Pane) parent, (HBox) node);
            }
            if (node instanceof Pane) styleChildren((Pane) node, detach);
        }
    }

    private static void styleButton(Button button) {
        button.setWrapText(true);
        button.setAlignment(Pos.CENTER);
        button.setTextAlignment(TextAlignment.CENTER);
        button.setMinHeight(Region.USE_PREF_SIZE);
        String id = button.getId();
        if ("cartButton".equals(id) || "adminButton".equals(id) || "deleteButton".equals(id)) {
            // These buttons have static inline colours on the standard screens.
            button.setStyle("");
        }
    }

    private static void styleLabel(Label label, List<Runnable> detach) {
        label.setMinHeight(Region.USE_PREF_SIZE);
        label.setWrapText(true);
        if (label.getParent() instanceof VBox && ((VBox) label.getParent()).getAlignment() == Pos.CENTER) {
            label.setAlignment(Pos.CENTER);
            label.setTextAlignment(TextAlignment.CENTER);
        }
        String id = label.getId();
        if (id != null && id.endsWith("ErrorLabel")) {
            label.setMaxWidth(170);
            label.setManaged(label.isVisible());
            ChangeListener<Boolean> managed = (o, a, b) -> label.setManaged(b);
            label.visibleProperty().addListener(managed);
            detach.add(() -> label.visibleProperty().removeListener(managed));
        }
        label.setStyle(label.getStyle().replace("#666666", "#a8b9ce")
                .replace("#555555", "#a8b9ce").replace("#ff4d4d", "#ff9ea9"));
    }

    private static <T> void styleList(ListView<T> list) {
        list.setMinHeight(96);
        list.setCellFactory(view -> new ListCell<T>() {
            {
                setWrapText(true);
                setMinWidth(0);
                setPrefWidth(0);
            }

            @Override protected void updateItem(T item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : item.toString());
            }
        });
    }

    private static Pane allowButtonWrapping(Pane parent, HBox row) {
        row.setMinWidth(0);
        if (row.getChildren().size() < 2 || !row.getChildren().stream().allMatch(Button.class::isInstance)) {
            return row;
        }
        FlowPane actions = new FlowPane(Math.min(row.getSpacing(), 12), 8);
        actions.setAlignment(row.getAlignment());
        actions.setStyle(row.getStyle());
        actions.setPadding(row.getPadding());
        actions.setMinWidth(0);
        actions.setMaxWidth(row.getMaxWidth());
        actions.setPrefWrapLength(0);
        List<Node> buttons = new ArrayList<>(row.getChildren());
        row.getChildren().clear();
        actions.getChildren().addAll(buttons);
        parent.getChildren().set(parent.getChildren().indexOf(row), actions);
        return actions;
    }

    private static void addSeatLegend(Parent root) {
        GridPane seats = SpaceView.find(root, "seatGrid", GridPane.class);
        if (seats == null || !(seats.getParent() instanceof VBox)) return;
        FlowPane legend = new FlowPane(10, 6);
        legend.getStyleClass().add("seat-legend");
        legend.setAlignment(Pos.CENTER);
        legend.getChildren().addAll(seatKey("Szabad", "available"), seatKey("Kiválasztott", "selected"),
                seatKey("Foglalt", "occupied"));
        VBox form = (VBox) seats.getParent();
        form.getChildren().add(form.getChildren().indexOf(seats), legend);
    }

    private static Label seatKey(String text, String state) {
        Label label = new Label(text);
        label.getStyleClass().addAll("seat-key", "seat-" + state);
        return label;
    }
}

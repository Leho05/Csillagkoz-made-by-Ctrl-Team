package org.csillagkoz.visual;

import javafx.beans.value.ChangeListener;
import javafx.css.PseudoClass;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.util.ArrayList;
import java.util.List;

/** Makes the existing FXML controls fit the space theme while keeping their handlers. */
final class SpaceFormStyle {
    private static final PseudoClass VALIDATION_ERROR = PseudoClass.getPseudoClass("visual-error");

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

        VBox radios = SpaceView.find(root, "radioContainer", VBox.class);
        if (radios != null) {
            ChangeListener<String> error = (o, a, b) -> radios.pseudoClassStateChanged(
                    VALIDATION_ERROR, b != null && b.contains("#fff0f0"));
            error.changed(radios.styleProperty(), null, radios.getStyle());
            radios.styleProperty().addListener(error);
            detach.add(() -> radios.styleProperty().removeListener(error));
        }
        return detach;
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
            if (node instanceof ListView<?>) styleList((ListView<?>) node);
            if (node instanceof HBox && parent instanceof Pane) {
                node = allowButtonWrapping((Pane) parent, (HBox) node);
            }
            if (node instanceof Pane) styleChildren((Pane) node, detach);
        }
    }

    private static void styleButton(Button button) {
        button.setWrapText(true);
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

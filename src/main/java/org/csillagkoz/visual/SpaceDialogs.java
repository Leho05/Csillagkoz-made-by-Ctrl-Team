package org.csillagkoz.visual;

import javafx.collections.ListChangeListener;
import javafx.scene.Parent;
import javafx.scene.control.DialogPane;
import javafx.scene.control.TextArea;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;

/** Applies the visual theme to report and confirmation windows in visual mode. */
final class SpaceDialogs implements AutoCloseable {
    private final Stage primary;
    private final ListChangeListener<Window> windows = this::decorateAddedWindows;

    SpaceDialogs(Stage primary) {
        this.primary = primary;
        Window.getWindows().addListener(windows);
    }

    private void decorateAddedWindows(ListChangeListener.Change<? extends Window> change) {
        while (change.next()) change.getAddedSubList().forEach(this::decorate);
    }

    private void decorate(Window window) {
        if (!(window instanceof Stage) || window == primary || window.getScene() == null) return;
        Stage stage = (Stage) window;
        Parent root = stage.getScene().getRoot();
        boolean report = stage.getOwner() == primary
                && SpaceView.find(root, "errorDescriptionArea", TextArea.class) != null;
        boolean alert = root instanceof DialogPane && stage.getModality() != Modality.NONE;
        if (!(report || alert) || root.getStyleClass().contains("space-dialog")) return;
        root.getStyleClass().addAll("space-shell", "space-dialog");
        SpaceTheme.addStyles(stage.getScene());
    }

    @Override public void close() {
        Window.getWindows().removeListener(windows);
    }
}

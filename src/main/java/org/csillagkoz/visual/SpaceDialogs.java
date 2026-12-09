package org.csillagkoz.visual;

import javafx.collections.ListChangeListener;
import javafx.scene.Parent;
import javafx.scene.control.DialogPane;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.TextArea;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

/** Applies the visual theme to report and confirmation windows in visual mode. */
final class SpaceDialogs implements AutoCloseable {
    private static final DateTimeFormatter DEPARTURE = DateTimeFormatter.ofPattern("yyyy. MM. dd. HH:mm");
    private final Stage primary;
    private final SpaceAssets assets;
    private final ListChangeListener<Window> windows = this::decorateAddedWindows;

    SpaceDialogs(Stage primary, SpaceAssets assets) {
        this.primary = primary;
        this.assets = assets;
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
        if (root instanceof DialogPane) decorateTickets((DialogPane) root);
    }

    @SuppressWarnings("unchecked")
    private void decorateTickets(DialogPane dialog) {
        if (!(dialog.getContent() instanceof Parent)) return;
        ListView<String> tickets = SpaceView.find((Parent) dialog.getContent(), "ownedTicketList", ListView.class);
        if (tickets == null) return;
        dialog.getStyleClass().add("space-owned-tickets");
        tickets.setPrefWidth(Math.min(680, primary.getScene().getWidth() - 70));
        tickets.setCellFactory(view -> new ListCell<String>() {
            {
                setWrapText(true);
                setPrefWidth(0);
            }

            @Override protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                setText(null);
                setGraphic(null);
                if (empty || item == null) return;
                String[] parts = item.split(" \\| ");
                if (parts.length < 5 || !parts[1].startsWith("Járat: ")) {
                    setText(item);
                    return;
                }
                int begin = parts[1].indexOf(" (");
                int end = parts[1].lastIndexOf(", indulás: ");
                boolean hasRoute = begin >= 0 && end > begin && parts[1].endsWith(")");
                String destination = hasRoute ? parts[1].substring(begin + 2, end) : parts[1];
                String details = parts[2] + "  ·  " + parts[3] + (parts.length > 5 ? "  ·  " + parts[5] : "");
                String route = hasRoute ? parts[1].substring(0, begin) + "  ·  "
                        + shortDeparture(parts[1].substring(end + ", indulás: ".length(), parts[1].length() - 1))
                        : parts[1];
                setGraphic(SpaceTicketCard.create(destination, assets.destination(destination), details,
                        parts[0] + "  ·  " + route, parts[4].replaceFirst("^Ár: ", "")));
            }
        });
    }

    private static String shortDeparture(String raw) {
        try {
            return LocalDateTime.parse(raw.replace(' ', 'T')).format(DEPARTURE);
        } catch (DateTimeParseException ignored) {
            return raw;
        }
    }

    @Override public void close() {
        Window.getWindows().removeListener(windows);
    }
}

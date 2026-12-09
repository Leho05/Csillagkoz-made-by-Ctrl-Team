package org.csillagkoz.visual;

import javafx.animation.FadeTransition;
import javafx.beans.value.ChangeListener;
import javafx.beans.value.ObservableValue;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.RadioButton;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Tooltip;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Rectangle;
import javafx.util.Duration;
import java.util.ArrayList;
import java.util.List;

/** Layout-only adapter around the original controls, ids and event handlers. */
final class SpaceView extends StackPane implements AutoCloseable {
    private final SpaceBackdrop backdrop;
    private final FadeTransition arrival;
    private boolean arrivalHandled;
    private final List<Runnable> detach = new ArrayList<>();
    private TicketPreview ticket;
    private SpaceRoute route;

    SpaceView(Parent original, SpaceTheme theme) {
        getStyleClass().add("space-shell");
        Screen screen = Screen.of(original);
        getStyleClass().add(screen.cssClass);
        if (screen == Screen.CABIN && theme.cabin != null) {
            getStyleClass().add("cabin-" + theme.cabin.toLowerCase(java.util.Locale.ROOT));
        }
        backdrop = new SpaceBackdrop(theme.assets, screen != Screen.BOOKING);
        BorderPane layout = new BorderPane();
        layout.getStyleClass().add("space-layout");
        layout.setTop(header(theme, screen.title, SpaceFormStyle.takeReportButton(original)));
        detach.addAll(SpaceFormStyle.apply(original, screen == Screen.ADMIN));
        if (screen == Screen.PAYMENT) {
            SpaceCheckoutStyle.apply(original);
        }
        ScrollPane form = scroll(original);
        form.setId("visualFormScroll");
        form.getStyleClass().add("form-card");
        layout.setCenter(screen.hasSidePanels() ? illustratedWorkspace(original, theme, screen, form)
                : singleColumn(form, screen));
        arrival = new FadeTransition(Duration.millis(195), form);
        arrival.setFromValue(.7);
        arrival.setToValue(1);
        getChildren().addAll(backdrop, layout);
    }

    private Node illustratedWorkspace(Parent original, SpaceTheme theme, Screen screen, ScrollPane form) {
        VBox left = new VBox(14);
        VBox right = new VBox(14);
        left.setAlignment(Pos.CENTER);
        right.setAlignment(Pos.CENTER);
        left.setFillWidth(true);
        right.setFillWidth(true);
        if (screen == Screen.BOOKING) {
            setupBooking(original, theme, left, right);
        } else if (screen == Screen.PERSONAL) {
            ticket = new TicketPreview(original, theme);
            left.getChildren().add(ticket);
            right.getChildren().add(illustration("Te:", "",
                    theme.assets.passenger(theme.passengerType), 210, 330));
        } else if (screen == Screen.GUARDIAN) {
            left.getChildren().add(illustration("ÚTI CÉL", display(theme.destination, "Úti cél"),
                    theme.assets.destination(theme.destination), 150, 150));
            right.getChildren().add(illustration("FIATAL UTAS", "", theme.assets.image("alien.young"), 180, 260));
        } else {
            String cabin = theme.cabin == null ? "default" : theme.cabin;
            left.getChildren().addAll(
                    illustration("KIVÁLASZTOTT KABIN", cabinCaption(theme.cabin), theme.assets.image("cabin." + cabin), 230, 155),
                    illustration("ÚTI CÉL", display(theme.destination, "Válassz úti célt"), theme.assets.destination(theme.destination), 135, 135));
            right.getChildren().add(illustration("Te:", "",
                    theme.assets.passenger(theme.passengerType), 190, 300));
        }
        ScrollPane leftScroll = scroll(left);
        ScrollPane rightScroll = scroll(right);
        leftScroll.setId("visualLeftScroll");
        rightScroll.setId("visualRightScroll");
        return new Workspace(leftScroll, form, rightScroll, route, screen == Screen.CABIN);
    }

    private Node singleColumn(ScrollPane form, Screen screen) {
        form.setMaxWidth(screen == Screen.ADMIN ? 1080 : screen == Screen.PAYMENT ? 680 : 510);
        if (screen == Screen.LOGIN) form.setMaxHeight(410);
        StackPane column = new StackPane(form);
        column.setPadding(new Insets(16, 20, 20, 20));
        return column;
    }

    private Node header(SpaceTheme theme, String title, Button report) {
        Label brand = new Label("CSILLAGKÖZ");
        brand.getStyleClass().add("brand");
        Label screenName = new Label(title);
        screenName.getStyleClass().add("step-label");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Button pause = new Button();
        pause.setId("visualMotionToggle");
        pause.getStyleClass().add("motion-button");
        ChangeListener<Boolean> caption = (o, a, b) -> pause.setText(b ? "Animációk: be" : "Animációk: szünet");
        theme.motion.addListener(caption);
        detach.add(() -> theme.motion.removeListener(caption));
        caption.changed(theme.motion, false, theme.motion.get());
        pause.setOnAction(event -> theme.motion.set(!theme.motion.get()));
        HBox header = new HBox(16, brand, screenName, spacer, pause);
        if (report != null) {
            report.setAccessibleText("Hibabejelentés");
            report.setTooltip(new Tooltip("Hibabejelentés"));
            header.getChildren().add(report);
        }
        header.setAlignment(Pos.CENTER_LEFT);
        header.setPadding(new Insets(14, 24, 14, 24));
        header.getStyleClass().add("space-header");
        return header;
    }

    @SuppressWarnings("unchecked")
    private void setupBooking(Parent form, SpaceTheme theme, VBox left, VBox right) {
        Illustration departure = illustration("INDULÁS", "Válassz indulási helyet", theme.assets.destination(null), 185, 185);
        Illustration destination = illustration("ÉRKEZÉS", "Melyik világ vár rád?", theme.assets.destination(null), 185, 185);
        Illustration passenger = illustration("Te:", "", theme.assets.passenger(theme.passengerType), 108, 150);
        Illustration cabin = illustration("AZ UTAZÁSOD", "Válassz kabinosztályt", theme.assets.image("cabin.default"), 205, 125);
        departure.setId("visualDeparture"); destination.setId("visualDestination");
        route = new SpaceRoute(theme.assets.image("route"), departure.image, destination.image);
        passenger.setId("visualPassenger"); cabin.setId("visualCabin");
        left.getChildren().addAll(departure, passenger);
        right.getChildren().addAll(destination, cabin);
        ComboBox<String> from = find(form, "departureComboBox", ComboBox.class);
        ComboBox<String> to = find(form, "destinationComboBox", ComboBox.class);
        ComboBox<String> type = find(form, "passengerTypeComboBox", ComboBox.class);
        observe(from.valueProperty(), value -> {
            theme.departure = value;
            departure.update(theme.assets.destination(value), display(value, "Válassz indulási helyet"));
            updateRoute(theme);
        });
        observe(to.valueProperty(), value -> {
            theme.destination = value;
            destination.update(theme.assets.destination(value), display(value, "Melyik világ vár rád?"));
            updateRoute(theme);
        });
        observe(type.valueProperty(), value -> {
            theme.passengerType = value;
            passenger.update(theme.assets.passenger(value), "");
        });
        String[][] choices = {{"economyRadioButton", "ECONOMY"}, {"businessRadioButton", "BUSINESS"}, {"firstClassRadioButton", "FIRST_CLASS"}};
        java.util.Map<javafx.scene.control.Toggle, String> cabinChoices = new java.util.HashMap<>();
        javafx.scene.control.ToggleGroup cabinGroup = null;
        for (String[] choice : choices) {
            RadioButton button = find(form, choice[0], RadioButton.class);
            if (button == null) continue;
            cabinChoices.put(button, choice[1]);
            cabinGroup = button.getToggleGroup();
        }
        if (cabinGroup != null) {
            observe(cabinGroup.selectedToggleProperty(), selected -> {
                theme.cabin = cabinChoices.get(selected);
                cabin.update(theme.assets.image("cabin." + (theme.cabin == null ? "default" : theme.cabin)),
                        theme.cabin == null ? "Válassz kabinosztályt" : cabinCaption(theme.cabin));
            });
        }
    }

    private void updateRoute(SpaceTheme theme) {
        route.setConnected(theme.departure != null && !theme.departure.trim().isEmpty()
                && theme.destination != null && !theme.destination.trim().isEmpty());
    }

    private <T> void observe(ObservableValue<T> property, java.util.function.Consumer<T> update) {
        ChangeListener<T> listener = (o, a, b) -> update.accept(b);
        property.addListener(listener);
        detach.add(() -> property.removeListener(listener));
        update.accept(property.getValue());
    }

    private static String display(String value, String fallback) {
        return value == null || value.trim().isEmpty() ? fallback : value;
    }

    private static String cabinCaption(String cabin) {
        if (cabin == null) return "Válassz kabinosztályt";
        if ("BUSINESS".equals(cabin)) return "Business";
        if ("FIRST_CLASS".equals(cabin)) return "First Class";
        return "Economy";
    }

    private static Illustration illustration(String caption, String value, Image image, double width, double height) {
        return new Illustration(caption, value, image, width, height);
    }

    private static ScrollPane scroll(Node content) {
        ScrollPane pane = new ScrollPane(content);
        pane.getStyleClass().add("space-scroll");
        pane.setFitToWidth(true);
        pane.setFitToHeight(true);
        pane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        pane.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        pane.setMinSize(0, 0);
        pane.setPannable(false);
        if (content instanceof Region) {
            Region region = (Region) content;
            region.setMinWidth(0);
            region.setMaxWidth(Double.MAX_VALUE);
        }
        return pane;
    }

    static <T extends Node> T find(Parent root, String id, Class<T> type) {
        if (id.equals(root.getId()) && type.isInstance(root)) return type.cast(root);
        for (Node node : root.getChildrenUnmodifiable()) {
            if (id.equals(node.getId()) && type.isInstance(node)) return type.cast(node);
            if (node instanceof Parent) {
                T found = find((Parent) node, id, type);
                if (found != null) return found;
            }
        }
        return null;
    }

    void setRunning(boolean running) {
        backdrop.setRunning(running);
        if (!arrivalHandled && running) arrival.play();
        if (!running) stopArrival();
        arrivalHandled = true;
    }

    private void stopArrival() {
        arrival.stop();
        arrival.getNode().setOpacity(1);
    }

    @Override public void close() {
        backdrop.close();
        stopArrival();
        detach.forEach(Runnable::run);
        if (ticket != null) ticket.close();
        if (route != null) route.close();
    }

    private enum Screen {
        LOGIN("Bejelentkezés", "space-login", "choiceBox"),
        BOOKING("Utazástervezés", "space-booking", "departureComboBox"),
        CABIN("Ülésválasztás", "space-cabin", "seatGrid"),
        PERSONAL("Utasadatok", "space-personal", "lastNameField"),
        GUARDIAN("Törvényes képviselő", "space-guardian", "fullNameField"),
        PAYMENT("Kosár és fizetés", "space-payment", "cardNumberField"),
        ADMIN("Adminisztráció", "space-admin", "bookingsListView"),
        OTHER("", "space-other", "");

        private final String title, cssClass, marker;

        Screen(String title, String cssClass, String marker) {
            this.title = title;
            this.cssClass = cssClass;
            this.marker = marker;
        }

        static Screen of(Parent root) {
            for (Screen screen : values()) {
                if (find(root, screen.marker, Node.class) != null) return screen;
            }
            return OTHER;
        }

        boolean hasSidePanels() {
            return this == BOOKING || this == CABIN || this == PERSONAL || this == GUARDIAN;
        }
    }

    private static final class Illustration extends VBox {
        private final ImageView image;
        private final Label value;
        private final String caption;
        private final double fullWidth, fullHeight;
        Illustration(String caption, String value, Image asset, double width, double height) {
            super(6);
            this.caption = caption;
            setAlignment(Pos.CENTER);
            setPadding(new Insets(8));
            getStyleClass().add("illustration");
            Label heading = new Label(caption);
            heading.getStyleClass().add("eyebrow");
            this.image = SpaceAssets.view(asset, width, height);
            this.fullWidth = width;
            this.fullHeight = height;
            this.value = new Label(value);
            this.value.getStyleClass().add("illustration-title");
            this.value.setWrapText(true);
            this.value.setAlignment(Pos.CENTER);
            this.value.setMaxWidth(260);
            getChildren().addAll(heading, image, this.value);
            update(asset, value);
        }
        void update(Image asset, String label) {
            image.setImage(asset);
            value.setText(label);
            value.setVisible(!label.isEmpty());
            value.setManaged(!label.isEmpty());
            setAccessibleText(label.isEmpty() ? caption : caption + ": " + label);
        }
        void setCompact(boolean compact) {
            image.setFitWidth(compact ? Math.min(fullWidth, 110) : fullWidth);
            image.setFitHeight(compact ? Math.min(fullHeight, 100) : fullHeight);
        }
    }

    /** Three columns at 860 px and above, with the previews below the form at narrower widths. */
    private static final class Workspace extends Region {
        private final Node left, centre, right;
        private final SpaceRoute route;
        private final boolean cabin;
        private Boolean compact;
        private double routeWidth = -1, routeHeight = -1, routeInset;
        Workspace(Node left, Node centre, Node right, SpaceRoute route, boolean cabin) {
            this.left = left; this.centre = centre; this.right = right;
            this.route = route;
            this.cabin = cabin;
            if (route != null) {
                Rectangle clip = new Rectangle();
                clip.widthProperty().bind(widthProperty());
                clip.heightProperty().bind(heightProperty());
                setClip(clip);
                getChildren().add(route);
                ((VBox) ((ScrollPane) left).getContent()).setAlignment(Pos.TOP_CENTER);
                ((VBox) ((ScrollPane) right).getContent()).setAlignment(Pos.TOP_CENTER);
            }
            getChildren().addAll(left, centre, right);
        }
        @Override protected void layoutChildren() {
            double w = getWidth(), h = getHeight();
            boolean narrow = w < 860;
            if (compact == null || compact != narrow) {
                compact = narrow;
                compactImages(left, narrow);
                compactImages(right, narrow);
            }
            if (w >= 860) {
                double centreWidth = route == null ? Math.min(480, Math.max(380, w * .40))
                        : Math.min(460, Math.max(360, w * .38));
                if (cabin) centreWidth = Math.min(560, w * .57);
                double sideWidth = (w - centreWidth - 72) / 2;
                left.resizeRelocate(16, 6, sideWidth, h - 12);
                centre.resizeRelocate(sideWidth + 36, 6, centreWidth, h - 12);
                right.resizeRelocate(sideWidth + centreWidth + 56, 6, sideWidth, h - 12);
            } else {
                double formHeight = Math.max(240, h * .64);
                centre.resizeRelocate(16, 4, w - 32, formHeight);
                left.resizeRelocate(16, formHeight + 14, (w - 44) / 2, Math.max(80, h - formHeight - 20));
                right.resizeRelocate(w / 2 + 6, formHeight + 14, (w - 44) / 2, Math.max(80, h - formHeight - 20));
            }
            if (route != null) {
                route.resizeRelocate(0, 0, w, h);
                // Resolve scroll-view content placement before measuring the planets.
                ((ScrollPane) left).layout();
                ((ScrollPane) right).layout();
                if (routeWidth != w || routeHeight != h) {
                    routeInset = narrow ? 0 : Math.max(0, routeInset + route.topCorrection());
                    ((VBox) ((ScrollPane) left).getContent()).setPadding(new Insets(routeInset, 0, 0, 0));
                    ((VBox) ((ScrollPane) right).getContent()).setPadding(new Insets(routeInset, 0, 0, 0));
                    ((ScrollPane) left).layout();
                    ((ScrollPane) right).layout();
                    routeWidth = w; routeHeight = h;
                }
                route.requestLayout();
                route.layout();
                if (!narrow) {
                    double centreWidth = Math.min(460, Math.max(360, w * .38));
                    double centreX = (w - centreWidth) / 2;
                    double top = Math.min(Math.max(6, h - 220), route.formTop(centreX, centreWidth));
                    centre.resizeRelocate(centreX, top, centreWidth, Math.max(180, h - top - 6));
                }
            }
        }
        @Override protected double computeMinWidth(double height) { return 0; }
        @Override protected double computeMinHeight(double width) { return 0; }
        private static void compactImages(Node node, boolean compact) {
            if (node instanceof Illustration) ((Illustration) node).setCompact(compact);
            else if (node instanceof ScrollPane) compactImages(((ScrollPane) node).getContent(), compact);
            else if (node instanceof Parent) {
                for (Node child : ((Parent) node).getChildrenUnmodifiable()) compactImages(child, compact);
            }
        }
    }
}

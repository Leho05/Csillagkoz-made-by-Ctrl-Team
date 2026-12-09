package org.csillagkoz.visual;

import javafx.scene.Parent;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import org.csillagkoz.model.CartItem;

import java.time.format.DateTimeFormatter;

/** Display-only additions to the checkout form. */
final class SpaceCheckoutStyle {
    private static final DateTimeFormatter DEPARTURE = DateTimeFormatter.ofPattern("yyyy. MM. dd. HH:mm");

    private SpaceCheckoutStyle() {}

    static void apply(Parent form) {
        @SuppressWarnings("unchecked")
        ListView<CartItem> cart = SpaceView.find(form, "cartListView", ListView.class);
        if (cart != null) {
            cart.setMinHeight(122);
            cart.setPrefHeight(162);
            cart.setCellFactory(view -> new ListCell<CartItem>() {
                {
                    setPrefWidth(0);
                }

                @Override protected void updateItem(CartItem item, boolean empty) {
                    super.updateItem(item, empty);
                    if (empty || item == null) {
                        setGraphic(null);
                        return;
                    }
                    var flight = item.getFlight();
                    String destination = flight != null && flight.getDestination() != null
                            ? flight.getDestination().getName() : "Ismeretlen úti cél";
                    String passenger = item.getPassenger() != null ? item.getPassenger().getName() : "—";
                    String departure = flight != null && flight.getDepartureTime() != null
                            ? flight.getDepartureTime().format(DEPARTURE) : "—";
                    setGraphic(SpaceTicketCard.create(destination, null,
                            passenger + "  ·  " + item.getTravelClass() + "  ·  Ülés " + item.getSeatNumber(),
                            departure, String.format(java.util.Locale.forLanguageTag("hu-HU"), "%,.0f Ft", item.getPrice())));
                }
            });
        }
    }
}

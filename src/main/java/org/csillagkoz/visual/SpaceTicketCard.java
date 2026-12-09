package org.csillagkoz.visual;

import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

/** Shared presentation for purchased tickets and items awaiting payment. */
final class SpaceTicketCard {
    private SpaceTicketCard() {}

    static Node create(String title, Image art, String details, String reference, String price) {
        Label heading = line(title, "ticket-card-heading");
        Label info = line(details, "ticket-card-details");
        VBox copy = new VBox(4, heading, info, line(reference, "ticket-card-reference"));
        HBox.setHgrow(copy, Priority.ALWAYS);
        HBox row = new HBox(12);
        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().add("space-ticket-card");
        if (art != null) row.getChildren().add(SpaceAssets.view(art, 58, 58));
        Label amount = line(price, "ticket-card-price");
        amount.setWrapText(false);
        amount.setMinWidth(Region.USE_PREF_SIZE);
        row.getChildren().addAll(copy, amount);
        return row;
    }

    private static Label line(String value, String style) {
        Label label = new Label(value);
        label.setWrapText(true);
        label.getStyleClass().add(style);
        return label;
    }
}

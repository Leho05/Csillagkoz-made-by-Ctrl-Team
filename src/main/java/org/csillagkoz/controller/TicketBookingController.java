package org.csillagkoz.controller;

import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.util.Callback;
import org.csillagkoz.App;
import org.csillagkoz.model.BookingModel;
import org.csillagkoz.database.FlightDao;
import org.csillagkoz.database.TicketDao;
import org.csillagkoz.model.Flight;
import org.csillagkoz.model.User;
import org.csillagkoz.service.SessionManager;

import java.io.IOException;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

public class TicketBookingController implements ModelAware {

    private BookingModel model;

    @FXML
    private Button errorReportButton;

    @FXML
    private void handleOpenErrorReport() {
        javafx.stage.Window owner = errorReportButton != null && errorReportButton.getScene() != null
                ? errorReportButton.getScene().getWindow()
                : null;
        ErrorReportDialog.show(owner);
    }

    @FXML
    private void handleOpenAdmin() {
        try {
            App.setRoot("admin", "Csillagköz - Adminisztráció");
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
    @Override
    public void setModel(BookingModel model) {
        this.model = model;

        if (model != null) {
            // Legördülő listák és dátumválasztó értékének visszatöltése
            if (departureComboBox != null && model.getDeparture() != null) {
                departureComboBox.setValue(model.getDeparture());
            }
            if (destinationComboBox != null && model.getDestination() != null) {
                destinationComboBox.setValue(model.getDestination());
            }
            if (flightDatePicker != null && model.getFlightDate() != null) {
                flightDatePicker.setValue(model.getFlightDate());
            }
            if (passengerTypeComboBox != null && model.getPassengerType() != null) {
                passengerTypeComboBox.setValue(model.getPassengerType());
            }

            //  Jegy tipus visszatöltése
            if (model.getSelectedClass() != null) {
                if ("ECONOMY".equals(model.getSelectedClass())) {
                    if (economyRadioButton != null) {
                        economyRadioButton.setSelected(true);
                    }
                } else if ("BUSINESS".equals(model.getSelectedClass())) {
                    if (businessRadioButton != null) {
                        businessRadioButton.setSelected(true);
                    }
                } else if ("FIRST_CLASS".equals(model.getSelectedClass())) {
                    if (firstClassRadioButton != null) {
                        firstClassRadioButton.setSelected(true);
                    }
                }
            }

            // Kosár gomb frissítése
            if (cartButton != null) {
                int count = model.getCart().size();
                if (count > 0) {
                    cartButton.setText("Kosár (" + count + " db jegy) ➔ Fizetés");
                    cartButton.setVisible(true);
                    cartButton.setManaged(true);
                } else {
                    cartButton.setVisible(false);
                    cartButton.setManaged(false);
                }
            }
        }
    }

    @FXML
    private void handleOpenCart() {
        if (model != null && !model.getCart().isEmpty()) {
            PaymentController.currentAmountToPay = model.getTotalPrice();
            try {
                App.setRoot("payment", "Csillagköz - Fizetés");
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }

    @FXML
    private void handleOpenMyTickets() {
        User currentUser = SessionManager.getCurrentUser();
        if (currentUser == null) {
            return;
        }

        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle("Saját jegyeim");
        dialog.setHeaderText(currentUser.getUsername() + " lefoglalt jegyei");

        ListView<String> listView = new ListView<>();
        listView.setId("ownedTicketList");
        listView.setPrefWidth(680);
        listView.setPrefHeight(260);
        refreshMyTicketsList(listView, currentUser.getUsername());

        Button cancelTicketBtn = new Button("Kijelölt jegy lemondása");
        cancelTicketBtn.setDisable(true);
        cancelTicketBtn.setStyle("-fx-background-color: #d9534f; -fx-text-fill: white; -fx-font-weight: bold;");
        cancelTicketBtn.setOnAction(e -> {
            String selected = listView.getSelectionModel().getSelectedItem();
            if (selected == null || !selected.startsWith("Jegy: ") || !selected.contains(" |")) {
                return;
            }
            String ticketId = selected.substring("Jegy: ".length(), selected.indexOf(" |")).trim();
            Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                    "Biztosan lemondod a(z) '" + ticketId + "' jegyet?",
                    ButtonType.OK, ButtonType.CANCEL);
            confirm.setHeaderText("Jegy lemondása");
            if (confirm.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK) {
                try {
                    ticketDao.deleteTicket(ticketId);
                    refreshMyTicketsList(listView, currentUser.getUsername());
                } catch (SQLException ex) {
                    new Alert(Alert.AlertType.ERROR, "Nem sikerült lemondani a jegyet: " + ex.getMessage()).showAndWait();
                }
            }
        });

        Button openPdf = new Button("PDF megnyitása");
        openPdf.setDisable(true);
        listView.getSelectionModel().selectedItemProperty().addListener((o, previous, selected) -> {
            openPdf.setDisable(boardingPassFor(selected) == null);
            cancelTicketBtn.setDisable(selected == null || !selected.startsWith("Jegy: "));
        });
        openPdf.setOnAction(e -> {
            java.io.File file = boardingPassFor(listView.getSelectionModel().getSelectedItem());
            if (file != null) new BoardingPassPdfController().openPdfFiles(java.util.List.of(file));
        });
        javafx.scene.layout.FlowPane actions = new javafx.scene.layout.FlowPane(12, 8, openPdf, cancelTicketBtn);
        VBox content = new VBox(10, listView, actions);
        dialog.getDialogPane().setContent(content);
        dialog.getDialogPane().getButtonTypes().add(new ButtonType("Bezárás", javafx.scene.control.ButtonBar.ButtonData.CANCEL_CLOSE));
        dialog.showAndWait();
    }

    private java.io.File boardingPassFor(String ticketSummary) {
        if (ticketSummary == null || !ticketSummary.startsWith("Jegy: ")) return null;
        int end = ticketSummary.indexOf(" |");
        if (end < 6) return null;
        String id = ticketSummary.substring(6, end).trim();
        if (!id.matches("[a-zA-Z0-9_-]+")) return null;
        java.io.File file = java.nio.file.Path.of("jegyek", id + ".pdf").toFile();
        return file.isFile() ? file : null;
    }

    private void refreshMyTicketsList(ListView<String> listView, String username) {
        listView.getItems().clear();
        List<String> tickets = ticketDao.getTicketsByUsername(username);
        if (tickets.isEmpty()) {
            listView.getItems().add("Még nincs egyetlen megvásárolt jegyed sem.");
        } else {
            listView.getItems().addAll(tickets);
        }
    }
    @FXML
    private void handleBackToLogin() {
        try {
            SessionManager.logout(); // Kijelentkeztetjük az esetlegesen belépett felhasználót
            App.setRoot("login", "Csillagköz - Bejelentkezés");
        } catch (IOException e) {
            System.err.println("Hiba a bejelentkező ablak betöltésekor: " + e.getMessage());
            e.printStackTrace();
        }
    }

    @FXML
    private ComboBox<String> departureComboBox;

    @FXML
    private Button adminButton;

    @FXML
    private Button cartButton;

    @FXML
    private Button myTicketsButton;

    @FXML
    private ComboBox<String> destinationComboBox;

    @FXML
    private ComboBox<String> passengerTypeComboBox;

    @FXML
    private DatePicker flightDatePicker;

    @FXML
    private VBox radioContainer;

    // --- Hibaüzenet címkék FXML kötései ---
    @FXML
    private Label departureErrorLabel;

    @FXML
    private Label destinationErrorLabel;

    @FXML
    private Label dateErrorLabel;

    @FXML
    private Label passengerErrorLabel;

    @FXML
    private Label classErrorLabel;

    // --- A rádiógombok és a csoport ---
    @FXML
    private ToggleGroup classToggleGroup;

    @FXML
    private RadioButton economyRadioButton;

    @FXML
    private RadioButton businessRadioButton;

    @FXML
    private RadioButton firstClassRadioButton;

    private final FlightDao flightDao = new FlightDao();
    private final TicketDao ticketDao = new TicketDao();

    public void initialize() {
        if (adminButton != null) {
            boolean isAdmin = SessionManager.isAdmin();
            adminButton.setVisible(isAdmin);
            adminButton.setManaged(isAdmin); // Ha nem admin, a helyet sem foglalja a képernyőn
        }
        if (myTicketsButton != null) {
            boolean isLoggedIn = SessionManager.getCurrentUser() != null;
            myTicketsButton.setVisible(isLoggedIn);
            myTicketsButton.setManaged(isLoggedIn);
        }
        // --- ComboBoxok feltöltése ---
        if (departureComboBox != null) {
            departureComboBox.getItems().addAll("Föld (Terra Központ)", "Hold (Luna Bázis)", "Mars Kolónia Alpha");
        }

        if (passengerTypeComboBox != null) {
            passengerTypeComboBox.getItems().addAll("Teljes árú (Felnőtt)", "Gyermek / Diák", "Nyugdíjas");
        }

        if (destinationComboBox != null) {
            try {
                List<Flight> flights = flightDao.getAllFlights();
                for (Flight flight : flights) {
                    String destination = flight.getDestination().getName();
                    if (!destinationComboBox.getItems().contains(destination)) {
                        destinationComboBox.getItems().add(destination);
                    }
                }
            } catch (SQLException e) {
                System.err.println("Nem sikerült lekérni a célállomásokat: " + e.getMessage());
            }
        }

        // --- Korábbi napok letiltása a naptárban ---
        if (flightDatePicker != null) {
            flightDatePicker.setValue(LocalDate.now());

            flightDatePicker.setDayCellFactory(new Callback<DatePicker, DateCell>() {
                @Override
                public DateCell call(DatePicker param) {
                    return new DateCell() {
                        @Override
                        public void updateItem(LocalDate item, boolean empty) {
                            super.updateItem(item, empty);
                            if (item.isBefore(LocalDate.now())) {
                                setDisable(true);
                                setStyle("-fx-background-color: #ffcccc;"); // halvány piros háttér a múltbeli napoknak
                            }
                        }
                    };
                }
            });
        }
    }

    // --- A Mégse gomb: mindent alaphelyzetbe/üresre állít ---
    @FXML
    private void handleCancel() {
        if (departureComboBox != null) {
            departureComboBox.getSelectionModel().clearSelection();
            departureComboBox.setValue(null);
            departureComboBox.setStyle("");
        }
        if (departureErrorLabel != null) {
            departureErrorLabel.setVisible(false);
            departureErrorLabel.setManaged(false);
        }

        if (destinationComboBox != null) {
            destinationComboBox.getSelectionModel().clearSelection();
            destinationComboBox.setValue(null);
            destinationComboBox.setStyle("");
        }
        if (destinationErrorLabel != null) {
            destinationErrorLabel.setVisible(false);
            destinationErrorLabel.setManaged(false);
        }

        if (passengerTypeComboBox != null) {
            passengerTypeComboBox.getSelectionModel().clearSelection();
            passengerTypeComboBox.setValue(null);
            passengerTypeComboBox.setStyle("");
        }
        if (passengerErrorLabel != null) {
            passengerErrorLabel.setVisible(false);
            passengerErrorLabel.setManaged(false);
        }

        if (flightDatePicker != null) {
            flightDatePicker.setValue(LocalDate.now());
            flightDatePicker.setStyle("");
        }
        if (dateErrorLabel != null) {
            dateErrorLabel.setVisible(false);
            dateErrorLabel.setManaged(false);
        }

        if (classToggleGroup != null && classToggleGroup.getSelectedToggle() != null) {
            classToggleGroup.getSelectedToggle().setSelected(false);
        }
        if (radioContainer != null) {
            radioContainer.setStyle("");
        }
        if (classErrorLabel != null) {
            classErrorLabel.setVisible(false);
            classErrorLabel.setManaged(false);
        }

        System.out.println("Mezők alaphelyzetbe állítva.");
    }

    // --- Járatok keresése gomb eseménykezelője ---
    @FXML
    private void handleSearchFlights() throws IOException {

        // --- 1. Ellenőrzés: Az indulási hely és úticél nem egyezhet meg ---
        if (departureComboBox != null && destinationComboBox != null &&
                departureComboBox.getValue() != null && destinationComboBox.getValue() != null) {

            // Megvizsgáljuk, hogy tartalmazza-e vagy megegyezik-e (pl. "Mars" benne van-e vagy pontos egyezés)
            String dep = departureComboBox.getValue().toLowerCase();
            String dest = destinationComboBox.getValue().toLowerCase();

            if (dep.contains(dest) || dest.contains(dep)) {
                destinationComboBox.setStyle("-fx-background-color: #fff0f0; -fx-border-color: #ff4d4d; -fx-border-width: 1.5px; -fx-border-radius: 4px;");
                if (destinationErrorLabel != null) {
                    destinationErrorLabel.setText("Az indulási hely és az úticél nem egyezhet meg!");
                    destinationErrorLabel.setVisible(true);
                    destinationErrorLabel.setManaged(true);
                }
                return; // Megállítjuk a folyamatot, nem engedjük tovább
            } else {
                destinationComboBox.setStyle("");
                if (destinationErrorLabel != null) {
                    destinationErrorLabel.setVisible(false);
                    destinationErrorLabel.setManaged(false);
                }
            }
        }

        boolean isValid = true;

        // --- Alapvető mezők validálása a továbblépés előtt ---
        if (departureComboBox == null || departureComboBox.getValue() == null || departureComboBox.getValue().trim().isEmpty()) {
            if (departureComboBox != null) {
                departureComboBox.setStyle("-fx-background-color: #fff0f0; -fx-border-color: #ff4d4d; -fx-border-width: 1.5px; -fx-border-radius: 4px;");
            }
            if (departureErrorLabel != null) {
                departureErrorLabel.setVisible(true);
                departureErrorLabel.setManaged(true);
            }
            isValid = false;
        } else {
            departureComboBox.setStyle("");
            if (departureErrorLabel != null) {
                departureErrorLabel.setVisible(false);
                departureErrorLabel.setManaged(false);
            }
        }

        if (destinationComboBox == null || destinationComboBox.getValue() == null || destinationComboBox.getValue().trim().isEmpty()) {
            if (destinationComboBox != null) {
                destinationComboBox.setStyle("-fx-background-color: #fff0f0; -fx-border-color: #ff4d4d; -fx-border-width: 1.5px; -fx-border-radius: 4px;");
            }
            if (destinationErrorLabel != null) {
                destinationErrorLabel.setVisible(true);
                destinationErrorLabel.setManaged(true);
            }
            isValid = false;
        } else {
            if (destinationErrorLabel == null || !destinationErrorLabel.isVisible()) {
                destinationComboBox.setStyle("");
            }
        }

        if (flightDatePicker == null || flightDatePicker.getValue() == null) {
            if (flightDatePicker != null) {
                flightDatePicker.setStyle("-fx-background-color: #fff0f0; -fx-border-color: #ff4d4d; -fx-border-width: 1.5px; -fx-border-radius: 4px;");
            }
            if (dateErrorLabel != null) {
                dateErrorLabel.setVisible(true);
                dateErrorLabel.setManaged(true);
            }
            isValid = false;
        } else {
            flightDatePicker.setStyle("");
            if (dateErrorLabel != null) {
                dateErrorLabel.setVisible(false);
                dateErrorLabel.setManaged(false);
            }
        }

        if (passengerTypeComboBox == null || passengerTypeComboBox.getValue() == null || passengerTypeComboBox.getValue().trim().isEmpty()) {
            if (passengerTypeComboBox != null) {
                passengerTypeComboBox.setStyle("-fx-background-color: #fff0f0; -fx-border-color: #ff4d4d; -fx-border-width: 1.5px; -fx-border-radius: 4px;");
            }
            if (passengerErrorLabel != null) {
                passengerErrorLabel.setVisible(true);
                passengerErrorLabel.setManaged(true);
            }
            isValid = false;
        } else {
            passengerTypeComboBox.setStyle("");
            if (passengerErrorLabel != null) {
                passengerErrorLabel.setVisible(false);
                passengerErrorLabel.setManaged(false);
            }
        }

        if (classToggleGroup == null || classToggleGroup.getSelectedToggle() == null) {
            if (radioContainer != null) {
                radioContainer.setStyle("-fx-background-color: #fff0f0; -fx-border-color: #ff4d4d; -fx-border-width: 1.5px; -fx-border-radius: 4px; -fx-padding: 8px;");
            }
            if (classErrorLabel != null) {
                classErrorLabel.setVisible(true);
                classErrorLabel.setManaged(true);
            }
            isValid = false;
        } else {
            if (radioContainer != null) {
                radioContainer.setStyle("");
            }
            if (classErrorLabel != null) {
                classErrorLabel.setVisible(false);
                classErrorLabel.setManaged(false);
            }
        }

        if (!isValid) {
            return;
        }

        if (model != null) {
            if (departureComboBox != null) model.setDeparture(departureComboBox.getValue());
            if (destinationComboBox != null) model.setDestination(destinationComboBox.getValue());
            if (flightDatePicker != null) model.setFlightDate(flightDatePicker.getValue());
            if (passengerTypeComboBox != null) model.setPassengerType(passengerTypeComboBox.getValue());
            model.setSelectedSeat(null);
        }

        if (economyRadioButton != null && economyRadioButton.isSelected()) {
            if (model != null) model.setSelectedClass("ECONOMY");
            App.setRoot("economy-seats", "Csillagköz - Harmad osztály");
        } else if (businessRadioButton != null && businessRadioButton.isSelected()) {
            if (model != null) model.setSelectedClass("BUSINESS");
            App.setRoot("business-seats", "Csillagköz - Másod osztály");
        } else if (firstClassRadioButton != null && firstClassRadioButton.isSelected()) {
            if (model != null) model.setSelectedClass("FIRST_CLASS");
            App.setRoot("firstclass-seats", "Csillagköz - Első osztály");
        }
    }
}

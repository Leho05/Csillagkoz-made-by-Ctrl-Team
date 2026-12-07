package org.csillagkoz.controller;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.geometry.Side;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.MenuItem;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import org.csillagkoz.App;
import org.csillagkoz.database.FlightDao;
import org.csillagkoz.database.UserDao;
import org.csillagkoz.model.BookingModel;
import org.csillagkoz.model.CartItem;
import org.csillagkoz.model.Flight;
import org.csillagkoz.model.Passenger;
import org.csillagkoz.model.Ticket;
import org.csillagkoz.model.User;
import org.csillagkoz.service.BookingService;
import org.csillagkoz.service.SessionManager;

import java.io.File;
import java.io.IOException;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.Period;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public class PaymentController implements ModelAware {

    private BookingModel model;
    private final FlightDao flightDao = new FlightDao();
    private final BookingService bookingService = new BookingService();
    private final UserDao userDao = new UserDao();
    private final BoardingPassPdfController boardingPassPdfController = new BoardingPassPdfController();

    @FXML private Button errorReportButton;
    @FXML private VBox cartSection;
    @FXML private ListView<CartItem> cartListView;
    @FXML private Label amountLabel;
    @FXML private TextField cardHolderField;
    @FXML private TextField cardNumberField;
    @FXML private TextField expiryField;
    @FXML private PasswordField cvcField;
    @FXML private Label errorLabel;

    // Statikus segédváltozó az ár megjelenítéséhez
    public static double currentAmountToPay = 0;

    @FXML
    private void handleOpenErrorReport() {
        javafx.stage.Window owner = errorReportButton != null && errorReportButton.getScene() != null
                ? errorReportButton.getScene().getWindow()
                : null;
        ErrorReportDialog.show(owner);
    }

    @Override
    public void setModel(BookingModel model) {
        this.model = model;
        refreshCartView();
    }

    @FXML
    public void initialize() {
        amountLabel.setText("Fizetendő összeg: " + String.format("%.0f", currentAmountToPay) + " Ft");

        User currentUser = SessionManager.getCurrentUser();
        if (currentUser != null && currentUser.hasCardData()) {
            setupCardAutofillMenu(currentUser);
        }
    }

    private void refreshCartView() {
        if (cartSection == null || cartListView == null) {
            return;
        }
        if (model != null && !model.getCart().isEmpty()) {
            cartSection.setVisible(true);
            cartSection.setManaged(true);
            cartListView.getItems().setAll(model.getCart());
            currentAmountToPay = model.getTotalPrice();
        } else {
            cartSection.setVisible(false);
            cartSection.setManaged(false);
            cartListView.getItems().clear();
            if (model != null && model.getDestination() == null) {
                currentAmountToPay = 0;
            }
        }
        if (amountLabel != null) {
            amountLabel.setText("Fizetendő összeg: " + String.format("%.0f", currentAmountToPay) + " Ft");
        }
    }

    @FXML
    private void handleRemoveSelected() {
        if (model == null || cartListView == null) {
            return;
        }
        CartItem selected = cartListView.getSelectionModel().getSelectedItem();
        if (selected != null) {
            BoardingPassPdfController.forgetCartItemDetails(selected);
            model.removeFromCart(selected);
            refreshCartView();
        }
    }

    @FXML
    private void handlePayment() {
        clearFieldErrors();

        String holder = cardHolderField.getText().trim();
        // Eltávolítjuk az esetleges szóközöket vagy kötőjeleket a kártyaszámból
        String cardNumber = cardNumberField.getText().replaceAll("[\\s-]", "");
        String expiry = expiryField.getText().trim();
        String cvc = cvcField.getText().trim();

        // 1. Egyszerű formai ellenőrzések (Validáció)
        boolean hasEmpty = false;
        if (holder.isEmpty()) { markFieldError(cardHolderField); hasEmpty = true; }
        if (cardNumber.isEmpty()) { markFieldError(cardNumberField); hasEmpty = true; }
        if (expiry.isEmpty()) { markFieldError(expiryField); hasEmpty = true; }
        if (cvc.isEmpty()) { markFieldError(cvcField); hasEmpty = true; }

        if (hasEmpty) {
            showError("Minden mező kitöltése kötelező!");
            return;
        }

        if (!cardNumber.matches("\\d{16}")) {
            markFieldError(cardNumberField);
            showError("A kártyaszámnak pontosan 16 számjegyből kell állnia!");
            return;
        }

        if (!expiry.matches("(0[1-9]|1[0-2])/\\d{2}")) {
            markFieldError(expiryField);
            showError("A lejárati dátum formátuma HH/ÉÉ legyen (pl. 05/28)!");
            return;
        }

        if (isCardExpired(expiry)) {
            markFieldError(expiryField);
            showError("A megadott bankkártya már lejárt!");
            return;
        }

        if (!cvc.matches("\\d{3}")) {
            markFieldError(cvcField);
            showError("A CVC kódnak pontosan 3 számjegyből kell állnia!");
            return;
        }

        // 2. MENTÉS AZ ADATBÁZISBA TRANZAKCIÓVAL + PDF BESZÁLLÓKÁRTYA GENERÁLÁS
        List<File> generatedPdfs = new ArrayList<>();
        if (!saveBooking(generatedPdfs)) {
            return;
        }

        // 3. Ha minden adat helyes és a mentés is sikeres, sikeres fizetés üzenet
        StringBuilder content = new StringBuilder("Köszönjük a vásárlást, a jegyét rögzítettük a rendszerben.");
        if (!generatedPdfs.isEmpty()) {
            content.append("\n\nElkészült PDF beszállókártya:");
            for (File pdf : generatedPdfs) {
                content.append("\n• ").append(pdf.getPath());
            }
        }

        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Sikeres fizetés");
        alert.setHeaderText("A tranzakció sikeresen megtörtént!");
        alert.setContentText(content.toString());
        alert.showAndWait();

        boardingPassPdfController.openPdfFiles(generatedPdfs);

        // 4. Ha be van jelentkezve, megkérdezzük, hogy mentse-e a kártyaadatokat
        askToSaveCardToProfile(holder, cardNumber, expiry);

        // 5. Visszairányítás a főoldalra
        try {
            App.setRoot("ticket-booking", "Csillagköz - Jegyfoglalás");
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private boolean isCardExpired(String expiry) {
        String[] parts = expiry.split("/");
        int month = Integer.parseInt(parts[0]);
        int year = 2000 + Integer.parseInt(parts[1]);
        return YearMonth.of(year, month).isBefore(YearMonth.now());
    }

    private boolean saveBooking(List<File> generatedPdfs) {
        // Ha a kosárban vannak jegyek, az egész kosarat egyetlen tranzakcióban mentjük el
        if (model != null && !model.getCart().isEmpty()) {
            for (CartItem item : model.getCart()) {
                Passenger p = item.getPassenger();
                if (p != null && p.isMinor()) {
                    String destName = (item.getFlight() != null && item.getFlight().getDestination() != null)
                            ? item.getFlight().getDestination().getName()
                            : null;
                    boolean hasCompanion = model.findAdultCompanionInCart(destName) != null;
                    boolean hasGuardian = (p.getGuardianName() != null && !p.getGuardianName().isEmpty())
                            || (p.getGuardianEmail() != null && !p.getGuardianEmail().isEmpty());
                    if (!hasCompanion && !hasGuardian) {
                        showError("Kiskorú utas (" + p.getName() + ") nem foglalhat felnőtt kísérő vagy törvényes képviselő nélkül!");
                        return false;
                    }
                }
            }

            List<CartItem> cartSnapshot = new ArrayList<>(model.getCart());
            String departureSnapshot = model.getDeparture();

            if (!bookingService.processCartBooking(cartSnapshot)) {
                showError("Nem sikerült rögzíteni a kosárban lévő foglalásokat az adatbázisban!");
                return false;
            }

            long baseId = System.currentTimeMillis();
            int idx = 1;
            for (CartItem item : cartSnapshot) {
                Ticket t = new Ticket(
                        "TKT-" + baseId + "-" + idx++,
                        item.getPassenger(),
                        item.getFlight(),
                        item.getTravelClass(),
                        item.getPrice(),
                        item.getSeatNumber()
                );
                try {
                    generatedPdfs.add(boardingPassPdfController.generateBoardingPass(t, model, departureSnapshot, item));
                } catch (IOException e) {
                    System.err.println("PDF generálási hiba (" + t.getTicketId() + "): " + e.getMessage());
                }
            }

            BoardingPassPdfController.clearCartItemDetails(cartSnapshot);
            model.clearCart();
            model.clearCurrentBooking();
            return true;
        }

        if (model == null || model.getDestination() == null || model.getPassportNumber() == null) {
            showError("Hiányzó foglalási adatok! Kérjük, kezdje újra a foglalást.");
            return false;
        }

        Flight flight;
        try {
            flight = findBookableFlight(model.getDestination());
        } catch (SQLException e) {
            showError("Adatbázis hiba a járat lekérdezésekor!");
            e.printStackTrace();
            return false;
        }

        if (flight == null || !bookingService.canBookFlight(flight) || !"FOGLALHATÓ".equalsIgnoreCase(flight.getStatus())) {
            showError("A kiválasztott célállomásra jelenleg nincs foglalható járat!");
            return false;
        }

        String fullName = ((model.getLastName() != null ? model.getLastName() : "") + " "
                + (model.getFirstName() != null ? model.getFirstName() : "")).trim();
        int age = model.getBirthDate() != null
                ? Period.between(model.getBirthDate(), LocalDate.now()).getYears()
                : 18;

        Passenger passenger = new Passenger(fullName, model.getPassportNumber(), age);
        if (passenger.isMinor()) {
            passenger.setGuardianName(model.getGuardianFullName());
            passenger.setGuardianId(model.getGuardianPassportNumber());
            passenger.setGuardianPhone(model.getGuardianPhone());
            passenger.setGuardianEmail(model.getGuardianEmail());
        }
        String ticketId = "TKT-" + System.currentTimeMillis();
        String travelClass = model.getSelectedClass() != null ? model.getSelectedClass() : "ECONOMY";
        Ticket ticket = new Ticket(ticketId, passenger, flight, travelClass, currentAmountToPay, model.getSelectedSeat());

        String departureSnapshot = model.getDeparture();

        if (!bookingService.processBooking(passenger, ticket, flight, 0)) {
            showError("Nem sikerült rögzíteni a foglalást az adatbázisban!");
            return false;
        }

        try {
            generatedPdfs.add(boardingPassPdfController.generateBoardingPass(ticket, model, departureSnapshot, null));
        } catch (IOException e) {
            System.err.println("PDF generálási hiba (" + ticket.getTicketId() + "): " + e.getMessage());
        }

        model.clearCurrentBooking();
        return true;
    }

    private Flight findBookableFlight(String destinationName) throws SQLException {
        List<Flight> flights = flightDao.getAllFlights();
        for (Flight flight : flights) {
            if (flight.getDestination() != null
                    && destinationName.equalsIgnoreCase(flight.getDestination().getName())
                    && "FOGLALHATÓ".equalsIgnoreCase(flight.getStatus())
                    && flight.getAvailableSeats() > 0) {
                return flight;
            }
        }
        return null;
    }

    @FXML
    private void handleCancel() {
        try {
            if (model != null && model.getDestination() == null) {
                App.setRoot("ticket-booking", "Csillagköz - Jegyfoglalás");
            } else {
                App.setRoot("personal-data", "Csillagköz - Személyes adatok");
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void setupCardAutofillMenu(User user) {
        ContextMenu cardMenu = new ContextMenu();
        String num = user.getCardNumber();
        String last4 = (num != null && num.length() >= 4) ? num.substring(num.length() - 4) : "****";
        MenuItem item = new MenuItem("💳 " + user.getCardHolder() + "  (**** " + last4 + ")");
        item.setOnAction(e -> {
            if (cardHolderField != null) cardHolderField.setText(user.getCardHolder());
            if (cardNumberField != null) cardNumberField.setText(user.getCardNumber());
            if (expiryField != null) expiryField.setText(user.getCardExpiry());
            if (cvcField != null) cvcField.requestFocus();
        });
        cardMenu.getItems().add(item);

        TextField[] fields = {cardHolderField, cardNumberField, expiryField};
        for (TextField field : fields) {
            if (field == null) continue;

            field.setOnMouseClicked(e -> {
                if (field.getText() == null || field.getText().trim().isEmpty()) {
                    showAutofillMenu(cardMenu, field);
                }
            });

            field.focusedProperty().addListener((obs, wasFocused, isFocused) -> {
                if (isFocused && (field.getText() == null || field.getText().trim().isEmpty())) {
                    showAutofillMenu(cardMenu, field);
                } else if (!isFocused) {
                    cardMenu.hide();
                }
            });

            field.textProperty().addListener((obs, oldText, newText) -> {
                if (newText != null && !newText.trim().isEmpty()) {
                    cardMenu.hide();
                }
            });
        }

        Platform.runLater(() -> {
            if (cardHolderField != null && cardHolderField.isFocused()
                    && (cardHolderField.getText() == null || cardHolderField.getText().trim().isEmpty())) {
                showAutofillMenu(cardMenu, cardHolderField);
            }
        });
    }

    private void showAutofillMenu(ContextMenu menu, TextField field) {
        if (field.getScene() != null && field.getScene().getWindow() != null
                && field.getScene().getWindow().isShowing()) {
            menu.show(field, Side.BOTTOM, 0, 2);
        }
    }

    private void askToSaveCardToProfile(String holder, String cardNumber, String expiry) {
        User currentUser = SessionManager.getCurrentUser();
        if (currentUser == null) {
            return;
        }
        boolean changed = !Objects.equals(currentUser.getCardHolder(), holder)
                || !Objects.equals(currentUser.getCardNumber(), cardNumber)
                || !Objects.equals(currentUser.getCardExpiry(), expiry);
        if (!changed) {
            return;
        }

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Kártyaadatok mentése");
        confirm.setHeaderText("Kártyaadatok mentése a fiókhoz");
        confirm.setContentText("Szeretnéd elmenteni ezt a kártyát (CVC nélkül) a későbbi fizetésekhez?");

        ButtonType yesBtn = new ButtonType("Igen");
        ButtonType noBtn = new ButtonType("Nem");
        confirm.getButtonTypes().setAll(yesBtn, noBtn);

        Optional<ButtonType> result = confirm.showAndWait();
        if (result.isPresent() && result.get() == yesBtn) {
            currentUser.setCardHolder(holder);
            currentUser.setCardNumber(cardNumber);
            currentUser.setCardExpiry(expiry);
            try {
                userDao.saveCardData(currentUser);
            } catch (SQLException e) {
                System.err.println("Nem sikerült elmenteni a kártyaadatokat: " + e.getMessage());
            }
        }
    }

    private void clearFieldErrors() {
        errorLabel.setVisible(false);
        TextField[] fields = {cardHolderField, cardNumberField, expiryField, cvcField};
        for (TextField field : fields) {
            if (field != null) {
                field.setStyle("");
            }
        }
    }

    private void markFieldError(TextField field) {
        if (field != null) {
            field.setStyle("-fx-border-color: #ff4d4d; -fx-border-width: 1.5px; -fx-border-radius: 4px; -fx-background-color: #fff0f0;");
        }
    }

    private void showError(String message) {
        errorLabel.setStyle("-fx-text-fill: #ff4d4d; -fx-font-weight: bold;");
        errorLabel.setText(message);
        errorLabel.setVisible(true);
    }
}
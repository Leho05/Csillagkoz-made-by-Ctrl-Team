package org.csillagkoz.controller;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import org.csillagkoz.App;
import org.csillagkoz.database.FlightDao;
import org.csillagkoz.model.BookingModel;
import org.csillagkoz.model.CartItem;
import org.csillagkoz.model.Flight;
import org.csillagkoz.model.Passenger;
import org.csillagkoz.service.BookingService;

import java.io.IOException;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.Period;
import java.util.List;

public class GuardianDataController implements ModelAware {

    public static boolean addToCartAfterGuardian = false;

    private BookingModel model;
    private String selectedIdType = "PASSPORT";
    private final FlightDao flightDao = new FlightDao();
    private final BookingService bookingService = new BookingService();

    @FXML
    private Button errorReportButton;

    @FXML
    private TextField fullNameField;

    @FXML
    private Label fullNameErrorLabel;

    @FXML
    private Button passportTypeBtn;

    @FXML
    private Button idCardTypeBtn;

    @FXML
    private TextField passportField;

    @FXML
    private Label passportErrorLabel;

    @FXML
    private TextField phoneField;

    @FXML
    private Label phoneErrorLabel;

    @FXML
    private TextField emailField;

    @FXML
    private Label emailErrorLabel;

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
        if (model != null) {
            if ("IDCARD".equalsIgnoreCase(model.getGuardianIdType())) {
                handleSelectIdCard();
            } else {
                handleSelectPassport();
            }
            if (fullNameField != null && model.getGuardianFullName() != null) {
                fullNameField.setText(model.getGuardianFullName());
            }
            if (passportField != null && model.getGuardianPassportNumber() != null) {
                passportField.setText(model.getGuardianPassportNumber());
            }
            if (phoneField != null && model.getGuardianPhone() != null) {
                phoneField.setText(model.getGuardianPhone());
            }
            if (emailField != null && model.getGuardianEmail() != null) {
                emailField.setText(model.getGuardianEmail());
            }
        }
    }

    private void saveInputToModel() {
        if (model == null) return;
        model.setGuardianIdType(selectedIdType);
        if (fullNameField != null && fullNameField.getText() != null) {
            model.setGuardianFullName(fullNameField.getText().trim());
        }
        if (passportField != null && passportField.getText() != null) {
            model.setGuardianPassportNumber(passportField.getText().trim().toUpperCase());
        }
        if (phoneField != null && phoneField.getText() != null) {
            model.setGuardianPhone(phoneField.getText().trim());
        }
        if (emailField != null && emailField.getText() != null) {
            model.setGuardianEmail(emailField.getText().trim());
        }
    }

    @FXML
    private void handleSelectPassport() {
        selectedIdType = "PASSPORT";
        passportTypeBtn.setStyle("-fx-background-color: #0056b3; -fx-text-fill: white;");
        idCardTypeBtn.setStyle("-fx-background-color: #e0e0e0; -fx-text-fill: black;");
        passportField.setPromptText("Pl. AB123456 (2 betű, 6 szám)");
    }

    @FXML
    private void handleSelectIdCard() {
        selectedIdType = "IDCARD";
        idCardTypeBtn.setStyle("-fx-background-color: #0056b3; -fx-text-fill: white;");
        passportTypeBtn.setStyle("-fx-background-color: #e0e0e0; -fx-text-fill: black;");
        passportField.setPromptText("Pl. 123456AB (6 szám, 2 betű)");
    }

    @FXML
    private void handleBack() throws IOException {
        saveInputToModel();
        App.setRoot("personal-data", "Csillagköz - Személyes adatok");
    }

    @FXML
    private void handleFinalize() {
        if (!validateInputs()) {
            return;
        }
        saveInputToModel();

        String guardianName = fullNameField.getText().trim();
        String guardianDocNumber = passportField.getText().trim().toUpperCase();
        String guardianPhone = phoneField.getText().trim();
        String guardianEmail = emailField.getText().trim();

        System.out.println("Törvényes képviselő adatai rögzítve (" + selectedIdType + "): "
                + guardianName + " | " + guardianDocNumber + " | " + guardianPhone + " | " + guardianEmail);

        if (addToCartAfterGuardian) {
            completeAddToCart();
        } else {
            completeDirectFinalize();
        }
    }

    private boolean validateInputs() {
        clearFieldError(fullNameField, fullNameErrorLabel);
        clearFieldError(passportField, passportErrorLabel);
        clearFieldError(phoneField, phoneErrorLabel);
        clearFieldError(emailField, emailErrorLabel);

        boolean hasError = false;

        if (fullNameField == null || fullNameField.getText().trim().isEmpty()) {
            setFieldError(fullNameField, fullNameErrorLabel, "* A mező kitöltése kötelező");
            hasError = true;
        } else if (!isValidFullName(fullNameField.getText())) {
            setFieldError(fullNameField, fullNameErrorLabel, "Helytelen formátum! (Pl. Kovács János)");
            hasError = true;
        }

        if (passportField == null || passportField.getText().trim().isEmpty()) {
            setFieldError(passportField, passportErrorLabel, "* A mező kitöltése kötelező");
            hasError = true;
        } else if (!isValidDocumentNumber(passportField.getText())) {
            String hint = "PASSPORT".equals(selectedIdType)
                    ? "Helytelen formátum! (Pl. AB123456)"
                    : "Helytelen formátum! (Pl. 123456AB)";
            setFieldError(passportField, passportErrorLabel, hint);
            hasError = true;
        }

        if (phoneField == null || phoneField.getText().trim().isEmpty()) {
            setFieldError(phoneField, phoneErrorLabel, "* A mező kitöltése kötelező");
            hasError = true;
        } else if (!isValidPhone(phoneField.getText())) {
            setFieldError(phoneField, phoneErrorLabel, "Helytelen formátum! (Pl. +3630... vagy 0630...)");
            hasError = true;
        }

        if (emailField == null || emailField.getText().trim().isEmpty()) {
            setFieldError(emailField, emailErrorLabel, "* A mező kitöltése kötelező");
            hasError = true;
        } else if (!isValidEmail(emailField.getText())) {
            setFieldError(emailField, emailErrorLabel, "Helytelen formátum! (Pl. nev@domain.com)");
            hasError = true;
        }

        return !hasError;
    }

    private void setFieldError(TextField field, Label label, String message) {
        if (field != null) {
            field.setStyle("-fx-border-color: #ff4d4d; -fx-background-color: #fff0f0;");
        }
        if (label != null) {
            label.setText(message);
            label.setVisible(true);
        }
    }

    private void clearFieldError(TextField field, Label label) {
        if (field != null) {
            field.setStyle("");
        }
        if (label != null) {
            label.setVisible(false);
        }
    }

    private boolean isValidFullName(String name) {
        if (name == null || name.trim().isEmpty()) {
            return false;
        }
        String trimmed = name.trim();
        if (!trimmed.contains(" ") || !trimmed.matches("^[\\p{L}\\s-]+$")) {
            return false;
        }
        String[] words = trimmed.split("[\\s-]+");
        for (String word : words) {
            if (word.isEmpty()) {
                continue;
            }
            if (!Character.isUpperCase(word.charAt(0))) {
                return false;
            }
            for (int i = 1; i < word.length(); i++) {
                if (!Character.isLowerCase(word.charAt(i))) {
                    return false;
                }
            }
        }
        return true;
    }

    private boolean isValidDocumentNumber(String docNumber) {
        if (docNumber == null) {
            return false;
        }
        String upper = docNumber.trim().toUpperCase();
        if ("PASSPORT".equals(selectedIdType)) {
            return upper.matches("^[A-Z]{2}[0-9]{6}$");
        }
        return upper.matches("^[0-9]{6}[A-Z]{2}$");
    }

    private boolean isValidPhone(String phone) {
        if (phone == null || phone.trim().isEmpty()) {
            return false;
        }
        return phone.trim().matches("^(\\+\\d{8,15}|0\\d{8,14})$");
    }

    private boolean isValidEmail(String email) {
        if (email == null || email.trim().isEmpty()) {
            return false;
        }
        String trimmed = email.trim();
        long atCount = trimmed.chars().filter(ch -> ch == '@').count();
        return atCount == 1 && trimmed.matches("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    }

    private void completeAddToCart() {
        if (model == null) {
            return;
        }
        try {
            Flight flight = findFlightForDestination(model.getDestination());
            if (flight == null) {
                setFieldError(fullNameField, fullNameErrorLabel, "Nem található járat a kiválasztott célállomásra!");
                return;
            }

            String fullName = (model.getLastName() + " " + model.getFirstName()).trim();
            int age = Period.between(model.getBirthDate(), LocalDate.now()).getYears();
            Passenger passenger = new Passenger(fullName, model.getPassportNumber(), age);
            passenger.setGuardianName(model.getGuardianFullName());
            passenger.setGuardianId(model.getGuardianPassportNumber());
            passenger.setGuardianPhone(model.getGuardianPhone());
            passenger.setGuardianEmail(model.getGuardianEmail());
            String travelClass = model.getSelectedClass() != null ? model.getSelectedClass() : "ECONOMY";
            double price = calculateFinalPrice();

            CartItem item = new CartItem(flight, passenger, travelClass, model.getSelectedSeat(), price);
            BoardingPassPdfController.rememberCartItemDetails(item, model.getDeparture(), model.getPassengerType(),
                    model.getEmail(), model.getPhone());
            model.addToCart(item);
            model.clearCurrentBooking();

            App.setRoot("ticket-booking", "Csillagköz - Jegyfoglalás");
        } catch (SQLException | IOException e) {
            System.err.println("Hiba a kosárba tételkor: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private void completeDirectFinalize() {
        PaymentController.currentAmountToPay = calculateFinalPrice();
        try {
            App.setRoot("payment", "Csillagköz - Fizetés");
        } catch (IOException e) {
            System.err.println("Hiba a fizetési ablak betöltésekor: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private double calculateFinalPrice() {
        double fallbackPrice = 150000;
        if (model == null || model.getDestination() == null) {
            return fallbackPrice;
        }
        try {
            Flight flight = findFlightForDestination(model.getDestination());
            if (flight != null) {
                String passengerTypeCode = mapPassengerType(model.getPassengerType(), model.getBirthDate());
                return bookingService.calculateTicketPrice(
                        flight,
                        model.getSelectedClass(),
                        passengerTypeCode,
                        model.getBirthDate()
                );
            }
        } catch (SQLException e) {
            System.err.println("Nem sikerült lekérni a járat árát: " + e.getMessage());
        }
        return fallbackPrice;
    }

    private Flight findFlightForDestination(String destinationName) throws SQLException {
        List<Flight> flights = flightDao.getAllFlights();
        Flight fallback = null;
        for (Flight flight : flights) {
            if (flight.getDestination() != null
                    && destinationName.equalsIgnoreCase(flight.getDestination().getName())) {
                if ("FOGLALHATÓ".equalsIgnoreCase(flight.getStatus()) && flight.getAvailableSeats() > 0) {
                    return flight;
                }
                if (fallback == null) {
                    fallback = flight;
                }
            }
        }
        return fallback;
    }

    private String mapPassengerType(String uiPassengerType, LocalDate birthDate) {
        if (uiPassengerType == null) {
            return "ADULT";
        }
        String lower = uiPassengerType.toLowerCase();
        if (lower.contains("gyermek") || lower.contains("diák")) {
            return bookingService.isChild(birthDate) ? "CHILD" : "STUDENT";
        }
        if (lower.contains("nyugdíjas")) {
            return "SENIOR";
        }
        return "ADULT";
    }
}

package org.csillagkoz.controller;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.geometry.Side;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.DateCell;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.MenuItem;
import javafx.scene.control.TextField;
import javafx.util.StringConverter;
import org.csillagkoz.App;
import org.csillagkoz.database.FlightDao;
import org.csillagkoz.database.UserDao;
import org.csillagkoz.model.BookingModel;
import org.csillagkoz.model.CartItem;
import org.csillagkoz.model.Flight;
import org.csillagkoz.model.Passenger;
import org.csillagkoz.model.User;
import org.csillagkoz.service.BookingService;
import org.csillagkoz.service.SessionManager;

import java.io.IOException;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.Period;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public class PersonalDataController implements ModelAware {

    private BookingModel model;
    private String selectedIdType = "PASSPORT"; // Alapértelmezett az útlevél
    private final FlightDao flightDao = new FlightDao();
    private final BookingService bookingService = new BookingService();
    private final UserDao userDao = new UserDao();

    @FXML
    private Button errorReportButton;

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

        if (model != null && model.getLastName() != null) {
            if (lastNameField != null) lastNameField.setText(model.getLastName());
            if (firstNameField != null) firstNameField.setText(model.getFirstName());
            if (birthDatePicker != null) birthDatePicker.setValue(model.getBirthDate());
            if (passportField != null) passportField.setText(model.getPassportNumber());
            if (emailField != null) emailField.setText(model.getEmail());
            if (phoneField != null) phoneField.setText(model.getPhone());
            updateMinorFieldHints();
            return;
        }

        updateMinorFieldHints();

        User currentUser = SessionManager.getCurrentUser();
        if (currentUser != null && currentUser.hasPersonalData()) {
            setupAutofillMenu(currentUser);
        }
    }

    @FXML
    private TextField lastNameField;
    @FXML
    private Label lastNameErrorLabel;

    @FXML
    private TextField firstNameField;
    @FXML
    private Label firstNameErrorLabel;

    @FXML
    private DatePicker birthDatePicker;
    @FXML
    private Label birthDateErrorLabel;

    @FXML
    private Button passportTypeBtn;
    @FXML
    private Button idCardTypeBtn;

    @FXML
    private TextField passportField;
    @FXML
    private Label passportErrorLabel;

    @FXML
    private TextField emailField;
    @FXML
    private Label emailErrorLabel;

    @FXML
    private TextField phoneField;
    @FXML
    private Label phoneErrorLabel;

    @FXML
    private void initialize() {
        if (birthDatePicker != null) {
            configureBirthDatePicker();
            birthDatePicker.valueProperty().addListener((obs, oldDate, newDate) -> updateMinorFieldHints());

            birthDatePicker.setDayCellFactory(picker -> new DateCell() {
                @Override
                public void updateItem(LocalDate date, boolean empty) {
                    super.updateItem(date, empty);
                    if (empty || date == null) {
                        setDisable(false);
                        setStyle("");
                    } else if (date.isAfter(LocalDate.now())) {
                        setDisable(true);
                        setStyle("-fx-background-color: #ffcccc;");
                    } else {
                        setDisable(false);
                        setStyle("");
                    }
                }
            });
        }
    }

    private void configureBirthDatePicker() {
        DateTimeFormatter displayFormatter = DateTimeFormatter.ofPattern("yyyy. MM. dd.");
        birthDatePicker.setConverter(new StringConverter<LocalDate>() {
            @Override
            public String toString(LocalDate date) {
                return date != null ? displayFormatter.format(date) : "";
            }

            @Override
            public LocalDate fromString(String text) {
                return parseBirthDate(text);
            }
        });

        birthDatePicker.getEditor().textProperty().addListener((obs, oldText, newText) -> {
            if (newText == null || newText.trim().isEmpty()) {
                if (birthDatePicker.getValue() != null) {
                    birthDatePicker.setValue(null);
                }
                return;
            }
            LocalDate parsed = parseBirthDate(newText);
            if (parsed != null && !parsed.equals(birthDatePicker.getValue())) {
                birthDatePicker.setValue(parsed);
            }
        });

        birthDatePicker.focusedProperty().addListener((obs, wasFocused, isFocused) -> {
            if (!isFocused) {
                LocalDate parsed = parseBirthDate(birthDatePicker.getEditor().getText());
                if (parsed != null && !parsed.equals(birthDatePicker.getValue())) {
                    birthDatePicker.setValue(parsed);
                }
            }
        });
    }

    private LocalDate parseBirthDate(String text) {
        if (text == null || text.trim().isEmpty()) {
            return null;
        }
        String trimmed = text.trim();
        DateTimeFormatter[] formatters = {
                DateTimeFormatter.ofPattern("yyyy. MM. dd."),
                DateTimeFormatter.ofPattern("yyyy. MM. dd"),
                DateTimeFormatter.ofPattern("yyyy.MM.dd."),
                DateTimeFormatter.ofPattern("yyyy.MM.dd"),
                DateTimeFormatter.ISO_LOCAL_DATE
        };
        for (DateTimeFormatter formatter : formatters) {
            try {
                return LocalDate.parse(trimmed, formatter);
            } catch (DateTimeParseException ignored) {
                // Tovább próbálkozunk a következő dátumformátummal.
            }
        }
        return null;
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

    private void clearErrors() {
        String defaultStyle = "";
        lastNameField.setStyle(defaultStyle);
        lastNameErrorLabel.setVisible(false);

        firstNameField.setStyle(defaultStyle);
        firstNameErrorLabel.setVisible(false);

        birthDatePicker.setStyle(defaultStyle);
        birthDateErrorLabel.setVisible(false);

        passportField.setStyle(defaultStyle);
        passportErrorLabel.setVisible(false);

        emailField.setStyle(defaultStyle);
        emailErrorLabel.setVisible(false);

        phoneField.setStyle(defaultStyle);
        phoneErrorLabel.setVisible(false);
    }

    private void setError(TextField field, Label label, String message) {
        field.setStyle("-fx-border-color: #ff4d4d; -fx-background-color: #fff0f0;");
        label.setText(message);
        label.setVisible(true);
    }

    private void setDatePickerError(DatePicker datePicker, Label label, String message) {
        datePicker.setStyle("-fx-border-color: #ff4d4d; -fx-background-color: #fff0f0;");
        label.setText(message);
        label.setVisible(true);
    }

    private void saveInputToModel() {
        if (model != null) {
            if (lastNameField != null && lastNameField.getText() != null) {
                model.setLastName(lastNameField.getText().trim());
            }
            if (firstNameField != null && firstNameField.getText() != null) {
                model.setFirstName(firstNameField.getText().trim());
            }
            if (birthDatePicker != null) {
                model.setBirthDate(birthDatePicker.getValue());
            }
            if (passportField != null && passportField.getText() != null) {
                model.setPassportNumber(passportField.getText().trim().toUpperCase());
            }
            if (emailField != null && emailField.getText() != null) {
                model.setEmail(emailField.getText().trim());
            }
            if (phoneField != null && phoneField.getText() != null) {
                model.setPhone(phoneField.getText().trim());
            }
        }
    }

    private void updateMinorFieldHints() {
        boolean minor = (birthDatePicker != null && birthDatePicker.getValue() != null)
                ? isUnder18()
                : isChildTicketSelected();
        if (emailField != null) {
            emailField.setPromptText(minor ? "Opcionális (18 év alatt)" : "pelda@email.com");
        }
        if (phoneField != null) {
            phoneField.setPromptText(minor ? "Opcionális (18 év alatt)" : "+36 30 123 4567");
        }
    }

    private boolean isChildTicketSelected() {
        return model != null
                && model.getPassengerType() != null
                && model.getPassengerType().toLowerCase().contains("gyermek");
    }

    private boolean isUnder18() {
        if (birthDatePicker == null || birthDatePicker.getValue() == null) {
            return false;
        }
        return Period.between(birthDatePicker.getValue(), LocalDate.now()).getYears() < 18;
    }

    @FXML
    private void handleBack() throws IOException {
        saveInputToModel();
        String targetView;
        String targetTitle;

        if (model != null && model.getPreviousView() != null) {
            targetView = model.getPreviousView();
        } else {
            targetView = "ticket-booking";
        }

        if ("economy-seats".equals(targetView)) {
            targetTitle = "Csillagköz - Harmad osztály";
        } else if ("business-seats".equals(targetView)) {
            targetTitle = "Csillagköz - Másod osztály";
        } else if ("firstclass-seats".equals(targetView)) {
            targetTitle = "Csillagköz - Első osztály";
        } else {
            targetTitle = "Csillagköz - Jegyfoglalás";
        }

        App.setRoot(targetView, targetTitle);
    }

    private boolean resolveGuardianIfMinor(boolean addToCartAfter) {
        if (!isUnder18() || model == null) {
            return true;
        }

        Passenger companion = model.findAdultCompanionInCart(model.getDestination());
        if (companion != null) {
            model.setGuardianFullName(companion.getName());
            model.setGuardianPassportNumber(companion.getGalacticId());
            return true;
        }

        User currentUser = SessionManager.getCurrentUser();
        if (currentUser != null && currentUser.hasPersonalData()) {
            String fullName = (currentUser.getLastName() + " " + currentUser.getFirstName()).trim();
            model.setGuardianFullName(fullName);
            model.setGuardianIdType(currentUser.getIdType() != null && !currentUser.getIdType().isEmpty()
                    ? currentUser.getIdType() : "PASSPORT");
            model.setGuardianPassportNumber(currentUser.getPassportNumber() != null
                    ? currentUser.getPassportNumber() : "");
            model.setGuardianPhone(currentUser.getPhone());
            model.setGuardianEmail(currentUser.getEmail());
            return true;
        }

        try {
            GuardianDataController.addToCartAfterGuardian = addToCartAfter;
            App.setRoot("guardian-data", "Csillagköz - Törvényes képviselő adatai");
        } catch (IOException e) {
            System.err.println("Hiba a törvényes képviselő ablak betöltésekor: " + e.getMessage());
            e.printStackTrace();
        }
        return false;
    }

    @FXML
    private void handleAddToCart() {
        if (!validateAndSaveInputs()) {
            return;
        }
        if (model == null) {
            return;
        }

        if (!resolveGuardianIfMinor(true)) {
            return;
        }

        try {
            Flight flight = findFlightForDestination(model.getDestination());
            if (flight == null) {
                setError(lastNameField, lastNameErrorLabel, "Nem található járat a kiválasztott célállomásra!");
                return;
            }

            String fullName = (model.getLastName() + " " + model.getFirstName()).trim();
            int age = Period.between(model.getBirthDate(), LocalDate.now()).getYears();
            Passenger passenger = new Passenger(fullName, model.getPassportNumber(), age);
            if (passenger.isMinor() && model.getGuardianFullName() != null) {
                passenger.setGuardianName(model.getGuardianFullName());
                passenger.setGuardianId(model.getGuardianPassportNumber());
                passenger.setGuardianPhone(model.getGuardianPhone());
                passenger.setGuardianEmail(model.getGuardianEmail());
            }
            String travelClass = model.getSelectedClass() != null ? model.getSelectedClass() : "ECONOMY";
            double price = calculateFinalPrice();
            CartItem cartItem = new CartItem(flight, passenger, travelClass, model.getSelectedSeat(), price);

            // Eltároljuk a kosárelemhez tartozó extra adatokat a clearCurrentBooking() előtt
            BoardingPassPdfController.rememberCartItemDetails(
                    cartItem,
                    model.getDeparture(),
                    model.getPassengerType(),
                    model.getEmail(),
                    model.getPhone()
            );

            model.addToCart(cartItem);
            model.clearCurrentBooking();

            App.setRoot("ticket-booking", "Csillagköz - Jegyfoglalás");
        } catch (SQLException | IOException e) {
            System.err.println("Hiba a kosárba tételkor: " + e.getMessage());
            e.printStackTrace();
        }
    }

    @FXML
    private void handleFinalize() {
        if (!validateAndSaveInputs()) {
            return;
        }

        if (!resolveGuardianIfMinor(false)) {
            return;
        }

        System.out.println("A jegy vásárlása sikeresen megtörtént!");
        if (model != null) {
            System.out.println("Utas: " + model.getLastName() + " " + model.getFirstName());
            System.out.println("E-mail: " + model.getEmail());
            System.out.println("Telefon szám: " + model.getPhone());
            System.out.println("Úti cél: " + model.getDestination() + " (" + model.getSelectedClass() + ")");
        }
        double finalPrice = calculateFinalPrice();
        PaymentController.currentAmountToPay = finalPrice;

        try {
            App.setRoot("payment", "Csillagköz - Fizetés");
        } catch (IOException e) {
            System.err.println("Hiba a fizetési ablak betöltésekor: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private boolean validateAndSaveInputs() {
        clearErrors();
        boolean hasError = false;

        if (lastNameField == null || lastNameField.getText().trim().isEmpty()) {
            setError(lastNameField, lastNameErrorLabel, "* A mező kitöltése kötelező");
            hasError = true;
        }
        if (firstNameField == null || firstNameField.getText().trim().isEmpty()) {
            setError(firstNameField, firstNameErrorLabel, "* A mező kitöltése kötelező");
            hasError = true;
        }
        if (birthDatePicker == null || birthDatePicker.getValue() == null) {
            setDatePickerError(birthDatePicker, birthDateErrorLabel, "* A születési dátum megadása kötelező");
            hasError = true;
        }
        if (passportField == null || passportField.getText().trim().isEmpty()) {
            setError(passportField, passportErrorLabel, "* A mező kitöltése kötelező");
            hasError = true;
        }
        if (!isUnder18() && (emailField == null || emailField.getText().trim().isEmpty())) {
            setError(emailField, emailErrorLabel, "* A mező kitöltése kötelező");
            hasError = true;
        }
        if (!isUnder18() && (phoneField == null || phoneField.getText().trim().isEmpty())) {
            setError(phoneField, phoneErrorLabel, "* A mező kitöltése kötelező");
            hasError = true;
        }

        java.util.function.Predicate<String> isValidNameFormat = name -> {
            if (name == null || name.trim().isEmpty()) return false;
            String trimmed = name.trim();
            if (!trimmed.matches("^[\\p{L}\\s-]+$")) return false;

            String[] words = trimmed.split("[\\s-]+");
            for (String word : words) {
                if (word.isEmpty()) continue;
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
        };

        if (lastNameField != null && lastNameField.getText() != null && !lastNameField.getText().trim().isEmpty()) {
            if (!isValidNameFormat.test(lastNameField.getText())) {
                setError(lastNameField, lastNameErrorLabel, "Helytelen formátum! (Pl. Kovács)");
                hasError = true;
            }
        }

        if (firstNameField != null && firstNameField.getText() != null && !firstNameField.getText().trim().isEmpty()) {
            if (!isValidNameFormat.test(firstNameField.getText())) {
                setError(firstNameField, firstNameErrorLabel, "Helytelen formátum! (Pl. János)");
                hasError = true;
            }
        }

        if (emailField != null && emailField.getText() != null && !emailField.getText().trim().isEmpty()) {
            String email = emailField.getText().trim();
            long atCount = email.chars().filter(ch -> ch == '@').count();
            if (atCount != 1 || !email.matches("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")) {
                setError(emailField, emailErrorLabel, "Helytelen formátum! (Pl. nev@domain.com)");
                hasError = true;
            }
        }

        if (phoneField != null && phoneField.getText() != null && !phoneField.getText().trim().isEmpty()) {
            String phone = phoneField.getText().trim();
            if (!phone.matches("^(\\+\\d{8,15}|0\\d{8,14})$")) {
                setError(phoneField, phoneErrorLabel, "Helytelen formátum! (Pl. +3630... vagy 0630...)");
                hasError = true;
            }
        }

        if (passportField != null && passportField.getText() != null && !passportField.getText().trim().isEmpty()) {
            String passport = passportField.getText().trim().toUpperCase();
            boolean isValidId = false;
            String expectedPatternMsg = "";

            if ("PASSPORT".equals(selectedIdType)) {
                isValidId = passport.matches("^[A-Z]{2}[0-9]{6}$");
                expectedPatternMsg = "Helytelen formátum! (Pl. AB123456)";
            } else {
                isValidId = passport.matches("^[0-9]{6}[A-Z]{2}$");
                expectedPatternMsg = "Helytelen formátum! (Pl. 123456AB)";
            }

            if (!isValidId) {
                setError(passportField, passportErrorLabel, expectedPatternMsg);
                hasError = true;
            }
        }

        if (hasError) {
            return false;
        }

        saveInputToModel();
        askToSaveToProfile();
        return true;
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

    private void setupAutofillMenu(User user) {
        ContextMenu autofillMenu = new ContextMenu();
        String docSuffix = (user.getPassportNumber() != null && !user.getPassportNumber().isEmpty())
                ? "  (" + user.getPassportNumber() + ")"
                : "";
        MenuItem item = new MenuItem("👤 " + user.getLastName() + " " + user.getFirstName() + docSuffix);
        item.setOnAction(e -> fillFieldsFromUser(user));
        autofillMenu.getItems().add(item);

        TextField[] fields = {lastNameField, firstNameField, passportField, emailField, phoneField};
        for (TextField field : fields) {
            if (field == null) continue;

            field.setOnMouseClicked(e -> {
                if (field.getText() == null || field.getText().trim().isEmpty()) {
                    showAutofillMenu(autofillMenu, field);
                }
            });

            field.focusedProperty().addListener((obs, wasFocused, isFocused) -> {
                if (isFocused && (field.getText() == null || field.getText().trim().isEmpty())) {
                    showAutofillMenu(autofillMenu, field);
                } else if (!isFocused) {
                    autofillMenu.hide();
                }
            });

            field.textProperty().addListener((obs, oldText, newText) -> {
                if (newText != null && !newText.trim().isEmpty()) {
                    autofillMenu.hide();
                }
            });
        }

        Platform.runLater(() -> {
            if (lastNameField != null && lastNameField.isFocused()
                    && (lastNameField.getText() == null || lastNameField.getText().trim().isEmpty())) {
                showAutofillMenu(autofillMenu, lastNameField);
            }
        });
    }

    private void showAutofillMenu(ContextMenu menu, TextField field) {
        if (field.getScene() != null && field.getScene().getWindow() != null
                && field.getScene().getWindow().isShowing()) {
            menu.show(field, Side.BOTTOM, 0, 2);
        }
    }

    private void fillFieldsFromUser(User user) {
        if (lastNameField != null && user.getLastName() != null) lastNameField.setText(user.getLastName());
        if (firstNameField != null && user.getFirstName() != null) firstNameField.setText(user.getFirstName());
        if (birthDatePicker != null && user.getBirthDate() != null && !user.getBirthDate().isEmpty()) {
            birthDatePicker.setValue(LocalDate.parse(user.getBirthDate()));
        }
        if ("IDCARD".equalsIgnoreCase(user.getIdType())) {
            handleSelectIdCard();
        } else {
            handleSelectPassport();
        }
        if (passportField != null && user.getPassportNumber() != null) passportField.setText(user.getPassportNumber());
        if (emailField != null && user.getEmail() != null) emailField.setText(user.getEmail());
        if (phoneField != null && user.getPhone() != null) phoneField.setText(user.getPhone());
    }

    private void askToSaveToProfile() {
        User currentUser = SessionManager.getCurrentUser();
        if (currentUser == null || isUnder18() || !hasProfileDataChanged(currentUser)) {
            return;
        }

        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Adatok mentése");
        alert.setHeaderText("Személyes adatok mentése a fiókhoz");
        alert.setContentText("Szeretnéd elmenteni ezeket a személyes adatokat a felhasználói fiókodhoz a következő foglalásokhoz?");

        ButtonType yesBtn = new ButtonType("Igen");
        ButtonType noBtn = new ButtonType("Nem");
        alert.getButtonTypes().setAll(yesBtn, noBtn);

        Optional<ButtonType> result = alert.showAndWait();
        if (result.isPresent() && result.get() == yesBtn) {
            currentUser.setLastName(lastNameField.getText().trim());
            currentUser.setFirstName(firstNameField.getText().trim());
            currentUser.setBirthDate(birthDatePicker.getValue().toString());
            currentUser.setIdType(selectedIdType);
            currentUser.setPassportNumber(passportField.getText().trim().toUpperCase());
            currentUser.setEmail(emailField.getText().trim());
            currentUser.setPhone(phoneField.getText().trim());

            try {
                userDao.savePersonalData(currentUser);
            } catch (SQLException e) {
                System.err.println("Nem sikerült elmenteni a felhasználó adatait: " + e.getMessage());
            }
        }
    }

    private boolean hasProfileDataChanged(User user) {
        String birthStr = birthDatePicker.getValue() != null ? birthDatePicker.getValue().toString() : "";
        return !Objects.equals(user.getLastName(), lastNameField.getText().trim())
                || !Objects.equals(user.getFirstName(), firstNameField.getText().trim())
                || !Objects.equals(user.getBirthDate(), birthStr)
                || !Objects.equals(user.getIdType(), selectedIdType)
                || !Objects.equals(user.getPassportNumber(), passportField.getText().trim().toUpperCase())
                || !Objects.equals(user.getEmail(), emailField.getText().trim())
                || !Objects.equals(user.getPhone(), phoneField.getText().trim());
    }
}
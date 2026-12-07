package org.csillagkoz.controller;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.DateCell;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import org.csillagkoz.App;
import org.csillagkoz.database.UserDao;
import org.csillagkoz.model.User;
import org.csillagkoz.service.SessionManager;

import java.io.IOException;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.Period;

public class LoginController {

    private enum AuthMode {
        USER_LOGIN,
        ADMIN_LOGIN,
        REGISTER
    }

    @FXML private VBox choiceBox;
    @FXML private VBox credentialsBox;
    @FXML private VBox registerFieldsBox;
    @FXML private Label subtitleLabel;
    @FXML private Label modeTitleLabel;
    @FXML private TextField usernameField;
    @FXML private PasswordField passwordField;
    @FXML private TextField regLastNameField;
    @FXML private TextField regFirstNameField;
    @FXML private DatePicker regBirthDatePicker;
    @FXML private Label errorLabel;
    @FXML private Button submitButton;
    @FXML private Button errorReportButton;

    private final UserDao userDao = new UserDao();
    private AuthMode currentMode = AuthMode.USER_LOGIN;

    @FXML
    private void initialize() {
        if (regBirthDatePicker != null) {
            regBirthDatePicker.setDayCellFactory(picker -> new DateCell() {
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

    @FXML
    private void handleOpenErrorReport() {
        javafx.stage.Window owner = errorReportButton != null && errorReportButton.getScene() != null
                ? errorReportButton.getScene().getWindow()
                : null;
        ErrorReportDialog.show(owner);
    }

    @FXML
    private void showUserLogin() {
        switchToForm(AuthMode.USER_LOGIN,
                "Felhasználói bejelentkezés",
                "Adja meg felhasználónevét és jelszavát.",
                "Belépés");
    }

    @FXML
    private void showAdminLogin() {
        switchToForm(AuthMode.ADMIN_LOGIN,
                "Adminisztrátori bejelentkezés",
                "Adja meg admin fiókja adatait.",
                "Belépés adminként");
    }

    @FXML
    private void showRegister() {
        switchToForm(AuthMode.REGISTER,
                "Új fiók regisztrációja",
                "Regisztráció csak 18 év felett lehetséges.",
                "Regisztráció");
    }

    @FXML
    private void handleBackToChoices() {
        clearForm();
        credentialsBox.setVisible(false);
        credentialsBox.setManaged(false);
        choiceBox.setVisible(true);
        choiceBox.setManaged(true);
        subtitleLabel.setText("Válasszon belépési módot, vagy folytassa vendégként a jegyfoglalást.");
    }

    @FXML
    private void handleSubmit() {
        switch (currentMode) {
            case USER_LOGIN:
                handleLogin(false);
                break;
            case ADMIN_LOGIN:
                handleLogin(true);
                break;
            case REGISTER:
                handleRegister();
                break;
        }
    }

    private void switchToForm(AuthMode mode, String title, String subtitle, String buttonText) {
        currentMode = mode;
        clearForm();
        modeTitleLabel.setText(title);
        subtitleLabel.setText(subtitle);
        submitButton.setText(buttonText);

        boolean isRegister = (mode == AuthMode.REGISTER);
        if (registerFieldsBox != null) {
            registerFieldsBox.setVisible(isRegister);
            registerFieldsBox.setManaged(isRegister);
        }

        choiceBox.setVisible(false);
        choiceBox.setManaged(false);
        credentialsBox.setVisible(true);
        credentialsBox.setManaged(true);
    }

    private void handleLogin(boolean requireAdmin) {
        String username = usernameField.getText().trim();
        String password = passwordField.getText().trim();

        if (username.isEmpty() || password.isEmpty()) {
            showError("Kérlek, add meg a felhasználónevet és a jelszót!");
            return;
        }

        try {
            User user = userDao.authenticate(username, password);
            if (user == null) {
                showError("Hibás felhasználónév vagy jelszó!");
                return;
            }
            if (requireAdmin && !user.isAdmin()) {
                showError("Ehhez a fiókhoz nincs adminisztrátori jogosultság!");
                return;
            }

            SessionManager.login(user);
            if (requireAdmin) {
                App.setRoot("admin", "Csillagköz - Adminisztráció");
            } else {
                goToMainPage();
            }
        } catch (SQLException e) {
            showError("Adatbázis hiba történt a belépéskor!");
            e.printStackTrace();
        } catch (IOException e) {
            showError("Nem sikerült megnyitni a céloldalt!");
            e.printStackTrace();
        }
    }

    private void handleRegister() {
        String username = usernameField.getText().trim();
        String password = passwordField.getText().trim();
        String lastName = regLastNameField != null ? regLastNameField.getText().trim() : "";
        String firstName = regFirstNameField != null ? regFirstNameField.getText().trim() : "";
        LocalDate birthDate = regBirthDatePicker != null ? regBirthDatePicker.getValue() : null;

        if (username.isEmpty() || password.isEmpty() || lastName.isEmpty() || firstName.isEmpty() || birthDate == null) {
            showError("A felhasználónév, jelszó, név és születési dátum kötelező!");
            return;
        }

        if (!isValidNameFormat(lastName) || !isValidNameFormat(firstName)) {
            showError("A vezetéknév és keresztnév nagybetűvel kezdődjön (pl. Kovács János)!");
            return;
        }

        int age = Period.between(birthDate, LocalDate.now()).getYears();
        if (age < 18) {
            showError("Regisztráció csak 18 év felett lehetséges!");
            return;
        }

        User newUser = new User(username, password, "USER");
        newUser.setLastName(lastName);
        newUser.setFirstName(firstName);
        newUser.setBirthDate(birthDate.toString());

        try {
            boolean success = userDao.registerUser(newUser);
            if (success) {
                SessionManager.login(newUser);
                goToMainPage();
            } else {
                showError("Ez a felhasználónév már foglalt!");
            }
        } catch (SQLException e) {
            showError("Adatbázis hiba a regisztráció során!");
            e.printStackTrace();
        }
    }

    private boolean isValidNameFormat(String name) {
        if (name == null || name.trim().isEmpty()) return false;
        String trimmed = name.trim();
        if (!trimmed.matches("^[\\p{L}\\s-]+$")) return false;
        for (String word : trimmed.split("[\\s-]+")) {
            if (word.isEmpty()) continue;
            if (!Character.isUpperCase(word.charAt(0))) return false;
            for (int i = 1; i < word.length(); i++) {
                if (!Character.isLowerCase(word.charAt(i))) return false;
            }
        }
        return true;
    }

    @FXML
    private void handleGuestContinue() {
        SessionManager.logout();
        goToMainPage();
    }

    private void goToMainPage() {
        try {
            App.setRoot("ticket-booking", "Csillagköz - Jegyfoglalás");
        } catch (IOException e) {
            showError("Nem sikerült betölteni a főoldalt!");
            e.printStackTrace();
        }
    }

    private void clearForm() {
        usernameField.clear();
        passwordField.clear();
        if (regLastNameField != null) regLastNameField.clear();
        if (regFirstNameField != null) regFirstNameField.clear();
        if (regBirthDatePicker != null) regBirthDatePicker.setValue(null);
        errorLabel.setVisible(false);
        errorLabel.setManaged(false);
    }

    private void showError(String message) {
        errorLabel.setStyle("-fx-text-fill: #ff4d4d; -fx-font-weight: bold;");
        errorLabel.setText(message);
        errorLabel.setVisible(true);
        errorLabel.setManaged(true);
    }
}

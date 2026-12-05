package org.csillagkoz.controller;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import org.csillagkoz.model.BookingModel;

public class GuardianDataController implements ModelAware {

    private BookingModel model;
    private String selectedIdType = "PASSPORT";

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
}
package org.csillagkoz.controller;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import org.csillagkoz.model.BookingModel;

public class GuardianDataController implements ModelAware {

    private BookingModel model;

    @FXML
    private Button errorReportButton;

    @FXML
    private TextField fullNameField;

    @FXML
    private Label fullNameErrorLabel;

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
}
package org.csillagkoz.controller;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import org.csillagkoz.model.BookingModel;

public class GuardianDataController implements ModelAware {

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

    @Override
    public void setModel(BookingModel model) {
        this.model = model;
    }
}
package iut.clientside.controller;

import javafx.fxml.FXML;
import javafx.stage.Stage;

public class SettingsController {

    @FXML
    private void handleCancel() {
        System.out.println("Annulation des paramètres");
        Stage stage = (Stage) null;
        // Close the current window - will be set from FXML
        // Using getScene().getWindow() when needed
    }

    @FXML
    private void handleSave() {
        System.out.println("Sauvegarde des paramètres");
        // Save settings logic here
    }

    public void closeWindow(Stage stage) {
        if (stage != null) {
            stage.close();
        }
    }
}


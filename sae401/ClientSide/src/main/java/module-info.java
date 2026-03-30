module iut.clientside {
    requires javafx.controls;
    requires javafx.fxml;
    requires javafx.media;
    requires transitive javafx.graphics; // Ajoutez 'transitive' ici

    opens iut.clientside to javafx.fxml;
    opens iut.clientside.controller to javafx.fxml; // Indispensable pour que JavaFX lise le contrôleur
    
    exports iut.clientside;
    exports iut.clientside.controller;
    exports iut.clientside.model;
}
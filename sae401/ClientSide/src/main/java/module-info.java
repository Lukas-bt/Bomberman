module iut.clientside {
    requires javafx.controls;
    requires javafx.fxml;
    requires javafx.media;
    requires transitive javafx.graphics;
    requires transitive iut.common; // Ajoutez 'transitive' ici
    requires java.logging; // Ajoutez 'transitive' ici


    opens iut.clientside to javafx.fxml, javafx.graphics;
    opens iut.clientside.controller to javafx.fxml; // Indispensable pour que JavaFX lise le contrôleur

    exports iut.clientside.controller;

}
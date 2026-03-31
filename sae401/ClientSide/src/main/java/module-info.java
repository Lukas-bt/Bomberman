module iut.clientside {
    requires javafx.controls;
    requires javafx.fxml;
<<<<<<< Updated upstream

=======
    requires javafx.media;
    requires transitive javafx.graphics; // Ajoutez 'transitive' ici
    requires iut.common;
>>>>>>> Stashed changes

    opens iut.clientside to javafx.fxml;
    exports iut.clientside;
}
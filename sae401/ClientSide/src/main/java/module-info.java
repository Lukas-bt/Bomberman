module iut.clientside {
    requires javafx.controls;
    requires javafx.fxml;


    opens iut.clientside to javafx.fxml;
    exports iut.clientside;
    exports iut.clientside.controller;
    opens iut.clientside.controller to javafx.fxml;
    requires javafx.media;
}
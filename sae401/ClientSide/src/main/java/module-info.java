module iut.clientside {
    requires iut.common;
    requires javafx.controls;
    requires javafx.fxml;
    requires javafx.media;

    opens iut.clientside to javafx.fxml;
    exports iut.clientside;
    exports iut.clientside.controller;
    opens iut.clientside.controller to javafx.fxml;
}

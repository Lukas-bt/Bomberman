module iut.clientside {
    requires javafx.controls;
    requires javafx.fxml;


    opens iut.clientside to javafx.fxml;
    exports iut.clientside;
    requires javafx.media;
}
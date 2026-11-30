package com.mycompany.agrimatch;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class AgriMatch extends Application {

    private static Stage stage;

    @Override
    public void start(Stage primaryStage) throws Exception {
        stage = primaryStage;
        stage.setTitle("AgriMatch");
        showScreen("login");               // the app always opens on the login screen
        stage.show();
    }

    /** Swaps the whole window to /fxml/<name>.fxml ("login" or "main"). */
    public static void showScreen(String name) throws Exception {
        Parent root = FXMLLoader.load(AgriMatch.class.getResource(
                "/com/mycompany/agrimatch/fxml/" + name + ".fxml"));
        stage.setScene(new Scene(root));
        stage.sizeToScene();
        stage.centerOnScreen();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
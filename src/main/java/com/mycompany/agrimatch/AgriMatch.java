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

        /** Swaps the whole window to /fxml/<name>.fxml ("login", "signup" or "main"). */
    public static void showScreen(String name) throws Exception {
        Parent root = FXMLLoader.load(AgriMatch.class.getResource(
                "/com/mycompany/agrimatch/fxml/" + name + ".fxml"));

        if (stage.getScene() == null) {                // the very first screen
            stage.setScene(new Scene(root));
            stage.sizeToScene();
            stage.centerOnScreen();
            return;
        }

        // Keep the same Scene and swap only what is inside it. A brand-new Scene makes Windows resize the
        // window, which dropped it out of maximized / full screen and moved it to the top-left corner.
        boolean keepSize = stage.isMaximized() || stage.isFullScreen();
        stage.getScene().setRoot(root);
        if (!keepSize) {                               // a normal window: fit to the new screen and centre it
            stage.sizeToScene();
            stage.centerOnScreen();
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
package com.levitim.app;

import com.levitim.config.ViewRoutes;
import com.levitim.config.DatabaseConnection;
import com.levitim.services.impl.CustomerDisplayServer;
import com.levitim.services.impl.LocalNotificationServer;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;
import java.net.URL;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class MainApp extends Application {

    public static final String APP_STYLESHEET = "/css/app.css";

    private static Stage primaryStage;
    private static final Map<String, Parent> PRELOADED_VIEWS = new ConcurrentHashMap<>();

    @Override
    public void start(Stage stage) throws IOException {
        primaryStage = stage;

        URL fxmlLocation = MainApp.class.getResource(ViewRoutes.LOGIN);
        if (fxmlLocation == null) {
            System.err.println("Missing resource: " + ViewRoutes.LOGIN);
            return;
        }
        Parent root = resolveRoot(ViewRoutes.LOGIN);
        Scene scene = new Scene(root, 1050, 700);
        applyStylesheet(scene);

        stage.setTitle("LeViTiM Hotel — Sign in");
        stage.setScene(scene);
        stage.centerOnScreen();
        stage.show();
        CustomerDisplayServer.getInstance().start();
        LocalNotificationServer.getInstance().start();
    }

    public static void applyStylesheet(Scene scene) {
        URL css = MainApp.class.getResource(APP_STYLESHEET);
        if (css != null) {
            scene.getStylesheets().add(css.toExternalForm());
        }
    }

    public static void setRoot(String fxmlLocation, String title, int width, int height) throws IOException {
        Parent root = resolveRoot(fxmlLocation);
        Scene scene = new Scene(root, width, height);
        applyStylesheet(scene);
        primaryStage.setTitle(title);
        primaryStage.setScene(scene);
        primaryStage.setResizable(true);
        primaryStage.centerOnScreen();
    }

    public static void maximizePrimaryStage() {
        if (primaryStage != null) {
            primaryStage.setMaximized(true);
        }
    }

    public static void preloadView(String fxmlLocation) throws IOException {
        if (PRELOADED_VIEWS.containsKey(fxmlLocation)) {
            return;
        }
        URL url = MainApp.class.getResource(fxmlLocation);
        if (url == null) {
            throw new IOException("FXML not found on classpath: " + fxmlLocation);
        }
        Parent root = FXMLLoader.load(url);
        PRELOADED_VIEWS.put(fxmlLocation, root);
    }

    static Parent resolveRoot(String fxmlLocation) throws IOException {
        Parent preloaded = PRELOADED_VIEWS.remove(fxmlLocation);
        if (preloaded != null) {
            return preloaded;
        }
        URL url = MainApp.class.getResource(fxmlLocation);
        if (url == null) {
            throw new IOException("FXML not found on classpath: " + fxmlLocation);
        }
        return FXMLLoader.load(url);
    }

    public static void main(String[] args) {
        launch(args);
    }

    @Override
    public void stop() {
        CustomerDisplayServer.getInstance().stop();
        LocalNotificationServer.getInstance().stop();
        DatabaseConnection.closePool();
    }
}

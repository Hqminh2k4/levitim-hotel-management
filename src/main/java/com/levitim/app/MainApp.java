package com.levitim.app;

import com.levitim.config.ViewRoutes;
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
    
    private static Stage primaryStage;
    private static final Map<String, Parent> PRELOADED_VIEWS = new ConcurrentHashMap<>();

    @Override
    public void start(Stage stage) throws IOException {
        primaryStage = stage;
        
        URL fxmlLocation = getClass().getResource(ViewRoutes.LOGIN);
        if(fxmlLocation == null) {
            System.err.println("Không tìm thấy fxml/dang_nhap.fxml");
        } else {
            Parent root = resolveRoot(ViewRoutes.LOGIN);
            Scene scene = new Scene(root, 1050, 700);
            
            // Apply root CSS
            scene.getStylesheets().add(getClass().getResource("/css/app.css").toExternalForm());
            
            stage.setTitle("LeViTim Hotel Management - Đăng Nhập");
            stage.setScene(scene);
            stage.centerOnScreen();
            stage.show();
        }
    }
    
    public static void setRoot(String fxmlLocation, String title, int width, int height) throws IOException {
        Parent root = resolveRoot(fxmlLocation);
        Scene scene = new Scene(root, width, height);
        scene.getStylesheets().add(MainApp.class.getResource("/css/app.css").toExternalForm());
        primaryStage.setTitle(title);
        primaryStage.setScene(scene);
        primaryStage.setResizable(true);
        primaryStage.centerOnScreen();
    }

    public static void preloadView(String fxmlLocation) throws IOException {
        if (PRELOADED_VIEWS.containsKey(fxmlLocation)) {
            return;
        }
        Parent root = FXMLLoader.load(MainApp.class.getResource(fxmlLocation));
        PRELOADED_VIEWS.put(fxmlLocation, root);
    }

    private static Parent resolveRoot(String fxmlLocation) throws IOException {
        Parent preloaded = PRELOADED_VIEWS.remove(fxmlLocation);
        if (preloaded != null) {
            return preloaded;
        }
        return FXMLLoader.load(MainApp.class.getResource(fxmlLocation));
    }

    public static void main(String[] args) {
        launch();
    }
}

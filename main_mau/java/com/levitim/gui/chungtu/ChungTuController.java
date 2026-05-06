package com.levitim.gui.chungtu;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;

public class ChungTuController {
    @FXML private TabPane tabPaneDocuments;

    @FXML
    public void initialize() {
        Platform.runLater(this::bindTabsEvenly);
        tabPaneDocuments.widthProperty().addListener((obs, oldValue, newValue) -> bindTabsEvenly());
    }

    private void bindTabsEvenly() {
        if (tabPaneDocuments == null || tabPaneDocuments.getTabs().isEmpty()) {
            return;
        }
        double available = tabPaneDocuments.getWidth() - 32; // padding + visual margin
        if (available <= 0) {
            return;
        }
        double each = Math.max(120, available / tabPaneDocuments.getTabs().size());
        for (Tab tab : tabPaneDocuments.getTabs()) {
            tab.setStyle("-fx-pref-width: " + each + "px;");
        }
    }
}

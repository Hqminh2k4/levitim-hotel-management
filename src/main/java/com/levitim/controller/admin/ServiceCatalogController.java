package com.levitim.controller.admin;

import com.levitim.entities.ExtraService;
import com.levitim.services.ServiceException;
import com.levitim.services.impl.AdministrationService;
import com.levitim.utils.AdminUiGuard;
import com.levitim.utils.ModalUtils;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.TextFormatter;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.util.Optional;

public class ServiceCatalogController {

    @FXML
    private TableView<ExtraService> table;
    @FXML
    private TableColumn<ExtraService, String> colId;
    @FXML
    private TableColumn<ExtraService, String> colName;
    @FXML
    private TableColumn<ExtraService, BigDecimal> colPrice;
    @FXML
    private TableColumn<ExtraService, String> colStock;
    @FXML
    private TableColumn<ExtraService, Number> colQty;
    @FXML
    private TableColumn<ExtraService, String> colActive;
    @FXML
    private Button btnNew;
    @FXML
    private Button btnEdit;
    @FXML
    private Button btnToggleActive;

    private final AdministrationService admin = new AdministrationService();

    @FXML
    public void initialize() {
        colId.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getServiceId()));
        colName.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getServiceName()));
        colPrice.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getPrice()));
        colStock.setCellValueFactory(c -> new SimpleStringProperty(toStockStatusVi(c.getValue().getStockStatus())));
        colQty.setCellValueFactory(c -> new SimpleIntegerProperty(c.getValue().getInventoryQty() == null ? 0 : c.getValue().getInventoryQty()));
        colActive.setCellValueFactory(c -> new SimpleStringProperty(Boolean.TRUE.equals(c.getValue().getIsActive()) ? "Đang kinh doanh" : "Ngừng kinh doanh"));
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        applyRights();
        refresh();
    }

    private void applyRights() {
        boolean editable = AdminUiGuard.isAdmin();
        btnNew.setDisable(!editable);
        btnEdit.setDisable(!editable);
        btnToggleActive.setDisable(!editable);
    }

    public void refresh() {
        try {
            table.setItems(FXCollections.observableArrayList(admin.listExtraServices()));
            if (!table.getItems().isEmpty() && table.getSelectionModel().getSelectedItem() == null) {
                table.getSelectionModel().selectFirst();
            }
        } catch (ServiceException ex) {
            ModalUtils.showError("Dịch vụ", ex.getMessage());
        }
    }

    @FXML
    private void onNew() {
        if (!AdminUiGuard.isAdmin()) {
            return;
        }
        showServiceDialog(null).ifPresent(service -> saveService(service, true));
    }

    @FXML
    private void onEdit() {
        if (!AdminUiGuard.isAdmin()) {
            return;
        }
        ExtraService selected = table.getSelectionModel().getSelectedItem();
        if (selected == null) {
            ModalUtils.showError("Dịch vụ", "Chọn một dịch vụ.");
            return;
        }
        showServiceDialog(selected).ifPresent(service -> saveService(service, false));
    }

    @FXML
    private void onToggleActive() {
        if (!AdminUiGuard.isAdmin()) {
            return;
        }
        ExtraService selected = table.getSelectionModel().getSelectedItem();
        if (selected == null) {
            ModalUtils.showError("Dịch vụ", "Chọn một dịch vụ.");
            return;
        }
        boolean nextActive = !Boolean.TRUE.equals(selected.getIsActive());
        String action = nextActive ? "mở kinh doanh" : "ngưng kinh doanh";
        if (!ModalUtils.showConfirmation("Dịch vụ", "Bạn muốn " + action + " dịch vụ " + selected.getServiceName() + "?")) {
            return;
        }
        ExtraService updated = copyOf(selected);
        updated.setIsActive(nextActive);
        saveService(updated, false);
    }

    private void saveService(ExtraService service, boolean isNew) {
        try {
            admin.saveExtraService(service, isNew);
            ModalUtils.showInfo("Dịch vụ", "Đã lưu.");
            refresh();
        } catch (ServiceException ex) {
            ModalUtils.showError("Dịch vụ", ex.getMessage());
        }
    }

    private Optional<ExtraService> showServiceDialog(ExtraService existing) {
        Dialog<ExtraService> dialog = new Dialog<>();
        if (table != null && table.getScene() != null) {
            dialog.initOwner(table.getScene().getWindow());
        }
        boolean creating = existing == null;
        dialog.setTitle(creating ? "Thêm dịch vụ" : "Sửa dịch vụ");
        dialog.setHeaderText(creating ? "Tạo dịch vụ mới" : "Cập nhật dịch vụ " + existing.getServiceId());
        ButtonType saveType = new ButtonType("Lưu", ButtonBar.ButtonData.OK_DONE);
        ButtonType cancelType = new ButtonType("Hủy", ButtonBar.ButtonData.CANCEL_CLOSE);
        dialog.getDialogPane().getButtonTypes().setAll(saveType, cancelType);

        TextField txtId = new TextField(existing == null ? "" : existing.getServiceId());
        txtId.setEditable(false);
        txtId.setPromptText("Tự động tạo khi lưu");
        TextField txtName = new TextField(existing == null ? "" : existing.getServiceName());
        TextField txtPrice = new TextField(existing == null || existing.getPrice() == null ? "0" : existing.getPrice().toPlainString());
        txtPrice.setTextFormatter(new TextFormatter<>(change ->
                change.getControlNewText().matches("[0-9.,]{0,15}") ? change : null));
        ComboBox<String> cbStock = new ComboBox<>(FXCollections.observableArrayList("Còn hàng", "Hết hàng", "Sắp hết"));
        cbStock.getSelectionModel().select(toStockStatusVi(existing == null ? null : existing.getStockStatus()));
        TextField txtQty = new TextField(existing == null || existing.getInventoryQty() == null ? "0" : String.valueOf(existing.getInventoryQty()));
        txtQty.setTextFormatter(new TextFormatter<>(change ->
                change.getControlNewText().matches("\\d{0,6}") ? change : null));
        Label nameError = validationLabel();
        Label priceError = validationLabel();
        Label qtyError = validationLabel();

        txtId.setMaxWidth(Double.MAX_VALUE);
        txtName.setMaxWidth(Double.MAX_VALUE);
        txtPrice.setMaxWidth(Double.MAX_VALUE);
        cbStock.setMaxWidth(Double.MAX_VALUE);
        txtQty.setMaxWidth(Double.MAX_VALUE);

        GridPane grid = new GridPane();
        grid.setHgap(14);
        grid.setVgap(14);
        grid.getStyleClass().add("guest-form-grid");
        grid.setStyle("-fx-padding: 20; -fx-background-color: white;");

        javafx.scene.layout.ColumnConstraints col1 = new javafx.scene.layout.ColumnConstraints();
        col1.setMinWidth(130);
        col1.setPrefWidth(130);
        javafx.scene.layout.ColumnConstraints col2 = new javafx.scene.layout.ColumnConstraints();
        col2.setHgrow(javafx.scene.layout.Priority.ALWAYS);
        grid.getColumnConstraints().addAll(col1, col2);

        grid.add(fieldLabel("Mã dịch vụ"), 0, 0);
        grid.add(txtId, 1, 0);
        grid.add(fieldLabel("Tên dịch vụ"), 0, 1);
        grid.add(new VBox(4, txtName, nameError), 1, 1);
        grid.add(fieldLabel("Đơn giá"), 0, 2);
        grid.add(new VBox(4, txtPrice, priceError), 1, 2);
        grid.add(fieldLabel("Tình trạng kho"), 0, 3);
        grid.add(cbStock, 1, 3);
        grid.add(fieldLabel("Số lượng tồn"), 0, 4);
        grid.add(new VBox(4, txtQty, qtyError), 1, 4);
        dialog.getDialogPane().setContent(grid);
        ModalUtils.applyStylesheet(dialog.getDialogPane());
        dialog.getDialogPane().getStyleClass().add("app-alert-prompt");
        dialog.getDialogPane().setMinWidth(460);
        dialog.initStyle(javafx.stage.StageStyle.TRANSPARENT);
        dialog.setOnShown(e -> {
            if (dialog.getDialogPane().getScene() != null) {
                dialog.getDialogPane().getScene().setFill(javafx.scene.paint.Color.TRANSPARENT);
            }
            for (ButtonType t : dialog.getDialogPane().getButtonTypes()) {
                if (t.getButtonData() == ButtonBar.ButtonData.CANCEL_CLOSE) {
                    var n = dialog.getDialogPane().lookupButton(t);
                    if (n instanceof javafx.scene.control.Button b && !b.getStyleClass().contains("cancel-button")) {
                        b.getStyleClass().add("cancel-button");
                    }
                }
            }
        });

        Node saveButton = dialog.getDialogPane().lookupButton(saveType);
        if (saveButton != null) {
            saveButton.addEventFilter(ActionEvent.ACTION, e -> {
                nameError.setText("");
                priceError.setText("");
                qtyError.setText("");
                boolean invalid = false;
                if (txtName.getText() == null || txtName.getText().trim().isBlank()) {
                    nameError.setText("Nhập tên dịch vụ.");
                    invalid = true;
                }
                try {
                    if (parseMoney(txtPrice.getText()).signum() < 0) {
                        priceError.setText("Đơn giá không được âm.");
                        invalid = true;
                    }
                } catch (RuntimeException ex) {
                    priceError.setText("Đơn giá không hợp lệ.");
                    invalid = true;
                }
                if (txtQty.getText() == null || txtQty.getText().trim().isBlank()) {
                    qtyError.setText("Nhập số lượng tồn.");
                    invalid = true;
                }
                if (invalid) {
                    e.consume();
                    return;
                }
                try {
                    ExtraService service = existing == null ? new ExtraService() : copyOf(existing);
                    service.setServiceName(txtName.getText() == null ? "" : txtName.getText().trim());
                    service.setPrice(parseMoney(txtPrice.getText()));
                    service.setStockStatus(toStockStatusCode(cbStock.getSelectionModel().getSelectedItem()));
                    service.setInventoryQty(parseInt(txtQty.getText()));
                    if (creating) {
                        service.setIsActive(true);
                    }
                    admin.saveExtraService(service, creating);
                    ModalUtils.showInfo("Dịch vụ", "Đã lưu.");
                    refresh();
                    e.consume();
                    dialog.close();
                } catch (ServiceException ex) {
                    e.consume();
                    ModalUtils.showError("Dịch vụ", ex.getMessage());
                }
            });
        }

        dialog.setResultConverter(btn -> null);
        return dialog.showAndWait();
    }

    private Label fieldLabel(String text) {
        Label label = new Label(text);
        label.setStyle("-fx-font-weight: 700; -fx-text-fill: #334155; -fx-min-width: 130;");
        return label;
    }

    private Label validationLabel() {
        Label label = new Label();
        label.setStyle("-fx-text-fill: #dc2626; -fx-font-size: 12px; -fx-font-weight: 700;");
        label.setWrapText(true);
        return label;
    }

    private String toStockStatusVi(String code) {
        return switch (code == null ? "" : code) {
            case "OutOfStock" -> "Hết hàng";
            case "LowStock" -> "Sắp hết";
            default -> "Còn hàng";
        };
    }

    private String toStockStatusCode(String label) {
        return switch (label == null ? "" : label) {
            case "Hết hàng" -> "OutOfStock";
            case "Sắp hết" -> "LowStock";
            default -> "InStock";
        };
    }

    private ExtraService copyOf(ExtraService source) {
        ExtraService service = new ExtraService();
        service.setServiceId(source.getServiceId());
        service.setServiceName(source.getServiceName());
        service.setPrice(source.getPrice());
        service.setStockStatus(source.getStockStatus());
        service.setInventoryQty(source.getInventoryQty());
        service.setIsActive(source.getIsActive());
        return service;
    }

    private BigDecimal parseMoney(String value) {
        String raw = value == null ? "0" : value.trim().replace(".", "").replace(",", "");
        return new BigDecimal(raw.isBlank() ? "0" : raw);
    }

    private int parseInt(String value) {
        String raw = value == null ? "0" : value.trim();
        return raw.isBlank() ? 0 : Integer.parseInt(raw);
    }
}

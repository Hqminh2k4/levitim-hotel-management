package com.levitim.controller.admin;

import com.levitim.entities.ExtraService;
import com.levitim.services.ServiceException;
import com.levitim.services.impl.AdministrationService;
import com.levitim.utils.AdminUiGuard;
import com.levitim.utils.ModalUtils;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.Locale;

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
    private TextField txtId;
    @FXML
    private TextField txtName;
    @FXML
    private TextField txtPrice;
    @FXML
    private TextField txtQty;
    @FXML
    private ComboBox<String> cbStock;
    @FXML
    private CheckBox chkActive;
    @FXML
    private Button btnNew;
    @FXML
    private Button btnSave;
    @FXML
    private Button btnDel;
    @FXML
    private Label lblHint;

    private final AdministrationService admin = new AdministrationService();
    private final NumberFormat money = NumberFormat.getNumberInstance(Locale.forLanguageTag("vi-VN"));
    private boolean isNew;

    @FXML
    public void initialize() {
        colId.setCellValueFactory(new PropertyValueFactory<>("serviceId"));
        colName.setCellValueFactory(new PropertyValueFactory<>("serviceName"));
        colPrice.setCellValueFactory(new PropertyValueFactory<>("price"));
        cbStock.setItems(FXCollections.observableArrayList("InStock", "OutOfStock", "LowStock"));
        table.getSelectionModel().selectedItemProperty().addListener((o, a, b) -> {
            if (b != null) {
                load(b, false);
            }
        });
        boolean ed = AdminUiGuard.isAdmin();
        btnNew.setDisable(!ed);
        btnSave.setDisable(!ed);
        btnDel.setDisable(!ed);
        lblHint.setText(ed ? "" : "Chỉ xem.");
        refresh();
    }

    public void refresh() {
        try {
            table.setItems(FXCollections.observableArrayList(admin.listExtraServices()));
            if (!table.getItems().isEmpty()) {
                table.getSelectionModel().selectFirst();
            }
        } catch (ServiceException ex) {
            ModalUtils.showError("Dịch vụ", ex.getMessage());
        }
    }

    @FXML
    private void onNew() {
        isNew = true;
        table.getSelectionModel().clearSelection();
        txtId.clear();
        txtName.clear();
        txtPrice.clear();
        txtQty.setText("0");
        cbStock.getSelectionModel().select("InStock");
        chkActive.setSelected(true);
    }

    private void load(ExtraService e, boolean n) {
        isNew = n;
        txtId.setText(e.getServiceId());
        txtName.setText(e.getServiceName());
        txtPrice.setText(e.getPrice() != null ? money.format(e.getPrice()) : "0");
        txtQty.setText(e.getInventoryQty() != null ? String.valueOf(e.getInventoryQty()) : "0");
        if (e.getStockStatus() != null) {
            cbStock.getSelectionModel().select(e.getStockStatus());
        }
        chkActive.setSelected(e.getIsActive() == null || e.getIsActive());
    }

    @FXML
    private void onSave() {
        try {
            ExtraService e = new ExtraService();
            e.setServiceId(txtId.getText() != null ? txtId.getText().trim() : "");
            e.setServiceName(txtName.getText() != null ? txtName.getText().trim() : "");
            String p = txtPrice.getText() != null ? txtPrice.getText().replace(".", "").replace(",", "").trim() : "0";
            e.setPrice(new BigDecimal(p.isEmpty() ? "0" : p));
            e.setInventoryQty(Integer.parseInt(txtQty.getText() != null && !txtQty.getText().isBlank() ? txtQty.getText().trim() : "0"));
            e.setStockStatus(cbStock.getSelectionModel().getSelectedItem());
            e.setIsActive(chkActive.isSelected());
            admin.saveExtraService(e, isNew || e.getServiceId().isBlank());
            ModalUtils.showInfo("Dịch vụ", "Đã lưu.");
            refresh();
        } catch (Exception ex) {
            ModalUtils.showError("Dịch vụ", ex instanceof ServiceException ? ex.getMessage() : ex.getMessage());
        }
    }

    @FXML
    private void onDelete() {
        ExtraService s = table.getSelectionModel().getSelectedItem();
        if (s == null) {
            return;
        }
        if (!ModalUtils.showConfirmation("Xóa", "Xóa dịch vụ " + s.getServiceName() + "?")) {
            return;
        }
        try {
            admin.deleteExtraService(s.getServiceId());
            refresh();
        } catch (ServiceException ex) {
            ModalUtils.showError("Dịch vụ", ex.getMessage());
        }
    }
}

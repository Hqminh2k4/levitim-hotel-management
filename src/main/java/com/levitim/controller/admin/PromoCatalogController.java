package com.levitim.controller.admin;

import com.levitim.entities.Promotion;
import com.levitim.services.ServiceException;
import com.levitim.services.impl.AdministrationService;
import com.levitim.utils.AdminUiGuard;
import com.levitim.utils.ModalUtils;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public class PromoCatalogController {

    @FXML
    private TableView<Promotion> table;
    @FXML
    private TableColumn<Promotion, String> colCode;
    @FXML
    private TableColumn<Promotion, String> colName;
    @FXML
    private TableColumn<Promotion, BigDecimal> colPct;
    @FXML
    private TextField txtCode;
    @FXML
    private TextField txtName;
    @FXML
    private DatePicker dpFrom;
    @FXML
    private DatePicker dpTo;
    @FXML
    private TextField txtPct;
    @FXML
    private TextField txtMin;
    @FXML
    private TextArea txtCond;
    @FXML
    private Button btnNew;
    @FXML
    private Button btnSave;
    @FXML
    private Button btnDel;
    @FXML
    private Label lblHint;

    private final AdministrationService admin = new AdministrationService();
    private boolean isNew;

    @FXML
    public void initialize() {
        colCode.setCellValueFactory(new PropertyValueFactory<>("promoCode"));
        colName.setCellValueFactory(new PropertyValueFactory<>("promoName"));
        colPct.setCellValueFactory(new PropertyValueFactory<>("discountPercentage"));
        table.getSelectionModel().selectedItemProperty().addListener((o, a, b) -> {
            if (b != null) {
                load(b, false);
            }
        });
        boolean ed = AdminUiGuard.isAdmin();
        btnNew.setDisable(!ed);
        btnSave.setDisable(!ed);
        btnDel.setDisable(!ed);
        txtCode.setEditable(ed);
        lblHint.setText(ed ? "" : "Chỉ xem.");
        refresh();
    }

    public void refresh() {
        try {
            table.setItems(FXCollections.observableArrayList(admin.listPromotions()));
            if (!table.getItems().isEmpty()) {
                table.getSelectionModel().selectFirst();
            }
        } catch (ServiceException ex) {
            ModalUtils.showError("Khuyến mãi", ex.getMessage());
        }
    }

    @FXML
    private void onNew() {
        isNew = true;
        table.getSelectionModel().clearSelection();
        txtCode.clear();
        txtCode.setEditable(true);
        txtName.clear();
        LocalDate t = LocalDate.now();
        dpFrom.setValue(t);
        dpTo.setValue(t.plusMonths(1));
        txtPct.setText("10");
        txtMin.setText("500000");
        txtCond.clear();
    }

    private void load(Promotion p, boolean n) {
        isNew = n;
        txtCode.setText(p.getPromoCode());
        txtCode.setEditable(n);
        txtName.setText(p.getPromoName());
        if (p.getValidFrom() != null) {
            dpFrom.setValue(p.getValidFrom().toLocalDate());
        }
        if (p.getValidTo() != null) {
            dpTo.setValue(p.getValidTo().toLocalDate());
        }
        txtPct.setText(p.getDiscountPercentage() != null ? p.getDiscountPercentage().toPlainString() : "");
        txtMin.setText(p.getMinPrice() != null ? p.getMinPrice().toPlainString() : "");
        txtCond.setText(p.getConditions());
    }

    @FXML
    private void onSave() {
        try {
            Promotion p = new Promotion();
            p.setPromoCode(txtCode.getText() != null ? txtCode.getText().trim() : "");
            p.setPromoName(txtName.getText() != null ? txtName.getText().trim() : "");
            LocalDate f = dpFrom.getValue();
            LocalDate t = dpTo.getValue();
            if (f == null || t == null) {
                ModalUtils.showError("Khuyến mãi", "Chọn khoảng ngày.");
                return;
            }
            p.setValidFrom(LocalDateTime.of(f, java.time.LocalTime.MIN));
            p.setValidTo(LocalDateTime.of(t, java.time.LocalTime.of(23, 59)));
            p.setDiscountPercentage(new BigDecimal(txtPct.getText() != null ? txtPct.getText().trim().replace(",", ".") : "0"));
            p.setMinPrice(new BigDecimal(txtMin.getText() != null ? txtMin.getText().trim().replace(".", "").replace(",", "") : "0"));
            p.setConditions(txtCond.getText());
            admin.savePromotion(p, isNew || p.getPromoCode().isBlank());
            ModalUtils.showInfo("Khuyến mãi", "Đã lưu.");
            refresh();
        } catch (ServiceException ex) {
            ModalUtils.showError("Khuyến mãi", ex.getMessage());
        } catch (Exception ex) {
            ModalUtils.showError("Khuyến mãi", "Dữ liệu không hợp lệ.");
        }
    }

    @FXML
    private void onDelete() {
        Promotion s = table.getSelectionModel().getSelectedItem();
        if (s == null) {
            return;
        }
        if (!ModalUtils.showConfirmation("Xóa", "Xóa mã " + s.getPromoCode() + "?")) {
            return;
        }
        try {
            admin.deletePromotion(s.getPromoCode());
            refresh();
        } catch (ServiceException ex) {
            ModalUtils.showError("Khuyến mãi", ex.getMessage());
        }
    }
}

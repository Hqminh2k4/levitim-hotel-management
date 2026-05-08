package com.levitim.controller.admin;

import com.levitim.entities.Promotion;
import com.levitim.services.ServiceException;
import com.levitim.services.impl.AdministrationService;
import com.levitim.utils.AdminUiGuard;
import com.levitim.utils.ModalUtils;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Optional;

public class PromoCatalogController {

    @FXML
    private TableView<Promotion> table;
    @FXML
    private TableColumn<Promotion, String> colCode;
    @FXML
    private TableColumn<Promotion, String> colName;
    @FXML
    private TableColumn<Promotion, LocalDateTime> colFrom;
    @FXML
    private TableColumn<Promotion, LocalDateTime> colTo;
    @FXML
    private TableColumn<Promotion, BigDecimal> colPct;
    @FXML
    private TableColumn<Promotion, String> colConditions;
    @FXML
    private TableColumn<Promotion, BigDecimal> colMin;
    @FXML
    private Button btnNew;
    @FXML
    private Button btnEdit;
    @FXML
    private Button btnToggleActive;
    @FXML
    private Label lblHint;

    private final AdministrationService admin = new AdministrationService();

    @FXML
    public void initialize() {
        colCode.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getPromoCode()));
        colName.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getPromoName()));
        colFrom.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getValidFrom()));
        colTo.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getValidTo()));
        colPct.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getDiscountPercentage()));
        colConditions.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getConditions()));
        colMin.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getMinPrice()));
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        applyRights();
        refresh();
    }

    private void applyRights() {
        boolean editable = AdminUiGuard.isAdmin();
        btnNew.setDisable(!editable);
        btnEdit.setDisable(!editable);
        btnToggleActive.setDisable(!editable);
        lblHint.setText(editable
                ? "Bảng hiển thị đúng field Promotion. Khóa/Mở được thực hiện bằng validTo."
                : "Chỉ xem danh sách khuyến mãi.");
    }

    public void refresh() {
        try {
            table.setItems(FXCollections.observableArrayList(admin.listPromotions()));
            if (!table.getItems().isEmpty() && table.getSelectionModel().getSelectedItem() == null) {
                table.getSelectionModel().selectFirst();
            }
        } catch (ServiceException ex) {
            ModalUtils.showError("Khuyến mãi", ex.getMessage());
        }
    }

    @FXML
    private void onNew() {
        if (!AdminUiGuard.isAdmin()) {
            return;
        }
        showPromotionDialog(null).ifPresent(promotion -> savePromotion(promotion, true));
    }

    @FXML
    private void onEdit() {
        if (!AdminUiGuard.isAdmin()) {
            return;
        }
        Promotion selected = table.getSelectionModel().getSelectedItem();
        if (selected == null) {
            ModalUtils.showError("Khuyến mãi", "Chọn một khuyến mãi.");
            return;
        }
        showPromotionDialog(selected).ifPresent(promotion -> savePromotion(promotion, false));
    }

    @FXML
    private void onToggleActive() {
        if (!AdminUiGuard.isAdmin()) {
            return;
        }
        Promotion selected = table.getSelectionModel().getSelectedItem();
        if (selected == null) {
            ModalUtils.showError("Khuyến mãi", "Chọn một khuyến mãi.");
            return;
        }
        Promotion updated = copyOf(selected);
        boolean active = selected.getValidTo() == null || !selected.getValidTo().isBefore(LocalDateTime.now());
        if (active) {
            if (!ModalUtils.showConfirmation("Khuyến mãi", "Ngưng hiệu lực khuyến mãi " + selected.getPromoCode() + "?")) {
                return;
            }
            updated.setValidTo(LocalDateTime.now().minusMinutes(1));
        } else {
            if (!ModalUtils.showConfirmation("Khuyến mãi", "Mở lại khuyến mãi " + selected.getPromoCode() + " thêm 30 ngày?")) {
                return;
            }
            updated.setValidTo(LocalDateTime.now().plusDays(30).with(LocalTime.of(23, 59)));
        }
        savePromotion(updated, false);
    }

    private void savePromotion(Promotion promotion, boolean isNew) {
        try {
            admin.savePromotion(promotion, isNew);
            ModalUtils.showInfo("Khuyến mãi", "Đã lưu.");
            refresh();
        } catch (ServiceException ex) {
            ModalUtils.showError("Khuyến mãi", ex.getMessage());
        }
    }

    private Optional<Promotion> showPromotionDialog(Promotion existing) {
        Dialog<Promotion> dialog = new Dialog<>();
        if (table != null && table.getScene() != null) {
            dialog.initOwner(table.getScene().getWindow());
        }
        boolean creating = existing == null;
        dialog.setTitle(creating ? "Thêm khuyến mãi" : "Sửa khuyến mãi");
        dialog.setHeaderText(creating ? "Tạo khuyến mãi mới" : "Cập nhật khuyến mãi " + existing.getPromoCode());
        ButtonType saveType = new ButtonType("Lưu", ButtonBar.ButtonData.OK_DONE);
        ButtonType cancelType = new ButtonType("Hủy", ButtonBar.ButtonData.CANCEL_CLOSE);
        dialog.getDialogPane().getButtonTypes().setAll(saveType, cancelType);

        TextField txtCode = new TextField(existing == null ? "" : existing.getPromoCode());
        txtCode.setEditable(creating);
        TextField txtName = new TextField(existing == null ? "" : existing.getPromoName());
        DatePicker dpFrom = new DatePicker(existing == null || existing.getValidFrom() == null ? LocalDate.now() : existing.getValidFrom().toLocalDate());
        DatePicker dpTo = new DatePicker(existing == null || existing.getValidTo() == null ? LocalDate.now().plusMonths(1) : existing.getValidTo().toLocalDate());
        TextField txtPct = new TextField(existing == null || existing.getDiscountPercentage() == null ? "10" : existing.getDiscountPercentage().toPlainString());
        TextArea txtCond = new TextArea(existing == null ? "" : existing.getConditions());
        txtCond.setPrefRowCount(3);
        TextField txtMin = new TextField(existing == null || existing.getMinPrice() == null ? "0" : existing.getMinPrice().toPlainString());

        GridPane grid = new GridPane();
        grid.setHgap(14);
        grid.setVgap(14);
        grid.setStyle("-fx-padding: 18; -fx-background-color: white;");
        grid.add(fieldLabel("Mã khuyến mãi"), 0, 0);
        grid.add(txtCode, 1, 0);
        grid.add(fieldLabel("Tên khuyến mãi"), 0, 1);
        grid.add(txtName, 1, 1);
        grid.add(fieldLabel("Ngày bắt đầu"), 0, 2);
        grid.add(dpFrom, 1, 2);
        grid.add(fieldLabel("Ngày kết thúc"), 0, 3);
        grid.add(dpTo, 1, 3);
        grid.add(fieldLabel("Tỷ lệ giảm (%)"), 0, 4);
        grid.add(txtPct, 1, 4);
        grid.add(fieldLabel("Điều kiện áp dụng"), 0, 5);
        grid.add(txtCond, 1, 5);
        grid.add(fieldLabel("Số tiền tối thiểu"), 0, 6);
        grid.add(txtMin, 1, 6);
        dialog.getDialogPane().setContent(grid);
        ModalUtils.applyStylesheet(dialog.getDialogPane());
        dialog.getDialogPane().setMinWidth(520);

        dialog.setResultConverter(btn -> {
            if (btn != saveType) {
                return null;
            }
            Promotion promotion = existing == null ? new Promotion() : copyOf(existing);
            promotion.setPromoCode(txtCode.getText() == null ? "" : txtCode.getText().trim());
            promotion.setPromoName(txtName.getText() == null ? "" : txtName.getText().trim());
            promotion.setValidFrom(dpFrom.getValue() == null ? null : LocalDateTime.of(dpFrom.getValue(), LocalTime.MIN));
            promotion.setValidTo(dpTo.getValue() == null ? null : LocalDateTime.of(dpTo.getValue(), LocalTime.of(23, 59)));
            promotion.setDiscountPercentage(parseDecimal(txtPct.getText(), false));
            promotion.setConditions(txtCond.getText());
            promotion.setMinPrice(parseDecimal(txtMin.getText(), true));
            return promotion;
        });
        return dialog.showAndWait();
    }

    private Label fieldLabel(String text) {
        Label label = new Label(text);
        label.setStyle("-fx-font-weight: 700; -fx-text-fill: #334155; -fx-min-width: 150;");
        return label;
    }

    private Promotion copyOf(Promotion source) {
        Promotion promotion = new Promotion();
        promotion.setPromoCode(source.getPromoCode());
        promotion.setPromoName(source.getPromoName());
        promotion.setValidFrom(source.getValidFrom());
        promotion.setValidTo(source.getValidTo());
        promotion.setDiscountPercentage(source.getDiscountPercentage());
        promotion.setConditions(source.getConditions());
        promotion.setMinPrice(source.getMinPrice());
        return promotion;
    }

    private BigDecimal parseDecimal(String value, boolean money) {
        String raw = value == null ? "0" : value.trim();
        if (money) {
            raw = raw.replace(".", "").replace(",", "");
        } else {
            raw = raw.replace(",", ".");
        }
        return new BigDecimal(raw.isBlank() ? "0" : raw);
    }
}

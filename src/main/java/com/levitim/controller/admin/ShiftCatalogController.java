package com.levitim.controller.admin;

import com.levitim.entities.Shift;
import com.levitim.services.ServiceException;
import com.levitim.services.impl.AdministrationService;
import com.levitim.utils.AdminUiGuard;
import com.levitim.utils.ModalUtils;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

public class ShiftCatalogController {

    private static final DateTimeFormatter HM = DateTimeFormatter.ofPattern("HH:mm");

    @FXML
    private TableView<Shift> table;
    @FXML
    private TableColumn<Shift, String> colId;
    @FXML
    private TableColumn<Shift, String> colStart;
    @FXML
    private TableColumn<Shift, String> colEnd;
    @FXML
    private TextField txtId;
    @FXML
    private TextField txtStart;
    @FXML
    private TextField txtEnd;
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
    private boolean isNew;

    @FXML
    public void initialize() {
        colId.setCellValueFactory(new PropertyValueFactory<>("shiftId"));
        colStart.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(
                c.getValue().getStartTime() != null ? c.getValue().getStartTime().format(HM) : ""));
        colEnd.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(
                c.getValue().getEndTime() != null ? c.getValue().getEndTime().format(HM) : ""));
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
            table.setItems(FXCollections.observableArrayList(admin.listShifts()));
            if (!table.getItems().isEmpty()) {
                table.getSelectionModel().selectFirst();
            }
        } catch (ServiceException ex) {
            ModalUtils.showError("Ca làm", ex.getMessage());
        }
    }

    @FXML
    private void onNew() {
        isNew = true;
        table.getSelectionModel().clearSelection();
        txtId.clear();
        txtStart.setText("06:00");
        txtEnd.setText("14:00");
        chkActive.setSelected(true);
    }

    private void load(Shift s, boolean n) {
        isNew = n;
        txtId.setText(s.getShiftId());
        txtStart.setText(s.getStartTime() != null ? s.getStartTime().format(HM) : "");
        txtEnd.setText(s.getEndTime() != null ? s.getEndTime().format(HM) : "");
        chkActive.setSelected(s.getIsActive() == null || s.getIsActive());
    }

    @FXML
    private void onSave() {
        try {
            Shift s = new Shift();
            s.setShiftId(txtId.getText() != null ? txtId.getText().trim() : "");
            s.setStartTime(LocalTime.parse(txtStart.getText().trim(), HM));
            s.setEndTime(LocalTime.parse(txtEnd.getText().trim(), HM));
            s.setIsActive(chkActive.isSelected());
            admin.saveShift(s, isNew || s.getShiftId().isBlank());
            ModalUtils.showInfo("Ca làm", "Đã lưu.");
            refresh();
        } catch (DateTimeParseException e) {
            ModalUtils.showError("Ca làm", "Định dạng giờ HH:mm (VD 06:30).");
        } catch (ServiceException ex) {
            ModalUtils.showError("Ca làm", ex.getMessage());
        }
    }

    @FXML
    private void onDelete() {
        Shift s = table.getSelectionModel().getSelectedItem();
        if (s == null) {
            return;
        }
        if (!ModalUtils.showConfirmation("Xóa", "Xóa ca " + s.getShiftId() + "?")) {
            return;
        }
        try {
            admin.deleteShift(s.getShiftId());
            refresh();
        } catch (ServiceException ex) {
            ModalUtils.showError("Ca làm", ex.getMessage());
        }
    }
}

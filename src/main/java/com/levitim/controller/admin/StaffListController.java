package com.levitim.controller.admin;

import com.levitim.entities.Staff;
import com.levitim.services.ServiceException;
import com.levitim.services.impl.AdministrationService;
import com.levitim.utils.AdminUiGuard;
import com.levitim.utils.ModalUtils;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public class StaffListController {

    @FXML
    private TableView<Staff> table;
    @FXML
    private TableColumn<Staff, String> colId;
    @FXML
    private TableColumn<Staff, String> colName;
    @FXML
    private TableColumn<Staff, String> colPos;
    @FXML
    private TableColumn<Staff, String> colPhone;
    @FXML
    private TextField txtStaffId;
    @FXML
    private TextField txtCccd;
    @FXML
    private TextField txtFullName;
    @FXML
    private DatePicker dpDob;
    @FXML
    private DatePicker dpHire;
    @FXML
    private DatePicker dpContractEnd;
    @FXML
    private CheckBox chkMale;
    @FXML
    private TextField txtPhone;
    @FXML
    private TextField txtEmail;
    @FXML
    private ComboBox<String> cbPosition;
    @FXML
    private Button btnNew;
    @FXML
    private Button btnSave;
    @FXML
    private Button btnDelete;
    @FXML
    private Label lblHint;

    private final AdministrationService admin = new AdministrationService();
    private boolean editingNew;

    @FXML
    public void initialize() {
        colId.setCellValueFactory(new PropertyValueFactory<>("staffId"));
        colName.setCellValueFactory(new PropertyValueFactory<>("fullName"));
        colPos.setCellValueFactory(new PropertyValueFactory<>("staffPosition"));
        colPhone.setCellValueFactory(new PropertyValueFactory<>("phone"));
        cbPosition.setItems(FXCollections.observableArrayList(
                "Manager", "Receptionist", "Security", "Housekeeping"));
        table.getSelectionModel().selectedItemProperty().addListener((o, a, b) -> {
            if (b != null) {
                loadForm(b, false);
            }
        });
        applyRights();
        refresh();
    }

    private void applyRights() {
        boolean ed = AdminUiGuard.isAdmin();
        btnNew.setDisable(!ed);
        btnSave.setDisable(!ed);
        btnDelete.setDisable(!ed);
        lblHint.setText(ed ? "Quản lý (ADMIN): có thể thêm/sửa/xóa nhân viên."
                : "Chế độ xem: chỉ quản lý mới chỉnh sửa được.");
    }

    public void refresh() {
        try {
            List<Staff> list = admin.listStaff();
            table.setItems(FXCollections.observableArrayList(list));
            if (!list.isEmpty() && table.getSelectionModel().getSelectedItem() == null) {
                table.getSelectionModel().selectFirst();
            }
        } catch (ServiceException ex) {
            ModalUtils.showError("Nhân viên", ex.getMessage());
        }
    }

    @FXML
    private void onNew() {
        if (!AdminUiGuard.isAdmin()) {
            return;
        }
        editingNew = true;
        table.getSelectionModel().clearSelection();
        txtStaffId.clear();
        txtCccd.clear();
        txtFullName.clear();
        dpDob.setValue(LocalDate.now().minusYears(25));
        dpHire.setValue(LocalDate.now());
        dpContractEnd.setValue(null);
        chkMale.setSelected(true);
        txtPhone.clear();
        txtEmail.clear();
        cbPosition.getSelectionModel().select("Receptionist");
    }

    private void loadForm(Staff s, boolean isNew) {
        editingNew = isNew;
        txtStaffId.setText(s.getStaffId());
        txtCccd.setText(s.getIdentityCard());
        txtFullName.setText(s.getFullName());
        if (s.getDateOfBirth() != null) {
            dpDob.setValue(s.getDateOfBirth().toLocalDate());
        }
        if (s.getHireDate() != null) {
            dpHire.setValue(s.getHireDate().toLocalDate());
        }
        if (s.getContractEndDate() != null) {
            dpContractEnd.setValue(s.getContractEndDate().toLocalDate());
        } else {
            dpContractEnd.setValue(null);
        }
        chkMale.setSelected(Boolean.TRUE.equals(s.getGender()));
        txtPhone.setText(s.getPhone());
        txtEmail.setText(s.getEmail());
        if (s.getStaffPosition() != null) {
            cbPosition.getSelectionModel().select(s.getStaffPosition());
        }
    }

    @FXML
    private void onSave() {
        if (!AdminUiGuard.isAdmin()) {
            return;
        }
        try {
            Staff s = new Staff();
            s.setStaffId(txtStaffId.getText() != null ? txtStaffId.getText().trim() : "");
            s.setIdentityCard(txtCccd.getText() != null ? txtCccd.getText().trim() : "");
            s.setFullName(txtFullName.getText() != null ? txtFullName.getText().trim() : "");
            LocalDate dob = dpDob.getValue();
            LocalDate hire = dpHire.getValue();
            if (dob == null || hire == null) {
                ModalUtils.showError("Nhân viên", "Chọn ngày sinh và ngày vào làm.");
                return;
            }
            s.setDateOfBirth(dob.atStartOfDay());
            s.setHireDate(hire.atStartOfDay());
            LocalDate ce = dpContractEnd.getValue();
            s.setContractEndDate(ce != null ? ce.atStartOfDay() : null);
            s.setGender(chkMale.isSelected());
            s.setPhone(txtPhone.getText() != null ? txtPhone.getText().trim() : "");
            s.setEmail(txtEmail.getText() != null ? txtEmail.getText().trim() : "");
            String pos = cbPosition.getSelectionModel().getSelectedItem();
            s.setStaffPosition(pos != null ? pos : "Receptionist");
            admin.saveStaff(s, editingNew || s.getStaffId().isBlank());
            ModalUtils.showInfo("Nhân viên", "Đã lưu.");
            refresh();
        } catch (ServiceException ex) {
            ModalUtils.showError("Nhân viên", ex.getMessage());
        }
    }

    @FXML
    private void onDelete() {
        if (!AdminUiGuard.isAdmin()) {
            return;
        }
        Staff sel = table.getSelectionModel().getSelectedItem();
        if (sel == null) {
            ModalUtils.showError("Nhân viên", "Chọn một dòng để xóa.");
            return;
        }
        if (!ModalUtils.showConfirmation("Xác nhận", "Xóa nhân viên " + sel.getFullName() + "?")) {
            return;
        }
        try {
            admin.deleteStaff(sel.getStaffId());
            ModalUtils.showInfo("Nhân viên", "Đã xóa.");
            refresh();
        } catch (ServiceException ex) {
            ModalUtils.showError("Nhân viên", ex.getMessage());
        }
    }
}

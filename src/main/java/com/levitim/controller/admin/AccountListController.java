package com.levitim.controller.admin;

import com.levitim.dto.admin.UserAccountTableRow;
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
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleStringProperty;

import java.util.List;
import java.util.stream.Collectors;

public class AccountListController {

    @FXML
    private TableView<UserAccountTableRow> table;
    @FXML
    private TableColumn<UserAccountTableRow, String> colUser;
    @FXML
    private TableColumn<UserAccountTableRow, String> colRole;
    @FXML
    private TableColumn<UserAccountTableRow, Boolean> colActive;
    @FXML
    private TableColumn<UserAccountTableRow, String> colStaff;
    @FXML
    private TextField txtAccountId;
    @FXML
    private ComboBox<String> cbStaff;
    @FXML
    private TextField txtUsername;
    @FXML
    private PasswordField txtPassword;
    @FXML
    private ComboBox<String> cbRole;
    @FXML
    private CheckBox chkActive;
    @FXML
    private Button btnNew;
    @FXML
    private Button btnSave;
    @FXML
    private Button btnDelete;
    @FXML
    private Label lblHint;

    private final AdministrationService admin = new AdministrationService();
    private boolean creatingNew;

    @FXML
    public void initialize() {
        colUser.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().username()));
        colRole.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().roleName()));
        colActive.setCellValueFactory(c -> new SimpleBooleanProperty(c.getValue().active()));
        colStaff.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().staffFullName()));
        cbRole.setItems(FXCollections.observableArrayList("USER", "ADMIN"));
        table.getSelectionModel().selectedItemProperty().addListener((o, a, b) -> {
            if (b != null) {
                loadRow(b);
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
        txtPassword.setDisable(!ed);
        lblHint.setText(ed ? "ADMIN: tạo tài khoản kèm mật khẩu ban đầu; sửa chỉ vai trò và trạng thái."
                : "Chỉ xem danh sách.");
    }

    public void refresh() {
        try {
            List<UserAccountTableRow> rows = admin.listAccounts();
            table.setItems(FXCollections.observableArrayList(rows));
            reloadStaffComboForCreate();
            if (!rows.isEmpty() && table.getSelectionModel().getSelectedItem() == null) {
                table.getSelectionModel().selectFirst();
            }
        } catch (ServiceException ex) {
            ModalUtils.showError("Tài khoản", ex.getMessage());
        }
    }

    private void reloadStaffComboForCreate() throws ServiceException {
        List<Staff> all = admin.listStaff();
        List<String> idsWithAccount = admin.listAccountStaffIds();
        List<String> free = all.stream()
                .map(Staff::getStaffId)
                .filter(id -> !idsWithAccount.contains(id))
                .collect(Collectors.toList());
        cbStaff.setItems(FXCollections.observableArrayList(free));
    }

    @FXML
    private void onNew() {
        if (!AdminUiGuard.isAdmin()) {
            return;
        }
        creatingNew = true;
        table.getSelectionModel().clearSelection();
        txtAccountId.clear();
        txtUsername.clear();
        txtPassword.clear();
        chkActive.setSelected(true);
        cbRole.getSelectionModel().select("USER");
        txtUsername.setEditable(true);
        txtPassword.setDisable(false);
        cbStaff.setDisable(false);
        try {
            reloadStaffComboForCreate();
        } catch (ServiceException e) {
            ModalUtils.showError("Tài khoản", e.getMessage());
        }
    }

    private void loadRow(UserAccountTableRow r) {
        creatingNew = false;
        txtAccountId.setText(r.accountId());
        txtUsername.setText(r.username());
        txtUsername.setEditable(false);
        txtPassword.clear();
        txtPassword.setDisable(true);
        cbRole.getSelectionModel().select(r.roleName());
        chkActive.setSelected(r.active());
        cbStaff.getItems().clear();
        cbStaff.getItems().add(r.staffId());
        cbStaff.getSelectionModel().select(r.staffId());
        cbStaff.setDisable(true);
    }

    @FXML
    private void onSave() {
        if (!AdminUiGuard.isAdmin()) {
            return;
        }
        try {
            if (creatingNew) {
                String sid = cbStaff.getSelectionModel().getSelectedItem();
                String user = txtUsername.getText() != null ? txtUsername.getText().trim() : "";
                String pw = txtPassword.getText() != null ? txtPassword.getText() : "";
                String role = cbRole.getSelectionModel().getSelectedItem();
                if (sid == null || sid.isBlank()) {
                    ModalUtils.showError("Tài khoản", "Chọn nhân viên chưa có tài khoản.");
                    return;
                }
                admin.createAccount(sid, user, pw, role != null ? role : "USER");
                ModalUtils.showInfo("Tài khoản", "Đã tạo. Hãy thông báo mật khẩu ban đầu cho nhân viên (chỉ lúc này).");
            } else {
                UserAccountTableRow sel = table.getSelectionModel().getSelectedItem();
                if (sel == null) {
                    return;
                }
                String role = cbRole.getSelectionModel().getSelectedItem();
                admin.updateAccountMeta(sel.accountId(), role != null ? role : "USER", chkActive.isSelected());
                ModalUtils.showInfo("Tài khoản", "Đã cập nhật.");
            }
            refresh();
        } catch (ServiceException ex) {
            ModalUtils.showError("Tài khoản", ex.getMessage());
        }
    }

    @FXML
    private void onDelete() {
        if (!AdminUiGuard.isAdmin()) {
            return;
        }
        UserAccountTableRow sel = table.getSelectionModel().getSelectedItem();
        if (sel == null) {
            ModalUtils.showError("Tài khoản", "Chọn tài khoản.");
            return;
        }
        if (!ModalUtils.showConfirmation("Xóa", "Xóa tài khoản " + sel.username() + "?")) {
            return;
        }
        try {
            admin.deleteAccount(sel.accountId());
            ModalUtils.showInfo("Tài khoản", "Đã xóa.");
            refresh();
        } catch (ServiceException ex) {
            ModalUtils.showError("Tài khoản", ex.getMessage());
        }
    }
}

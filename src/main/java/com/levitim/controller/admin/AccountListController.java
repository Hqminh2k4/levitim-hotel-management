package com.levitim.controller.admin;

import com.levitim.dto.admin.UserAccountTableRow;
import com.levitim.entities.Staff;
import com.levitim.services.ServiceException;
import com.levitim.services.impl.AdministrationService;
import com.levitim.utils.AdminUiGuard;
import com.levitim.utils.ModalUtils;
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
import javafx.scene.control.PasswordField;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

public class AccountListController {

    @FXML
    private TableView<UserAccountTableRow> table;
    @FXML
    private TableColumn<UserAccountTableRow, String> colAccountId;
    @FXML
    private TableColumn<UserAccountTableRow, String> colStaffId;
    @FXML
    private TableColumn<UserAccountTableRow, String> colRole;
    @FXML
    private TableColumn<UserAccountTableRow, String> colUser;
    @FXML
    private TableColumn<UserAccountTableRow, String> colActive;
    @FXML
    private Button btnNew;
    @FXML
    private Button btnToggleActive;

    private final AdministrationService admin = new AdministrationService();

    @FXML
    public void initialize() {
        colAccountId.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().accountId()));
        colStaffId.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().staffId()));
        colRole.setCellValueFactory(c -> new SimpleStringProperty("ADMIN".equalsIgnoreCase(c.getValue().roleName()) ? "Quản trị" : "Người dùng"));
        colUser.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().username()));
        colActive.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().active() ? "Đang hoạt động" : "Đã khóa"));
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        applyRights();
        refresh();
    }

    private void applyRights() {
        boolean editable = AdminUiGuard.isAdmin();
        btnNew.setDisable(!editable);
        btnToggleActive.setDisable(!editable);
    }

    public void refresh() {
        try {
            List<UserAccountTableRow> rows = admin.listAccounts();
            table.setItems(FXCollections.observableArrayList(rows));
            if (!rows.isEmpty() && table.getSelectionModel().getSelectedItem() == null) {
                table.getSelectionModel().selectFirst();
            }
        } catch (ServiceException ex) {
            ModalUtils.showError("Tài khoản", ex.getMessage());
        }
    }

    @FXML
    private void onNew() {
        if (!AdminUiGuard.isAdmin()) {
            return;
        }
        try {
            Optional<CreateAccountInput> input = showCreateDialog();
            if (input.isEmpty()) {
                return;
            }
            CreateAccountInput value = input.get();
            admin.createAccount(value.staffId(), value.username(), value.password(), value.roleName());
            ModalUtils.showInfo("Tài khoản", "Đã tạo tài khoản. Mật khẩu ban đầu chỉ hiển thị trong lần tạo này.");
            refresh();
        } catch (ServiceException ex) {
            ModalUtils.showError("Tài khoản", ex.getMessage());
        }
    }

    @FXML
    private void onToggleActive() {
        if (!AdminUiGuard.isAdmin()) {
            return;
        }
        UserAccountTableRow selected = table.getSelectionModel().getSelectedItem();
        if (selected == null) {
            ModalUtils.showError("Tài khoản", "Chọn một tài khoản.");
            return;
        }
        boolean nextActive = !selected.active();
        String action = nextActive ? "mở" : "khóa";
        if (!ModalUtils.showConfirmation("Tài khoản", "Bạn muốn " + action + " tài khoản " + selected.username() + "?")) {
            return;
        }
        try {
            admin.updateAccountMeta(selected.accountId(), selected.roleName(), nextActive);
            ModalUtils.showInfo("Tài khoản", "Đã " + action + " tài khoản.");
            refresh();
        } catch (ServiceException ex) {
            ModalUtils.showError("Tài khoản", ex.getMessage());
        }
    }

    private Optional<CreateAccountInput> showCreateDialog() {
        Dialog<CreateAccountInput> dialog = new Dialog<>();
        if (table != null && table.getScene() != null) {
            dialog.initOwner(table.getScene().getWindow());
        }
        dialog.setTitle("Tạo tài khoản");
        dialog.setHeaderText("Tạo tài khoản mới");
        ButtonType createType = new ButtonType("Tạo", ButtonBar.ButtonData.OK_DONE);
        ButtonType cancelType = new ButtonType("Hủy", ButtonBar.ButtonData.CANCEL_CLOSE);
        dialog.getDialogPane().getButtonTypes().setAll(createType, cancelType);

        ComboBox<String> cbStaff = new ComboBox<>();
        cbStaff.setMaxWidth(Double.MAX_VALUE);
        cbStaff.setItems(FXCollections.observableArrayList(loadFreeStaffLabels()));
        ComboBox<String> cbRole = new ComboBox<>();
        cbRole.setMaxWidth(Double.MAX_VALUE);
        cbRole.setItems(FXCollections.observableArrayList("USER", "ADMIN"));
        cbRole.getSelectionModel().select("USER");
        TextField txtUsername = new TextField();
        txtUsername.setMaxWidth(Double.MAX_VALUE);
        PasswordField txtPassword = new PasswordField();
        txtPassword.setMaxWidth(Double.MAX_VALUE);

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

        grid.add(fieldLabel("Nhân viên"), 0, 0);
        grid.add(cbStaff, 1, 0);
        grid.add(fieldLabel("Tên đăng nhập"), 0, 1);
        grid.add(txtUsername, 1, 1);
        grid.add(fieldLabel("Mật khẩu"), 0, 2);
        grid.add(txtPassword, 1, 2);
        grid.add(fieldLabel("Vai trò"), 0, 3);
        grid.add(cbRole, 1, 3);

        dialog.getDialogPane().setContent(grid);
        ModalUtils.applyStylesheet(dialog.getDialogPane());
        dialog.getDialogPane().getStyleClass().add("app-alert-prompt");
        dialog.getDialogPane().setMinWidth(430);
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
        Node createButton = dialog.getDialogPane().lookupButton(createType);
        if (createButton != null) {
            createButton.addEventFilter(ActionEvent.ACTION, e -> {
                if (cbStaff.getSelectionModel().getSelectedItem() == null) {
                    e.consume();
                    ModalUtils.showError("Tài khoản", "Chọn nhân viên cần cấp tài khoản.");
                    return;
                }
                if (txtUsername.getText() == null || txtUsername.getText().trim().isBlank()) {
                    e.consume();
                    ModalUtils.showError("Tài khoản", "Nhập tên đăng nhập.");
                    return;
                }
                if (txtPassword.getText() == null || txtPassword.getText().length() < 6) {
                    e.consume();
                    ModalUtils.showError("Tài khoản", "Mật khẩu ban đầu cần ít nhất 6 ký tự.");
                    return;
                }
                try {
                    admin.createAccount(
                            staffIdFromLabel(cbStaff.getSelectionModel().getSelectedItem()),
                            txtUsername.getText(),
                            txtPassword.getText(),
                            cbRole.getSelectionModel().getSelectedItem());
                    ModalUtils.showInfo("Tài khoản", "Đã tạo tài khoản. Mật khẩu ban đầu chỉ hiển thị trong lần tạo này.");
                    refresh();
                    e.consume();
                    dialog.close();
                } catch (ServiceException ex) {
                    e.consume();
                    ModalUtils.showError("Tài khoản", ex.getMessage());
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

    private List<String> loadFreeStaffLabels() {
        List<Staff> all = admin.listStaff();
        List<String> idsWithAccount = admin.listAccountStaffIds();
        return all.stream()
                .filter(s -> s.getStaffId() != null && !idsWithAccount.contains(s.getStaffId()))
                .filter(s -> "Receptionist".equalsIgnoreCase(s.getStaffPosition())
                        || "Lễ tân".equalsIgnoreCase(s.getStaffPosition())
                        || "Manager".equalsIgnoreCase(s.getStaffPosition())
                        || "Quản lý".equalsIgnoreCase(s.getStaffPosition()))
                .map(s -> s.getStaffId() + " - " + (s.getFullName() == null ? "" : s.getFullName()))
                .collect(Collectors.toList());
    }

    private static String staffIdFromLabel(String label) {
        if (label == null) {
            return null;
        }
        int sep = label.indexOf(" - ");
        return sep > 0 ? label.substring(0, sep).trim() : label.trim();
    }

    private record CreateAccountInput(String staffId, String username, String password, String roleName) {
    }
}

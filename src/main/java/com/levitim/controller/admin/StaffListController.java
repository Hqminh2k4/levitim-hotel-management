package com.levitim.controller.admin;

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
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;

public class StaffListController {

    @FXML
    private TableView<Staff> table;
    @FXML
    private TableColumn<Staff, String> colId;
    @FXML
    private TableColumn<Staff, String> colIdentity;
    @FXML
    private TableColumn<Staff, String> colName;
    @FXML
    private TableColumn<Staff, String> colDob;
    @FXML
    private TableColumn<Staff, String> colHire;
    @FXML
    private TableColumn<Staff, String> colContractEnd;
    @FXML
    private TableColumn<Staff, String> colGender;
    @FXML
    private TableColumn<Staff, String> colPhone;
    @FXML
    private TableColumn<Staff, String> colEmail;
    @FXML
    private TableColumn<Staff, String> colPos;
    @FXML
    private Button btnNew;
    @FXML
    private Button btnEdit;
    @FXML
    private Button btnToggleActive;


    private final AdministrationService admin = new AdministrationService();
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    @FXML
    public void initialize() {
        colId.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getStaffId()));
        colIdentity.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getIdentityCard()));
        colName.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getFullName()));
        colDob.setCellValueFactory(c -> new SimpleStringProperty(formatDate(c.getValue().getDateOfBirth())));
        colHire.setCellValueFactory(c -> new SimpleStringProperty(formatDate(c.getValue().getHireDate())));
        colContractEnd.setCellValueFactory(c -> new SimpleStringProperty(formatDate(c.getValue().getContractEndDate())));
        colGender.setCellValueFactory(c -> new SimpleStringProperty(Boolean.TRUE.equals(c.getValue().getGender()) ? "Nam" : "Nữ"));
        colPhone.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getPhone()));
        colEmail.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getEmail()));
        colPos.setCellValueFactory(c -> new SimpleStringProperty(toPositionVi(c.getValue().getStaffPosition())));
        table.setColumnResizePolicy(TableView.UNCONSTRAINED_RESIZE_POLICY);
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
        showStaffDialog(null).ifPresent(staff -> saveStaff(staff, true));
    }

    @FXML
    private void onEdit() {
        if (!AdminUiGuard.isAdmin()) {
            return;
        }
        Staff selected = table.getSelectionModel().getSelectedItem();
        if (selected == null) {
            ModalUtils.showError("Nhân viên", "Chọn một nhân viên.");
            return;
        }
        showStaffDialog(selected).ifPresent(staff -> saveStaff(staff, false));
    }

    @FXML
    private void onToggleActive() {
        if (!AdminUiGuard.isAdmin()) {
            return;
        }
        Staff selected = table.getSelectionModel().getSelectedItem();
        if (selected == null) {
            ModalUtils.showError("Nhân viên", "Chọn một nhân viên.");
            return;
        }
        Staff updated = copyOf(selected);
        boolean active = selected.getContractEndDate() == null || !selected.getContractEndDate().isBefore(LocalDateTime.now());
        if (active) {
            if (!ModalUtils.showConfirmation("Nhân viên", "Ngưng hợp đồng nhân viên " + selected.getFullName() + "?")) {
                return;
            }
            updated.setContractEndDate(LocalDate.now().atStartOfDay());
        } else {
            if (!ModalUtils.showConfirmation("Nhân viên", "Mở lại hợp đồng nhân viên " + selected.getFullName() + "?")) {
                return;
            }
            updated.setContractEndDate(null);
        }
        saveStaff(updated, false);
    }

    private void saveStaff(Staff staff, boolean isNew) {
        try {
            admin.saveStaff(staff, isNew);
            ModalUtils.showInfo("Nhân viên", isNew
                    ? "Đã thêm nhân viên " + textOrId(staff) + "."
                    : "Đã cập nhật nhân viên " + textOrId(staff) + ".");
            refresh();
        } catch (ServiceException ex) {
            ModalUtils.showError("Nhân viên", ex.getMessage());
        }
    }

    private Optional<Staff> showStaffDialog(Staff existing) {
        Dialog<Staff> dialog = new Dialog<>();
        if (table != null && table.getScene() != null) {
            dialog.initOwner(table.getScene().getWindow());
        }
        boolean creating = existing == null;
        dialog.setTitle(creating ? "Thêm nhân viên" : "Sửa nhân viên");
        dialog.setHeaderText(creating ? "Tạo nhân viên mới" : "Cập nhật nhân viên " + existing.getStaffId());
        ButtonType saveType = new ButtonType("Lưu", ButtonBar.ButtonData.OK_DONE);
        ButtonType cancelType = new ButtonType("Hủy", ButtonBar.ButtonData.CANCEL_CLOSE);
        dialog.getDialogPane().getButtonTypes().setAll(saveType, cancelType);

        TextField txtId = new TextField(existing == null ? "" : existing.getStaffId());
        txtId.setEditable(false);
        txtId.setPromptText("Tự động tạo khi lưu");
        TextField txtIdentity = new TextField(existing == null ? "" : existing.getIdentityCard());
        txtIdentity.setPromptText("12 chữ số CCCD");
        TextField txtName = new TextField(existing == null ? "" : existing.getFullName());
        DatePicker dpDob = new DatePicker(existing == null || existing.getDateOfBirth() == null ? LocalDate.now().minusYears(25) : existing.getDateOfBirth().toLocalDate());
        DatePicker dpHire = new DatePicker(existing == null || existing.getHireDate() == null ? LocalDate.now() : existing.getHireDate().toLocalDate());
        DatePicker dpContract = new DatePicker(existing == null || existing.getContractEndDate() == null ? null : existing.getContractEndDate().toLocalDate());
        CheckBox chkMale = new CheckBox("Nam");
        chkMale.setSelected(existing == null || Boolean.TRUE.equals(existing.getGender()));
        TextField txtPhone = new TextField(existing == null ? "" : existing.getPhone());
        TextField txtEmail = new TextField(existing == null ? "" : existing.getEmail());
        ComboBox<String> cbPosition = new ComboBox<>(FXCollections.observableArrayList("Quản lý", "Lễ tân", "Bảo vệ", "Buồng phòng"));
        cbPosition.getSelectionModel().select(toPositionVi(existing == null ? null : existing.getStaffPosition()));
        Label identityError = validationLabel();
        Label nameError = validationLabel();
        Label dateError = validationLabel();
        Label phoneError = validationLabel();
        Label emailError = validationLabel();

        txtId.setMaxWidth(Double.MAX_VALUE);
        txtIdentity.setMaxWidth(Double.MAX_VALUE);
        txtName.setMaxWidth(Double.MAX_VALUE);
        dpDob.setMaxWidth(Double.MAX_VALUE);
        dpHire.setMaxWidth(Double.MAX_VALUE);
        dpContract.setMaxWidth(Double.MAX_VALUE);
        chkMale.setMaxWidth(Double.MAX_VALUE);
        txtPhone.setMaxWidth(Double.MAX_VALUE);
        txtEmail.setMaxWidth(Double.MAX_VALUE);
        cbPosition.setMaxWidth(Double.MAX_VALUE);

        GridPane grid = new GridPane();
        grid.setHgap(14);
        grid.setVgap(14);
        grid.getStyleClass().add("guest-form-grid");
        grid.setStyle("-fx-padding: 20; -fx-background-color: white;");

        javafx.scene.layout.ColumnConstraints col1 = new javafx.scene.layout.ColumnConstraints();
        col1.setMinWidth(150);
        col1.setPrefWidth(150);
        javafx.scene.layout.ColumnConstraints col2 = new javafx.scene.layout.ColumnConstraints();
        col2.setHgrow(javafx.scene.layout.Priority.ALWAYS);
        grid.getColumnConstraints().addAll(col1, col2);

        grid.add(fieldLabel("Mã nhân viên"), 0, 0);
        grid.add(txtId, 1, 0);
        grid.add(fieldLabel("CCCD"), 0, 1);
        grid.add(new VBox(4, txtIdentity, identityError), 1, 1);
        grid.add(fieldLabel("Họ và tên"), 0, 2);
        grid.add(new VBox(4, txtName, nameError), 1, 2);
        grid.add(fieldLabel("Ngày sinh"), 0, 3);
        grid.add(dpDob, 1, 3);
        grid.add(fieldLabel("Ngày vào làm"), 0, 4);
        grid.add(dpHire, 1, 4);
        grid.add(fieldLabel("Ngày hết hợp đồng"), 0, 5);
        grid.add(new VBox(4, dpContract, dateError), 1, 5);
        grid.add(fieldLabel("Giới tính"), 0, 6);
        grid.add(chkMale, 1, 6);
        grid.add(fieldLabel("Số điện thoại"), 0, 7);
        grid.add(new VBox(4, txtPhone, phoneError), 1, 7);
        grid.add(fieldLabel("Thư điện tử"), 0, 8);
        grid.add(new VBox(4, txtEmail, emailError), 1, 8);
        grid.add(fieldLabel("Chức vụ"), 0, 9);
        grid.add(cbPosition, 1, 9);
        dialog.getDialogPane().setContent(grid);
        ModalUtils.applyStylesheet(dialog.getDialogPane());
        dialog.getDialogPane().getStyleClass().add("app-alert-prompt");
        dialog.getDialogPane().setMinWidth(520);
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
                identityError.setText("");
                nameError.setText("");
                dateError.setText("");
                phoneError.setText("");
                emailError.setText("");
                boolean invalid = false;
                String identity = text(txtIdentity);
                if (!identity.matches("\\d{12}")) {
                    identityError.setText("CCCD nhân viên phải gồm đúng 12 chữ số.");
                    invalid = true;
                }
                if (text(txtName).isBlank()) {
                    nameError.setText("Nhập họ và tên nhân viên.");
                    invalid = true;
                }
                if (dpDob.getValue() == null || dpHire.getValue() == null) {
                    dateError.setText("Chọn ngày sinh và ngày vào làm.");
                    invalid = true;
                } else if (dpContract.getValue() != null && !dpContract.getValue().isAfter(dpHire.getValue())) {
                    dateError.setText("Ngày hết hợp đồng phải sau ngày vào làm.");
                    invalid = true;
                }
                if (!text(txtPhone).matches("0\\d{9}")) {
                    phoneError.setText("Số điện thoại phải gồm 10 chữ số và bắt đầu bằng 0.");
                    invalid = true;
                }
                String email = text(txtEmail);
                if (email.isBlank() || !email.matches("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$")) {
                    emailError.setText("Thư điện tử không hợp lệ.");
                    invalid = true;
                }
                if (invalid) {
                    e.consume();
                    return;
                }
                try {
                    Staff staff = existing == null ? new Staff() : copyOf(existing);
                    staff.setIdentityCard(text(txtIdentity));
                    staff.setFullName(text(txtName));
                    staff.setDateOfBirth(dpDob.getValue() == null ? null : dpDob.getValue().atStartOfDay());
                    staff.setHireDate(dpHire.getValue() == null ? null : dpHire.getValue().atStartOfDay());
                    staff.setContractEndDate(dpContract.getValue() == null ? null : dpContract.getValue().atStartOfDay());
                    staff.setGender(chkMale.isSelected());
                    staff.setPhone(text(txtPhone));
                    staff.setEmail(text(txtEmail));
                    staff.setStaffPosition(toPositionCode(cbPosition.getSelectionModel().getSelectedItem()));
                    admin.saveStaff(staff, creating);
                    ModalUtils.showInfo("Nhân viên", creating
                            ? "Đã thêm nhân viên " + textOrId(staff) + "."
                            : "Đã cập nhật nhân viên " + textOrId(staff) + ".");
                    refresh();
                    e.consume();
                    dialog.close();
                } catch (ServiceException ex) {
                    e.consume();
                    ModalUtils.showError("Nhân viên", ex.getMessage());
                }
            });
        }

        dialog.setResultConverter(btn -> null);
        return dialog.showAndWait();
    }

    private Label fieldLabel(String text) {
        Label label = new Label(text);
        label.setStyle("-fx-font-weight: 700; -fx-text-fill: #334155; -fx-min-width: 150;");
        return label;
    }

    private Label validationLabel() {
        Label label = new Label();
        label.setStyle("-fx-text-fill: #dc2626; -fx-font-size: 12px; -fx-font-weight: 700;");
        label.setWrapText(true);
        return label;
    }

    private String toPositionVi(String code) {
        return switch (code == null ? "" : code) {
            case "Manager", "Quản lý" -> "Quản lý";
            case "Security", "Bảo vệ" -> "Bảo vệ";
            case "Housekeeping", "Buồng phòng" -> "Buồng phòng";
            default -> "Lễ tân";
        };
    }

    private String toPositionCode(String label) {
        return switch (label == null ? "" : label) {
            case "Quản lý" -> "Manager";
            case "Bảo vệ" -> "Security";
            case "Buồng phòng" -> "Housekeeping";
            default -> "Receptionist";
        };
    }

    private Staff copyOf(Staff source) {
        Staff staff = new Staff();
        staff.setStaffId(source.getStaffId());
        staff.setIdentityCard(source.getIdentityCard());
        staff.setFullName(source.getFullName());
        staff.setDateOfBirth(source.getDateOfBirth());
        staff.setHireDate(source.getHireDate());
        staff.setContractEndDate(source.getContractEndDate());
        staff.setGender(source.getGender());
        staff.setPhone(source.getPhone());
        staff.setEmail(source.getEmail());
        staff.setStaffPosition(source.getStaffPosition());
        return staff;
    }

    private String text(TextField field) {
        return field.getText() == null ? "" : field.getText().trim();
    }

    private String textOrId(Staff staff) {
        if (staff == null) {
            return "";
        }
        String name = staff.getFullName();
        return name != null && !name.isBlank() ? name.trim() : staff.getStaffId();
    }

    private static String formatDate(LocalDateTime value) {
        return value == null ? "" : value.toLocalDate().format(DATE);
    }
}

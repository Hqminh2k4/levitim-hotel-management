package com.levitim.controller.admin;

import com.levitim.entities.CashFloatConfig;
import com.levitim.entities.Shift;
import com.levitim.entities.ShiftRecord;
import com.levitim.entities.Staff;
import com.levitim.entities.UserAccount;
import com.levitim.services.ServiceException;
import com.levitim.services.impl.AdministrationService;
import com.levitim.utils.AdminUiGuard;
import com.levitim.utils.ModalUtils;
import com.levitim.utils.SessionManager;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.TextFormatter;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

public class ShiftCatalogController {

    private static final DateTimeFormatter HM = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final NumberFormat MONEY = NumberFormat.getNumberInstance(Locale.forLanguageTag("vi-VN"));

    @FXML private TableView<Shift> table;
    @FXML private TableColumn<Shift, String> colId;
    @FXML private TableColumn<Shift, String> colStart;
    @FXML private TableColumn<Shift, String> colEnd;
    @FXML private TableColumn<Shift, String> colActive;
    @FXML private ComboBox<String> cbShiftStatusFilter;
    @FXML private Button btnNew;
    @FXML private Button btnEdit;
    @FXML private Button btnToggleActive;

    @FXML private TableView<ShiftRecord> tblRecord;
    @FXML private TableColumn<ShiftRecord, String> colRecordId;
    @FXML private TableColumn<ShiftRecord, String> colRecordShift;
    @FXML private TableColumn<ShiftRecord, String> colRecordStaff;
    @FXML private TableColumn<ShiftRecord, String> colRecordStaffName;
    @FXML private TableColumn<ShiftRecord, String> colRecordDate;
    @FXML private TableColumn<ShiftRecord, String> colRecordFloat;
    @FXML private TableColumn<ShiftRecord, String> colRecordOpen;
    @FXML private TableColumn<ShiftRecord, String> colRecordClose;
    @FXML private TableColumn<ShiftRecord, String> colRecordCash;
    @FXML private TableColumn<ShiftRecord, String> colRecordTransfer;
    @FXML private TableColumn<ShiftRecord, String> colRecordPaidOut;
    @FXML private TableColumn<ShiftRecord, String> colRecordRemarks;
    @FXML private TableColumn<ShiftRecord, String> colRecordVaulted;
    @FXML private DatePicker dpRecordDateFilter;
    @FXML private TextField txtRecordStaffFilter;
    @FXML private ComboBox<String> cbRecordVaultFilter;
    @FXML private Button btnRecordNew;
    @FXML private Button btnRecordTransfer;
    @FXML private Button btnRecordVault;
    @FXML private Label lblRecordHint;

    @FXML private TableView<CashFloatConfig> tblFloat;
    @FXML private TableColumn<CashFloatConfig, String> colFloatId;
    @FXML private TableColumn<CashFloatConfig, String> colFloatAmount;
    @FXML private TableColumn<CashFloatConfig, String> colFloatFrom;
    @FXML private TableColumn<CashFloatConfig, String> colFloatTo;
    @FXML private TableColumn<CashFloatConfig, String> colFloatRemarks;
    @FXML private DatePicker dpFloatEffectiveFilter;
    @FXML private Button btnFloatNew;
    @FXML private Button btnFloatEdit;
    @FXML private Button btnFloatDeactivate;

    private final AdministrationService admin = new AdministrationService();
    private Map<String, Shift> shiftById = Map.of();
    private Map<String, Staff> staffById = Map.of();
    private final List<Shift> allShifts = new ArrayList<>();
    private final List<ShiftRecord> allShiftRecords = new ArrayList<>();
    private final List<CashFloatConfig> allFloatConfigs = new ArrayList<>();

    @FXML
    public void initialize() {
        setupShiftTable();
        setupRecordTable();
        setupFloatTable();
        setupFilters();
        applyRights();
        refresh();
        refreshFloatConfigs();
        refreshRecords();
    }

    private void setupShiftTable() {
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        colId.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getShiftId()));
        colStart.setCellValueFactory(c -> new SimpleStringProperty(formatTime(c.getValue().getStartTime())));
        colEnd.setCellValueFactory(c -> new SimpleStringProperty(formatTime(c.getValue().getEndTime())));
        colActive.setCellValueFactory(c -> new SimpleStringProperty(Boolean.TRUE.equals(c.getValue().getIsActive()) ? "Đang hoạt động" : "Ngưng hoạt động"));
    }

    private void setupRecordTable() {
        tblRecord.setColumnResizePolicy(TableView.UNCONSTRAINED_RESIZE_POLICY);
        colRecordId.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getRecordId()));
        colRecordShift.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getShiftId()));
        colRecordStaff.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getStaffId()));
        colRecordStaffName.setCellValueFactory(c -> new SimpleStringProperty(staffName(c.getValue().getStaffId())));
        colRecordDate.setCellValueFactory(c -> new SimpleStringProperty(formatDate(c.getValue().getWorkingDate())));
        colRecordFloat.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getFloatConfigId()));
        colRecordOpen.setCellValueFactory(c -> new SimpleStringProperty(formatDateTime(c.getValue().getActualOpenTime())));
        colRecordClose.setCellValueFactory(c -> new SimpleStringProperty(formatDateTime(c.getValue().getActualCloseTime())));
        colRecordCash.setCellValueFactory(c -> new SimpleStringProperty(formatMoney(c.getValue().getCashCollected())));
        colRecordTransfer.setCellValueFactory(c -> new SimpleStringProperty(formatMoney(c.getValue().getTransferCollected())));
        colRecordPaidOut.setCellValueFactory(c -> new SimpleStringProperty(formatMoney(c.getValue().getTransferPaidOut())));
        colRecordRemarks.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getRemarks()));
        colRecordVaulted.setCellValueFactory(c -> new SimpleStringProperty(Boolean.TRUE.equals(c.getValue().getIsVaulted()) ? "Đã nộp" : "Chưa nộp"));
        tblRecord.setRowFactory(tv -> {
            TableRow<ShiftRecord> row = new TableRow<>();
            row.setTooltip(new Tooltip("Chọn một dòng rồi dùng nút Chuyển giao ca hoặc Nộp két."));
            return row;
        });
    }

    private void setupFloatTable() {
        tblFloat.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        colFloatId.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getConfigId()));
        colFloatAmount.setCellValueFactory(c -> new SimpleStringProperty(formatMoney(c.getValue().getFloatAmount())));
        colFloatFrom.setCellValueFactory(c -> new SimpleStringProperty(formatDateTime(c.getValue().getValidFrom())));
        colFloatTo.setCellValueFactory(c -> new SimpleStringProperty(formatDateTime(c.getValue().getValidTo())));
        colFloatRemarks.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getRemarks()));
    }

    private void setupFilters() {
        cbShiftStatusFilter.getItems().setAll("Tất cả", "Hoạt động", "Ngưng hoạt động");
        cbShiftStatusFilter.getSelectionModel().selectFirst();
        cbShiftStatusFilter.valueProperty().addListener((obs, old, value) -> applyShiftFilter());

        cbRecordVaultFilter.getItems().setAll("Tất cả", "Đã nộp", "Chưa nộp");
        cbRecordVaultFilter.getSelectionModel().selectFirst();
        if (lblRecordHint != null) {
            lblRecordHint.setText("Mẹo: chọn một dòng phân công rồi nhấn Nộp két để xác nhận nộp két.");
        }
        dpRecordDateFilter.valueProperty().addListener((obs, old, value) -> applyRecordFilter());
        txtRecordStaffFilter.textProperty().addListener((obs, old, value) -> applyRecordFilter());
        cbRecordVaultFilter.valueProperty().addListener((obs, old, value) -> applyRecordFilter());

        dpFloatEffectiveFilter.valueProperty().addListener((obs, old, value) -> applyFloatFilter());
    }

    private void applyRights() {
        boolean editable = AdminUiGuard.isAdmin();
        btnNew.setDisable(!editable);
        btnEdit.setDisable(!editable);
        btnToggleActive.setDisable(!editable);
        btnRecordNew.setDisable(!editable);
        btnRecordTransfer.setDisable(!editable);
        if (btnRecordVault != null) {
            btnRecordVault.setDisable(!canManageVault());
        }
        btnFloatNew.setDisable(!editable);
        btnFloatEdit.setDisable(!editable);
        if (btnFloatDeactivate != null) {
            btnFloatDeactivate.setDisable(!editable);
        }
    }

    public void refresh() {
        try {
            List<Shift> shifts = admin.listShifts();
            allShifts.clear();
            allShifts.addAll(shifts);
            shiftById = shifts.stream().collect(Collectors.toMap(Shift::getShiftId, Function.identity(), (a, b) -> a));
            applyShiftFilter();
            if (!table.getItems().isEmpty() && table.getSelectionModel().getSelectedItem() == null) {
                table.getSelectionModel().selectFirst();
            }
        } catch (ServiceException ex) {
            ModalUtils.showError("Ca làm", ex.getMessage());
        }
    }

    @FXML
    public void refreshRecords() {
        try {
            refreshLookups();
            allShiftRecords.clear();
            allShiftRecords.addAll(admin.listShiftRecords());
            applyRecordFilter();
        } catch (ServiceException ex) {
            ModalUtils.showError("Phân công ca", ex.getMessage());
        }
    }

    @FXML
    public void refreshFloatConfigs() {
        try {
            allFloatConfigs.clear();
            allFloatConfigs.addAll(admin.listCashFloatConfigs());
            applyFloatFilter();
            if (!tblFloat.getItems().isEmpty() && tblFloat.getSelectionModel().getSelectedItem() == null) {
                tblFloat.getSelectionModel().selectFirst();
            }
        } catch (ServiceException ex) {
            ModalUtils.showError("Tiền định mức ca", ex.getMessage());
        }
    }

    private void refreshLookups() {
        List<Staff> staff = admin.listStaff();
        staffById = staff.stream().collect(Collectors.toMap(Staff::getStaffId, Function.identity(), (a, b) -> a));
        if (shiftById.isEmpty()) {
            refresh();
        }
        if (allFloatConfigs.isEmpty()) {
            refreshFloatConfigs();
        }
    }

    private void applyShiftFilter() {
        String filter = cbShiftStatusFilter != null ? cbShiftStatusFilter.getValue() : "Tất cả";
        List<Shift> rows = allShifts.stream()
                .filter(s -> {
                    boolean active = Boolean.TRUE.equals(s.getIsActive());
                    if ("Hoạt động".equals(filter)) return active;
                    if ("Ngưng hoạt động".equals(filter)) return !active;
                    return true;
                })
                .toList();
        table.setItems(FXCollections.observableArrayList(rows));
    }

    private void applyRecordFilter() {
        LocalDate date = dpRecordDateFilter != null ? dpRecordDateFilter.getValue() : null;
        String staffKeyword = txtRecordStaffFilter != null && txtRecordStaffFilter.getText() != null
                ? txtRecordStaffFilter.getText().trim().toLowerCase(Locale.ROOT)
                : "";
        String vaultFilter = cbRecordVaultFilter != null ? cbRecordVaultFilter.getValue() : "Tất cả";
        List<ShiftRecord> rows = allShiftRecords.stream()
                .filter(r -> date == null || (r.getWorkingDate() != null && r.getWorkingDate().toLocalDate().equals(date)))
                .filter(r -> staffKeyword.isBlank() || staffLabel(r.getStaffId()).toLowerCase(Locale.ROOT).contains(staffKeyword))
                .filter(r -> {
                    boolean vaulted = Boolean.TRUE.equals(r.getIsVaulted());
                    if ("Đã nộp".equals(vaultFilter)) return vaulted;
                    if ("Chưa nộp".equals(vaultFilter)) return !vaulted;
                    return true;
                })
                .toList();
        tblRecord.setItems(FXCollections.observableArrayList(rows));
    }

    private void applyFloatFilter() {
        LocalDate effectiveDate = dpFloatEffectiveFilter != null ? dpFloatEffectiveFilter.getValue() : null;
        List<CashFloatConfig> rows = allFloatConfigs.stream()
                .filter(c -> effectiveDate == null || isConfigEffectiveOn(c, effectiveDate))
                .toList();
        tblFloat.setItems(FXCollections.observableArrayList(rows));
    }

    private static boolean isConfigEffectiveOn(CashFloatConfig config, LocalDate date) {
        LocalDate from = config.getValidFrom() != null ? config.getValidFrom().toLocalDate() : null;
        LocalDate to = config.getValidTo() != null ? config.getValidTo().toLocalDate() : null;
        return (from == null || !from.isAfter(date)) && (to == null || !to.isBefore(date));
    }

    @FXML
    private void onNew() {
        if (!AdminUiGuard.isAdmin()) return;
        showShiftDialog(null).ifPresent(shift -> saveShift(shift, true));
    }

    @FXML
    private void onEdit() {
        if (!AdminUiGuard.isAdmin()) return;
        Shift selected = table.getSelectionModel().getSelectedItem();
        if (selected == null) {
            ModalUtils.showError("Ca làm", "Chọn một ca làm.");
            return;
        }
        showShiftDialog(selected).ifPresent(shift -> saveShift(shift, false));
    }

    @FXML
    private void onToggleActive() {
        if (!AdminUiGuard.isAdmin()) return;
        Shift selected = table.getSelectionModel().getSelectedItem();
        if (selected == null) {
            ModalUtils.showError("Ca làm", "Chọn một ca làm.");
            return;
        }
        Shift updated = copyShift(selected);
        boolean nextActive = !Boolean.TRUE.equals(selected.getIsActive());
        String action = nextActive ? "mở" : "khóa";
        if (!ModalUtils.showConfirmation("Ca làm", "Bạn muốn " + action + " ca " + selected.getShiftId() + "?")) {
            return;
        }
        updated.setIsActive(nextActive);
        saveShift(updated, false);
    }

    @FXML
    private void onRecordNew() {
        if (!AdminUiGuard.isAdmin()) return;
        showRecordDialog().ifPresent(record -> {
            ModalUtils.showInfo("Phân công ca", "Đã thêm phân công.");
            refreshRecords();
        });
    }

    @FXML
    private void onRecordTransfer() {
        if (!AdminUiGuard.isAdmin()) return;
        ShiftRecord selected = tblRecord.getSelectionModel().getSelectedItem();
        if (selected == null) {
            ModalUtils.showError("Chuyển giao ca", "Chọn một phân công ca cần chuyển giao.");
            return;
        }
        showRecordTransferDialog(selected).ifPresent(updated -> {
            ModalUtils.showInfo("Chuyển giao ca", "Đã chuyển giao ca cho nhân viên mới.");
            refreshRecords();
        });
    }

    @FXML
    private void onRecordVault() {
        ShiftRecord selected = tblRecord.getSelectionModel().getSelectedItem();
        if (selected == null) {
            ModalUtils.showError("Nộp két", "Chọn một phân công ca cần nộp két.");
            return;
        }
        handleVaultRow(selected);
    }

    @FXML
    private void onFloatNew() {
        if (!AdminUiGuard.isAdmin()) return;
        showFloatDialog(null).ifPresent(config -> saveFloat(config, true));
    }

    @FXML
    private void onFloatEdit() {
        if (!AdminUiGuard.isAdmin()) return;
        CashFloatConfig selected = tblFloat.getSelectionModel().getSelectedItem();
        if (selected == null) {
            ModalUtils.showError("Tiền định mức ca", "Chọn một cấu hình.");
            return;
        }
        showFloatDialog(selected).ifPresent(config -> saveFloat(config, false));
    }

    @FXML
    private void onFloatDeactivate() {
        if (!AdminUiGuard.isAdmin()) return;
        CashFloatConfig selected = tblFloat.getSelectionModel().getSelectedItem();
        if (selected == null) {
            ModalUtils.showError("Tiền định mức ca", "Chọn một cấu hình cần ngưng hiệu lực.");
            return;
        }
        if (selected.getValidTo() != null && selected.getValidTo().isBefore(LocalDateTime.now())) {
            ModalUtils.showInfo("Tiền định mức ca", "Cấu hình này đã ngưng hiệu lực.");
            return;
        }
        if (!ModalUtils.showConfirmation("Tiền định mức ca", "Ngưng hiệu lực cấu hình " + selected.getConfigId() + "?")) {
            return;
        }
        CashFloatConfig updated = copyFloat(selected);
        updated.setValidTo(LocalDateTime.now().minusSeconds(1));
        saveFloat(updated, false);
    }

    private void saveShift(Shift shift, boolean isNew) {
        try {
            admin.saveShift(shift, isNew);
            ModalUtils.showInfo("Ca làm", "Đã lưu.");
            refresh();
            refreshRecords();
        } catch (ServiceException ex) {
            ModalUtils.showError("Ca làm", ex.getMessage());
        }
    }

    private void saveFloat(CashFloatConfig config, boolean isNew) {
        try {
            admin.saveCashFloatConfig(config, isNew);
            ModalUtils.showInfo("Tiền định mức ca", "Đã lưu.");
            refreshFloatConfigs();
        } catch (ServiceException ex) {
            ModalUtils.showError("Tiền định mức ca", ex.getMessage());
        }
    }

    private void handleVaultRow(ShiftRecord record) {
        if (record == null) {
            return;
        }
        if (Boolean.TRUE.equals(record.getIsVaulted())) {
            ModalUtils.showInfo("Nộp két", "Phân công này đã nộp két.");
            return;
        }
        if (!canManageVault()) {
            ModalUtils.showError("Nộp két", "Bạn không có quyền cập nhật trạng thái nộp két.");
            return;
        }
        if (!ModalUtils.showConfirmation("Nộp két", "Chuyển phân công " + record.getRecordId() + " sang trạng thái đã nộp két?")) {
            return;
        }
        try {
            admin.markShiftRecordVaulted(record.getRecordId());
            refreshRecords();
        } catch (ServiceException ex) {
            ModalUtils.showError("Nộp két", ex.getMessage());
        }
    }

    private Optional<Shift> showShiftDialog(Shift existing) {
        Dialog<Shift> dialog = new Dialog<>();
        if (table != null && table.getScene() != null) dialog.initOwner(table.getScene().getWindow());
        boolean creating = existing == null;
        dialog.setTitle(creating ? "Thêm ca làm" : "Sửa ca làm");
        dialog.setHeaderText(creating ? "Tạo ca làm mới" : "Cập nhật ca " + existing.getShiftId());
        ButtonType saveType = new ButtonType("Lưu", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().setAll(saveType, new ButtonType("Hủy", ButtonBar.ButtonData.CANCEL_CLOSE));
        TextField txtId = new TextField(existing == null ? "" : existing.getShiftId());
        txtId.setEditable(false);
        txtId.setPromptText("Tự động tạo khi lưu");
        LocalTime start = existing == null ? LocalTime.of(6, 0) : existing.getStartTime();
        LocalTime end = existing == null ? LocalTime.of(14, 0) : existing.getEndTime();
        TextField txtStartHour = boundedTimeField(start != null ? start.getHour() : 6, 2);
        TextField txtStartMinute = boundedTimeField(start != null ? start.getMinute() : 0, 2);
        TextField txtEndHour = boundedTimeField(end != null ? end.getHour() : 14, 2);
        TextField txtEndMinute = boundedTimeField(end != null ? end.getMinute() : 0, 2);
        Label timeError = validationLabel();
        HBox startBox = new HBox(8, txtStartHour, new Label("giờ"), txtStartMinute, new Label("phút"));
        startBox.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        HBox endBox = new HBox(8, txtEndHour, new Label("giờ"), txtEndMinute, new Label("phút"));
        endBox.setAlignment(javafx.geometry.Pos.CENTER_LEFT);

        txtId.setMaxWidth(Double.MAX_VALUE);

        GridPane grid = new GridPane();
        grid.setHgap(14); grid.setVgap(14);
        grid.getStyleClass().add("guest-form-grid");
        grid.setStyle("-fx-padding: 20; -fx-background-color: white;");

        javafx.scene.layout.ColumnConstraints col1 = new javafx.scene.layout.ColumnConstraints();
        col1.setMinWidth(130);
        col1.setPrefWidth(130);
        javafx.scene.layout.ColumnConstraints col2 = new javafx.scene.layout.ColumnConstraints();
        col2.setHgrow(javafx.scene.layout.Priority.ALWAYS);
        grid.getColumnConstraints().addAll(col1, col2);

        grid.add(fieldLabel("Mã ca"), 0, 0); grid.add(txtId, 1, 0);
        grid.add(fieldLabel("Giờ bắt đầu"), 0, 1); grid.add(startBox, 1, 1);
        grid.add(fieldLabel("Giờ kết thúc"), 0, 2); grid.add(new VBox(4, endBox, timeError), 1, 2);
        dialog.getDialogPane().setContent(grid);
        ModalUtils.applyStylesheet(dialog.getDialogPane());
        dialog.getDialogPane().getStyleClass().add("app-alert-prompt");
        dialog.getDialogPane().setMinWidth(420);
        dialog.initStyle(javafx.stage.StageStyle.TRANSPARENT);
        dialog.setOnShown(e -> {
            if (dialog.getDialogPane().getScene() != null) {
                dialog.getDialogPane().getScene().setFill(javafx.scene.paint.Color.TRANSPARENT);
            }
            for (ButtonType t : dialog.getDialogPane().getButtonTypes()) {
                if (t.getButtonData() == ButtonBar.ButtonData.CANCEL_CLOSE) {
                    var n = dialog.getDialogPane().lookupButton(t);
                    if (n instanceof Button b && !b.getStyleClass().contains("cancel-button")) {
                        b.getStyleClass().add("cancel-button");
                    }
                }
            }
        });
        Node saveButton = dialog.getDialogPane().lookupButton(saveType);
        if (saveButton != null) {
            saveButton.addEventFilter(ActionEvent.ACTION, e -> {
                timeError.setText("");
                if (!validHourMinute(txtStartHour, 23) || !validHourMinute(txtEndHour, 23)
                        || !validHourMinute(txtStartMinute, 59) || !validHourMinute(txtEndMinute, 59)) {
                    e.consume();
                    timeError.setText("Giờ phải từ 0-23, phút phải từ 0-59.");
                    return;
                }
                try {
                    Shift shift = existing == null ? new Shift() : copyShift(existing);
                    shift.setStartTime(LocalTime.of(Integer.parseInt(txtStartHour.getText()), Integer.parseInt(txtStartMinute.getText())));
                    shift.setEndTime(LocalTime.of(Integer.parseInt(txtEndHour.getText()), Integer.parseInt(txtEndMinute.getText())));
                    if (creating) shift.setIsActive(true);
                    admin.saveShift(shift, creating);
                    ModalUtils.showInfo("Ca làm", "Đã lưu.");
                    refresh();
                    e.consume();
                    dialog.close();
                } catch (ServiceException ex) {
                    e.consume();
                    ModalUtils.showError("Ca làm", ex.getMessage());
                }
            });
        }
        dialog.setResultConverter(btn -> null);
        return dialog.showAndWait();
    }

    private Optional<ShiftRecord> showRecordDialog() {
        refreshLookups();
        Dialog<ShiftRecord> dialog = new Dialog<>();
        if (tblRecord != null && tblRecord.getScene() != null) dialog.initOwner(tblRecord.getScene().getWindow());
        dialog.setTitle("Thêm phân công ca");
        dialog.setHeaderText("Tạo phân công mới");
        ButtonType saveType = new ButtonType("Lưu", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().setAll(saveType, new ButtonType("Hủy", ButtonBar.ButtonData.CANCEL_CLOSE));

        ComboBox<Shift> cbShift = new ComboBox<>(FXCollections.observableArrayList(allShifts.stream().filter(s -> Boolean.TRUE.equals(s.getIsActive())).toList()));
        cbShift.setConverter(new StringConverter<>() { public String toString(Shift s) { return s == null ? "" : shiftDisplay(s); } public Shift fromString(String s) { return null; }});

        List<Staff> receptionistStaff = assignableReceptionists();
        if (receptionistStaff.isEmpty()) {
            ModalUtils.showError("Phân công ca", "Chưa có nhân viên lễ tân nào có tài khoản đang hoạt động.");
            return Optional.empty();
        }
        ComboBox<Staff> cbStaff = new ComboBox<>(FXCollections.observableArrayList(receptionistStaff));
        cbStaff.setConverter(new StringConverter<>() { public String toString(Staff s) { return s == null ? "" : staffDisplay(s); } public Staff fromString(String s) { return null; }});

        DatePicker dpDate = new DatePicker(LocalDate.now());
        ComboBox<CashFloatConfig> cbFloat = new ComboBox<>();
        cbFloat.setConverter(new StringConverter<>() { public String toString(CashFloatConfig c) { return c == null ? "" : floatDisplay(c); } public CashFloatConfig fromString(String s) { return null; }});
        Runnable syncFloatItems = () -> {
            LocalDate selectedDate = dpDate.getValue() != null ? dpDate.getValue() : LocalDate.now();
            cbFloat.getItems().setAll(allFloatConfigs.stream()
                    .filter(c -> isConfigEffectiveOn(c, selectedDate))
                    .toList());
            selectFirst(cbFloat);
        };
        selectFirst(cbShift);
        selectFirst(cbStaff);
        syncFloatItems.run();
        dpDate.valueProperty().addListener((obs, old, value) -> syncFloatItems.run());

        cbShift.setMaxWidth(Double.MAX_VALUE);
        cbStaff.setMaxWidth(Double.MAX_VALUE);
        cbFloat.setMaxWidth(Double.MAX_VALUE);
        dpDate.setMaxWidth(Double.MAX_VALUE);

        GridPane grid = new GridPane();
        grid.setHgap(14); grid.setVgap(14);
        grid.getStyleClass().add("guest-form-grid");
        grid.setStyle("-fx-padding: 20; -fx-background-color: white;");

        javafx.scene.layout.ColumnConstraints col1 = new javafx.scene.layout.ColumnConstraints();
        col1.setMinWidth(130);
        col1.setPrefWidth(130);
        javafx.scene.layout.ColumnConstraints col2 = new javafx.scene.layout.ColumnConstraints();
        col2.setHgrow(javafx.scene.layout.Priority.ALWAYS);
        grid.getColumnConstraints().addAll(col1, col2);

        grid.add(fieldLabel("Ca làm"), 0, 0); grid.add(cbShift, 1, 0);
        grid.add(fieldLabel("Nhân viên"), 0, 1); grid.add(cbStaff, 1, 1);
        grid.add(fieldLabel("Tiền định mức"), 0, 2); grid.add(cbFloat, 1, 2);
        grid.add(fieldLabel("Ngày làm việc"), 0, 3); grid.add(dpDate, 1, 3);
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
                    if (n instanceof Button b && !b.getStyleClass().contains("cancel-button")) {
                        b.getStyleClass().add("cancel-button");
                    }
                }
            }
        });
        Node recordSaveButton = dialog.getDialogPane().lookupButton(saveType);
        if (recordSaveButton != null) {
            recordSaveButton.addEventFilter(ActionEvent.ACTION, event -> {
                ShiftRecord record = new ShiftRecord();
                Shift shift = cbShift.getValue();
                Staff staff = cbStaff.getValue();
                CashFloatConfig config = cbFloat.getValue();
                LocalDate workingDate = dpDate.getValue();
                if (shift == null) {
                    ModalUtils.showError("Phân công ca làm", "Chọn ca làm.");
                    event.consume();
                    return;
                }
                if (staff == null) {
                    ModalUtils.showError("Phân công ca làm", "Chọn nhân viên.");
                    event.consume();
                    return;
                }
                if (config == null) {
                    ModalUtils.showError("Phân công ca làm", "Chọn tiền định mức.");
                    event.consume();
                    return;
                }
                if (workingDate == null) {
                    ModalUtils.showError("Phân công ca làm", "Chọn ngày làm việc.");
                    event.consume();
                    return;
                }
                LocalDate effectiveWorkingDate = resolveEffectiveWorkingDate(workingDate, shift, LocalDateTime.now());
                if (shift != null && !isShiftEndAfterNow(effectiveWorkingDate, shift)) {
                    ModalUtils.showError("Phân công ca làm", "Không thể phân công ca làm khi giờ kết thúc ca đã qua.");
                    event.consume();
                    return;
                }
                record.setShiftId(shift.getShiftId());
                record.setStaffId(staff.getStaffId());
                record.setFloatConfigId(config.getConfigId());
                record.setWorkingDate(effectiveWorkingDate.atStartOfDay());
                record.setCashCollected(BigDecimal.ZERO);
                record.setTransferCollected(BigDecimal.ZERO);
                record.setTransferPaidOut(BigDecimal.ZERO);
                record.setIsVaulted(false);
                try {
                    admin.saveShiftRecord(record, true);
                    dialog.setResult(record);
                    dialog.close();
                } catch (ServiceException ex) {
                    ModalUtils.showError("Phân công ca", ex.getMessage());
                }
                event.consume();
            });
        }
        return dialog.showAndWait();
    }

    private Optional<ShiftRecord> showRecordTransferDialog(ShiftRecord existing) {
        refreshLookups();
        Dialog<ShiftRecord> dialog = new Dialog<>();
        if (tblRecord != null && tblRecord.getScene() != null) dialog.initOwner(tblRecord.getScene().getWindow());
        dialog.setTitle("Chuyển giao ca");
        dialog.setHeaderText("Đổi nhân viên cho phân công " + existing.getRecordId());
        ButtonType saveType = new ButtonType("Chuyển giao", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().setAll(saveType, new ButtonType("Hủy", ButtonBar.ButtonData.CANCEL_CLOSE));

        Shift shift = shiftById.get(existing.getShiftId());
        Label shiftInfo = new Label(shift != null ? shiftDisplay(shift) + " - " + formatDate(existing.getWorkingDate()) : existing.getShiftId());
        shiftInfo.setWrapText(true);

        List<Staff> receptionistStaff = assignableReceptionists();
        if (receptionistStaff.isEmpty()) {
            ModalUtils.showError("Chuyển giao ca", "Chưa có nhân viên lễ tân nào có tài khoản đang hoạt động.");
            return Optional.empty();
        }
        ComboBox<Staff> cbStaff = new ComboBox<>(FXCollections.observableArrayList(receptionistStaff));
        cbStaff.setConverter(new StringConverter<>() { public String toString(Staff s) { return s == null ? "" : staffDisplay(s); } public Staff fromString(String s) { return null; }});
        staffById.values().stream()
                .filter(s -> existing.getStaffId() != null && existing.getStaffId().equals(s.getStaffId()))
                .findFirst()
                .ifPresent(cbStaff.getSelectionModel()::select);
        if (cbStaff.getSelectionModel().getSelectedItem() == null) {
            selectFirst(cbStaff);
        }
        cbStaff.setMaxWidth(Double.MAX_VALUE);

        GridPane grid = new GridPane();
        grid.setHgap(14); grid.setVgap(14);
        grid.getStyleClass().add("guest-form-grid");
        grid.setStyle("-fx-padding: 20; -fx-background-color: white;");
        javafx.scene.layout.ColumnConstraints col1 = new javafx.scene.layout.ColumnConstraints();
        col1.setMinWidth(130);
        col1.setPrefWidth(130);
        javafx.scene.layout.ColumnConstraints col2 = new javafx.scene.layout.ColumnConstraints();
        col2.setHgrow(javafx.scene.layout.Priority.ALWAYS);
        grid.getColumnConstraints().addAll(col1, col2);
        grid.add(fieldLabel("Ca làm"), 0, 0); grid.add(shiftInfo, 1, 0);
        grid.add(fieldLabel("Nhân viên mới"), 0, 1); grid.add(cbStaff, 1, 1);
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
                    if (n instanceof Button b && !b.getStyleClass().contains("cancel-button")) {
                        b.getStyleClass().add("cancel-button");
                    }
                }
            }
        });
        Node transferSaveButton = dialog.getDialogPane().lookupButton(saveType);
        if (transferSaveButton != null) {
            transferSaveButton.addEventFilter(ActionEvent.ACTION, event -> {
                Staff staff = cbStaff.getValue();
                if (staff == null) {
                    ModalUtils.showError("Chuyển giao ca", "Chọn nhân viên mới.");
                    event.consume();
                    return;
                }
                if (existing.getStaffId() != null && existing.getStaffId().equals(staff.getStaffId())) {
                    ModalUtils.showError("Chuyển giao ca", "Nhân viên mới phải khác nhân viên hiện tại.");
                    event.consume();
                    return;
                }
                if (shift != null && !isShiftEndAfterNow(existing.getWorkingDate() != null ? existing.getWorkingDate().toLocalDate() : null, shift)) {
                    ModalUtils.showError("Chuyển giao ca", "Không thể chuyển giao khi giờ kết thúc ca đã qua.");
                    event.consume();
                    return;
                }
                ShiftRecord updated = copyShiftRecord(existing);
                updated.setStaffId(staff.getStaffId());
                try {
                    admin.saveShiftRecord(updated, false);
                    dialog.setResult(updated);
                    dialog.close();
                } catch (ServiceException ex) {
                    ModalUtils.showError("Chuyển giao ca", ex.getMessage());
                }
                event.consume();
            });
        }
        return dialog.showAndWait();
    }

    private Optional<CashFloatConfig> showFloatDialog(CashFloatConfig existing) {
        Dialog<CashFloatConfig> dialog = new Dialog<>();
        if (tblFloat != null && tblFloat.getScene() != null) dialog.initOwner(tblFloat.getScene().getWindow());
        boolean creating = existing == null;
        dialog.setTitle(creating ? "Thêm tiền định mức" : "Sửa tiền định mức");
        dialog.setHeaderText(creating ? "Tạo cấu hình tiền định mức" : "Cập nhật " + existing.getConfigId());
        ButtonType saveType = new ButtonType("Lưu", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().setAll(saveType, new ButtonType("Hủy", ButtonBar.ButtonData.CANCEL_CLOSE));
        TextField txtId = new TextField(existing == null ? "" : existing.getConfigId());
        txtId.setEditable(false);
        txtId.setPromptText("Tự động tạo khi lưu");
        TextField txtAmount = new TextField(existing == null || existing.getFloatAmount() == null ? "500000" : existing.getFloatAmount().toPlainString());
        txtAmount.setTextFormatter(new TextFormatter<>(change ->
                change.getControlNewText().matches("[0-9.,]{0,15}") ? change : null));
        DatePicker dpFrom = new DatePicker(existing == null || existing.getValidFrom() == null ? LocalDate.now() : existing.getValidFrom().toLocalDate());
        DatePicker dpTo = new DatePicker(existing == null || existing.getValidTo() == null ? null : existing.getValidTo().toLocalDate());
        TextArea txtRemarks = new TextArea(existing == null ? "" : existing.getRemarks());
        txtRemarks.setPrefRowCount(3);
        Label amountError = validationLabel();
        Label dateError = validationLabel();

        txtId.setMaxWidth(Double.MAX_VALUE);
        txtAmount.setMaxWidth(Double.MAX_VALUE);
        dpFrom.setMaxWidth(Double.MAX_VALUE);
        dpTo.setMaxWidth(Double.MAX_VALUE);
        txtRemarks.setMaxWidth(Double.MAX_VALUE);

        GridPane grid = new GridPane();
        grid.setHgap(14); grid.setVgap(14);
        grid.getStyleClass().add("guest-form-grid");
        grid.setStyle("-fx-padding: 20; -fx-background-color: white;");

        javafx.scene.layout.ColumnConstraints col1 = new javafx.scene.layout.ColumnConstraints();
        col1.setMinWidth(130);
        col1.setPrefWidth(130);
        javafx.scene.layout.ColumnConstraints col2 = new javafx.scene.layout.ColumnConstraints();
        col2.setHgrow(javafx.scene.layout.Priority.ALWAYS);
        grid.getColumnConstraints().addAll(col1, col2);

        grid.add(fieldLabel("Mã cấu hình"), 0, 0); grid.add(txtId, 1, 0);
        grid.add(fieldLabel("Số tiền định mức"), 0, 1); grid.add(new VBox(4, txtAmount, amountError), 1, 1);
        grid.add(fieldLabel("Ngày bắt đầu"), 0, 2); grid.add(dpFrom, 1, 2);
        grid.add(fieldLabel("Ngày kết thúc"), 0, 3); grid.add(new VBox(4, dpTo, dateError), 1, 3);
        grid.add(fieldLabel("Ghi chú"), 0, 4); grid.add(txtRemarks, 1, 4);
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
                    if (n instanceof Button b && !b.getStyleClass().contains("cancel-button")) {
                        b.getStyleClass().add("cancel-button");
                    }
                }
            }
        });
        Node floatSaveButton = dialog.getDialogPane().lookupButton(saveType);
        if (floatSaveButton != null) {
            floatSaveButton.addEventFilter(ActionEvent.ACTION, e -> {
                amountError.setText("");
                dateError.setText("");
                boolean invalid = false;
                try {
                    if (parseMoney(txtAmount.getText()).signum() <= 0) {
                        amountError.setText("Tiền định mức phải lớn hơn 0.");
                        invalid = true;
                    }
                } catch (RuntimeException ex) {
                    amountError.setText("Tiền định mức không hợp lệ.");
                    invalid = true;
                }
                if (dpFrom.getValue() == null) {
                    dateError.setText("Chọn ngày bắt đầu.");
                    invalid = true;
                } else if (dpTo.getValue() != null && !dpTo.getValue().isAfter(dpFrom.getValue())) {
                    dateError.setText("Ngày kết thúc phải sau ngày bắt đầu.");
                    invalid = true;
                }
                if (invalid) {
                    e.consume();
                    return;
                }
                try {
                    CashFloatConfig config = existing == null ? new CashFloatConfig() : copyFloat(existing);
                    config.setFloatAmount(parseMoney(txtAmount.getText()));
                    config.setValidFrom(dpFrom.getValue() == null ? null : dpFrom.getValue().atStartOfDay());
                    config.setValidTo(dpTo.getValue() == null ? null : dpTo.getValue().atTime(23, 59, 59));
                    config.setRemarks(txtRemarks.getText());
                    admin.saveCashFloatConfig(config, creating);
                    ModalUtils.showInfo("Tiền định mức", "Đã lưu.");
                    refreshFloatConfigs();
                    e.consume();
                    dialog.close();
                } catch (ServiceException ex) {
                    e.consume();
                    ModalUtils.showError("Tiền định mức", ex.getMessage());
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

    private Shift copyShift(Shift source) {
        Shift shift = new Shift();
        shift.setShiftId(source.getShiftId());
        shift.setStartTime(source.getStartTime());
        shift.setEndTime(source.getEndTime());
        shift.setIsActive(source.getIsActive());
        return shift;
    }

    private CashFloatConfig copyFloat(CashFloatConfig source) {
        CashFloatConfig config = new CashFloatConfig();
        config.setConfigId(source.getConfigId());
        config.setFloatAmount(source.getFloatAmount());
        config.setValidFrom(source.getValidFrom());
        config.setValidTo(source.getValidTo());
        config.setRemarks(source.getRemarks());
        return config;
    }

    private ShiftRecord copyShiftRecord(ShiftRecord source) {
        ShiftRecord record = new ShiftRecord();
        record.setRecordId(source.getRecordId());
        record.setShiftId(source.getShiftId());
        record.setStaffId(source.getStaffId());
        record.setWorkingDate(source.getWorkingDate());
        record.setFloatConfigId(source.getFloatConfigId());
        record.setActualOpenTime(source.getActualOpenTime());
        record.setActualCloseTime(source.getActualCloseTime());
        record.setCashCollected(source.getCashCollected());
        record.setTransferCollected(source.getTransferCollected());
        record.setTransferPaidOut(source.getTransferPaidOut());
        record.setRemarks(source.getRemarks());
        record.setIsVaulted(source.getIsVaulted());
        return record;
    }

    private static boolean isShiftEndAfterNow(LocalDate workingDate, Shift shift) {
        if (workingDate == null || shift == null || shift.getStartTime() == null || shift.getEndTime() == null) {
            return true;
        }
        LocalDate endDate = workingDate;
        if (!shift.getEndTime().isAfter(shift.getStartTime())) {
            endDate = endDate.plusDays(1);
        }
        return LocalDateTime.of(endDate, shift.getEndTime()).isAfter(LocalDateTime.now());
    }

    private static LocalDate resolveEffectiveWorkingDate(LocalDate selectedDate, Shift shift, LocalDateTime now) {
        if (selectedDate == null || shift == null || shift.getStartTime() == null || shift.getEndTime() == null || now == null) {
            return selectedDate;
        }
        boolean overnight = !shift.getEndTime().isAfter(shift.getStartTime());
        if (overnight
                && selectedDate.equals(now.toLocalDate())
                && now.toLocalTime().isBefore(shift.getEndTime())) {
            return selectedDate.minusDays(1);
        }
        return selectedDate;
    }

    private static boolean canManageVault() {
        if (AdminUiGuard.isAdmin()) return true;
        UserAccount user = SessionManager.getInstance().getCurrentUser();
        String role = user != null ? user.getRoleName() : "";
        return "Manager".equalsIgnoreCase(role) || "Quản lý".equalsIgnoreCase(role);
    }

    private List<Staff> assignableReceptionists() {
        return staffById.values().stream()
                .filter(ShiftCatalogController::isReceptionist)
                .filter(this::hasActiveAccount)
                .toList();
    }

    private boolean hasActiveAccount(Staff staff) {
        if (staff == null || staff.getStaffId() == null || staff.getStaffId().isBlank()) {
            return false;
        }
        try {
            return admin.hasActiveAccountForStaff(staff.getStaffId());
        } catch (ServiceException ex) {
            return false;
        }
    }

    private static boolean isReceptionist(Staff staff) {
        if (staff == null || staff.getStaffPosition() == null) {
            return false;
        }
        return "Receptionist".equalsIgnoreCase(staff.getStaffPosition())
                || "Lễ tân".equalsIgnoreCase(staff.getStaffPosition());
    }

    private static <T> void selectFirst(ComboBox<T> comboBox) {
        if (comboBox.getItems() != null && !comboBox.getItems().isEmpty()) comboBox.getSelectionModel().selectFirst();
        else comboBox.setValue(null);
    }

    private String staffLabel(String staffId) {
        Staff staff = staffById.get(staffId);
        return staff != null ? staffDisplay(staff) : valueOrEmpty(staffId);
    }

    private String staffName(String staffId) {
        Staff staff = staffById.get(staffId);
        return staff != null ? valueOrEmpty(staff.getFullName()) : "";
    }

    private static String shiftDisplay(Shift shift) {
        return shift.getShiftId() + " (" + formatTime(shift.getStartTime()) + " - " + formatTime(shift.getEndTime()) + ")";
    }

    private static String staffDisplay(Staff staff) {
        return staff.getStaffId() + " - " + valueOrEmpty(staff.getFullName());
    }

    private static String floatDisplay(CashFloatConfig config) {
        return config.getConfigId() + " - " + formatMoney(config.getFloatAmount());
    }

    private static TextField boundedTimeField(int value, int maxLength) {
        TextField field = new TextField(String.format("%02d", Math.max(0, value)));
        field.setPrefWidth(62);
        field.setTextFormatter(new TextFormatter<>(change ->
                change.getControlNewText().matches("\\d{0," + maxLength + "}") ? change : null));
        return field;
    }

    private static boolean validHourMinute(TextField field, int max) {
        if (field.getText() == null || field.getText().isBlank()) {
            return false;
        }
        try {
            int value = Integer.parseInt(field.getText().trim());
            if (value < 0 || value > max) {
                return false;
            }
            field.setText(String.format("%02d", value));
            return true;
        } catch (NumberFormatException ex) {
            return false;
        }
    }

    private BigDecimal parseMoney(String value) {
        String raw = value == null ? "0" : value.trim().replace(".", "").replace(",", "");
        return new BigDecimal(raw.isBlank() ? "0" : raw);
    }

    private static String formatTime(LocalTime time) { return time != null ? time.format(HM) : ""; }
    private static String formatDate(LocalDateTime dateTime) { return dateTime != null ? dateTime.toLocalDate().format(DATE) : ""; }
    private static String formatDateTime(LocalDateTime dateTime) { return dateTime != null ? dateTime.format(DATE_TIME) : ""; }
    private static String formatMoney(BigDecimal value) { return MONEY.format(value != null ? value : BigDecimal.ZERO); }
    private static String valueOrEmpty(String value) { return value != null ? value : ""; }
}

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
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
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
import javafx.scene.layout.GridPane;
import javafx.util.StringConverter;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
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
    private static final DateTimeFormatter DT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final NumberFormat MONEY = NumberFormat.getNumberInstance(new Locale("vi", "VN"));

    @FXML private TableView<Shift> table;
    @FXML private TableColumn<Shift, String> colId;
    @FXML private TableColumn<Shift, String> colStart;
    @FXML private TableColumn<Shift, String> colEnd;
    @FXML private TableColumn<Shift, String> colActive;
    @FXML private ComboBox<String> cbShiftStatusFilter;
    @FXML private Button btnNew;
    @FXML private Button btnEdit;
    @FXML private Button btnToggleActive;
    @FXML private Label lblHint;

    @FXML private TableView<ShiftRecord> tblRecord;
    @FXML private TableColumn<ShiftRecord, String> colRecordId;
    @FXML private TableColumn<ShiftRecord, String> colRecordShift;
    @FXML private TableColumn<ShiftRecord, String> colRecordStaff;
    @FXML private TableColumn<ShiftRecord, String> colRecordDate;
    @FXML private TableColumn<ShiftRecord, String> colRecordFloat;
    @FXML private TableColumn<ShiftRecord, LocalDateTime> colRecordOpen;
    @FXML private TableColumn<ShiftRecord, LocalDateTime> colRecordClose;
    @FXML private TableColumn<ShiftRecord, BigDecimal> colRecordCash;
    @FXML private TableColumn<ShiftRecord, BigDecimal> colRecordTransfer;
    @FXML private TableColumn<ShiftRecord, BigDecimal> colRecordPaidOut;
    @FXML private TableColumn<ShiftRecord, String> colRecordRemarks;
    @FXML private TableColumn<ShiftRecord, String> colRecordVaulted;
    @FXML private DatePicker dpRecordDateFilter;
    @FXML private TextField txtRecordStaffFilter;
    @FXML private ComboBox<String> cbRecordVaultFilter;
    @FXML private Button btnRecordNew;
    @FXML private Label lblRecordHint;

    @FXML private TableView<CashFloatConfig> tblFloat;
    @FXML private TableColumn<CashFloatConfig, String> colFloatId;
    @FXML private TableColumn<CashFloatConfig, BigDecimal> colFloatAmount;
    @FXML private TableColumn<CashFloatConfig, LocalDateTime> colFloatFrom;
    @FXML private TableColumn<CashFloatConfig, LocalDateTime> colFloatTo;
    @FXML private TableColumn<CashFloatConfig, String> colFloatRemarks;
    @FXML private DatePicker dpFloatEffectiveFilter;
    @FXML private Button btnFloatNew;
    @FXML private Button btnFloatEdit;
    @FXML private Label lblFloatHint;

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
        colActive.setCellValueFactory(c -> new SimpleStringProperty(Boolean.TRUE.equals(c.getValue().getIsActive()) ? "Đang hoạt động" : "Ngưng dùng"));
    }

    private void setupRecordTable() {
        tblRecord.setColumnResizePolicy(TableView.UNCONSTRAINED_RESIZE_POLICY);
        colRecordId.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getRecordId()));
        colRecordShift.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getShiftId()));
        colRecordStaff.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getStaffId()));
        colRecordDate.setCellValueFactory(c -> new SimpleStringProperty(formatDate(c.getValue().getWorkingDate())));
        colRecordFloat.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getFloatConfigId()));
        colRecordOpen.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getActualOpenTime()));
        colRecordClose.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getActualCloseTime()));
        colRecordCash.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getCashCollected()));
        colRecordTransfer.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getTransferCollected()));
        colRecordPaidOut.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getTransferPaidOut()));
        colRecordRemarks.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getRemarks()));
        colRecordVaulted.setCellValueFactory(c -> new SimpleStringProperty(Boolean.TRUE.equals(c.getValue().getIsVaulted()) ? "Đã nộp" : "Chưa nộp"));
        tblRecord.setRowFactory(tv -> {
            TableRow<ShiftRecord> row = new TableRow<>();
            row.setOnMouseClicked(event -> {
                if (!row.isEmpty() && event.getClickCount() == 1) {
                    handleVaultRow(row.getItem());
                }
            });
            return row;
        });
    }

    private void setupFloatTable() {
        tblFloat.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        colFloatId.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getConfigId()));
        colFloatAmount.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getFloatAmount()));
        colFloatFrom.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getValidFrom()));
        colFloatTo.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getValidTo()));
        colFloatRemarks.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getRemarks()));
    }

    private void setupFilters() {
        cbShiftStatusFilter.getItems().setAll("Tất cả", "Hoạt động", "Ngưng dùng");
        cbShiftStatusFilter.getSelectionModel().selectFirst();
        cbShiftStatusFilter.valueProperty().addListener((obs, old, value) -> applyShiftFilter());

        cbRecordVaultFilter.getItems().setAll("Tất cả", "Đã nộp", "Chưa nộp");
        cbRecordVaultFilter.getSelectionModel().selectFirst();
        dpRecordDateFilter.valueProperty().addListener((obs, old, value) -> applyRecordFilter());
        txtRecordStaffFilter.textProperty().addListener((obs, old, value) -> applyRecordFilter());
        cbRecordVaultFilter.valueProperty().addListener((obs, old, value) -> applyRecordFilter());

        dpFloatEffectiveFilter.valueProperty().addListener((obs, old, value) -> applyFloatFilter());
    }

    private void applyRights() {
        boolean editable = AdminUiGuard.isAdmin();
        boolean canVault = canManageVault();
        btnNew.setDisable(!editable);
        btnEdit.setDisable(!editable);
        btnToggleActive.setDisable(!editable);
        btnRecordNew.setDisable(!editable);
        btnFloatNew.setDisable(!editable);
        btnFloatEdit.setDisable(!editable);
        lblHint.setText(editable ? "Khóa/Mở ca làm bằng isActive." : "Chỉ xem ca làm.");
        lblRecordHint.setText(canVault ? "Nhấn vào dòng chưa nộp két để chốt đã nộp két." : "Chỉ xem phân công ca.");
        lblFloatHint.setText(editable ? "Tiền định mức ca tạo/sửa bằng hộp thoại; không xóa dữ liệu." : "Chỉ xem tiền định mức ca.");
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
                    if ("Ngưng dùng".equals(filter)) return !active;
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
            try {
                admin.saveShiftRecord(record, true);
                ModalUtils.showInfo("Phân công ca", "Đã thêm phân công.");
                refreshRecords();
            } catch (ServiceException ex) {
                ModalUtils.showError("Phân công ca", ex.getMessage());
            }
        });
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
        if (record == null || Boolean.TRUE.equals(record.getIsVaulted())) {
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
        TextField txtStart = new TextField(existing == null ? "06:00" : formatTime(existing.getStartTime()));
        TextField txtEnd = new TextField(existing == null ? "14:00" : formatTime(existing.getEndTime()));
        GridPane grid = new GridPane();
        grid.setHgap(14); grid.setVgap(14); grid.setStyle("-fx-padding: 18; -fx-background-color: white;");
        grid.add(fieldLabel("Mã ca"), 0, 0); grid.add(txtId, 1, 0);
        grid.add(fieldLabel("Giờ bắt đầu"), 0, 1); grid.add(txtStart, 1, 1);
        grid.add(fieldLabel("Giờ kết thúc"), 0, 2); grid.add(txtEnd, 1, 2);
        dialog.getDialogPane().setContent(grid);
        ModalUtils.applyStylesheet(dialog.getDialogPane());
        dialog.getDialogPane().setMinWidth(420);
        dialog.setResultConverter(btn -> {
            if (btn != saveType) return null;
            Shift shift = existing == null ? new Shift() : copyShift(existing);
            shift.setStartTime(parseTime(txtStart.getText()));
            shift.setEndTime(parseTime(txtEnd.getText()));
            if (creating) shift.setIsActive(true);
            return shift;
        });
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
        ComboBox<Staff> cbStaff = new ComboBox<>(FXCollections.observableArrayList(staffById.values()));
        cbStaff.setConverter(new StringConverter<>() { public String toString(Staff s) { return s == null ? "" : staffDisplay(s); } public Staff fromString(String s) { return null; }});
        ComboBox<CashFloatConfig> cbFloat = new ComboBox<>(FXCollections.observableArrayList(allFloatConfigs));
        cbFloat.setConverter(new StringConverter<>() { public String toString(CashFloatConfig c) { return c == null ? "" : floatDisplay(c); } public CashFloatConfig fromString(String s) { return null; }});
        selectFirst(cbShift); selectFirst(cbStaff); selectFirst(cbFloat);
        DatePicker dpDate = new DatePicker(LocalDate.now());
        GridPane grid = new GridPane();
        grid.setHgap(14); grid.setVgap(14); grid.setStyle("-fx-padding: 18; -fx-background-color: white;");
        grid.add(fieldLabel("Ca làm"), 0, 0); grid.add(cbShift, 1, 0);
        grid.add(fieldLabel("Nhân viên"), 0, 1); grid.add(cbStaff, 1, 1);
        grid.add(fieldLabel("Tiền định mức"), 0, 2); grid.add(cbFloat, 1, 2);
        grid.add(fieldLabel("Ngày làm việc"), 0, 3); grid.add(dpDate, 1, 3);
        dialog.getDialogPane().setContent(grid);
        ModalUtils.applyStylesheet(dialog.getDialogPane());
        dialog.getDialogPane().setMinWidth(520);
        dialog.setResultConverter(btn -> {
            if (btn != saveType) return null;
            ShiftRecord record = new ShiftRecord();
            Shift shift = cbShift.getValue();
            Staff staff = cbStaff.getValue();
            CashFloatConfig config = cbFloat.getValue();
            record.setShiftId(shift == null ? null : shift.getShiftId());
            record.setStaffId(staff == null ? null : staff.getStaffId());
            record.setFloatConfigId(config == null ? null : config.getConfigId());
            record.setWorkingDate(dpDate.getValue() == null ? null : dpDate.getValue().atStartOfDay());
            record.setCashCollected(BigDecimal.ZERO);
            record.setTransferCollected(BigDecimal.ZERO);
            record.setTransferPaidOut(BigDecimal.ZERO);
            record.setIsVaulted(false);
            return record;
        });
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
        TextField txtAmount = new TextField(existing == null || existing.getFloatAmount() == null ? "500000" : existing.getFloatAmount().toPlainString());
        DatePicker dpFrom = new DatePicker(existing == null || existing.getValidFrom() == null ? LocalDate.now() : existing.getValidFrom().toLocalDate());
        DatePicker dpTo = new DatePicker(existing == null || existing.getValidTo() == null ? null : existing.getValidTo().toLocalDate());
        TextArea txtRemarks = new TextArea(existing == null ? "" : existing.getRemarks());
        txtRemarks.setPrefRowCount(3);
        GridPane grid = new GridPane();
        grid.setHgap(14); grid.setVgap(14); grid.setStyle("-fx-padding: 18; -fx-background-color: white;");
        grid.add(fieldLabel("Mã cấu hình"), 0, 0); grid.add(txtId, 1, 0);
        grid.add(fieldLabel("Số tiền định mức"), 0, 1); grid.add(txtAmount, 1, 1);
        grid.add(fieldLabel("Ngày bắt đầu"), 0, 2); grid.add(dpFrom, 1, 2);
        grid.add(fieldLabel("Ngày kết thúc"), 0, 3); grid.add(dpTo, 1, 3);
        grid.add(fieldLabel("Ghi chú"), 0, 4); grid.add(txtRemarks, 1, 4);
        dialog.getDialogPane().setContent(grid);
        ModalUtils.applyStylesheet(dialog.getDialogPane());
        dialog.getDialogPane().setMinWidth(520);
        dialog.setResultConverter(btn -> {
            if (btn != saveType) return null;
            CashFloatConfig config = existing == null ? new CashFloatConfig() : copyFloat(existing);
            config.setFloatAmount(parseMoney(txtAmount.getText()));
            config.setValidFrom(dpFrom.getValue() == null ? null : dpFrom.getValue().atStartOfDay());
            config.setValidTo(dpTo.getValue() == null ? null : dpTo.getValue().atTime(23, 59, 59));
            config.setRemarks(txtRemarks.getText());
            return config;
        });
        return dialog.showAndWait();
    }

    private Label fieldLabel(String text) {
        Label label = new Label(text);
        label.setStyle("-fx-font-weight: 700; -fx-text-fill: #334155; -fx-min-width: 130;");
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

    private static boolean canManageVault() {
        if (AdminUiGuard.isAdmin()) return true;
        UserAccount user = SessionManager.getInstance().getCurrentUser();
        String role = user != null ? user.getRoleName() : "";
        return "Manager".equalsIgnoreCase(role) || "Quản lý".equalsIgnoreCase(role);
    }

    private static <T> void selectFirst(ComboBox<T> comboBox) {
        if (comboBox.getItems() != null && !comboBox.getItems().isEmpty()) comboBox.getSelectionModel().selectFirst();
        else comboBox.setValue(null);
    }

    private String staffLabel(String staffId) {
        Staff staff = staffById.get(staffId);
        return staff != null ? staffDisplay(staff) : valueOrEmpty(staffId);
    }

    private static String shiftDisplay(Shift shift) {
        return shift.getShiftId() + " (" + formatTime(shift.getStartTime()) + " - " + formatTime(shift.getEndTime()) + ")";
    }

    private static String staffDisplay(Staff staff) {
        return staff.getStaffId() + " - " + valueOrEmpty(staff.getFullName());
    }

    private static String floatDisplay(CashFloatConfig config) {
        return config.getConfigId() + " - " + MONEY.format(config.getFloatAmount() != null ? config.getFloatAmount() : BigDecimal.ZERO);
    }

    private static LocalTime parseTime(String value) {
        try {
            return LocalTime.parse(value == null ? "" : value.trim(), HM);
        } catch (DateTimeParseException e) {
            throw new ServiceException("Giờ phải theo định dạng HH:mm.");
        }
    }

    private BigDecimal parseMoney(String value) {
        String raw = value == null ? "0" : value.trim().replace(".", "").replace(",", "");
        return new BigDecimal(raw.isBlank() ? "0" : raw);
    }

    private static String formatTime(LocalTime time) { return time != null ? time.format(HM) : ""; }
    private static String formatDate(LocalDateTime dateTime) { return dateTime != null ? dateTime.toLocalDate().format(DATE) : ""; }
    private static String valueOrEmpty(String value) { return value != null ? value : ""; }
}

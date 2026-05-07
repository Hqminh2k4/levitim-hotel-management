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
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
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
import java.util.function.Function;
import java.util.stream.Collectors;

public class ShiftCatalogController {

    private static final DateTimeFormatter HM = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final NumberFormat MONEY = NumberFormat.getNumberInstance(new Locale("vi", "VN"));

    @FXML private TableView<Shift> table;
    @FXML private TableColumn<Shift, String> colId;
    @FXML private TableColumn<Shift, String> colStart;
    @FXML private TableColumn<Shift, String> colEnd;
    @FXML private TableColumn<Shift, String> colActive;
    @FXML private ComboBox<String> cbShiftStatusFilter;
    @FXML private TextField txtId;
    @FXML private TextField txtStart;
    @FXML private TextField txtEnd;
    @FXML private CheckBox chkActive;
    @FXML private Button btnNew;
    @FXML private Button btnSave;
    @FXML private Button btnDel;
    @FXML private Label lblHint;

    @FXML private TableView<ShiftRecord> tblRecord;
    @FXML private TableColumn<ShiftRecord, String> colRecordId;
    @FXML private TableColumn<ShiftRecord, String> colRecordDate;
    @FXML private TableColumn<ShiftRecord, String> colRecordShift;
    @FXML private TableColumn<ShiftRecord, String> colRecordStaff;
    @FXML private TableColumn<ShiftRecord, String> colRecordVaulted;
    @FXML private DatePicker dpRecordDateFilter;
    @FXML private TextField txtRecordStaffFilter;
    @FXML private ComboBox<String> cbRecordVaultFilter;
    @FXML private TextField txtRecordId;
    @FXML private ComboBox<Shift> cboRecordShift;
    @FXML private ComboBox<Staff> cboRecordStaff;
    @FXML private ComboBox<CashFloatConfig> cboFloatConfig;
    @FXML private DatePicker dpWorkingDate;
    @FXML private Button btnRecordNew;
    @FXML private Button btnRecordSave;
    @FXML private Label lblRecordHint;

    @FXML private TableView<CashFloatConfig> tblFloat;
    @FXML private TableColumn<CashFloatConfig, String> colFloatId;
    @FXML private TableColumn<CashFloatConfig, String> colFloatAmount;
    @FXML private TableColumn<CashFloatConfig, String> colFloatFrom;
    @FXML private TableColumn<CashFloatConfig, String> colFloatTo;
    @FXML private DatePicker dpFloatEffectiveFilter;
    @FXML private TextField txtFloatId;
    @FXML private TextField txtFloatAmount;
    @FXML private DatePicker dpFloatFrom;
    @FXML private DatePicker dpFloatTo;
    @FXML private TextArea txtFloatRemarks;
    @FXML private Button btnFloatNew;
    @FXML private Button btnFloatSave;
    @FXML private Label lblFloatHint;

    private final AdministrationService admin = new AdministrationService();
    private boolean isNew;
    private boolean isNewFloat;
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
        setupConverters();
        setupFilters();
        boolean ed = AdminUiGuard.isAdmin();
        boolean canVault = canManageVault();
        btnNew.setDisable(!ed);
        btnSave.setDisable(!ed);
        btnDel.setDisable(!ed);
        btnRecordNew.setDisable(!ed);
        btnRecordSave.setDisable(!ed);
        btnFloatNew.setDisable(!ed);
        btnFloatSave.setDisable(!ed);
        lblHint.setText(ed ? "Ngưng hoạt động sẽ tắt isActive, không xóa dữ liệu." : "Chỉ xem.");
        lblRecordHint.setText(canVault ? "Nhấn vào dòng chưa nộp két để chốt đã nộp két." : "Chỉ xem.");
        lblFloatHint.setText(ed ? "Không có chức năng xóa tiền định mức ca trên màn hình này." : "Chỉ xem.");
        refresh();
        refreshFloatConfigs();
        refreshRecords();
    }

    private void setupShiftTable() {
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        colId.setCellValueFactory(new PropertyValueFactory<>("shiftId"));
        colStart.setCellValueFactory(c -> new SimpleStringProperty(formatTime(c.getValue().getStartTime())));
        colEnd.setCellValueFactory(c -> new SimpleStringProperty(formatTime(c.getValue().getEndTime())));
        colActive.setCellValueFactory(c -> new SimpleStringProperty(Boolean.FALSE.equals(c.getValue().getIsActive()) ? "Ngưng dùng" : "Hoạt động"));
        table.getSelectionModel().selectedItemProperty().addListener((o, a, b) -> {
            if (b != null) load(b, false);
        });
    }

    private void setupRecordTable() {
        tblRecord.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        colRecordId.setCellValueFactory(new PropertyValueFactory<>("recordId"));
        colRecordDate.setCellValueFactory(c -> new SimpleStringProperty(formatDate(c.getValue().getWorkingDate())));
        colRecordShift.setCellValueFactory(c -> new SimpleStringProperty(shiftLabel(c.getValue().getShiftId())));
        colRecordStaff.setCellValueFactory(c -> new SimpleStringProperty(staffLabel(c.getValue().getStaffId())));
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
        colFloatId.setCellValueFactory(new PropertyValueFactory<>("configId"));
        colFloatAmount.setCellValueFactory(c -> new SimpleStringProperty(MONEY.format(c.getValue().getFloatAmount() != null ? c.getValue().getFloatAmount() : BigDecimal.ZERO)));
        colFloatFrom.setCellValueFactory(c -> new SimpleStringProperty(formatDate(c.getValue().getValidFrom())));
        colFloatTo.setCellValueFactory(c -> new SimpleStringProperty(formatDate(c.getValue().getValidTo())));
        tblFloat.getSelectionModel().selectedItemProperty().addListener((o, a, b) -> {
            if (b != null) loadFloat(b, false);
        });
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

    private void setupConverters() {
        cboRecordShift.setConverter(new StringConverter<>() {
            public String toString(Shift shift) { return shift == null ? "" : shiftDisplay(shift); }
            public Shift fromString(String s) { return null; }
        });
        cboRecordStaff.setConverter(new StringConverter<>() {
            public String toString(Staff staff) { return staff == null ? "" : staffDisplay(staff); }
            public Staff fromString(String s) { return null; }
        });
        cboFloatConfig.setConverter(new StringConverter<>() {
            public String toString(CashFloatConfig config) { return config == null ? "" : floatDisplay(config); }
            public CashFloatConfig fromString(String s) { return null; }
        });
    }

    public void refresh() {
        try {
            List<Shift> shifts = admin.listShifts();
            allShifts.clear();
            allShifts.addAll(shifts);
            shiftById = shifts.stream().collect(Collectors.toMap(Shift::getShiftId, Function.identity(), (a, b) -> a));
            applyShiftFilter();
            cboRecordShift.setItems(FXCollections.observableArrayList(shifts.stream().filter(s -> !Boolean.FALSE.equals(s.getIsActive())).toList()));
            if (!table.getItems().isEmpty()) table.getSelectionModel().selectFirst();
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
            onRecordNew();
        } catch (ServiceException ex) {
            ModalUtils.showError("Phân công ca", ex.getMessage());
        }
    }

    @FXML
    public void refreshFloatConfigs() {
        try {
            List<CashFloatConfig> configs = admin.listCashFloatConfigs();
            allFloatConfigs.clear();
            allFloatConfigs.addAll(configs);
            applyFloatFilter();
            cboFloatConfig.setItems(FXCollections.observableArrayList(configs));
            if (!tblFloat.getItems().isEmpty()) tblFloat.getSelectionModel().selectFirst();
        } catch (ServiceException ex) {
            ModalUtils.showError("Tiền định mức ca", ex.getMessage());
        }
    }

    private void refreshLookups() {
        List<Staff> staff = admin.listStaff();
        staffById = staff.stream().collect(Collectors.toMap(Staff::getStaffId, Function.identity(), (a, b) -> a));
        cboRecordStaff.setItems(FXCollections.observableArrayList(staff));
        if (cboFloatConfig.getItems() == null || cboFloatConfig.getItems().isEmpty()) refreshFloatConfigs();
        if (cboRecordShift.getItems() == null || cboRecordShift.getItems().isEmpty()) refresh();
    }

    private void applyShiftFilter() {
        String filter = cbShiftStatusFilter != null ? cbShiftStatusFilter.getValue() : "Tất cả";
        List<Shift> rows = allShifts.stream()
                .filter(s -> {
                    boolean active = !Boolean.FALSE.equals(s.getIsActive());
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

    private static boolean isConfigEffectiveOn(CashFloatConfig c, LocalDate date) {
        LocalDate from = c.getValidFrom() != null ? c.getValidFrom().toLocalDate() : null;
        LocalDate to = c.getValidTo() != null ? c.getValidTo().toLocalDate() : null;
        return (from == null || !from.isAfter(date)) && (to == null || !to.isBefore(date));
    }

    @FXML private void onNew() {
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
        txtStart.setText(formatTime(s.getStartTime()));
        txtEnd.setText(formatTime(s.getEndTime()));
        chkActive.setSelected(s.getIsActive() == null || s.getIsActive());
    }

    @FXML private void onSave() {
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

    @FXML private void onDelete() {
        Shift s = table.getSelectionModel().getSelectedItem();
        if (s == null) return;
        if (!ModalUtils.showConfirmation("Ngưng hoạt động", "Ngưng sử dụng ca " + s.getShiftId() + "?")) return;
        try {
            admin.deleteShift(s.getShiftId());
            refresh();
            refreshRecords();
        } catch (ServiceException ex) {
            ModalUtils.showError("Ca làm", ex.getMessage());
        }
    }

    @FXML private void onRecordNew() {
        tblRecord.getSelectionModel().clearSelection();
        txtRecordId.clear();
        selectFirst(cboRecordShift);
        selectFirst(cboRecordStaff);
        selectFirst(cboFloatConfig);
        dpWorkingDate.setValue(LocalDate.now());
    }

    @FXML private void onRecordSave() {
        try {
            ShiftRecord r = new ShiftRecord();
            Shift shift = cboRecordShift.getValue();
            Staff staff = cboRecordStaff.getValue();
            CashFloatConfig config = cboFloatConfig.getValue();
            LocalDate date = dpWorkingDate.getValue();
            r.setShiftId(shift != null ? shift.getShiftId() : null);
            r.setStaffId(staff != null ? staff.getStaffId() : null);
            r.setFloatConfigId(config != null ? config.getConfigId() : null);
            r.setWorkingDate(date != null ? date.atStartOfDay() : null);
            r.setActualOpenTime(null);
            r.setActualCloseTime(null);
            r.setRemarks(null);
            r.setIsVaulted(false);
            r.setCashCollected(BigDecimal.ZERO);
            r.setTransferCollected(BigDecimal.ZERO);
            r.setTransferPaidOut(BigDecimal.ZERO);
            admin.saveShiftRecord(r, true);
            ModalUtils.showInfo("Phân công ca", "Đã thêm phân công.");
            refreshRecords();
        } catch (ServiceException ex) {
            ModalUtils.showError("Phân công ca", ex.getMessage());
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

    @FXML private void onFloatNew() {
        isNewFloat = true;
        tblFloat.getSelectionModel().clearSelection();
        txtFloatId.clear();
        txtFloatAmount.setText("500000");
        dpFloatFrom.setValue(LocalDate.now());
        dpFloatTo.setValue(null);
        txtFloatRemarks.clear();
    }

    @FXML private void onFloatSave() {
        try {
            CashFloatConfig c = new CashFloatConfig();
            c.setConfigId(txtFloatId.getText() != null ? txtFloatId.getText().trim() : "");
            c.setFloatAmount(new BigDecimal(txtFloatAmount.getText().trim().replace(".", "").replace(",", "")));
            c.setValidFrom(dpFloatFrom.getValue() != null ? dpFloatFrom.getValue().atStartOfDay() : null);
            c.setValidTo(dpFloatTo.getValue() != null ? dpFloatTo.getValue().atTime(23, 59, 59) : null);
            c.setRemarks(txtFloatRemarks.getText());
            admin.saveCashFloatConfig(c, isNewFloat || c.getConfigId().isBlank());
            ModalUtils.showInfo("Tiền định mức ca", "Đã lưu.");
            refreshFloatConfigs();
        } catch (NumberFormatException e) {
            ModalUtils.showError("Tiền định mức ca", "Số tiền không hợp lệ.");
        } catch (ServiceException ex) {
            ModalUtils.showError("Tiền định mức ca", ex.getMessage());
        }
    }

    private void loadFloat(CashFloatConfig c, boolean n) {
        isNewFloat = n;
        txtFloatId.setText(c.getConfigId());
        txtFloatAmount.setText((c.getFloatAmount() != null ? c.getFloatAmount() : BigDecimal.ZERO).toPlainString());
        dpFloatFrom.setValue(c.getValidFrom() != null ? c.getValidFrom().toLocalDate() : null);
        dpFloatTo.setValue(c.getValidTo() != null ? c.getValidTo().toLocalDate() : null);
        txtFloatRemarks.setText(c.getRemarks() != null ? c.getRemarks() : "");
    }

    private static boolean canManageVault() {
        if (AdminUiGuard.isAdmin()) {
            return true;
        }
        UserAccount user = SessionManager.getInstance().getCurrentUser();
        String role = user != null ? user.getRoleName() : "";
        return "Manager".equalsIgnoreCase(role) || "Quản lý".equalsIgnoreCase(role);
    }

    private static <T> void selectFirst(ComboBox<T> comboBox) {
        if (comboBox.getItems() != null && !comboBox.getItems().isEmpty()) comboBox.getSelectionModel().selectFirst();
        else comboBox.setValue(null);
    }

    private static LocalDateTime parseOptionalTime(LocalDate date, String text) {
        if (text == null || text.isBlank()) return null;
        if (date == null) throw new ServiceException("Chọn ngày làm trước khi nhập giờ mở/đóng ca.");
        return LocalDateTime.of(date, LocalTime.parse(text.trim(), HM));
    }

    private String shiftLabel(String shiftId) {
        Shift shift = shiftById.get(shiftId);
        return shift != null ? shiftDisplay(shift) : valueOrEmpty(shiftId);
    }

    private String staffLabel(String staffId) {
        Staff staff = staffById.get(staffId);
        return staff != null ? staffDisplay(staff) : valueOrEmpty(staffId);
    }

    private static String shiftDisplay(Shift shift) {
        return shift.getShiftId() + " (" + formatTime(shift.getStartTime()) + " - " + formatTime(shift.getEndTime()) + ")";
    }

    private static String staffDisplay(Staff staff) { return staff.getStaffId() + " - " + valueOrEmpty(staff.getFullName()); }

    private static String floatDisplay(CashFloatConfig config) {
        return config.getConfigId() + " - " + MONEY.format(config.getFloatAmount() != null ? config.getFloatAmount() : BigDecimal.ZERO);
    }

    private static String formatTime(LocalTime time) { return time != null ? time.format(HM) : ""; }
    private static String formatDate(LocalDateTime dateTime) { return dateTime != null ? dateTime.toLocalDate().format(DATE) : ""; }
    private static String formatDateTime(LocalDateTime dateTime) { return dateTime != null ? dateTime.format(DATE) + " " + dateTime.format(HM) : ""; }
    private static String valueOrEmpty(String value) { return value != null ? value : ""; }
}

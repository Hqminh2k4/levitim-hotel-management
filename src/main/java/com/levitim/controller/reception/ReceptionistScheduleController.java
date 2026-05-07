package com.levitim.controller.reception;

import com.levitim.dto.reception.ShiftScheduleRow;
import com.levitim.entities.UserAccount;
import com.levitim.services.impl.ReceptionistService;
import com.levitim.utils.ModalUtils;
import com.levitim.utils.SessionManager;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public class ReceptionistScheduleController {

    private static final DateTimeFormatter DF = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter TF = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter DTF = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final ReceptionistService service = new ReceptionistService();
    private final NumberFormat vnd = NumberFormat.getNumberInstance(Locale.forLanguageTag("vi-VN"));

    @FXML private DatePicker dpFromDay;
    @FXML private DatePicker dpToDay;
    @FXML private ComboBox<Integer> cbMonth;
    @FXML private TextField txtYear;
    @FXML private TableView<ShiftScheduleRow> tableSchedule;
    @FXML private TableColumn<ShiftScheduleRow, String> colDate;
    @FXML private TableColumn<ShiftScheduleRow, String> colShift;
    @FXML private TableColumn<ShiftScheduleRow, String> colScheduled;
    @FXML private TableColumn<ShiftScheduleRow, String> colOpen;
    @FXML private TableColumn<ShiftScheduleRow, String> colClose;
    @FXML private TableColumn<ShiftScheduleRow, String> colRevenue;
    @FXML private TableColumn<ShiftScheduleRow, String> colStatus;
    @FXML private TableColumn<ShiftScheduleRow, String> colRemarks;

    @FXML
    public void initialize() {
        vnd.setMaximumFractionDigits(0);
        LocalDate today = LocalDate.now();
        dpFromDay.setValue(today);
        dpToDay.setValue(today);
        cbMonth.getItems().setAll(1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12);
        cbMonth.setValue(today.getMonthValue());
        txtYear.setText(String.valueOf(today.getYear()));
        configureTable();
        configureAutoFilter();
        loadRange(today.withDayOfMonth(1), today.withDayOfMonth(today.lengthOfMonth()));
    }

    @FXML
    public void handleReload(ActionEvent event) {
        handleApplyFilter(event);
    }

    @FXML
    public void handleApplyFilter(ActionEvent event) {
        LocalDate from = dpFromDay.getValue() != null ? dpFromDay.getValue() : LocalDate.now();
        LocalDate to = dpToDay.getValue() != null ? dpToDay.getValue() : from;
        if (to.isBefore(from)) {
            ModalUtils.showError("Ca làm", "Ngày kết thúc phải lớn hơn hoặc bằng ngày bắt đầu.");
            return;
        }
        loadRange(from, to);
    }

    private void configureTable() {
        colDate.setCellValueFactory(c -> new SimpleStringProperty(fmtDate(c.getValue().workingDate())));
        colShift.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().shiftId()));
        colScheduled.setCellValueFactory(c -> new SimpleStringProperty(fmtTime(c.getValue().scheduledStart()) + " - " + fmtTime(c.getValue().scheduledEnd())));
        colOpen.setCellValueFactory(c -> new SimpleStringProperty(fmtDateTime(c.getValue().actualOpenTime())));
        colClose.setCellValueFactory(c -> new SimpleStringProperty(fmtDateTime(c.getValue().actualCloseTime())));
        colRevenue.setCellValueFactory(c -> new SimpleStringProperty(formatVnd(c.getValue().shiftRevenue())));
        colStatus.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().status()));
        colRemarks.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().remarks() == null ? "" : c.getValue().remarks()));
        tableSchedule.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
    }

    private void configureAutoFilter() {
        dpFromDay.valueProperty().addListener((obs, old, value) -> applyDateFilterIfReady());
        dpToDay.valueProperty().addListener((obs, old, value) -> applyDateFilterIfReady());
        cbMonth.valueProperty().addListener((obs, old, value) -> filterMonthIfReady());
        txtYear.textProperty().addListener((obs, old, value) -> {
            if (value != null && value.trim().matches("\\d{4}")) {
                filterMonthIfReady();
            }
        });
    }

    private void applyDateFilterIfReady() {
        if (tableSchedule != null) {
            handleApplyFilter(null);
        }
    }

    private void filterMonthIfReady() {
        if (tableSchedule == null
                || cbMonth.getValue() == null
                || txtYear.getText() == null
                || !txtYear.getText().trim().matches("\\d{4}")) {
            return;
        }
        int year = parseYear();
        YearMonth ym = YearMonth.of(year, cbMonth.getValue());
        loadRange(ym.atDay(1), ym.atEndOfMonth());
    }

    private void loadRange(LocalDate from, LocalDate to) {
        UserAccount account = SessionManager.getInstance().getCurrentUser();
        String staffId = account != null ? account.getStaffId() : null;
        try {
            tableSchedule.setItems(FXCollections.observableArrayList(service.scheduleForStaff(staffId, from, to)));
        } catch (RuntimeException ex) {
            ModalUtils.showError("Ca làm", ex.getMessage());
        }
    }

    private int parseYear() {
        try {
            return Integer.parseInt(txtYear.getText().trim());
        } catch (Exception ignored) {
            int current = LocalDate.now().getYear();
            txtYear.setText(String.valueOf(current));
            return current;
        }
    }

    private static String fmtDate(LocalDateTime dt) {
        return dt == null ? "--" : DF.format(dt);
    }

    private static String fmtTime(LocalDateTime dt) {
        return dt == null ? "--" : TF.format(dt);
    }

    private static String fmtDateTime(LocalDateTime dt) {
        return dt == null ? "--" : DTF.format(dt);
    }

    private String formatVnd(BigDecimal amount) {
        return vnd.format(amount == null ? BigDecimal.ZERO : amount) + "đ";
    }
}

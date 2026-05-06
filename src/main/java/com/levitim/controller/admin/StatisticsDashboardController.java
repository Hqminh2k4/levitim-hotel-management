package com.levitim.controller.admin;

import com.levitim.dto.stats.DateAmountRow;
import com.levitim.dto.stats.NamedAmountRow;
import com.levitim.services.ServiceException;
import com.levitim.services.impl.StatisticsService;
import com.levitim.utils.ModalUtils;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TabPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.temporal.IsoFields;
import java.util.List;
import java.util.Locale;

public class StatisticsDashboardController {

    private static final String STAFF_TOTAL = "Tổng theo nhân viên";
    private static final String STAFF_SHIFT = "Theo nhân viên và ca (ShiftRecord + Shift)";

    @FXML
    private DatePicker dpFrom;
    @FXML
    private DatePicker dpTo;
    @FXML
    private ComboBox<String> cbPreset;
    @FXML
    private ComboBox<String> cbStaffMode;
    @FXML
    private TabPane tabs;
    @FXML
    private VBox revenueBarsBox;
    @FXML
    private TableView<DateAmountRow> tblDay;
    @FXML
    private TableColumn<DateAmountRow, String> colDay;
    @FXML
    private TableColumn<DateAmountRow, String> colDayAmt;
    @FXML
    private TableView<NamedAmountRow> tblStaff;
    @FXML
    private TableColumn<NamedAmountRow, String> colStaffName;
    @FXML
    private TableColumn<NamedAmountRow, String> colStaffAmt;
    @FXML
    private TableView<NamedAmountRow> tblSvc;
    @FXML
    private TableColumn<NamedAmountRow, String> colSvcLabel;
    @FXML
    private TableColumn<NamedAmountRow, String> colSvcAmt;
    @FXML
    private TableView<NamedAmountRow> tblRt;
    @FXML
    private TableColumn<NamedAmountRow, String> colRtName;
    @FXML
    private TableColumn<NamedAmountRow, String> colRtAmt;

    private final StatisticsService statisticsService = new StatisticsService();
    private final NumberFormat money = NumberFormat.getNumberInstance(Locale.forLanguageTag("vi-VN"));

    @FXML
    public void initialize() {
        colDay.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().day().toString()));
        colDayAmt.setCellValueFactory(c -> new SimpleStringProperty(fmt(c.getValue().amount())));
        colStaffName.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().label()));
        colStaffAmt.setCellValueFactory(c -> new SimpleStringProperty(fmt(c.getValue().amount())));
        colSvcLabel.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().label()));
        colSvcAmt.setCellValueFactory(c -> new SimpleStringProperty(fmt(c.getValue().amount())));
        colRtName.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().label()));
        colRtAmt.setCellValueFactory(c -> new SimpleStringProperty(fmt(c.getValue().amount())));
        cbPreset.setItems(FXCollections.observableArrayList(
                "7 ngày gần nhất", "Tháng này", "Quý này", "Năm nay"));
        cbPreset.getSelectionModel().selectedItemProperty().addListener((o, a, b) -> applyPreset(b));
        cbStaffMode.setItems(FXCollections.observableArrayList(STAFF_TOTAL, STAFF_SHIFT));
        cbStaffMode.getSelectionModel().selectFirst();
        cbStaffMode.getSelectionModel().selectedItemProperty().addListener((o, a, b) -> {
            if (tabs.getSelectionModel().getSelectedIndex() == 1) {
                refreshStaffTab();
            }
        });
        LocalDate t = LocalDate.now();
        dpFrom.setValue(t.withDayOfMonth(1));
        dpTo.setValue(t);
        tabs.getSelectionModel().selectedIndexProperty().addListener((o, a, b) -> refreshCurrentTab());
        refreshCurrentTab();
    }

    private void applyPreset(String preset) {
        if (preset == null) {
            return;
        }
        LocalDate t = LocalDate.now();
        switch (preset) {
            case "7 ngày gần nhất" -> {
                dpFrom.setValue(t.minusDays(6));
                dpTo.setValue(t);
            }
            case "Tháng này" -> {
                dpFrom.setValue(t.withDayOfMonth(1));
                dpTo.setValue(t);
            }
            case "Quý này" -> {
                int q = t.get(IsoFields.QUARTER_OF_YEAR);
                LocalDate start = LocalDate.of(t.getYear(), (q - 1) * 3 + 1, 1);
                dpFrom.setValue(start);
                dpTo.setValue(t);
            }
            case "Năm nay" -> {
                dpFrom.setValue(LocalDate.of(t.getYear(), 1, 1));
                dpTo.setValue(t);
            }
            default -> {
            }
        }
        refreshCurrentTab();
    }

    @FXML
    private void onApplyRange() {
        refreshCurrentTab();
    }

    public void refresh() {
        refreshCurrentTab();
    }

    @FXML
    private void refreshCurrentTab() {
        LocalDate from = dpFrom.getValue();
        LocalDate to = dpTo.getValue();
        if (from == null || to == null) {
            return;
        }
        int idx = tabs.getSelectionModel().getSelectedIndex();
        try {
            if (idx == 0) {
                refreshTimeTab(from, to);
            } else if (idx == 1) {
                refreshStaffTab(from, to);
            } else if (idx == 2) {
                tblSvc.setItems(FXCollections.observableArrayList(
                        statisticsService.serviceTotals(from, to)));
            } else if (idx == 3) {
                tblRt.setItems(FXCollections.observableArrayList(
                        statisticsService.roomTypeTotals(from, to)));
            }
        } catch (ServiceException ex) {
            ModalUtils.showError("Thống kê", ex.getMessage());
        }
    }

    private void refreshTimeTab(LocalDate from, LocalDate to) {
        List<DateAmountRow> rows = statisticsService.revenueByInvoiceDay(from, to);
        tblDay.setItems(FXCollections.observableArrayList(rows));
        revenueBarsBox.getChildren().clear();
        BigDecimal maxBd = BigDecimal.ZERO;
        for (DateAmountRow r : rows) {
            if (r.amount() != null && r.amount().compareTo(maxBd) > 0) {
                maxBd = r.amount();
            }
        }
        double max = maxBd.doubleValue() <= 0 ? 1.0 : maxBd.doubleValue();
        final double maxBarPx = 440.0;
        for (DateAmountRow r : rows) {
            double val = r.amount() != null ? r.amount().doubleValue() : 0d;
            double w = Math.max(8, val / max * maxBarPx);
            Label dayLbl = new Label(r.day().toString());
            dayLbl.setMinWidth(112);
            dayLbl.getStyleClass().add("sub-text");
            Region bar = new Region();
            bar.setPrefWidth(w);
            bar.setMinWidth(w);
            bar.setMaxWidth(w);
            bar.setMinHeight(22);
            bar.setPrefHeight(22);
            bar.setStyle("-fx-background-color: linear-gradient(to right, #60a5fa, #2563eb); -fx-background-radius: 8;");
            HBox.setHgrow(bar, Priority.NEVER);
            Label amtLbl = new Label(fmt(r.amount()));
            amtLbl.getStyleClass().add("form-label");
            HBox line = new HBox(12, dayLbl, bar, amtLbl);
            line.setAlignment(Pos.CENTER_LEFT);
            revenueBarsBox.getChildren().add(line);
        }
    }

    private void refreshStaffTab() {
        LocalDate from = dpFrom.getValue();
        LocalDate to = dpTo.getValue();
        if (from == null || to == null) {
            return;
        }
        try {
            refreshStaffTab(from, to);
        } catch (ServiceException ex) {
            ModalUtils.showError("Thống kê", ex.getMessage());
        }
    }

    private void refreshStaffTab(LocalDate from, LocalDate to) {
        String mode = cbStaffMode.getSelectionModel().getSelectedItem();
        List<NamedAmountRow> rows = STAFF_SHIFT.equals(mode)
                ? statisticsService.revenueByStaffShift(from, to)
                : statisticsService.revenueByStaff(from, to);
        tblStaff.setItems(FXCollections.observableArrayList(rows));
    }

    private String fmt(BigDecimal v) {
        if (v == null) {
            return "0";
        }
        return money.format(v) + " đ";
    }
}

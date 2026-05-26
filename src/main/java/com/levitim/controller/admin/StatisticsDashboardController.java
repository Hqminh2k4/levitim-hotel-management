package com.levitim.controller.admin;

import com.levitim.dto.stats.DateAmountRow;
import com.levitim.dto.stats.AssociationAnalysisResult;
import com.levitim.dto.stats.AssociationRuleResult;
import com.levitim.dto.stats.NamedAmountRow;
import com.levitim.services.ServiceException;
import com.levitim.services.impl.AssociationAnalysisService;
import com.levitim.services.impl.StatisticsService;
import com.levitim.utils.ModalUtils;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Button;
import javafx.scene.control.Dialog;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.TabPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;
import javafx.scene.text.TextFlow;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.temporal.IsoFields;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class StatisticsDashboardController {

    private static final String STAFF_TOTAL = "Tổng theo nhân viên";
    private static final String STAFF_SHIFT = "Theo nhân viên và ca (ShiftRecord + Shift)";
    private static final String FILTER_RANGE = "Khoảng ngày";
    private static final String FILTER_MONTH = "Theo tháng";
    private static final String FILTER_QUARTER = "Theo quý";
    private static final String FILTER_YEAR = "Theo năm";
    private static final DateTimeFormatter DATE_VN = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    @FXML
    private DatePicker dpFrom;
    @FXML
    private DatePicker dpTo;
    @FXML
    private ComboBox<String> cbPeriodMode;
    @FXML
    private ComboBox<String> cbPreset;
    @FXML
    private ComboBox<Integer> cbYear;
    @FXML
    private ComboBox<String> cbQuarter;
    @FXML
    private ComboBox<String> cbMonth;
    @FXML
    private Label lblFrom;
    @FXML
    private Label lblTo;
    @FXML
    private Label lblYear;
    @FXML
    private Label lblQuarter;
    @FXML
    private Label lblMonth;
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
    @FXML
    private ComboBox<String> cbAssociationAlgorithm;
    @FXML
    private TextField txtMinSupport;
    @FXML
    private TextField txtMinConfidence;
    @FXML
    private TextField txtMinLift;
    @FXML
    private TextField txtMaxRules;
    @FXML
    private Label lblAssociationSummary;
    @FXML
    private TableView<AssociationRuleResult> tblAssociationRules;
    @FXML
    private TableColumn<AssociationRuleResult, String> colRulePremise;
    @FXML
    private TableColumn<AssociationRuleResult, String> colRuleConsequence;
    @FXML
    private TableColumn<AssociationRuleResult, String> colRuleSupport;
    @FXML
    private TableColumn<AssociationRuleResult, String> colRuleConfidence;
    @FXML
    private TableColumn<AssociationRuleResult, String> colRuleLift;
    @FXML
    private TableColumn<AssociationRuleResult, Void> colRuleAction;

    private final StatisticsService statisticsService = new StatisticsService();
    private final AssociationAnalysisService associationAnalysisService = new AssociationAnalysisService();
    private final NumberFormat money = NumberFormat.getNumberInstance(Locale.forLanguageTag("vi-VN"));
    private boolean updatingPeriodFilters;

    @FXML
    public void initialize() {
        colDay.setCellValueFactory(c -> new SimpleStringProperty(formatDate(c.getValue().day())));
        colDayAmt.setCellValueFactory(c -> new SimpleStringProperty(fmt(c.getValue().amount())));
        colStaffName.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().label()));
        colStaffAmt.setCellValueFactory(c -> new SimpleStringProperty(fmt(c.getValue().amount())));
        colSvcLabel.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().label()));
        colSvcAmt.setCellValueFactory(c -> new SimpleStringProperty(fmt(c.getValue().amount())));
        colRtName.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().label()));
        colRtAmt.setCellValueFactory(c -> new SimpleStringProperty(fmt(c.getValue().amount())));
        colRulePremise.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().premise()));
        colRuleConsequence.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().consequence()));
        colRuleSupport.setCellValueFactory(c -> new SimpleStringProperty(percent(c.getValue().support())));
        colRuleConfidence.setCellValueFactory(c -> new SimpleStringProperty(percent(c.getValue().confidence())));
        colRuleLift.setCellValueFactory(c -> new SimpleStringProperty(String.format(Locale.US, "%.2f", c.getValue().lift())));
        tblAssociationRules.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        colRuleAction.setCellFactory(col -> new javafx.scene.control.TableCell<>() {
            private final Button btn = new Button("Xem");
            {
                btn.getStyleClass().add("guest-toolbar-btn-slate");
                btn.setOnAction(e -> {
                    AssociationRuleResult row = getTableView().getItems().get(getIndex());
                    showAssociationRuleDetails(row);
                });
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : btn);
            }
        });
        cbPeriodMode.setItems(FXCollections.observableArrayList(
                FILTER_RANGE, FILTER_MONTH, FILTER_QUARTER, FILTER_YEAR));
        cbPeriodMode.getSelectionModel().selectedItemProperty().addListener((o, a, b) -> updateFilterVisibility());
        cbPreset.setItems(FXCollections.observableArrayList(
                "7 ngày gần nhất", "Tháng này", "Quý này", "Năm nay"));
        cbPreset.getSelectionModel().selectedItemProperty().addListener((o, a, b) -> applyPreset(b));
        setupPeriodFilters();
        cbStaffMode.setItems(FXCollections.observableArrayList(STAFF_TOTAL, STAFF_SHIFT));
        cbStaffMode.getSelectionModel().selectFirst();
        cbStaffMode.getSelectionModel().selectedItemProperty().addListener((o, a, b) -> {
            if (tabs.getSelectionModel().getSelectedIndex() == 1) {
                refreshStaffTab();
            }
        });
        cbAssociationAlgorithm.setItems(FXCollections.observableArrayList(
                AssociationAnalysisService.ALGO_FP_GROWTH,
                AssociationAnalysisService.ALGO_APRIORI));
        cbAssociationAlgorithm.getSelectionModel().selectFirst();
        LocalDate t = LocalDate.now();
        dpFrom.setValue(t.withDayOfMonth(1));
        dpTo.setValue(t);
        cbPeriodMode.getSelectionModel().select(FILTER_RANGE);
        updateFilterVisibility();
        tabs.getSelectionModel().selectedIndexProperty().addListener((o, a, b) -> refreshCurrentTab());
        refreshCurrentTab();
    }

    private void setupPeriodFilters() {
        LocalDate today = LocalDate.now();
        List<Integer> years = new ArrayList<>();
        for (int y = today.getYear() - 5; y <= today.getYear() + 1; y++) {
            years.add(y);
        }
        cbYear.setItems(FXCollections.observableArrayList(years));
        cbQuarter.setItems(FXCollections.observableArrayList("Quý 1", "Quý 2", "Quý 3", "Quý 4"));
        cbYear.getSelectionModel().select(Integer.valueOf(today.getYear()));
        cbQuarter.getSelectionModel().select("Quý " + today.get(IsoFields.QUARTER_OF_YEAR));
        refreshMonthItems();

        cbQuarter.getSelectionModel().selectedItemProperty().addListener((o, a, b) -> refreshMonthItems());
    }

    private void refreshMonthItems() {
        updatingPeriodFilters = true;
        try {
            int quarter = selectedQuarter();
            List<String> months = new ArrayList<>();
            int start = (quarter - 1) * 3 + 1;
            for (int m = start; m < start + 3; m++) {
                months.add("Tháng " + m);
            }
            cbMonth.setItems(FXCollections.observableArrayList(months));
            cbMonth.getSelectionModel().selectFirst();
        } finally {
            updatingPeriodFilters = false;
        }
    }

    private void updateFilterVisibility() {
        String mode = selectedMode();
        boolean range = FILTER_RANGE.equals(mode);
        boolean month = FILTER_MONTH.equals(mode);
        boolean quarter = FILTER_QUARTER.equals(mode);
        boolean year = FILTER_YEAR.equals(mode);

        setVisibleManaged(lblFrom, range);
        setVisibleManaged(dpFrom, range);
        setVisibleManaged(lblTo, range);
        setVisibleManaged(dpTo, range);
        setVisibleManaged(cbPreset, range);
        setVisibleManaged(lblYear, month || quarter || year);
        setVisibleManaged(cbYear, month || quarter || year);
        setVisibleManaged(lblQuarter, month || quarter);
        setVisibleManaged(cbQuarter, month || quarter);
        setVisibleManaged(lblMonth, month);
        setVisibleManaged(cbMonth, month);
    }

    private String selectedMode() {
        String mode = cbPeriodMode.getSelectionModel().getSelectedItem();
        return mode == null || mode.isBlank() ? FILTER_RANGE : mode;
    }

    private static void setVisibleManaged(javafx.scene.Node node, boolean visible) {
        if (node != null) {
            node.setVisible(visible);
            node.setManaged(visible);
        }
    }

    private void applyPeriodFilters() {
        if (updatingPeriodFilters) {
            return;
        }
        Integer year = cbYear.getSelectionModel().getSelectedItem();
        if (year == null) {
            return;
        }
        int quarter = selectedQuarter();
        int month = selectedMonth();
        LocalDate from;
        LocalDate to;
        String mode = selectedMode();
        if (FILTER_MONTH.equals(mode) && month > 0) {
            YearMonth ym = YearMonth.of(year, month);
            from = ym.atDay(1);
            to = ym.atEndOfMonth();
        } else if (FILTER_QUARTER.equals(mode)) {
            int startMonth = (quarter - 1) * 3 + 1;
            from = LocalDate.of(year, startMonth, 1);
            to = YearMonth.of(year, startMonth + 2).atEndOfMonth();
        } else {
            from = LocalDate.of(year, 1, 1);
            to = LocalDate.of(year, 12, 31);
        }
        dpFrom.setValue(from);
        dpTo.setValue(to);
    }

    private int selectedQuarter() {
        String value = cbQuarter.getSelectionModel().getSelectedItem();
        return switch (value) {
            case "Quý 1" -> 1;
            case "Quý 2" -> 2;
            case "Quý 3" -> 3;
            case "Quý 4" -> 4;
            default -> 1;
        };
    }

    private int selectedMonth() {
        String value = cbMonth.getSelectionModel().getSelectedItem();
        if (value == null || !value.startsWith("Tháng ")) {
            return 0;
        }
        try {
            return Integer.parseInt(value.substring("Tháng ".length()).trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private void applyPreset(String preset) {
        if (preset == null) {
            return;
        }
        LocalDate t = LocalDate.now();
        cbPeriodMode.getSelectionModel().select(FILTER_RANGE);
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
        if (!FILTER_RANGE.equals(selectedMode())) {
            cbPreset.getSelectionModel().clearSelection();
            applyPeriodFilters();
        }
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
            } else if (idx == 4 && tblAssociationRules.getItems().isEmpty()) {
                handleRunAssociationAnalysis();
            }
        } catch (ServiceException ex) {
            ModalUtils.showError("Thống kê", ex.getMessage());
        }
    }

    @FXML
    private void handleRunAssociationAnalysis() {
        LocalDate from = dpFrom.getValue();
        LocalDate to = dpTo.getValue();
        try {
            AssociationAnalysisResult result = associationAnalysisService.analyze(
                    from,
                    to,
                    cbAssociationAlgorithm.getSelectionModel().getSelectedItem(),
                    parseDouble(txtMinSupport, 0.08),
                    parseDouble(txtMinConfidence, 0.45),
                    parseDouble(txtMinLift, 1.05),
                    parseInt(txtMaxRules, 20));
            tblAssociationRules.setItems(FXCollections.observableArrayList(result.rules()));
            lblAssociationSummary.setText("GD: " + result.transactionCount()
                    + " | Item: " + result.itemCount()
                    + " | Luật: " + result.rules().size()
                    + " | " + result.algorithm());
            if (result.rules().isEmpty()) {
                ModalUtils.showInfo("Xu hướng tiêu dùng",
                        result.transactionCount() < 3
                                ? "Chưa đủ giao dịch đã thanh toán trong khoảng đã chọn để khai phá luật."
                                : "Không tìm thấy luật phù hợp. Hãy giảm support/confidence/lift hoặc mở rộng khoảng thời gian.");
            }
        } catch (ServiceException ex) {
            ModalUtils.showError("Xu hướng tiêu dùng", ex.getMessage());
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
            Label dayLbl = new Label(formatDate(r.day()));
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

    private static String formatDate(LocalDate date) {
        return date == null ? "" : date.format(DATE_VN);
    }

    private String percent(double value) {
        return String.format(Locale.US, "%.1f%%", value * 100.0);
    }

    private void showAssociationRuleDetails(AssociationRuleResult rule) {
        if (rule == null) {
            return;
        }
        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle("Chi tiết luật kết hợp");
        dialog.getDialogPane().getButtonTypes().setAll(ButtonType.CLOSE);

        VBox body = new VBox(14);
        body.setStyle("-fx-padding: 20; -fx-background-color: white;");
        body.getChildren().addAll(
                detailTitle("Diễn giải"),
                paragraph(rule.explanation()),
                metricGrid(rule),
                detailTitle("Nếu có"),
                paragraph(rule.premise()),
                detailTitle("Thì thường có"),
                paragraph(rule.consequence()),
                detailTitle("Gợi ý quản lý"),
                paragraph(rule.suggestion())
        );
        dialog.getDialogPane().setContent(body);
        dialog.getDialogPane().setMinWidth(720);
        ModalUtils.applyStylesheet(dialog.getDialogPane());
        dialog.showAndWait();
    }

    private Label detailTitle(String text) {
        Label label = new Label(text);
        label.setStyle("-fx-font-size: 14px; -fx-font-weight: 900; -fx-text-fill: #1e3a8a;");
        return label;
    }

    private TextFlow paragraph(String text) {
        TextFlow flow = new TextFlow(new Text(text == null || text.isBlank() ? "-" : text));
        flow.setStyle("-fx-background-color: #f8fafc; -fx-border-color: #dbeafe; -fx-border-radius: 10; -fx-background-radius: 10; -fx-padding: 12; -fx-line-spacing: 3;");
        flow.setMaxWidth(660);
        return flow;
    }

    private HBox metricGrid(AssociationRuleResult rule) {
        HBox row = new HBox(10,
                metricChip("Support", percent(rule.support())),
                metricChip("Confidence", percent(rule.confidence())),
                metricChip("Lift", String.format(Locale.US, "%.2f", rule.lift())),
                metricChip("Số GD", rule.supportCount() + "/" + rule.transactionCount()));
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    private VBox metricChip(String label, String value) {
        Label l = new Label(label);
        l.setStyle("-fx-text-fill: #64748b; -fx-font-weight: 800;");
        Label v = new Label(value);
        v.setStyle("-fx-text-fill: #0f172a; -fx-font-size: 16px; -fx-font-weight: 900;");
        VBox box = new VBox(3, l, v);
        box.setStyle("-fx-background-color: #eef4ff; -fx-background-radius: 12; -fx-padding: 10 14;");
        return box;
    }

    private double parseDouble(TextField field, double fallback) {
        if (field == null || field.getText() == null || field.getText().isBlank()) {
            return fallback;
        }
        try {
            String raw = field.getText().trim().replace(',', '.');
            return Double.parseDouble(raw);
        } catch (NumberFormatException ex) {
            return fallback;
        }
    }

    private int parseInt(TextField field, int fallback) {
        if (field == null || field.getText() == null || field.getText().isBlank()) {
            return fallback;
        }
        try {
            return Integer.parseInt(field.getText().trim());
        } catch (NumberFormatException ex) {
            return fallback;
        }
    }
}

package com.levitim.controller.dashboard;

import com.levitim.dto.booking.PendingDepositRowDto;
import com.levitim.dto.booking.RoomTypeSummaryDto;
import com.levitim.dto.dashboard.DashboardSnapshot;
import com.levitim.dto.dashboard.DashboardTopServiceRow;
import com.levitim.dto.dashboard.RoomTypeShare;
import com.levitim.dto.invoice.InvoiceMonthTotal;
import com.levitim.services.impl.BookingService;
import com.levitim.services.impl.DashboardService;
import com.levitim.services.interfaces.IBookingService;
import com.levitim.services.interfaces.IDashboardService;
import com.levitim.utils.ModalUtils;
import javafx.application.Platform;
import javafx.beans.binding.Bindings;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.Cursor;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.effect.DropShadow;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.util.Duration;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public class DashboardHomeController {

    private static final DateTimeFormatter DTF_HM = DateTimeFormatter.ofPattern("HH:mm");

    private final IDashboardService dashboardService = new DashboardService();
    private final IBookingService bookingService = new BookingService();
    private final NumberFormat vnd = NumberFormat.getNumberInstance(Locale.forLanguageTag("vi-VN"));
    private final List<PieLabelBinding> pieLabelBindings = new ArrayList<>();
    private boolean pieResizeBound;

    private int chartYear = LocalDate.now().getYear();

    @FXML
    private Label lblBadgeRevenue;
    @FXML
    private Label lblKpiRevenue;
    @FXML
    private Label lblBadgeBookings;
    @FXML
    private Label lblKpiBookings;
    @FXML
    private Label lblBadgeOccupancy;
    @FXML
    private Label lblKpiOccupancy;
    @FXML
    private Label lblBadgeFb;
    @FXML
    private Label lblKpiFb;
    @FXML
    private BarChart<String, Number> barChartRevenue;
    @FXML
    private PieChart pieChartRoom;
    @FXML
    private Pane panePieLabels;
    @FXML
    private HBox hboxYearFilter;
    @FXML
    private Button btnYear2026;
    @FXML
    private Button btnYear2025;
    @FXML
    private TextField txtSearchYear;
    @FXML
    private VBox boxRoomStatusList;
    @FXML
    private Label lblCheckInCount;
    @FXML
    private VBox boxCheckIns;
    @FXML
    private VBox boxTopServices;
    @FXML
    private javafx.scene.layout.FlowPane flowRoomTypeCards;
    @FXML
    private VBox boxCheckOuts;
    @FXML
    private StackPane overlayRoomTypeDetails;
    @FXML
    private Label lblDashRoomTypeTitle;
    @FXML
    private Label lblDashRoomTypeCapacity;
    @FXML
    private Label lblDashPriceHourly;
    @FXML
    private Label lblDashPriceNightly;

    @FXML
    public void initialize() {
        vnd.setMaximumFractionDigits(0);
        vnd.setMinimumFractionDigits(0);
        chartYear = LocalDate.now().getYear();
        if (btnYear2026 != null) {
            btnYear2026.setText(String.valueOf(chartYear));
        }
        if (btnYear2025 != null) {
            btnYear2025.setText(String.valueOf(chartYear - 1));
        }
        syncYearChipStyles();
        bindPieRelayout();
        Platform.runLater(this::reloadSafely);
    }

    private void bindPieRelayout() {
        if (pieResizeBound || pieChartRoom == null) {
            return;
        }
        pieResizeBound = true;
        pieChartRoom.widthProperty().addListener((obs, o, n) -> schedulePieLabelRelayout());
        pieChartRoom.heightProperty().addListener((obs, o, n) -> schedulePieLabelRelayout());
    }

    private void schedulePieLabelRelayout() {
        Platform.runLater(this::positionPiePercentLabels);
    }

    @FXML
    public void closeRoomTypeDetailsOverlay() {
        if (overlayRoomTypeDetails == null) {
            return;
        }
        overlayRoomTypeDetails.setVisible(false);
        overlayRoomTypeDetails.setManaged(false);
        overlayRoomTypeDetails.setMouseTransparent(true);
        overlayRoomTypeDetails.setPickOnBounds(false);
    }

    @FXML
    public void handleRoomTypeOverlayBackdrop(MouseEvent e) {
        if (overlayRoomTypeDetails != null && e.getTarget() == overlayRoomTypeDetails) {
            closeRoomTypeDetailsOverlay();
        }
    }

    private void openRoomTypeDetailsOverlay(RoomTypeSummaryDto type) {
        if (overlayRoomTypeDetails == null || type == null) {
            return;
        }
        String name = type.getTypeName() != null ? type.getTypeName() : "Loại phòng";
        if (lblDashRoomTypeTitle != null) {
            lblDashRoomTypeTitle.setText(name.toUpperCase(Locale.ROOT));
        }
        if (lblDashRoomTypeCapacity != null) {
            lblDashRoomTypeCapacity.setText("Sức chứa tối đa: " + type.getMaxOccupancy() + " người");
        }
        if (lblDashPriceHourly != null) {
            lblDashPriceHourly.setText(vnd.format(nz(type.getHourlyPrice())) + "đ");
        }
        if (lblDashPriceNightly != null) {
            lblDashPriceNightly.setText(vnd.format(nz(type.getNightlyPrice())) + "đ");
        }
        overlayRoomTypeDetails.setVisible(true);
        overlayRoomTypeDetails.setManaged(true);
        overlayRoomTypeDetails.setMouseTransparent(false);
        overlayRoomTypeDetails.setPickOnBounds(true);
        overlayRoomTypeDetails.toFront();
    }

    private void reloadSafely() {
        try {
            reload();
        } catch (Exception ex) {
            ModalUtils.showError("Tổng quan", "Không tải được dữ liệu dashboard: " + ex.getMessage());
        }
    }

    @FXML
    public void handleReload(ActionEvent event) {
        txtSearchYear.clear();
        txtSearchYear.setStyle(null);
        syncYearChipStyles();
        reloadSafely();
    }

    @FXML
    public void handleViewReport(ActionEvent event) {
        ModalUtils.showInfo("Báo cáo",
                "Dữ liệu chi tiết theo kỳ: dùng màn Hóa đơn (lọc ngày) và các báo cáo Thống kê trong hệ thống.");
    }

    @FXML
    public void handleYearFilter(ActionEvent event) {
        Button clicked = (Button) event.getSource();
        try {
            chartYear = Integer.parseInt(clicked.getText().trim());
        } catch (NumberFormatException ex) {
            return;
        }
        if (txtSearchYear != null) {
            txtSearchYear.clear();
            txtSearchYear.setStyle(null);
        }
        syncYearChipStyles();
        reloadSafely();
    }

    @FXML
    public void handleSearchYear(ActionEvent event) {
        if (txtSearchYear == null) {
            return;
        }
        String input = txtSearchYear.getText().trim();
        if (!input.matches("\\d{4}")) {
            ModalUtils.showError("Lỗi", "Vui lòng nhập năm hợp lệ (ví dụ: 2023)");
            return;
        }
        int year = Integer.parseInt(input);
        if (year > LocalDate.now().getYear()) {
            ModalUtils.showError("Cảnh báo", "Không thể xem dữ liệu năm tương lai.");
            return;
        }
        chartYear = year;
        if (hboxYearFilter != null) {
            for (Node n : hboxYearFilter.getChildren()) {
                if (n instanceof Button b) {
                    String t = b.getText();
                    if (t != null && t.matches("\\d{4}")) {
                        b.getStyleClass().removeAll("active-chip", "badge-blue");
                        b.getStyleClass().addAll("chip", "badge-gray");
                    }
                }
            }
        }
        txtSearchYear.setStyle("-fx-border-color: #3b82f6; -fx-border-width: 2px; -fx-border-radius: 6px;");
        reloadSafely();
    }

    private void syncYearChipStyles() {
        if (hboxYearFilter == null) {
            return;
        }
        for (Node n : hboxYearFilter.getChildren()) {
            if (!(n instanceof Button b)) {
                continue;
            }
            String text = b.getText();
            if (text == null || !text.matches("\\d{4}")) {
                continue;
            }
            int y = Integer.parseInt(text);
            b.getStyleClass().removeAll("active-chip", "badge-blue", "chip", "badge-gray");
            if (y == chartYear) {
                b.getStyleClass().addAll("active-chip", "badge-blue");
            } else {
                b.getStyleClass().addAll("chip", "badge-gray");
            }
        }
    }

    private void reload() {
        try {
            DashboardSnapshot s = dashboardService.loadSnapshot(chartYear);
            bindRevenueKpi(s);
            bindBookingsKpi(s);
            bindOccupancyKpi(s);
            bindFbKpi(s);
            refreshBarChart(s.monthlyNetCurrentYear());
            refreshPieChart(s.roomTypeMix());
            fillRoomStatusList(s);
            fillTopServices(s);
            fillRoomTypeCards();
            fillTodayMovementLists();
        } catch (Exception ex) {
            ModalUtils.showError("Tổng quan", ex.getMessage());
            if (barChartRevenue != null) {
                barChartRevenue.getData().clear();
            }
            if (pieChartRoom != null) {
                pieChartRoom.getData().clear();
            }
            if (panePieLabels != null) {
                panePieLabels.getChildren().clear();
            }
        }
    }

    private void bindRevenueKpi(DashboardSnapshot s) {
        BigDecimal cur = nz(s.revenueYearTotal());
        BigDecimal prev = nz(s.revenuePrevYearTotal());
        if (lblKpiRevenue != null) {
            lblKpiRevenue.setText(vnd.format(cur) + "đ");
        }
        applyPctBadge(lblBadgeRevenue, cur, prev);
    }

    private void bindBookingsKpi(DashboardSnapshot s) {
        long inYear = s.reservationDetailsBookedInChartYear();
        long inPrevYear = s.reservationDetailsBookedInChartPrevYear();
        if (lblKpiBookings != null) {
            lblKpiBookings.setText(String.valueOf(inYear));
        }
        applyPctBadgeLong(lblBadgeBookings, inYear, inPrevYear);
    }

    private void bindOccupancyKpi(DashboardSnapshot s) {
        if (lblKpiOccupancy != null) {
            lblKpiOccupancy.setText("%.1f %%".formatted(s.occupancyPercent()));
        }
        applyPctBadgeLong(
                lblBadgeOccupancy,
                s.reservationDetailsBookedInChartYear(),
                s.reservationDetailsBookedInChartPrevYear()
        );
    }

    private void bindFbKpi(DashboardSnapshot s) {
        BigDecimal cur = nz(s.serviceChargeYearTotal());
        BigDecimal prev = nz(s.serviceChargePrevYearTotal());
        if (lblKpiFb != null) {
            lblKpiFb.setText(vnd.format(cur) + "đ");
        }
        applyPctBadge(lblBadgeFb, cur, prev);
    }

    private static BigDecimal nz(BigDecimal v) {
        return v != null ? v : BigDecimal.ZERO;
    }

    private void applyPctBadge(Label lbl, BigDecimal cur, BigDecimal prev) {
        if (lbl == null) {
            return;
        }
        if (prev.compareTo(BigDecimal.ZERO) == 0) {
            styleBadgeNeutral(lbl, "-");
            return;
        }
        BigDecimal pct = cur.subtract(prev).multiply(BigDecimal.valueOf(100))
                .divide(prev, 1, RoundingMode.HALF_UP);
        String sign = pct.signum() >= 0 ? "+" : "";
        String cls = pct.signum() >= 0 ? "badge-green" : "badge-red";
        styleBadge(lbl, cls, sign + pct + "%");
    }

    private void applyPctBadgeLong(Label lbl, long cur, long prev) {
        if (lbl == null) {
            return;
        }
        if (prev <= 0) {
            styleBadgeNeutral(lbl, "-");
            return;
        }
        long pct = Math.round((cur - prev) * 100.0 / prev);
        String sign = pct >= 0 ? "+" : "";
        String cls = pct >= 0 ? "badge-green" : "badge-red";
        styleBadge(lbl, cls, sign + pct + "%");
    }

    private static void styleBadgeNeutral(Label lbl, String text) {
        styleBadge(lbl, "badge-gray", text);
    }

    private static void styleBadge(Label lbl, String styleClass, String text) {
        lbl.getStyleClass().removeIf(c -> c.startsWith("badge-"));
        lbl.getStyleClass().add(styleClass);
        lbl.setText(text);
    }

    private void refreshBarChart(List<InvoiceMonthTotal> monthly) {
        if (barChartRevenue == null) {
            return;
        }
        List<InvoiceMonthTotal> safe = monthly != null ? monthly : Collections.emptyList();
        barChartRevenue.setAnimated(false);
        barChartRevenue.getData().clear();
        XYChart.Series<String, Number> series = new XYChart.Series<>();
        series.setName("Doanh Thu");
        for (InvoiceMonthTotal im : safe) {
            double trieu = nz(im.totalNet()).doubleValue() / 1_000_000.0;
            series.getData().add(new XYChart.Data<>("T" + im.month1To12(), trieu));
        }
        barChartRevenue.getData().add(series);
        barChartRevenue.setLegendVisible(true);
        XYChart.Series<String, Number> s = series;
        Platform.runLater(() -> applyBarChartTooltips(s));
    }

    private void applyBarChartTooltips(XYChart.Series<String, Number> series) {
        DecimalFormat millionFmt = new DecimalFormat("#,##0.00");
        for (XYChart.Data<String, Number> item : series.getData()) {
            java.util.function.Consumer<Node> attach = node -> {
                double trieuVnd = item.getYValue().doubleValue();
                String ttText = "Tháng: " + item.getXValue()
                        + "\nDoanh thu: " + millionFmt.format(trieuVnd) + " triệu VND";
                Tooltip tt = new Tooltip(ttText);
                tt.setStyle("-fx-font-size: 13px; -fx-background-color: #1e293b; "
                        + "-fx-text-fill: white; -fx-padding: 8 14; -fx-background-radius: 6px;");
                tt.setShowDelay(Duration.millis(50));
                tt.setHideDelay(Duration.millis(50));
                Tooltip.install(node, tt);
                node.setOnMouseEntered(e -> node.setStyle("-fx-bar-fill: #2563eb; -fx-cursor: hand;"));
                node.setOnMouseExited(e -> node.setStyle("-fx-bar-fill: #3b82f6;"));
            };
            Node n = item.getNode();
            if (n != null) {
                attach.accept(n);
            } else {
                item.nodeProperty().addListener((obs, o, newNode) -> {
                    if (newNode != null) {
                        attach.accept(newNode);
                    }
                });
            }
        }
    }

    /** Màu ổn định theo tên loại phòng (cùng loại luôn cùng màu, không phụ thuộc năm / thứ tự slice). */
    private static String pieColorStyleForType(String typeName) {
        String n = typeName == null ? "" : typeName.toLowerCase(Locale.ROOT);
        String hex;
        if (n.contains("đơn") || n.contains("don")) {
            hex = "#93c5fd";
        } else if (n.contains("đôi") || n.contains("doi")) {
            hex = "#22c55e";
        } else if (n.contains("deluxe")) {
            hex = "#f59e0b";
        } else if (n.contains("gia đình") || n.contains("gia dinh") || n.contains("family")) {
            hex = "#a855f7";
        } else if (n.contains("tổng thống") || n.contains("tong thong") || n.contains("president")) {
            hex = "#1e40af";
        } else {
            String[] fallback = {"#3b82f6", "#10b981", "#f97316", "#8b5cf6", "#64748b", "#ec4899"};
            hex = fallback[Math.floorMod(typeName.hashCode(), fallback.length)];
        }
        return "-fx-pie-color: " + hex + ";";
    }

    private void refreshPieChart(List<RoomTypeShare> shares) {
        if (pieChartRoom == null || panePieLabels == null) {
            return;
        }
        pieChartRoom.setAnimated(false);
        pieChartRoom.getData().clear();
        panePieLabels.getChildren().clear();
        pieLabelBindings.clear();
        List<RoomTypeShare> safe = shares != null ? new ArrayList<>(shares) : new ArrayList<>();
        safe.sort(Comparator.comparing(RoomTypeShare::typeName, String.CASE_INSENSITIVE_ORDER));
        for (RoomTypeShare row : safe) {
            pieChartRoom.getData().add(new PieChart.Data(row.typeName(), row.roomCount()));
        }
        pieChartRoom.setLegendVisible(true);
        pieChartRoom.setLabelsVisible(false);
        if (safe.isEmpty()) {
            return;
        }
        Platform.runLater(() -> {
            double total = pieChartRoom.getData().stream().mapToDouble(PieChart.Data::getPieValue).sum();
            if (total <= 0) {
                return;
            }
            double cumulativeValue = 0;
            for (PieChart.Data data : pieChartRoom.getData()) {
                final double currentValue = data.getPieValue();
                final String pieSliceStyle = pieColorStyleForType(data.getName());
                final double currentCumulative = cumulativeValue;
                java.util.function.Consumer<Node> setupNode = n -> {
                    n.setStyle(pieSliceStyle);
                    String tooltipText = data.getName() + ": " + (int) data.getPieValue() + " phòng";
                    Tooltip tt = new Tooltip(tooltipText);
                    tt.setStyle("-fx-font-size: 13px; -fx-background-color: #1e293b; -fx-text-fill: white; -fx-padding: 8 12;");
                    tt.setShowDelay(Duration.millis(100));
                    Tooltip.install(n, tt);
                    n.setCursor(javafx.scene.Cursor.HAND);
                    n.setOnMouseEntered(e -> {
                        n.setScaleX(1.05);
                        n.setScaleY(1.05);
                        n.setEffect(new DropShadow(15, Color.web("#3b82f6", 0.5)));
                    });
                    n.setOnMouseExited(e -> {
                        n.setScaleX(1.0);
                        n.setScaleY(1.0);
                        n.setEffect(null);
                        n.setStyle(pieSliceStyle);
                    });
                    Label lbl = new Label(String.format(Locale.ROOT, "%.1f%%", (currentValue / total) * 100));
                    lbl.setMouseTransparent(true);
                    lbl.setStyle("-fx-font-weight: 900; -fx-font-size: 14px; -fx-text-fill: white; "
                            + "-fx-effect: dropshadow(three-pass-box, rgba(0,0,0,0.8), 4, 0, 0, 0);");
                    panePieLabels.getChildren().add(lbl);
                    double midRatio = (currentCumulative + currentValue / 2.0) / total;
                    pieLabelBindings.add(new PieLabelBinding(lbl, midRatio));
                };
                Node node = data.getNode();
                if (node != null) {
                    setupNode.accept(node);
                }
                data.nodeProperty().addListener((obs, old, newNode) -> {
                    if (newNode != null) {
                        setupNode.accept(newNode);
                    }
                });
                cumulativeValue += currentValue;
            }
            schedulePieLabelRelayout();
            Platform.runLater(this::schedulePieLabelRelayout);
        });
    }

    private void positionPiePercentLabels() {
        if (pieChartRoom == null || pieLabelBindings.isEmpty()) {
            return;
        }
        double chartWidth = pieChartRoom.getWidth();
        double chartHeight = pieChartRoom.getHeight();
        if (chartWidth <= 0 || chartHeight <= 0) {
            return;
        }
        double centerX = chartWidth / 2.0;
        double centerY = chartHeight / 2.0 - 18;
        double radius = Math.min(chartWidth, chartHeight) / 4.8;
        double startAngle = pieChartRoom.getStartAngle();
        for (PieLabelBinding binding : pieLabelBindings) {
            Label lbl = binding.label();
            if (lbl == null) {
                continue;
            }
            double middleAngle = startAngle - (binding.midRatio() * 360.0);
            double rad = Math.toRadians(middleAngle);
            double labelW = lbl.prefWidth(-1);
            double labelH = lbl.prefHeight(-1);
            lbl.setLayoutX(centerX + radius * Math.cos(rad) - (labelW / 2.0));
            lbl.setLayoutY(centerY - radius * Math.sin(rad) - (labelH / 2.0));
        }
    }

    private record PieLabelBinding(Label label, double midRatio) {
    }

    private void fillRoomStatusList(DashboardSnapshot s) {
        if (boxRoomStatusList == null) {
            return;
        }
        boxRoomStatusList.getChildren().clear();
        addStatusRow(boxRoomStatusList, "Đang sử dụng", s.occupiedRooms(), "#22c55e");
        addStatusRow(boxRoomStatusList, "Đã đặt trước (giữ chỗ)", s.reservedRooms(), "#2563eb");
        addStatusRow(boxRoomStatusList, "Đang dọn dẹp", s.cleaningRooms(), "#eab308");
        addStatusRow(boxRoomStatusList, "Trống", s.vacantRooms(), "#94a3b8");
        if (s.dirtyRooms() > 0) {
            addStatusRow(boxRoomStatusList, "Dirty (chờ dọn)", s.dirtyRooms(), "#64748b");
        }
        if (s.maintenanceRooms() > 0) {
            addStatusRow(boxRoomStatusList, "Bảo trì", s.maintenanceRooms(), "#f97316");
        }
    }

    private static void addStatusRow(VBox target, String label, int n, String dotColor) {
        HBox row = new HBox(10);
        row.setAlignment(Pos.CENTER_LEFT);
        Circle dot = new Circle(5);
        dot.setFill(Color.web(dotColor));
        Label text = new Label(label + ": " + n + " phòng");
        text.getStyleClass().add("sub-text");
        text.setWrapText(true);
        row.getChildren().addAll(dot, text);
        target.getChildren().add(row);
    }

    private void fillTopServices(DashboardSnapshot s) {
        if (boxTopServices == null) {
            return;
        }
        boxTopServices.getChildren().clear();
        List<DashboardTopServiceRow> rows = s.topServiceLines();
        if (rows == null) {
            rows = Collections.emptyList();
        }
        if (rows.isEmpty()) {
            Label empty = new Label("Chưa có dòng ServiceCharge trong các HĐ gần đây.");
            empty.getStyleClass().add("sub-text");
            empty.setWrapText(true);
            boxTopServices.getChildren().add(empty);
            return;
        }
        VBox table = new VBox(0);
        table.setMaxWidth(Double.MAX_VALUE);
        table.prefWidthProperty().bind(Bindings.max(0, boxTopServices.widthProperty().subtract(14)));
        table.setStyle("-fx-background-color: #ffffff; -fx-border-color: #e2e8f0; -fx-border-width: 1; "
                + "-fx-border-radius: 10; -fx-background-radius: 10;");

        HBox header = new HBox(12);
        header.setAlignment(Pos.CENTER_LEFT);
        header.setPadding(new Insets(10, 14, 10, 14));
        header.setStyle("-fx-background-color: #f1f5f9; "
                + "-fx-background-radius: 9 9 0 0; "
                + "-fx-border-color: transparent transparent #e2e8f0 transparent; -fx-border-width: 0 0 1 0;");
        String headerLbl = "-fx-font-weight: 800; -fx-text-fill: #475569; -fx-font-size: 11px;";
        Label hName = new Label("Tên dịch vụ");
        Label hUnit = new Label("Đơn giá");
        Label hRev = new Label("Doanh thu");
        hName.setStyle(headerLbl);
        hUnit.setStyle(headerLbl);
        hRev.setStyle(headerLbl);
        hName.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(hName, Priority.ALWAYS);
        hUnit.setMinWidth(72);
        hUnit.setPrefWidth(78);
        hUnit.setAlignment(Pos.CENTER_RIGHT);
        hRev.setMinWidth(86);
        hRev.setPrefWidth(96);
        hRev.setAlignment(Pos.CENTER_RIGHT);
        header.getChildren().addAll(hName, hUnit, hRev);
        table.getChildren().add(header);

        int max = Math.min(rows.size(), 5);
        for (int i = 0; i < max; i++) {
            DashboardTopServiceRow r = rows.get(i);
            boolean last = i == max - 1;
            HBox row = new HBox(12);
            row.setAlignment(Pos.CENTER_LEFT);
            row.setPadding(new Insets(9, 14, 9, 14));
            String bg = (i % 2 == 0) ? "#ffffff" : "#f8fafc";
            String bottom = last ? "" : "-fx-border-color: transparent transparent #eef2f6 transparent; -fx-border-width: 0 0 1 0;";
            row.setStyle("-fx-background-color: " + bg + "; " + bottom
                    + (last ? "-fx-background-radius: 0 0 9 9;" : ""));

            Label name = new Label(r.descriptionText() != null ? r.descriptionText() : "—");
            name.setWrapText(true);
            name.setStyle("-fx-text-fill: #334155; -fx-font-size: 13px;");
            name.setMaxWidth(Double.MAX_VALUE);
            HBox.setHgrow(name, Priority.ALWAYS);

            Label unit = new Label(vnd.format(nz(r.unitPrice())) + "đ");
            unit.setMinWidth(72);
            unit.setPrefWidth(78);
            unit.setAlignment(Pos.CENTER_RIGHT);
            unit.setStyle("-fx-font-weight: 600; -fx-text-fill: #0f172a; -fx-font-size: 13px;");

            Label rev = new Label(vnd.format(nz(r.totalAmount())) + "đ");
            rev.setMinWidth(86);
            rev.setPrefWidth(96);
            rev.setAlignment(Pos.CENTER_RIGHT);
            rev.setStyle("-fx-font-weight: 800; -fx-text-fill: #0f172a; -fx-font-size: 13px;");

            row.getChildren().addAll(name, unit, rev);
            table.getChildren().add(row);
        }
        boxTopServices.getChildren().add(table);
    }

    private void fillRoomTypeCards() {
        if (flowRoomTypeCards == null) {
            return;
        }
        flowRoomTypeCards.getChildren().clear();
        List<RoomTypeSummaryDto> rows = bookingService.getRoomTypeSummaries();
        if (rows == null || rows.isEmpty()) {
            Label empty = new Label("Chưa có dữ liệu loại phòng.");
            empty.getStyleClass().add("sub-text");
            flowRoomTypeCards.getChildren().add(empty);
            return;
        }
        for (RoomTypeSummaryDto row : rows) {
            flowRoomTypeCards.getChildren().add(buildRoomTypeCard(row));
        }
        Platform.runLater(() -> {
            syncRoomTypeFlowWrapWidth();
            Platform.runLater(this::syncRoomTypeFlowWrapWidth);
        });
    }

    private void syncRoomTypeFlowWrapWidth() {
        if (flowRoomTypeCards == null) {
            return;
        }
        javafx.scene.Node parent = flowRoomTypeCards.getParent();
        if (parent instanceof Region reg && reg.getWidth() > 80) {
            flowRoomTypeCards.setPrefWrapLength(Math.max(400, reg.getWidth() - 24));
        }
        flowRoomTypeCards.requestLayout();
    }

    private VBox buildRoomTypeCard(RoomTypeSummaryDto r) {
        VBox card = new VBox(10);
        card.getStyleClass().add("room-type-card");
        card.setCursor(Cursor.HAND);
        card.setOnMouseClicked(e -> openRoomTypeDetailsOverlay(r));
        /* ~3 card/hàng với hgap 14: (wrap - 28) / 3 */
        card.setPrefWidth(244);
        card.setMinWidth(232);
        card.setMaxWidth(244);

        Label title = new Label(r.getTypeName() != null ? r.getTypeName() : "Loại phòng");
        title.getStyleClass().add("room-type-name");
        title.setWrapText(true);

        Label occupancy = new Label((r.getVacantCount()) + "/" + r.getTotalRooms() + " trống");
        occupancy.getStyleClass().add("room-type-price");

        Label hourly = new Label("Thuê giờ: " + formatVnd(r.getHourlyPrice()));
        hourly.getStyleClass().add("sub-text");

        Label nightly = new Label("Nghỉ đêm: " + formatVnd(r.getNightlyPrice()));
        nightly.getStyleClass().add("sub-text");

        card.getChildren().addAll(title, occupancy, hourly, nightly);
        return card;
    }

    private void fillTodayMovementLists() {
        if (boxCheckIns != null) {
            boxCheckIns.getChildren().clear();
        }
        if (boxCheckOuts != null) {
            boxCheckOuts.getChildren().clear();
        }
        List<PendingDepositRowDto> rows = bookingService.getPendingDepositRows();
        if (rows == null) {
            rows = Collections.emptyList();
        }
        LocalDate today = LocalDate.now();
        List<PendingDepositRowDto> checkIns = rows.stream()
                .filter(r -> sameDate(r.getExpectedCheckIn(), today))
                .sorted(Comparator.comparing(PendingDepositRowDto::getExpectedCheckIn,
                        Comparator.nullsLast(Comparator.naturalOrder())))
                .toList();
        List<PendingDepositRowDto> checkOuts = rows.stream()
                .filter(r -> sameDate(r.getExpectedCheckOut(), today))
                .sorted(Comparator.comparing(PendingDepositRowDto::getExpectedCheckOut,
                        Comparator.nullsLast(Comparator.naturalOrder())))
                .toList();

        if (lblCheckInCount != null) {
            lblCheckInCount.setText(String.valueOf(checkIns.size()));
        }
        if (boxCheckIns != null) {
            if (checkIns.isEmpty()) {
                Label empty = new Label("Không có check-in hôm nay.");
                empty.getStyleClass().add("sub-text");
                boxCheckIns.getChildren().add(empty);
            } else {
                for (PendingDepositRowDto row : checkIns) {
                    boxCheckIns.getChildren().add(buildMovementRow(row, true));
                }
            }
        }
        if (boxCheckOuts != null) {
            if (checkOuts.isEmpty()) {
                Label empty = new Label("Không có check-out hôm nay.");
                empty.getStyleClass().add("sub-text");
                boxCheckOuts.getChildren().add(empty);
            } else {
                for (PendingDepositRowDto row : checkOuts) {
                    boxCheckOuts.getChildren().add(buildMovementRow(row, false));
                }
            }
        }
    }

    private HBox buildMovementRow(PendingDepositRowDto row, boolean checkin) {
        HBox line = new HBox(10);
        line.setAlignment(Pos.CENTER_LEFT);
        line.setPadding(new Insets(5, 0, 5, 0));

        Label typeChip = new Label(mapBookingTypeVi(row.getBookingType()));
        typeChip.setStyle("-fx-font-size: 11px; -fx-font-weight: 700; -fx-text-fill: #0f172a; "
                + "-fx-background-color: #e2e8f0; -fx-background-radius: 999; -fx-padding: 3 8;");

        String room = row.getRoomName() != null && !row.getRoomName().isBlank()
                ? row.getRoomName()
                : row.getRoomId();
        String detail = row.getReservationDetailId() + " — " + room;
        Label detailLabel = new Label(detail);
        detailLabel.getStyleClass().add("sub-text");
        detailLabel.setWrapText(true);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        LocalDateTime timeValue = checkin ? row.getExpectedCheckIn() : row.getExpectedCheckOut();
        Label time = new Label(formatTimeOrStatus(timeValue, checkin));
        time.setStyle("-fx-font-weight: 800; -fx-text-fill: #0f172a;");

        line.getChildren().addAll(typeChip, detailLabel, spacer, time);
        return line;
    }

    private static boolean sameDate(LocalDateTime dt, LocalDate date) {
        return dt != null && dt.toLocalDate().isEqual(date);
    }

    private static String mapBookingTypeVi(String bookingType) {
        if ("WalkIn".equalsIgnoreCase(bookingType)) {
            return "Khách vãng lai";
        }
        return "Khách đặt trước";
    }

    private static String formatTimeOrStatus(LocalDateTime dt, boolean checkin) {
        if (dt == null) {
            return "Chưa tới";
        }
        LocalDate today = LocalDate.now();
        if (dt.toLocalDate().isAfter(today)) {
            return "Chưa tới";
        }
        if (!dt.toLocalDate().isEqual(today)) {
            return DTF_HM.format(dt);
        }
        LocalTime current = LocalTime.now();
        if (dt.toLocalTime().isAfter(current)) {
            return "Chưa tới";
        }
        return DTF_HM.format(dt);
    }

    private String formatVnd(BigDecimal amount) {
        return vnd.format(nz(amount)) + "đ";
    }

}

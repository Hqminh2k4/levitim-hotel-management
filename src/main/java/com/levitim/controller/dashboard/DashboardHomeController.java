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
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.effect.DropShadow;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.HBox;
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
    private ScrollPane scrollRoomTypeCards;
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
        if (scrollRoomTypeCards != null) {
            scrollRoomTypeCards.viewportBoundsProperty().addListener((obs, oldBounds, newBounds) -> syncRoomTypeFlowWrapWidth());
        }
        Platform.runLater(this::reloadSafely);
    }

    public void refresh() {
        reloadSafely();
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
        String name = displayRoomTypeName(type.getTypeName());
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
        }
    }

    private void bindRevenueKpi(DashboardSnapshot s) {
        BigDecimal cur = nz(s.revenueYearTotal());
        BigDecimal prev = nz(s.revenuePrevYearTotal());
        if (lblKpiRevenue != null) {
            lblKpiRevenue.setText(vnd.format(cur) + "đ");
            fitKpiValue(lblKpiRevenue);
        }
        applyPctBadge(lblBadgeRevenue, cur, prev);
    }

    private void bindBookingsKpi(DashboardSnapshot s) {
        long inYear = s.reservationDetailsBookedInChartYear();
        long inPrevYear = s.reservationDetailsBookedInChartPrevYear();
        if (lblKpiBookings != null) {
            lblKpiBookings.setText(String.valueOf(inYear));
            fitKpiValue(lblKpiBookings);
        }
        applyPctBadgeLong(lblBadgeBookings, inYear, inPrevYear);
    }

    private void bindOccupancyKpi(DashboardSnapshot s) {
        if (lblKpiOccupancy != null) {
            lblKpiOccupancy.setText("%.1f %%".formatted(s.occupancyPercent()));
            fitKpiValue(lblKpiOccupancy);
        }
        applyRatePointBadge(lblBadgeOccupancy, s.occupancyPercent(), s.occupancyPrevYearPercent());
    }

    private void bindFbKpi(DashboardSnapshot s) {
        BigDecimal cur = nz(s.serviceChargeYearTotal());
        BigDecimal prev = nz(s.serviceChargePrevYearTotal());
        if (lblKpiFb != null) {
            lblKpiFb.setText(vnd.format(cur) + "đ");
            fitKpiValue(lblKpiFb);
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

    private void applyRatePointBadge(Label lbl, double cur, double prev) {
        if (lbl == null) {
            return;
        }
        if (prev <= 0.0) {
            styleBadgeNeutral(lbl, "-");
            return;
        }
        double diff = Math.round((cur - prev) * 10.0) / 10.0;
        String sign = diff >= 0 ? "+" : "";
        String cls = diff >= 0 ? "badge-green" : "badge-red";
        styleBadge(lbl, cls, sign + String.format(Locale.ROOT, "%.1f", diff) + "%");
    }

    private static void styleBadgeNeutral(Label lbl, String text) {
        styleBadge(lbl, "badge-gray", text);
    }

    private static void styleBadge(Label lbl, String styleClass, String text) {
        lbl.getStyleClass().removeIf(c -> c.startsWith("badge-"));
        lbl.getStyleClass().add(styleClass);
        lbl.setText(text);
    }

    private static void fitKpiValue(Label lbl) {
        String text = lbl.getText() == null ? "" : lbl.getText();
        int len = text.length();
        int size = len > 18 ? 14 : (len > 14 ? 16 : 20);
        lbl.setStyle("-fx-font-size: " + size + "px;");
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
        if (pieChartRoom == null) {
            return;
        }
        pieChartRoom.setAnimated(false);
        pieChartRoom.getData().clear();
        List<RoomTypeShare> safe = shares != null ? new ArrayList<>(shares) : new ArrayList<>();
        safe.sort(Comparator.comparing(RoomTypeShare::typeName, String.CASE_INSENSITIVE_ORDER));
        for (RoomTypeShare row : safe) {
            double pct = Math.max(0.0, row.percentOfActiveRooms());
            if (pct <= 0.0) {
                continue;
            }
            pieChartRoom.getData().add(new PieChart.Data(row.typeName() + " " + String.format(Locale.ROOT, "%.1f%%", pct), pct));
        }
        pieChartRoom.setLegendVisible(true);
        pieChartRoom.setLabelsVisible(true);
        if (pieChartRoom.getData().isEmpty()) {
            return;
        }
        Platform.runLater(() -> {
            for (PieChart.Data data : pieChartRoom.getData()) {
                final String pieSliceStyle = pieColorStyleForType(data.getName());
                java.util.function.Consumer<Node> setupNode = n -> {
                    n.setStyle(pieSliceStyle);
                    String tooltipText = data.getName() + "\nCông thức: số phòng đã thanh toán của loại này / tổng phòng đã thanh toán";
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
            }
        });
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
        VBox list = new VBox(8);
        list.setMaxWidth(Double.MAX_VALUE);
        list.prefWidthProperty().bind(Bindings.max(0, boxTopServices.widthProperty().subtract(2)));
        list.setStyle("-fx-background-color: #ffffff; -fx-background-radius: 12; -fx-border-color: #e2e8f0; -fx-border-radius: 12; -fx-padding: 10;");
        int max = Math.min(rows.size(), 5);
        BigDecimal top = rows.stream().limit(max)
                .map(DashboardTopServiceRow::totalAmount)
                .map(DashboardHomeController::nz)
                .max(BigDecimal::compareTo)
                .orElse(BigDecimal.ONE);
        for (int i = 0; i < max; i++) {
            DashboardTopServiceRow r = rows.get(i);
            VBox row = new VBox(6);
            row.setPadding(new Insets(10, 12, 10, 12));
            row.setStyle("-fx-background-color: #f8fafc; -fx-background-radius: 10; -fx-border-color: #e2e8f0; -fx-border-radius: 10;");
            HBox topLine = new HBox(8);
            topLine.setAlignment(Pos.CENTER_LEFT);
            Label name = new Label(r.descriptionText() != null ? r.descriptionText() : "—");
            name.setWrapText(true);
            name.setStyle("-fx-text-fill: #334155; -fx-font-size: 12px; -fx-font-weight: 800;");
            name.setMaxWidth(Double.MAX_VALUE);
            HBox.setHgrow(name, Priority.ALWAYS);
            Label rev = new Label(vnd.format(nz(r.totalAmount())) + "đ");
            rev.setAlignment(Pos.CENTER_RIGHT);
            rev.setStyle("-fx-font-weight: 900; -fx-text-fill: #0f172a; -fx-font-size: 12px;");
            topLine.getChildren().addAll(name, rev);
            StackPane barTrack = new StackPane();
            barTrack.setMinHeight(7);
            barTrack.setMaxHeight(7);
            barTrack.setStyle("-fx-background-color: #e2e8f0; -fx-background-radius: 999;");
            Region bar = new Region();
            bar.setStyle("-fx-background-color: #4f46e5; -fx-background-radius: 999;");
            bar.maxWidthProperty().bind(barTrack.widthProperty().multiply(top.compareTo(BigDecimal.ZERO) <= 0
                    ? 0.0
                    : nz(r.totalAmount()).divide(top, 4, RoundingMode.HALF_UP).doubleValue()));
            bar.setMinHeight(7);
            StackPane.setAlignment(bar, Pos.CENTER_LEFT);
            barTrack.getChildren().add(bar);
            row.getChildren().addAll(topLine, barTrack);
            list.getChildren().add(row);
        }
        boxTopServices.getChildren().add(list);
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
        double viewportWidth = scrollRoomTypeCards != null
                ? scrollRoomTypeCards.getViewportBounds().getWidth()
                : 0;
        javafx.scene.Node parent = flowRoomTypeCards.getParent();
        if (viewportWidth <= 80 && parent instanceof Region reg) {
            viewportWidth = reg.getWidth();
        }
        if (viewportWidth > 80) {
            double wrap = Math.max(520, viewportWidth - 24);
            flowRoomTypeCards.setPrefWrapLength(wrap);
            int columns = wrap >= 820 ? 3 : 2;
            double cardWidth = Math.max(244, (wrap - (columns - 1) * 16) / columns);
            for (Node node : flowRoomTypeCards.getChildren()) {
                if (node instanceof Region card) {
                    card.setPrefWidth(cardWidth);
                    card.setMinWidth(244);
                    card.setMaxWidth(cardWidth);
                }
            }
        }
        flowRoomTypeCards.requestLayout();
    }

    private VBox buildRoomTypeCard(RoomTypeSummaryDto r) {
        VBox card = new VBox(10);
        card.getStyleClass().add("room-type-card");
        card.setCursor(Cursor.HAND);
        card.setOnMouseClicked(e -> openRoomTypeDetailsOverlay(r));
        card.setPrefWidth(244);
        card.setMinWidth(244);
        card.setMaxWidth(344);

        Label title = new Label(displayRoomTypeName(r.getTypeName()));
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

    private static String displayRoomTypeName(String raw) {
        String name = raw != null && !raw.isBlank() ? raw.trim() : "Loại phòng";
        return name.replaceAll("(?i)\\s*\\([^)]*king[^)]*\\)", "").trim();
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
                Label empty = new Label("Không có lượt nhận phòng hôm nay.");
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
                Label empty = new Label("Không có lượt trả phòng hôm nay.");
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

package com.levitim.gui.tongquan;

import com.levitim.config.AppDependencies;
import com.levitim.dao.TongQuanDao;
import com.levitim.dao.ChiTietCaLamDao;
import com.levitim.dto.tongquan.DichVuThongKeDto;
import com.levitim.dto.tongquan.KhachNhanPhongDto;
import com.levitim.entity.TaiKhoan;
import com.levitim.entity.ChiTietCaLam;
import com.levitim.gui.manhinhchinh.ManHinhChinhController;
import com.levitim.service.CaLamService;
import com.levitim.service.XacThucService;
import com.levitim.utils.SessionManager;
import com.levitim.utils.AlertUtils;

import java.text.DecimalFormat;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import javafx.scene.control.TextInputDialog;
import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.util.Duration;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public class TongQuanController {

    // ============ KPI LABELS ============
    @FXML private Label lblTotalRevenue;
    @FXML private Label lblRevenueChange;   // Badge % thay đổi (+12.5%)
    @FXML private Label lblChangePeriod;    // "So với tháng trước"
    @FXML private Label lblRoomsBooked;
    @FXML private Label lblOccupancyRate;
    @FXML private Label lblFbRevenue;
    @FXML private Label lblCheckinCount;  // Số check-in hôm nay (dynamic)

    // ============ CHARTS ============
    @FXML private BarChart<String, Number> barChartRevenue;
    @FXML private PieChart pieChartRoom;

    // ============ DATA LISTS ============
    @FXML private VBox vboxRoomStatus;
    @FXML private VBox vboxCheckinToday;
    @FXML private VBox vboxTopProducts;
    @FXML private Pane panePieLabels;

    // ============ VISIBILITY GROUPS ============
    @FXML private VBox cardTotalRevenue;
    @FXML private VBox chartRevenueContainer;

    // ============ CA LÀM (LỄ TÂN) ============
    @FXML private VBox cardShiftStatus;
    @FXML private Label lblShiftIndicator;
    @FXML private Button btnOpenShift;
    @FXML private Button btnCloseShift;
    @FXML private VBox teamScheduleContainer;
    @FXML private VBox vboxTeamSchedule;

    // ============ BỘ LỌC NĂM ============
    @FXML private HBox hboxYearFilter;
    @FXML private Button btnYear2026;
    @FXML private Button btnYear2025;
    @FXML private TextField txtSearchYear;

    // ============ DAO & FORMATTERS ============
    private TongQuanDao dashboardDAO;
    private ChiTietCaLamDao chiTietCaLamDao;
    private CaLamService caLamService;
    private final DecimalFormat currencyFormat = new DecimalFormat("#,###đ");
    private final DecimalFormat percentFormat  = new DecimalFormat("#.##'%'");

    // =====================================================
    // KHỞI TẠO
    // =====================================================
    public void initialize() {
        dashboardDAO     = AppDependencies.tongQuanDao();
        chiTietCaLamDao  = AppDependencies.chiTietCaLamDao();
        caLamService     = new CaLamService();

        TaiKhoan currentUser = com.levitim.utils.SessionManager.getInstance().getCurrentUser();

        if (currentUser != null && "LeTan".equalsIgnoreCase(currentUser.getVaiTro())) {
            // Ẩn khu vực Quản lý
            setNodeVisible(cardTotalRevenue,      false);
            setNodeVisible(chartRevenueContainer, false);
            if (lblFbRevenue != null && lblFbRevenue.getParent() instanceof VBox)
                setNodeVisible((VBox) lblFbRevenue.getParent(), false);

            // Hiện khu vực Lễ tân
            setNodeVisible(cardShiftStatus,      true);
            setNodeVisible(teamScheduleContainer, true);

            loadCurrentShiftStatus(currentUser.getMaNhanVien());
            loadTeamSchedule();
        }

        // Load toàn bộ dữ liệu trên luồng nền tránh đơ UI
        Platform.runLater(() -> {
            loadKPIData();
            loadBarChart();
            loadPieChart();
            loadRoomStatus();
            loadCheckinToday();
            loadTopProducts();
        });
    }

    private void setNodeVisible(javafx.scene.layout.Region node, boolean visible) {
        if (node == null) return;
        node.setVisible(visible);
        node.setManaged(visible);
    }

    // =====================================================
    // KPI
    // =====================================================
    private void loadKPIData() {
        LocalDate now = LocalDate.now();
        int currentMonth = now.getMonthValue();
        int currentYear  = now.getYear();

        double thisMonth  = dashboardDAO.getTotalRevenueCurrentMonth();
        double lastYearSameMonth = dashboardDAO.getTotalRevenueByMonthYear(currentMonth, currentYear - 1);

        lblTotalRevenue.setText(currencyFormat.format(thisMonth));

        // Tính % tăng trưởng YoY (So với cùng kỳ năm ngoái)
        if (lblRevenueChange != null) {
            if (lastYearSameMonth > 0) {
                double changePercent = ((thisMonth - lastYearSameMonth) / lastYearSameMonth) * 100;
                String sign   = changePercent >= 0 ? "+" : "";
                String label  = sign + String.format("%.1f", changePercent) + "%";
                String color  = changePercent >= 0 ? "#10b981" : "#ef4444";
                String bgColor = changePercent >= 0 ? "#d1fae5" : "#fee2e2";
                lblRevenueChange.setText(label);
                lblRevenueChange.setStyle(
                    "-fx-background-color: " + bgColor + ";" +
                    "-fx-text-fill: " + color + ";" +
                    "-fx-padding: 2 8; -fx-background-radius: 12px; -fx-font-size: 11px; -fx-font-weight: bold;"
                );
            } else {
                lblRevenueChange.setText("Chưa có dữ liệu");
                lblRevenueChange.setStyle("-fx-text-fill: #94a3b8; -fx-font-size: 11px;");
            }
        }

        if (lblChangePeriod != null) {
            lblChangePeriod.setText("So với cùng kỳ năm " + (currentYear - 1));
        }

        int bookings     = dashboardDAO.getTotalBookings();
        double occupancy = dashboardDAO.getOccupancyRate();
        double fbRev     = dashboardDAO.getFbRevenue();

        lblRoomsBooked.setText(String.valueOf(bookings));
        lblOccupancyRate.setText(percentFormat.format(occupancy));
        lblFbRevenue.setText(currencyFormat.format(fbRev));
    }

    // =====================================================
    // BIỂU ĐỒ CỘT
    // =====================================================
    private void loadBarChart() {
        barChartRevenue.setAnimated(false);

        Map<String, Double> revData = dashboardDAO.getRevenueByMonth(12);
        XYChart.Series<String, Number> series = new XYChart.Series<>();
        series.setName("Doanh Thu");

        for (Map.Entry<String, Double> entry : revData.entrySet()) {
            series.getData().add(new XYChart.Data<>(entry.getKey(), entry.getValue() / 1_000_000));
        }

        barChartRevenue.getData().add(series);
        barChartRevenue.setLegendVisible(true);

        // Gắn Tooltip sau khi JavaFX vẽ xong các node
        Platform.runLater(() -> applyBarChartTooltips(series));
    }

    private void updateBarChartByYear(int year) {
        Map<String, Double> data = dashboardDAO.getRevenueByYear(year);
        barChartRevenue.getData().clear();
        XYChart.Series<String, Number> series = new XYChart.Series<>();
        series.setName("Doanh Thu");

        for (Map.Entry<String, Double> entry : data.entrySet()) {
            series.getData().add(new XYChart.Data<>(entry.getKey(), entry.getValue() / 1_000_000));
        }
        barChartRevenue.getData().add(series);

        // Gắn lại Tooltip sau khi chart render xong
        Platform.runLater(() -> applyBarChartTooltips(series));
    }

    /**
     * Gắn Tooltip + hiệu ứng hover cho từng cột BarChart.
     * Dùng nodeProperty Listener để đảm bảo gắn được ngay cả khi node chưa render.
     */
    private void applyBarChartTooltips(XYChart.Series<String, Number> series) {
        DecimalFormat millionFmt = new DecimalFormat("#,##0.00");
        for (XYChart.Data<String, Number> item : series.getData()) {
            java.util.function.Consumer<Node> attach = node -> {
                double trieuVND = item.getYValue().doubleValue();
                String ttText = "Tháng: " + item.getXValue() +
                                "\nDoanh thu: " + millionFmt.format(trieuVND) + " triệu VND";
                Tooltip tt = new Tooltip(ttText);
                tt.setStyle("-fx-font-size: 13px; -fx-background-color: #1e293b; " +
                            "-fx-text-fill: white; -fx-padding: 8 14; -fx-background-radius: 6px;");
                tt.setShowDelay(Duration.millis(50));
                tt.setHideDelay(Duration.millis(50));
                Tooltip.install(node, tt);

                node.setOnMouseEntered(e -> node.setStyle("-fx-bar-fill: #2563eb; -fx-cursor: hand;"));
                node.setOnMouseExited( e -> node.setStyle("-fx-bar-fill: #3b82f6;"));
            };

            Node n = item.getNode();
            if (n != null) {
                attach.accept(n);
            } else {
                item.nodeProperty().addListener((obs, o, newNode) -> {
                    if (newNode != null) attach.accept(newNode);
                });
            }
        }
    }

    // =====================================================
    // BIỂU ĐỒ TRÒN
    // =====================================================
    private void loadPieChart() {
        pieChartRoom.getData().clear();
        panePieLabels.getChildren().clear();
        
        Map<String, Integer> capacity = dashboardDAO.getRoomTypeCapacity();
        int totalRooms = capacity.values().stream().mapToInt(Integer::intValue).sum();

        for (Map.Entry<String, Integer> entry : capacity.entrySet()) {
            pieChartRoom.getData().add(new PieChart.Data(entry.getKey(), entry.getValue()));
        }

        pieChartRoom.setLegendVisible(true);
        pieChartRoom.setLabelsVisible(false);

        // Wait for chart nodes to be created
        Platform.runLater(() -> {
            double total = pieChartRoom.getData().stream().mapToDouble(PieChart.Data::getPieValue).sum();
            double cumulativeValue = 0;

            for (PieChart.Data data : pieChartRoom.getData()) {
                final double currentCumulative = cumulativeValue;
                final double currentValue = data.getPieValue();
                
                // Helper to attach listeners once node is ready
                java.util.function.Consumer<Node> setupNode = n -> {
                    // 1. Tooltip & Hover (Show room count here)
                    String tooltipText = data.getName() + ": " + (int)data.getPieValue() + " phòng";
                    Tooltip tt = new Tooltip(tooltipText);
                    tt.setStyle("-fx-font-size: 13px; -fx-background-color: #1e293b; -fx-text-fill: white; -fx-padding: 8 12;");
                    tt.setShowDelay(Duration.millis(100)); 
                    Tooltip.install(n, tt);

                    n.setCursor(javafx.scene.Cursor.HAND);
                    n.setOnMouseEntered(e -> { 
                        n.setScaleX(1.05); n.setScaleY(1.05); 
                        n.setEffect(new javafx.scene.effect.DropShadow(15, Color.web("#3b82f6", 0.5)));
                    });
                    n.setOnMouseExited( e -> { 
                        n.setScaleX(1.0); n.setScaleY(1.0);
                        n.setEffect(null);
                    });

                    // 2. Percentage Label
                    Label lbl = new Label(String.format("%.1f%%", (currentValue / total) * 100));
                    lbl.setMouseTransparent(true); // CRITICAL: Stop labels from blocking hover
                    lbl.setStyle("-fx-font-weight: 900; -fx-font-size: 14px; -fx-text-fill: white; " +
                                 "-fx-effect: dropshadow(three-pass-box, rgba(0,0,0,0.8), 4, 0, 0, 0);");
                    panePieLabels.getChildren().add(lbl);

                    // 3. Position listener
                    javafx.beans.value.ChangeListener<Number> positioner = (obs, oldVal, newVal) -> {
                        double chartWidth  = pieChartRoom.getWidth();
                        double chartHeight = pieChartRoom.getHeight();
                        double centerX = chartWidth / 2;
                        double centerY = chartHeight / 2 - 20; // Slight offset for legend
                        double radius  = Math.min(chartWidth, chartHeight) / 3.5;

                        // JavaFX PieChart: 0 is 3 o'clock, clockwise.
                        // But startAngle is 90 (top). So angle = 90 - (cumulative + half_current) * 360 / total
                        double startAngle = pieChartRoom.getStartAngle();
                        double middleAngle = startAngle - ((currentCumulative + currentValue / 2) / total) * 360;
                        double rad = Math.toRadians(middleAngle);

                        lbl.setLayoutX(centerX + radius * Math.cos(rad) - 20);
                        lbl.setLayoutY(centerY - radius * Math.sin(rad) - 10);
                    };

                    pieChartRoom.widthProperty().addListener(positioner);
                    pieChartRoom.heightProperty().addListener(positioner);
                    // Initial position
                    Platform.runLater(() -> positioner.changed(null, null, null));
                };

                Node node = data.getNode();
                if (node != null) setupNode.accept(node);
                data.nodeProperty().addListener((obs, old, newNode) -> { if (newNode != null) setupNode.accept(newNode); });

                cumulativeValue += currentValue;
            }
        });
    }

    // =====================================================
    // TRẠNG THÁI PHÒNG
    // =====================================================
    private void loadRoomStatus() {
        vboxRoomStatus.getChildren().clear();
        Map<String, Integer> statusCounts = dashboardDAO.getRoomStatusCounts();
        
        // Define all possible statuses to ensure they all show up even if count is 0
        String[] allStatuses = {"PhongTrong", "PhongDaDat", "PhongDangSuDung", "PhongDangDon", "PhongBaoTri"};
        
        for (String dbStatus : allStatuses) {
            int count = statusCounts.getOrDefault(dbStatus, 0);

            String color  = "#94a3b8";
            String viName = dbStatus;
            switch (dbStatus) {
                case "PhongDangSuDung": color = "#10b981"; viName = "Đang sử dụng";   break; // Green
                case "PhongDaDat":      color = "#3b82f6"; viName = "Đã đặt trước";   break; // Blue
                case "PhongDangDon":    color = "#f59e0b"; viName = "Đang dọn dẹp";   break; // Amber
                case "PhongTrong":      color = "#64748b"; viName = "Phòng trống";    break; // Slate
                case "PhongBaoTri":     color = "#ef4444"; viName = "Bảo trì";        break; // Red
            }

            HBox row = new HBox(10);
            row.setAlignment(Pos.CENTER_LEFT);
            row.setStyle("-fx-padding: 4 0;");

            Circle dot    = new Circle(4, Color.web(color));
            Label lblName = new Label(viName);
            lblName.setStyle("-fx-text-fill: #475569; -fx-font-size: 14px;");

            Region spacer = new Region();
            HBox.setHgrow(spacer, Priority.ALWAYS);

            Label lblCount = new Label(count + " phòng");
            lblCount.setStyle("-fx-font-weight: bold; -fx-text-fill: #1e293b; -fx-font-size: 14px;");

            row.getChildren().addAll(dot, lblName, spacer, lblCount);
            vboxRoomStatus.getChildren().add(row);
        }
    }

    // =====================================================
    // CHECK-IN HÔM NAY
    // =====================================================
    private void loadCheckinToday() {
        int count = dashboardDAO.getTodayCheckInCount();
        if (lblCheckinCount != null) lblCheckinCount.setText(String.valueOf(count));

        List<KhachNhanPhongDto> checkIns = dashboardDAO.getTodayCheckIns();
        if (checkIns.isEmpty()) {
            Label empty = new Label(count > 0 ? "(Đang hiển thị tối đa 5 trong " + count + " khách)" : "Chưa có khách check-in hôm nay");
            empty.setStyle("-fx-text-fill: #94a3b8; -fx-font-size: 12px; -fx-font-style: italic;");
            vboxCheckinToday.getChildren().add(empty);
            return;
        }

        for (KhachNhanPhongDto dto : checkIns) {
            HBox row = new HBox(15);
            row.setAlignment(Pos.CENTER_LEFT);
            row.setStyle("-fx-background-color: white; -fx-padding: 10; " +
                         "-fx-border-color: #f1f5f9; -fx-border-width: 0 0 1 0;");

            javafx.scene.layout.StackPane avatar = new javafx.scene.layout.StackPane();
            Circle c = new Circle(18, Color.web("#e0e7ff"));
            Label  i = new Label(dto.customerName.substring(0, 1).toUpperCase());
            i.setStyle("-fx-text-fill: #4f46e5; -fx-font-weight: bold;");
            avatar.getChildren().addAll(c, i);

            VBox info = new VBox(2);
            Label lblName = new Label(dto.customerName);
            lblName.setStyle("-fx-font-weight: 600; -fx-text-fill: #1e293b;");
            Label lblRoom = new Label(dto.roomType);
            lblRoom.setStyle("-fx-font-size: 11px; -fx-text-fill: #64748b;");
            info.getChildren().addAll(lblName, lblRoom);

            Region spacer = new Region();
            HBox.setHgrow(spacer, Priority.ALWAYS);

            Label lblTime = new Label(dto.checkInTime);
            lblTime.setStyle("-fx-font-weight: bold; -fx-text-fill: #3b82f6;");

            row.getChildren().addAll(avatar, info, spacer, lblTime);
            vboxCheckinToday.getChildren().add(row);
        }
    }

    // =====================================================
    // TOP SẢN PHẨM
    // =====================================================
    private void loadTopProducts() {
        for (DichVuThongKeDto p : dashboardDAO.getTopProducts()) {
            HBox row = new HBox(15);
            row.setAlignment(Pos.CENTER_LEFT);
            row.setStyle("-fx-padding: 8 0;");

            javafx.scene.layout.StackPane imgBox = new javafx.scene.layout.StackPane();
            imgBox.setStyle("-fx-background-color: #f1f5f9; -fx-background-radius: 5;");
            imgBox.setPrefSize(35, 35);
            Label sub = new Label("F&B");
            sub.setStyle("-fx-font-size: 10px; -fx-text-fill: #94a3b8;");
            imgBox.getChildren().add(sub);

            Label lblName = new Label(p.productName);
            lblName.setStyle("-fx-text-fill: #334155;");

            Region spacer = new Region();
            HBox.setHgrow(spacer, Priority.ALWAYS);

            Label lblPrice = new Label(currencyFormat.format(p.price));
            lblPrice.setStyle("-fx-text-fill: #94a3b8;");

            row.getChildren().addAll(imgBox, lblName, spacer, lblPrice);
            vboxTopProducts.getChildren().add(row);
        }
    }

    // =====================================================
    // CA LÀM (LỄ TÂN)
    // =====================================================
    private void loadCurrentShiftStatus(String maNhanVien) {
        ChiTietCaLam shift = chiTietCaLamDao.findCurrentShift(maNhanVien);
        if (shift == null) {
            lblShiftIndicator.setText("KHÔNG CÓ CA LÀM");
            btnOpenShift.setDisable(true);
            btnCloseShift.setDisable(true);
            return;
        }

        if (shift.getThoiGianMoCaThucTe() == null) {
            lblShiftIndicator.setText("CHƯA MỞ CA");
            lblShiftIndicator.setStyle("-fx-background-color: #ffe4e6; -fx-text-fill: #e11d48; " +
                "-fx-padding: 3 8; -fx-background-radius: 20px; -fx-font-size: 11px; -fx-font-weight: bold;");
            btnOpenShift.setDisable(false);
            btnCloseShift.setDisable(true);
        } else if (shift.getThoiGianKetCaThucTe() == null) {
            lblShiftIndicator.setText("ĐANG TRONG CA");
            lblShiftIndicator.setStyle("-fx-background-color: #d1fae5; -fx-text-fill: #059669; " +
                "-fx-padding: 3 8; -fx-background-radius: 20px; -fx-font-size: 11px; -fx-font-weight: bold;");
            btnOpenShift.setDisable(true);
            btnCloseShift.setDisable(false);
        } else {
            lblShiftIndicator.setText("ĐÃ KẾT CA");
            lblShiftIndicator.setStyle("-fx-background-color: #e2e8f0; -fx-text-fill: #64748b; " +
                "-fx-padding: 3 8; -fx-background-radius: 20px; -fx-font-size: 11px; -fx-font-weight: bold;");
            btnOpenShift.setDisable(true);
            btnCloseShift.setDisable(true);
        }
    }

    private void loadTeamSchedule() {
        if (vboxTeamSchedule == null) return;
        vboxTeamSchedule.getChildren().clear();
        String[] times  = {"06:00 - 14:00", "14:00 - 22:00", "22:00 - 06:00"};
        String[] staffs = {"Nguyễn Văn An (Quản lý)", "Lê Quốc Cường (Lễ tân)", "Phạm Mỹ Duyên (Lễ tân)"};

        for (int i = 0; i < 3; i++) {
            HBox row = new HBox(15);
            row.setAlignment(Pos.CENTER_LEFT);
            row.setStyle("-fx-background-color: white; -fx-padding: 10; " +
                         "-fx-border-color: #f1f5f9; -fx-border-width: 0 0 1 0;");

            Label lblStaff = new Label(staffs[i]);
            lblStaff.setStyle("-fx-font-weight: 600; -fx-text-fill: #1e293b;");
            Region spacer = new Region();
            HBox.setHgrow(spacer, Priority.ALWAYS);
            Label lblTime = new Label(times[i]);
            lblTime.setStyle("-fx-font-weight: bold; -fx-text-fill: #3b82f6;");

            row.getChildren().addAll(lblStaff, spacer, lblTime);
            vboxTeamSchedule.getChildren().add(row);
        }
    }

    // =====================================================
    // BỘ LỌC NĂM
    // =====================================================
    @FXML
    public void handleYearFilter(ActionEvent event) {
        Button clicked = (Button) event.getSource();
        int year = Integer.parseInt(clicked.getText());

        // Reset UI
        txtSearchYear.clear();
        txtSearchYear.setStyle(null);
        for (Node n : hboxYearFilter.getChildren()) {
            if (n instanceof Button) {
                n.getStyleClass().removeAll("active-chip", "badge-blue");
                n.getStyleClass().addAll("chip", "badge-gray");
            }
        }
        clicked.getStyleClass().removeAll("chip", "badge-gray");
        clicked.getStyleClass().addAll("active-chip", "badge-blue");

        updateBarChartByYear(year);
    }

    @FXML
    public void handleSearchYear(ActionEvent event) {
        String input = txtSearchYear.getText().trim();
        if (!input.matches("\\d{4}")) {
            AlertUtils.showError("Lỗi", "Vui lòng nhập năm hợp lệ (ví dụ: 2023)");
            return;
        }
        int year = Integer.parseInt(input);
        if (year > LocalDate.now().getYear()) {
            AlertUtils.showError("Cảnh báo", "Không thể xem dữ liệu năm tương lai.");
            return;
        }

        // Bỏ highlight các nút cố định
        for (Node n : hboxYearFilter.getChildren()) {
            if (n instanceof Button) {
                n.getStyleClass().removeAll("active-chip", "badge-blue");
                n.getStyleClass().addAll("chip", "badge-gray");
            }
        }
        txtSearchYear.setStyle("-fx-border-color: #3b82f6; -fx-border-width: 2px; -fx-border-radius: 6px;");
        updateBarChartByYear(year);
    }

    @FXML
    public void handleViewReport(ActionEvent event) {
        if (ManHinhChinhController.getInstance() != null) {
            ManHinhChinhController.getInstance().loadContent("/fxml/khach_hang.fxml");
        }
    }

    // =====================================================
    // CA LÀM: MỞ CA - KẾT CA - BÀN GIAO CA
    // =====================================================
    @FXML
    public void handleOpenShift(ActionEvent event) {
        TaiKhoan u = SessionManager.getInstance().getCurrentUser();
        ChiTietCaLam shift = chiTietCaLamDao.findCurrentShift(u.getMaNhanVien());
        if (shift == null) {
            AlertUtils.showError("Lỗi", "Không tìm thấy ca làm trong ngày hôm nay.");
            return;
        }

        double previousBalance = caLamService.getCarryOverBalance();

        if ("QuanLy".equalsIgnoreCase(u.getVaiTro())) {
            // QUẢN LÝ: Được phép nhập/sửa số tiền đầu ca
            TextInputDialog dialog = new TextInputDialog(String.format("%.0f", previousBalance));
            dialog.setTitle("Mở ca (Quản lý)");
            dialog.setHeaderText("💰 Xác nhận mở ca làm việc\nTiền ca trước bàn giao: " + currencyFormat.format(previousBalance));
            dialog.setContentText("Số tiền quỹ đầu ca thực tế (đ):");
            dialog.showAndWait().ifPresent(input -> {
                try {
                    double soTienDauCa = Double.parseDouble(input.replace(",", "").replace(".", ""));
                    processOpenShift(shift, soTienDauCa, u);
                } catch (NumberFormatException ex) {
                    AlertUtils.showError("Lỗi nhập liệu", "Vui lòng nhập số tiền hợp lệ.");
                }
            });
        } else {
            // LỄ TÂN: Chỉ được xác nhận số tiền carry-over, không được sửa
            boolean confirm = AlertUtils.showConfirmation("Xác nhận mở ca", 
                "Chào " + u.getTenDangNhap() + ",\n" +
                "Tiền quỹ bàn giao từ ca trước: " + currencyFormat.format(previousBalance) + "\n" +
                "Bạn có xác nhận mở ca với số tiền này không?");
            if (confirm) {
                processOpenShift(shift, previousBalance, u);
            }
        }
    }

    private void processOpenShift(ChiTietCaLam shift, double soTienDauCa, TaiKhoan u) {
        shift.setThoiGianMoCaThucTe(java.time.LocalDateTime.now());
        shift.setSoTienMoCa(soTienDauCa);
        shift.setSoTienQuy(soTienDauCa);
        
        boolean ok = chiTietCaLamDao.update(shift);
        if (ok) {
            AlertUtils.showInfo("Mở ca thành công",
                    "✅ Đã ghi nhận giờ mở ca.\n" +
                    "💵 Quỹ đầu ca: " + currencyFormat.format(soTienDauCa));
            loadCurrentShiftStatus(u.getMaNhanVien());
        } else {
            AlertUtils.showError("Lỗi", "Không thể ghi nhận mở ca.");
        }
    }

    @FXML
    public void handleCloseShift(ActionEvent event) {
        TaiKhoan u = SessionManager.getInstance().getCurrentUser();
        ChiTietCaLam shift = chiTietCaLamDao.findCurrentShift(u.getMaNhanVien());
        if (shift == null) {
            AlertUtils.showError("Lỗi", "Không tìm thấy ca làm đang mở.");
            return;
        }

        double tienThu = chiTietCaLamDao.calculateTotalRevenue(shift.getMaChiTietCaLam());
        double tienDau = shift.getSoTienMoCa();
        double tongDuKien = tienDau + tienThu;

        TextInputDialog dialog = new TextInputDialog(String.format("%.0f", tongDuKien));
        dialog.setTitle("Kết ca");
        dialog.setHeaderText("📋 Xác nhận kết ca\n"
                + "Tiền đầu ca: " + currencyFormat.format(tienDau) + "\n"
                + "Doanh thu tiền mặt trong ca: " + currencyFormat.format(tienThu) + "\n"
                + "Tổng tiền quỹ dự kiến: " + currencyFormat.format(tongDuKien));
        dialog.setContentText("Nhập tiền mặt thực tế đếm được (đ):");
        dialog.showAndWait().ifPresent(input -> {
            try {
                double tienThucTe = Double.parseDouble(input.replace(",", "").replace(".", ""));
                
                shift.setThoiGianKetCaThucTe(java.time.LocalDateTime.now());
                shift.setSoTienThuTienMat(tienThu);
                shift.setSoTienQuy(tienThucTe);
                shift.setSoTienChenhLech(tienThucTe - tongDuKien);
                shift.setGhiChu("Kết ca lúc " + new SimpleDateFormat("HH:mm").format(new java.util.Date()));

                boolean ok = chiTietCaLamDao.update(shift);
                if (ok) {
                    AlertUtils.showInfo("Kết ca", "✅ Kết ca thành công!\n💵 Tiền thực tế bàn giao: " + currencyFormat.format(tienThucTe));
                    loadCurrentShiftStatus(u.getMaNhanVien());
                } else {
                    AlertUtils.showError("Lỗi", "Không thể lưu kết ca.");
                }
            } catch (NumberFormatException ex) {
                AlertUtils.showError("Lỗi nhập liệu", "Vui lòng nhập số tiền hợp lệ.");
            }
        });
    }

    @FXML
    public void handleHandoverShift(ActionEvent event) {
        TaiKhoan u = com.levitim.utils.SessionManager.getInstance().getCurrentUser();
        ChiTietCaLam shift = chiTietCaLamDao.findCurrentShift(u.getMaNhanVien());
        if (shift == null) {
            AlertUtils.showError("Lỗi", "Không có ca làm để bàn giao.");
            return;
        }

        double tienThu    = chiTietCaLamDao.calculateTotalRevenue(shift.getMaChiTietCaLam());
        double tienQuy    = shift.getSoTienQuy();
        double tongTien   = tienQuy + tienThu; // Note: if closed, tienQuy is already the final amount
        String moiGio     = shift.getThoiGianMoCaThucTe() != null
                ? new java.text.SimpleDateFormat("HH:mm dd/MM/yyyy").format(java.sql.Timestamp.valueOf(shift.getThoiGianMoCaThucTe()))
                : "Chưa mở ca";
        String info = "📄 PHIẾU BÀN GIAO CA\n" +
                      "━━━━━━━━━━━━━━━━━━━━━━━━━\n" +
                      "👤 Nhân viên: " + u.getTenDangNhap() + "\n" +
                      "⏰ Giờ mở ca: " + moiGio + "\n" +
                      "💰 Quỹ đầu ca: " + currencyFormat.format(shift.getSoTienMoCa()) + "\n" +
                      "📈 Thu trong ca: " + currencyFormat.format(tienThu) + "\n" +
                      "━━━━━━━━━━━━━━━━━━━━━━━━━\n" +
                      "💵 Tổng bàn giao: " + currencyFormat.format(tienQuy);
        AlertUtils.showInfo("Bàn giao ca", info);
    }
}

package com.levitim.gui.quanlyphong;

import com.levitim.config.AppDependencies;
import com.levitim.dao.BangGiaDao;
import com.levitim.dao.PhongDao;
import com.levitim.dao.PhuThuDao;
import com.levitim.dao.QuanLyDatPhongDao;
import com.levitim.dto.phieudatphong.LichDatPhongDto;
import com.levitim.dto.phieudatphong.PhongDto;
import com.levitim.entity.BangGia;
import com.levitim.entity.PhuThu;
import com.levitim.utils.SessionManager;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.geometry.Side;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

public class QuanLyPhongController {

    // ===== FXML Header =====
    @FXML private Label lblRoomHeaderDate;
    @FXML private TextField txtRoomSearch;
    @FXML private HBox hboxFilters;           // container để inject filter buttons programmatically
    @FXML private Button btnTabReceptionist, btnTabManager;

    // ===== Views =====
    @FXML private BorderPane viewReceptionist;
    @FXML private BorderPane viewManager;

    // ===== Lễ tân view =====
    @FXML private Label lblRtDangO, lblRtDatTruoc, lblRtTrong, lblRtDangDon, lblRtBaoTri;
    @FXML private Label lblRtCheckinCount, lblRtCheckoutCount;
    @FXML private FlowPane fpRoomCards;
    @FXML private VBox vboxRtCheckinToday, vboxRtCheckoutToday;

    // ===== Quản lý view =====
    @FXML private TableView<PhongDto> tblRooms;
    @FXML private TableColumn<PhongDto, String> colMaPhong, colTenPhong, colLoaiPhong, colTang, colTrangThai, colGhiChu;
    @FXML private Label lblMgrMaPhong, lblMgrLoaiPhong, lblMgrTrangThai, lblMgrSucChua;
    @FXML private Label lblMgrDoanhThu, lblMgrDoanhThuTrend, lblMgrOccupancy;
    @FXML private Label lblMgrDangO, lblMgrDatTruoc, lblMgrTrong, lblMgrDangDon, lblMgrBaoTri;
    @FXML private ProgressBar pbOccupancy;
    @FXML private TableView<BangGia> tblPricing;
    @FXML private TableColumn<BangGia, String> colGiaLoaiThue, colGiaDonGia;
    @FXML private TableView<PhuThu> tblSurcharge;
    @FXML private TableColumn<PhuThu, String> colPTLoai, colPTTyLe, colPTGioTinh;

    // ===== DAOs =====
    private final QuanLyDatPhongDao bookingDAO = AppDependencies.quanLyDatPhongDao();
    private final BangGiaDao bangGiaDAO = AppDependencies.bangGiaDao();
    private final PhuThuDao phuThuDAO = AppDependencies.phuThuDao();
    private final PhongDao phongDAO = AppDependencies.phongDao();
    private final java.text.DecimalFormat fmt = new java.text.DecimalFormat("#,###");

    private List<PhongDto> allRooms = new ArrayList<>();
    private PhongDto selectedRoom;
    private Map<String, BangGia> priceCache = new HashMap<>();

    // ===== Multi-select filter state =====
    private final Set<String> selectedStatuses = new LinkedHashSet<>();
    private final Set<String> selectedFloors   = new LinkedHashSet<>();

    // Popup menus for multi-select
    private ContextMenu statusPopup;
    private ContextMenu floorPopup;
    private Button btnStatusFilter, btnFloorFilter;

    // Tất cả trạng thái / tầng có thể có
    private static final List<String> ALL_STATUSES = List.of("Đang ở", "Đặt trước", "Phòng trống", "Đang dọn", "Bảo trì");

    @FXML
    public void initialize() {
        lblRoomHeaderDate.setText("Hôm nay: " + LocalDate.now()
                .format(DateTimeFormatter.ofPattern("EEEE, dd/MM/yyyy", java.util.Locale.forLanguageTag("vi"))));

        // ===== RBAC: Ẩn tab Quản lý nếu không phải QuanLy =====
        boolean isManager = SessionManager.getInstance().isManager();
        if (!isManager) {
            btnTabManager.setVisible(false);
            btnTabManager.setManaged(false);
        }

        // Khởi tạo filter dropdown multi-select
        buildMultiSelectFilters();

        // Realtime search
        txtRoomSearch.textProperty().addListener((obs, o, n) -> applyFilter());

        setupTableColumns();
        loadRoomData();
    }

    // =====================================================================
    //  MULTI-SELECT FILTER BUILD
    // =====================================================================
    private void buildMultiSelectFilters() {
        // --- Status multi-select button + popup ---
        btnStatusFilter = new Button("Trạng thái ▾");
        btnStatusFilter.setStyle("-fx-background-color: #f1f5f9; -fx-border-radius: 8; -fx-background-radius: 8; -fx-padding: 9 14; -fx-cursor: hand; -fx-font-size: 13px;");

        statusPopup = new ContextMenu();
        statusPopup.setStyle("-fx-background-color: white; -fx-border-color: #e2e8f0; -fx-background-radius: 8; -fx-padding: 6;");
        for (String status : ALL_STATUSES) {
            CheckBox cb = new CheckBox(status);
            cb.setStyle("-fx-font-size: 13px; -fx-padding: 4 8;");
            cb.selectedProperty().addListener((obs, o, selected) -> {
                if (selected) selectedStatuses.add(status);
                else selectedStatuses.remove(status);
                updateFilterButtonLabel(btnStatusFilter, "Trạng thái", selectedStatuses);
                applyFilter();
            });
            CustomMenuItem item = new CustomMenuItem(cb, false); // false = menu stays open
            statusPopup.getItems().add(item);
        }
        // "Tất cả" reset option
        MenuItem resetStatus = new MenuItem("✖ Bỏ chọn tất cả");
        resetStatus.setStyle("-fx-text-fill: #ef4444;");
        resetStatus.setOnAction(e -> {
            selectedStatuses.clear();
            statusPopup.getItems().stream()
                    .filter(i -> i instanceof CustomMenuItem)
                    .forEach(i -> ((CheckBox) ((CustomMenuItem) i).getContent()).setSelected(false));
            updateFilterButtonLabel(btnStatusFilter, "Trạng thái", selectedStatuses);
            applyFilter();
        });
        statusPopup.getItems().add(0, resetStatus);
        btnStatusFilter.setOnAction(e -> statusPopup.show(btnStatusFilter, Side.BOTTOM, 0, 6));

        // --- Floor multi-select button + popup (populated after data loads) ---
        btnFloorFilter = new Button("Tầng ▾");
        btnFloorFilter.setStyle("-fx-background-color: #f1f5f9; -fx-border-radius: 8; -fx-background-radius: 8; -fx-padding: 9 14; -fx-cursor: hand; -fx-font-size: 13px;");
        floorPopup = new ContextMenu();
        floorPopup.setStyle("-fx-background-color: white; -fx-border-color: #e2e8f0; -fx-background-radius: 8; -fx-padding: 6;");
        btnFloorFilter.setOnAction(e -> floorPopup.show(btnFloorFilter, Side.BOTTOM, 0, 6));

        // "Lọc" button
        Button btnApply = new Button("Lọc ✓");
        btnApply.setStyle("-fx-background-color: #5c7cfa; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 9 18; -fx-background-radius: 8; -fx-cursor: hand;");
        btnApply.setOnAction(e -> applyFilter());

        // Reset button
        Button btnReset = new Button("Xoá lọc");
        btnReset.setStyle("-fx-background-color: #f1f5f9; -fx-text-fill: #ef4444; -fx-padding: 9 14; -fx-background-radius: 8; -fx-cursor: hand;");
        btnReset.setOnAction(e -> resetAllFilters());

        hboxFilters.getChildren().addAll(btnStatusFilter, btnFloorFilter, btnApply, btnReset);
        HBox.setMargin(btnStatusFilter, new Insets(0, 0, 0, 0));
    }

    /** Populate floor popup after rooms are loaded */
    private void buildFloorPopup(Set<String> floors) {
        floorPopup.getItems().clear();
        MenuItem resetFloor = new MenuItem("✖ Bỏ chọn tất cả");
        resetFloor.setStyle("-fx-text-fill: #ef4444;");
        resetFloor.setOnAction(e -> {
            selectedFloors.clear();
            floorPopup.getItems().stream()
                    .filter(i -> i instanceof CustomMenuItem)
                    .forEach(i -> ((CheckBox) ((CustomMenuItem) i).getContent()).setSelected(false));
            updateFilterButtonLabel(btnFloorFilter, "Tầng", selectedFloors);
            applyFilter();
        });
        floorPopup.getItems().add(resetFloor);

        for (String floor : floors) {
            CheckBox cb = new CheckBox("Tầng " + floor);
            cb.setStyle("-fx-font-size: 13px; -fx-padding: 4 8;");
            cb.selectedProperty().addListener((obs, o, selected) -> {
                if (selected) selectedFloors.add(floor);
                else selectedFloors.remove(floor);
                updateFilterButtonLabel(btnFloorFilter, "Tầng", selectedFloors);
                applyFilter();
            });
            floorPopup.getItems().add(new CustomMenuItem(cb, false));
        }
    }

    private void updateFilterButtonLabel(Button btn, String base, Set<String> selections) {
        if (selections.isEmpty()) {
            btn.setText(base + " ▾");
            btn.setStyle("-fx-background-color: #f1f5f9; -fx-border-radius: 8; -fx-background-radius: 8; -fx-padding: 9 14; -fx-cursor: hand; -fx-font-size: 13px;");
        } else {
            btn.setText(base + " (" + selections.size() + ") ▾");
            btn.setStyle("-fx-background-color: #eff6ff; -fx-border-color: #5c7cfa; -fx-border-width: 1.5; -fx-border-radius: 8; -fx-background-radius: 8; -fx-padding: 9 14; -fx-cursor: hand; -fx-font-size: 13px; -fx-text-fill: #5c7cfa; -fx-font-weight: bold;");
        }
    }

    private void resetAllFilters() {
        selectedStatuses.clear();
        selectedFloors.clear();
        txtRoomSearch.clear();
        // Uncheck all checkboxes in both popups
        statusPopup.getItems().stream().filter(i -> i instanceof CustomMenuItem)
                .forEach(i -> ((CheckBox) ((CustomMenuItem) i).getContent()).setSelected(false));
        floorPopup.getItems().stream().filter(i -> i instanceof CustomMenuItem)
                .forEach(i -> ((CheckBox) ((CustomMenuItem) i).getContent()).setSelected(false));
        updateFilterButtonLabel(btnStatusFilter, "Trạng thái", selectedStatuses);
        updateFilterButtonLabel(btnFloorFilter, "Tầng", selectedFloors);
        applyFilter();
    }

    private void applyFilter() {
        if (allRooms == null) return;
        String search = txtRoomSearch.getText().trim().toLowerCase();

        List<PhongDto> filtered = allRooms.stream().filter(r -> {
            // Status filter (multi-select OR logic — matches if ANY selected status matches)
            boolean matchStatus = selectedStatuses.isEmpty() ||
                    selectedStatuses.contains(mapStatusLabel(r.trangThaiSuDung));
            // Floor filter (multi-select OR logic)
            boolean matchFloor = selectedFloors.isEmpty() ||
                    selectedFloors.contains(extractFloor(r.tenPhong));
            // Text search
            boolean matchSearch = search.isEmpty() ||
                    r.tenPhong.toLowerCase().contains(search) ||
                    r.loaiPhong.toLowerCase().contains(search) ||
                    r.maPhong.toLowerCase().contains(search);
            return matchStatus && matchFloor && matchSearch;
        }).collect(Collectors.toList());

        renderRoomCards(filtered);
        tblRooms.setItems(FXCollections.observableArrayList(filtered));
    }

    // =====================================================================
    //  TABLE COLUMNS SETUP
    // =====================================================================
    private void setupTableColumns() {
        colMaPhong.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(c.getValue().maPhong));
        colTenPhong.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(c.getValue().tenPhong));
        colLoaiPhong.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(c.getValue().loaiPhong));
        colTrangThai.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(mapStatusLabel(c.getValue().trangThaiSuDung)));
        colTang.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty("Tầng " + extractFloor(c.getValue().tenPhong)));
        colGhiChu.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(""));

        // Color status column cells
        colTrangThai.setCellFactory(col -> new TableCell<>() {
            @Override protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) { setText(null); setStyle(""); return; }
                setText(item);
                String color = statusColorFromLabel(item);
                setStyle("-fx-text-fill: " + color + "; -fx-font-weight: bold;");
            }
        });

        // Pricing table
        colGiaLoaiThue.setCellValueFactory(c -> {
            String raw = c.getValue().getLoaiThue();
            String display = switch (raw != null ? raw : "") {
                case "NghiDem" -> "Nghỉ đêm";
                case "NghiNgay" -> "Nghỉ ngày";
                case "NghiGio" -> "Nghỉ giờ";
                default -> raw != null ? raw : "---";
            };
            return new javafx.beans.property.SimpleStringProperty(display);
        });
        colGiaDonGia.setCellValueFactory(c ->
            new javafx.beans.property.SimpleStringProperty(
                fmt.format(c.getValue().getDonGia()) + "đ"));

        // Surcharge table
        colPTLoai.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(c.getValue().getTenPhuThu()));
        colPTTyLe.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(
                fmt.format(c.getValue().getDonGia()) + "đ"));
        colPTGioTinh.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(mapLoaiPhuThuLabel(c.getValue().getLoaiPhuThu())));

        tblRooms.getSelectionModel().selectedItemProperty().addListener((obs, o, newVal) -> {
            if (newVal != null) { selectedRoom = newVal; populateRoomDetail(newVal); }
        });
    }

    // =====================================================================
    //  DATA LOADING
    // =====================================================================
    private void loadRoomData() {
        new Thread(() -> {
            allRooms = bookingDAO.getAllRooms();
            Map<String, Integer> statusMap = bookingDAO.getRoomStatusOverview();

            // Pre-load price cache
            priceCache.clear();
            for (PhongDto r : allRooms) {
                if (!priceCache.containsKey(r.maLoaiPhong)) {
                    BangGia gia = bangGiaDAO.findPrice(r.maLoaiPhong, "NghiDem");
                    priceCache.put(r.maLoaiPhong, gia);
                }
            }

            // Extract unique floors
            Set<String> floors = new LinkedHashSet<>();
            for (PhongDto r : allRooms) floors.add(extractFloor(r.tenPhong));

            Platform.runLater(() -> {
                // Stats - Lễ tân
                updateStat(lblRtDangO, statusMap.getOrDefault("PhongDangSuDung", 0));
                updateStat(lblRtDatTruoc, statusMap.getOrDefault("PhongDaDat", 0));
                updateStat(lblRtTrong, statusMap.getOrDefault("PhongTrong", 0));
                updateStat(lblRtDangDon, statusMap.getOrDefault("PhongDangDon", 0));
                updateStat(lblRtBaoTri, statusMap.getOrDefault("PhongBaoTri", 0));

                // Stats - Quản lý
                updateStat(lblMgrDangO, statusMap.getOrDefault("PhongDangSuDung", 0));
                updateStat(lblMgrDatTruoc, statusMap.getOrDefault("PhongDaDat", 0));
                updateStat(lblMgrTrong, statusMap.getOrDefault("PhongTrong", 0));
                updateStat(lblMgrDangDon, statusMap.getOrDefault("PhongDangDon", 0));
                updateStat(lblMgrBaoTri, statusMap.getOrDefault("PhongBaoTri", 0));

                // Occupancy
                int total = allRooms.size();
                int occupied = statusMap.getOrDefault("PhongDangSuDung", 0) + statusMap.getOrDefault("PhongDaDat", 0);
                double occ = total > 0 ? (double) occupied / total : 0;
                if (lblMgrOccupancy != null) lblMgrOccupancy.setText(String.format("%.0f%%", occ * 100));
                if (pbOccupancy != null) pbOccupancy.setProgress(occ);

                // Build floor filter popup with real data
                buildFloorPopup(floors);

                renderRoomCards(allRooms);
                tblRooms.setItems(FXCollections.observableArrayList(allRooms));
                populateTodayActivities();
            });
        }).start();
    }

    // =====================================================================
    //  ROOM CARDS
    // =====================================================================
    private void renderRoomCards(List<PhongDto> rooms) {
        fpRoomCards.getChildren().clear();
        for (PhongDto r : rooms) fpRoomCards.getChildren().add(createRoomCard(r));

        if (rooms.isEmpty()) {
            Label empty = new Label("Không có phòng nào phù hợp bộ lọc");
            empty.setStyle("-fx-text-fill: #94a3b8; -fx-font-style: italic; -fx-font-size: 14px; -fx-padding: 40;");
            fpRoomCards.getChildren().add(empty);
        }
    }

    private VBox createRoomCard(PhongDto r) {
        VBox card = new VBox(8);
        card.setPrefWidth(165);
        String color = statusColor(r.trangThaiSuDung);
        card.setStyle("-fx-background-color: white; -fx-border-radius: 10; -fx-background-radius: 10; " +
                "-fx-border-color: " + color + "; -fx-border-width: 2; " +
                "-fx-padding: 14; -fx-effect: dropshadow(three-pass-box, rgba(0,0,0,0.06), 5, 0, 0, 2); -fx-cursor: hand;");

        HBox header = new HBox();
        header.setAlignment(Pos.CENTER_LEFT);
        Label lblNum = new Label(r.tenPhong);
        lblNum.setStyle("-fx-font-size: 17px; -fx-font-weight: bold; -fx-text-fill: #1e293b;");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Circle dot = new Circle(5, Color.web(color));
        header.getChildren().addAll(lblNum, spacer, dot);

        Label lblType = new Label(r.loaiPhong);
        lblType.setStyle("-fx-font-size: 11px; -fx-text-fill: #94a3b8;");

        Label lblStatus = new Label(mapStatusLabel(r.trangThaiSuDung));
        lblStatus.setStyle("-fx-background-color: " + color + "22; " +
                "-fx-text-fill: " + color + "; -fx-font-size: 10px; " +
                "-fx-padding: 3 8; -fx-background-radius: 6; -fx-font-weight: bold;");

        BangGia gia = priceCache.get(r.maLoaiPhong);
        Label lblPrice = new Label(gia != null ? fmt.format(gia.getDonGia()) + "đ/đêm" : "---");
        lblPrice.setStyle("-fx-font-size: 11px; -fx-text-fill: #64748b;");

        card.getChildren().addAll(header, lblType, lblStatus, lblPrice);

        // Hover effect
        card.setOnMouseEntered(e -> card.setStyle(card.getStyle().replace(
                "rgba(0,0,0,0.06)", "rgba(92,124,250,0.18)")));
        card.setOnMouseExited(e -> card.setStyle(card.getStyle().replace(
                "rgba(92,124,250,0.18)", "rgba(0,0,0,0.06)")));

        card.setOnMouseClicked(e -> showRoomQuickMenu(r, card));
        return card;
    }

    private void showRoomQuickMenu(PhongDto r, VBox card) {
        ContextMenu menu = new ContextMenu();
        MenuItem info = new MenuItem("📋 Xem chi tiết");
        info.setOnAction(e -> { populateRoomDetail(r); if (viewManager.isVisible()) return; });
        menu.getItems().add(info);

        if ("PhongDangSuDung".equals(r.trangThaiSuDung) || "PhongDaDat".equals(r.trangThaiSuDung)) {
            MenuItem checkout = new MenuItem("🚪 Trả phòng");
            checkout.setOnAction(e -> com.levitim.utils.AlertUtils.showInfo("Thao tác", "Chuyển sang tab 'Lịch đặt phòng' để trả phòng."));
            menu.getItems().add(checkout);
        }
        if ("PhongTrong".equals(r.trangThaiSuDung)) {
            MenuItem book = new MenuItem("✅ Đặt phòng ngay");
            book.setOnAction(e -> com.levitim.utils.AlertUtils.showInfo("Đặt phòng", "Chuyển sang tab 'Lịch đặt phòng' để đặt."));
            menu.getItems().add(book);
        }

        // Chỉ Quản lý mới được đổi trạng thái
        if (SessionManager.getInstance().isManager()) {
            menu.getItems().add(new SeparatorMenuItem());
            MenuItem maintain = new MenuItem("🔧 Chuyển Bảo trì");
            maintain.setOnAction(e -> doUpdateRoomStatus(r.maPhong, "PhongBaoTri"));
            MenuItem ready = new MenuItem("✅ Chuyển Phòng trống");
            ready.setOnAction(e -> doUpdateRoomStatus(r.maPhong, "PhongTrong"));
            MenuItem clean = new MenuItem("🧹 Chuyển Đang dọn");
            clean.setOnAction(e -> doUpdateRoomStatus(r.maPhong, "PhongDangDon"));
            menu.getItems().addAll(maintain, ready, clean);
        }

        menu.show(card, Side.RIGHT, 0, 0);
    }

    private void doUpdateRoomStatus(String maPhong, String status) {
        boolean ok = phongDAO.updateStatus(maPhong, status);
        if (ok) {
            com.levitim.utils.AlertUtils.showInfo("Thành công", "Đã cập nhật phòng " + maPhong + " → " + mapStatusLabel(status));
            loadRoomData();
        } else {
            com.levitim.utils.AlertUtils.showError("Lỗi", "Không thể cập nhật trạng thái phòng.");
        }
    }

    private void populateRoomDetail(PhongDto r) {
        if (lblMgrMaPhong != null) lblMgrMaPhong.setText(r.maPhong);
        if (lblMgrLoaiPhong != null) lblMgrLoaiPhong.setText(r.loaiPhong);
            lblMgrTrangThai.setText(mapStatusLabel(r.trangThaiSuDung));
            lblMgrTrangThai.setStyle("-fx-font-weight: bold; -fx-text-fill: " + statusColor(r.trangThaiSuDung) + ";");
        List<BangGia> prices = bangGiaDAO.findByLoaiPhong(r.maLoaiPhong);
        tblPricing.setItems(FXCollections.observableArrayList(prices));
        List<PhuThu> surcharges = phuThuDAO.findByLoaiPhong(r.maLoaiPhong);
        tblSurcharge.setItems(FXCollections.observableArrayList(surcharges));
    }

    private void populateTodayActivities() {
        if (vboxRtCheckinToday == null) return;
        vboxRtCheckinToday.getChildren().clear();
        vboxRtCheckoutToday.getChildren().clear();

        LocalDate today = LocalDate.now();
        List<LichDatPhongDto> bookings = bookingDAO.getBookingsBetweenDates(today, today);

        int inCount = 0, outCount = 0;
        for (LichDatPhongDto b : bookings) {
            if (b.ngayNhan.equals(today)) { vboxRtCheckinToday.getChildren().add(buildActivityRow(b, "#eff6ff", "#3b82f6", "14:00")); inCount++; }
            if (b.ngayTra.equals(today))  { vboxRtCheckoutToday.getChildren().add(buildActivityRow(b, "#fff7ed", "#f59e0b", "12:00")); outCount++; }
        }
        if (lblRtCheckinCount != null)  lblRtCheckinCount.setText(String.valueOf(inCount));
        if (lblRtCheckoutCount != null) lblRtCheckoutCount.setText(String.valueOf(outCount));
        if (inCount == 0)  vboxRtCheckinToday.getChildren().add(emptyRow("Không có khách check-in hôm nay"));
        if (outCount == 0) vboxRtCheckoutToday.getChildren().add(emptyRow("Không có khách check-out hôm nay"));
    }

    private HBox buildActivityRow(LichDatPhongDto b, String bg, String fg, String time) {
        HBox row = new HBox(10);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setStyle("-fx-background-color: " + bg + "; -fx-padding: 8 12; -fx-background-radius: 8;");

        String name = b.tenKhachHang != null ? b.tenKhachHang : "Khách";
        String abbrev = name.length() >= 2 ? String.valueOf(name.charAt(0)).toUpperCase() + String.valueOf(name.charAt(name.length()-1)).toUpperCase() : "KH";

        StackPane avatar = new StackPane();
        Circle c = new Circle(15, Color.web(bg));
        Label lbl = new Label(abbrev);
        lbl.setStyle("-fx-font-size: 11px; -fx-font-weight: bold; -fx-text-fill: " + fg + ";");
        avatar.getChildren().addAll(c, lbl);

        VBox info = new VBox(2);
        Label lName = new Label(name);
        lName.setStyle("-fx-font-size: 12px; -fx-font-weight: bold; -fx-text-fill: #1e293b;");
        Label lRoom = new Label("Phòng " + b.maPhong);
        lRoom.setStyle("-fx-font-size: 11px; -fx-text-fill: #94a3b8;");
        info.getChildren().addAll(lName, lRoom);
        HBox.setHgrow(info, Priority.ALWAYS);

        Label lTime = new Label(time);
        lTime.setStyle("-fx-text-fill: " + fg + "; -fx-font-size: 11px; -fx-font-weight: bold;");

        row.getChildren().addAll(avatar, info, lTime);
        return row;
    }

    private Label emptyRow(String text) {
        Label l = new Label(text);
        l.setStyle("-fx-text-fill: #94a3b8; -fx-font-style: italic; -fx-font-size: 12px;");
        return l;
    }

    // =====================================================================
    //  TAB SWITCHING
    // =====================================================================
    @FXML
    public void switchToReceptionistView(ActionEvent event) {
        viewReceptionist.setVisible(true);
        viewManager.setVisible(false);
        btnTabReceptionist.setStyle("-fx-background-color: #5c7cfa; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 8 18; -fx-background-radius: 6;");
        btnTabManager.setStyle("-fx-background-color: transparent; -fx-text-fill: #64748b; -fx-padding: 8 18; -fx-background-radius: 6;");
    }

    @FXML
    public void switchToManagerView(ActionEvent event) {
        // Double-check RBAC just in case
        if (!SessionManager.getInstance().isManager()) {
            com.levitim.utils.AlertUtils.showError("Không có quyền", "Chỉ Quản lý mới được truy cập giao diện này.");
            return;
        }
        viewReceptionist.setVisible(false);
        viewManager.setVisible(true);
        btnTabManager.setStyle("-fx-background-color: #5c7cfa; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 8 18; -fx-background-radius: 6;");
        btnTabReceptionist.setStyle("-fx-background-color: transparent; -fx-text-fill: #64748b; -fx-padding: 8 18; -fx-background-radius: 6;");
    }

    // =====================================================================
    //  FXML HANDLERS
    // =====================================================================
    @FXML public void refreshRooms(ActionEvent e) { loadRoomData(); }
    @FXML public void handleFilter(ActionEvent e) { applyFilter(); }

    @FXML public void handleAddRoom(ActionEvent e) {
        if (!SessionManager.getInstance().isManager()) { com.levitim.utils.AlertUtils.showError("Không có quyền", "Chỉ Quản lý mới có thể thêm phòng."); return; }
        com.levitim.utils.AlertUtils.showInfo("Thêm phòng", "Chức năng đang phát triển.");
    }
    @FXML public void handleEditRoom(ActionEvent e) {
        if (!SessionManager.getInstance().isManager()) { com.levitim.utils.AlertUtils.showError("Không có quyền", "Chỉ Quản lý mới có thể sửa phòng."); return; }
        com.levitim.utils.AlertUtils.showInfo("Sửa phòng", "Chọn phòng rồi thực hiện.");
    }
    @FXML public void handleDeleteRoom(ActionEvent e) {
        if (!SessionManager.getInstance().isManager()) { com.levitim.utils.AlertUtils.showError("Không có quyền", "Chỉ Quản lý mới có thể xóa phòng."); return; }
        com.levitim.utils.AlertUtils.showInfo("Xóa phòng", "Chọn phòng rồi thực hiện.");
    }
    @FXML public void handleSetMaintenance(ActionEvent e) { if (selectedRoom != null) doUpdateRoomStatus(selectedRoom.maPhong, "PhongBaoTri"); }
    @FXML public void handleSetReady(ActionEvent e)       { if (selectedRoom != null) doUpdateRoomStatus(selectedRoom.maPhong, "PhongTrong"); }
    @FXML public void handleSetCleaning(ActionEvent e)    { if (selectedRoom != null) doUpdateRoomStatus(selectedRoom.maPhong, "PhongDangDon"); }
    @FXML public void handleUpdatePrice(ActionEvent e)    { com.levitim.utils.AlertUtils.showInfo("Cập nhật giá", "Chức năng đang phát triển."); }
    @FXML public void handleUpdateSurcharge(ActionEvent e){ com.levitim.utils.AlertUtils.showInfo("Phụ thu", "Chức năng đang phát triển."); }
    @FXML public void handleExportReport(ActionEvent e)   { com.levitim.utils.AlertUtils.showInfo("Xuất báo cáo", "Chức năng đang phát triển."); }
    @FXML public void handleViewStats(ActionEvent e)      { com.levitim.utils.AlertUtils.showInfo("Thống kê", "Chức năng đang phát triển."); }
    @FXML public void quickNewBooking(ActionEvent e)      { com.levitim.utils.AlertUtils.showInfo("Đặt phòng", "Chuyển sang tab 'Lịch đặt phòng' để đặt phòng mới."); }
    @FXML public void quickAddService(ActionEvent e)      { com.levitim.utils.AlertUtils.showInfo("Dịch vụ", "Chức năng đang phát triển."); }

    // =====================================================================
    //  HELPERS
    // =====================================================================
    private void updateStat(Label lbl, int value) { if (lbl != null) lbl.setText(String.valueOf(value)); }

    private String mapStatusLabel(String dbStatus) {
        if (dbStatus == null) return "Trống";
        return switch (dbStatus) {
            case "PhongDangSuDung" -> "Đang ở";
            case "PhongDaDat"      -> "Đặt trước";
            case "PhongDangDon"    -> "Đang dọn";
            case "PhongBaoTri"     -> "Bảo trì";
            default                -> "Trống";
        };
    }

    private String statusColor(String dbStatus) {
        if (dbStatus == null) return "#10b981";
        return switch (dbStatus) {
            case "PhongDangSuDung" -> "#a855f7";
            case "PhongDaDat"      -> "#3b82f6";
            case "PhongDangDon"    -> "#f59e0b";
            case "PhongBaoTri"     -> "#ef4444";
            default                -> "#10b981";
        };
    }

    private String statusColorFromLabel(String label) {
        return switch (label != null ? label : "") {
            case "Đang ở"    -> "#a855f7";
            case "Đặt trước" -> "#3b82f6";
            case "Đang dọn"  -> "#f59e0b";
            case "Bảo trì"   -> "#ef4444";
            default          -> "#10b981";
        };
    }

    private String extractFloor(String tenPhong) {
        if (tenPhong != null && tenPhong.length() > 1) {
            String num = tenPhong.replaceAll("[^0-9]", "");
            if (!num.isEmpty()) return String.valueOf(num.charAt(0));
        }
        return "1";
    }

    private String mapLoaiPhuThuLabel(String loaiPhuThu) {
        if (loaiPhuThu == null) return "---";
        return switch (loaiPhuThu) {
            case "VaoSom" -> "Vào sớm";
            case "RaMuon" -> "Ra muộn";
            case "HuHongDoDac" -> "Hư hỏng đồ đạc";
            default -> loaiPhuThu;
        };
    }
}

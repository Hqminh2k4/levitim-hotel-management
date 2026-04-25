package com.levitim.gui.chungtu;

import com.levitim.config.AppDependencies;
import com.levitim.dao.QuanLyDatPhongDao;
import com.levitim.dto.phieudatphong.LichDatPhongDto;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.Label;
import javafx.scene.control.MenuItem;
import javafx.scene.control.Separator;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.io.File;
import java.io.FileOutputStream;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

public class ChungTuDatPhongListController {
    @FXML private TextField txtKeyword;
    @FXML private ComboBox<String> cbStatus;
    @FXML private TableView<LichDatPhongDto> tblBookings;
    @FXML private TableColumn<LichDatPhongDto, String> colMaDatPhong;
    @FXML private TableColumn<LichDatPhongDto, String> colPhong;
    @FXML private TableColumn<LichDatPhongDto, String> colKhachHang;
    @FXML private TableColumn<LichDatPhongDto, String> colSdt;
    @FXML private TableColumn<LichDatPhongDto, String> colNgayNhan;
    @FXML private TableColumn<LichDatPhongDto, String> colNgayTra;
    @FXML private TableColumn<LichDatPhongDto, String> colTrangThai;

    private final QuanLyDatPhongDao bookingDao = AppDependencies.quanLyDatPhongDao();
    private final DateTimeFormatter dateFmt = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private final ObservableList<LichDatPhongDto> masterData = FXCollections.observableArrayList();
    private final FilteredList<LichDatPhongDto> filteredData = new FilteredList<>(masterData, item -> true);

    @FXML
    public void initialize() {
        setupColumns();
        setupFilters();
        setupContextMenu();
        tblBookings.setItems(filteredData);
        tblBookings.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        loadData();
    }

    private void setupColumns() {
        colMaDatPhong.setCellValueFactory(c -> new SimpleStringProperty(nullToDash(c.getValue().maDatPhong)));
        colPhong.setCellValueFactory(c -> new SimpleStringProperty(nullToDash(c.getValue().maPhong)));
        colKhachHang.setCellValueFactory(c -> new SimpleStringProperty(nullToDash(c.getValue().tenKhachHang)));
        colSdt.setCellValueFactory(c -> new SimpleStringProperty(nullToDash(c.getValue().soDienThoai)));
        colNgayNhan.setCellValueFactory(c -> new SimpleStringProperty(formatDate(c.getValue().ngayNhan)));
        colNgayTra.setCellValueFactory(c -> new SimpleStringProperty(formatDate(c.getValue().ngayTra)));
        colTrangThai.setCellValueFactory(c -> new SimpleStringProperty(toDisplayStatus(c.getValue().trangThai)));
    }

    private void setupFilters() {
        cbStatus.setItems(FXCollections.observableArrayList(
                "Tất cả", "Đặt trước", "Đang ở", "Đã trả phòng", "Đã hủy", "Vắng mặt", "Hoàn tất trả phòng"
        ));
        cbStatus.getSelectionModel().selectFirst();
        cbStatus.valueProperty().addListener((obs, oldValue, newValue) -> applyFilter());
        txtKeyword.textProperty().addListener((obs, oldValue, newValue) -> applyFilter());
    }

    private void setupContextMenu() {
        tblBookings.setRowFactory(table -> {
            TableRow<LichDatPhongDto> row = new TableRow<>();
            ContextMenu contextMenu = new ContextMenu();

            MenuItem viewItem = new MenuItem("Xem chi tiết phiếu đặt phòng");
            viewItem.setOnAction(e -> showBookingDetailPopup(row.getItem()));

            MenuItem printItem = new MenuItem("In phiếu đặt phòng");
            printItem.setOnAction(e -> printBooking(row.getItem()));

            contextMenu.getItems().addAll(viewItem, printItem);
            row.contextMenuProperty().bind(
                    javafx.beans.binding.Bindings.when(row.emptyProperty())
                            .then((ContextMenu) null)
                            .otherwise(contextMenu)
            );
            return row;
        });
    }

    @FXML
    public void handleRefresh() {
        txtKeyword.clear();
        if (cbStatus != null) {
            cbStatus.getSelectionModel().selectFirst();
        }
        loadData();
    }

    private void loadData() {
        LocalDate start = LocalDate.now().minusYears(10);
        LocalDate end = LocalDate.now().plusYears(1);
        List<LichDatPhongDto> rows = bookingDao.getBookingDocuments(start, end);
        if (rows.isEmpty()) {
            // Fallback để tương thích dữ liệu cũ theo luồng lịch đặt phòng.
            rows = bookingDao.getBookingsBetweenDates(start, end);
        }
        masterData.setAll(rows);
        applyFilter();
    }

    private void applyFilter() {
        String keyword = normalize(txtKeyword.getText());
        String status = normalize(cbStatus.getValue());

        filteredData.setPredicate(row -> {
            if (row == null) {
                return false;
            }

            boolean statusMatched = isAllStatus(status) || matchStatus(status, normalize(row.trangThai));
            if (!statusMatched) {
                return false;
            }

            if (keyword.isBlank()) {
                return true;
            }

            String combined = String.join(" ",
                    normalize(row.maDatPhong),
                    normalize(row.maPhong),
                    normalize(row.tenKhachHang),
                    normalize(row.soDienThoai));
            return combined.contains(keyword);
        });
    }

    private String formatDate(LocalDate date) {
        return date == null ? "---" : date.format(dateFmt);
    }

    private String nullToDash(String value) {
        return value == null || value.isBlank() ? "---" : value;
    }

    private String normalize(String value) {
        if (value == null) {
            return "";
        }
        return value.toLowerCase(Locale.ROOT).trim();
    }

    private boolean matchStatus(String selected, String rawStatus) {
        return switch (selected) {
            case "đặt trước" -> rawStatus.contains("dadat") || rawStatus.contains("chonhanphong");
            case "đang ở" -> rawStatus.contains("dangluutru") || rawStatus.contains("danhanphong");
            case "đã trả phòng" -> rawStatus.contains("datraphong");
            case "đã hủy" -> rawStatus.contains("dahuy");
            case "vắng mặt" -> rawStatus.contains("vangmat") || rawStatus.contains("noshow");
            case "hoàn tất trả phòng" -> rawStatus.contains("hoantattraphong");
            default -> rawStatus.contains(selected);
        };
    }

    private boolean isAllStatus(String status) {
        // Cho phép cả có dấu và không dấu để tránh sai lệch do normalize đầu vào.
        return "tất cả".equals(status) || "tat ca".equals(status);
    }

    private String toDisplayStatus(String status) {
        if (status == null || status.isBlank()) {
            return "---";
        }
        return switch (status) {
            case "ChoNhanPhong", "DaDat" -> "Đặt trước";
            case "DaNhanPhong", "DangLuuTru" -> "Đang ở";
            case "DaTraPhong" -> "Đã trả phòng";
            case "DaHuy" -> "Đã hủy";
            case "VangMat", "NoShow" -> "Vắng mặt";
            case "HoanTatTraPhong" -> "Hoàn tất trả phòng";
            default -> status;
        };
    }

    private void showBookingDetailPopup(LichDatPhongDto dto) {
        if (dto == null) return;

        Label title = new Label("Chi tiết phiếu đặt phòng");
        title.setStyle("-fx-font-size: 20px; -fx-font-weight: 800; -fx-text-fill: #1e293b;");

        GridPane grid = new GridPane();
        grid.setHgap(16);
        grid.setVgap(12);
        grid.setPadding(new Insets(8, 0, 8, 0));
        addDetailRow(grid, 0, "Mã phiếu", safe(dto.maDatPhong));
        addDetailRow(grid, 1, "Phòng", safe(dto.maPhong));
        addDetailRow(grid, 2, "Khách hàng", safe(dto.tenKhachHang));
        addDetailRow(grid, 3, "SĐT", safe(dto.soDienThoai));
        addDetailRow(grid, 4, "Ngày nhận", formatDate(dto.ngayNhan));
        addDetailRow(grid, 5, "Ngày trả", formatDate(dto.ngayTra));
        addDetailRow(grid, 6, "Trạng thái", toDisplayStatus(dto.trangThai));

        Button btnPrint = new Button("In phiếu đặt phòng");
        btnPrint.getStyleClass().add("primary-btn");
        btnPrint.setOnAction(e -> printBooking(dto));
        HBox footer = new HBox();
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        footer.getChildren().addAll(spacer, btnPrint);

        VBox root = new VBox(14, title, new Separator(), grid, new Separator(), footer);
        root.setPadding(new Insets(18));
        root.setStyle("-fx-background-color: white; -fx-background-radius: 14; -fx-border-color: #e2e8f0; -fx-border-radius: 14;");

        Scene scene = new Scene(root, 520, 460);
        Stage popup = new Stage();
        popup.initModality(Modality.APPLICATION_MODAL);
        popup.initOwner(tblBookings.getScene().getWindow());
        popup.setTitle("Chi tiết phiếu đặt phòng");
        popup.setScene(scene);
        popup.showAndWait();
    }

    private void printBooking(LichDatPhongDto dto) {
        if (dto == null) return;
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Lưu phiếu đặt phòng");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("PDF Files", "*.pdf"));
        chooser.setInitialFileName("PhieuDatPhong_" + safe(dto.maDatPhong) + ".pdf");
        File output = chooser.showSaveDialog(tblBookings.getScene().getWindow());
        if (output == null) return;

        try {
            com.itextpdf.text.Document doc = new com.itextpdf.text.Document(com.itextpdf.text.PageSize.A4, 36, 36, 36, 36);
            com.itextpdf.text.pdf.PdfWriter.getInstance(doc, new FileOutputStream(output));
            doc.open();
            doc.add(new com.itextpdf.text.Paragraph("LE VITIM HOTEL - PHIEU DAT PHONG"));
            doc.add(new com.itextpdf.text.Paragraph(" "));
            doc.add(new com.itextpdf.text.Paragraph("Ma phieu: " + safe(dto.maDatPhong)));
            doc.add(new com.itextpdf.text.Paragraph("Phong: " + safe(dto.maPhong)));
            doc.add(new com.itextpdf.text.Paragraph("Khach hang: " + safe(dto.tenKhachHang)));
            doc.add(new com.itextpdf.text.Paragraph("So dien thoai: " + safe(dto.soDienThoai)));
            doc.add(new com.itextpdf.text.Paragraph("Ngay nhan: " + formatDate(dto.ngayNhan)));
            doc.add(new com.itextpdf.text.Paragraph("Ngay tra: " + formatDate(dto.ngayTra)));
            doc.add(new com.itextpdf.text.Paragraph("Trang thai: " + toDisplayStatus(dto.trangThai)));
            doc.close();
            com.levitim.utils.AlertUtils.showInfo("Thành công", "Đã lưu file PDF tại:\n" + output.getAbsolutePath());
        } catch (Exception ex) {
            com.levitim.utils.AlertUtils.showError("Lỗi", "Không thể in phiếu đặt phòng: " + ex.getMessage());
        }
    }

    private void addDetailRow(GridPane grid, int row, String label, String value) {
        Label lbl = new Label(label + ":");
        lbl.setStyle("-fx-text-fill: #64748b; -fx-font-weight: 700;");
        Label val = new Label(value);
        val.setStyle("-fx-text-fill: #0f172a; -fx-font-weight: 600;");
        grid.add(lbl, 0, row);
        grid.add(val, 1, row);
    }

    private String safe(String value) {
        return value == null || value.isBlank() ? "---" : value;
    }
}

package com.levitim.gui.phieuthu;

import com.levitim.utils.DBConnection;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.Label;
import javafx.scene.control.MenuItem;
import javafx.scene.control.Separator;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;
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
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public class PhieuThuController {

    public static class ThuRow {
        private String maPhieu;
        private String maChiTiet;
        private String nhanVien;
        private String soTien;
        private String ngay;
        private String ghiChu;

        public ThuRow(String maPhieu, String maChiTiet, String nhanVien, String soTien, String ngay, String ghiChu) {
            this.maPhieu = maPhieu;
            this.maChiTiet = maChiTiet;
            this.nhanVien = nhanVien;
            this.soTien = soTien;
            this.ngay = ngay;
            this.ghiChu = ghiChu;
        }

        public String getMaPhieu() { return maPhieu; }
        public String getMaChiTiet() { return maChiTiet; }
        public String getNhanVien() { return nhanVien; }
        public String getSoTien() { return soTien; }
        public String getNgay() { return ngay; }
        public String getGhiChu() { return ghiChu; }
    }

    @FXML private Label lblTongThu;
    @FXML private TextField txtKeyword;
    @FXML private TableView<ThuRow> tblThu;
    @FXML private TableColumn<ThuRow, String> colThuMaPhieu, colThuChiTiet, colThuNhanVien, colThuSoTien, colThuNgay, colThuGhiChu;
    private final DateTimeFormatter dtf = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private final ObservableList<ThuRow> masterData = FXCollections.observableArrayList();
    private final FilteredList<ThuRow> filteredData = new FilteredList<>(masterData, item -> true);

    @FXML
    public void initialize() {
        colThuMaPhieu.setCellValueFactory(new PropertyValueFactory<>("maPhieu"));
        colThuChiTiet.setCellValueFactory(new PropertyValueFactory<>("maChiTiet"));
        colThuNhanVien.setCellValueFactory(new PropertyValueFactory<>("nhanVien"));
        colThuSoTien.setCellValueFactory(new PropertyValueFactory<>("soTien"));
        colThuNgay.setCellValueFactory(new PropertyValueFactory<>("ngay"));
        colThuGhiChu.setCellValueFactory(new PropertyValueFactory<>("ghiChu"));
        tblThu.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        tblThu.setItems(filteredData);
        txtKeyword.textProperty().addListener((obs, oldValue, newValue) -> applyFilter());
        setupContextMenu();
        loadData();
    }

    @FXML
    public void loadData() {
        ObservableList<ThuRow> thuRows = FXCollections.observableArrayList();
        double tongThu = 0;
        try (Connection conn = DBConnection.getConnection()) {
            String sqlThu = "SELECT TOP 300 PT.maPhieuThu, PT.maChiTietPDP, PT.maNhanVienLap, PT.soTienCoc, PT.ngayThanhToan, PT.ghiChu " +
                    "FROM PhieuThu PT ORDER BY PT.ngayThanhToan DESC";
            try (PreparedStatement ps = conn.prepareStatement(sqlThu);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    double soTien = rs.getDouble("soTienCoc");
                    tongThu += soTien;
                    String ngay = rs.getTimestamp("ngayThanhToan") != null
                            ? rs.getTimestamp("ngayThanhToan").toLocalDateTime().format(dtf) : "---";
                    thuRows.add(new ThuRow(
                            rs.getString("maPhieuThu"),
                            rs.getString("maChiTietPDP"),
                            rs.getString("maNhanVienLap"),
                            String.format("%,.0fđ", soTien),
                            ngay,
                            rs.getString("ghiChu")
                    ));
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        masterData.setAll(thuRows);
        applyFilter();
        lblTongThu.setText(String.format("Tổng thu tiền cọc: %,.0fđ", tongThu));
    }

    @FXML
    public void handleRefresh() {
        if (txtKeyword != null) {
            txtKeyword.clear();
        }
        loadData();
    }

    private void applyFilter() {
        String keyword = normalize(txtKeyword.getText());
        filteredData.setPredicate(row -> {
            if (row == null) return false;
            if (keyword.isBlank()) return true;
            String combined = String.join(" ",
                    normalize(row.getMaPhieu()),
                    normalize(row.getMaChiTiet()),
                    normalize(row.getNhanVien()),
                    normalize(row.getGhiChu()));
            return combined.contains(keyword);
        });
    }

    private String normalize(String value) {
        if (value == null) return "";
        return value.toLowerCase(Locale.ROOT).trim();
    }

    private void setupContextMenu() {
        tblThu.setRowFactory(table -> {
            TableRow<ThuRow> row = new TableRow<>();
            ContextMenu contextMenu = new ContextMenu();
            MenuItem viewItem = new MenuItem("Xem chi tiết phiếu thu");
            viewItem.setOnAction(e -> showDetailPopup(row.getItem()));
            MenuItem printItem = new MenuItem("In phiếu thu");
            printItem.setOnAction(e -> printRow(row.getItem()));
            contextMenu.getItems().addAll(viewItem, printItem);
            row.contextMenuProperty().bind(
                    javafx.beans.binding.Bindings.when(row.emptyProperty())
                            .then((ContextMenu) null)
                            .otherwise(contextMenu)
            );
            return row;
        });
    }

    private void showDetailPopup(ThuRow dto) {
        if (dto == null) return;
        Label title = new Label("Chi tiết phiếu thu");
        title.setStyle("-fx-font-size: 20px; -fx-font-weight: 800; -fx-text-fill: #1e293b;");
        GridPane grid = new GridPane();
        grid.setHgap(16);
        grid.setVgap(12);
        grid.setPadding(new Insets(8, 0, 8, 0));
        addDetailRow(grid, 0, "Mã phiếu thu", dto.getMaPhieu());
        addDetailRow(grid, 1, "Mã CTPDP", dto.getMaChiTiet());
        addDetailRow(grid, 2, "Mã nhân viên", dto.getNhanVien());
        addDetailRow(grid, 3, "Số tiền", dto.getSoTien());
        addDetailRow(grid, 4, "Ngày thu", dto.getNgay());
        addDetailRow(grid, 5, "Ghi chú", dto.getGhiChu());

        Button btnPrint = new Button("In phiếu thu");
        btnPrint.getStyleClass().add("primary-btn");
        btnPrint.setOnAction(e -> printRow(dto));
        HBox footer = new HBox();
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        footer.getChildren().addAll(spacer, btnPrint);

        VBox root = new VBox(14, title, new Separator(), grid, new Separator(), footer);
        root.setPadding(new Insets(18));
        root.setStyle("-fx-background-color: white; -fx-background-radius: 14; -fx-border-color: #e2e8f0; -fx-border-radius: 14;");
        Stage popup = new Stage();
        popup.initModality(Modality.APPLICATION_MODAL);
        popup.initOwner(tblThu.getScene().getWindow());
        popup.setTitle("Chi tiết phiếu thu");
        popup.setScene(new Scene(root, 520, 420));
        popup.showAndWait();
    }

    private void printRow(ThuRow dto) {
        if (dto == null) return;
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Lưu phiếu thu");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("PDF Files", "*.pdf"));
        chooser.setInitialFileName("PhieuThu_" + dto.getMaPhieu() + ".pdf");
        File output = chooser.showSaveDialog(tblThu.getScene().getWindow());
        if (output == null) return;
        try {
            com.itextpdf.text.Document doc = new com.itextpdf.text.Document(com.itextpdf.text.PageSize.A4, 36, 36, 36, 36);
            com.itextpdf.text.pdf.PdfWriter.getInstance(doc, new FileOutputStream(output));
            doc.open();
            doc.add(new com.itextpdf.text.Paragraph("LE VITIM HOTEL - PHIEU THU"));
            doc.add(new com.itextpdf.text.Paragraph("Ma phieu thu: " + dto.getMaPhieu()));
            doc.add(new com.itextpdf.text.Paragraph("Ma CTPDP: " + dto.getMaChiTiet()));
            doc.add(new com.itextpdf.text.Paragraph("Ma nhan vien: " + dto.getNhanVien()));
            doc.add(new com.itextpdf.text.Paragraph("So tien: " + dto.getSoTien()));
            doc.add(new com.itextpdf.text.Paragraph("Ngay thu: " + dto.getNgay()));
            doc.add(new com.itextpdf.text.Paragraph("Ghi chu: " + dto.getGhiChu()));
            doc.close();
            com.levitim.utils.AlertUtils.showInfo("Thành công", "Đã lưu file PDF tại:\n" + output.getAbsolutePath());
        } catch (Exception ex) {
            com.levitim.utils.AlertUtils.showError("Lỗi", "Không thể in phiếu thu: " + ex.getMessage());
        }
    }

    private void addDetailRow(GridPane grid, int row, String label, String value) {
        Label lbl = new Label(label + ":");
        lbl.setStyle("-fx-text-fill: #64748b; -fx-font-weight: 700;");
        Label val = new Label(value == null || value.isBlank() ? "---" : value);
        val.setStyle("-fx-text-fill: #0f172a; -fx-font-weight: 600;");
        grid.add(lbl, 0, row);
        grid.add(val, 1, row);
    }
}


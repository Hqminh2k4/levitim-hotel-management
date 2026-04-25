package com.levitim.gui.phieuhoan;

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

public class PhieuHoanController {

    public static class HoanRow {
        private String maPhieu;
        private String maPhieuThu;
        private String nhanVien;
        private String soTien;
        private String ngay;
        private String ghiChu;

        public HoanRow(String maPhieu, String maPhieuThu, String nhanVien, String soTien, String ngay, String ghiChu) {
            this.maPhieu = maPhieu;
            this.maPhieuThu = maPhieuThu;
            this.nhanVien = nhanVien;
            this.soTien = soTien;
            this.ngay = ngay;
            this.ghiChu = ghiChu;
        }

        public String getMaPhieu() { return maPhieu; }
        public String getMaPhieuThu() { return maPhieuThu; }
        public String getNhanVien() { return nhanVien; }
        public String getSoTien() { return soTien; }
        public String getNgay() { return ngay; }
        public String getGhiChu() { return ghiChu; }
    }

    @FXML private Label lblTongHoan;
    @FXML private TextField txtKeyword;
    @FXML private TableView<HoanRow> tblHoan;
    @FXML private TableColumn<HoanRow, String> colHoanMaPhieu, colHoanMaPhieuThu, colHoanNhanVien, colHoanSoTien, colHoanNgay, colHoanGhiChu;
    private final DateTimeFormatter dtf = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private final ObservableList<HoanRow> masterData = FXCollections.observableArrayList();
    private final FilteredList<HoanRow> filteredData = new FilteredList<>(masterData, item -> true);

    @FXML
    public void initialize() {
        colHoanMaPhieu.setCellValueFactory(new PropertyValueFactory<>("maPhieu"));
        colHoanMaPhieuThu.setCellValueFactory(new PropertyValueFactory<>("maPhieuThu"));
        colHoanNhanVien.setCellValueFactory(new PropertyValueFactory<>("nhanVien"));
        colHoanSoTien.setCellValueFactory(new PropertyValueFactory<>("soTien"));
        colHoanNgay.setCellValueFactory(new PropertyValueFactory<>("ngay"));
        colHoanGhiChu.setCellValueFactory(new PropertyValueFactory<>("ghiChu"));
        tblHoan.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        tblHoan.setItems(filteredData);
        txtKeyword.textProperty().addListener((obs, oldValue, newValue) -> applyFilter());
        setupContextMenu();
        loadData();
    }

    @FXML
    public void loadData() {
        ObservableList<HoanRow> rows = FXCollections.observableArrayList();
        double tongHoan = 0;
        try (Connection conn = DBConnection.getConnection()) {
            String sql = "SELECT TOP 300 maPhieuHoanTien, maPhieuThu, maNhanVien, soTienHoan, ngayHoan, ghiChu " +
                    "FROM PhieuHoanTien ORDER BY ngayHoan DESC";
            try (PreparedStatement ps = conn.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    double soTien = rs.getDouble("soTienHoan");
                    tongHoan += soTien;
                    String ngay = rs.getTimestamp("ngayHoan") != null
                            ? rs.getTimestamp("ngayHoan").toLocalDateTime().format(dtf) : "---";
                    rows.add(new HoanRow(
                            rs.getString("maPhieuHoanTien"),
                            rs.getString("maPhieuThu"),
                            rs.getString("maNhanVien"),
                            String.format("%,.0fđ", soTien),
                            ngay,
                            rs.getString("ghiChu")
                    ));
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        masterData.setAll(rows);
        applyFilter();
        lblTongHoan.setText(String.format("Tổng tiền hoàn: %,.0fđ", tongHoan));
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
                    normalize(row.getMaPhieuThu()),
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
        tblHoan.setRowFactory(table -> {
            TableRow<HoanRow> row = new TableRow<>();
            ContextMenu contextMenu = new ContextMenu();
            MenuItem viewItem = new MenuItem("Xem chi tiết phiếu hoàn");
            viewItem.setOnAction(e -> showDetailPopup(row.getItem()));
            MenuItem printItem = new MenuItem("In phiếu hoàn");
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

    private void showDetailPopup(HoanRow dto) {
        if (dto == null) return;
        Label title = new Label("Chi tiết phiếu hoàn");
        title.setStyle("-fx-font-size: 20px; -fx-font-weight: 800; -fx-text-fill: #1e293b;");
        GridPane grid = new GridPane();
        grid.setHgap(16);
        grid.setVgap(12);
        grid.setPadding(new Insets(8, 0, 8, 0));
        addDetailRow(grid, 0, "Mã phiếu hoàn", dto.getMaPhieu());
        addDetailRow(grid, 1, "Mã phiếu thu", dto.getMaPhieuThu());
        addDetailRow(grid, 2, "Mã nhân viên", dto.getNhanVien());
        addDetailRow(grid, 3, "Số tiền", dto.getSoTien());
        addDetailRow(grid, 4, "Ngày hoàn", dto.getNgay());
        addDetailRow(grid, 5, "Ghi chú", dto.getGhiChu());

        Button btnPrint = new Button("In phiếu hoàn");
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
        popup.initOwner(tblHoan.getScene().getWindow());
        popup.setTitle("Chi tiết phiếu hoàn");
        popup.setScene(new Scene(root, 520, 420));
        popup.showAndWait();
    }

    private void printRow(HoanRow dto) {
        if (dto == null) return;
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Lưu phiếu hoàn");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("PDF Files", "*.pdf"));
        chooser.setInitialFileName("PhieuHoan_" + dto.getMaPhieu() + ".pdf");
        File output = chooser.showSaveDialog(tblHoan.getScene().getWindow());
        if (output == null) return;
        try {
            com.itextpdf.text.Document doc = new com.itextpdf.text.Document(com.itextpdf.text.PageSize.A4, 36, 36, 36, 36);
            com.itextpdf.text.pdf.PdfWriter.getInstance(doc, new FileOutputStream(output));
            doc.open();
            doc.add(new com.itextpdf.text.Paragraph("LE VITIM HOTEL - PHIEU HOAN"));
            doc.add(new com.itextpdf.text.Paragraph("Ma phieu hoan: " + dto.getMaPhieu()));
            doc.add(new com.itextpdf.text.Paragraph("Ma phieu thu: " + dto.getMaPhieuThu()));
            doc.add(new com.itextpdf.text.Paragraph("Ma nhan vien: " + dto.getNhanVien()));
            doc.add(new com.itextpdf.text.Paragraph("So tien hoan: " + dto.getSoTien()));
            doc.add(new com.itextpdf.text.Paragraph("Ngay hoan: " + dto.getNgay()));
            doc.add(new com.itextpdf.text.Paragraph("Ghi chu: " + dto.getGhiChu()));
            doc.close();
            com.levitim.utils.AlertUtils.showInfo("Thành công", "Đã lưu file PDF tại:\n" + output.getAbsolutePath());
        } catch (Exception ex) {
            com.levitim.utils.AlertUtils.showError("Lỗi", "Không thể in phiếu hoàn: " + ex.getMessage());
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


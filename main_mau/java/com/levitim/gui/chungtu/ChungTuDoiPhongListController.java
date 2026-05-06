package com.levitim.gui.chungtu;

import com.levitim.config.AppDependencies;
import com.levitim.dao.QuanLyDatPhongDao;
import com.levitim.dto.chungtu.PhieuDoiPhongDto;
import javafx.beans.property.SimpleStringProperty;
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

public class ChungTuDoiPhongListController {
    @FXML private TextField txtKeyword;
    @FXML private TableView<PhieuDoiPhongDto> tblRoomChanges;
    @FXML private TableColumn<PhieuDoiPhongDto, String> colMaPhieu;
    @FXML private TableColumn<PhieuDoiPhongDto, String> colPhongCu;
    @FXML private TableColumn<PhieuDoiPhongDto, String> colPhongMoi;
    @FXML private TableColumn<PhieuDoiPhongDto, String> colKhachHang;
    @FXML private TableColumn<PhieuDoiPhongDto, String> colSdt;
    @FXML private TableColumn<PhieuDoiPhongDto, String> colThoiDiemDoi;

    private final QuanLyDatPhongDao bookingDao = AppDependencies.quanLyDatPhongDao();
    private final DateTimeFormatter dateFmt = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private final ObservableList<PhieuDoiPhongDto> masterData = FXCollections.observableArrayList();
    private final FilteredList<PhieuDoiPhongDto> filteredData = new FilteredList<>(masterData, item -> true);

    @FXML
    public void initialize() {
        colMaPhieu.setCellValueFactory(c -> new SimpleStringProperty(nullToDash(c.getValue().maPhieuDatPhong)));
        colPhongCu.setCellValueFactory(c -> new SimpleStringProperty(nullToDash(c.getValue().phongCu)));
        colPhongMoi.setCellValueFactory(c -> new SimpleStringProperty(nullToDash(c.getValue().phongMoi)));
        colKhachHang.setCellValueFactory(c -> new SimpleStringProperty(nullToDash(c.getValue().tenKhachHang)));
        colSdt.setCellValueFactory(c -> new SimpleStringProperty(nullToDash(c.getValue().soDienThoai)));
        colThoiDiemDoi.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().thoiDiemDoi == null ? "---" : c.getValue().thoiDiemDoi.format(dateFmt)
        ));
        tblRoomChanges.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

        tblRoomChanges.setItems(filteredData);
        txtKeyword.textProperty().addListener((obs, oldValue, newValue) -> applyFilter());
        setupContextMenu();
        loadData();
    }

    @FXML
    public void handleRefresh() {
        if (txtKeyword != null) {
            txtKeyword.clear();
        }
        loadData();
    }

    private void loadData() {
        LocalDate start = LocalDate.now().minusYears(10);
        LocalDate end = LocalDate.now().plusYears(1);
        List<PhieuDoiPhongDto> rows = bookingDao.getRoomChangeDocuments(start, end);
        masterData.setAll(rows);
        applyFilter();
    }

    private String nullToDash(String value) {
        return value == null || value.isBlank() ? "---" : value;
    }

    private void applyFilter() {
        String keyword = normalize(txtKeyword.getText());
        filteredData.setPredicate(row -> {
            if (row == null) return false;
            if (keyword.isBlank()) return true;
            String combined = String.join(" ",
                    normalize(row.maPhieuDatPhong),
                    normalize(row.phongCu),
                    normalize(row.phongMoi),
                    normalize(row.tenKhachHang),
                    normalize(row.soDienThoai));
            return combined.contains(keyword);
        });
    }

    private String normalize(String value) {
        if (value == null) return "";
        return value.toLowerCase(Locale.ROOT).trim();
    }

    private void setupContextMenu() {
        tblRoomChanges.setRowFactory(table -> {
            TableRow<PhieuDoiPhongDto> row = new TableRow<>();
            ContextMenu contextMenu = new ContextMenu();

            MenuItem viewItem = new MenuItem("Xem chi tiết phiếu đổi phòng");
            viewItem.setOnAction(e -> showDetailPopup(row.getItem()));

            MenuItem printItem = new MenuItem("In phiếu đổi phòng");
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

    private void showDetailPopup(PhieuDoiPhongDto dto) {
        if (dto == null) return;
        Label title = new Label("Chi tiết phiếu đổi phòng");
        title.setStyle("-fx-font-size: 20px; -fx-font-weight: 800; -fx-text-fill: #1e293b;");

        GridPane grid = new GridPane();
        grid.setHgap(16);
        grid.setVgap(12);
        grid.setPadding(new Insets(8, 0, 8, 0));
        addDetailRow(grid, 0, "Mã phiếu", nullToDash(dto.maPhieuDatPhong));
        addDetailRow(grid, 1, "Phòng cũ", nullToDash(dto.phongCu));
        addDetailRow(grid, 2, "Phòng mới", nullToDash(dto.phongMoi));
        addDetailRow(grid, 3, "Khách hàng", nullToDash(dto.tenKhachHang));
        addDetailRow(grid, 4, "SĐT", nullToDash(dto.soDienThoai));
        addDetailRow(grid, 5, "Thời điểm đổi", dto.thoiDiemDoi == null ? "---" : dto.thoiDiemDoi.format(dateFmt));

        Button btnPrint = new Button("In phiếu đổi phòng");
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
        popup.initOwner(tblRoomChanges.getScene().getWindow());
        popup.setTitle("Chi tiết phiếu đổi phòng");
        popup.setScene(new Scene(root, 520, 420));
        popup.showAndWait();
    }

    private void printRow(PhieuDoiPhongDto dto) {
        if (dto == null) return;
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Lưu phiếu đổi phòng");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("PDF Files", "*.pdf"));
        chooser.setInitialFileName("PhieuDoiPhong_" + nullToDash(dto.maPhieuDatPhong) + ".pdf");
        File output = chooser.showSaveDialog(tblRoomChanges.getScene().getWindow());
        if (output == null) return;
        try {
            com.itextpdf.text.Document doc = new com.itextpdf.text.Document(com.itextpdf.text.PageSize.A4, 36, 36, 36, 36);
            com.itextpdf.text.pdf.PdfWriter.getInstance(doc, new FileOutputStream(output));
            doc.open();
            doc.add(new com.itextpdf.text.Paragraph("LE VITIM HOTEL - PHIEU DOI PHONG"));
            doc.add(new com.itextpdf.text.Paragraph("Ma phieu: " + nullToDash(dto.maPhieuDatPhong)));
            doc.add(new com.itextpdf.text.Paragraph("Phong cu: " + nullToDash(dto.phongCu)));
            doc.add(new com.itextpdf.text.Paragraph("Phong moi: " + nullToDash(dto.phongMoi)));
            doc.add(new com.itextpdf.text.Paragraph("Khach hang: " + nullToDash(dto.tenKhachHang)));
            doc.add(new com.itextpdf.text.Paragraph("So dien thoai: " + nullToDash(dto.soDienThoai)));
            doc.add(new com.itextpdf.text.Paragraph("Thoi diem doi: " + (dto.thoiDiemDoi == null ? "---" : dto.thoiDiemDoi.format(dateFmt))));
            doc.close();
            com.levitim.utils.AlertUtils.showInfo("Thành công", "Đã lưu file PDF tại:\n" + output.getAbsolutePath());
        } catch (Exception ex) {
            com.levitim.utils.AlertUtils.showError("Lỗi", "Không thể in phiếu đổi phòng: " + ex.getMessage());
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
}

package com.levitim.gui.hoadon;

import com.levitim.utils.AlertUtils;
import com.levitim.config.AppDependencies;
import com.levitim.dao.HoaDonDao;
import com.levitim.dto.hoadon.TraCuuHoaDonDto;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.concurrent.Task;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.net.URL;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.sql.Timestamp;
import java.util.List;
import java.util.ResourceBundle;

public class HoaDonController implements Initializable {

    @FXML private TextField txtSearch;
    @FXML private DatePicker dpFrom, dpTo;
    @FXML private TableView<TraCuuHoaDonDto> tblHoaDon;

    private HoaDonDao hoaDonDao;
    private ObservableList<TraCuuHoaDonDto> dataList;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        hoaDonDao = AppDependencies.hoaDonDao();
        dataList = FXCollections.observableArrayList();
        
        setupTable();
        setupDefaults();
        
        setupContextMenu();
        
        // Auto load initial data
        handleSearch(null);
    }

    private void setupDefaults() {
        LocalDate today = LocalDate.now();
        dpFrom.setValue(today.minusYears(5));
        dpTo.setValue(today);
        txtSearch.setOnAction(this::handleSearch);
        tblHoaDon.setPlaceholder(new Label("Không có hóa đơn phù hợp bộ lọc."));
    }

    private void setupTable() {
        TableColumn<TraCuuHoaDonDto, String> colMa = new TableColumn<>("Mã Hóa Đơn");
        colMa.setCellValueFactory(new PropertyValueFactory<>("maHoaDon"));
        
        TableColumn<TraCuuHoaDonDto, String> colKhach = new TableColumn<>("Khách Hàng");
        colKhach.setCellValueFactory(new PropertyValueFactory<>("tenKhachHang"));
        
        TableColumn<TraCuuHoaDonDto, String> colSDT = new TableColumn<>("SĐT");
        colSDT.setCellValueFactory(new PropertyValueFactory<>("sdt"));
        
        TableColumn<TraCuuHoaDonDto, Timestamp> colNgay = new TableColumn<>("Ngày Lập");
        colNgay.setCellValueFactory(new PropertyValueFactory<>("ngayLap"));
        
        TableColumn<TraCuuHoaDonDto, Double> colTien = new TableColumn<>("Tổng Tiền");
        colTien.setCellValueFactory(new PropertyValueFactory<>("tongTien"));
        colTien.setCellFactory(tc -> new TableCell<>() {
            @Override
            protected void updateItem(Double item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) setText(null);
                else setText(String.format("%,.0f VNĐ", item));
            }
        });

        TableColumn<TraCuuHoaDonDto, String> colHinhThuc = new TableColumn<>("Thanh Toán");
        colHinhThuc.setCellValueFactory(new PropertyValueFactory<>("hinhThucThanhToan"));
        
        TableColumn<TraCuuHoaDonDto, String> colNhanVien = new TableColumn<>("Người Lập");
        colNhanVien.setCellValueFactory(new PropertyValueFactory<>("nguoiLap"));
        
        tblHoaDon.getColumns().add(colMa);
        tblHoaDon.getColumns().add(colKhach);
        tblHoaDon.getColumns().add(colSDT);
        tblHoaDon.getColumns().add(colNgay);
        tblHoaDon.getColumns().add(colTien);
        tblHoaDon.getColumns().add(colHinhThuc);
        tblHoaDon.getColumns().add(colNhanVien);
        tblHoaDon.setItems(dataList);
        tblHoaDon.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
    }

    private void setupContextMenu() {
        tblHoaDon.setRowFactory(table -> {
            TableRow<TraCuuHoaDonDto> row = new TableRow<>();
            ContextMenu contextMenu = new ContextMenu();

            MenuItem viewItem = new MenuItem("Xem chi tiết hóa đơn");
            viewItem.setOnAction(e -> showInvoiceDetailPopup(row.getItem()));

            MenuItem printItem = new MenuItem("In hóa đơn");
            printItem.setOnAction(e -> printInvoice(row.getItem()));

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
    void handleSearch(ActionEvent event) {
        String keyword = txtSearch.getText().trim();
        String from = dpFrom.getValue() != null ? dpFrom.getValue().format(DateTimeFormatter.ofPattern("yyyy-MM-dd")) : null;
        String to = dpTo.getValue() != null ? dpTo.getValue().format(DateTimeFormatter.ofPattern("yyyy-MM-dd")) : null;
        
        Task<List<TraCuuHoaDonDto>> task = new Task<>() {
            @Override
            protected List<TraCuuHoaDonDto> call() throws Exception {
                // Background search
                return hoaDonDao.searchHoaDon(keyword, from, to);
            }
        };
        
        task.setOnSucceeded(e -> {
            dataList.setAll(task.getValue());
        });
        task.setOnFailed(e -> {
            AlertUtils.showError("Lỗi", "Không thể tải danh sách hóa đơn.");
        });
        
        Thread worker = new Thread(task, "hoa-don-search");
        worker.setDaemon(true);
        worker.start();
    }

    @FXML
    void handleRefresh(ActionEvent event) {
        txtSearch.clear();
        LocalDate today = LocalDate.now();
        dpFrom.setValue(today.minusYears(5));
        dpTo.setValue(today);
        handleSearch(null);
    }

    @FXML
    private void printInvoice(TraCuuHoaDonDto selected) {
        if (selected == null) {
            AlertUtils.showError("Lỗi", "Vui lòng chọn 1 hóa đơn để in!");
            return;
        }
        javafx.stage.FileChooser chooser = new javafx.stage.FileChooser();
        chooser.setTitle("Lưu bản in hóa đơn");
        chooser.getExtensionFilters().add(new javafx.stage.FileChooser.ExtensionFilter("PDF Files", "*.pdf"));
        chooser.setInitialFileName("HoaDon_" + selected.getMaHoaDon() + ".pdf");
        java.io.File output = chooser.showSaveDialog(tblHoaDon.getScene().getWindow());
        if (output == null) {
            return;
        }
        Task<Void> printTask = new Task<>() {
            @Override
            protected Void call() throws Exception {
                com.itextpdf.text.Document doc = new com.itextpdf.text.Document(com.itextpdf.text.PageSize.A4, 36, 36, 36, 36);
                com.itextpdf.text.pdf.PdfWriter.getInstance(doc, new java.io.FileOutputStream(output));
                doc.open();
                doc.add(new com.itextpdf.text.Paragraph("LE VITIM HOTEL - HOA DON"));
                doc.add(new com.itextpdf.text.Paragraph(" "));
                doc.add(new com.itextpdf.text.Paragraph("Ma hoa don: " + selected.getMaHoaDon()));
                doc.add(new com.itextpdf.text.Paragraph("Khach hang: " + selected.getTenKhachHang()));
                doc.add(new com.itextpdf.text.Paragraph("So dien thoai: " + selected.getSdt()));
                doc.add(new com.itextpdf.text.Paragraph("Ngay lap: " + (selected.getNgayLap() != null
                        ? selected.getNgayLap().toLocalDateTime().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"))
                        : "N/A")));
                doc.add(new com.itextpdf.text.Paragraph("Phuong thuc thanh toan: " + selected.getHinhThucThanhToan()));
                doc.add(new com.itextpdf.text.Paragraph("Tong tien: " + String.format("%,.0f VNĐ", selected.getTongTien())));
                doc.close();
                return null;
            }
        };
        printTask.setOnSucceeded(e -> AlertUtils.showInfo("Thành công", "Đã lưu file PDF tại:\n" + output.getAbsolutePath()));
        printTask.setOnFailed(e -> AlertUtils.showError("Lỗi", "Không thể in lại hóa đơn: " + printTask.getException().getMessage()));
        Thread worker = new Thread(printTask, "hoa-don-print");
        worker.setDaemon(true);
        worker.start();
    }

    private void showInvoiceDetailPopup(TraCuuHoaDonDto dto) {
        if (dto == null) {
            return;
        }

        Label title = new Label("Chi tiết hóa đơn");
        title.setStyle("-fx-font-size: 20px; -fx-font-weight: 800; -fx-text-fill: #1e293b;");

        GridPane grid = new GridPane();
        grid.setHgap(16);
        grid.setVgap(12);
        grid.setPadding(new Insets(8, 0, 8, 0));
        addDetailRow(grid, 0, "Mã hóa đơn", safe(dto.getMaHoaDon()));
        addDetailRow(grid, 1, "Khách hàng", safe(dto.getTenKhachHang()));
        addDetailRow(grid, 2, "SĐT", safe(dto.getSdt()));
        addDetailRow(grid, 3, "Ngày lập", formatDateTime(dto.getNgayLap()));
        addDetailRow(grid, 4, "Thanh toán", safe(dto.getHinhThucThanhToan()));
        addDetailRow(grid, 5, "Tổng tiền", String.format("%,.0f VNĐ", dto.getTongTien()));

        Button btnPrint = new Button("In hóa đơn");
        btnPrint.getStyleClass().add("primary-btn");
        btnPrint.setOnAction(e -> printInvoice(dto));
        HBox footer = new HBox();
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        footer.getChildren().addAll(spacer, btnPrint);

        VBox root = new VBox(14, title, new Separator(), grid, new Separator(), footer);
        root.setPadding(new Insets(18));
        root.setStyle("-fx-background-color: white; -fx-background-radius: 14; -fx-border-color: #e2e8f0; -fx-border-radius: 14;");

        Scene scene = new Scene(root, 500, 420);
        Stage popup = new Stage();
        popup.initModality(Modality.APPLICATION_MODAL);
        popup.initOwner(tblHoaDon.getScene().getWindow());
        popup.setTitle("Chi tiết hóa đơn");
        popup.setScene(scene);
        popup.showAndWait();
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

    private String formatDateTime(Timestamp ts) {
        if (ts == null) return "---";
        LocalDateTime dt = ts.toLocalDateTime();
        return dt.format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"));
    }
}

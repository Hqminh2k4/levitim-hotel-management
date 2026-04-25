package com.levitim.gui.thongke;

import com.levitim.service.ThongKeService;
import com.levitim.utils.AlertUtils;
import com.levitim.utils.SessionManager;
import com.levitim.config.AppDependencies;
import com.levitim.entity.TaiKhoan;
import javafx.concurrent.Task;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.stage.FileChooser;

import java.io.FileOutputStream;
import java.io.File;
import java.net.URL;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.List;
import java.util.ResourceBundle;
import java.util.concurrent.atomic.AtomicInteger;
import com.levitim.dao.CaLamDao;
import com.levitim.entity.CaLam;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

public class ThongKeController implements Initializable {

    @FXML private DatePicker dpFromDate, dpToDate, dpTimNgay;
    @FXML private ComboBox<String> cbCaLam;
    @FXML private Label lblDoanhThuCa, lblDoanhThuNgay;
    
    @FXML private TabPane tabContainer;
    @FXML private Tab tabTheoCa, tabTheoNgay, tabThoiGian, tabNhanVien, tabLoaiPhong, tabDichVu;
    @FXML private HBox filterBox;
    
    @FXML private LineChart<String, Number> lineChartThoiGian;
    @FXML private BarChart<String, Number> barChartNhanVien, barChartDichVu;
    @FXML private PieChart pieChartLoaiPhong;
    
    @FXML private Button btnImportExcel, btnExportExcel, btnExportPdf;
    @FXML private StackPane loadingOverlay;

    private ThongKeService thongKeService;
    private final AtomicInteger pendingTasks = new AtomicInteger(0);

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        thongKeService = new ThongKeService();
        setupRBAC();
        
        // Đổ dữ liệu Ca Làm từ Database (không hardcode)
        CaLamDao caLamDao = AppDependencies.caLamDao();
        List<CaLam> caLamList = caLamDao.findAllActive();
        for (CaLam cl : caLamList) {
            // Hiển thị tên ca hoặc format tùy chỉnh, ở đây ta lưu Format: "Mã Ca (Giờ - Giờ)"
            String display = cl.getMaCaLam() + " (" + cl.getGioNhanCa().toLocalTime() + " - " + cl.getGioKetCa().toLocalTime() + ")";
            cbCaLam.getItems().add(display);
        }
        if (!cbCaLam.getItems().isEmpty()) {
            cbCaLam.getSelectionModel().selectFirst();
        }

        LocalDate today = LocalDate.now();
        dpFromDate.setValue(today.minusYears(5));
        dpToDate.setValue(today);
        dpTimNgay.setValue(LocalDate.now());

        loadAllData();
    }

    private void setupRBAC() {
        TaiKhoan currentUser = SessionManager.getInstance().getCurrentUser();
        if (currentUser != null && "LeTan".equalsIgnoreCase(currentUser.getVaiTro())) {
            // Lễ tân chỉ xem Theo Ca, Theo Ngày. Không có Import/Export
            tabContainer.getTabs().removeAll(tabThoiGian, tabNhanVien, tabLoaiPhong, tabDichVu);
            filterBox.setVisible(false);
            filterBox.setManaged(false);
            
            btnImportExcel.setVisible(false);
            btnExportExcel.setVisible(false);
            btnExportPdf.setVisible(false);
        }
    }
    
    private void showLoading(boolean show) {
        loadingOverlay.setVisible(show);
    }

    private void loadAllData() {
        // Có thể filter all tabs nếu cần thiết. Hiện tại load khi ấn nút Filter hoặc load lần đầu.
        handleFilter(null);
        if (!cbCaLam.getItems().isEmpty()) {
            handleTraCuuTheoCa(null);
        }
        handleTraCuuTheoNgay(null);
    }

    @FXML
    void handleFilter(ActionEvent event) {
        if (dpFromDate.getValue() == null) {
            dpFromDate.setValue(LocalDate.now().minusYears(5));
        }
        if (dpToDate.getValue() == null) {
            dpToDate.setValue(LocalDate.now());
        }
        
        String from = dpFromDate.getValue().format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));
        String to = dpToDate.getValue().format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));
        
        showLoading(true);
        
        // Chạy đa luồng load biểu đồ
        Task<Map<String, Double>> thoiGianTask = thongKeService.getThoiGianChartTask(from, to);
        thoiGianTask.setOnSucceeded(e -> bindLineChart(lineChartThoiGian, thoiGianTask.getValue(), "Doanh thu"));
        
        Task<Map<String, Double>> nhanVienTask = thongKeService.getNhanVienChartTask(from, to);
        nhanVienTask.setOnSucceeded(e -> bindBarChart(barChartNhanVien, nhanVienTask.getValue(), "Doanh thu"));
        
        Task<Map<String, Double>> loaiPhongTask = thongKeService.getLoaiPhongChartTask(from, to);
        loaiPhongTask.setOnSucceeded(e -> bindPieChart(pieChartLoaiPhong, loaiPhongTask.getValue()));
        
        Task<Map<String, Double>> dichVuTask = thongKeService.getDichVuChartTask(from, to);
        dichVuTask.setOnSucceeded(e -> bindBarChart(barChartDichVu, dichVuTask.getValue(), "Doanh thu"));
        
        startManagedTask(thoiGianTask, "thong-ke-time");
        startManagedTask(nhanVienTask, "thong-ke-staff");
        startManagedTask(loaiPhongTask, "thong-ke-roomtype");
        startManagedTask(dichVuTask, "thong-ke-service");
    }

    @FXML
    void handleTraCuuTheoCa(ActionEvent event) {
        if (cbCaLam.getValue() == null) {
            AlertUtils.showError("Cảnh báo", "Vui lòng chọn ca làm việc!");
            return;
        }
        
        // Tách lấy mã ca (nằm trước dấu cách hoặc ngoặc)
        String selectedStr = cbCaLam.getValue();
        String maCa = selectedStr.split(" ")[0].trim();
        
        showLoading(true);
        Task<Double> task = thongKeService.getDoanhThuCaTask(maCa);
        task.setOnSucceeded(e -> {
            lblDoanhThuCa.setText(String.format("%,.0f VNĐ", task.getValue()));
            showLoading(false);
        });
        task.setOnFailed(e -> showLoading(false));
        Thread worker = new Thread(task, "thong-ke-shift");
        worker.setDaemon(true);
        worker.start();
    }

    @FXML
    void handleTraCuuTheoNgay(ActionEvent event) {
        if (dpTimNgay.getValue() == null) {
            AlertUtils.showError("Cảnh báo", "Vui lòng chọn ngày!");
            return;
        }
        String ngay = dpTimNgay.getValue().format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));
        
        showLoading(true);
        Task<Double> task = thongKeService.getDoanhThuNgayTask(ngay);
        task.setOnSucceeded(e -> {
            lblDoanhThuNgay.setText(String.format("%,.0f VNĐ", task.getValue()));
            showLoading(false);
        });
        task.setOnFailed(e -> showLoading(false));
        Thread worker = new Thread(task, "thong-ke-day");
        worker.setDaemon(true);
        worker.start();
    }

    @FXML
    void handleImportExcel(ActionEvent event) {
        FileChooser fc = new FileChooser();
        fc.setTitle("Chọn file Excel Thống kê");
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("Excel Files", "*.xlsx"));
        File file = fc.showOpenDialog(btnImportExcel.getScene().getWindow());
        if (file != null) {
            showLoading(true);
            Task<Map<String, Double>> task = thongKeService.processImportedExcelTask(file);
            task.setOnSucceeded(e -> {
                showLoading(false);
                Map<String, Double> data = task.getValue();
                // Override line chart data with imported data
                bindLineChart(lineChartThoiGian, data, "File Import");
                AlertUtils.showInfo("Thành công", "Đã nạp file Excel lên màn hình Thời Gian!");
                tabContainer.getSelectionModel().select(tabThoiGian);
            });
            task.setOnFailed(e -> {
                showLoading(false);
                task.getException().printStackTrace();
                AlertUtils.showError("Lỗi", "File sai định dạng hoặc lỗi đọc file.");
            });
            Thread worker = new Thread(task, "thong-ke-import");
            worker.setDaemon(true);
            worker.start();
        }
    }

    @FXML
    void handleExportExcel(ActionEvent event) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Lưu báo cáo Excel");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Excel Files", "*.xlsx"));
        chooser.setInitialFileName("BaoCao_ThongKe_" + LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE) + ".xlsx");
        File file = chooser.showSaveDialog(btnExportExcel.getScene().getWindow());
        if (file == null) return;

        Task<Void> task = new Task<>() {
            @Override
            protected Void call() throws Exception {
                try (Workbook workbook = new XSSFWorkbook()) {
                    writeSheet(workbook, "TheoThoiGian", getLineChartData(lineChartThoiGian));
                    writeSheet(workbook, "TheoNhanVien", getBarChartData(barChartNhanVien));
                    writeSheet(workbook, "TheoLoaiPhong", getPieChartData(pieChartLoaiPhong));
                    writeSheet(workbook, "TheoDichVu", getBarChartData(barChartDichVu));
                    try (FileOutputStream fos = new FileOutputStream(file)) {
                        workbook.write(fos);
                    }
                }
                return null;
            }
        };
        task.setOnSucceeded(e -> AlertUtils.showInfo("Thành công", "Đã xuất Excel tại:\n" + file.getAbsolutePath()));
        task.setOnFailed(e -> AlertUtils.showError("Lỗi", "Xuất Excel thất bại: " + task.getException().getMessage()));
        Thread worker = new Thread(task, "thong-ke-export-excel");
        worker.setDaemon(true);
        worker.start();
    }

    @FXML
    void handleExportPdf(ActionEvent event) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Lưu báo cáo PDF");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("PDF Files", "*.pdf"));
        chooser.setInitialFileName("BaoCao_ThongKe_" + LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE) + ".pdf");
        File file = chooser.showSaveDialog(btnExportPdf.getScene().getWindow());
        if (file == null) return;

        Task<Void> task = new Task<>() {
            @Override
            protected Void call() throws Exception {
                com.itextpdf.text.Document doc = new com.itextpdf.text.Document(com.itextpdf.text.PageSize.A4, 36, 36, 36, 36);
                com.itextpdf.text.pdf.PdfWriter.getInstance(doc, new FileOutputStream(file));
                doc.open();
                doc.add(new com.itextpdf.text.Paragraph("LE VITIM HOTEL - BAO CAO THONG KE"));
                doc.add(new com.itextpdf.text.Paragraph("Tu ngay: " + dpFromDate.getValue() + " | Den ngay: " + dpToDate.getValue()));
                doc.add(new com.itextpdf.text.Paragraph(" "));
                appendMapSection(doc, "Doanh thu theo thoi gian", getLineChartData(lineChartThoiGian));
                appendMapSection(doc, "Doanh thu theo nhan vien", getBarChartData(barChartNhanVien));
                appendMapSection(doc, "Doanh thu theo loai phong", getPieChartData(pieChartLoaiPhong));
                appendMapSection(doc, "Doanh thu theo dich vu", getBarChartData(barChartDichVu));
                doc.close();
                return null;
            }
        };
        task.setOnSucceeded(e -> AlertUtils.showInfo("Thành công", "Đã xuất PDF tại:\n" + file.getAbsolutePath()));
        task.setOnFailed(e -> AlertUtils.showError("Lỗi", "Xuất PDF thất bại: " + task.getException().getMessage()));
        Thread worker = new Thread(task, "thong-ke-export-pdf");
        worker.setDaemon(true);
        worker.start();
    }

    // --- Helpers
    private void bindLineChart(LineChart<String, Number> chart, Map<String, Double> data, String name) {
        chart.getData().clear();
        XYChart.Series<String, Number> series = new XYChart.Series<>();
        series.setName(name);
        for(Map.Entry<String, Double> entry : data.entrySet()){
            series.getData().add(new XYChart.Data<>(entry.getKey(), entry.getValue()));
        }
        chart.getData().add(series);
    }
    private void bindBarChart(BarChart<String, Number> chart, Map<String, Double> data, String name) {
        chart.getData().clear();
        XYChart.Series<String, Number> series = new XYChart.Series<>();
        series.setName(name);
        for(Map.Entry<String, Double> entry : data.entrySet()){
            series.getData().add(new XYChart.Data<>(entry.getKey(), entry.getValue()));
        }
        chart.getData().add(series);
    }
    private void bindPieChart(PieChart chart, Map<String, Double> data) {
        chart.getData().clear();
        for(Map.Entry<String, Double> entry : data.entrySet()){
            chart.getData().add(new PieChart.Data(entry.getKey() + " ("+String.format("%,.0f", entry.getValue())+")", entry.getValue()));
        }
    }

    private void startManagedTask(Task<?> task, String threadName) {
        pendingTasks.incrementAndGet();
        task.setOnSucceeded(e -> finishManagedTask());
        task.setOnFailed(e -> {
            finishManagedTask();
            AlertUtils.showError("Lỗi", "Không thể tải dữ liệu thống kê: " + task.getException().getMessage());
        });
        Thread worker = new Thread(task, threadName);
        worker.setDaemon(true);
        worker.start();
    }

    private void finishManagedTask() {
        if (pendingTasks.decrementAndGet() <= 0) {
            pendingTasks.set(0);
            showLoading(false);
        }
    }

    private Map<String, Double> getLineChartData(LineChart<String, Number> chart) {
        Map<String, Double> data = new LinkedHashMap<>();
        if (chart.getData().isEmpty()) return data;
        for (XYChart.Data<String, Number> item : chart.getData().get(0).getData()) {
            data.put(item.getXValue(), item.getYValue().doubleValue());
        }
        return data;
    }

    private Map<String, Double> getBarChartData(BarChart<String, Number> chart) {
        Map<String, Double> data = new LinkedHashMap<>();
        if (chart.getData().isEmpty()) return data;
        for (XYChart.Data<String, Number> item : chart.getData().get(0).getData()) {
            data.put(item.getXValue(), item.getYValue().doubleValue());
        }
        return data;
    }

    private Map<String, Double> getPieChartData(PieChart chart) {
        Map<String, Double> data = new LinkedHashMap<>();
        for (PieChart.Data item : chart.getData()) {
            data.put(item.getName(), item.getPieValue());
        }
        return data;
    }

    private void writeSheet(Workbook workbook, String sheetName, Map<String, Double> data) {
        Sheet sheet = workbook.createSheet(sheetName);
        Row header = sheet.createRow(0);
        header.createCell(0).setCellValue("HangMuc");
        header.createCell(1).setCellValue("GiaTri");
        int rowNum = 1;
        for (Map.Entry<String, Double> entry : data.entrySet()) {
            Row row = sheet.createRow(rowNum++);
            row.createCell(0).setCellValue(entry.getKey());
            row.createCell(1).setCellValue(entry.getValue());
        }
        sheet.autoSizeColumn(0);
        sheet.autoSizeColumn(1);
    }

    private void appendMapSection(com.itextpdf.text.Document doc, String title, Map<String, Double> data)
            throws com.itextpdf.text.DocumentException {
        doc.add(new com.itextpdf.text.Paragraph(title));
        if (data.isEmpty()) {
            doc.add(new com.itextpdf.text.Paragraph("- Khong co du lieu"));
            doc.add(new com.itextpdf.text.Paragraph(" "));
            return;
        }
        for (Map.Entry<String, Double> entry : data.entrySet()) {
            doc.add(new com.itextpdf.text.Paragraph("- " + entry.getKey() + ": " + String.format("%,.0f VNĐ", entry.getValue())));
        }
        doc.add(new com.itextpdf.text.Paragraph(" "));
    }
}

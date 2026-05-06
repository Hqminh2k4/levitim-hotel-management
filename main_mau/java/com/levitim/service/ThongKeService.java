package com.levitim.service;

import com.levitim.config.AppDependencies;
import com.levitim.dao.ThongKeDao;
import javafx.concurrent.Task;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.File;
import java.io.FileInputStream;
import java.util.LinkedHashMap;
import java.util.Map;

public class ThongKeService {

    private final ThongKeDao thongKeDao;

    public ThongKeService() {
        this(AppDependencies.thongKeDao());
    }

    public ThongKeService(ThongKeDao thongKeDao) {
        this.thongKeDao = thongKeDao;
    }

    public Task<Double> getDoanhThuCaTask(String maCaLam) {
        return new Task<>() {
            @Override
            protected Double call() throws Exception {
                return thongKeDao.getDoanhThuTheoCa(maCaLam);
            }
        };
    }

    public Task<Double> getDoanhThuNgayTask(String yyyyMMdd) {
        return new Task<>() {
            @Override
            protected Double call() throws Exception {
                return thongKeDao.getDoanhThuTheoNgay(yyyyMMdd);
            }
        };
    }

    // Các hàm trả về biểu đồ
    public Task<Map<String, Double>> getThoiGianChartTask(String from, String to) {
        return new Task<>() {
            @Override
            protected Map<String, Double> call() throws Exception {
                return thongKeDao.getDoanhThuTheoThoiGian(from, to);
            }
        };
    }

    public Task<Map<String, Double>> getNhanVienChartTask(String from, String to) {
        return new Task<>() {
            @Override
            protected Map<String, Double> call() throws Exception {
                return thongKeDao.getDoanhThuTheoNhanVien(from, to);
            }
        };
    }

    public Task<Map<String, Double>> getLoaiPhongChartTask(String from, String to) {
        return new Task<>() {
            @Override
            protected Map<String, Double> call() throws Exception {
                return thongKeDao.getDoanhThuTheoLoaiPhong(from, to);
            }
        };
    }

    public Task<Map<String, Double>> getDichVuChartTask(String from, String to) {
        return new Task<>() {
            @Override
            protected Map<String, Double> call() throws Exception {
                return thongKeDao.getDoanhThuTheoDichVu(from, to);
            }
        };
    }

    // Import file Excel thống kê bên ngoài vào
    // Yêu cầu: đọc 2 column (Category, Value) đơn giản tạo biểu đồ mới
    public Task<Map<String, Double>> processImportedExcelTask(File file) {
        return new Task<>() {
            @Override
            protected Map<String, Double> call() throws Exception {
                Map<String, Double> data = new LinkedHashMap<>();
                try (FileInputStream fis = new FileInputStream(file);
                     Workbook workbook = new XSSFWorkbook(fis)) {
                    
                    Sheet sheet = workbook.getSheetAt(0); // Lấy sheet đầu
                    // Format: Column A: Tên (String), Column B: Doanh Thu (Number)
                    // Bỏ qua dòng header
                    boolean isHeader = true;
                    for (Row row : sheet) {
                        if (isHeader) { isHeader = false; continue; }
                        Cell cellCategory = row.getCell(0);
                        Cell cellValue = row.getCell(1);
                        if (cellCategory != null && cellValue != null) {
                            String key = cellCategory.getStringCellValue();
                            double val = 0;
                            if(cellValue.getCellType() == CellType.NUMERIC) {
                                val = cellValue.getNumericCellValue();
                            } else if (cellValue.getCellType() == CellType.STRING) {
                                try {
                                    val = Double.parseDouble(cellValue.getStringCellValue());
                                } catch(Exception e) {}
                            }
                            data.put(key, val);
                        }
                    }
                }
                return data;
            }
        };
    }
}

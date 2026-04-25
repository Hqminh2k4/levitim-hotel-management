package com.levitim.gui.khachhang;

import com.levitim.config.AppDependencies;
import com.levitim.dao.KhachHangDao;
import com.levitim.entity.KhachHang;
import com.levitim.utils.AlertUtils;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.StackPane;

import java.util.List;
import java.util.stream.Collectors;

public class KhachHangController {

    public static KhachHang lastAddedCustomer = null;
    public static String lastAddedCustomerPhone = null;
    public static boolean autoOpenAddCustomerModal = false;

    @FXML
    private TableView<KhachHang> tableCustomer;
    @FXML
    private TableColumn<KhachHang, String> colID, colName, colPhone, colCCCD, colNationality;
    @FXML
    private TableColumn<KhachHang, Boolean> colGender;
    @FXML
    private TextField txtSearch, txtMaKH, txtHoTen, txtSoDienThoai, txtCCCD, txtQuocTich, txtDiaChi;
    @FXML
    private ComboBox<String> cbxGioiTinh;
    @FXML
    private StackPane overlayModal;
    @FXML
    private Label lblModalTitle;

    private KhachHangDao khDAO = AppDependencies.khachHangDao();
    private ObservableList<KhachHang> masterData = FXCollections.observableArrayList();

    @FXML
    public void initialize() {
        // Setup table columns
        colID.setCellValueFactory(new PropertyValueFactory<>("maKH"));
        colName.setCellValueFactory(new PropertyValueFactory<>("hoTenKH"));
        colPhone.setCellValueFactory(new PropertyValueFactory<>("soDienThoai"));
        colCCCD.setCellValueFactory(new PropertyValueFactory<>("cccd"));
        colNationality.setCellValueFactory(new PropertyValueFactory<>("quocTich"));

        // Custom Gender Column
        colGender.setCellValueFactory(new PropertyValueFactory<>("gioiTinh"));
        colGender.setCellFactory(column -> new TableCell<KhachHang, Boolean>() {
            @Override
            protected void updateItem(Boolean item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else {
                    setText(item ? "Nam" : "Nữ");
                }
            }
        });

        // Init ComboBox
        cbxGioiTinh.setItems(FXCollections.observableArrayList("Nam", "Nữ"));
        cbxGioiTinh.setValue("Nam");

        loadCustomerData();

        if (autoOpenAddCustomerModal) {
            autoOpenAddCustomerModal = false;
            showAddCustomerModal();
        }
    }

    @FXML
    public void loadCustomerData() {
        List<KhachHang> list = khDAO.findAll();
        masterData.setAll(list);
        tableCustomer.setItems(masterData);
    }

    @FXML
    public void handleSearch() {
        String key = txtSearch.getText().toLowerCase().trim();
        if (key.isEmpty()) {
            tableCustomer.setItems(masterData);
            return;
        }

        ObservableList<KhachHang> filteredList = masterData.stream()
                .filter(kh -> kh.getSoDienThoai().contains(key) || kh.getHoTenKH().toLowerCase().contains(key))
                .collect(Collectors.toCollection(FXCollections::observableArrayList));

        tableCustomer.setItems(filteredList);
    }

    @FXML
    public void showAddCustomerModal() {
        lblModalTitle.setText("THÊM KHÁCH HÀNG MỚI");
        txtMaKH.setText(khDAO.generateNextMaKH());
        txtHoTen.clear();
        txtSoDienThoai.clear();
        txtCCCD.clear();
        txtQuocTich.setText("Việt Nam");
        txtDiaChi.clear();
        cbxGioiTinh.setValue("Nam");

        overlayModal.setVisible(true);
    }

    @FXML
    public void closeModal() {
        overlayModal.setVisible(false);
    }

    @FXML
    public void handleSaveCustomer() {
        // Validation
        String name = txtHoTen.getText().trim();
        String phone = txtSoDienThoai.getText().trim();
        String cccd = txtCCCD.getText().trim();

        if (name.isEmpty() || phone.isEmpty() || cccd.isEmpty()) {
            AlertUtils.showError("Lỗi nhập liệu", "Vui lòng điền đầy đủ các thông tin bắt buộc (*)");
            return;
        }

        // Validate SĐT: 10 chữ số
        if (!phone.matches("^\\d{10}$")) {
            AlertUtils.showError("Lỗi định dạng", "Số điện thoại không hợp lệ! Vui lòng nhập đúng 10 chữ số.");
            return;
        }

        // Validate CCCD: 12 chữ số
        if (!cccd.matches("^\\d{12}$")) {
            AlertUtils.showError("Lỗi định dạng", "CCCD không hợp lệ! Vui lòng nhập đúng 12 chữ số.");
            return;
        }

        KhachHang kh = new KhachHang();
        kh.setMaKH(txtMaKH.getText());
        kh.setHoTenKH(name);
        kh.setSoDienThoai(phone);
        kh.setCccd(cccd);
        kh.setQuocTich(txtQuocTich.getText().trim());
        kh.setDiaChi(txtDiaChi.getText().trim());
        kh.setGioiTinh(cbxGioiTinh.getValue().equals("Nam"));

        boolean success = khDAO.add(kh);
        if (success) {
            lastAddedCustomer = kh; // Lưu lại để PhieuDatPhongController nhặt
            lastAddedCustomerPhone = kh.getSoDienThoai();
            AlertUtils.showInfo("Thành công", "Đã lưu thông tin khách hàng: " + name);
            closeModal();
            loadCustomerData();

            // Nếu đang trong luồng đặt phòng hoặc check-in -> Tự quay lại tab lịch đặt phòng
            if (com.levitim.gui.phieudatphong.PhieuDatPhongController.isReturningFromCustomer
                    || com.levitim.gui.phieudatphong.PhieuDatPhongController.isReturningFromCustomerForCheckin) {
                try {
                    javafx.scene.Scene scene = txtMaKH.getScene();
                    javafx.scene.control.Button btnBooking = (javafx.scene.control.Button) scene.lookup("#btnBooking");
                    if (btnBooking != null) {
                        btnBooking.fire();
                    }
                } catch (Exception e) {
                    // Fallback nếu không tìm thấy nút
                }
            }
        } else {
            AlertUtils.showError("Thất bại", "Không thể lưu khách hàng. Có thể SĐT hoặc CCCD bị trùng lặp!");
        }
    }
}

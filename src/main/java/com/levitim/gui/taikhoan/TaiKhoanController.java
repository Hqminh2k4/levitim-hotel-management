package com.levitim.gui.taikhoan;

import com.levitim.config.AppDependencies;
import com.levitim.dao.NhanVienDao;
import com.levitim.dao.TaiKhoanDao;
import com.levitim.entity.NhanVien;
import com.levitim.entity.TaiKhoan;
import com.levitim.utils.AlertUtils;
import com.levitim.utils.PasswordUtils;
import com.levitim.utils.SessionManager;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

import java.time.format.DateTimeFormatter;

public class TaiKhoanController {

    @FXML private TextField txtMaNV, txtHoTen, txtSĐT, txtEmail, txtChucVu, txtCCCD;
    @FXML private PasswordField txtOldPass, txtNewPass, txtConfirmPass;

    private NhanVienDao nvDAO = AppDependencies.nhanVienDao();
    private TaiKhoanDao tkDAO = AppDependencies.taiKhoanDao();
    private TaiKhoan currentTk;

    @FXML
    public void initialize() {
        currentTk = SessionManager.getInstance().getCurrentUser();
        if (currentTk != null) {
            loadProfileData();
        }
    }

    private void loadProfileData() {
        NhanVien nv = nvDAO.findById(currentTk.getMaNhanVien());
        if (nv != null) {
            txtMaNV.setText(nv.getMaNhanVien());
            txtHoTen.setText(nv.getHoTenNhanVien());
            txtSĐT.setText(nv.getSoDienThoai());
            txtEmail.setText(nv.getEmail());
            txtChucVu.setText(nv.getChucVu());
            txtCCCD.setText(nv.getCccd());
        }
    }

    @FXML
    public void handleChangePassword(ActionEvent event) {
        String oldPass = txtOldPass.getText();
        String newPass = txtNewPass.getText();
        String confirmPass = txtConfirmPass.getText();

        if (oldPass.isEmpty() || newPass.isEmpty() || confirmPass.isEmpty()) {
            AlertUtils.showError("Lỗi", "Vui lòng nhập đầy đủ các trường mật khẩu!");
            return;
        }

        // 1. Kiểm tra mật khẩu cũ (dùng BCrypt)
        if (!PasswordUtils.checkPassword(oldPass, currentTk.getMatKhau())) {
            AlertUtils.showError("Lỗi", "Mật khẩu hiện tại không chính xác!");
            return;
        }

        // 2. Kiểm tra mật khẩu mới trùng khớp
        if (!newPass.equals(confirmPass)) {
            AlertUtils.showError("Lỗi", "Mật khẩu mới và xác nhận không trùng khớp!");
            return;
        }
        
        if (newPass.length() < 6) {
            AlertUtils.showError("Lỗi", "Mật khẩu mới phải có ít nhất 6 ký tự!");
            return;
        }

        // 3. Cập nhật (Việc băm mật khẩu hiện đã được xử lý tự động trong TaiKhoanDaoImpl)
        boolean success = tkDAO.updatePassword(currentTk.getTenDangNhap(), newPass);

        if (success) {
            // Cập nhật lại mật khẩu trong session hiện tại để khớp cho lần đổi tiếp theo
            // Ghi chú: DAO đã băm và lưu vào DB, ở đây ta băm lại để đồng bộ biến local
            currentTk.setMatKhau(PasswordUtils.hashPassword(newPass));
            
            AlertUtils.showInfo("Thành công", "Mật khẩu của bạn đã được thay đổi thành công!");
            clearPassFields();
        } else {
            AlertUtils.showError("Lỗi", "Có lỗi xảy ra khi cập nhật mật khẩu. Vui lòng thử lại!");
        }
    }

    private void clearPassFields() {
        txtOldPass.clear();
        txtNewPass.clear();
        txtConfirmPass.clear();
    }
}

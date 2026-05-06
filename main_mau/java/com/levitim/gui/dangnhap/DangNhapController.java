package com.levitim.gui.dangnhap;

import com.levitim.config.AppDependencies;
import com.levitim.dao.NhanVienDao;
import com.levitim.dao.TaiKhoanDao;
import com.levitim.entity.NhanVien;
import com.levitim.entity.TaiKhoan;
import com.levitim.service.XacThucService;
import com.levitim.utils.AlertUtils;
import com.levitim.utils.SessionManager;
import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.control.CheckBox;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.AnchorPane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.util.Random;

public class DangNhapController {

    // Nút Back
    @FXML private Button btnBack;
    
    // Tiêu đề động
    @FXML private Label lblTitle;

    // Các vùng Form
    @FXML private VBox paneLogin;
    @FXML private VBox paneForgotPass;
    @FXML private VBox paneOtp;
    @FXML private VBox paneResetPass;
    @FXML private AnchorPane rightPane;
    
    // Thuộc tính Form Đăng Nhập
    @FXML private TextField txtUsername;
    @FXML private PasswordField txtPassword;
    @FXML private TextField txtPasswordVisible;
    @FXML private Label lblEyeIcon;
    @FXML private CheckBox chkRemember;
    @FXML private Button btnLogin;
    @FXML private StackPane loginLoadingOverlay;
    @FXML private Label lblLoginLoadingStatus;
    @FXML private Label lblLoginGreeting;
    
    private boolean isPasswordVisible = false;
    
    // Thuộc tính Form Quên Mật Khẩu
    @FXML private TextField txtForgotEmail;
    @FXML private Button btnSendOtp; // Nút để vô hiệu hóa lúc gửi
    
    // OTP Fields
    @FXML private TextField txtOtp1, txtOtp2, txtOtp3, txtOtp4, txtOtp5, txtOtp6;
    @FXML private Label lblOtpMessage; // Label thông báo OTP mượt mà
    
    // Thuộc tính Đổi Mật Khẩu Mới
    @FXML private PasswordField txtNewPassword;
    @FXML private PasswordField txtConfirmPassword;

    // Biến lưu trữ trạng thái hiện tại
    private VBox currentPane;
    private VBox previousPane;
    private XacThucService authService;
    private TaiKhoanDao taiKhoanDAO;
    private NhanVienDao nhanVienDAO;
    
    // Lưu tạm thời thông tin reset
    private String currentResetUsername = null;
    private String generatedOtp = null;

    public void initialize() {
        authService = new XacThucService();
        taiKhoanDAO = AppDependencies.taiKhoanDao();
        nhanVienDAO = AppDependencies.nhanVienDao();
        
        // Đồng bộ chữ giữa ô pass ẩn và pass hiện
        if(txtPassword != null && txtPasswordVisible != null) {
            txtPassword.textProperty().bindBidirectional(txtPasswordVisible.textProperty());
        }
        
        txtPassword.setOnAction(e -> handleLogin(new ActionEvent()));
        currentPane = paneLogin; // Mặc định
        
        // Setup hiệu ứng trượt tự động cho 6 ô OTP
        setupOtpLogic();
        
        // Load thông tin mail từ cấu hình
        try (java.io.InputStream input = getClass().getClassLoader().getResourceAsStream("application.properties")) {
            java.util.Properties prop = new java.util.Properties();
            if (input != null) {
                prop.load(input);
                com.levitim.utils.EmailUtils.configureCredentials(prop.getProperty("mail.username"), prop.getProperty("mail.password"));
            }
        } catch (java.io.IOException ex) {
            System.err.println("Không load được thông tin mail.");
        }
        
        // Gọi hàm cấu hình Preferences sau khi khởi tạo form
        loadSavedCredentials();
    }
    
    // Đọc thông tin đã lưu từ Session Cục bộ Windows
    private void loadSavedCredentials() {
        java.util.prefs.Preferences prefs = java.util.prefs.Preferences.userNodeForPackage(DangNhapController.class);
        String savedUser = prefs.get("saved_username", "");
        String savedPass = prefs.get("saved_password", "");
        if (!savedUser.isEmpty() && !savedPass.isEmpty()) {
            txtUsername.setText(savedUser);
            txtPassword.setText(savedPass);
            if(txtPasswordVisible != null) txtPasswordVisible.setText(savedPass);
            if(chkRemember != null) chkRemember.setSelected(true);
        }
    }
    
    private void setupOtpLogic() {
        TextField[] otpFields = {txtOtp1, txtOtp2, txtOtp3, txtOtp4, txtOtp5, txtOtp6};
        for (int i = 0; i < otpFields.length; i++) {
            final int index = i;
            TextField field = otpFields[i];
            
            // Xóa rác, chỉ nhận 1 số
            field.textProperty().addListener((obs, oldVal, newVal) -> {
                if (!newVal.matches("\\d*")) {
                    field.setText(newVal.replaceAll("[^\\d]", "")); 
                }
                if (field.getText().length() > 1) {
                    field.setText(field.getText().substring(0, 1));
                } else if (field.getText().length() == 1) {
                    // Tự chạy sang ô tiếp theo
                    if (index < otpFields.length - 1) {
                        otpFields[index + 1].requestFocus();
                    } else if (index == otpFields.length - 1) {
                        // Nhập xong ô cuối cùng -> TỰ ĐỘNG XÁC NHẬN NGAY & LUÔN!
                        // Tránh lỗi đụng độ bộ nhớ Event bằng Platform.runLater
                        Platform.runLater(() -> handleVerifyOtp(null));
                    }
                }
            });
            
            // Tự lùi về ô trước nếu nhấn nút Xóa (Backspace)
            field.setOnKeyPressed(e -> {
                if (e.getCode() == KeyCode.BACK_SPACE && field.getText().isEmpty()) {
                    if (index > 0) {
                        otpFields[index - 1].requestFocus();
                    }
                }
            });
        }
    }

    // --- NAVIGATION LOGIC ---
    private void switchPane(VBox newPane, String title, boolean showBackBtn) {
        paneLogin.setVisible(false);
        paneForgotPass.setVisible(false);
        paneOtp.setVisible(false);
        paneResetPass.setVisible(false);
        
        newPane.setVisible(true);
        lblTitle.setText(title);
        btnBack.setVisible(showBackBtn);
        
        previousPane = currentPane;
        currentPane = newPane;
    }
    
    @FXML
    public void handleBack(ActionEvent event) {
        if (currentPane == paneForgotPass) showLoginForm(event);
        else if (currentPane == paneOtp) showForgotPassForm(event);
        else if (currentPane == paneResetPass) showOtpForm(event);
    }

    @FXML
    public void showLoginForm(ActionEvent event) { switchPane(paneLogin, "ĐĂNG NHẬP", false); }

    @FXML
    public void showForgotPassForm(ActionEvent event) { switchPane(paneForgotPass, "QUÊN MẬT KHẨU", true); }

    @FXML
    public void showOtpForm(ActionEvent event) { switchPane(paneOtp, "QUÊN MẬT KHẨU", true); }

    @FXML
    public void showResetPassForm(ActionEvent event) { switchPane(paneResetPass, "QUÊN MẬT KHẨU", true); }

    // --- LOGIC AUTH VÀ QUÊN MẬT KHẨU ---
    @FXML
    public void handleLogin(ActionEvent event) {
        String username = txtUsername.getText();
        String password = isPasswordVisible ? txtPasswordVisible.getText() : txtPassword.getText();
        btnLogin.setDisable(true);
        btnLogin.setText("Đang xử lý...");

        java.util.concurrent.CompletableFuture
                .supplyAsync(() -> authService.authenticate(username, password))
                .thenAccept(taiKhoan -> Platform.runLater(() -> {
                    try {
                        SessionManager.getInstance().setCurrentUser(taiKhoan);
                        saveRememberCredentials(username, password);
                        showSuccessPopup(taiKhoan);
                    } catch (Exception ex) {
                        AlertUtils.showError("Lỗi Đăng Nhập", ex.getMessage());
                        btnLogin.setDisable(false);
                        btnLogin.setText("Đăng nhập");
                    }
                }))
                .exceptionally(ex -> {
                    Platform.runLater(() -> {
                        hideSuccessPopup();
                        String message = ex.getCause() != null ? ex.getCause().getMessage() : ex.getMessage();
                        AlertUtils.showError("Lỗi Đăng Nhập", message);
                        btnLogin.setDisable(false);
                        btnLogin.setText("Đăng nhập");
                    });
                    return null;
                });
    }

    @FXML
    private void handleContinueAfterSuccess(ActionEvent event) {
        try {
            com.levitim.app.MainApp.setRoot("/fxml/dang_nhap_loading.fxml", "LeViTim Hotel - Đăng nhập", 1366, 768);
        } catch (Exception ex) {
            hideSuccessPopup();
            AlertUtils.showError("Lỗi tải màn hình", ex.getMessage());
            btnLogin.setDisable(false);
            btnLogin.setText("Đăng nhập");
        }
    }

    private void saveRememberCredentials(String username, String password) {
        java.util.prefs.Preferences prefs = java.util.prefs.Preferences.userNodeForPackage(DangNhapController.class);
        if (chkRemember != null && chkRemember.isSelected()) {
            prefs.put("saved_username", username);
            prefs.put("saved_password", password);
        } else {
            prefs.remove("saved_username");
            prefs.remove("saved_password");
        }
    }

    private void showSuccessPopup(TaiKhoan taiKhoan) {
        if (lblLoginLoadingStatus != null) {
            lblLoginLoadingStatus.setText("Đăng nhập thành công");
        }
        if (lblLoginGreeting != null) {
            lblLoginGreeting.setText("Xin chào " + toVietnameseRole(taiKhoan.getVaiTro()) + " " + resolveDisplayName(taiKhoan));
        }
        if (loginLoadingOverlay != null) {
            loginLoadingOverlay.setManaged(true);
            loginLoadingOverlay.setVisible(true);
        }
    }

    private void hideSuccessPopup() {
        if (loginLoadingOverlay != null) {
            loginLoadingOverlay.setVisible(false);
            loginLoadingOverlay.setManaged(false);
        }
    }

    private String resolveDisplayName(TaiKhoan taiKhoan) {
        if (taiKhoan == null) return "Nhân viên";
        try {
            if (taiKhoan.getMaNhanVien() != null && !taiKhoan.getMaNhanVien().isBlank()) {
                NhanVien nv = nhanVienDAO.findById(taiKhoan.getMaNhanVien());
                if (nv != null && nv.getHoTenNhanVien() != null && !nv.getHoTenNhanVien().isBlank()) {
                    return nv.getHoTenNhanVien();
                }
            }
        } catch (Exception ignored) {
        }
        return (taiKhoan.getTenDangNhap() != null && !taiKhoan.getTenDangNhap().isBlank())
                ? taiKhoan.getTenDangNhap()
                : "Nhân viên";
    }

    private String toVietnameseRole(String role) {
        if (role == null || role.isBlank()) return "Nhân viên";
        String key = role.trim().toLowerCase();
        return switch (key) {
            case "quanly", "manager", "admin" -> "Quản lý";
            case "letan", "receptionist" -> "Lễ tân";
            case "nhanvien", "staff" -> "Nhân viên";
            default -> "Nhân viên";
        };
    }

    // ============================================
    // HIỂN THỊ / ẨN MẬT KHẨU
    // ============================================
    @FXML
    public void togglePasswordVisibility() {
        isPasswordVisible = !isPasswordVisible;
        if (isPasswordVisible) {
            txtPasswordVisible.setVisible(true);
            txtPasswordVisible.setManaged(true);
            txtPassword.setVisible(false);
            txtPassword.setManaged(false);
            lblEyeIcon.setStyle("-fx-text-fill: #10b981;"); // Màu xanh bật
        } else {
            txtPasswordVisible.setVisible(false);
            txtPasswordVisible.setManaged(false);
            txtPassword.setVisible(true);
            txtPassword.setManaged(true);
            lblEyeIcon.setStyle(""); // Trở về mặc định xám
        }
    }

    @FXML
    public void handleSendOtp(ActionEvent event) {
        String input = txtForgotEmail.getText();
        if (input == null || input.trim().isEmpty()) {
            AlertUtils.showError("Lỗi", "Vui lòng nhập Email!");
            return;
        }
        
        TaiKhoan tk = taiKhoanDAO.findByEmail(input);
        if (tk == null) {
            AlertUtils.showError("Lỗi", "Không tìm thấy tài khoản nhân viên nào khớp với Email này!");
            return;
        }
        
        // Sinh OTP ngẫu nhiên 6 số
        generatedOtp = String.format("%06d", new Random().nextInt(999999));
        currentResetUsername = tk.getTenDangNhap(); // Vẫn phải lấy User để lát nữa Update Password mượt mà
        
        // Vô hiệu hóa nút trong khi đợi Giao thức SMTP chạy
        if (btnSendOtp != null) {
            btnSendOtp.setDisable(true);
            btnSendOtp.setText("Đang gửi mail...");
        }
        
        // Đẩy tiến trình gọi Mail sang một Luồng ẩn (Backgound Thread) để cấm JavaFX bị treo
        java.util.concurrent.CompletableFuture.runAsync(() -> {
            try {
                com.levitim.utils.EmailUtils.sendOtpEmail(input, generatedOtp);
                
                // Trả kết quả về UI Thread chính
                Platform.runLater(() -> {
                    if (btnSendOtp != null) {
                        btnSendOtp.setDisable(false);
                        btnSendOtp.setText("Gửi mã OTP");
                    }
                    
                    TextField[] otpFields = {txtOtp1, txtOtp2, txtOtp3, txtOtp4, txtOtp5, txtOtp6};
                    for (TextField f : otpFields) f.clear();
                    
                    // Che bớt email để bảo mật
                    String maskedEmail = maskEmail(input);
                    if (lblOtpMessage != null) {
                        lblOtpMessage.setText("Mã bảo mật 6 số đã được gửi đến " + maskedEmail + "\nVui lòng kiểm tra hộp thư đến (hoặc Spam).");
                    }
                    
                    // Bỏ Pop-up rác đi, chỉ hiện màn hình OTP cực ngầu
                    showOtpForm(event);
                    txtOtp1.requestFocus();
                });
                
            } catch (Exception e) {
                Platform.runLater(() -> {
                    if (btnSendOtp != null) {
                        btnSendOtp.setDisable(false);
                        btnSendOtp.setText("Gửi mã OTP");
                    }
                    AlertUtils.showError("Lỗi Máy Chủ Gửi Thư", "Chưa cấu hình Gmail App Password hoặc lỗi mạng!\nChi tiết: " + e.getMessage());
                });
            }
        });
    }
    
    @FXML
    public void handleVerifyOtp(ActionEvent event) {
        String enteredOtp = txtOtp1.getText() + txtOtp2.getText() + txtOtp3.getText() + 
                            txtOtp4.getText() + txtOtp5.getText() + txtOtp6.getText();
                            
        if (enteredOtp.length() < 6) {
            AlertUtils.showError("Lỗi", "Vui lòng nhập đủ 6 số OTP.");
            return;
        }
        
        if (enteredOtp.equals(generatedOtp)) {
            showResetPassForm(event);
        } else {
            AlertUtils.showError("Lỗi OTP", "Mã OTP không chính xác. Vui lòng kiểm tra lại!");
        }
    }
    
    @FXML
    public void handleResendOtp(ActionEvent event) {
        handleSendOtp(event); // Tái sử dụng logic gửi lại
    }
    
    @FXML
    public void handleResetPassword(ActionEvent event) {
        String newPass = txtNewPassword.getText();
        String confPass = txtConfirmPassword.getText();
        
        if (newPass.isEmpty() || newPass.length() < 3) {
            AlertUtils.showError("Lỗi", "Mật khẩu quá ngắn, yêu cầu ít nhất 3 ký tự.");
            return;
        }
        
        if (!newPass.equals(confPass)) {
            AlertUtils.showError("Lỗi", "Mật khẩu nhập lại không khớp!");
            return;
        }
        
        // Gọi DAO lưu thẳng vào cơ sở dữ liệu
        boolean success = taiKhoanDAO.updatePassword(currentResetUsername, newPass);
        if (success) {
            AlertUtils.showInfo("Thành công", "Mật khẩu của bạn đã được thay đổi. \nVui lòng đăng nhập lại bằng mật khẩu mới dài.");
            
            // Trượt về Form Đăng nhập và tự điền luôn User
            txtUsername.setText(currentResetUsername);
            txtPassword.clear();
            showLoginForm(event);
            
        } else {
            AlertUtils.showError("Lỗi hệ thống", "Có lỗi xảy ra khi đổi mật khẩu.");
        }
    }
    
    // Hàm phụ trợ tạo chuỗi bảo mật Email (vd: roo***@gmail.com)
    private String maskEmail(String email) {
        try {
            String[] parts = email.split("@");
            if(parts.length == 2) {
                String name = parts[0];
                if(name.length() > 3) {
                    return name.substring(0, 3) + "***@" + parts[1];
                }
            }
        } catch (Exception ignored) {}
        return "***@gmail.com";
    }
}

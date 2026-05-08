package com.levitim.controller.auth;

import com.levitim.app.MainApp;
import com.levitim.config.EnvReader;
import com.levitim.config.ViewRoutes;
import com.levitim.entities.Staff;
import com.levitim.entities.UserAccount;
import com.levitim.services.AuthService;
import com.levitim.services.AuthenticationException;
import com.levitim.services.impl.AdministrationService;
import com.levitim.services.impl.ReceptionistService;
import com.levitim.utils.ModalUtils;
import com.levitim.utils.EmailUtils;
import com.levitim.utils.SessionManager;
import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.AnchorPane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import javax.mail.MessagingException;
import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;
import java.util.prefs.Preferences;

/**
 * Polished login / forgot-password / OTP flow (ported from {@code main_mau}); all persistence via {@link AuthService}.
 */
public class LoginController {

    @FXML
    private Button btnBack;
    @FXML
    private Label lblTitle;
    @FXML
    private VBox paneLogin;
    @FXML
    private VBox paneForgotPass;
    @FXML
    private VBox paneOtp;
    @FXML
    private VBox paneResetPass;
    @FXML
    private AnchorPane rightPane;

    @FXML
    private TextField txtUsername;
    @FXML
    private PasswordField txtPassword;
    @FXML
    private TextField txtPasswordVisible;
    @FXML
    private Label lblEyeIcon;
    @FXML
    private CheckBox chkRemember;
    @FXML
    private Button btnLogin;
    @FXML
    private StackPane loginLoadingOverlay;
    @FXML
    private Label lblLoginLoadingStatus;
    @FXML
    private Label lblLoginGreeting;

    private boolean passwordVisible;

    @FXML
    private TextField txtForgotEmail;
    @FXML
    private Button btnSendOtp;

    @FXML
    private TextField txtOtp1;
    @FXML
    private TextField txtOtp2;
    @FXML
    private TextField txtOtp3;
    @FXML
    private TextField txtOtp4;
    @FXML
    private TextField txtOtp5;
    @FXML
    private TextField txtOtp6;
    @FXML
    private Label lblOtpMessage;

    @FXML
    private PasswordField txtNewPassword;
    @FXML
    private PasswordField txtConfirmPassword;

    private VBox currentPane;

    private final AuthService authService = new AuthService();
    private final AdministrationService adminService = new AdministrationService();
    private final ReceptionistService receptionistService = new ReceptionistService();

    private String pendingResetEmail;

    @FXML
    public void initialize() {
        configureMailFromEnvironment();

        if (txtPassword != null && txtPasswordVisible != null) {
            txtPassword.textProperty().bindBidirectional(txtPasswordVisible.textProperty());
        }

        if (txtPassword != null) {
            txtPassword.setOnAction(e -> handleLogin(new ActionEvent()));
        }
        currentPane = paneLogin;

        TextField[] otpFields = {txtOtp1, txtOtp2, txtOtp3, txtOtp4, txtOtp5, txtOtp6};
        setupOtpLogic(otpFields);

        loadSavedCredentials();
    }

    private void configureMailFromEnvironment() {
        Properties prop = new Properties();
        try (InputStream input = getClass().getClassLoader().getResourceAsStream("application.properties")) {
            if (input != null) {
                prop.load(input);
            }
        } catch (IOException ex) {
            System.err.println("application.properties not loaded: " + ex.getMessage());
        }
        String user = EnvReader.get("mail.username", "").trim();
        String pass = EnvReader.get("mail.password", "").trim();
        if (user.isEmpty()) {
            user = prop.getProperty("mail.username", "").trim();
        }
        if (pass.isEmpty()) {
            pass = prop.getProperty("mail.password", "").trim();
        }
        if (user.isEmpty()) {
            user = EnvReader.get("MAIL_USERNAME", "");
        }
        if (pass.isEmpty()) {
            pass = EnvReader.get("MAIL_PASSWORD", "");
        }
        EmailUtils.configureCredentials(user, pass);
    }

    private void loadSavedCredentials() {
        Preferences prefs = Preferences.userNodeForPackage(LoginController.class);
        String savedUser = prefs.get("saved_username", "");
        String savedPass = prefs.get("saved_password", "");
        if (!savedUser.isEmpty() && !savedPass.isEmpty()) {
            txtUsername.setText(savedUser);
            txtPassword.setText(savedPass);
            if (txtPasswordVisible != null) {
                txtPasswordVisible.setText(savedPass);
            }
            if (chkRemember != null) {
                chkRemember.setSelected(true);
            }
        }
    }

    private void setupOtpLogic(TextField[] otpFields) {
        for (int i = 0; i < otpFields.length; i++) {
            final int index = i;
            TextField field = otpFields[i];
            if (field == null) {
                continue;
            }
            field.textProperty().addListener((obs, oldVal, newVal) -> {
                if (newVal != null && !newVal.matches("\\d*")) {
                    field.setText(newVal.replaceAll("[^\\d]", ""));
                }
                if (field.getText().length() > 1) {
                    field.setText(field.getText().substring(0, 1));
                } else if (field.getText().length() == 1) {
                    if (index < otpFields.length - 1) {
                        otpFields[index + 1].requestFocus();
                    } else {
                        Platform.runLater(() -> handleVerifyOtp(null));
                    }
                }
            });
            field.setOnKeyPressed(e -> {
                if (e.getCode() == KeyCode.BACK_SPACE && field.getText().isEmpty()) {
                    if (index > 0) {
                        otpFields[index - 1].requestFocus();
                    }
                }
            });
        }
    }

    private void switchPane(VBox newPane, String title, boolean showBackBtn) {
        paneLogin.setVisible(false);
        paneForgotPass.setVisible(false);
        paneOtp.setVisible(false);
        paneResetPass.setVisible(false);

        newPane.setVisible(true);
        lblTitle.setText(title);
        btnBack.setVisible(showBackBtn);

        currentPane = newPane;
    }

    @FXML
    public void handleBack(ActionEvent event) {
        if (currentPane == paneForgotPass) {
            showLoginForm(event);
        } else if (currentPane == paneOtp) {
            showForgotPassForm(event);
        } else if (currentPane == paneResetPass) {
            showOtpForm(event);
        }
    }

    @FXML
    public void showLoginForm(ActionEvent event) {
        switchPane(paneLogin, "ĐĂNG NHẬP", false);
    }

    @FXML
    public void showForgotPassForm(ActionEvent event) {
        switchPane(paneForgotPass, "QUÊN MẬT KHẨU", true);
    }

    @FXML
    public void showOtpForm(ActionEvent event) {
        switchPane(paneOtp, "QUÊN MẬT KHẨU", true);
    }

    @FXML
    public void showResetPassForm(ActionEvent event) {
        switchPane(paneResetPass, "QUÊN MẬT KHẨU", true);
    }

    @FXML
    public void handleLogin(ActionEvent event) {
        String username = txtUsername.getText();
        String password = passwordVisible ? txtPasswordVisible.getText() : txtPassword.getText();
        btnLogin.setDisable(true);
        btnLogin.setText("Đang xử lý...");

        java.util.concurrent.CompletableFuture.runAsync(() -> {
            try {
                UserAccount account = authService.authenticate(username, password);
                Platform.runLater(() -> {
                    SessionManager.getInstance().setCurrentUser(account);
                    recordReceptionShiftOpen(account);
                    saveRememberCredentials(username, password);
                    showSuccessPopup(account);
                });
            } catch (AuthenticationException ex) {
                Platform.runLater(() -> {
                    hideSuccessPopup();
                    ModalUtils.showError("Lỗi đăng nhập", ex.getMessage());
                    btnLogin.setDisable(false);
                    btnLogin.setText("Đăng nhập");
                });
            }
        });
    }

    @FXML
    private void handleContinueAfterSuccess(ActionEvent event) {
        try {
            MainApp.setRoot(ViewRoutes.LOGIN_LOADING, "LeViTiM Hotel — Đang tải", 1366, 768);
        } catch (Exception ex) {
            hideSuccessPopup();
            ModalUtils.showError("Lỗi tải màn hình", ex.getMessage());
            btnLogin.setDisable(false);
            btnLogin.setText("Đăng nhập");
        }
    }

    private void saveRememberCredentials(String username, String password) {
        Preferences prefs = Preferences.userNodeForPackage(LoginController.class);
        if (chkRemember != null && chkRemember.isSelected()) {
            prefs.put("saved_username", username);
            prefs.put("saved_password", password);
        } else {
            prefs.remove("saved_username");
            prefs.remove("saved_password");
        }
    }

    private void showSuccessPopup(UserAccount account) {
        if (lblLoginLoadingStatus != null) {
            lblLoginLoadingStatus.setText("Đăng nhập thành công");
        }
        if (lblLoginGreeting != null) {
            lblLoginGreeting.setText("Xin chào " + toVietnameseRole(account.getRoleName()) + " " + resolveDisplayName(account));
        }
        if (loginLoadingOverlay != null) {
            loginLoadingOverlay.setManaged(true);
            loginLoadingOverlay.setVisible(true);
        }
        if (btnLogin != null) {
            btnLogin.setDisable(true);
            btnLogin.setText("Đăng nhập");
        }
    }

    private void hideSuccessPopup() {
        if (loginLoadingOverlay != null) {
            loginLoadingOverlay.setVisible(false);
            loginLoadingOverlay.setManaged(false);
        }
        if (btnLogin != null) {
            btnLogin.setDisable(false);
            btnLogin.setText("Đăng nhập");
        }
    }

    private String resolveDisplayName(UserAccount account) {
        if (account == null) {
            return "Nhân viên";
        }
        try {
            if (account.getStaffId() != null && !account.getStaffId().isBlank()) {
                Staff staff = adminService.findStaffById(account.getStaffId());
                if (staff != null && staff.getFullName() != null && !staff.getFullName().isBlank()) {
                    return staff.getFullName();
                }
            }
        } catch (Exception ignored) {
            // ignore
        }
        return account.getUsername() != null && !account.getUsername().isBlank()
                ? account.getUsername()
                : "Nhân viên";
    }

    private void recordReceptionShiftOpen(UserAccount account) {
        if (account == null || account.getStaffId() == null || account.getStaffId().isBlank()) {
            return;
        }
        try {
            Staff staff = adminService.findStaffById(account.getStaffId());
            String position = staff != null ? staff.getStaffPosition() : "";
            boolean receptionist = isReceptionistPosition(position);
            if (receptionist) {
                receptionistService.markOpenShiftOnLogin(account.getStaffId());
            }
        } catch (Exception ignored) {
            // Không chặn đăng nhập nếu ca làm chưa được xếp lịch hoặc DB ca làm tạm lỗi.
        }
    }

    private boolean isReceptionistPosition(String value) {
        if (value == null || value.isBlank()) {
            return false;
        }
        String normalized = value.trim();
        return "Receptionist".equalsIgnoreCase(normalized) || "Lễ tân".equalsIgnoreCase(normalized);
    }

    private String toVietnameseRole(String roleName) {
        if (roleName == null || roleName.isBlank()) {
            return "Nhân viên";
        }
        return switch (roleName.trim().toUpperCase()) {
            case "ADMIN" -> "Quản trị";
            case "USER" -> "Nhân viên";
            default -> roleName;
        };
    }

    @FXML
    public void togglePasswordVisibility() {
        passwordVisible = !passwordVisible;
        if (passwordVisible) {
            txtPasswordVisible.setVisible(true);
            txtPasswordVisible.setManaged(true);
            txtPassword.setVisible(false);
            txtPassword.setManaged(false);
            lblEyeIcon.setStyle("-fx-text-fill: #10b981;");
        } else {
            txtPasswordVisible.setVisible(false);
            txtPasswordVisible.setManaged(false);
            txtPassword.setVisible(true);
            txtPassword.setManaged(true);
            lblEyeIcon.setStyle("");
        }
    }

    @FXML
    public void handleSendOtp(ActionEvent event) {
        String input = txtForgotEmail.getText();
        if (input == null || input.trim().isEmpty()) {
            ModalUtils.showError("Lỗi", "Vui lòng nhập email!");
            return;
        }

        pendingResetEmail = input.trim();

        if (btnSendOtp != null) {
            btnSendOtp.setDisable(true);
            btnSendOtp.setText("Đang gửi mail...");
        }

        java.util.concurrent.CompletableFuture.runAsync(() -> {
            try {
                authService.sendPasswordResetOtp(pendingResetEmail);
                Platform.runLater(() -> {
                    if (btnSendOtp != null) {
                        btnSendOtp.setDisable(false);
                        btnSendOtp.setText("Gửi mã OTP");
                    }
                    TextField[] otpFields = {txtOtp1, txtOtp2, txtOtp3, txtOtp4, txtOtp5, txtOtp6};
                    for (TextField f : otpFields) {
                        if (f != null) {
                            f.clear();
                        }
                    }
                    String maskedEmail = maskEmail(pendingResetEmail);
                    if (lblOtpMessage != null) {
                        lblOtpMessage.setText("Mã 6 số đã gửi tới " + maskedEmail + "\nVui lòng kiểm tra hộp thư (hoặc Spam).");
                    }
                    showOtpForm(event);
                    if (txtOtp1 != null) {
                        txtOtp1.requestFocus();
                    }
                });
            } catch (AuthenticationException ex) {
                Platform.runLater(() -> {
                    if (btnSendOtp != null) {
                        btnSendOtp.setDisable(false);
                        btnSendOtp.setText("Gửi mã OTP");
                    }
                    ModalUtils.showError("Lỗi", ex.getMessage());
                });
            } catch (MessagingException ex) {
                Platform.runLater(() -> {
                    if (btnSendOtp != null) {
                        btnSendOtp.setDisable(false);
                        btnSendOtp.setText("Gửi mã OTP");
                    }
                    ModalUtils.showError("Lỗi gửi thư", "Cấu hình SMTP hoặc mạng không hợp lệ.\n" + ex.getMessage());
                });
            }
        });
    }

    @FXML
    public void handleVerifyOtp(ActionEvent event) {
        String enteredOtp = txtOtp1.getText() + txtOtp2.getText() + txtOtp3.getText()
                + txtOtp4.getText() + txtOtp5.getText() + txtOtp6.getText();

        try {
            authService.assertPasswordResetOtp(pendingResetEmail, enteredOtp);
            showResetPassForm(event);
        } catch (AuthenticationException ex) {
            ModalUtils.showError("Lỗi OTP", ex.getMessage());
        }
    }

    @FXML
    public void handleResendOtp(ActionEvent event) {
        handleSendOtp(event);
    }

    @FXML
    public void handleResetPassword(ActionEvent event) {
        String newPass = txtNewPassword.getText();
        String confPass = txtConfirmPassword.getText();

        if (!newPass.equals(confPass)) {
            ModalUtils.showError("Lỗi", "Mật khẩu nhập lại không khớp!");
            return;
        }

        String enteredOtp = txtOtp1.getText() + txtOtp2.getText() + txtOtp3.getText()
                + txtOtp4.getText() + txtOtp5.getText() + txtOtp6.getText();

        try {
            authService.verifyOtpAndResetPassword(pendingResetEmail, enteredOtp, newPass);
            ModalUtils.showInfo("Thành công", "Mật khẩu đã được đổi. Vui lòng đăng nhập.");
            showLoginForm(event);
        } catch (AuthenticationException ex) {
            ModalUtils.showError("Lỗi", ex.getMessage());
        }
    }

    private String maskEmail(String email) {
        try {
            String[] parts = email.split("@");
            if (parts.length == 2) {
                String name = parts[0];
                if (name.length() > 3) {
                    return name.substring(0, 3) + "***@" + parts[1];
                }
            }
        } catch (Exception ignored) {
            // ignore
        }
        return "***@***";
    }
}

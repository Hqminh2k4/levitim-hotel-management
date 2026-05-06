package com.levitim.gui.manhinhchinh;

import com.levitim.entity.TaiKhoan;
import com.levitim.utils.SessionManager;
import com.levitim.config.AppDependencies;
import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.Label;
import javafx.scene.control.MenuItem;
import javafx.scene.control.PasswordField;
import javafx.geometry.Pos;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.layout.Region;
import javafx.scene.shape.Rectangle;
import javafx.util.Duration;
import com.levitim.dao.TaiKhoanDao;
import com.levitim.utils.AlertUtils;
import com.levitim.service.XacThucService;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class ManHinhChinhController {
    
    private static ManHinhChinhController instance;
    
    public static ManHinhChinhController getInstance() {
        return instance;
    }

    @FXML private VBox menuContainer;
    @FXML private StackPane contentArea;
    @FXML private Label lblUserName;
    @FXML private StackPane overlayPane;
    @FXML private PasswordField txtOldPass, txtNewPass, txtConfirmPass;
    @FXML private Label lblClock;
    
    @FXML private Button btnDashboard, btnBooking, btnRoom, btnAccount, btnCustomer, btnService, btnStaff, btnShift, btnDocument, btnPromo, btnStat, btnChatbot, btnHelp;

    private Button currentActiveBtn;
    private ContextMenu profileMenu;
    private final Map<String, Parent> viewCache = new HashMap<>();
    private final Map<String, Object> controllerCache = new HashMap<>();

    public void initialize() {
        instance = this;
        // Clip content area to avoid child views drawing over header/sidebar.
        Rectangle contentClip = new Rectangle();
        contentClip.widthProperty().bind(contentArea.widthProperty());
        contentClip.heightProperty().bind(contentArea.heightProperty());
        contentArea.setClip(contentClip);

        // Init tên user
        TaiKhoan currentUser = SessionManager.getInstance().getCurrentUser();
        if (currentUser != null) {
            lblUserName.setText(currentUser.getVaiTro() + " - " + currentUser.getTenDangNhap());
            
            // RBAC: Nếu là lễ tân, ẩn các menu nhạy cảm
            if ("LeTan".equalsIgnoreCase(currentUser.getVaiTro())) {
                applyRBACForReceptionist();
            }
        }

        // Chọn mặc định
        currentActiveBtn = btnDashboard;
        
        // Khởi tạo menu profile dạng Dropdown
        setupProfileMenu();

        // Khởi tạo đồng hồ thời gian thực
        startRealtimeClock();

        // Load trang Dashboard đầu tiên
        loadContent("/fxml/tong_quan.fxml");
        startSilentWarmup();
    }

    private void applyRBACForReceptionist() {
        // Danh sách các nút cần ẩn đối với lễ tân
        Button[] restrictedBtns = {btnStaff, btnAccount, btnShift};
        for (Button btn : restrictedBtns) {
            if (btn != null) {
                btn.setVisible(false);
                btn.setManaged(false); // Quan trọng: Co giãn menu không để lại khoảng trắng
            }
        }
    }

    private void startRealtimeClock() {
        if (lblClock == null) return;
        
        // Formatter hiển thị: "Thứ Sáu, 18/04/2026 · 14:03:25"
        String[] dayNames = {"Thứ Hai", "Thứ Ba", "Thứ Tư", "Thứ Năm", "Thứ Sáu", "Thứ Bảy", "Chủ Nhật"};
        DateTimeFormatter timeFmt = DateTimeFormatter.ofPattern("dd/MM/yyyy · HH:mm:ss");
        
        // Cập nhật ngay lần đầu
        LocalDateTime now = LocalDateTime.now();
        String dayName = dayNames[now.getDayOfWeek().getValue() - 1];
        lblClock.setText(dayName + ", " + now.format(timeFmt));
        
        // Timeline chạy mỗi giây
        Timeline clockTimeline = new Timeline(new KeyFrame(Duration.seconds(1), e -> {
            LocalDateTime current = LocalDateTime.now();
            String dn = dayNames[current.getDayOfWeek().getValue() - 1];
            lblClock.setText(dn + ", " + current.format(timeFmt));
        }));
        clockTimeline.setCycleCount(Animation.INDEFINITE);
        clockTimeline.play();
    }

    private void setupProfileMenu() {
        profileMenu = new ContextMenu();
        profileMenu.getStyleClass().add("profile-dropdown");
        
        MenuItem itemProfile = new MenuItem("Thông tin tài khoản");
        MenuItem itemLogout = new MenuItem("Đăng xuất");
        
        itemProfile.setOnAction(e -> {
            // Chuyển sang trang Profile cá nhân
            loadContent("/fxml/tai_khoan.fxml");
            // Highlight nút (Bỏ highlight các nút ở sidebar vì đây là menu riêng)
            if (currentActiveBtn != null) {
                currentActiveBtn.getStyleClass().remove("active-menu-item");
                currentActiveBtn = null;
            }
        });
        
        itemLogout.setOnAction(e -> {
            boolean confirm = AlertUtils.showConfirmation("Xác nhận", "Bạn có chắc chắn muốn đăng xuất khỏi hệ thống?");
            if (confirm) {
                // Đăng xuất logic
                SessionManager.getInstance().logout();
                try {
                    com.levitim.app.MainApp.setRoot("/fxml/dang_nhap.fxml", "LeViTim Hotel - Đăng Nhập", 1050, 700);
                } catch (Exception ex) {
                    ex.printStackTrace();
                }
            }
        });
        
        profileMenu.getItems().addAll(itemProfile, itemLogout);
    }

    @FXML
    public void handleCloseChangePass(ActionEvent event) {
        // Tắt overlay
        overlayPane.setVisible(false);
    }

    @FXML
    public void handleConfirmChangePass(ActionEvent event) {
        TaiKhoan currentUser = SessionManager.getInstance().getCurrentUser();
        if(currentUser == null) return;
        
        String oldP = txtOldPass.getText();
        String newP = txtNewPass.getText();
        String confP = txtConfirmPass.getText();
        
        if (oldP.isEmpty() || newP.isEmpty() || confP.isEmpty()) {
            AlertUtils.showError("Cảnh báo", "Vui lòng nhập đầy đủ các trường.");
            return;
        }
        
        if (!newP.equals(confP)) {
            AlertUtils.showError("Lỗi", "Mật khẩu mới và Nhập lại mật khẩu không khớp!");
            return;
        }
        
        // Kiểm tra mật khẩu cũ đúng không thông qua XacThucService
        XacThucService authService = new XacThucService();
        try {
            authService.authenticate(currentUser.getTenDangNhap(), oldP);
            
            // Xong bước Auth, đổi mật khẩu vào db
            TaiKhoanDao dao = AppDependencies.taiKhoanDao();
            boolean success = dao.updatePassword(currentUser.getTenDangNhap(), newP);
            
            if (success) {
                AlertUtils.showInfo("Thành công", "Mật khẩu đã được đổi!\nHệ thống sẽ đăng xuất để bạn đăng nhập lại.");
                overlayPane.setVisible(false);
                SessionManager.getInstance().logout();
                com.levitim.app.MainApp.setRoot("/fxml/dang_nhap.fxml", "LeViTim - Đăng Nhập", 1050, 700);
            } else {
                AlertUtils.showError("Lỗi", "Không thể cập nhật mật khẩu.");
            }
            
        } catch (Exception ex) {
            // Mật khẩu cũ sai hoặc tài khoản có vấn đề
            AlertUtils.showError("Thất bại", "Mật khẩu cũ không chính xác!");
        }
    }

    @FXML
    public void handleProfileClick(MouseEvent event) {
        Node source = (Node) event.getSource();
        // Hiện ở dưới cùng của khu vực Hết Header
        profileMenu.show(source, javafx.geometry.Side.BOTTOM, 0, 10);
    }

    @FXML
    public void handleNav(ActionEvent event) {
        Button clickedBtn = (Button) event.getSource();
        
        // Đổi màu Nút
        if (currentActiveBtn != null) {
            currentActiveBtn.getStyleClass().remove("active-menu-item");
        }
        clickedBtn.getStyleClass().add("active-menu-item");
        currentActiveBtn = clickedBtn;

        // Route tương ứng
        if (clickedBtn == btnDashboard) {
            loadContent("/fxml/tong_quan.fxml");
        } else if (clickedBtn == btnBooking) {
            loadContent("/fxml/phieu_dat_phong.fxml");
        } else if (clickedBtn == btnRoom) {
            loadContent("/fxml/quan_ly_phong.fxml");
        } else if (clickedBtn == btnCustomer) {
            loadContent("/fxml/khach_hang.fxml");
        } else if (clickedBtn == btnDocument) {
            loadContent("/fxml/chung_tu.fxml");
        } else if (clickedBtn == btnStat) {
            loadContent("/fxml/thong_ke.fxml");
        } else {
            // Chức năng chưa code (Phase sau)
            contentArea.getChildren().clear();
            Label lbl = new Label("Tính năng '" + clickedBtn.getText() + "' đang phát triển trong Phase 3.");
            lbl.setStyle("-fx-font-size: 20px; -fx-text-fill: #94a3b8;");
            contentArea.getChildren().add(lbl);
        }
    }

    public void loadContent(String fxmlFile) {
        try {
            Parent view = getOrLoadView(fxmlFile);
            prepareContentView(view);
            contentArea.getChildren().clear();
            contentArea.getChildren().add(view);
            notifyViewActivated(fxmlFile);
        } catch (Exception e) {
            System.err.println("Không thể load trang: " + fxmlFile);
            e.printStackTrace();
            contentArea.getChildren().clear();
            Label errorLbl = new Label("Lỗi tải giao diện: " + fxmlFile + "\n" + e.getMessage());
            errorLbl.setStyle("-fx-font-size: 14px; -fx-text-fill: #ef4444; -fx-padding: 30;");
            errorLbl.setWrapText(true);
            contentArea.getChildren().add(errorLbl);
        }
    }

    private Parent getOrLoadView(String fxmlFile) throws Exception {
        Parent cached = viewCache.get(fxmlFile);
        if (cached != null) {
            return cached;
        }
        FXMLLoader loader = new FXMLLoader(getClass().getResource(fxmlFile));
        Parent view = loader.load();
        viewCache.put(fxmlFile, view);
        controllerCache.put(fxmlFile, loader.getController());
        return view;
    }

    private void notifyViewActivated(String fxmlFile) {
        Object controller = controllerCache.get(fxmlFile);
        if (controller == null) {
            return;
        }
        try {
            // Use reflection to avoid hard compile dependency cycles during IDE incremental builds.
            if ("com.levitim.gui.phieudatphong.PhieuDatPhongController".equals(controller.getClass().getName())) {
                controller.getClass().getMethod("onViewActivated").invoke(controller);
            }
        } catch (Exception ignored) {
        }
    }

    private void prepareContentView(Parent view) {
        // contentArea is a StackPane: default CENTER alignment can crop tall views.
        // Force top-left alignment so headers are never hidden behind the top region.
        StackPane.setAlignment(view, Pos.TOP_LEFT);
        if (view instanceof Region region) {
            // Let center content shrink before collapsing the shell header/sidebar.
            region.setMinSize(0, 0);
            region.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        }
    }

    private void startSilentWarmup() {
        List<String> routes = new ArrayList<>();
        routes.add("/fxml/phieu_dat_phong.fxml");
        routes.add("/fxml/quan_ly_phong.fxml");
        routes.add("/fxml/khach_hang.fxml");
        routes.add("/fxml/chung_tu.fxml");
        routes.add("/fxml/thong_ke.fxml");
        routes.add("/fxml/tai_khoan.fxml");

        CompletableFuture.runAsync(() -> {
            for (String route : routes) {
                CountDownLatch latch = new CountDownLatch(1);
                javafx.application.Platform.runLater(() -> {
                    try {
                        getOrLoadView(route);
                    } catch (Exception ignored) {
                    } finally {
                        latch.countDown();
                    }
                });
                try {
                    latch.await();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return;
                }
            }
        });
    }

}

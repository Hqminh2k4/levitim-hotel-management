package com.levitim.gui.dangnhap;

import com.levitim.app.MainApp;
import com.levitim.config.AppDependencies;
import com.levitim.dao.NhanVienDao;
import com.levitim.entity.NhanVien;
import com.levitim.entity.TaiKhoan;
import com.levitim.utils.SessionManager;
import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.util.Duration;

import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

public class DangNhapLoadingController {

    @FXML private ProgressBar pbLoading;
    @FXML private Label lblGreeting;
    @FXML private Label lblPercent;
    private final NhanVienDao nhanVienDao = AppDependencies.nhanVienDao();
    private static final long MIN_LOADING_MS = 1800;

    @FXML
    public void initialize() {
        bindGreeting();
        List<String> preloadRoutes = List.of(
                "/fxml/man_hinh_chinh.fxml",
                "/fxml/phieu_dat_phong.fxml",
                "/fxml/quan_ly_phong.fxml",
                "/fxml/khach_hang.fxml",
                "/fxml/chung_tu.fxml",
                "/fxml/thong_ke.fxml",
                "/fxml/tai_khoan.fxml"
        );

        if (pbLoading != null) {
            pbLoading.setProgress(0);
        }
        if (lblPercent != null) {
            lblPercent.setText("0%");
        }

        AtomicInteger completedRoutes = new AtomicInteger(0);
        AtomicBoolean preloadDone = new AtomicBoolean(false);
        long startAt = System.currentTimeMillis();
        final double[] displayedProgress = {0.0};

        final Timeline[] smoothProgressTimeline = new Timeline[1];
        smoothProgressTimeline[0] = new Timeline(new KeyFrame(Duration.millis(45), e -> {
            int total = preloadRoutes.size();
            double actualProgress = total == 0 ? 1.0 : completedRoutes.get() / (double) total;
            long elapsed = System.currentTimeMillis() - startAt;
            double timeLinear = Math.min(1.0, elapsed / (double) MIN_LOADING_MS);
            double gatedProgress = easeOutCubic(timeLinear);
            double targetProgress = Math.min(actualProgress, gatedProgress);

            // Làm mượt tiến trình: tăng nhanh ở đầu, chậm dần khi về cuối, không giật số %.
            if (targetProgress > displayedProgress[0]) {
                double delta = targetProgress - displayedProgress[0];
                double smoothing = displayedProgress[0] < 0.7 ? 0.28 : 0.16;
                displayedProgress[0] += Math.max(0.0025, delta * smoothing);
                if (displayedProgress[0] > targetProgress) {
                    displayedProgress[0] = targetProgress;
                }
            }

            updateProgressUi(displayedProgress[0]);

            if (preloadDone.get() && displayedProgress[0] >= 1.0) {
                smoothProgressTimelineStopAndNavigate(smoothProgressTimeline[0]);
            }
        }));
        smoothProgressTimeline[0].setCycleCount(Animation.INDEFINITE);
        smoothProgressTimeline[0].play();

        java.util.concurrent.CompletableFuture.runAsync(() -> {
            int total = preloadRoutes.size();
            for (int i = 0; i < total; i++) {
                String route = preloadRoutes.get(i);
                try {
                    MainApp.preloadView(route);
                } catch (Exception ignored) {
                    // Bỏ qua module lỗi preload, hệ thống vẫn tải trực tiếp khi cần.
                }
                completedRoutes.set(i + 1);
            }
            preloadDone.set(true);
            displayedProgress[0] = 1.0;
        });
    }

    private double easeOutCubic(double t) {
        double x = Math.max(0.0, Math.min(1.0, t));
        return 1.0 - Math.pow(1.0 - x, 3);
    }

    private void updateProgressUi(double progress) {
        double clamped = Math.max(0, Math.min(1, progress));
        if (pbLoading != null) {
            pbLoading.setProgress(clamped);
        }
        if (lblPercent != null) {
            lblPercent.setText((int) Math.round(clamped * 100) + "%");
        }
    }

    private void smoothProgressTimelineStopAndNavigate(Timeline timeline) {
        timeline.stop();
        try {
            MainApp.setRoot("/fxml/man_hinh_chinh.fxml", "LeViTim Hotel - Dashboard", 1366, 768);
        } catch (Exception ex) {
            ex.printStackTrace();
            String message = ex.getMessage() == null ? "Không thể tải màn hình chính." : ex.getMessage();
            System.err.println("Lỗi tải hệ thống: " + message);
            Platform.runLater(() -> {
                Alert alert = new Alert(Alert.AlertType.ERROR);
                alert.setTitle("Lỗi tải hệ thống");
                alert.setHeaderText("Không thể mở màn hình chính");
                alert.setContentText(message);
                // Use non-blocking show() to avoid IllegalStateException during animation/layout.
                alert.show();
            });
        }
    }

    private void bindGreeting() {
        if (lblGreeting == null) {
            return;
        }
        TaiKhoan current = SessionManager.getInstance().getCurrentUser();
        if (current == null) {
            lblGreeting.setText("Xin chào người dùng");
            return;
        }
        String roleVn = mapRoleToVietnamese(current.getVaiTro());
        String tenNhanVien = current.getTenDangNhap();
        try {
            if (current.getMaNhanVien() != null && !current.getMaNhanVien().isBlank()) {
                NhanVien nv = nhanVienDao.findById(current.getMaNhanVien());
                if (nv != null && nv.getHoTenNhanVien() != null && !nv.getHoTenNhanVien().isBlank()) {
                    tenNhanVien = nv.getHoTenNhanVien();
                }
            }
        } catch (Exception ignored) {
        }
        lblGreeting.setText("Xin chào " + roleVn + " " + tenNhanVien);
    }

    private String mapRoleToVietnamese(String role) {
        if (role == null || role.isBlank()) {
            return "Nhân viên";
        }
        String normalized = role.trim().toLowerCase();
        return switch (normalized) {
            case "quanly", "manager", "admin" -> "Quản lý";
            case "letan", "receptionist" -> "Lễ tân";
            case "nhanvien" -> "Nhân viên";
            default -> "Nhân viên";
        };
    }
}

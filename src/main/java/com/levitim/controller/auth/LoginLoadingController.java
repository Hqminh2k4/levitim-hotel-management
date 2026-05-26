package com.levitim.controller.auth;

import com.levitim.app.MainApp;
import com.levitim.config.ViewRoutes;
import com.levitim.entities.Staff;
import com.levitim.entities.UserAccount;
import com.levitim.services.impl.AdministrationService;
import com.levitim.services.impl.BookingService;
import com.levitim.services.impl.DashboardService;
import com.levitim.services.impl.GuestService;
import com.levitim.services.impl.InvoiceCatalogService;
import com.levitim.services.impl.RoomService;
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
import java.util.ArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Post-login preload gate with progress UI before opening the main shell.
 */
public class LoginLoadingController {

    @FXML
    private ProgressBar pbLoading;
    @FXML
    private Label lblGreeting;
    @FXML
    private Label lblPercent;

    private final AdministrationService adminService = new AdministrationService();
    private static final long MIN_LOADING_MS = 1800;

    @FXML
    public void initialize() {
        bindGreeting();
        List<String> preloadRoutes = roleAwarePreloadRoutes();
        List<Runnable> preloadDataTasks = List.of(
                () -> {
                    var booking = new BookingService();
                    booking.getActiveRoomIdsOrdered();
                    booking.getPendingDepositRows();
                    booking.getRoomTypeSummaries();
                },
                () -> new DashboardService().loadSnapshot(),
                () -> new RoomService().listAllRoomsOrdered(),
                () -> new InvoiceCatalogService().listRecentInvoices(60),
                () -> new GuestService().searchGuests("", 20)
        );

        if (pbLoading != null) {
            pbLoading.setProgress(0);
        }
        if (lblPercent != null) {
            lblPercent.setText("0%");
        }

        AtomicInteger completedSteps = new AtomicInteger(0);
        AtomicBoolean preloadDone = new AtomicBoolean(false);
        long startAt = System.currentTimeMillis();
        final double[] displayedProgress = {0.0};

        final Timeline[] smoothProgressTimeline = new Timeline[1];
        smoothProgressTimeline[0] = new Timeline(new KeyFrame(Duration.millis(45), e -> {
            int total = preloadRoutes.size() + preloadDataTasks.size();
            double actualProgress = total == 0 ? 1.0 : completedSteps.get() / (double) total;
            long elapsed = System.currentTimeMillis() - startAt;
            double timeLinear = Math.min(1.0, elapsed / (double) MIN_LOADING_MS);
            double gatedProgress = easeOutCubic(timeLinear);
            double targetProgress = Math.min(actualProgress, gatedProgress);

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
            int cores = Runtime.getRuntime().availableProcessors();
            int threads = Math.max(1, Math.min(Math.max(1, cores - 1), 4));
            ExecutorService pool = Executors.newFixedThreadPool(threads);
            List<Future<?>> futures = new ArrayList<>();
            for (String route : preloadRoutes) {
                futures.add(pool.submit(() -> {
                    try {
                        MainApp.preloadView(route);
                    } catch (Exception ignored) {
                        // Module may be missing; shell still loads on demand.
                    }
                    completedSteps.incrementAndGet();
                }));
            }
            for (Runnable task : preloadDataTasks) {
                futures.add(pool.submit(() -> {
                    try {
                        task.run();
                    } catch (Exception ignored) {
                        // Keep loading resilient; individual modules can lazy-load later.
                    }
                    completedSteps.incrementAndGet();
                }));
            }
            for (Future<?> future : futures) {
                try {
                    future.get();
                } catch (Exception ignored) {
                    // Keep loading resilient; individual modules can lazy-load later.
                }
            }
            pool.shutdown();
            preloadDone.set(true);
            displayedProgress[0] = 1.0;
        });
    }

    private List<String> roleAwarePreloadRoutes() {
        List<String> routes = new ArrayList<>(ViewRoutes.preloadAfterLogin());
        if (!isCurrentUserReceptionist()) {
            routes.remove(ViewRoutes.RECEPTION_DASHBOARD);
            routes.remove(ViewRoutes.RECEPTION_SCHEDULE);
            routes.remove(ViewRoutes.RECEPTION_ROOM);
        }
        return routes;
    }

    private boolean isCurrentUserReceptionist() {
        UserAccount current = SessionManager.getInstance().getCurrentUser();
        if (current == null || current.getStaffId() == null || current.getStaffId().isBlank()) {
            return false;
        }
        if (current.getRoleName() != null && "ADMIN".equalsIgnoreCase(current.getRoleName().trim())) {
            return false;
        }
        try {
            Staff staff = adminService.findStaffById(current.getStaffId());
            String position = staff != null ? staff.getStaffPosition() : null;
            return position != null && ("Receptionist".equalsIgnoreCase(position.trim()) || "Lễ tân".equalsIgnoreCase(position.trim()));
        } catch (Exception ignored) {
            return false;
        }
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
            MainApp.setRoot(ViewRoutes.MAIN_SHELL, "LeViTiM Hotel — Operations", 1366, 768);
            MainApp.maximizePrimaryStage();
        } catch (Exception ex) {
            ex.printStackTrace();
            String message = ex.getMessage() == null ? "Cannot open main shell." : ex.getMessage();
            Platform.runLater(() -> {
                Alert alert = new Alert(Alert.AlertType.ERROR);
                alert.setTitle("Load error");
                alert.setHeaderText("Main shell failed to open");
                alert.setContentText(message);
                alert.show();
            });
        }
    }

    private void bindGreeting() {
        if (lblGreeting == null) {
            return;
        }
        UserAccount current = SessionManager.getInstance().getCurrentUser();
        if (current == null) {
            lblGreeting.setText("Xin chào");
            return;
        }
        String roleVn = mapRoleToVietnamese(current.getRoleName());
        String displayName = current.getUsername();
        try {
            if (current.getStaffId() != null && !current.getStaffId().isBlank()) {
                Staff staff = adminService.findStaffById(current.getStaffId());
                if (staff != null && staff.getFullName() != null && !staff.getFullName().isBlank()) {
                    displayName = staff.getFullName();
                }
            }
        } catch (Exception ignored) {
            // keep username
        }
        lblGreeting.setText("Xin chào " + roleVn + " " + displayName);
    }

    private String mapRoleToVietnamese(String roleName) {
        if (roleName == null || roleName.isBlank()) {
            return "Nhân viên";
        }
        String key = roleName.trim().toUpperCase();
        return switch (key) {
            case "ADMIN" -> "Quản trị";
            case "USER" -> "Nhân viên";
            default -> roleName;
        };
    }
}

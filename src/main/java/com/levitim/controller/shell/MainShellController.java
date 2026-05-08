package com.levitim.controller.shell;

import com.levitim.app.MainApp;
import com.levitim.config.ViewRoutes;
import com.levitim.controller.admin.AccountListController;
import com.levitim.controller.admin.PromoCatalogController;
import com.levitim.controller.admin.ServiceCatalogController;
import com.levitim.controller.admin.SurchargeHubController;
import com.levitim.controller.admin.ShiftCatalogController;
import com.levitim.controller.admin.StaffListController;
import com.levitim.controller.admin.StatisticsDashboardController;
import com.levitim.controller.booking.BookingController;
import com.levitim.controller.customer.CustomerListController;
import com.levitim.entities.Staff;
import com.levitim.entities.UserAccount;
import com.levitim.services.AuthService;
import com.levitim.services.impl.AdministrationService;
import com.levitim.utils.ModalUtils;
import com.levitim.utils.BookingGuestPickerContext;
import com.levitim.utils.SessionManager;
import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.Label;
import javafx.scene.control.MenuItem;
import javafx.scene.control.PasswordField;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Rectangle;
import javafx.util.Duration;

import java.net.URL;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;

/**
 * Application shell: sidebar, top bar, dynamic content area, change-password overlay.
 */
public class MainShellController {

    private static MainShellController instance;

    public static MainShellController getInstance() {
        return instance;
    }

    @FXML
    private VBox menuContainer;
    @FXML
    private StackPane contentArea;
    @FXML
    private Label lblUserName;
    @FXML
    private StackPane overlayPane;
    @FXML
    private VBox sidebar;
    @FXML
    private Button btnSidebarToggle;
    @FXML
    private PasswordField txtOldPass;
    @FXML
    private PasswordField txtNewPass;
    @FXML
    private PasswordField txtConfirmPass;
    @FXML
    private Label lblClock;

    @FXML
    private Button btnDashboard;
    @FXML
    private Button btnReceptionShiftSchedule;
    @FXML
    private Button btnReceptionRoom;
    @FXML
    private Button btnBooking;
    @FXML
    private VBox bookingSubMenu;
    @FXML
    private Button btnStayManagement;
    @FXML
    private VBox staySubMenu;
    @FXML
    private Button btnStayService;
    @FXML
    private Button btnStayChangeRoom;
    @FXML
    private Button btnStayExtension;
    @FXML
    private Button btnHotelManagement;
    @FXML
    private VBox hotelSubMenu;
    @FXML
    private Button btnBookingCreate;
    @FXML
    private Button btnBookingList;
    @FXML
    private Button btnBookingCheckin;
    @FXML
    private Button btnBookingCheckout;
    @FXML
    private Button btnBookingWalkin;
    @FXML
    private Button btnRoom;
    @FXML
    private Button btnAccount;
    @FXML
    private Button btnCustomer;
    @FXML
    private Button btnService;
    @FXML
    private Button btnSurcharge;
    @FXML
    private Button btnStaff;
    @FXML
    private Button btnShift;
    @FXML
    private Button btnDocument;
    @FXML
    private Button btnPromo;
    @FXML
    private Button btnStat;
    @FXML
    private Button btnChatbot;
    @FXML
    private Button btnHelp;

    private Button currentActiveBtn;
    private ContextMenu profileMenu;
    private final Map<String, Parent> viewCache = new HashMap<>();
    private final Map<String, Object> controllerCache = new HashMap<>();
    private final AuthService authService = new AuthService();
    private final AdministrationService adminService = new AdministrationService();
    private boolean sidebarCollapsed = false;
    private boolean currentUserReceptionist = false;

    @FXML
    public void initialize() {
        instance = this;

        Rectangle contentClip = new Rectangle();
        contentClip.widthProperty().bind(contentArea.widthProperty());
        contentClip.heightProperty().bind(contentArea.heightProperty());
        contentArea.setClip(contentClip);

        UserAccount currentUser = SessionManager.getInstance().getCurrentUser();
        if (currentUser != null) {
            lblUserName.setText(currentUser.getRoleName() + " — " + currentUser.getUsername());
            applyRoleBasedMenuVisibility(currentUser);
        }

        currentActiveBtn = btnDashboard;
        setupProfileMenu();
        startRealtimeClock();
        loadContent(currentUserReceptionist ? ViewRoutes.RECEPTION_DASHBOARD : ViewRoutes.DASHBOARD_HOME);
        // LoginLoadingController already preloads module views before opening main shell.
        // Running a second warmup here reloads the same heavy screens and causes UI jank.
    }

    @FXML
    public void handleToggleSidebar(ActionEvent event) {
        if (sidebar == null) {
            return;
        }
        sidebarCollapsed = !sidebarCollapsed;
        sidebar.setVisible(!sidebarCollapsed);
        sidebar.setManaged(!sidebarCollapsed);
        if (btnSidebarToggle != null) {
            btnSidebarToggle.setText(sidebarCollapsed ? "☰" : "☷");
        }
        if (contentArea != null) {
            contentArea.applyCss();
            contentArea.layout();
        }
        Object bookingCtrl = controllerCache.get(ViewRoutes.BOOKING_HUB);
        if (bookingCtrl instanceof BookingController bookingController) {
            bookingController.requestImmediateLayoutSyncFromShell(sidebarCollapsed);
        }
    }

    private void applyRoleBasedMenuVisibility(UserAccount user) {
        try {
            if (user.getStaffId() == null || user.getStaffId().isBlank()) {
                hideMenuButtons(btnReceptionShiftSchedule, btnReceptionRoom);
                return;
            }
            Staff staff = adminService.findStaffById(user.getStaffId());
            if (staff == null) {
                return;
            }
            String staffPosition = staff.getStaffPosition();
            boolean receptionist = isReceptionistPosition(staffPosition);
            boolean manager = isManagerPosition(staffPosition);
            if (receptionist) {
                currentUserReceptionist = true;
                hideMenuGroup(btnHotelManagement, hotelSubMenu);
                hideMenuButtons(btnStaff, btnAccount, btnShift, btnService, btnSurcharge, btnPromo, btnStat);
            } else {
                hideMenuButtons(btnReceptionShiftSchedule, btnReceptionRoom);
            }
            if (manager) {
                hideMenuButtons(btnReceptionShiftSchedule, btnReceptionRoom);
                hideMenuGroup(btnBooking, bookingSubMenu);
                hideMenuGroup(btnStayManagement, staySubMenu);
            }
        } catch (Exception ignored) {
            // non-fatal
        }
    }

    private boolean isReceptionistPosition(String value) {
        if (value == null || value.isBlank()) {
            return false;
        }
        String normalized = value.trim();
        return "Receptionist".equalsIgnoreCase(normalized) || "Lễ tân".equalsIgnoreCase(normalized);
    }

    private boolean isManagerPosition(String value) {
        if (value == null || value.isBlank()) {
            return false;
        }
        String normalized = value.trim();
        return "Manager".equalsIgnoreCase(normalized) || "Quản lý".equalsIgnoreCase(normalized);
    }

    private void hideMenuGroup(Button parent, VBox submenu) {
        if (parent != null) {
            parent.setVisible(false);
            parent.setManaged(false);
        }
        if (submenu != null) {
            submenu.setVisible(false);
            submenu.setManaged(false);
        }
    }

    private void hideMenuButtons(Button... buttons) {
        for (Button btn : buttons) {
            if (btn != null) {
                btn.setVisible(false);
                btn.setManaged(false);
            }
        }
    }

    private void startRealtimeClock() {
        if (lblClock == null) {
            return;
        }
        String[] dayNames = {"Thứ Hai", "Thứ Ba", "Thứ Tư", "Thứ Năm", "Thứ Sáu", "Thứ Bảy", "Chủ Nhật"};
        DateTimeFormatter timeFmt = DateTimeFormatter.ofPattern("dd/MM/yyyy · HH:mm:ss");

        LocalDateTime now = LocalDateTime.now();
        String dayName = dayNames[now.getDayOfWeek().getValue() - 1];
        lblClock.setText(dayName + ", " + now.format(timeFmt));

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

        MenuItem itemChangePass = new MenuItem("Đổi mật khẩu");
        MenuItem itemProfile = new MenuItem("Thông tin tài khoản");
        MenuItem itemLogout = new MenuItem("Đăng xuất");

        itemChangePass.setOnAction(e -> {
            if (txtOldPass != null) {
                txtOldPass.clear();
            }
            if (txtNewPass != null) {
                txtNewPass.clear();
            }
            if (txtConfirmPass != null) {
                txtConfirmPass.clear();
            }
            overlayPane.setVisible(true);
        });

        itemProfile.setOnAction(e -> {
            if (currentActiveBtn != null) {
                currentActiveBtn.getStyleClass().remove("active-menu-item");
            }
            if (btnAccount != null) {
                btnAccount.getStyleClass().add("active-menu-item");
                currentActiveBtn = btnAccount;
            }
            loadContent(ViewRoutes.ACCOUNT_LIST);
            Object c = controllerCache.get(ViewRoutes.ACCOUNT_LIST);
            if (c instanceof AccountListController a) {
                a.refresh();
            }
        });

        itemLogout.setOnAction(e -> {
            boolean confirm = ModalUtils.showConfirmation("Xác nhận", "Đăng xuất khỏi hệ thống?");
            if (confirm) {
                SessionManager.getInstance().logout();
                try {
                    MainApp.setRoot(ViewRoutes.LOGIN, "LeViTiM Hotel — Sign in", 1050, 700);
                } catch (Exception ex) {
                    ex.printStackTrace();
                }
            }
        });

        profileMenu.getItems().addAll(itemChangePass, itemProfile, itemLogout);
    }

    @FXML
    public void handleCloseChangePass(ActionEvent event) {
        overlayPane.setVisible(false);
    }

    @FXML
    public void handleConfirmChangePass(ActionEvent event) {
        UserAccount currentUser = SessionManager.getInstance().getCurrentUser();
        if (currentUser == null) {
            return;
        }

        String oldP = txtOldPass.getText();
        String newP = txtNewPass.getText();
        String confP = txtConfirmPass.getText();

        if (oldP.isEmpty() || newP.isEmpty() || confP.isEmpty()) {
            ModalUtils.showError("Cảnh báo", "Vui lòng nhập đầy đủ các trường.");
            return;
        }

        if (!newP.equals(confP)) {
            ModalUtils.showError("Lỗi", "Mật khẩu mới và nhập lại không khớp!");
            return;
        }

        try {
            authService.changePassword(currentUser.getUsername(), oldP, newP);
            ModalUtils.showInfo("Thành công", "Mật khẩu đã được đổi. Vui lòng đăng nhập lại.");
            overlayPane.setVisible(false);
            SessionManager.getInstance().logout();
            MainApp.setRoot(ViewRoutes.LOGIN, "LeViTiM Hotel — Sign in", 1050, 700);
        } catch (Exception ex) {
            ModalUtils.showError("Thất bại", ex.getMessage());
        }
    }

    @FXML
    public void handleProfileClick(MouseEvent event) {
        Node source = (Node) event.getSource();
        profileMenu.show(source, javafx.geometry.Side.BOTTOM, 0, 10);
    }

    @FXML
    public void handleNav(ActionEvent event) {
        Button clickedBtn = (Button) event.getSource();
        if (clickedBtn == btnBooking) {
            toggleBookingSubMenu();
            return;
        }
        if (clickedBtn == btnStayManagement) {
            toggleSubMenu(staySubMenu);
            return;
        }
        if (clickedBtn == btnHotelManagement) {
            toggleSubMenu(hotelSubMenu);
            return;
        }
        if (clickedBtn != btnCustomer) {
            BookingGuestPickerContext.cancelPick();
        }

        if (currentActiveBtn != null) {
            currentActiveBtn.getStyleClass().remove("active-menu-item");
        }
        clickedBtn.getStyleClass().add("active-menu-item");
        currentActiveBtn = clickedBtn;

        if (clickedBtn == btnDashboard) {
            loadContent(currentUserReceptionist ? ViewRoutes.RECEPTION_DASHBOARD : ViewRoutes.DASHBOARD_HOME);
        } else if (clickedBtn == btnReceptionShiftSchedule) {
            loadContent(ViewRoutes.RECEPTION_SCHEDULE);
        } else if (clickedBtn == btnReceptionRoom) {
            loadContent(ViewRoutes.RECEPTION_ROOM);
        } else if (clickedBtn == btnBookingCreate) {
            loadContent(ViewRoutes.BOOKING_HUB);
            showBookingSection("create");
        } else if (clickedBtn == btnBookingList) {
            loadContent(ViewRoutes.BOOKING_HUB);
            showBookingSection("list");
        } else if (clickedBtn == btnBookingCheckin) {
            loadContent(ViewRoutes.BOOKING_HUB);
            showBookingSection("checkin");
        } else if (clickedBtn == btnBookingCheckout) {
            loadContent(ViewRoutes.BOOKING_HUB);
            showBookingSection("checkout");
        } else if (clickedBtn == btnBookingWalkin) {
            loadContent(ViewRoutes.BOOKING_HUB);
            showBookingSection("walkin");
        } else if (clickedBtn == btnStayService) {
            loadContent(ViewRoutes.BOOKING_HUB);
            showBookingSection("stay");
        } else if (clickedBtn == btnStayChangeRoom) {
            loadContent(ViewRoutes.BOOKING_HUB);
            showBookingSection("staychange");
        } else if (clickedBtn == btnStayExtension) {
            loadContent(ViewRoutes.BOOKING_HUB);
            showBookingSection("stayextend");
        } else if (clickedBtn == btnRoom) {
            loadContent(ViewRoutes.ROOM_LIST);
        } else if (clickedBtn == btnCustomer) {
            loadContent(ViewRoutes.CUSTOMER_LIST);
            refreshCustomerGuestPickBanner();
        } else if (clickedBtn == btnDocument) {
            loadContent(ViewRoutes.DOCUMENT_HUB);
        } else if (clickedBtn == btnAccount) {
            loadContent(ViewRoutes.ACCOUNT_LIST);
            Object c = controllerCache.get(ViewRoutes.ACCOUNT_LIST);
            if (c instanceof AccountListController a) {
                a.refresh();
            }
        } else if (clickedBtn == btnStaff) {
            loadContent(ViewRoutes.STAFF_LIST);
            Object c = controllerCache.get(ViewRoutes.STAFF_LIST);
            if (c instanceof StaffListController s) {
                s.refresh();
            }
        } else if (clickedBtn == btnService) {
            loadContent(ViewRoutes.SERVICE_CATALOG);
            Object c = controllerCache.get(ViewRoutes.SERVICE_CATALOG);
            if (c instanceof ServiceCatalogController s) {
                s.refresh();
            }
        } else if (clickedBtn == btnSurcharge) {
            loadContent(ViewRoutes.SURCHARGE_HUB);
            Object c = controllerCache.get(ViewRoutes.SURCHARGE_HUB);
            if (c instanceof SurchargeHubController s) {
                s.refresh();
            }
        } else if (clickedBtn == btnPromo) {
            loadContent(ViewRoutes.PROMO_CATALOG);
            Object c = controllerCache.get(ViewRoutes.PROMO_CATALOG);
            if (c instanceof PromoCatalogController p) {
                p.refresh();
            }
        } else if (clickedBtn == btnShift) {
            loadContent(ViewRoutes.SHIFT_CATALOG);
            Object c = controllerCache.get(ViewRoutes.SHIFT_CATALOG);
            if (c instanceof ShiftCatalogController s) {
                s.refresh();
            }
        } else if (clickedBtn == btnStat) {
            loadContent(ViewRoutes.STATISTICS_DASHBOARD);
            Object c = controllerCache.get(ViewRoutes.STATISTICS_DASHBOARD);
            if (c instanceof StatisticsDashboardController s) {
                s.refresh();
            }
        } else if (clickedBtn == btnChatbot
                || clickedBtn == btnHelp) {
            showFeaturePlaceholder(clickedBtn.getText());
        }
    }

    private void toggleBookingSubMenu() {
        toggleSubMenu(bookingSubMenu);
    }

    private void toggleSubMenu(VBox menu) {
        if (menu == null) {
            return;
        }
        boolean show = !menu.isVisible();
        menu.setVisible(show);
        menu.setManaged(show);
    }

    private void showBookingSection(String section) {
        Object c = controllerCache.get(ViewRoutes.BOOKING_HUB);
        if (c instanceof BookingController bookingController) {
            bookingController.showBookingSection(section);
        }
    }

    private void showFeaturePlaceholder(String featureTitle) {
        contentArea.getChildren().clear();
        Label lbl = new Label("Module \"" + featureTitle + "\" — migration in progress (see docs/gui_migration_target_map.md).");
        lbl.setStyle("-fx-font-size: 16px; -fx-text-fill: #94a3b8; -fx-padding: 24;");
        lbl.setWrapText(true);
        contentArea.getChildren().add(lbl);
    }

    /**
     * Mở danh sách khách từ form đặt phòng (chọn nhiều khách rồi quay lại phiếu).
     */
    public void showCustomerListFromBookingPicker() {
        if (currentActiveBtn != null) {
            currentActiveBtn.getStyleClass().remove("active-menu-item");
        }
        if (btnCustomer != null) {
            btnCustomer.getStyleClass().add("active-menu-item");
            currentActiveBtn = btnCustomer;
        }
        loadContent(ViewRoutes.CUSTOMER_LIST);
        refreshCustomerGuestPickBanner();
    }

    public void returnToBookingAfterGuestSelection() {
        if (currentActiveBtn != null) {
            currentActiveBtn.getStyleClass().remove("active-menu-item");
        }
        if (btnBooking != null) {
            btnBooking.getStyleClass().add("active-menu-item");
            currentActiveBtn = btnBooking;
        }
        loadContent(ViewRoutes.BOOKING_HUB);
        Object bc = controllerCache.get(ViewRoutes.BOOKING_HUB);
        if (bc instanceof BookingController b) {
            b.afterReturnFromGuestPicker();
        }
    }

    private void refreshCustomerGuestPickBanner() {
        Object ctrl = controllerCache.get(ViewRoutes.CUSTOMER_LIST);
        if (ctrl instanceof CustomerListController c) {
            c.refreshGuestPickBanner();
        }
    }

    public void loadContent(String fxmlFile) {
        try {
            Parent view = getOrLoadView(fxmlFile);
            prepareContentView(view);
            contentArea.getChildren().clear();
            contentArea.getChildren().add(view);
        } catch (Exception e) {
            contentArea.getChildren().clear();
            Label errorLbl = new Label("Lỗi tải giao diện: " + fxmlFile + "\n" + formatLoadFailure(e));
            errorLbl.setStyle("-fx-font-size: 14px; -fx-text-fill: #ef4444; -fx-padding: 30;");
            errorLbl.setWrapText(true);
            contentArea.getChildren().add(errorLbl);
        }
    }

    private static String formatLoadFailure(Throwable e) {
        StringBuilder sb = new StringBuilder();
        Throwable cur = e;
        int depth = 0;
        while (cur != null && depth < 6) {
            if (depth > 0) {
                sb.append("\nCaused by: ");
            }
            sb.append(cur.getClass().getSimpleName()).append(": ").append(cur.getMessage());
            cur = cur.getCause();
            depth++;
        }
        return sb.toString();
    }

    private Parent getOrLoadView(String fxmlFile) throws Exception {
        Parent cached = viewCache.get(fxmlFile);
        if (cached != null) {
            return cached;
        }
        URL location = MainShellController.class.getResource(fxmlFile);
        if (location == null) {
            throw new IllegalStateException(
                    "Không tìm thấy FXML trên classpath (kiểm tra Maven compile / resources): " + fxmlFile);
        }
        FXMLLoader loader = new FXMLLoader(location);
        loader.setClassLoader(MainShellController.class.getClassLoader());
        Parent view = loader.load();
        viewCache.put(fxmlFile, view);
        controllerCache.put(fxmlFile, loader.getController());
        return view;
    }

    private void prepareContentView(Parent view) {
        StackPane.setAlignment(view, Pos.TOP_LEFT);
        if (view instanceof Region region) {
            region.setMinSize(0, 0);
            region.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        }
    }

}

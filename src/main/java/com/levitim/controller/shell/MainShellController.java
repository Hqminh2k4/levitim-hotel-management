package com.levitim.controller.shell;

import com.levitim.app.MainApp;
import com.levitim.config.ViewRoutes;
import com.levitim.controller.admin.AccountListController;
import com.levitim.controller.auth.LoginController;
import com.levitim.controller.admin.PromoCatalogController;
import com.levitim.controller.admin.ServiceCatalogController;
import com.levitim.controller.admin.SurchargeHubController;
import com.levitim.controller.admin.ShiftCatalogController;
import com.levitim.controller.admin.StaffListController;
import com.levitim.controller.admin.StatisticsDashboardController;
import com.levitim.controller.booking.BookingController;
import com.levitim.controller.customer.CustomerListController;
import com.levitim.controller.dashboard.DashboardHomeController;
import com.levitim.controller.reception.ReceptionistDashboardController;
import com.levitim.dao.impl.ExpenseVoucherDAO;
import com.levitim.entities.ExpenseVoucher;
import com.levitim.entities.Staff;
import com.levitim.entities.UserAccount;
import com.levitim.services.AuthService;
import com.levitim.services.impl.AdministrationService;
import com.levitim.services.impl.LocalNotificationServer;
import com.levitim.services.impl.ReceptionistService;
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
import javafx.scene.control.SeparatorMenuItem;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Rectangle;
import javafx.util.Duration;

import javax.mail.MessagingException;
import java.awt.Desktop;
import java.io.InputStream;
import java.math.BigDecimal;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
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
    private StackPane contentArea;
    @FXML
    private Label lblUserName;
    @FXML
    private StackPane overlayPane;
    private Node changePasswordPanel;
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
    private Label lblNotificationBadge;
    @FXML
    private VBox chatPanel;
    @FXML
    private StackPane chatFloatingButton;
    @FXML
    private Label lblChatBadge;
    @FXML
    private Label lblChatStatus;
    @FXML
    private ScrollPane chatScrollPane;
    @FXML
    private VBox chatThreadsBox;
    @FXML
    private VBox chatMessagesBox;
    @FXML
    private TextField txtChatMessage;
    @FXML
    private StackPane expenseOverlay;
    @FXML
    private TextField txtExpenseAmount;
    @FXML
    private TextArea txtExpenseRemarks;
    @FXML
    private Label lblExpenseStatus;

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
    private Button btnExpenseRequest;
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
    private ContextMenu notificationMenu;
    private final Map<String, Parent> viewCache = new HashMap<>();
    private final Map<String, Object> controllerCache = new HashMap<>();
    private final AuthService authService = new AuthService();
    private final AdministrationService adminService = new AdministrationService();
    private final ReceptionistService receptionistService = new ReceptionistService();
    private boolean sidebarCollapsed = false;
    private boolean currentUserReceptionist = false;
    private boolean currentUserManager = false;
    private long renderedChatRevision = -1;
    private int unreadChatCount = 0;
    private String activeChatConversationId;
    private double chatDragParentX;
    private double chatDragParentY;
    private double chatButtonStartLeft;
    private double chatButtonStartTop;
    private boolean chatDragged;

    @FXML
    public void initialize() {
        instance = this;

        Rectangle contentClip = new Rectangle();
        contentClip.widthProperty().bind(contentArea.widthProperty());
        contentClip.heightProperty().bind(contentArea.heightProperty());
        contentArea.setClip(contentClip);
        if (expenseOverlay != null) {
            expenseOverlay.managedProperty().bind(expenseOverlay.visibleProperty());
        }
        if (overlayPane != null && !overlayPane.getChildren().isEmpty()) {
            changePasswordPanel = overlayPane.getChildren().get(0);
        }
        if (chatPanel != null) {
            chatPanel.managedProperty().bind(chatPanel.visibleProperty());
        }
        setupDraggableChatButton();
        setupSidebarIcons();

        UserAccount currentUser = SessionManager.getInstance().getCurrentUser();
        if (currentUser != null) {
            lblUserName.setText(currentUser.getRoleName() + " — " + currentUser.getUsername());
            configureLocalNotificationIdentity(currentUser);
            applyRoleBasedMenuVisibility(currentUser);
        }

        currentActiveBtn = btnDashboard;
        setupProfileMenu();
        setupNotificationMenu();
        startRealtimeClock();
        startNotificationPolling();
        loadContent(currentUserReceptionist ? ViewRoutes.RECEPTION_DASHBOARD : ViewRoutes.DASHBOARD_HOME);
        // LoginLoadingController already preloads module views before opening main shell.
        // Running a second warmup here reloads the same heavy screens and causes UI jank.
    }

    private void setupSidebarIcons() {
        setMenuIcon(btnDashboard, "🏠", "icon-indigo");
        setMenuIcon(btnReceptionShiftSchedule, "📅", "icon-violet");
        setMenuIcon(btnReceptionRoom, "🛏", "icon-cyan");
        setMenuIcon(btnBooking, "📋", "icon-emerald");
        setMenuIcon(btnBookingCreate, "📝", "icon-emerald");
        setMenuIcon(btnBookingList, "📑", "icon-indigo");
        setMenuIcon(btnBookingCheckin, "🔑", "icon-cyan");
        setMenuIcon(btnBookingCheckout, "↗", "icon-orange");
        setMenuIcon(btnBookingWalkin, "🚶", "icon-violet");
        setMenuIcon(btnStayManagement, "🧳", "icon-teal");
        setMenuIcon(btnStayService, "🛎", "icon-amber");
        setMenuIcon(btnStayChangeRoom, "⇄", "icon-cyan");
        setMenuIcon(btnStayExtension, "⏱", "icon-violet");
        setMenuIcon(btnHotelManagement, "🏨", "icon-blue");
        setMenuIcon(btnRoom, "🚪", "icon-cyan");
        setMenuIcon(btnAccount, "🔐", "icon-indigo");
        setMenuIcon(btnService, "☕", "icon-amber");
        setMenuIcon(btnSurcharge, "!", "icon-orange");
        setMenuIcon(btnStaff, "🪪", "icon-teal");
        setMenuIcon(btnShift, "🕒", "icon-violet");
        setMenuIcon(btnPromo, "%", "icon-rose");
        setMenuIcon(btnCustomer, "👥", "icon-rose");
        setMenuIcon(btnDocument, "🧾", "icon-amber");
        setMenuIcon(btnExpenseRequest, "$", "icon-orange");
        setMenuIcon(btnStat, "📊", "icon-lime");
        setMenuIcon(btnChatbot, "✦", "icon-fuchsia");
        setMenuIcon(btnHelp, "?", "icon-slate");
    }

    private void setMenuIcon(Button button, String icon, String colorClass) {
        if (button == null) {
            return;
        }
        Label badge = new Label(icon);
        badge.getStyleClass().addAll("menu-icon-badge", colorClass);
        button.setGraphic(badge);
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
                currentUserManager = true;
                hideMenuButtons(btnReceptionShiftSchedule, btnReceptionRoom);
                hideMenuGroup(btnBooking, bookingSubMenu);
                hideMenuGroup(btnStayManagement, staySubMenu);
            }
        } catch (Exception ignored) {
            // non-fatal
        }
        if (user.getRoleName() != null && user.getRoleName().toLowerCase().contains("admin")) {
            currentUserManager = true;
        }
    }

    private void configureLocalNotificationIdentity(UserAccount user) {
        String staffPosition = "";
        try {
            if (user.getStaffId() != null && !user.getStaffId().isBlank()) {
                Staff staff = adminService.findStaffById(user.getStaffId());
                if (staff != null && staff.getStaffPosition() != null) {
                    staffPosition = staff.getStaffPosition();
                }
            }
        } catch (Exception ignored) {
            // Identity is best-effort; roleName still lets ADMIN accounts receive manager notifications.
        }
        LocalNotificationServer.getInstance().setIdentity(user.getUsername(), user.getRoleName(), staffPosition);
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
            showChangePasswordOverlay();
        });

        itemProfile.setOnAction(e -> {
            showAccountInfoPanel();
        });

        itemLogout.setOnAction(e -> {
            boolean confirm = ModalUtils.showConfirmation("Xác nhận", "Đăng xuất khỏi hệ thống?");
            if (confirm) {
                // Hỏi lưu mật khẩu
                UserAccount user = SessionManager.getInstance().getCurrentUser();
                String password = SessionManager.getInstance().getCurrentPassword();
                if (user != null && password != null && !password.isEmpty()) {
                    boolean savePass = ModalUtils.showSavePasswordConfirmation();
                    if (savePass) {
                        LoginController.saveCredentials(user.getUsername(), password);
                    } else {
                        LoginController.clearCredentials();
                    }
                } else {
                    LoginController.clearCredentials();
                }

                viewCache.clear();
                controllerCache.clear();
                SessionManager.getInstance().logout();
                try {
                    MainApp.setRoot(ViewRoutes.LOGIN, "LeViTiM Hotel — Sign in", 1050, 700);
                } catch (Exception ex) {
                    ModalUtils.showError("Đăng xuất", "Không quay lại được màn hình đăng nhập: " + ex.getMessage());
                }
            }
        });

        profileMenu.getItems().addAll(itemChangePass, itemProfile, itemLogout);
    }

    private void showChangePasswordOverlay() {
        if (txtOldPass != null) {
            txtOldPass.clear();
        }
        if (txtNewPass != null) {
            txtNewPass.clear();
        }
        if (txtConfirmPass != null) {
            txtConfirmPass.clear();
        }
        if (overlayPane != null) {
            if (changePasswordPanel != null) {
                overlayPane.getChildren().setAll(changePasswordPanel);
            }
            overlayPane.setVisible(true);
            overlayPane.toFront();
        }
    }

    private void showAccountInfoPanel() {
        UserAccount account = SessionManager.getInstance().getCurrentUser();
        if (account == null) {
            ModalUtils.showError("Thông tin tài khoản", "Không tìm thấy tài khoản đang đăng nhập.");
            return;
        }
        Staff staff = null;
        try {
            if (account.getStaffId() != null && !account.getStaffId().isBlank()) {
                staff = adminService.findStaffById(account.getStaffId());
            }
        } catch (RuntimeException ignored) {
            // Hồ sơ nhân viên chỉ là thông tin bổ sung; vẫn hiển thị được thông tin tài khoản.
        }

        VBox card = new VBox(0);
        card.setMaxWidth(620);
        card.setMaxHeight(720);
        card.setStyle("-fx-background-color: white; -fx-background-radius: 22px; -fx-effect: dropshadow(three-pass-box, rgba(0,0,0,0.24), 28, 0, 0, 10); -fx-border-color: #dbeafe; -fx-border-radius: 22px;");

        HBox header = new HBox(14);
        header.setAlignment(Pos.CENTER_LEFT);
        header.setStyle("-fx-padding: 18 24; -fx-background-color: linear-gradient(to right, #2563eb 0%, #0f766e 100%); -fx-background-radius: 22 22 0 0;");
        Label avatar = new Label(accountInitial(staff, account));
        avatar.setMinSize(48, 48);
        avatar.setPrefSize(48, 48);
        avatar.setAlignment(Pos.CENTER);
        avatar.setStyle("-fx-background-color: rgba(255,255,255,0.92); -fx-background-radius: 14px; -fx-text-fill: #1d4ed8; -fx-font-size: 19px; -fx-font-weight: 900;");
        VBox headerText = new VBox(4);
        Label title = new Label("Thông tin tài khoản");
        title.setStyle("-fx-text-fill: white; -fx-font-size: 22px; -fx-font-weight: 900;");
        Label subtitle = new Label(displayName(staff, account));
        subtitle.setStyle("-fx-text-fill: rgba(255,255,255,0.86); -fx-font-size: 13px; -fx-font-weight: 700;");
        headerText.getChildren().addAll(title, subtitle);
        header.getChildren().addAll(avatar, headerText);

        VBox body = new VBox(12);
        body.setStyle("-fx-padding: 18 24;");
        Label personalTitle = sectionTitle("Thông tin cá nhân");
        body.getChildren().add(personalTitle);
        body.getChildren().add(accountInfoRow("Mã nhân viên", safe(account.getStaffId())));
        body.getChildren().add(accountInfoRow("Họ tên", staff != null ? safe(staff.getFullName()) : "-"));
        body.getChildren().add(accountInfoRow("Chức vụ", staff != null ? positionLabel(staff.getStaffPosition()) : positionLabel(account.getRoleName())));
        body.getChildren().add(accountInfoRow("Giới tính", staff != null ? genderLabel(staff.getGender()) : "-"));
        body.getChildren().add(accountInfoRow("Ngày sinh", staff != null ? dateLabel(staff.getDateOfBirth()) : "-"));
        body.getChildren().add(accountInfoRow("Số điện thoại", staff != null ? safe(staff.getPhone()) : "-"));
        body.getChildren().add(accountInfoRow("Email", staff != null ? safe(staff.getEmail()) : "-"));

        Label accountTitle = sectionTitle("Thông tin đăng nhập");
        accountTitle.setStyle(accountTitle.getStyle() + "-fx-padding: 8 0 0 0;");
        body.getChildren().add(accountTitle);
        body.getChildren().add(accountInfoRow("Mã tài khoản", safe(account.getAccountId())));
        body.getChildren().add(accountInfoRow("Tên đăng nhập", safe(account.getUsername())));
        body.getChildren().add(accountInfoRow("Vai trò", positionLabel(account.getRoleName())));
        body.getChildren().add(passwordInfoRow());
        body.getChildren().add(accountInfoRow("Trạng thái", Boolean.FALSE.equals(account.getIsActive()) ? "Đã khóa" : "Đang hoạt động"));

        ScrollPane bodyScroll = new ScrollPane(body);
        bodyScroll.setFitToWidth(true);
        bodyScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        bodyScroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        bodyScroll.setMaxHeight(560);
        bodyScroll.setStyle("-fx-background-color: transparent; -fx-background: transparent; -fx-padding: 0;");

        HBox footer = new HBox(12);
        footer.setAlignment(Pos.CENTER_RIGHT);
        footer.setStyle("-fx-padding: 14 24 18 24; -fx-background-color: #f8fafc; -fx-background-radius: 0 0 22 22;");
        Button close = new Button("Đóng");
        close.getStyleClass().add("secondary-btn");
        close.setPrefWidth(110);
        close.setPrefHeight(42);
        close.setOnAction(e -> closeMainOverlay());
        footer.getChildren().add(close);

        card.getChildren().addAll(header, bodyScroll, footer);
        if (overlayPane != null) {
            overlayPane.getChildren().setAll(card);
            overlayPane.setVisible(true);
            overlayPane.toFront();
        }
    }

    private Label sectionTitle(String text) {
        Label label = new Label(text);
        label.setStyle("-fx-text-fill: #0f172a; -fx-font-size: 14px; -fx-font-weight: 900;");
        return label;
    }

    private Node accountInfoRow(String labelText, String valueText) {
        HBox row = new HBox(14);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setStyle("-fx-padding: 9 12; -fx-background-color: #f8fafc; -fx-background-radius: 10px; -fx-border-color: #e2e8f0; -fx-border-radius: 10px;");
        Label label = new Label(labelText);
        label.setMinWidth(132);
        label.setStyle("-fx-text-fill: #64748b; -fx-font-size: 12px; -fx-font-weight: 800;");
        Label value = new Label(valueText == null || valueText.isBlank() ? "-" : valueText);
        value.setWrapText(true);
        value.setMaxWidth(Double.MAX_VALUE);
        value.setStyle("-fx-text-fill: #0f172a; -fx-font-size: 13px; -fx-font-weight: 800;");
        HBox.setHgrow(value, Priority.ALWAYS);
        row.getChildren().addAll(label, value);
        return row;
    }

    private Node passwordInfoRow() {
        HBox row = new HBox(14);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setStyle("-fx-padding: 8 12; -fx-background-color: #f8fafc; -fx-background-radius: 10px; -fx-border-color: #e2e8f0; -fx-border-radius: 10px;");
        Label label = new Label("Mật khẩu");
        label.setMinWidth(132);
        label.setStyle("-fx-text-fill: #64748b; -fx-font-size: 12px; -fx-font-weight: 800;");
        Label value = new Label("••••••••");
        value.setWrapText(true);
        value.setMaxWidth(Double.MAX_VALUE);
        value.setStyle("-fx-text-fill: #0f172a; -fx-font-size: 13px; -fx-font-weight: 800;");
        Button toggle = new Button("👁");
        toggle.setMinSize(36, 30);
        toggle.setPrefSize(36, 30);
        toggle.setStyle("-fx-background-color: #e0f2fe; -fx-background-radius: 9px; -fx-text-fill: #1d4ed8; -fx-font-size: 13px; -fx-font-weight: 900; -fx-padding: 0;");
        final boolean[] visible = {false};
        toggle.setOnAction(e -> {
            visible[0] = !visible[0];
            String password = SessionManager.getInstance().getCurrentPassword();
            value.setText(visible[0] ? (password == null || password.isBlank() ? "Không có trong phiên đăng nhập" : password) : "••••••••");
            toggle.setText(visible[0] ? "Ẩn" : "👁");
        });
        HBox.setHgrow(value, Priority.ALWAYS);
        row.getChildren().addAll(label, value, toggle);
        return row;
    }

    private void closeMainOverlay() {
        if (overlayPane != null) {
            if (changePasswordPanel != null) {
                overlayPane.getChildren().setAll(changePasswordPanel);
            }
            overlayPane.setVisible(false);
        }
    }

    private String accountInitial(Staff staff, UserAccount account) {
        String name = displayName(staff, account);
        if (name == null || name.isBlank() || "-".equals(name)) {
            return "TK";
        }
        String[] parts = name.trim().split("\\s+");
        String last = parts[parts.length - 1];
        return last.isBlank() ? "TK" : last.substring(0, 1).toUpperCase();
    }

    private String displayName(Staff staff, UserAccount account) {
        if (staff != null && staff.getFullName() != null && !staff.getFullName().isBlank()) {
            return staff.getFullName().trim();
        }
        return account != null ? safe(account.getUsername()) : "-";
    }

    private String dateLabel(LocalDateTime value) {
        return value == null ? "-" : value.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
    }

    private String genderLabel(Boolean gender) {
        if (gender == null) {
            return "-";
        }
        return gender ? "Nam" : "Nữ";
    }

    private String positionLabel(String raw) {
        if (raw == null || raw.isBlank()) {
            return "-";
        }
        String value = raw.trim();
        if ("ADMIN".equalsIgnoreCase(value) || "Manager".equalsIgnoreCase(value)) {
            return "Quản lý";
        }
        if ("RECEPTIONIST".equalsIgnoreCase(value) || "Receptionist".equalsIgnoreCase(value)) {
            return "Lễ tân";
        }
        return value;
    }

    private String safe(String value) {
        return value == null || value.isBlank() ? "-" : value.trim();
    }

    private void setupNotificationMenu() {
        notificationMenu = new ContextMenu();
        notificationMenu.getStyleClass().add("profile-dropdown");
        refreshNotificationMenu();
    }

    private void startNotificationPolling() {
        updateNotificationBadge();
        updateChatPanel(false);
        Timeline notificationTimeline = new Timeline(new KeyFrame(Duration.seconds(2), e -> {
            updateNotificationBadge();
            updateChatPanel(false);
        }));
        notificationTimeline.setCycleCount(Animation.INDEFINITE);
        notificationTimeline.play();
    }

    private void updateNotificationBadge() {
        if (lblNotificationBadge == null) {
            return;
        }
        long unread = LocalNotificationServer.getInstance().unreadCount();
        lblNotificationBadge.setText(unread > 99 ? "99+" : Long.toString(unread));
        lblNotificationBadge.setVisible(unread > 0);
        lblNotificationBadge.setManaged(unread > 0);
    }

    private void refreshNotificationMenu() {
        if (notificationMenu == null) {
            return;
        }
        notificationMenu.getItems().clear();
        var items = LocalNotificationServer.getInstance().latest();
        if (items.isEmpty()) {
            MenuItem empty = new MenuItem("Chưa có thông báo");
            empty.setDisable(true);
            notificationMenu.getItems().add(empty);
            return;
        }
        int count = Math.min(8, items.size());
        for (int i = 0; i < count; i++) {
            LocalNotificationServer.Notification n = items.get(i);
            MenuItem item = new MenuItem(n.title() + "\n" + n.message() + "\n" + n.createdAt());
            item.setDisable(true);
            notificationMenu.getItems().add(item);
        }
        notificationMenu.getItems().add(new SeparatorMenuItem());
        MenuItem markRead = new MenuItem("Đánh dấu đã đọc");
        markRead.setOnAction(e -> {
            LocalNotificationServer.getInstance().markAllRead();
            updateNotificationBadge();
            refreshNotificationMenu();
        });
        notificationMenu.getItems().add(markRead);
    }

    @FXML
    public void handleCloseChangePass(ActionEvent event) {
        closeMainOverlay();
    }

    private void showExpenseRequestOverlay() {
        if (txtExpenseAmount != null) {
            txtExpenseAmount.clear();
        }
        if (txtExpenseRemarks != null) {
            txtExpenseRemarks.clear();
        }
        if (lblExpenseStatus != null) {
            lblExpenseStatus.setText("Nhập số tiền và nội dung cần quản lý phê duyệt.");
        }
        if (expenseOverlay != null) {
            expenseOverlay.setVisible(true);
            expenseOverlay.toFront();
        }
    }

    @FXML
    public void handleCloseExpenseRequest(ActionEvent event) {
        if (expenseOverlay != null) {
            expenseOverlay.setVisible(false);
        }
    }

    @FXML
    public void handleSubmitExpenseRequest(ActionEvent event) {
        UserAccount currentUser = SessionManager.getInstance().getCurrentUser();
        if (currentUser == null || currentUser.getStaffId() == null || currentUser.getStaffId().isBlank()) {
            ModalUtils.showError("Yêu cầu chi tiền", "Không tìm thấy nhân viên đăng nhập.");
            return;
        }
        try {
            BigDecimal amount = parseMoney(txtExpenseAmount != null ? txtExpenseAmount.getText() : null);
            String voucherId = receptionistService.submitExpenseRequest(
                    currentUser.getStaffId(),
                    amount,
                    txtExpenseRemarks != null ? txtExpenseRemarks.getText() : null);
            if (lblExpenseStatus != null) {
                lblExpenseStatus.setText("Đã ghi " + voucherId + " và gửi thư cho quản lý phê duyệt.");
            }
            ModalUtils.showInfo("Yêu cầu chi tiền", "Đã gửi yêu cầu và ghi nhận phiếu chi " + voucherId + ".");
            if (currentUserReceptionist) {
                loadContent(ViewRoutes.RECEPTION_DASHBOARD);
                Object c = controllerCache.get(ViewRoutes.RECEPTION_DASHBOARD);
                if (c instanceof ReceptionistDashboardController r) {
                    r.refresh();
                }
            }
        } catch (MessagingException ex) {
            ModalUtils.showError("Gửi thư quản lý", ex.getMessage());
        } catch (RuntimeException ex) {
            ModalUtils.showError("Yêu cầu chi tiền", ex.getMessage());
        }
    }

    private static BigDecimal parseMoney(String raw) {
        if (raw == null || raw.isBlank()) {
            return BigDecimal.ZERO;
        }
        String digits = raw.replaceAll("[^0-9]", "");
        return digits.isBlank() ? BigDecimal.ZERO : new BigDecimal(digits);
    }

    private void showExpenseApprovalDialog() {
        try {
            List<ExpenseVoucher> pending = new ExpenseVoucherDAO().findPendingApproval();
            VBox list = new VBox(10);
            list.setStyle("-fx-padding: 14;");
            if (pending.isEmpty()) {
                Label empty = new Label("Không có yêu cầu chi tiền đang chờ duyệt.");
                empty.setStyle("-fx-text-fill: #64748b; -fx-font-weight: 800;");
                list.getChildren().add(empty);
            } else {
                for (ExpenseVoucher voucher : pending) {
                    list.getChildren().add(expenseApprovalRow(voucher));
                }
            }
            ScrollPane scroll = new ScrollPane(list);
            scroll.setFitToWidth(true);
            scroll.setPrefViewportWidth(620);
            scroll.setPrefViewportHeight(420);
            javafx.scene.control.Dialog<Void> dialog = new javafx.scene.control.Dialog<>();
            dialog.setTitle("Duyệt yêu cầu chi tiền");
            dialog.getDialogPane().setContent(scroll);
            dialog.getDialogPane().getButtonTypes().add(javafx.scene.control.ButtonType.CLOSE);
            dialog.showAndWait();
        } catch (SQLException ex) {
            ModalUtils.showError("Phiếu chi", "Không tải được danh sách chờ duyệt: " + ex.getMessage());
        }
    }

    private Node expenseApprovalRow(ExpenseVoucher voucher) {
        VBox box = new VBox(8);
        box.setStyle("-fx-background-color: white; -fx-border-color: #dbeafe; -fx-border-radius: 10; -fx-background-radius: 10; -fx-padding: 12;");
        Label title = new Label(voucher.getVoucherId() + " - " + formatPlainMoney(voucher.getExpenseAmount()));
        title.setStyle("-fx-font-weight: 900; -fx-text-fill: #0f172a; -fx-font-size: 14px;");
        Label meta = new Label("Ca: " + nzText(voucher.getShiftRecordId()) + " | Gửi lúc: " + (voucher.getExpenseDate() == null ? "-" : voucher.getExpenseDate().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"))));
        meta.setStyle("-fx-text-fill: #64748b; -fx-font-weight: 700;");
        Label remarks = new Label(nzText(voucher.getRemarks()));
        remarks.setWrapText(true);
        remarks.setStyle("-fx-text-fill: #334155;");
        TextField approvalRemarks = new TextField();
        approvalRemarks.setPromptText("Ghi chú duyệt/từ chối...");
        approvalRemarks.getStyleClass().add("modern-input");
        Button approve = new Button("Duyệt");
        approve.getStyleClass().add("primary-btn");
        Button reject = new Button("Từ chối");
        reject.getStyleClass().add("secondary-btn");
        approve.setOnAction(e -> approveExpense(voucher, approvalRemarks.getText(), true, box));
        reject.setOnAction(e -> approveExpense(voucher, approvalRemarks.getText(), false, box));
        HBox actions = new HBox(10, approvalRemarks, approve, reject);
        actions.setAlignment(Pos.CENTER_RIGHT);
        HBox.setHgrow(approvalRemarks, javafx.scene.layout.Priority.ALWAYS);
        box.getChildren().addAll(title, meta, remarks, actions);
        return box;
    }

    private void approveExpense(ExpenseVoucher voucher, String remarks, boolean approve, Node row) {
        UserAccount currentUser = SessionManager.getInstance().getCurrentUser();
        if (currentUser == null || currentUser.getStaffId() == null || currentUser.getStaffId().isBlank()) {
            ModalUtils.showError("Phiếu chi", "Không tìm thấy nhân viên quản lý đang đăng nhập.");
            return;
        }
        try {
            if (approve) {
                receptionistService.approveExpenseVoucher(voucher.getVoucherId(), currentUser.getStaffId(), remarks);
            } else {
                receptionistService.rejectExpenseVoucher(voucher.getVoucherId(), currentUser.getStaffId(), remarks);
            }
            row.setDisable(true);
            row.setOpacity(0.55);
            ModalUtils.showInfo("Phiếu chi", approve ? "Đã duyệt phiếu chi." : "Đã từ chối phiếu chi.");
        } catch (RuntimeException ex) {
            ModalUtils.showError("Phiếu chi", ex.getMessage());
        }
    }

    private static String formatPlainMoney(BigDecimal value) {
        if (value == null) {
            return "0đ";
        }
        return String.format("%,.0fđ", value);
    }

    private static String nzText(String value) {
        return value == null || value.isBlank() ? "-" : value.trim();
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

            // Hỏi lưu mật khẩu mới
            boolean savePass = ModalUtils.showSavePasswordConfirmation();
            if (savePass) {
                LoginController.saveCredentials(currentUser.getUsername(), newP);
            } else {
                LoginController.clearCredentials();
            }

            viewCache.clear();
            controllerCache.clear();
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
    public void handleNotificationClick(MouseEvent event) {
        refreshNotificationMenu();
        LocalNotificationServer.getInstance().markAllRead();
        updateNotificationBadge();
        Node source = (Node) event.getSource();
        notificationMenu.show(source, javafx.geometry.Side.BOTTOM, 0, 10);
    }

    @FXML
    public void handleToggleChat() {
        if (chatDragged) {
            chatDragged = false;
            return;
        }
        toggleChatPanel();
    }

    private void setupDraggableChatButton() {
        if (chatFloatingButton == null) {
            return;
        }
        chatFloatingButton.setOnMousePressed(event -> {
            javafx.geometry.Point2D p = chatFloatingButton.getParent().sceneToLocal(event.getSceneX(), event.getSceneY());
            chatDragParentX = p.getX();
            chatDragParentY = p.getY();
            chatButtonStartLeft = currentStackLeft(chatFloatingButton);
            chatButtonStartTop = currentStackTop(chatFloatingButton);
            chatDragged = false;
        });
        chatFloatingButton.setOnMouseDragged(event -> {
            javafx.geometry.Point2D p = chatFloatingButton.getParent().sceneToLocal(event.getSceneX(), event.getSceneY());
            double dx = p.getX() - chatDragParentX;
            double dy = p.getY() - chatDragParentY;
            if (Math.abs(dx) > 3 || Math.abs(dy) > 3) {
                chatDragged = true;
            }
            double nextLeft = clamp(chatButtonStartLeft + dx, 12, chatFloatingButton.getParent().getLayoutBounds().getWidth() - 72);
            double nextTop = clamp(chatButtonStartTop + dy, 12, chatFloatingButton.getParent().getLayoutBounds().getHeight() - 72);
            StackPane.setAlignment(chatFloatingButton, Pos.TOP_LEFT);
            StackPane.setMargin(chatFloatingButton, new javafx.geometry.Insets(nextTop, 0, 0, nextLeft));
            moveChatPanelWithFloatingButton();
        });
        chatFloatingButton.setOnMouseReleased(event -> moveChatPanelWithFloatingButton());
    }

    private void moveChatPanelWithFloatingButton() {
        if (chatPanel == null || chatFloatingButton == null) {
            return;
        }
        StackPane.setAlignment(chatPanel, Pos.TOP_LEFT);
        double left = currentStackLeft(chatFloatingButton);
        double top = currentStackTop(chatFloatingButton);
        double parentW = chatFloatingButton.getParent().getLayoutBounds().getWidth();
        double parentH = chatFloatingButton.getParent().getLayoutBounds().getHeight();
        double panelW = chatPanel.getPrefWidth() > 0 ? chatPanel.getPrefWidth() : 540;
        double panelH = chatPanel.getMaxHeight() > 0 ? chatPanel.getMaxHeight() : 540;
        double panelLeft = clamp(left - panelW + 56, 12, Math.max(12, parentW - panelW - 12));
        double panelTop = clamp(top - panelH - 12, 12, Math.max(12, parentH - panelH - 12));
        StackPane.setMargin(chatPanel, new javafx.geometry.Insets(panelTop, 0, 0, panelLeft));
    }

    private double currentStackLeft(Node node) {
        javafx.geometry.Insets margin = StackPane.getMargin(node);
        if (margin != null && StackPane.getAlignment(node) == Pos.TOP_LEFT) {
            return margin.getLeft();
        }
        double parentW = node.getParent() == null ? 0 : node.getParent().getLayoutBounds().getWidth();
        return Math.max(12, parentW - 84);
    }

    private double currentStackTop(Node node) {
        javafx.geometry.Insets margin = StackPane.getMargin(node);
        if (margin != null && StackPane.getAlignment(node) == Pos.TOP_LEFT) {
            return margin.getTop();
        }
        double parentH = node.getParent() == null ? 0 : node.getParent().getLayoutBounds().getHeight();
        return Math.max(12, parentH - 84);
    }

    private double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(value, max));
    }

    private void toggleChatPanel() {
        if (chatPanel == null) {
            return;
        }
        boolean next = !chatPanel.isVisible();
        chatPanel.setVisible(next);
        if (next) {
            unreadChatCount = 0;
            updateChatBadge();
            updateChatPanel(true);
            if (txtChatMessage != null) {
                txtChatMessage.requestFocus();
            }
        }
    }

    @FXML
    public void handleSendChatMessage(ActionEvent event) {
        if (txtChatMessage == null) {
            return;
        }
        String text = txtChatMessage.getText();
        if (text == null || text.isBlank()) {
            return;
        }
        UserAccount user = SessionManager.getInstance().getCurrentUser();
        String sender = user != null && user.getUsername() != null && !user.getUsername().isBlank()
                ? user.getUsername()
                : "LeViTiM";
        LocalNotificationServer chat = LocalNotificationServer.getInstance();
        String targetConversation = activeChatConversationId == null || activeChatConversationId.isBlank()
                ? chat.defaultChatConversationId()
                : activeChatConversationId;
        if (chat.groupChatId().equals(targetConversation)) {
            chat.sendGroupChat(sender, text.trim());
        } else {
            String recipient = chat.chatConversations().stream()
                    .filter(c -> targetConversation.equals(c.id()))
                    .map(LocalNotificationServer.ChatConversation::peer)
                    .filter(peer -> peer != null && !peer.isBlank())
                    .findFirst()
                    .orElse("MANAGER");
            chat.sendDirectChat(sender, recipient, text.trim());
        }
        txtChatMessage.clear();
        updateChatPanel(true);
    }

    private void updateChatPanel(boolean forceRender) {
        LocalNotificationServer chat = LocalNotificationServer.getInstance();
        var conversations = chat.chatConversations();
        if (activeChatConversationId == null || conversations.stream().noneMatch(c -> activeChatConversationId.equals(c.id()))) {
            activeChatConversationId = chat.defaultChatConversationId();
        }
        long revision = chat.chatRevision();
        if (!forceRender && revision == renderedChatRevision) {
            return;
        }
        if (!forceRender && renderedChatRevision >= 0 && revision > renderedChatRevision
                && (chatPanel == null || !chatPanel.isVisible())) {
            unreadChatCount += (int) Math.min(99, revision - renderedChatRevision);
        }
        renderedChatRevision = revision;
        renderChatThreads(conversations);
        var messages = chat.latestChat(activeChatConversationId);
        LocalNotificationServer.ChatConversation activeConversation = conversations.stream()
                .filter(c -> activeChatConversationId.equals(c.id()))
                .findFirst()
                .orElse(null);
        if (lblChatStatus != null) {
            String title = activeConversation == null ? "Trao đổi" : activeConversation.title();
            lblChatStatus.setText(title + " - " + messages.size() + " tin");
        }
        updateChatBadge();
        if (chatMessagesBox == null) {
            return;
        }
        chatMessagesBox.getChildren().clear();
        if (messages.isEmpty()) {
            Label empty = new Label("Chưa có tin nhắn.");
            empty.getStyleClass().add("chat-bubble-meta");
            chatMessagesBox.getChildren().add(empty);
        } else {
            for (LocalNotificationServer.ChatMessage msg : messages) {
                chatMessagesBox.getChildren().add(chatBubble(msg));
            }
        }
        if (chatScrollPane != null) {
            chatScrollPane.applyCss();
            chatScrollPane.layout();
            chatScrollPane.setVvalue(1.0);
        }
    }

    private void renderChatThreads(List<LocalNotificationServer.ChatConversation> conversations) {
        if (chatThreadsBox == null) {
            return;
        }
        chatThreadsBox.getChildren().clear();
        for (LocalNotificationServer.ChatConversation conversation : conversations) {
            VBox item = new VBox(2);
            item.getStyleClass().add("chat-thread-item");
            if (conversation.id().equals(activeChatConversationId)) {
                item.getStyleClass().add("chat-thread-active");
            }
            Label title = new Label(conversation.title());
            title.getStyleClass().add("chat-thread-title");
            title.setMaxWidth(Double.MAX_VALUE);
            Label meta = new Label(conversation.count() + " tin");
            meta.getStyleClass().add("chat-thread-meta");
            item.getChildren().addAll(title, meta);
            item.setOnMouseClicked(e -> {
                activeChatConversationId = conversation.id();
                updateChatPanel(true);
                if (txtChatMessage != null) {
                    txtChatMessage.requestFocus();
                }
            });
            chatThreadsBox.getChildren().add(item);
        }
    }

    private Node chatBubble(LocalNotificationServer.ChatMessage msg) {
        VBox bubble = new VBox(4);
        bubble.getStyleClass().add("chat-bubble");
        bubble.getStyleClass().add(msg.mine() ? "chat-bubble-mine" : "chat-bubble-peer");
        Label meta = new Label(msg.sender() + " - " + msg.createdAt());
        meta.getStyleClass().add("chat-bubble-meta");
        Label text = new Label(msg.message());
        text.getStyleClass().add("chat-bubble-text");
        text.setWrapText(true);
        bubble.getChildren().addAll(meta, text);

        HBox row = new HBox(bubble);
        row.setAlignment(msg.mine() ? Pos.CENTER_RIGHT : Pos.CENTER_LEFT);
        return row;
    }

    private void updateChatBadge() {
        if (lblChatBadge == null) {
            return;
        }
        lblChatBadge.setText(unreadChatCount > 99 ? "99+" : Integer.toString(unreadChatCount));
        lblChatBadge.setVisible(unreadChatCount > 0);
        lblChatBadge.setManaged(unreadChatCount > 0);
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
            Object c = controllerCache.get(currentUserReceptionist ? ViewRoutes.RECEPTION_DASHBOARD : ViewRoutes.DASHBOARD_HOME);
            if (c instanceof ReceptionistDashboardController r) {
                r.refresh();
            } else if (c instanceof DashboardHomeController d) {
                d.refresh();
            }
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
        } else if (clickedBtn == btnExpenseRequest) {
            if (currentUserManager) {
                showExpenseApprovalDialog();
            } else {
                showExpenseRequestOverlay();
            }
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
        } else if (clickedBtn == btnChatbot) {
            loadContent(ViewRoutes.CHATBOT);
        } else if (clickedBtn == btnHelp) {
            openHelpDocument();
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

    private void openHelpDocument() {
        Path helpPath = Paths.get("docs", "help.html").toAbsolutePath().normalize();
        if (!Desktop.isDesktopSupported() || !Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
            ModalUtils.showError("Trợ giúp", "Máy hiện tại không hỗ trợ mở trình duyệt tự động.\nFile hướng dẫn: " + helpPath);
            return;
        }
        try {
            if (Files.exists(helpPath)) {
                Desktop.getDesktop().browse(helpPath.toUri());
                return;
            }
            try (InputStream input = getClass().getResourceAsStream("/docs/help.html")) {
                if (input == null) {
                    ModalUtils.showError("Trợ giúp", "Không tìm thấy file hướng dẫn trong thư mục docs hoặc trong app.");
                    return;
                }
                Path tempHelp = Files.createTempFile("levitim-help-", ".html");
                Files.copy(input, tempHelp, StandardCopyOption.REPLACE_EXISTING);
                tempHelp.toFile().deleteOnExit();
                Desktop.getDesktop().browse(tempHelp.toUri());
            }
        } catch (Exception ex) {
            ModalUtils.showError("Trợ giúp", "Không mở được tài liệu hướng dẫn: " + ex.getMessage());
        }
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
        if (bookingSubMenu != null) {
            bookingSubMenu.setVisible(true);
            bookingSubMenu.setManaged(true);
        }
        if (btnBookingCreate != null) {
            btnBookingCreate.getStyleClass().add("active-menu-item");
            currentActiveBtn = btnBookingCreate;
        } else if (btnBooking != null) {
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

    public void refreshDashboardHome() {
        Object c = controllerCache.get(ViewRoutes.DASHBOARD_HOME);
        if (c instanceof DashboardHomeController d) {
            d.refresh();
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

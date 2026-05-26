package com.levitim.controller.reception;

import com.levitim.app.MainApp;
import com.levitim.config.ViewRoutes;
import com.levitim.dto.booking.PendingDepositRowDto;
import com.levitim.dto.reception.ReceptionRoomCard;
import com.levitim.dto.reception.ShiftHandoverSnapshot;
import com.levitim.dto.reception.ShiftScheduleRow;
import com.levitim.entities.UserAccount;
import com.levitim.services.ServiceException;
import com.levitim.services.impl.ReceptionistService;
import com.levitim.utils.ModalUtils;
import com.levitim.utils.SessionManager;
import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;

import javax.mail.MessagingException;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class ReceptionistDashboardController {

    private static final DateTimeFormatter DTF = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final DateTimeFormatter DF = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final ReceptionistService service = new ReceptionistService();
    private final NumberFormat vnd = NumberFormat.getNumberInstance(Locale.forLanguageTag("vi-VN"));

    @FXML private Label lblCurrentShift;
    @FXML private Label lblTotalRevenue;
    @FXML private Label lblCash;
    @FXML private Label lblTransfer;
    @FXML private Label lblPaidOut;
    @FXML private Label lblDepositDebt;
    @FXML private TextField txtDepositDebtTotal;
    @FXML private TextField txtDepositDebtCash;
    @FXML private TextField txtDepositDebtTransfer;
    @FXML private VBox boxRoomStatus;
    @FXML private FlowPane flowRoomTypes;
    @FXML private Label lblCheckinCount;
    @FXML private Label lblCheckoutCount;
    @FXML private VBox boxCheckins;
    @FXML private VBox boxCheckouts;
    @FXML private StackPane handoverOverlay;
    @FXML private StackPane otpOverlay;
    @FXML private Label lblHandoverTitle;
    @FXML private TextField txtRecordId;
    @FXML private TextField txtShiftId;
    @FXML private TextField txtStaff;
    @FXML private TextField txtWorkingDate;
    @FXML private TextField txtOpenTime;
    @FXML private TextField txtCloseTime;
    @FXML private TextField txtCash;
    @FXML private TextField txtTransfer;
    @FXML private TextField txtPaidOut;
    @FXML private TextField txtRevenue;
    @FXML private TextArea txtRemarks;
    @FXML private Button btnConfirmHandoverInfo;
    @FXML private Label lblOtpHint;
    @FXML private TextField txtOtp;

    private ShiftHandoverSnapshot currentSnapshot;
    private ShiftHandoverSnapshot handoverSnapshot;

    @FXML
    public void initialize() {
        vnd.setMaximumFractionDigits(0);
        if (handoverOverlay != null) {
            handoverOverlay.managedProperty().bind(handoverOverlay.visibleProperty());
        }
        if (otpOverlay != null) {
            otpOverlay.managedProperty().bind(otpOverlay.visibleProperty());
        }
        Platform.runLater(this::reload);
    }

    public void refresh() {
        reload();
    }

    private void reload() {
        try {
            UserAccount account = SessionManager.getInstance().getCurrentUser();
            String staffId = account != null ? account.getStaffId() : null;
            currentSnapshot = service.currentShift(staffId).orElse(null);
            bindShiftSummary(currentSnapshot);
            renderRooms(service.listRoomCards());
            renderMovements();
        } catch (RuntimeException ex) {
            ModalUtils.showError("Tổng quan lễ tân", ex.getMessage());
        }
    }

    @FXML
    public void handleHandover(ActionEvent event) {
        UserAccount account = SessionManager.getInstance().getCurrentUser();
        if (account == null || account.getStaffId() == null) {
            ModalUtils.showError("Bàn giao ca", "Không tìm thấy nhân viên đăng nhập.");
            return;
        }
        try {
            handoverSnapshot = service.prepareCloseShift(account.getStaffId(), txtRemarks != null ? txtRemarks.getText() : null);
            fillHandoverForm(handoverSnapshot, false);
            handoverOverlay.setVisible(true);
            handoverOverlay.toFront();
            reload();
        } catch (ServiceException ex) {
            ModalUtils.showError("Bàn giao ca", ex.getMessage());
        }
    }

    @FXML
    public void handlePreviousShift(ActionEvent event) {
        UserAccount account = SessionManager.getInstance().getCurrentUser();
        String staffId = account != null ? account.getStaffId() : null;
        try {
            ShiftHandoverSnapshot previous = service.previousClosedShift(staffId).orElse(null);
            if (previous == null) {
                ModalUtils.showInfo("Ca trước", "Chưa có ca trước đã bàn giao.");
                return;
            }
            fillHandoverForm(previous, true);
            handoverOverlay.setVisible(true);
            handoverOverlay.toFront();
        } catch (ServiceException ex) {
            ModalUtils.showError("Ca trước", ex.getMessage());
        }
    }

    @FXML
    public void handleNextShift(ActionEvent event) {
        UserAccount account = SessionManager.getInstance().getCurrentUser();
        String staffId = account != null ? account.getStaffId() : null;
        try {
            ShiftScheduleRow next = service.nextShiftForReceptionist(staffId).orElse(null);
            if (next == null) {
                ModalUtils.showInfo("Ca sau", "Chưa tìm thấy ca sau trong lịch.");
                return;
            }
            ModalUtils.showInfo("Ca sau",
                    "Mã NV: " + next.staffId()
                            + "\nTên NV: " + next.staffName()
                            + "\nNhận dự kiến: " + fmt(next.scheduledStart())
                            + "\nTrả dự kiến: " + fmt(next.scheduledEnd()));
        } catch (ServiceException ex) {
            ModalUtils.showError("Ca sau", ex.getMessage());
        }
    }

    @FXML
    public void handleCloseHandover(ActionEvent event) {
        handoverOverlay.setVisible(false);
    }

    @FXML
    public void handleConfirmHandoverInfo(ActionEvent event) {
        if (handoverSnapshot == null) {
            ModalUtils.showError("Bàn giao ca", "Chưa có ca cần bàn giao.");
            return;
        }
        sendOtp();
    }

    @FXML
    public void handleResendOtp(ActionEvent event) {
        sendOtp();
    }

    @FXML
    public void handleVerifyOtp(ActionEvent event) {
        if (handoverSnapshot == null) {
            return;
        }
        try {
            service.verifyHandoverOtp(handoverSnapshot.recordId(), txtOtp.getText());
            ModalUtils.showInfo("Bàn giao ca", "Bàn giao ca thành công. Tài khoản sẽ đăng xuất.");
            SessionManager.getInstance().logout();
            MainApp.setRoot(ViewRoutes.LOGIN, "LeViTiM Hotel - Sign in", 1050, 700);
        } catch (Exception ex) {
            ModalUtils.showError("Mã xác nhận", ex.getMessage());
        }
    }

    private void sendOtp() {
        try {
            UserAccount account = SessionManager.getInstance().getCurrentUser();
            String newRemarks = txtRemarks != null ? txtRemarks.getText() : null;
            ShiftHandoverSnapshot snapshotToSend = new ShiftHandoverSnapshot(
                    handoverSnapshot.recordId(),
                    handoverSnapshot.shiftId(),
                    handoverSnapshot.staffId(),
                    handoverSnapshot.staffName(),
                    handoverSnapshot.staffEmail(),
                    handoverSnapshot.workingDate(),
                    handoverSnapshot.floatConfigId(),
                    handoverSnapshot.scheduledStart(),
                    handoverSnapshot.scheduledEnd(),
                    handoverSnapshot.actualOpenTime(),
                    handoverSnapshot.actualCloseTime(),
                    handoverSnapshot.cashCollected(),
                    handoverSnapshot.transferCollected(),
                    handoverSnapshot.transferPaidOut(),
                    handoverSnapshot.shiftRevenue(),
                    newRemarks == null || newRemarks.isBlank() ? null : newRemarks.trim(),
                    handoverSnapshot.vaulted(),
                    handoverSnapshot.activeDepositTotal(),
                    handoverSnapshot.activeDepositCash(),
                    handoverSnapshot.activeDepositTransfer()
            );
            service.sendHandoverOtpToNextShift(account != null ? account.getStaffId() : null, snapshotToSend);
            if (txtOtp != null) {
                txtOtp.clear();
            }
            if (lblOtpHint != null) {
                lblOtpHint.setText("Mã xác nhận đã gửi tới thư điện tử của lễ tân ca sau. Mã chỉ có hiệu lực 1 phút.");
            }
            otpOverlay.setVisible(true);
            otpOverlay.toFront();
        } catch (MessagingException | ServiceException ex) {
            ModalUtils.showError("Gửi mã xác nhận", ex.getMessage());
        }
    }

    private void bindShiftSummary(ShiftHandoverSnapshot s) {
        if (s == null) {
            lblCurrentShift.setText("Ca hiện tại: chưa mở ca");
            setMoney(lblTotalRevenue, BigDecimal.ZERO);
            setMoney(lblCash, BigDecimal.ZERO);
            setMoney(lblTransfer, BigDecimal.ZERO);
            setMoney(lblPaidOut, BigDecimal.ZERO);
            if (lblDepositDebt != null) {
                setMoney(lblDepositDebt, BigDecimal.ZERO);
            }
            return;
        }
        lblCurrentShift.setText("Ca hiện tại: " + s.shiftId() + " - mở lúc " + fmt(s.actualOpenTime()));
        setMoney(lblTotalRevenue, s.shiftRevenue());
        setMoney(lblCash, s.cashCollected());
        setMoney(lblTransfer, s.transferCollected());
        setMoney(lblPaidOut, s.transferPaidOut());
        if (lblDepositDebt != null) {
            setMoney(lblDepositDebt, s.activeDepositTotal());
        }
    }

    private void fillHandoverForm(ShiftHandoverSnapshot s, boolean readOnly) {
        lblHandoverTitle.setText(readOnly ? "Ca trước - chỉ xem" : "Bàn giao ca");
        txtRecordId.setText(s.recordId());
        txtShiftId.setText(s.shiftId());
        txtStaff.setText(s.staffId() + " - " + s.staffName());
        txtWorkingDate.setText(s.workingDate() == null ? "--" : DF.format(s.workingDate()));
        txtOpenTime.setText(fmt(s.actualOpenTime()));
        txtCloseTime.setText(fmt(s.actualCloseTime()));
        txtCash.setText(formatVnd(s.cashCollected()));
        txtTransfer.setText(formatVnd(s.transferCollected()));
        txtPaidOut.setText(formatVnd(s.transferPaidOut()));
        txtRevenue.setText(formatVnd(s.shiftRevenue()));
        if (txtDepositDebtTotal != null) {
            txtDepositDebtTotal.setText(formatVnd(s.activeDepositTotal()));
        }
        if (txtDepositDebtCash != null) {
            txtDepositDebtCash.setText(formatVnd(s.activeDepositCash()));
        }
        if (txtDepositDebtTransfer != null) {
            txtDepositDebtTransfer.setText(formatVnd(s.activeDepositTransfer()));
        }
        txtRemarks.setText(s.remarks() == null ? "" : s.remarks());
        txtRemarks.setEditable(!readOnly);
        if (btnConfirmHandoverInfo != null) {
            btnConfirmHandoverInfo.setVisible(!readOnly);
            btnConfirmHandoverInfo.setManaged(!readOnly);
        }
        handoverSnapshot = readOnly ? null : s;
    }

    private void renderRooms(List<ReceptionRoomCard> rooms) {
        Map<String, Long> byStatus = new LinkedHashMap<>();
        for (ReceptionRoomCard r : rooms) {
            byStatus.merge(labelStatus(r.statusRoom()), 1L, Long::sum);
        }
        boxRoomStatus.getChildren().clear();
        byStatus.forEach((status, count) -> boxRoomStatus.getChildren().add(statusRow(status, count)));

        Map<String, ReceptionRoomCard> byType = new LinkedHashMap<>();
        for (ReceptionRoomCard room : rooms) {
            byType.putIfAbsent(room.roomTypeId(), room);
        }
        flowRoomTypes.getChildren().clear();
        for (ReceptionRoomCard r : byType.values()) {
            VBox card = new VBox(8);
            card.getStyleClass().add("room-type-card");
            card.setPrefWidth(336);
            card.setMinWidth(300);
            card.setMaxWidth(336);
            Label name = new Label(r.roomTypeName());
            name.getStyleClass().add("room-type-name");
            Label hourly = new Label("Thuê giờ: " + formatVnd(r.hourlyPrice()));
            hourly.getStyleClass().add("sub-text");
            Label nightly = new Label("Nghỉ đêm: " + formatVnd(r.nightlyPrice()));
            nightly.getStyleClass().add("sub-text");
            card.getChildren().addAll(name, hourly, nightly);
            flowRoomTypes.getChildren().add(card);
        }
    }

    private void renderMovements() {
        List<PendingDepositRowDto> checkins = service.todayCheckIns();
        List<PendingDepositRowDto> checkouts = service.todayCheckOuts();
        lblCheckinCount.setText(String.valueOf(checkins.size()));
        lblCheckoutCount.setText(String.valueOf(checkouts.size()));
        renderMovementList(boxCheckins, checkins, true);
        renderMovementList(boxCheckouts, checkouts, false);
    }

    private void renderMovementList(VBox box, List<PendingDepositRowDto> rows, boolean checkin) {
        box.getChildren().clear();
        if (rows.isEmpty()) {
            Label empty = new Label(checkin ? "Không có lượt nhận phòng hôm nay." : "Không có lượt trả phòng hôm nay.");
            empty.getStyleClass().add("sub-text");
            box.getChildren().add(empty);
            return;
        }
        for (PendingDepositRowDto r : rows) {
            HBox row = new HBox(10);
            row.setAlignment(Pos.CENTER_LEFT);
            row.setStyle("-fx-background-color: #f8fafc; -fx-background-radius: 10; -fx-padding: 10;");
            Label room = new Label((r.getRoomName() != null ? r.getRoomName() : r.getRoomId()) + " - " + r.getReservationDetailId());
            room.setStyle("-fx-font-weight: 800; -fx-text-fill: #0f172a;");
            Label guest = new Label(r.getRepresentativeGuestName() == null ? "" : r.getRepresentativeGuestName());
            guest.getStyleClass().add("sub-text");
            Region spacer = new Region();
            HBox.setHgrow(spacer, javafx.scene.layout.Priority.ALWAYS);
            Label time = new Label(fmt(checkin ? r.getExpectedCheckIn() : r.getExpectedCheckOut()));
            time.setStyle("-fx-font-weight: 800; -fx-text-fill: #365cf5;");
            row.getChildren().addAll(room, guest, spacer, time);
            box.getChildren().add(row);
        }
    }

    private HBox statusRow(String label, long count) {
        HBox row = new HBox(8);
        row.setAlignment(Pos.CENTER_LEFT);
        Circle dot = new Circle(5, Color.web(colorHex(label)));
        Label text = new Label(label + ": " + count + " phòng");
        text.getStyleClass().add("sub-text");
        row.getChildren().addAll(dot, text);
        return row;
    }

    private void setMoney(Label label, BigDecimal amount) {
        label.setText(formatVnd(amount));
    }

    private String formatVnd(BigDecimal amount) {
        return vnd.format(amount == null ? BigDecimal.ZERO : amount) + "đ";
    }

    private static String fmt(LocalDateTime dt) {
        return dt == null ? "--" : DTF.format(dt);
    }

    private static String labelStatus(String code) {
        if (code == null) {
            return "--";
        }
        return switch (code) {
            case "Vacant" -> "Trống";
            case "Reserved" -> "Giữ chỗ";
            case "Occupied" -> "Đang ở";
            case "Dirty" -> "Bẩn/chờ dọn";
            case "Cleaning" -> "Đang dọn";
            case "Maintenance" -> "Bảo trì";
            default -> code;
        };
    }

    private static String colorHex(String label) {
        return switch (label) {
            case "Trống" -> "#22c55e";
            case "Giữ chỗ" -> "#3b82f6";
            case "Đang ở" -> "#f97316";
            case "Bẩn/chờ dọn" -> "#ef4444";
            case "Đang dọn" -> "#eab308";
            case "Bảo trì" -> "#8b5cf6";
            default -> "#64748b";
        };
    }
}

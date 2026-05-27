package com.levitim.controller.booking;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.NumberFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;

import javax.mail.MessagingException;

import com.levitim.config.TransferDisplayConfig;
import com.levitim.dto.booking.BookingStayEstimate;
import com.levitim.dto.booking.BookingStayEstimateLine;
import com.levitim.dto.booking.PendingDepositRowDto;
import com.levitim.entities.Guest;
import com.levitim.entities.Staff;
import com.levitim.entities.UserAccount;
import com.levitim.services.ServiceException;
import com.levitim.services.impl.CustomerDisplayServer;
import com.levitim.services.impl.LocalNotificationServer;
import com.levitim.services.impl.PayOsPaymentService;
import com.levitim.utils.BookingIds;
import com.levitim.utils.EmailUtils;
import com.levitim.utils.ModalUtils;
import com.levitim.utils.QrCodeUtil;
import com.levitim.utils.SessionManager;

import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

final class DepositReceiptSectionController {

    private static final DateTimeFormatter DTF_DATETIME_UI = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final DateTimeFormatter DTF_DATE_UI = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final BookingController owner;
    private final NumberFormat vndFormat = NumberFormat.getNumberInstance(Locale.forLanguageTag("vi-VN"));

    private Label bannerCodeLabel;
    private Label bannerSubLabel;
    private Label waitStatusLabel;
    private Label receiptIdLabel;
    private Label reservationIdLabel;
    private Label staffLabel;
    private Label paymentDateLabel;
    private Label guestNameLabel;
    private Label identityLabel;
    private Label phoneLabel;
    private Label emailLabel;
    private Label nationalityLabel;
    private Label addressLabel;
    private Label guestIdLabel;
    private Label staffIdLabel;
    private VBox roomRowsBox;
    private Label checkinDateLabel;
    private Label checkoutDateLabel;
    private Label nightsLabel;
    private Label guestsLabel;
    private Label roomChargeDescLabel;
    private HBox totalRowBox;
    private Label depositDescLabel;
    private Label roomChargeLabel;
    private Label grossLabel;
    private Label depositLabel;
    private Label remainingLabel;
    private Label bankLabel;
    private Label accountLabel;
    private Label accountHolderLabel;
    private Label signGuestLabel;
    private Label signGuestNameHintLabel;
    private Label signGuestTimeLabel;
    private Label signStaffLabel;
    private Label signStaffNameHintLabel;
    private Label signStaffTimeLabel;
    private TextField transferNoteField;
    private TextField cashReceivedField;
    private Label depositChangeLabel;
    private Label paymentStatusLabel;
    private Button confirmButton;
    private Button emailQrButton;
    private Button transferButton;
    private Button cashButton;
    private Button cancelButton;
    private ImageView qrImageView;
    private VBox transferPane;
    private VBox cashPane;
    private HBox qrPane;
    private VBox manualPane;
    private PauseTransition depositPayOsPoller;
    private boolean depositPayOsPollInFlight;

    DepositReceiptSectionController(BookingController owner) {
        this.owner = owner;
        vndFormat.setMaximumFractionDigits(0);
        vndFormat.setMinimumFractionDigits(0);
    }

    void attach(Label bannerCodeLabel,
                Label bannerSubLabel,
                Label waitStatusLabel,
                Label receiptIdLabel,
                Label reservationIdLabel,
                Label staffLabel,
                Label paymentDateLabel,
                Label guestNameLabel,
                Label identityLabel,
                Label phoneLabel,
                Label emailLabel,
                Label nationalityLabel,
                Label addressLabel,
                Label guestIdLabel,
                Label staffIdLabel,
                VBox roomRowsBox,
                Label checkinDateLabel,
                Label checkoutDateLabel,
                Label nightsLabel,
                Label guestsLabel,
                Label roomChargeDescLabel,
                HBox totalRowBox,
                Label depositDescLabel,
                Label roomChargeLabel,
                Label grossLabel,
                Label depositLabel,
                Label remainingLabel,
                Label bankLabel,
                Label accountLabel,
                Label accountHolderLabel,
                Label signGuestLabel,
                Label signGuestNameHintLabel,
                Label signGuestTimeLabel,
                Label signStaffLabel,
                Label signStaffNameHintLabel,
                Label signStaffTimeLabel,
                TextField transferNoteField,
                TextField cashReceivedField,
                Label depositChangeLabel,
                Label paymentStatusLabel,
                Button confirmButton,
                Button emailQrButton,
                Button transferButton,
                Button cashButton,
                Button cancelButton,
                ImageView qrImageView,
                VBox transferPane,
                VBox cashPane,
                HBox qrPane,
                VBox manualPane) {
        this.bannerCodeLabel = bannerCodeLabel;
        this.bannerSubLabel = bannerSubLabel;
        this.waitStatusLabel = waitStatusLabel;
        this.receiptIdLabel = receiptIdLabel;
        this.reservationIdLabel = reservationIdLabel;
        this.staffLabel = staffLabel;
        this.paymentDateLabel = paymentDateLabel;
        this.guestNameLabel = guestNameLabel;
        this.identityLabel = identityLabel;
        this.phoneLabel = phoneLabel;
        this.emailLabel = emailLabel;
        this.nationalityLabel = nationalityLabel;
        this.addressLabel = addressLabel;
        this.guestIdLabel = guestIdLabel;
        this.staffIdLabel = staffIdLabel;
        this.roomRowsBox = roomRowsBox;
        this.checkinDateLabel = checkinDateLabel;
        this.checkoutDateLabel = checkoutDateLabel;
        this.nightsLabel = nightsLabel;
        this.guestsLabel = guestsLabel;
        this.roomChargeDescLabel = roomChargeDescLabel;
        this.totalRowBox = totalRowBox;
        this.depositDescLabel = depositDescLabel;
        this.roomChargeLabel = roomChargeLabel;
        this.grossLabel = grossLabel;
        this.depositLabel = depositLabel;
        this.remainingLabel = remainingLabel;
        this.bankLabel = bankLabel;
        this.accountLabel = accountLabel;
        this.accountHolderLabel = accountHolderLabel;
        this.signGuestLabel = signGuestLabel;
        this.signGuestNameHintLabel = signGuestNameHintLabel;
        this.signGuestTimeLabel = signGuestTimeLabel;
        this.signStaffLabel = signStaffLabel;
        this.signStaffNameHintLabel = signStaffNameHintLabel;
        this.signStaffTimeLabel = signStaffTimeLabel;
        this.transferNoteField = transferNoteField;
        this.cashReceivedField = cashReceivedField;
        this.depositChangeLabel = depositChangeLabel;
        this.paymentStatusLabel = paymentStatusLabel;
        this.confirmButton = confirmButton;
        this.emailQrButton = emailQrButton;
        this.transferButton = transferButton;
        this.cashButton = cashButton;
        this.cancelButton = cancelButton;
        this.qrImageView = qrImageView;
        this.transferPane = transferPane;
        this.cashPane = cashPane;
        this.qrPane = qrPane;
        this.manualPane = manualPane;
    }

    void populateDepositReceiptUi(BookingStayEstimate est,
                                  String reservationId,
                                  LocalDateTime in,
                                  LocalDateTime out,
                                  int adults,
                                  int children,
                                  Guest representativeSnap,
                                  List<String> roomIdsSnap,
                                  List<BookingController.PendingDepositSplit> splits) {
        LocalDateTime now = LocalDateTime.now();
        UserAccount user = SessionManager.getInstance().getCurrentUser();
        String staffId = owner.currentStaffIdForDisplayFromSection();
        Staff staffRow = null;
        if (staffId != null && !staffId.isBlank()) {
            try {
                staffRow = owner.findStaffByIdFromSection(staffId.trim());
            } catch (ServiceException ignored) {
            }
        }
        String staffDisplay;
        if (staffRow != null && staffRow.getFullName() != null && !staffRow.getFullName().isBlank()) {
            staffDisplay = staffRow.getFullName().trim();
        } else {
            staffDisplay = owner.resolveStaffDisplayNameFromSection(null, user);
        }
        Guest representative = owner.enrichGuestFromDatabaseFromSection(representativeSnap);
        int roomCount = roomIdsSnap != null ? roomIdsSnap.size() : 0;

        setText(bannerCodeLabel, "Phiếu thu cọc");
        setText(bannerSubLabel, "Ngày lập: " + now.format(DTF_DATETIME_UI));
        setReceiptStatusPending("Chờ thanh toán cọc (50%)");
        if (receiptIdLabel != null) {
            receiptIdLabel.setStyle("-fx-font-size: 14px;");
            setText(receiptIdLabel, "— (phiếu thu tổng chỉ hiển thị trên GUI)");
            applyReceiptValueStyle(receiptIdLabel);
        }
        setValue(reservationIdLabel, reservationId != null ? reservationId : "—");
        setValue(staffLabel, staffDisplay);
        setValue(paymentDateLabel, now.format(DTF_DATETIME_UI));
        setValue(guestNameLabel, representative != null && !nz(representative.getFullName()).isBlank() ? representative.getFullName().trim() : "—");
        setValue(identityLabel, representative != null && !nz(representative.getIdentityCard()).isBlank() ? representative.getIdentityCard().trim() : "—");
        if (phoneLabel != null) {
            String phone = representative != null && representative.getPhone() != null ? representative.getPhone().trim() : "";
            if (phone.isBlank()) {
                phone = owner.searchPhoneTextFromSection();
            }
            setValue(phoneLabel, !phone.isBlank() ? phone : "—");
        }
        setValue(emailLabel, representative != null && representative.getEmail() != null && !representative.getEmail().isBlank() ? representative.getEmail().trim() : "—");
        String nationality = representative != null ? nz(representative.getNationality()) : "";
        setValue(nationalityLabel, !nationality.isBlank() ? nationality : "—");
        String address = representative != null ? nz(representative.getGuestAddress()) : "";
        setValue(addressLabel, !address.isBlank() ? address : "—");
        String guestId = representative != null ? nz(representative.getGuestId()) : "";
        setValue(guestIdLabel, !guestId.isBlank() ? guestId : "—");
        setValue(staffIdLabel, staffId != null ? staffId : "—");
        populateReceiptRoomTable(est, roomIdsSnap, splits);
        setValue(checkinDateLabel, in.toLocalDate().format(DTF_DATE_UI));
        setValue(checkoutDateLabel, out.toLocalDate().format(DTF_DATE_UI));
        setValue(nightsLabel, est.unitCount() + " " + est.unitLabelVi());
        setValue(guestsLabel, adults + " khách");
        setText(roomChargeDescLabel, roomCount > 1 ? "Tiền phòng (" + roomCount + " phòng)" : "Tiền phòng");
        if (totalRowBox != null) {
            totalRowBox.setVisible(true);
            totalRowBox.setManaged(true);
        }
        setText(depositDescLabel, "Tiền cọc thu (50% tổng): ");
        setValue(roomChargeLabel, vndFormat.format(est.subtotal()) + "đ");
        setValue(grossLabel, vndFormat.format(est.subtotal()) + "đ");
        setValue(depositLabel, vndFormat.format(est.depositRecommended()) + "đ");
        BigDecimal rest = est.subtotal().subtract(est.depositRecommended());
        setValue(remainingLabel, vndFormat.format(rest) + "đ");
        setText(bankLabel, TransferDisplayConfig.bankDisplayName());
        setText(accountLabel, TransferDisplayConfig.accountNumber());
        setText(accountHolderLabel, TransferDisplayConfig.accountHolder());
        if (signGuestLabel != null) {
            String sign = representative != null && !nz(representative.getFullName()).isBlank() ? representative.getFullName().trim() : "Khách hàng";
            signGuestLabel.setText("Ký tên");
            setText(signGuestNameHintLabel, sign);
        }
        setText(signGuestTimeLabel, "Ngày ký: " + now.format(DTF_DATETIME_UI));
        if (signStaffLabel != null) {
            signStaffLabel.setText("Ký tên");
            setText(signStaffNameHintLabel, staffDisplay);
        }
        setText(signStaffTimeLabel, "Ngày ký: " + now.format(DTF_DATETIME_UI));
        if (transferNoteField != null) {
            transferNoteField.clear();
        }
        if (cashReceivedField != null) {
            cashReceivedField.clear();
        }
        if (depositChangeLabel != null) {
            depositChangeLabel.setText(vndFormat.format(BigDecimal.ZERO) + "đ");
        }
        if (paymentStatusLabel != null) {
            paymentStatusLabel.setText("Chuyển khoản — chờ PayOS xác nhận tiền vào.");
            paymentStatusLabel.setStyle("-fx-text-fill: #f59e0b; -fx-font-weight: bold; -fx-font-size: 13px;");
        }
        if (confirmButton != null) {
            confirmButton.setText("✓ Xác nhận đã thanh toán");
        }
        if (emailQrButton != null) {
            emailQrButton.setDisable(false);
            emailQrButton.setText("Gửi QR qua email");
        }
        setDepositActionsLocked(false);
    }

    List<BookingController.PendingDepositSplit> buildPendingDepositSplitsForDraft(List<String> roomIds, BookingStayEstimate est) {
        if (roomIds == null || est == null || est.lines().size() != roomIds.size()) {
            throw new ServiceException("Lệch số phòng giữa ước tính và lựa chọn.");
        }
        List<BigDecimal> amounts = splitDepositAmounts(est);
        java.util.ArrayList<BookingController.PendingDepositSplit> splits = new java.util.ArrayList<>();
        for (int i = 0; i < roomIds.size(); i++) {
            String receiptId = BookingIds.prefixed("DR");
            if (receiptId.length() > 20) {
                receiptId = receiptId.substring(0, 20);
            }
            splits.add(new BookingController.PendingDepositSplit(receiptId, "Chờ lưu DB", amounts.get(i)));
        }
        return splits;
    }

    private List<BigDecimal> splitDepositAmounts(BookingStayEstimate est) {
        int n = est.lines().size();
        BigDecimal totalDep = est.depositRecommended();
        java.util.ArrayList<BigDecimal> amounts = new java.util.ArrayList<>();
        BigDecimal acc = BigDecimal.ZERO;
        for (int i = 0; i < n; i++) {
            if (i < n - 1) {
                BigDecimal half = est.lines().get(i).lineTotal().divide(BigDecimal.valueOf(2), 0, RoundingMode.DOWN);
                amounts.add(half);
                acc = acc.add(half);
            } else {
                amounts.add(totalDep.subtract(acc));
            }
        }
        return amounts;
    }

    void populateReceiptRoomTable(BookingStayEstimate est,
                                  List<String> roomIdsSnap,
                                  List<BookingController.PendingDepositSplit> splits) {
        if (roomRowsBox == null) {
            return;
        }
        roomRowsBox.getChildren().clear();
        HBox header = new HBox(10);
        header.setAlignment(Pos.CENTER_LEFT);
        header.setPadding(new Insets(0, 0, 6, 0));
        Label hRoom = new Label("PHÒNG");
        hRoom.setMinWidth(115);
        hRoom.setStyle("-fx-text-fill: #94a3b8; -fx-font-size: 11px;");
        Label hType = new Label("LOẠI PHÒNG");
        hType.setMinWidth(130);
        hType.setStyle("-fx-text-fill: #94a3b8; -fx-font-size: 11px;");
        Label hReceipt = new Label("MÃ PHIẾU THU");
        hReceipt.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(hReceipt, Priority.ALWAYS);
        hReceipt.setStyle("-fx-text-fill: #94a3b8; -fx-font-size: 11px;");
        Label hAmt = new Label("TIỀN CỌC THU");
        hAmt.setMinWidth(130);
        hAmt.setStyle("-fx-text-fill: #94a3b8; -fx-font-size: 11px;");
        header.getChildren().addAll(hRoom, hType, hReceipt, hAmt);
        roomRowsBox.getChildren().add(header);
        for (int i = 0; i < splits.size(); i++) {
            BookingController.PendingDepositSplit split = splits.get(i);
            HBox row = new HBox(10);
            row.setAlignment(Pos.CENTER_LEFT);
            row.setPadding(new Insets(2, 0, 2, 0));
            String roomId = roomIdsSnap != null && i < roomIdsSnap.size() ? roomIdsSnap.get(i) : "";
            BookingStayEstimateLine line = est != null && i < est.lines().size() ? est.lines().get(i) : null;
            Label room = new Label(line != null && line.roomDisplayName() != null && !line.roomDisplayName().isBlank()
                    ? line.roomDisplayName()
                    : owner.displayRoomNameFromSection(roomId));
            room.setMinWidth(115);
            Label type = new Label(line != null && line.roomTypeName() != null && !line.roomTypeName().isBlank()
                    ? line.roomTypeName()
                    : owner.resolveRoomTypeNameForAvailableCardFromSection(roomId));
            type.setMinWidth(130);
            Label receipt = new Label(split.receiptId());
            receipt.setMaxWidth(Double.MAX_VALUE);
            HBox.setHgrow(receipt, Priority.ALWAYS);
            Label amount = new Label(vndFormat.format(split.amount()) + "đ");
            amount.setMinWidth(130);
            amount.setAlignment(Pos.CENTER_RIGHT);
            applyReceiptValueStyle(room);
            applyReceiptValueStyle(type);
            applyReceiptValueStyle(receipt);
            applyReceiptValueStyle(amount);
            row.getChildren().addAll(room, type, receipt, amount);
            roomRowsBox.getChildren().add(row);
        }
    }

    void populateRoomChangeReceiptUi(PendingDepositRowDto row,
                                     String targetRoomId,
                                     BigDecimal targetPrice,
                                     BigDecimal amountToPay,
                                     BigDecimal selectedDeposit,
                                     String receiptId,
                                     String reservationId,
                                     String staffId) {
        LocalDateTime now = LocalDateTime.now();
        String oldRoom = nz(row != null ? row.getRoomId() : "");
        String newRoom = nz(targetRoomId);
        BigDecimal oldPrice = row != null && row.getActualRentalPrice() != null
                ? row.getActualRentalPrice() : BigDecimal.ZERO;
        BigDecimal newPrice = targetPrice != null ? targetPrice : BigDecimal.ZERO;
        BigDecimal oldDeposit = row != null && row.getTotalDepositCollected() != null
                ? row.getTotalDepositCollected() : BigDecimal.ZERO;
        BigDecimal newDeposit = selectedDeposit != null ? selectedDeposit : BigDecimal.ZERO;
        BigDecimal payable = amountToPay != null ? amountToPay : BigDecimal.ZERO;
        String staffDisplay = owner.resolveStaffDisplayNameFromSection(staffId, SessionManager.getInstance().getCurrentUser());
        Guest rep = resolveRoomChangeRepresentativeGuest(row);
        String rowGuest = row != null ? nz(row.getRepresentativeGuestName()) : "";
        String rowPhone = row != null ? nz(row.getRepresentativeGuestPhone()) : "";
        LocalDateTime expectedIn = row != null ? row.getExpectedCheckIn() : null;
        LocalDateTime expectedOut = row != null ? row.getExpectedCheckOut() : null;
        setText(bannerCodeLabel, "Phiếu thu đổi phòng");
        setText(bannerSubLabel, "Ngày lập: " + now.format(DTF_DATETIME_UI));
        setText(waitStatusLabel, "Chờ thanh toán bổ sung");
        if (receiptIdLabel != null) {
            receiptIdLabel.setStyle("-fx-font-size: 14px;");
            setStyledText(receiptIdLabel, receiptId != null ? receiptId : "—");
        }
        setStyledText(reservationIdLabel, reservationId);
        setStyledText(staffLabel, staffDisplay);
        setStyledText(paymentDateLabel, now.format(DTF_DATETIME_UI));
        setStyledText(guestNameLabel, rep != null && rep.getFullName() != null ? rep.getFullName() : (!rowGuest.isBlank() ? rowGuest : "—"));
        setStyledText(identityLabel, rep != null && rep.getIdentityCard() != null ? rep.getIdentityCard() : "—");
        String phone = rep != null && rep.getPhone() != null ? rep.getPhone().trim() : rowPhone;
        setStyledText(phoneLabel, !phone.isBlank() ? phone : "—");
        String email = rep != null && rep.getEmail() != null ? rep.getEmail().trim() : "";
        setStyledText(emailLabel, !email.isBlank() ? email : "—");
        String nat = rep != null ? nz(rep.getNationality()) : "";
        setStyledText(nationalityLabel, !nat.isBlank() ? nat : "—");
        String addr = rep != null ? nz(rep.getGuestAddress()) : "";
        setStyledText(addressLabel, !addr.isBlank() ? addr : "—");
        String guestId = rep != null ? nz(rep.getGuestId()) : "";
        setStyledText(guestIdLabel, !guestId.isBlank() ? guestId : "—");
        setStyledText(staffIdLabel, staffId != null && !staffId.isBlank() ? staffId : "—");
        if (roomRowsBox != null) {
            roomRowsBox.getChildren().clear();
            roomRowsBox.getChildren().add(receiptInfoLine("Mã chi tiết", row != null ? nz(row.getReservationDetailId()) : "—"));
            roomRowsBox.getChildren().add(receiptInfoLine("Phòng cũ", owner.displayRoomNameFromSection(oldRoom)));
            roomRowsBox.getChildren().add(receiptInfoLine("Phòng mới", owner.displayRoomNameFromSection(newRoom)));
            roomRowsBox.getChildren().add(receiptInfoLine("Giá cũ", vndFormat.format(oldPrice) + "đ"));
            roomRowsBox.getChildren().add(receiptInfoLine("Giá mới", vndFormat.format(newPrice) + "đ"));
            roomRowsBox.getChildren().add(receiptInfoLine("Cọc cũ", vndFormat.format(oldDeposit) + "đ"));
            roomRowsBox.getChildren().add(receiptInfoLine("Cọc mới", vndFormat.format(newDeposit) + "đ"));
            roomRowsBox.getChildren().add(receiptInfoLine("Thu bổ sung", vndFormat.format(payable) + "đ"));
            if (receiptId != null) {
                roomRowsBox.getChildren().add(receiptInfoLine("Mã phiếu thu", receiptId));
            }
        }
        setText(roomChargeDescLabel, "Khoản thu bổ sung cọc đổi phòng");
        if (totalRowBox != null) {
            totalRowBox.setVisible(false);
            totalRowBox.setManaged(false);
        }
        setText(depositDescLabel, "Tiền cọc bổ sung:");
        setStyledText(roomChargeLabel, vndFormat.format(payable) + "đ");
        setStyledText(grossLabel, vndFormat.format(payable) + "đ");
        setStyledText(depositLabel, vndFormat.format(payable) + "đ");
        setStyledText(remainingLabel, "0đ");
        setStyledText(checkinDateLabel, expectedIn != null ? expectedIn.toLocalDate().format(DTF_DATE_UI) : "—");
        setStyledText(checkoutDateLabel, expectedOut != null ? expectedOut.toLocalDate().format(DTF_DATE_UI) : "—");
        if (expectedIn != null && expectedOut != null) {
            long nights = Math.max(1, ChronoUnit.DAYS.between(expectedIn.toLocalDate(), expectedOut.toLocalDate()));
            setStyledText(nightsLabel, nights + " đêm");
        } else {
            setStyledText(nightsLabel, "— đêm");
        }
        setStyledText(guestsLabel, !rowGuest.isBlank() ? rowGuest : "—");
        setStyledText(bankLabel, TransferDisplayConfig.bankDisplayName());
        setStyledText(accountLabel, TransferDisplayConfig.accountNumber());
        setStyledText(accountHolderLabel, TransferDisplayConfig.accountHolder());
        String sign = rep != null && !nz(rep.getFullName()).isBlank()
                ? rep.getFullName().trim()
                : (!rowGuest.isBlank() ? rowGuest : "Khách hàng");
        if (signGuestLabel != null) {
            signGuestLabel.setText("Ký tên");
            setText(signGuestNameHintLabel, sign);
        }
        setText(signGuestTimeLabel, "Ngày ký: " + now.format(DTF_DATETIME_UI));
        if (signStaffLabel != null) {
            signStaffLabel.setText("Ký tên");
            setText(signStaffNameHintLabel, staffDisplay);
        }
        setText(signStaffTimeLabel, "Ngày ký: " + now.format(DTF_DATETIME_UI));
        if (transferNoteField != null) {
            transferNoteField.setText("Đổi phòng " + oldRoom + " -> " + newRoom);
        }
        if (cashReceivedField != null) {
            cashReceivedField.clear();
        }
        if (paymentStatusLabel != null) {
            paymentStatusLabel.setText("Thu tiền chênh lệch đổi phòng trước khi xác nhận.");
            paymentStatusLabel.setStyle("-fx-text-fill: #f59e0b; -fx-font-weight: bold; -fx-font-size: 13px;");
        }
        if (confirmButton != null) {
            confirmButton.setText("✓ Xác nhận đã thanh toán");
        }
        owner.setDepositPaymentBankTransferFromSection(true);
        owner.setDepositModeQrFromSection(true);
        owner.setDepositBankTransferConfirmedFromSection(false);
        owner.setDepositPaymentProcessingFromSection(false);
        applyDepositPaneVisibility();
        refreshDepositTransferQr();
        updateDepositCashChangeDisplay();
        updateDepositConfirmButtonState();
    }

    private Guest resolveRoomChangeRepresentativeGuest(PendingDepositRowDto row) {
        if (row == null) {
            return null;
        }
        String phone = nz(row.getRepresentativeGuestPhone());
        String name = nz(row.getRepresentativeGuestName());
        if (phone.isBlank() && name.isBlank()) {
            return null;
        }
        try {
            String keyword = !phone.isBlank() ? phone : name;
            return owner.searchGuestsFromSection(keyword, 10).stream()
                    .filter(g -> phone.isBlank() || phone.equals(nz(g.getPhone())))
                    .findFirst()
                    .orElseGet(() -> fallbackRoomChangeGuest(name, phone));
        } catch (ServiceException ignored) {
            return fallbackRoomChangeGuest(name, phone);
        }
    }

    private Guest fallbackRoomChangeGuest(String name, String phone) {
        Guest fallback = new Guest();
        fallback.setFullName(name);
        fallback.setPhone(phone);
        fallback.setNationality("Việt Nam");
        return fallback;
    }

    private HBox receiptInfoLine(String left, String right) {
        HBox row = new HBox(10);
        row.setAlignment(Pos.CENTER_LEFT);
        Label l = new Label(left);
        l.setStyle("-fx-text-fill: #64748b; -fx-font-size: 12px;");
        Label r = new Label(right);
        r.setStyle("-fx-text-fill: #1e293b; -fx-font-size: 13px; -fx-font-weight: 800;");
        javafx.scene.layout.Region sp = new javafx.scene.layout.Region();
        HBox.setHgrow(sp, Priority.ALWAYS);
        row.getChildren().addAll(l, sp, r);
        return row;
    }

    void selectDepositTransfer(ActionEvent event) {
        if (owner.isDepositBankTransferConfirmedFromSection()) {
            ModalUtils.showWarning(owner.ownerWindowFromSection(), "Thu cọc", "Không thể đổi phương thức",
                    "Tiền đã vào hệ thống, vui lòng xác nhận thanh toán cọc.", null);
            return;
        }
        owner.setDepositPaymentBankTransferFromSection(true);
        owner.setDepositBankTransferConfirmedFromSection(false);
        applyDepositPaneVisibility();
        refreshDepositTransferQr();
        if (paymentStatusLabel != null) {
            paymentStatusLabel.setText("Chuyển khoản — chờ PayOS xác nhận tiền vào.");
            paymentStatusLabel.setStyle("-fx-text-fill: #f59e0b; -fx-font-weight: bold; -fx-font-size: 13px;");
        }
        updateDepositConfirmButtonState();
    }

    void selectDepositCash(ActionEvent event) {
        if (owner.isDepositBankTransferConfirmedFromSection()) {
            ModalUtils.showWarning(owner.ownerWindowFromSection(), "Thu cọc", "Không thể đổi sang tiền mặt",
                    "Tiền đã vào hệ thống, vui lòng xác nhận thanh toán cọc.", null);
            return;
        }
        owner.setDepositPaymentBankTransferFromSection(false);
        owner.setDepositBankTransferConfirmedFromSection(false);
        cancelActiveDepositPayOsSession("Khách chọn thanh toán tiền mặt");
        CustomerDisplayServer.getInstance().showIdle();
        if (cashReceivedField != null
                && (cashReceivedField.getText() == null || cashReceivedField.getText().isBlank())
                && owner.pendingDepositTotalFromSection() != null) {
            cashReceivedField.setText(owner.toWholeVndInputFromSection(owner.pendingDepositTotalFromSection()));
        }
        applyDepositPaneVisibility();
        if (paymentStatusLabel != null) {
            paymentStatusLabel.setText("Tiền mặt — nhập số tiền khách đưa và xác nhận.");
            paymentStatusLabel.setStyle("-fx-text-fill: #2563eb; -fx-font-weight: bold; -fx-font-size: 13px;");
        }
        updateDepositCashChangeDisplay();
        updateDepositConfirmButtonState();
    }

    void selectDepositModeQR(ActionEvent event) {
        owner.setDepositModeQrFromSection(true);
        owner.setDepositBankTransferConfirmedFromSection(false);
        applyDepositPaneVisibility();
        refreshDepositTransferQr();
        updateDepositConfirmButtonState();
    }

    void selectDepositModeManual(ActionEvent event) {
        owner.setDepositModeQrFromSection(false);
        CustomerDisplayServer.getInstance().showIdle();
        applyDepositPaneVisibility();
        updateDepositConfirmButtonState();
    }

    void perfectCashReceived(ActionEvent event) {
        if (cashReceivedField != null && owner.pendingDepositTotalFromSection() != null) {
            cashReceivedField.setText(owner.toWholeVndInputFromSection(owner.pendingDepositTotalFromSection()));
        }
        updateDepositCashChangeDisplay();
        updateDepositConfirmButtonState();
    }

    void applyCashSuggestion(ActionEvent event) {
        if (cashReceivedField == null || event == null || !(event.getSource() instanceof Button button)) {
            return;
        }
        Object value = button.getUserData();
        if (value == null) {
            return;
        }
        try {
            BigDecimal add = new BigDecimal(value.toString());
            BigDecimal current = owner.parseMoneyVndFromSection(cashReceivedField.getText());
            cashReceivedField.setText(owner.toWholeVndInputFromSection(current.add(add)));
        } catch (NumberFormatException ignored) {
        }
        updateDepositCashChangeDisplay();
        updateDepositConfirmButtonState();
    }

    void applyCashButtonTextSuggestion(ActionEvent event) {
        if (cashReceivedField == null || event == null || !(event.getSource() instanceof Button button)) {
            return;
        }
        cashReceivedField.setText(owner.toWholeVndInputFromSection(owner.parseMoneyVndFromSection(button.getText())));
        updateDepositCashChangeDisplay();
        updateDepositConfirmButtonState();
    }

    void applyDepositPaneVisibility() {
        boolean bankTransfer = owner.isDepositPaymentBankTransferFromSection();
        boolean qrMode = owner.isDepositModeQrFromSection();
        if (transferPane != null) {
            transferPane.setVisible(bankTransfer);
            transferPane.setManaged(bankTransfer);
        }
        if (cashPane != null) {
            cashPane.setVisible(!bankTransfer);
            cashPane.setManaged(!bankTransfer);
        }
        if (qrPane != null) {
            boolean qr = bankTransfer && qrMode;
            qrPane.setVisible(qr);
            qrPane.setManaged(qr);
        }
        if (manualPane != null) {
            boolean manual = bankTransfer && !qrMode;
            manualPane.setVisible(manual);
            manualPane.setManaged(manual);
        }
        if (emailQrButton != null) {
            boolean emailVisible = bankTransfer && qrMode;
            emailQrButton.setVisible(emailVisible);
            emailQrButton.setManaged(emailVisible);
        }
    }

    void refreshDepositTransferQr() {
        if (qrImageView == null) {
            return;
        }
        BigDecimal total = owner.pendingDepositTotalFromSection();
        String reservationId = owner.pendingDepositReservationIdFromSection();
        String payload;
        try {
            payload = ensureDepositPayOsPayload();
        } catch (ServiceException ex) {
            qrImageView.setImage(null);
            if (paymentStatusLabel != null) {
                paymentStatusLabel.setText(ex.getMessage());
                paymentStatusLabel.setStyle("-fx-text-fill: #ef4444; -fx-font-weight: bold; -fx-font-size: 13px;");
            }
            if (emailQrButton != null) {
                emailQrButton.setDisable(true);
            }
            return;
        }
        qrImageView.setImage(QrCodeUtil.toFxImage(payload, 110));
        if (emailQrButton != null) {
            emailQrButton.setDisable(false);
        }
        startDepositPayOsPolling();
        if (owner.isDepositPaymentBankTransferFromSection() && owner.isDepositModeQrFromSection()) {
            CustomerDisplayServer.getInstance().showPayment(
                    "Thanh toán cọc",
                    "Quét QR để thanh toán tiền cọc đặt phòng",
                    total,
                    "Phiếu đặt phòng " + nz(reservationId),
                    payload);
        }
    }

    void sendDepositQrEmail(ActionEvent event) {
        if (emailQrButton == null) {
            return;
        }
        String email = labelValue(emailLabel);
        if (email.isBlank() || "—".equals(email)) {
            ModalUtils.showError("Gửi QR cọc", "Khách đại diện chưa có email trong hồ sơ.");
            return;
        }
        BigDecimal total = owner.pendingDepositTotalFromSection();
        if (total == null || total.compareTo(BigDecimal.ZERO) <= 0) {
            ModalUtils.showError("Gửi QR cọc", "Không có số tiền cọc hợp lệ để gửi QR.");
            return;
        }
        String reservationId = owner.pendingDepositReservationIdFromSection();
        String payload;
        try {
            payload = ensureDepositPayOsPayload();
        } catch (ServiceException ex) {
            ModalUtils.showError("Gửi QR cọc", ex.getMessage());
            return;
        }
        byte[] png = QrCodeUtil.toPngBytes(payload, 360);
        if (png.length == 0) {
            ModalUtils.showError("Gửi QR cọc", "Không tạo được ảnh QR thanh toán.");
            return;
        }
        emailQrButton.setDisable(true);
        emailQrButton.setText("Đang gửi...");
        Thread worker = new Thread(() -> {
            Path qrFile = null;
            try {
                qrFile = Files.createTempFile("levitim-deposit-qr-", ".png");
                Files.write(qrFile, png);
                EmailUtils.sendEmailWithAttachment(
                        email,
                        "QR thanh toán cọc đặt phòng " + nz(reservationId),
                        buildDepositQrEmailBody(reservationId, total),
                        qrFile,
                        "LeViTiM_QR_Coc_" + safeFilePart(reservationId) + ".png"
                );
                Platform.runLater(() -> {
                    emailQrButton.setDisable(false);
                    emailQrButton.setText("Gửi QR qua email");
                    ModalUtils.showInfo("Gửi QR cọc", "Đã gửi QR thanh toán cọc tới " + email + ".");
                });
            } catch (MessagingException | java.io.IOException ex) {
                String detail = ex.getMessage() != null ? ex.getMessage() : ex.getClass().getSimpleName();
                Platform.runLater(() -> {
                    emailQrButton.setDisable(false);
                    emailQrButton.setText("Gửi QR qua email");
                    ModalUtils.showError("Gửi QR cọc", "Không gửi được email: " + detail);
                });
            } finally {
                if (qrFile != null) {
                    try {
                        Files.deleteIfExists(qrFile);
                    } catch (java.io.IOException ignored) {
                    }
                }
            }
        }, "deposit-qr-email-sender");
        worker.setDaemon(true);
        worker.start();
    }

    private String ensureDepositPayOsPayload() {
        PayOsPaymentService.PaymentSession session = owner.ensureDepositPayOsSessionFromSection();
        if (session.qrCode() == null || session.qrCode().isBlank()) {
            throw new ServiceException("PayOS chưa trả về mã QR thanh toán.");
        }
        return session.qrCode();
    }

    private void startDepositPayOsPolling() {
        if (!owner.isDepositPaymentBankTransferFromSection()
                || !owner.isDepositModeQrFromSection()
                || owner.isDepositBankTransferConfirmedFromSection()) {
            return;
        }
        if (depositPayOsPoller == null) {
            depositPayOsPoller = new PauseTransition(Duration.seconds(3));
            depositPayOsPoller.setOnFinished(event -> pollDepositPayOsStatus());
        }
        if (depositPayOsPoller.getStatus() != javafx.animation.Animation.Status.RUNNING) {
            depositPayOsPoller.playFromStart();
        }
    }

    private void stopDepositPayOsPolling() {
        if (depositPayOsPoller != null) {
            depositPayOsPoller.stop();
        }
        depositPayOsPollInFlight = false;
    }

    private void pollDepositPayOsStatus() {
        if (depositPayOsPollInFlight
                || !owner.isDepositPaymentBankTransferFromSection()
                || !owner.isDepositModeQrFromSection()
                || owner.isDepositBankTransferConfirmedFromSection()
                || owner.pendingDepositPayOsSessionFromSection() == null) {
            return;
        }
        depositPayOsPollInFlight = true;
        Thread worker = new Thread(() -> {
            String status = "";
            ServiceException error = null;
            try {
                status = owner.depositPayOsStatusFromSection();
            } catch (ServiceException ex) {
                error = ex;
            }
            String statusResult = status;
            ServiceException errorResult = error;
            Platform.runLater(() -> {
                depositPayOsPollInFlight = false;
                if (errorResult != null) {
                    if (paymentStatusLabel != null) {
                        paymentStatusLabel.setText("Chưa kiểm tra được PayOS: " + errorResult.getMessage());
                        paymentStatusLabel.setStyle("-fx-text-fill: #f59e0b; -fx-font-weight: bold; -fx-font-size: 13px;");
                    }
                    startDepositPayOsPolling();
                    return;
                }
                String normalized = statusResult != null ? statusResult.trim().toUpperCase(Locale.ROOT) : "";
                if ("PAID".equals(normalized)) {
                    stopDepositPayOsPolling();
                    handleDepositPayOsPaid();
                } else if ("CANCELLED".equals(normalized) || "EXPIRED".equals(normalized)) {
                    if (paymentStatusLabel != null) {
                        paymentStatusLabel.setText("Phiên PayOS đã " + ("EXPIRED".equals(normalized) ? "hết hạn" : "bị hủy") + ".");
                        paymentStatusLabel.setStyle("-fx-text-fill: #ef4444; -fx-font-weight: bold; -fx-font-size: 13px;");
                    }
                    stopDepositPayOsPolling();
                } else {
                    if (paymentStatusLabel != null && !owner.isDepositBankTransferConfirmedFromSection()) {
                        paymentStatusLabel.setText("Chuyển khoản đang chờ PayOS xác nhận tiền vào. Mã giao dịch: "
                                + owner.pendingDepositPayOsSessionFromSection().orderCode());
                        paymentStatusLabel.setStyle("-fx-text-fill: #f59e0b; -fx-font-weight: bold; -fx-font-size: 13px;");
                    }
                    startDepositPayOsPolling();
                }
            });
        }, "deposit-payos-status-poller");
        worker.setDaemon(true);
        worker.start();
    }

    private String buildDepositQrEmailBody(String reservationId, BigDecimal total) {
        PayOsPaymentService.PaymentSession session = owner.pendingDepositPayOsSessionFromSection();
        String orderCode = session != null && session.orderCode() != null ? String.valueOf(session.orderCode()) : "—";
        return "Kính gửi Quý khách,\n\n"
                + "LeViTiM Hotel gửi mã QR PayOS thanh toán tiền cọc đặt phòng.\n\n"
                + "Mã đặt phòng: " + nz(reservationId) + "\n"
                + "Mã thanh toán PayOS: " + orderCode + "\n"
                + "Số tiền cọc: " + vndFormat.format(total) + "đ\n"
                + "Nội dung thanh toán: COC " + nz(reservationId) + "\n\n"
                + "Vui lòng quét ảnh QR đính kèm. Mã QR này có thể bị hủy nếu khách sạn hủy thao tác thu cọc.\n\n"
                + "Trân trọng,\nLeViTiM Hotel";
    }

    void updateDepositCashChangeDisplay() {
        if (depositChangeLabel == null || cashReceivedField == null) {
            return;
        }
        BigDecimal received = owner.parseMoneyVndFromSection(cashReceivedField.getText());
        BigDecimal need = owner.pendingDepositTotalFromSection() != null ? owner.pendingDepositTotalFromSection() : BigDecimal.ZERO;
        BigDecimal change = received.subtract(need);
        depositChangeLabel.setText(vndFormat.format(change.max(BigDecimal.ZERO)) + "đ");
    }

    void updateDepositConfirmButtonState() {
        if (confirmButton == null) {
            return;
        }
        boolean ok;
        if (owner.isDepositPaymentBankTransferFromSection()) {
            if (owner.isDepositModeQrFromSection()) {
                ok = owner.isDepositBankTransferConfirmedFromSection();
            } else {
                ok = transferNoteField != null && !transferNoteField.getText().isBlank();
            }
        } else {
            BigDecimal received = owner.parseMoneyVndFromSection(cashReceivedField != null ? cashReceivedField.getText() : "");
            BigDecimal total = owner.pendingDepositTotalFromSection();
            ok = total != null && received.compareTo(total) >= 0;
        }
        ok = ok && !owner.isDepositPaymentProcessingFromSection();
        confirmButton.setDisable(!ok);
        confirmButton.setStyle(ok
                ? "-fx-background-color: #16a34a; -fx-background-radius: 6px; -fx-border-radius: 6px; -fx-padding: 10 30; -fx-text-fill: white; -fx-font-weight: bold; -fx-font-size: 14px; -fx-opacity: 1;"
                : "-fx-background-color: #94a3b8; -fx-background-radius: 6px; -fx-border-radius: 6px; -fx-padding: 10 30; -fx-text-fill: white; -fx-font-weight: bold; -fx-font-size: 14px; -fx-opacity: 1;");
    }

    void markDepositBankTransferConfirmed(String reservationId) {
        String pendingReservationId = owner.pendingDepositReservationIdFromSection();
        if (reservationId != null
                && pendingReservationId != null
                && !reservationId.isBlank()
                && !pendingReservationId.equalsIgnoreCase(reservationId.trim())) {
            return;
        }
        owner.setDepositBankTransferConfirmedFromSection(true);
        if (paymentStatusLabel != null) {
            paymentStatusLabel.setText("✓ PayOS đã xác nhận tiền vào. Đang ghi nhận phiếu thu...");
            paymentStatusLabel.setStyle("-fx-text-fill: #16a34a; -fx-font-weight: bold; -fx-font-size: 13px;");
        }
        setReceiptStatusPaid();
        setDepositActionsLocked(true);
        updateDepositConfirmButtonState();
    }

    private void handleDepositPayOsPaid() {
        if (owner.isDepositPaymentProcessingFromSection()) {
            return;
        }
        markDepositBankTransferConfirmed(owner.pendingDepositReservationIdFromSection());
        processPayment(null);
    }

    void cancelPayment(ActionEvent event) {
        if (owner.isDepositBankTransferConfirmedFromSection()) {
            ModalUtils.showWarning(owner.ownerWindowFromSection(), "Thu cọc", "Không thể hủy thao tác",
                    "PayOS đã xác nhận tiền vào, vui lòng bấm xác nhận thanh toán.", null);
            return;
        }
        if (event != null && !ModalUtils.showConfirmation(
                "Hủy thu cọc",
                "Bạn có chắc muốn hủy thao tác thu cọc hiện tại? Phiếu đặt phòng chưa lưu sẽ bị bỏ.")) {
            return;
        }
        owner.hideDepositReceiptOverlayFromSection();
        CustomerDisplayServer.getInstance().showIdle();
        owner.setDepositPaymentProcessingFromSection(false);
        cancelActiveDepositPayOsSession("Hủy thao tác thu cọc");
        owner.clearPendingDepositStateFromSection();
        owner.clearRoomChangePaymentStateFromSection();
    }

    private void cancelActiveDepositPayOsSession(String reason) {
        stopDepositPayOsPolling();
        try {
            owner.cancelDepositPayOsSessionFromSection(reason);
        } catch (ServiceException ex) {
            ModalUtils.showError("PayOS", ex.getMessage());
        }
    }

    private void setReceiptStatusPending(String text) {
        if (waitStatusLabel != null) {
            waitStatusLabel.setText(text);
            waitStatusLabel.setStyle("-fx-background-color: #f59e0b; -fx-text-fill: white; -fx-padding: 6 15; -fx-background-radius: 20; -fx-font-size: 12px;");
        }
    }

    private void setReceiptStatusPaid() {
        if (waitStatusLabel != null) {
            waitStatusLabel.setText("Đã nhận tiền cọc");
            waitStatusLabel.setStyle("-fx-background-color: #16a34a; -fx-text-fill: white; -fx-padding: 6 15; -fx-background-radius: 20; -fx-font-size: 12px;");
        }
    }

    private void setDepositActionsLocked(boolean locked) {
        if (transferButton != null) {
            transferButton.setDisable(locked);
        }
        if (cashButton != null) {
            cashButton.setDisable(locked);
        }
        if (cancelButton != null) {
            cancelButton.setDisable(locked);
        }
    }

    void processPayment(ActionEvent event) {
        if (owner.isDepositPaymentProcessingFromSection()) {
            return;
        }
        String staffId = owner.currentStaffIdFromSection();
        if (staffId == null) {
            return;
        }
        if (owner.pendingDepositReservationIdFromSection() == null || owner.pendingDepositSplitsFromSection().isEmpty()) {
            ModalUtils.showError("Phiếu thu", "Không có phiếu cọc đang xử lý.");
            return;
        }
        if (!owner.isRoomChangePaymentFlowFromSection()
                && !owner.hasPendingReservationDraftFromSection()
                && !owner.isPendingDepositReservationPreBookedFromSection()) {
            ModalUtils.showError("Phiếu thu", "Khách vãng lai không thu cọc ở bước này. Thu tiền khi trả phòng.");
            return;
        }
        if (owner.isDepositPaymentBankTransferFromSection() && !owner.isDepositModeQrFromSection()) {
            if (transferNoteField == null || transferNoteField.getText().isBlank()) {
                ModalUtils.showError("Phiếu thu", "Nhập mã giao dịch / ghi chú đối chiếu chuyển khoản.");
                return;
            }
        }
        if (owner.isDepositPaymentBankTransferFromSection()
                && owner.isDepositModeQrFromSection()
                && !owner.isDepositBankTransferConfirmedFromSection()) {
            ModalUtils.showError("Phiếu thu", "Chưa nhận xác nhận tiền vào từ PayOS, không thể xác nhận thanh toán.");
            updateDepositConfirmButtonState();
            return;
        }
        if (!owner.isDepositPaymentBankTransferFromSection()) {
            BigDecimal received = owner.parseMoneyVndFromSection(cashReceivedField != null ? cashReceivedField.getText() : "");
            if (received.compareTo(owner.pendingDepositTotalFromSection()) < 0) {
                ModalUtils.showError("Phiếu thu", "Số tiền khách đưa phải ≥ tiền cọc.");
                return;
            }
        }
        String remarks;
        if (owner.isDepositPaymentBankTransferFromSection()) {
            remarks = owner.isDepositModeQrFromSection()
                    ? "CK (QR LeViTiM) " + owner.pendingDepositReservationIdFromSection()
                    : "CK: " + transferNoteField.getText().trim();
        } else {
            remarks = "Tiền mặt thu cọc";
        }
        try {
            owner.setDepositPaymentProcessingFromSection(true);
            updateDepositConfirmButtonState();
            owner.ensureCanCollectDepositFromSection(staffId);
            owner.persistPendingReservationDraftBeforeDepositFromSection();
            String receiptRemarks = owner.isRoomChangePaymentFlowFromSection()
                    ? owner.roomChangePaymentRemarksFromSection()
                    : remarks;
            for (BookingController.PendingDepositSplit split : owner.pendingDepositSplitsFromSection()) {
                owner.collectDepositFromSection(
                        split.receiptId(),
                        staffId,
                        split.reservationDetailId(),
                        split.amount(),
                        owner.isDepositPaymentBankTransferFromSection(),
                        receiptRemarks);
            }
            if (owner.isRoomChangePaymentFlowFromSection()) {
                owner.applyRoomChangeAfterDepositFromSection(staffId);
            }
            if (waitStatusLabel != null) {
                waitStatusLabel.setText("Đã thanh toán cọc");
                waitStatusLabel.setStyle("-fx-background-color: #16a34a; -fx-text-fill: white; -fx-padding: 6 15; -fx-background-radius: 20; -fx-font-size: 12px;");
            }
            if (paymentStatusLabel != null) {
                paymentStatusLabel.setText("✓ Đã ghi nhận thanh toán cọc thành công.");
                paymentStatusLabel.setStyle("-fx-text-fill: #16a34a; -fx-font-weight: bold; -fx-font-size: 13px;");
            }
            if (confirmButton != null) {
                confirmButton.setDisable(true);
                confirmButton.setText("✓ Đã xác nhận thanh toán");
                confirmButton.setStyle("-fx-background-color: #16a34a; -fx-background-radius: 6px; -fx-border-radius: 6px; -fx-padding: 10 30; -fx-text-fill: white; -fx-font-weight: bold; -fx-font-size: 14px; -fx-opacity: 1;");
            }
            ModalUtils.showPremiumSuccessNotification(
                    owner.ownerWindowFromSection(),
                    "Xác nhận cọc",
                    "Thanh toán cọc thành công!",
                    owner.pendingDepositTotalFromSection(),
                    owner.isDepositPaymentBankTransferFromSection()
            );
            BigDecimal paidAmount = owner.pendingDepositTotalFromSection();
            String paidReservationId = owner.pendingDepositReservationIdFromSection();
            boolean paidByTransfer = owner.isDepositPaymentBankTransferFromSection();
            closeDepositReceiptAfterSuccessfulPayment(paidByTransfer);
            if (paidByTransfer) {
                CustomerDisplayServer.getInstance().showSuccess(
                        "Thanh toán cọc thành công",
                        paidAmount,
                        "Phiếu đặt phòng " + nz(paidReservationId));
                LocalNotificationServer.getInstance().pushTransferSuccess(
                        "Chuyển khoản cọc thành công",
                        owner.formatMoneyOrDashFromSection(paidAmount),
                        "Phiếu đặt phòng " + nz(paidReservationId));
            } else {
                CustomerDisplayServer.getInstance().showIdle();
            }
            owner.reloadDataFromSection();
        } catch (ServiceException ex) {
            owner.setDepositPaymentProcessingFromSection(false);
            updateDepositConfirmButtonState();
            ModalUtils.showError("Thu cọc", ex.getMessage());
        }
    }

    private void closeDepositReceiptAfterSuccessfulPayment(boolean paidByTransfer) {
        stopDepositPayOsPolling();
        owner.discardDepositPayOsSessionFromSection();
        owner.hideDepositReceiptOverlayFromSection();
        owner.setDepositPaymentProcessingFromSection(false);
        owner.clearPendingDepositStateFromSection();
        owner.clearRoomChangePaymentStateFromSection();
        if (!paidByTransfer) {
            CustomerDisplayServer.getInstance().showIdle();
        }
    }

    static void applyReceiptValueStyle(Label label) {
        if (label == null) {
            return;
        }
        if (!label.getStyleClass().contains("deposit-receipt-value")) {
            label.getStyleClass().add("deposit-receipt-value");
        }
    }

    private void setValue(Label label, String text) {
        setText(label, text);
        applyReceiptValueStyle(label);
    }

    private void setStyledText(Label label, String text) {
        setValue(label, text);
    }

    private void setText(Label label, String text) {
        if (label != null) {
            label.setText(text == null || text.isBlank() ? "—" : text);
        }
    }

    private String labelValue(Label label) {
        return label != null && label.getText() != null ? label.getText().trim() : "";
    }

    private String safeFilePart(String value) {
        String safe = nz(value).replaceAll("[^A-Za-z0-9_-]+", "_");
        return safe.isBlank() ? "booking" : safe;
    }

    private String nz(String value) {
        return value == null ? "" : value;
    }
}

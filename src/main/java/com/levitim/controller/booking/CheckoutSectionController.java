package com.levitim.controller.booking;

import com.levitim.config.TransferDisplayConfig;
import com.levitim.dto.booking.DamageSurchargeOrderLine;
import com.levitim.dto.booking.PendingDepositRowDto;
import com.levitim.dto.booking.RoomTypeSummaryDto;
import com.levitim.dto.invoice.CheckoutInvoiceChargeLine;
import com.levitim.dto.invoice.CheckoutInvoiceDraft;
import com.levitim.dto.invoice.CheckoutInvoiceRoomBreakdown;
import com.levitim.dto.invoice.CheckoutInvoiceRoomLine;
import com.levitim.dto.invoice.CheckoutPaymentRequest;
import com.levitim.entities.RoomAsset;
import com.levitim.services.impl.CustomerDisplayServer;
import com.levitim.services.impl.LocalNotificationServer;
import com.levitim.services.impl.PayOsPaymentService;
import com.levitim.services.ServiceException;
import com.levitim.utils.ModalUtils;
import com.levitim.utils.QrCodeUtil;
import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Spinner;
import javafx.scene.control.SpinnerValueFactory;
import javafx.scene.control.TextField;
import javafx.scene.image.ImageView;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDateTime;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

final class CheckoutSectionController {

    private final BookingController owner;
    private final NumberFormat vndFormat = NumberFormat.getNumberInstance(Locale.forLanguageTag("vi-VN"));
    private TextField todaySearch;
    private ComboBox<String> todayRoomType;
    private FlowPane todayRooms;
    private CheckoutInvoiceDraft currentCheckoutDraft;
    private boolean checkoutBankTransfer;
    private boolean checkoutBankTransferConfirmed;
    private PayOsPaymentService.PaymentSession checkoutPayOsSession;
    private boolean checkoutCashListenerAttached;
    private PauseTransition checkoutPayOsPoller;
    private boolean checkoutPayOsPollInFlight;
    private boolean checkoutPaymentProcessing;
    private StackPane checkoutOverlay;
    private ImageView checkoutQrImageView;
    private Label invoiceSubtitleLabel;
    private Label invoiceIdLabel;
    private Label reservationIdLabel;
    private Label staffLabel;
    private Label issueTimeLabel;
    private Label guestLabel;
    private Label guestPhoneLabel;
    private Label expectedInLabel;
    private Label expectedOutLabel;
    private VBox roomRowsBox;
    private VBox breakdownsBox;
    private Label totalRoomLabel;
    private Label totalServiceLabel;
    private Label totalSurchargeLabel;
    private Label totalDiscountLabel;
    private Label totalDepositLabel;
    private Label totalRefundLabel;
    private Label grossLabel;
    private Label netPayableLabel;
    private Button payTransferButton;
    private Button payCashButton;
    private VBox transferPane;
    private VBox cashPane;
    private TextField cashReceivedField;
    private Label cashChangeLabel;
    private Label paymentStatusLabel;
    private Label signGuestNameLabel;
    private Label signGuestTimeLabel;
    private Label signStaffNameLabel;
    private Label signStaffTimeLabel;
    private Label confirmStatusLabel;
    private Button confirmPaymentButton;
    private Label bankLabel;
    private Label accountLabel;
    private Label accountHolderLabel;
    private TextField transferNoteField;

    CheckoutSectionController(BookingController owner) {
        this.owner = owner;
    }

    void applyFilter(ActionEvent event) {
        owner.rebuildTodayCheckoutFromSection();
    }

    void attachTodayCheckout(TextField todaySearch,
                             ComboBox<String> todayRoomType,
                             FlowPane todayRooms) {
        this.todaySearch = todaySearch;
        this.todayRoomType = todayRoomType;
        this.todayRooms = todayRooms;
    }

    void attachCheckoutInvoice(StackPane checkoutOverlay,
                               ImageView checkoutQrImageView,
                               Label invoiceSubtitleLabel,
                               Label invoiceIdLabel,
                               Label reservationIdLabel,
                               Label staffLabel,
                               Label issueTimeLabel,
                               Label guestLabel,
                               Label guestPhoneLabel,
                               Label expectedInLabel,
                               Label expectedOutLabel,
                               VBox roomRowsBox,
                               VBox breakdownsBox,
                               Label totalRoomLabel,
                               Label totalServiceLabel,
                               Label totalSurchargeLabel,
                               Label totalDiscountLabel,
                               Label totalDepositLabel,
                               Label totalRefundLabel,
                               Label grossLabel,
                               Label netPayableLabel,
                               Button payTransferButton,
                               Button payCashButton,
                               VBox transferPane,
                               VBox cashPane,
                               TextField cashReceivedField,
                               Label cashChangeLabel,
                               Label paymentStatusLabel,
                               Label signGuestNameLabel,
                               Label signGuestTimeLabel,
                               Label signStaffNameLabel,
                               Label signStaffTimeLabel,
                               Label confirmStatusLabel,
                               Button confirmPaymentButton,
                               Label bankLabel,
                               Label accountLabel,
                               Label accountHolderLabel,
                               TextField transferNoteField) {
        this.checkoutOverlay = checkoutOverlay;
        this.checkoutQrImageView = checkoutQrImageView;
        this.invoiceSubtitleLabel = invoiceSubtitleLabel;
        this.invoiceIdLabel = invoiceIdLabel;
        this.reservationIdLabel = reservationIdLabel;
        this.staffLabel = staffLabel;
        this.issueTimeLabel = issueTimeLabel;
        this.guestLabel = guestLabel;
        this.guestPhoneLabel = guestPhoneLabel;
        this.expectedInLabel = expectedInLabel;
        this.expectedOutLabel = expectedOutLabel;
        this.roomRowsBox = roomRowsBox;
        this.breakdownsBox = breakdownsBox;
        this.totalRoomLabel = totalRoomLabel;
        this.totalServiceLabel = totalServiceLabel;
        this.totalSurchargeLabel = totalSurchargeLabel;
        this.totalDiscountLabel = totalDiscountLabel;
        this.totalDepositLabel = totalDepositLabel;
        this.totalRefundLabel = totalRefundLabel;
        this.grossLabel = grossLabel;
        this.netPayableLabel = netPayableLabel;
        this.payTransferButton = payTransferButton;
        this.payCashButton = payCashButton;
        this.transferPane = transferPane;
        this.cashPane = cashPane;
        this.cashReceivedField = cashReceivedField;
        this.cashChangeLabel = cashChangeLabel;
        this.paymentStatusLabel = paymentStatusLabel;
        this.signGuestNameLabel = signGuestNameLabel;
        this.signGuestTimeLabel = signGuestTimeLabel;
        this.signStaffNameLabel = signStaffNameLabel;
        this.signStaffTimeLabel = signStaffTimeLabel;
        this.confirmStatusLabel = confirmStatusLabel;
        this.confirmPaymentButton = confirmPaymentButton;
        this.bankLabel = bankLabel;
        this.accountLabel = accountLabel;
        this.accountHolderLabel = accountHolderLabel;
        this.transferNoteField = transferNoteField;
    }

    void populateTodayCheckoutFilterCombos() {
        if (todayRoomType == null) {
            return;
        }
        try {
            List<RoomTypeSummaryDto> roomTypes = owner.roomTypeSummariesForSection();
            java.util.ArrayList<String> labels = new java.util.ArrayList<>();
            labels.add("Tất cả loại");
            for (RoomTypeSummaryDto dto : roomTypes) {
                labels.add(dto.getTypeName());
            }
            todayRoomType.getItems().setAll(labels);
            todayRoomType.getSelectionModel().selectFirst();
            todayRoomType.getSelectionModel().selectedIndexProperty().addListener((o, a, b) ->
                    Platform.runLater(() -> rebuildTodayCheckoutRooms(owner.loadedRowsForSection())));
        } catch (ServiceException ex) {
            todayRoomType.getItems().setAll("Tất cả loại");
            todayRoomType.getSelectionModel().selectFirst();
        }
        if (todaySearch != null) {
            todaySearch.textProperty().addListener((o, a, b) ->
                    Platform.runLater(() -> rebuildTodayCheckoutRooms(owner.loadedRowsForSection())));
        }
    }

    void rebuildTodayCheckoutRooms(List<PendingDepositRowDto> visibleRows) {
        if (todayRooms == null) {
            return;
        }
        todayRooms.getChildren().clear();
        LocalDate today = LocalDate.now();
        String q = todaySearch != null && todaySearch.getText() != null
                ? todaySearch.getText().trim().toLowerCase(Locale.ROOT) : "";
        String qDigits = owner.digitsOnlyFromSection(q);
        Optional<String> typeId = selectedTodayCheckoutRoomTypeId();
        visibleRows.stream()
                .filter(r -> {
                    boolean checkoutToday = r.getExpectedCheckOut() != null && !r.getExpectedCheckOut().toLocalDate().isBefore(today)
                            && ("CheckedIn".equalsIgnoreCase(nz(r.getStatusReservationDetail())) || "CheckingOut".equalsIgnoreCase(nz(r.getStatusReservationDetail())));
                    boolean noShowReady = "Pending".equalsIgnoreCase(nz(r.getStatusReservationDetail()))
                            && noShowEligibleAt(r) != null
                            && !LocalDateTime.now().isBefore(noShowEligibleAt(r));
                    return checkoutToday || noShowReady;
                })
                .filter(r -> {
                    if (typeId.isEmpty()) {
                        return true;
                    }
                    String rt = owner.roomTypeIdForRoomFromSection(r.getRoomId());
                    return typeId.get().equals(rt);
                })
                .filter(r -> {
                    if (q.isBlank()) {
                        return true;
                    }
                    String haystack = (nz(r.getReservationId()) + " "
                            + nz(r.getReservationDetailId()) + " "
                            + owner.displayRoomNameForRowFromSection(r) + " "
                            + nz(r.getRoomId()) + " "
                            + nz(r.getRepresentativeGuestName())).toLowerCase(Locale.ROOT);
                    return haystack.contains(q)
                            || (!qDigits.isBlank() && owner.digitsOnlyFromSection(r.getRepresentativeGuestPhone()).contains(qDigits));
                })
                .sorted(Comparator.comparing(PendingDepositRowDto::getExpectedCheckOut, Comparator.nullsLast(Comparator.naturalOrder())))
                .forEach(r -> todayRooms.getChildren().add(owner.createTodayOperationCardFromSection(r, false)));
        if (todayRooms.getChildren().isEmpty()) {
            todayRooms.getChildren().add(owner.emptyStateFromSection("Hôm nay chưa có phòng cần trả hoặc xử lý vắng mặt."));
        }
    }

    private Optional<String> selectedTodayCheckoutRoomTypeId() {
        if (todayRoomType == null || todayRoomType.getSelectionModel().getSelectedIndex() <= 0) {
            return Optional.empty();
        }
        int idx = todayRoomType.getSelectionModel().getSelectedIndex() - 1;
        List<RoomTypeSummaryDto> roomTypes;
        try {
            roomTypes = owner.roomTypeSummariesForSection();
        } catch (ServiceException ex) {
            return Optional.empty();
        }
        if (idx >= 0 && idx < roomTypes.size()) {
            return Optional.of(roomTypes.get(idx).getRoomTypeId());
        }
        return Optional.empty();
    }

    void markNoShow(PendingDepositRowDto row) {
        if (row == null) {
            return;
        }
        LocalDateTime eligibleAt = noShowEligibleAt(row);
        if (eligibleAt != null && LocalDateTime.now().isBefore(eligibleAt)) {
            ModalUtils.showError("Vắng mặt",
                    "Chưa đủ thời gian chuyển No-show. Chỉ đánh dấu vắng mặt sau "
                            + owner.formatDateTimeForSection(eligibleAt)
                            + " nếu khách vẫn chưa nhận phòng.");
            return;
        }
        String staffId = owner.currentStaffIdFromSection();
        if (staffId == null) {
            return;
        }
        try {
            owner.markNoShowPreBookedDetailFromSection(row.getReservationDetailId(), staffId);
            ModalUtils.showInfo("Thành công", "Đã đánh dấu vắng mặt và ghi nhận 100% tiền cọc của phòng này vào hóa đơn doanh thu.");
            owner.reloadDataFromSection();
        } catch (ServiceException ex) {
            ModalUtils.showError("Vắng mặt", ex.getMessage());
        }
    }

    void startInspection(PendingDepositRowDto row) {
        if (row == null) {
            return;
        }
        String staffId = owner.currentStaffIdFromSection();
        if (staffId == null) {
            ModalUtils.showError("Thiếu phiên", "Không xác định được nhân viên đăng nhập.");
            return;
        }
        try {
            owner.startRoomInspectionFromSection(row.getReservationDetailId(), staffId);
            ModalUtils.showInfo("Thành công", "Đã chuyển sang kiểm tra phòng, ghi nhận thời điểm trả và phụ thu nếu có.");
            owner.reloadDataFromSection();
        } catch (ServiceException ex) {
            ModalUtils.showError("Kiểm tra phòng", ex.getMessage());
        }
    }

    void completeCheckout(PendingDepositRowDto row) {
        if (row == null) {
            return;
        }
        if (isFinalCheckoutPaymentStep(row)) {
            owner.showCheckoutInvoiceFromSection(row.getReservationId());
            return;
        }
        try {
            owner.completeCheckoutFromSection(row.getReservationDetailId());
            owner.reloadDataFromSection();
            if (owner.safePaymentReadyFromSection(row.getReservationId())) {
                owner.showCheckoutInvoiceFromSection(row.getReservationId());
            } else {
                ModalUtils.showInfo("Thành công", "Đã trả phòng. Phiếu còn phòng chưa trả nên chưa thể lập hóa đơn thanh toán.");
            }
        } catch (ServiceException ex) {
            ModalUtils.showError("Trả phòng", ex.getMessage());
        }
    }

    void showDamageSurchargeDialog(PendingDepositRowDto row) {
        if (row == null) {
            return;
        }
        String staffId = owner.currentStaffIdFromSection();
        if (staffId == null) {
            return;
        }
        try {
            List<RoomAsset> assets = owner.listCompensatableRoomAssetsFromSection(row.getRoomId());
            if (assets.isEmpty()) {
                ModalUtils.showInfo("Phụ thu tài sản", "Phòng " + owner.displayRoomNameForRowFromSection(row) + " chưa có tài sản đang hoạt động với đơn giá đền bù.");
                return;
            }

            Dialog<List<DamageSurchargeOrderLine>> dialog = new Dialog<>();
            dialog.setTitle("Phụ thu tài sản");
            dialog.setHeaderText(null);

            ButtonType confirmType = new ButtonType("Ghi phụ thu", ButtonBar.ButtonData.OK_DONE);
            dialog.getDialogPane().getButtonTypes().addAll(confirmType, ButtonType.CANCEL);
            ModalUtils.applyStylesheet(dialog.getDialogPane());
            dialog.getDialogPane().getStyleClass().add("app-alert-prompt");
            dialog.getDialogPane().setPrefWidth(820);
            dialog.getDialogPane().setPrefHeight(660);
            dialog.initStyle(javafx.stage.StageStyle.TRANSPARENT);
            dialog.setOnShown(e -> {
                if (dialog.getDialogPane().getScene() != null) {
                    dialog.getDialogPane().getScene().setFill(javafx.scene.paint.Color.TRANSPARENT);
                }
                Node ok = dialog.getDialogPane().lookupButton(confirmType);
                if (ok instanceof javafx.scene.control.Button b && !b.getStyleClass().contains("primary-button")) {
                    b.getStyleClass().add("primary-button");
                }
                Node cancel = dialog.getDialogPane().lookupButton(ButtonType.CANCEL);
                if (cancel instanceof javafx.scene.control.Button b && !b.getStyleClass().contains("cancel-button")) {
                    b.getStyleClass().add("cancel-button");
                }
            });

            VBox root = new VBox(16);
            root.setStyle("-fx-background-color: #ffffff; -fx-padding: 18;");

            VBox info = new VBox(10);
            info.setStyle("-fx-background-color: #f8fafc; -fx-border-color: #e2e8f0; -fx-border-radius: 14; -fx-background-radius: 14; -fx-padding: 14 16;");
            Label title = new Label("THÔNG TIN CHI TIẾT PHIẾU ĐẶT PHÒNG");
            title.setStyle("-fx-text-fill: #526dff; -fx-font-size: 14px; -fx-font-weight: 900;");
            GridPane infoGrid = new GridPane();
            infoGrid.setHgap(18);
            infoGrid.setVgap(8);
            infoGrid.add(damageInfoCell("Mã chi tiết", nz(row.getReservationDetailId())), 0, 0);
            infoGrid.add(damageInfoCell("Phòng", owner.displayRoomNameForRowFromSection(row)), 1, 0);
            infoGrid.add(damageInfoCell("Khách", nz(row.getRepresentativeGuestName())), 0, 1);
            infoGrid.add(damageInfoCell("Trạng thái", owner.mapReservationStatusViFromSection(row.getStatusReservationDetail())), 1, 1);
            infoGrid.add(damageInfoCell("Nhận", owner.formatDateTimeOrDashFromSection(row.getExpectedCheckIn())), 0, 2);
            infoGrid.add(damageInfoCell("Trả", owner.formatDateTimeOrDashFromSection(row.getExpectedCheckOut())), 1, 2);
            info.getChildren().addAll(title, infoGrid);

            HBox content = new HBox(14);
            content.setAlignment(Pos.TOP_LEFT);
            VBox assetList = new VBox(10);
            assetList.setPrefWidth(400);
            assetList.setMaxWidth(Double.MAX_VALUE);
            Label assetTitle = new Label("Tài sản của phòng");
            assetTitle.setStyle("-fx-text-fill: #0f172a; -fx-font-size: 13px; -fx-font-weight: 900;");
            VBox assetRows = new VBox(8);
            ScrollPane assetScroll = new ScrollPane(assetRows);
            assetScroll.setFitToWidth(true);
            assetScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
            assetScroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
            assetScroll.setPrefHeight(360);
            assetScroll.setStyle("-fx-background-color: transparent; -fx-border-color: transparent;");
            assetList.getChildren().addAll(assetTitle, assetScroll);

            VBox selectedPanel = new VBox(10);
            selectedPanel.setPrefWidth(340);
            selectedPanel.setMaxWidth(Double.MAX_VALUE);
            Label selectedTitle = new Label("Tài sản đã chọn");
            selectedTitle.setStyle("-fx-text-fill: #0f172a; -fx-font-size: 13px; -fx-font-weight: 900;");
            VBox selectedRows = new VBox(8);
            selectedRows.setStyle("-fx-background-color: #f8fafc; -fx-border-color: #e2e8f0; -fx-border-radius: 14; -fx-background-radius: 14; -fx-padding: 12;");
            Label totalLabel = new Label("Tổng phụ thu: 0đ");
            totalLabel.setStyle("-fx-text-fill: #ef4444; -fx-font-size: 15px; -fx-font-weight: 900;");
            selectedPanel.getChildren().addAll(selectedTitle, selectedRows, totalLabel);
            HBox.setHgrow(assetList, Priority.ALWAYS);
            HBox.setHgrow(selectedPanel, Priority.ALWAYS);
            content.getChildren().addAll(assetList, selectedPanel);

            Map<String, Integer> selected = new HashMap<>();
            Map<String, Integer> remainingByAssetId = new HashMap<>();
            Map<String, Integer> chargedByAssetId = new HashMap<>();
            for (RoomAsset asset : assets) {
                int totalAmount = asset.getAmount() != null ? Math.max(0, asset.getAmount()) : 0;
                int used = owner.damageQuantityAlreadyChargedFromSection(row.getReservationDetailId(), asset.getAssetId());
                chargedByAssetId.put(asset.getAssetId(), Math.max(0, used));
                remainingByAssetId.put(asset.getAssetId(), used > 0 ? 0 : Math.max(0, totalAmount));
                assetRows.getChildren().add(createDamageAssetOption(asset, selected, selectedRows, totalLabel, assets, remainingByAssetId, chargedByAssetId));
            }
            rebuildSelectedDamageAssets(selected, selectedRows, totalLabel, assets);

            root.getChildren().addAll(info, content);
            dialog.getDialogPane().setContent(root);
            dialog.setResultConverter(type -> {
                if (type != confirmType) {
                    return null;
                }
                return selected.entrySet().stream()
                        .filter(e -> e.getValue() != null && e.getValue() > 0)
                        .map(e -> new DamageSurchargeOrderLine(e.getKey(), e.getValue()))
                        .toList();
            });

            Optional<List<DamageSurchargeOrderLine>> raw = dialog.showAndWait();
            if (raw.isEmpty()) {
                return;
            }
            List<DamageSurchargeOrderLine> lines = raw.get();
            if (lines.isEmpty()) {
                ModalUtils.showError("Phụ thu tài sản", "Chưa chọn tài sản hư hại.");
                return;
            }
            owner.recordDamageSurchargeFromSection(
                    row.getReservationDetailId(),
                    staffId,
                    lines,
                    "Phụ thu tài sản phòng " + row.getRoomId());
            ModalUtils.showInfo("Phụ thu tài sản", "Đã ghi phụ thu tài sản hư hại cho chi tiết " + row.getReservationDetailId() + ".");
            owner.reloadDataFromSection();
        } catch (ServiceException | IllegalArgumentException ex) {
            ModalUtils.showError("Phụ thu tài sản", ex.getMessage());
        }
    }

    void issueInvoice(PendingDepositRowDto row) {
        if (row == null) {
            return;
        }
        if ("NoShow".equalsIgnoreCase(nz(row.getStatusReservationDetail()))
                && !owner.isReservationReadyForPaymentFromSection(row.getReservationId())) {
            BigDecimal deposit = row.getTotalDepositCollected() != null
                    ? row.getTotalDepositCollected()
                    : BigDecimal.ZERO;
            ModalUtils.showInfo("Hóa đơn vắng mặt",
                    "Phòng " + owner.displayRoomNameForRowFromSection(row)
                            + " đã ghi nhận giữ 100% cọc: "
                            + vndFormat.format(deposit)
                            + "đ. Hóa đơn thanh toán cuối chỉ lập khi toàn bộ phòng trong phiếu đã kết thúc.");
            return;
        }
        owner.showCheckoutInvoiceFromSection(row.getReservationId());
    }

    void showCheckoutInvoice(String reservationId) {
        String staffId = owner.currentStaffIdFromSection();
        if (staffId == null) {
            return;
        }
        try {
            currentCheckoutDraft = owner.buildCheckoutInvoiceDraftFromSection(reservationId, staffId);
            checkoutBankTransfer = true;
            checkoutBankTransferConfirmed = false;
            checkoutPaymentProcessing = false;
            checkoutPayOsSession = null;
            stopCheckoutPayOsPolling();
            if (transferNoteField != null) {
                transferNoteField.clear();
            }
            renderCheckoutInvoiceDraft();
            if (checkoutOverlay != null) {
                checkoutOverlay.setManaged(true);
                checkoutOverlay.setVisible(true);
            }
        } catch (ServiceException ex) {
            ModalUtils.showError("Phiếu thanh toán", ex.getMessage());
        }
    }

    void selectCheckoutTransfer(ActionEvent event) {
        if (checkoutBankTransferConfirmed || checkoutPaymentProcessing) {
            ModalUtils.showWarning(owner.ownerWindowFromSection(), "Thanh toán", "Không thể đổi phương thức",
                    "Tiền đã vào hệ thống, hóa đơn đang được ghi nhận.", null);
            return;
        }
        checkoutBankTransfer = true;
        checkoutBankTransferConfirmed = false;
        cancelCheckoutPayOsSession("Switch checkout transfer session");
        checkoutPayOsSession = null;
        updateCheckoutPaymentUi();
    }

    void selectCheckoutCash(ActionEvent event) {
        if (checkoutBankTransferConfirmed || checkoutPaymentProcessing) {
            ModalUtils.showWarning(owner.ownerWindowFromSection(), "Thanh toán", "Không thể đổi sang tiền mặt",
                    "Tiền đã vào hệ thống, hóa đơn đang được ghi nhận.", null);
            return;
        }
        checkoutBankTransfer = false;
        checkoutBankTransferConfirmed = false;
        cancelCheckoutPayOsSession("Switch to cash");
        CustomerDisplayServer.getInstance().showIdle();
        if (cashReceivedField != null
                && (cashReceivedField.getText() == null || cashReceivedField.getText().isBlank())
                && currentCheckoutDraft != null) {
            cashReceivedField.setText(owner.toWholeVndInputFromSection(currentCheckoutDraft.totals().netPayable()));
        }
        updateCheckoutPaymentUi();
    }

    void selectCheckoutModeQR(ActionEvent event) {
        if (checkoutBankTransferConfirmed || checkoutPaymentProcessing) {
            return;
        }
        checkoutBankTransfer = true;
        checkoutBankTransferConfirmed = false;
        cancelCheckoutPayOsSession("Switch checkout QR session");
        checkoutPayOsSession = null;
        updateCheckoutPaymentUi();
    }

    void selectCheckoutModeManual(ActionEvent event) {
        if (checkoutBankTransferConfirmed || checkoutPaymentProcessing) {
            return;
        }
        checkoutBankTransfer = true;
        checkoutBankTransferConfirmed = false;
        cancelCheckoutPayOsSession("Switch checkout manual session");
        checkoutPayOsSession = null;
        updateCheckoutPaymentUi();
    }

    void perfectCheckoutCash(ActionEvent event) {
        if (currentCheckoutDraft != null && cashReceivedField != null) {
            cashReceivedField.setText(owner.toWholeVndInputFromSection(currentCheckoutDraft.totals().netPayable()));
            updateCheckoutPaymentUi();
        }
    }

    void applyCheckoutCashSuggestion(ActionEvent event) {
        if (cashReceivedField == null || event == null || !(event.getSource() instanceof Button button)) {
            return;
        }
        Object data = button.getUserData();
        if (data == null) {
            return;
        }
        try {
            BigDecimal add = new BigDecimal(data.toString());
            BigDecimal current = owner.parseMoneyVndFromSection(cashReceivedField.getText());
            cashReceivedField.setText(owner.toWholeVndInputFromSection(current.add(add)));
            updateCheckoutPaymentUi();
        } catch (NumberFormatException ignored) {
        }
    }

    void printCheckoutPos(ActionEvent event) {
        try {
            String printerName = owner.printCheckoutEstimateFromSection(currentCheckoutDraft);
            ModalUtils.showInfo("In tạm tính", "Đã gửi phiếu tạm tính sang máy in: " + printerName + ".");
        } catch (ServiceException ex) {
            ModalUtils.showError("In tạm tính", ex.getMessage());
        }
    }

    void cancelCheckoutInvoice(ActionEvent event) {
        if (checkoutBankTransferConfirmed || checkoutPaymentProcessing) {
            ModalUtils.showWarning(owner.ownerWindowFromSection(), "Thanh toán", "Không thể hủy thao tác",
                    "PayOS đã xác nhận tiền vào, hệ thống đang ghi nhận hóa đơn.", null);
            return;
        }
        checkoutBankTransferConfirmed = false;
        stopCheckoutPayOsPolling();
        cancelCheckoutPayOsSession("Cancel checkout invoice");
        CustomerDisplayServer.getInstance().showIdle();
        currentCheckoutDraft = null;
        if (checkoutOverlay != null) {
            checkoutOverlay.setVisible(false);
            checkoutOverlay.setManaged(false);
        }
    }

    void markCheckoutBankTransferConfirmed(String reservationId) {
        if (currentCheckoutDraft == null || reservationId == null
                || !reservationId.equalsIgnoreCase(nz(currentCheckoutDraft.reservationId()))) {
            return;
        }
        checkoutBankTransferConfirmed = true;
        setCheckoutActionsLocked(true);
        setText(paymentStatusLabel, "PayOS đã xác nhận tiền vào. Đang ghi nhận hóa đơn...");
        setText(confirmStatusLabel, "Đang tự động xác nhận thanh toán, vui lòng chờ.");
        updateCheckoutPaymentUi();
    }

    void finalizeCheckout(ActionEvent event) {
        if (checkoutPaymentProcessing) {
            return;
        }
        if (currentCheckoutDraft == null) {
            ModalUtils.showError("Thanh toán", "Chưa có phiếu thanh toán để xác nhận.");
            return;
        }
        BigDecimal net = currentCheckoutDraft.totals().netPayable() != null ? currentCheckoutDraft.totals().netPayable() : BigDecimal.ZERO;
        BigDecimal received = cashReceivedField != null ? owner.parseMoneyVndFromSection(cashReceivedField.getText()) : BigDecimal.ZERO;
        if (!checkoutBankTransfer && received.compareTo(net) < 0) {
            ModalUtils.showError("Thanh toán tiền mặt", "Tiền khách đưa chưa đủ. Còn phải thu " + owner.formatMoneyOrDashFromSection(net) + ".");
            return;
        }
        if (checkoutBankTransfer && !checkoutBankTransferConfirmed) {
            ModalUtils.showError("Thanh toán chuyển khoản", "PayOS chưa xác nhận tiền vào, không thể xác nhận thanh toán.");
            return;
        }
        String staffId = owner.currentStaffIdFromSection();
        if (staffId == null) {
            return;
        }
        try {
            checkoutPaymentProcessing = true;
            updateCheckoutPaymentUi();
            owner.completePendingCheckoutRowsBeforePaymentFromSection(currentCheckoutDraft.reservationId());
            String invoiceId = owner.confirmCheckoutInvoicePaymentFromSection(new CheckoutPaymentRequest(
                    currentCheckoutDraft.reservationId(),
                    staffId,
                    checkoutBankTransfer,
                    received,
                    transferNoteField != null ? transferNoteField.getText() : null));
            CheckoutInvoiceDraft paidDraft = currentCheckoutDraft;
            BigDecimal paidAmount = net;
            String paidReservationId = currentCheckoutDraft.reservationId();
            boolean paidByTransfer = checkoutBankTransfer;
            String representativeEmail = resolveRepresentativeEmail(currentCheckoutDraft);
            String printStatus;
            try {
                String printerName = owner.printCheckoutPosFromSection(paidDraft, paidByTransfer);
                printStatus = "\nĐã gửi hóa đơn POS sang máy in: " + printerName + ".";
            } catch (ServiceException printEx) {
                printStatus = "\nChưa in được hóa đơn POS: " + printEx.getMessage();
            }
            closeCheckoutInvoiceAfterSuccessfulPayment(paidByTransfer);
            if (paidByTransfer) {
                CustomerDisplayServer.getInstance().showSuccess(
                        "Thanh toán hóa đơn thành công",
                        paidAmount,
                        "Phiếu đặt phòng " + nz(paidReservationId));
            } else {
                CustomerDisplayServer.getInstance().showIdle();
            }
            String emailStatus = sendCheckoutInvoiceEmail(invoiceId, representativeEmail);
            ModalUtils.showInfo("Thanh toán thành công",
                    "Đã lập hóa đơn " + nz(invoiceId) + " và ghi nhận thanh toán."
                            + printStatus
                            + (emailStatus.isBlank() ? "" : "\n" + emailStatus));
            owner.reloadDataFromSection();
        } catch (ServiceException ex) {
            checkoutPaymentProcessing = false;
            ModalUtils.showError("Thanh toán", ex.getMessage());
            updateCheckoutPaymentUi();
        }
    }

    private String resolveRepresentativeEmail(CheckoutInvoiceDraft draft) {
        if (draft == null) {
            return "";
        }
        try {
            return owner.representativeEmailForReservationFromSection(draft.reservationId());
        } catch (ServiceException ex) {
            return "";
        }
    }

    private String sendCheckoutInvoiceEmail(String invoiceId, String recipientEmail) {
        if (recipientEmail == null || recipientEmail.isBlank()) {
            return "Chưa gửi hóa đơn PDF vì khách đại diện chưa có thư điện tử.";
        }
        try {
            owner.emailCheckoutInvoicePdfFromSection(invoiceId, recipientEmail);
            return "Đã gửi PDF hóa đơn tới " + recipientEmail.trim() + ".";
        } catch (ServiceException ex) {
            return "Thanh toán đã hoàn tất nhưng gửi hóa đơn PDF thất bại: " + ex.getMessage();
        }
    }

    void completePendingCheckoutRowsBeforePayment(String reservationId) {
        if (reservationId == null || reservationId.isBlank()) {
            return;
        }
        List<PendingDepositRowDto> checkingOutRows = owner.loadedRowsForSection().stream()
                .filter(r -> reservationId.equalsIgnoreCase(nz(r.getReservationId())))
                .filter(r -> "CheckingOut".equalsIgnoreCase(nz(r.getStatusReservationDetail())))
                .toList();
        for (PendingDepositRowDto row : checkingOutRows) {
            owner.completeCheckoutFromSection(row.getReservationDetailId());
        }
    }

    private void renderCheckoutInvoiceDraft() {
        if (currentCheckoutDraft == null) {
            return;
        }
        setText(invoiceSubtitleLabel, "Phiếu " + nz(currentCheckoutDraft.reservationId()) + " • " + owner.mapBookingTypeViFromSection(currentCheckoutDraft.bookingType()));
        setText(invoiceIdLabel, nz(currentCheckoutDraft.invoiceId()));
        setText(reservationIdLabel, nz(currentCheckoutDraft.reservationId()));
        setText(staffLabel, nz(currentCheckoutDraft.staffId()) + " - " + nz(currentCheckoutDraft.staffName()));
        setText(issueTimeLabel, owner.formatDateTimeForSection(currentCheckoutDraft.issueTime()));
        setText(guestLabel, nz(currentCheckoutDraft.representativeGuestName()));
        setText(guestPhoneLabel, nz(currentCheckoutDraft.representativeGuestPhone()));
        setText(expectedInLabel, owner.formatDateTimeForSection(currentCheckoutDraft.expectedCheckIn()));
        setText(expectedOutLabel, owner.formatDateTimeForSection(currentCheckoutDraft.expectedCheckOut()));
        String signDate = "Ngày ký: " + currentCheckoutDraft.issueTime().format(DateTimeFormatter.ofPattern("dd / MM / yyyy"));
        setText(signGuestNameLabel, nz(currentCheckoutDraft.representativeGuestName()));
        setText(signStaffNameLabel, nz(currentCheckoutDraft.staffName()));
        setText(signGuestTimeLabel, signDate);
        setText(signStaffTimeLabel, signDate);
        renderCheckoutRooms();
        renderCheckoutBreakdowns();
        var totals = currentCheckoutDraft.totals();
        setText(totalRoomLabel, "Tiền phòng: " + owner.formatMoneyOrDashFromSection(totals.totalRoom()));
        setText(totalServiceLabel, "Dịch vụ: " + owner.formatMoneyOrDashFromSection(totals.totalService()));
        setText(totalSurchargeLabel, "Phụ thu: " + owner.formatMoneyOrDashFromSection(totals.totalSurcharge()));
        setText(totalDiscountLabel, "Giảm giá: " + owner.formatMoneyOrDashFromSection(totals.totalDiscount()));
        setText(totalDepositLabel, "Cọc/phiếu thu: " + owner.formatMoneyOrDashFromSection(totals.totalDeposit()));
        setText(totalRefundLabel, "");
        setText(grossLabel, "Tổng trước cọc: " + owner.formatMoneyOrDashFromSection(totals.grossAmount()));
        setText(netPayableLabel, "Còn phải thu: " + owner.formatMoneyOrDashFromSection(totals.netPayable()));
        if (cashReceivedField != null) {
            cashReceivedField.clear();
            if (!checkoutCashListenerAttached) {
                cashReceivedField.textProperty().addListener((obs, oldValue, newValue) -> updateCheckoutPaymentUi());
                checkoutCashListenerAttached = true;
            }
        }
        updateCheckoutPaymentUi();
    }

    private void renderCheckoutRooms() {
        if (roomRowsBox == null) {
            return;
        }
        roomRowsBox.getChildren().clear();
        HBox header = checkoutRow("Phòng", "Loại phòng", "Đơn giá", "Số ngày/giờ", "Thành tiền", true);
        roomRowsBox.getChildren().add(header);
        for (CheckoutInvoiceRoomLine line : currentCheckoutDraft.rooms()) {
            roomRowsBox.getChildren().add(checkoutRow(
                    nz(line.roomName()) + " (" + nz(line.roomId()) + ")",
                    nz(line.roomType()),
                    owner.formatMoneyOrDashFromSection(line.unitPrice()),
                    nz(line.durationText()),
                    owner.formatMoneyOrDashFromSection(line.amount()),
                    false));
        }
    }

    private HBox checkoutRow(String a, String b, String c, String d, String e, boolean header) {
        HBox row = new HBox(10);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setStyle(header
                ? "-fx-background-color: #eff6ff; -fx-background-radius: 10; -fx-padding: 10 12;"
                : "-fx-background-color: #ffffff; -fx-border-color: #e2e8f0; -fx-border-radius: 10; -fx-background-radius: 10; -fx-padding: 10 12;");
        row.getChildren().addAll(checkoutCell(a, 1.4, header), checkoutCell(b, 1.0, header), checkoutCell(c, 1.0, header), checkoutCell(d, 1.0, header), checkoutCell(e, 1.0, header));
        return row;
    }

    private Label checkoutCell(String text, double grow, boolean header) {
        Label label = new Label(text == null || text.isBlank() ? "—" : text);
        label.setWrapText(true);
        label.setMaxWidth(Double.MAX_VALUE);
        label.setStyle("-fx-text-fill: " + (header ? "#1d4ed8" : "#0f172a") + "; -fx-font-size: 12px; -fx-font-weight: " + (header ? "900" : "700") + ";");
        HBox.setHgrow(label, Priority.ALWAYS);
        label.setMinWidth(120 * grow);
        return label;
    }

    private void renderCheckoutBreakdowns() {
        if (breakdownsBox == null) {
            return;
        }
        breakdownsBox.getChildren().clear();
        for (CheckoutInvoiceRoomBreakdown room : currentCheckoutDraft.roomBreakdowns()) {
            VBox card = new VBox(8);
            card.setStyle("-fx-background-color: #ffffff; -fx-border-color: #fed7aa; -fx-border-radius: 12; -fx-background-radius: 12; -fx-padding: 12;");
            String roomName = nz(room.roomName());
            Label title = new Label((roomName.toLowerCase(Locale.ROOT).startsWith("phòng ") ? roomName : "Phòng " + roomName)
                    + " (" + nz(room.roomId()) + ")");
            title.setStyle("-fx-text-fill: #9a3412; -fx-font-size: 14px; -fx-font-weight: 900;");
            card.getChildren().add(title);
            addChargeGroup(card, "Tiền phòng", room.roomCharges());
            addChargeGroup(card, "Dịch vụ", room.serviceCharges());
            addChargeGroup(card, "Phiếu thu / cọc", room.depositReceipts());
            addChargeGroup(card, "Phụ thu", room.surchargeCharges());
            addChargeGroup(card, "Điều chỉnh khác", room.adjustmentCharges());
            breakdownsBox.getChildren().add(card);
        }
    }

    private void addChargeGroup(VBox card, String title, List<CheckoutInvoiceChargeLine> lines) {
        if (lines == null || lines.isEmpty()) {
            return;
        }
        Label label = new Label(title);
        label.setStyle("-fx-text-fill: #475569; -fx-font-size: 12px; -fx-font-weight: 900;");
        card.getChildren().add(label);
        for (CheckoutInvoiceChargeLine line : lines) {
            if (isNightlyRoomChangeLine(line)) {
                card.getChildren().add(nightlyRoomChangeNode(line));
                continue;
            }
            HBox row = new HBox(10);
            row.setAlignment(Pos.CENTER_LEFT);
            boolean hideProratedNote = "RoomCharge".equalsIgnoreCase(line.type())
                    && line.note() != null
                    && line.note().toLowerCase(Locale.ROOT).contains("tỷ lệ thời gian");
            Label desc = new Label(nz(line.description())
                    + (!hideProratedNote && !shouldShowRoomChangeNote(line) && line.note() != null && !line.note().isBlank() ? " — " + line.note() : ""));
            desc.setWrapText(true);
            desc.setStyle("-fx-text-fill: #334155; -fx-font-size: 12px; -fx-font-weight: 700;");
            HBox.setHgrow(desc, Priority.ALWAYS);
            Label amount = new Label(owner.formatMoneyOrDashFromSection(line.amount()));
            amount.setStyle("-fx-text-fill: #0f172a; -fx-font-size: 12px; -fx-font-weight: 900;");
            row.getChildren().addAll(desc, amount);
            card.getChildren().add(row);
            if (shouldShowRoomChangeNote(line)) {
                Label note = new Label(line.note().trim());
                note.setStyle("-fx-text-fill: #475569; -fx-font-size: 11px; -fx-font-weight: 800;");
                card.getChildren().add(note);
            }
            if ("RoomCharge".equalsIgnoreCase(line.type())
                    && (line.startTime() != null || line.endTime() != null)) {
                Label time = new Label(owner.formatDateTimeOrDashFromSection(line.startTime())
                        + " - " + owner.formatDateTimeOrDashFromSection(line.endTime()));
                time.setStyle("-fx-text-fill: #64748b; -fx-font-size: 11px; -fx-font-weight: 700;");
                card.getChildren().add(time);
            }
        }
    }

    private VBox nightlyRoomChangeNode(CheckoutInvoiceChargeLine line) {
        VBox box = new VBox(4);
        Label desc = new Label(nz(line.description()));
        desc.setWrapText(true);
        desc.setStyle("-fx-text-fill: #334155; -fx-font-size: 12px; -fx-font-weight: 800;");

        HBox amountRow = new HBox(10);
        amountRow.setAlignment(Pos.CENTER_LEFT);
        Label formula = new Label(nightlyQuantityPriceText(line));
        formula.setStyle("-fx-text-fill: #334155; -fx-font-size: 12px; -fx-font-weight: 700;");
        HBox.setHgrow(formula, Priority.ALWAYS);
        Label amount = new Label(owner.formatMoneyOrDashFromSection(line.amount()));
        amount.setStyle("-fx-text-fill: #0f172a; -fx-font-size: 12px; -fx-font-weight: 900;");
        amountRow.getChildren().addAll(formula, amount);

        Label time = new Label(owner.formatDateTimeOrDashFromSection(line.startTime())
                + " - " + owner.formatDateTimeOrDashFromSection(line.endTime()));
        time.setStyle("-fx-text-fill: #64748b; -fx-font-size: 11px; -fx-font-weight: 700;");
        box.getChildren().addAll(desc, amountRow, time);
        return box;
    }

    private boolean isNightlyRoomChangeLine(CheckoutInvoiceChargeLine line) {
        if (line == null || !"RoomCharge".equalsIgnoreCase(line.type())) {
            return false;
        }
        String description = nz(line.description()).toLowerCase(Locale.ROOT);
        return description.contains("trước đổi phòng") || description.contains("sau đổi phòng");
    }

    private boolean shouldShowRoomChangeNote(CheckoutInvoiceChargeLine line) {
        return line != null
                && "RoomCharge".equalsIgnoreCase(line.type())
                && line.note() != null
                && line.note().trim().startsWith("Đổi phòng ");
    }

    private String nightlyQuantityPriceText(CheckoutInvoiceChargeLine line) {
        BigDecimal q = line.quantity() != null ? line.quantity() : BigDecimal.ONE;
        return q.stripTrailingZeros().toPlainString()
                + " đêm x "
                + owner.formatMoneyOrDashFromSection(line.unitPrice());
    }

    private void applyCheckoutPaneVisibility() {
        if (transferPane != null) {
            transferPane.setVisible(checkoutBankTransfer);
            transferPane.setManaged(checkoutBankTransfer);
        }
        if (cashPane != null) {
            cashPane.setVisible(!checkoutBankTransfer);
            cashPane.setManaged(!checkoutBankTransfer);
        }
        String active = "-fx-background-color: #5c7cfa; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 8 20; -fx-background-radius: 6; -fx-cursor: hand;";
        String inactive = "-fx-background-color: #f1f5f9; -fx-text-fill: #475569; -fx-font-weight: bold; -fx-padding: 8 20; -fx-background-radius: 6; -fx-cursor: hand;";
        if (payTransferButton != null) {
            payTransferButton.setStyle(checkoutBankTransfer ? active : inactive);
        }
        if (payCashButton != null) {
            payCashButton.setStyle(checkoutBankTransfer ? inactive : active);
        }
    }

    private void updateCheckoutPaymentUi() {
        if (currentCheckoutDraft == null) {
            return;
        }
        applyCheckoutPaneVisibility();
        BigDecimal net = currentCheckoutDraft.totals().netPayable() != null ? currentCheckoutDraft.totals().netPayable() : BigDecimal.ZERO;
        BigDecimal received = cashReceivedField != null ? owner.parseMoneyVndFromSection(cashReceivedField.getText()) : BigDecimal.ZERO;
        setText(cashChangeLabel, owner.formatMoneyOrDashFromSection(checkoutBankTransfer ? BigDecimal.ZERO : received.subtract(net).max(BigDecimal.ZERO)));
        if (checkoutBankTransfer) {
            ensureCheckoutPayOsSession();
            startCheckoutPayOsPolling();
        }
        boolean canConfirm = !checkoutPaymentProcessing
                && (checkoutBankTransfer ? checkoutBankTransferConfirmed : received.compareTo(net) >= 0);
        if (checkoutBankTransfer) {
            setText(paymentStatusLabel, checkoutBankTransferConfirmed
                    ? "PayOS đã xác nhận tiền vào. Đang ghi nhận hóa đơn..."
                    : checkoutPayOsSession != null
                            ? "Chuyển khoản đang chờ PayOS xác nhận tiền vào. Mã giao dịch: " + checkoutPayOsSession.orderCode()
                            : "Chuyển khoản đang chờ tạo phiên PayOS.");
            setText(confirmStatusLabel, checkoutBankTransferConfirmed
                    ? "Đang tự động xác nhận thanh toán, vui lòng chờ."
                    : "Chưa thể xác nhận thanh toán khi PayOS còn đang chờ.");
        } else if (canConfirm) {
            setText(paymentStatusLabel, "Đang chọn: Tiền mặt. Số tiền khách đưa đã đủ để thanh toán.");
            setText(confirmStatusLabel, "Sẵn sàng xác nhận thanh toán tiền mặt.");
        } else {
            setText(paymentStatusLabel, "Đang chọn: Tiền mặt. Tiền khách đưa phải lớn hơn hoặc bằng số còn phải thu.");
            setText(confirmStatusLabel, "Đang chờ khách đưa đủ tiền để xác nhận thanh toán.");
        }
        if (confirmPaymentButton != null) {
            confirmPaymentButton.setDisable(!canConfirm);
            confirmPaymentButton.setStyle(canConfirm
                    ? "-fx-background-color: #16a34a; -fx-background-radius: 6; -fx-border-radius: 6; -fx-padding: 10 20; -fx-text-fill: white; -fx-font-weight: bold; -fx-opacity: 1;"
                    : "-fx-background-color: #cbd5e1; -fx-background-radius: 6; -fx-border-radius: 6; -fx-padding: 10 20; -fx-text-fill: #64748b; -fx-font-weight: bold; -fx-opacity: 1;");
        }
        setText(bankLabel, "Ngân hàng: " + TransferDisplayConfig.bankDisplayName());
        setText(accountLabel, "Số tài khoản: " + TransferDisplayConfig.accountNumber());
        setText(accountHolderLabel, "Chủ tài khoản: " + TransferDisplayConfig.accountHolder());
        refreshCheckoutTransferQr();
    }

    private void refreshCheckoutTransferQr() {
        if (checkoutQrImageView == null || currentCheckoutDraft == null) {
            return;
        }
        BigDecimal amount = currentCheckoutDraft.totals().netPayable() != null ? currentCheckoutDraft.totals().netPayable() : BigDecimal.ZERO;
        if (checkoutPayOsSession == null || checkoutPayOsSession.qrCode() == null || checkoutPayOsSession.qrCode().isBlank()) {
            checkoutQrImageView.setImage(null);
            return;
        }
        String payload = checkoutPayOsSession.qrCode();
        checkoutQrImageView.setImage(QrCodeUtil.toFxImage(payload, 260));
        if (checkoutBankTransfer && !checkoutBankTransferConfirmed) {
            CustomerDisplayServer.getInstance().showPayment(
                    "Thanh toán hóa đơn",
                    "Quét QR để thanh toán khi trả phòng",
                    amount,
                    "Phiếu đặt phòng " + nz(currentCheckoutDraft.reservationId()),
                    payload);
        }
    }

    private void ensureCheckoutPayOsSession() {
        if (!checkoutBankTransfer || checkoutPayOsSession != null || currentCheckoutDraft == null) {
            return;
        }
        BigDecimal amount = currentCheckoutDraft.totals().netPayable() != null
                ? currentCheckoutDraft.totals().netPayable()
                : BigDecimal.ZERO;
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            checkoutBankTransferConfirmed = true;
            return;
        }
        try {
            checkoutPayOsSession = owner.createCheckoutPayOsSessionFromSection(
                    "HD " + currentCheckoutDraft.reservationId(),
                    amount,
                    "Thanh toan hoa don " + currentCheckoutDraft.reservationId());
            startCheckoutPayOsPolling();
        } catch (ServiceException ex) {
            setText(confirmStatusLabel, ex.getMessage());
        }
    }

    private void startCheckoutPayOsPolling() {
        if (!checkoutBankTransfer
                || checkoutBankTransferConfirmed
                || checkoutPaymentProcessing
                || checkoutPayOsSession == null) {
            return;
        }
        if (checkoutPayOsPoller == null) {
            checkoutPayOsPoller = new PauseTransition(Duration.seconds(3));
            checkoutPayOsPoller.setOnFinished(event -> pollCheckoutPayOsStatus());
        }
        if (checkoutPayOsPoller.getStatus() != javafx.animation.Animation.Status.RUNNING) {
            checkoutPayOsPoller.playFromStart();
        }
    }

    private void stopCheckoutPayOsPolling() {
        if (checkoutPayOsPoller != null) {
            checkoutPayOsPoller.stop();
        }
        checkoutPayOsPollInFlight = false;
    }

    private void pollCheckoutPayOsStatus() {
        if (checkoutPayOsPollInFlight
                || !checkoutBankTransfer
                || checkoutBankTransferConfirmed
                || checkoutPaymentProcessing
                || checkoutPayOsSession == null
                || currentCheckoutDraft == null) {
            return;
        }
        checkoutPayOsPollInFlight = true;
        PayOsPaymentService.PaymentSession session = checkoutPayOsSession;
        Thread worker = new Thread(() -> {
            String status = "";
            ServiceException error = null;
            try {
                status = owner.checkoutPayOsStatusFromSection(session);
            } catch (ServiceException ex) {
                error = ex;
            }
            String statusResult = status;
            ServiceException errorResult = error;
            Platform.runLater(() -> {
                checkoutPayOsPollInFlight = false;
                if (currentCheckoutDraft == null || checkoutPayOsSession != session) {
                    return;
                }
                if (errorResult != null) {
                    setText(confirmStatusLabel, "Chưa kiểm tra được PayOS: " + errorResult.getMessage());
                    startCheckoutPayOsPolling();
                    return;
                }
                String normalized = statusResult != null ? statusResult.trim().toUpperCase(Locale.ROOT) : "";
                if ("PAID".equals(normalized)) {
                    stopCheckoutPayOsPolling();
                    handleCheckoutPayOsPaid();
                } else if ("CANCELLED".equals(normalized) || "EXPIRED".equals(normalized)) {
                    setText(paymentStatusLabel, "Phiên PayOS đã " + ("EXPIRED".equals(normalized) ? "hết hạn" : "bị hủy") + ".");
                    setText(confirmStatusLabel, "Tạo lại phiên PayOS hoặc chọn phương thức thanh toán khác.");
                    stopCheckoutPayOsPolling();
                } else {
                    setText(paymentStatusLabel, "Chuyển khoản đang chờ PayOS xác nhận tiền vào. Mã giao dịch: " + session.orderCode());
                    startCheckoutPayOsPolling();
                }
            });
        }, "checkout-payos-status-poller");
        worker.setDaemon(true);
        worker.start();
    }

    private void handleCheckoutPayOsPaid() {
        if (checkoutPaymentProcessing || currentCheckoutDraft == null) {
            return;
        }
        markCheckoutBankTransferConfirmed(currentCheckoutDraft.reservationId());
        LocalNotificationServer.getInstance().pushTransferSuccess(
                "PayOS đã nhận tiền hóa đơn",
                owner.formatMoneyOrDashFromSection(currentCheckoutDraft.totals().netPayable()),
                "Phiếu đặt phòng " + nz(currentCheckoutDraft.reservationId()));
        finalizeCheckout(null);
    }

    private void cancelCheckoutPayOsSession(String reason) {
        stopCheckoutPayOsPolling();
        if (checkoutPayOsSession == null) {
            return;
        }
        try {
            owner.cancelCheckoutPayOsSessionFromSection(checkoutPayOsSession, reason);
        } catch (ServiceException ex) {
            ModalUtils.showError("PayOS", ex.getMessage());
        } finally {
            checkoutPayOsSession = null;
        }
    }

    private void closeCheckoutInvoiceAfterSuccessfulPayment(boolean paidByTransfer) {
        stopCheckoutPayOsPolling();
        checkoutPayOsSession = null;
        checkoutBankTransferConfirmed = false;
        checkoutPaymentProcessing = false;
        setCheckoutActionsLocked(false);
        currentCheckoutDraft = null;
        if (checkoutOverlay != null) {
            checkoutOverlay.setVisible(false);
            checkoutOverlay.setManaged(false);
        }
        if (!paidByTransfer) {
            CustomerDisplayServer.getInstance().showIdle();
        }
    }

    private void setCheckoutActionsLocked(boolean locked) {
        if (payTransferButton != null) {
            payTransferButton.setDisable(locked);
        }
        if (payCashButton != null) {
            payCashButton.setDisable(locked);
        }
        if (confirmPaymentButton != null && locked) {
            confirmPaymentButton.setDisable(true);
        }
    }

    private void setText(Label label, String text) {
        if (label != null) {
            label.setText(text == null || text.isBlank() ? "—" : text);
        }
    }

    private Node damageInfoCell(String label, String value) {
        VBox box = new VBox(2);
        box.setMinWidth(260);
        Label l = new Label(label);
        l.setStyle("-fx-text-fill: #94a3b8; -fx-font-size: 11px; -fx-font-weight: 800;");
        Label v = new Label(value == null || value.isBlank() ? "—" : value);
        v.setWrapText(true);
        v.setStyle("-fx-text-fill: #0f172a; -fx-font-size: 13px; -fx-font-weight: 800;");
        box.getChildren().addAll(l, v);
        return box;
    }

    private Node createDamageAssetOption(RoomAsset asset,
                                         Map<String, Integer> selected,
                                         VBox selectedRows,
                                         Label totalLabel,
                                         List<RoomAsset> allAssets,
                                         Map<String, Integer> remainingByAssetId,
                                         Map<String, Integer> chargedByAssetId) {
        HBox row = new HBox(10);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setStyle("-fx-background-color: #ffffff; -fx-border-color: #e2e8f0; -fx-border-radius: 12; -fx-background-radius: 12; -fx-padding: 10 12;");
        VBox text = new VBox(3);
        Label name = new Label(nz(asset.getAssetName()));
        name.setWrapText(true);
        name.setStyle("-fx-text-fill: #0f172a; -fx-font-size: 13px; -fx-font-weight: 900;");
        BigDecimal unit = asset.getCompensationPrice() != null ? asset.getCompensationPrice() : BigDecimal.ZERO;
        int available = asset.getAmount() != null ? Math.max(0, asset.getAmount()) : 0;
        int remaining = remainingByAssetId.getOrDefault(asset.getAssetId(), available);
        int charged = chargedByAssetId.getOrDefault(asset.getAssetId(), 0);
        Label meta = new Label(nz(asset.getAssetId()) + " • " + vndFormat.format(unit) + "đ • Còn phụ thu: " + remaining + "/" + available
                + (charged > 0 ? " • Đã phụ thu: " + charged : ""));
        meta.setStyle("-fx-text-fill: #64748b; -fx-font-size: 11px; -fx-font-weight: 700;");
        text.getChildren().addAll(name, meta);
        HBox.setHgrow(text, Priority.ALWAYS);

        Spinner<Integer> qty = new Spinner<>(new SpinnerValueFactory.IntegerSpinnerValueFactory(0, remaining, 0));
        qty.setEditable(true);
        qty.setPrefWidth(72);
        qty.setDisable(remaining <= 0);
        if (remaining <= 0) {
            row.setOpacity(0.58);
            row.setStyle("-fx-background-color: #f8fafc; -fx-border-color: #e2e8f0; -fx-border-radius: 12; -fx-background-radius: 12; -fx-padding: 10 12;");
        }
        qty.valueProperty().addListener((obs, oldValue, newValue) -> {
            int n = newValue != null ? Math.max(0, newValue) : 0;
            if (n > 0) {
                selected.put(asset.getAssetId(), n);
            } else {
                selected.remove(asset.getAssetId());
            }
            rebuildSelectedDamageAssets(selected, selectedRows, totalLabel, allAssets);
        });
        row.getChildren().addAll(text, qty);
        return row;
    }

    private void rebuildSelectedDamageAssets(Map<String, Integer> selected,
                                             VBox selectedRows,
                                             Label totalLabel,
                                             List<RoomAsset> allAssets) {
        selectedRows.getChildren().clear();
        BigDecimal total = BigDecimal.ZERO;
        if (selected.isEmpty()) {
            Label empty = new Label("Chưa chọn tài sản.");
            empty.setStyle("-fx-text-fill: #94a3b8; -fx-font-size: 12px; -fx-font-weight: 700;");
            selectedRows.getChildren().add(empty);
        } else {
            for (RoomAsset asset : allAssets) {
                Integer qty = selected.get(asset.getAssetId());
                if (qty == null || qty <= 0) {
                    continue;
                }
                BigDecimal unit = asset.getCompensationPrice() != null ? asset.getCompensationPrice() : BigDecimal.ZERO;
                BigDecimal lineTotal = unit.multiply(BigDecimal.valueOf(qty));
                total = total.add(lineTotal);
                HBox row = new HBox(8);
                row.setAlignment(Pos.CENTER_LEFT);
                Label name = new Label(nz(asset.getAssetName()) + " x" + qty);
                name.setWrapText(true);
                name.setStyle("-fx-text-fill: #0f172a; -fx-font-size: 12px; -fx-font-weight: 800;");
                HBox.setHgrow(name, Priority.ALWAYS);
                Label amount = new Label(vndFormat.format(lineTotal) + "đ");
                amount.setStyle("-fx-text-fill: #0f172a; -fx-font-size: 12px; -fx-font-weight: 900;");
                row.getChildren().addAll(name, amount);
                selectedRows.getChildren().add(row);
            }
        }
        totalLabel.setText("Tổng phụ thu: " + vndFormat.format(total) + "đ");
    }

    LocalDateTime noShowEligibleAt(PendingDepositRowDto row) {
        if (row == null || row.getExpectedCheckIn() == null) {
            return null;
        }
        return row.getExpectedCheckIn().toLocalDate().plusDays(1).atStartOfDay();
    }

    private boolean isFinalCheckoutPaymentStep(PendingDepositRowDto row) {
        if (row == null || !"CheckingOut".equalsIgnoreCase(nz(row.getStatusReservationDetail()))) {
            return false;
        }
        String reservationId = nz(row.getReservationId());
        if (reservationId.isBlank()) {
            return false;
        }
        return owner.loadedRowsForSection().stream()
                .filter(r -> reservationId.equalsIgnoreCase(nz(r.getReservationId())))
                .filter(r -> !"Cancelled".equalsIgnoreCase(nz(r.getStatusReservationDetail())))
                .allMatch(r -> nz(r.getReservationDetailId()).equalsIgnoreCase(nz(row.getReservationDetailId()))
                        || "CheckedOut".equalsIgnoreCase(nz(r.getStatusReservationDetail()))
                        || "NoShow".equalsIgnoreCase(nz(r.getStatusReservationDetail())));
    }

    private String nz(String value) {
        return value == null || value.isBlank() ? "" : value.trim();
    }
}

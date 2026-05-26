package com.levitim.controller.booking;

import com.levitim.dto.booking.BookingStayEstimate;
import com.levitim.dto.booking.PendingDepositRowDto;
import com.levitim.dto.booking.RoomTypeSummaryDto;
import com.levitim.services.ServiceException;
import com.levitim.utils.BookingIds;
import com.levitim.utils.ModalUtils;
import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.scene.Cursor;
import javafx.scene.Node;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

final class RoomChangeSectionController {

    private final BookingController owner;
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private final NumberFormat vndFormat = NumberFormat.getNumberInstance(Locale.forLanguageTag("vi-VN"));
    private final List<RoomChangeCandidate> roomChangeCandidates = new ArrayList<>();
    private TextField stayChangeSearch;
    private ComboBox<String> stayChangeRoomType;
    private ComboBox<String> stayChangeBookingType;
    private VBox stayChangeRows;
    private javafx.scene.layout.StackPane overlay;
    private Label subtitleLabel;
    private Label contextLabel;
    private ComboBox<String> modalRoomType;
    private ComboBox<String> modalNewRoom;
    private FlowPane modalRooms;
    private Label selectedHintLabel;
    private Label oldPriceLabel;
    private Label newPriceLabel;
    private Label deltaLabel;
    private GridPane depositPreviewBox;
    private Label oldDepositLabel;
    private Label newDepositLabel;
    private Label depositDeltaLabel;
    private Label payableHintLabel;
    private Label effectiveFromLabel;
    private Label validationLabel;
    private TextArea remarksField;
    private PendingDepositRowDto pendingRoomChangeRow;
    private String pendingRoomChangeTargetRoomId;
    private BigDecimal pendingRoomChangeTargetPrice = BigDecimal.ZERO;
    private BigDecimal pendingRoomChangeAmountToPay = BigDecimal.ZERO;
    private String pendingRoomChangeReceiptId;
    private LocalDateTime pendingRoomChangeEffectiveFrom;

    private record RoomChangeCandidate(String roomId,
                                       String roomTypeId,
                                       String roomTypeName,
                                       String roomDisplay,
                                       BigDecimal nightlyPrice,
                                       BigDecimal depositAmount) {
    }

    RoomChangeSectionController(BookingController owner) {
        this.owner = owner;
        vndFormat.setMaximumFractionDigits(0);
        vndFormat.setMinimumFractionDigits(0);
    }

    void attachStayChange(TextField stayChangeSearch,
                          ComboBox<String> stayChangeRoomType,
                          ComboBox<String> stayChangeBookingType,
                          VBox stayChangeRows) {
        this.stayChangeSearch = stayChangeSearch;
        this.stayChangeRoomType = stayChangeRoomType;
        this.stayChangeBookingType = stayChangeBookingType;
        this.stayChangeRows = stayChangeRows;
    }

    void attachRoomChangeModal(javafx.scene.layout.StackPane overlay,
                               Label subtitleLabel,
                               Label contextLabel,
                               ComboBox<String> modalRoomType,
                               ComboBox<String> modalNewRoom,
                               FlowPane modalRooms,
                               Label selectedHintLabel,
                               Label oldPriceLabel,
                               Label newPriceLabel,
                               Label deltaLabel,
                               GridPane depositPreviewBox,
                               Label oldDepositLabel,
                               Label newDepositLabel,
                               Label depositDeltaLabel,
                               Label payableHintLabel,
                               Label effectiveFromLabel,
                               Label validationLabel,
                               TextArea remarksField) {
        this.overlay = overlay;
        this.subtitleLabel = subtitleLabel;
        this.contextLabel = contextLabel;
        this.modalRoomType = modalRoomType;
        this.modalNewRoom = modalNewRoom;
        this.modalRooms = modalRooms;
        this.selectedHintLabel = selectedHintLabel;
        this.oldPriceLabel = oldPriceLabel;
        this.newPriceLabel = newPriceLabel;
        this.deltaLabel = deltaLabel;
        this.depositPreviewBox = depositPreviewBox;
        this.oldDepositLabel = oldDepositLabel;
        this.newDepositLabel = newDepositLabel;
        this.depositDeltaLabel = depositDeltaLabel;
        this.payableHintLabel = payableHintLabel;
        this.effectiveFromLabel = effectiveFromLabel;
        this.validationLabel = validationLabel;
        this.remarksField = remarksField;
    }

    void populateStayChangeFilterCombos() {
        populateRoomTypeCombo(stayChangeRoomType);
        populateBookingTypeCombo(stayChangeBookingType);
        addStayFilterListener(stayChangeSearch, stayChangeRoomType, stayChangeBookingType, () -> rebuildStayChangeRows(owner.loadedRowsForSection()));
    }

    void applyFilter(ActionEvent event) {
        owner.rebuildStayChangeFromSection();
    }

    void rebuildStayChangeRows(List<PendingDepositRowDto> source) {
        if (stayChangeRows == null) {
            return;
        }
        stayChangeRows.getChildren().clear();
        source.stream()
                .filter(owner::isCheckedInRowFromSection)
                .filter(this::matchesStayFilters)
                .sorted(Comparator.comparing(PendingDepositRowDto::getExpectedCheckOut, Comparator.nullsLast(Comparator.naturalOrder())))
                .forEach(r -> stayChangeRows.getChildren().add(owner.createStayActionRowFromSection(
                        r,
                        "Đổi phòng",
                        this::open)));
        if (stayChangeRows.getChildren().isEmpty()) {
            stayChangeRows.getChildren().add(owner.emptyStateFromSection("Không có chi tiết đang lưu trú phù hợp để đổi phòng."));
        }
    }

    void open(PendingDepositRowDto row) {
        if (row == null) {
            return;
        }
        if (owner.currentStaffIdFromSection() == null) {
            ModalUtils.showError("Thiếu phiên", "Không xác định được nhân viên đăng nhập.");
            return;
        }
        if (owner.isShortHourlyWalkinFromSection(row)) {
            ModalUtils.showError("Đổi phòng", "Khách vãng lai thuê theo giờ dưới 6 tiếng không được đổi phòng.");
            return;
        }
        if ("Pending".equalsIgnoreCase(nz(row.getStatusReservationDetail()))
                && row.getExpectedCheckIn() != null
                && !LocalDateTime.now().isBefore(row.getExpectedCheckIn())) {
            ModalUtils.showError("Đổi phòng", "Đã tới thời gian nhận phòng, không thể đổi phòng trước khi nhận phòng.");
            return;
        }
        pendingRoomChangeRow = row;
        if (contextLabel != null) {
            String currentRoomType = owner.findRoomTypeIdFromSection(row.getRoomId())
                    .flatMap(typeId -> {
                        try {
                            return owner.roomTypeSummariesForSection().stream()
                                    .filter(t -> typeId.equals(t.getRoomTypeId()))
                                    .map(RoomTypeSummaryDto::getTypeName)
                                    .findFirst();
                        } catch (ServiceException ex) {
                            return Optional.<String>empty();
                        }
                    })
                    .orElse("—");
            contextLabel.setText("""
                    Mã phiếu đặt: %s
                    Mã chi tiết: %s
                    Phòng hiện tại: %s
                    Loại phòng hiện tại: %s
                    Giá hiện tại: %sđ
                    """.formatted(
                    nz(row.getReservationId()),
                    nz(row.getReservationDetailId()),
                    owner.displayRoomNameFromSection(row.getRoomId()),
                    currentRoomType,
                    vndFormat.format(row.getActualRentalPrice() != null ? row.getActualRentalPrice() : BigDecimal.ZERO)
            ).trim());
        }
        if (subtitleLabel != null) {
            subtitleLabel.setText("Chỉ đổi sang phòng trống, đơn giá cao hơn hoặc bằng hiện tại.");
        }
        boolean inStay = "CheckedIn".equalsIgnoreCase(nz(row.getStatusReservationDetail()));
        if (depositPreviewBox != null) {
            depositPreviewBox.setVisible(!inStay);
            depositPreviewBox.setManaged(!inStay);
        }
        if (remarksField != null) {
            remarksField.clear();
        }
        pendingRoomChangeEffectiveFrom = LocalDateTime.now();
        if (effectiveFromLabel != null) {
            effectiveFromLabel.setText("Thời điểm đổi phòng: " + pendingRoomChangeEffectiveFrom.format(DATE_TIME));
        }
        pendingRoomChangeTargetRoomId = null;
        pendingRoomChangeTargetPrice = BigDecimal.ZERO;
        pendingRoomChangeAmountToPay = BigDecimal.ZERO;
        pendingRoomChangeReceiptId = null;
        hideValidation();
        refreshRoomChangeCandidates(row);
        updateRoomChangePricePreview();
        if (overlay != null) {
            overlay.setManaged(true);
            overlay.setVisible(true);
            overlay.toFront();
        }
    }

    void close() {
        pendingRoomChangeRow = null;
        pendingRoomChangeTargetRoomId = null;
        pendingRoomChangeTargetPrice = BigDecimal.ZERO;
        pendingRoomChangeAmountToPay = BigDecimal.ZERO;
        pendingRoomChangeReceiptId = null;
        pendingRoomChangeEffectiveFrom = null;
        roomChangeCandidates.clear();
        if (modalRooms != null) {
            modalRooms.getChildren().clear();
        }
        if (selectedHintLabel != null) {
            selectedHintLabel.setText("Chưa chọn phòng mới");
        }
        hideValidation();
        if (overlay != null) {
            overlay.setVisible(false);
            overlay.setManaged(false);
        }
    }

    void hideOverlayOnly() {
        if (overlay != null) {
            overlay.setVisible(false);
            overlay.setManaged(false);
        }
    }

    void confirm() {
        if (pendingRoomChangeRow == null) {
            return;
        }
        String staffId = owner.currentStaffIdFromSection();
        if (staffId == null) {
            ModalUtils.showError("Thiếu phiên", "Không xác định được nhân viên đăng nhập.");
            return;
        }
        if (pendingRoomChangeTargetRoomId == null || pendingRoomChangeTargetRoomId.isBlank()) {
            showValidation("Vui lòng chọn phòng mới hợp lệ.");
            return;
        }
        String remarks = remarksField != null ? remarksField.getText() : null;
        hideValidation();
        String statusRd = nz(pendingRoomChangeRow.getStatusReservationDetail());
        boolean isPendingBeforeCheckin = "Pending".equalsIgnoreCase(statusRd);
        if (!isPendingBeforeCheckin || pendingRoomChangeAmountToPay.compareTo(BigDecimal.ZERO) <= 0) {
            try {
                owner.changeRoomForDetailFromSection(
                        pendingRoomChangeRow.getReservationDetailId(),
                        pendingRoomChangeTargetRoomId,
                        staffId,
                        remarks,
                        effectiveFromOrNow());
                if (isPendingBeforeCheckin) {
                    ModalUtils.showInfo("Thành công", "Đã đổi phòng (không phát sinh chênh lệch giá).");
                } else {
                    ModalUtils.showInfo("Thành công", "Đã đổi phòng và cập nhật giá thuê theo phòng mới.");
                }
                close();
                owner.reloadDataFromSection();
            } catch (ServiceException ex) {
                ModalUtils.showError("Đổi phòng", ex.getMessage());
            }
            return;
        }
        pendingRoomChangeReceiptId = BookingIds.prefixed("RCP");
        owner.prepareRoomChangeDepositPaymentFromSection(
                pendingRoomChangeRow,
                pendingRoomChangeTargetRoomId,
                pendingRoomChangeTargetPrice,
                pendingRoomChangeAmountToPay,
                selectedRoomChangeDepositAmount(),
                pendingRoomChangeReceiptId);
        hideOverlayOnly();
        owner.showDepositReceiptOverlayFromSection();
    }

    boolean isPaymentFlow() {
        return pendingRoomChangeRow != null
                && "Pending".equalsIgnoreCase(nz(pendingRoomChangeRow.getStatusReservationDetail()))
                && pendingRoomChangeTargetRoomId != null
                && pendingRoomChangeAmountToPay != null
                && pendingRoomChangeAmountToPay.compareTo(BigDecimal.ZERO) > 0;
    }

    String paymentRemarks() {
        String oldRoom = nz(pendingRoomChangeRow != null ? pendingRoomChangeRow.getRoomId() : "");
        String newRoom = nz(pendingRoomChangeTargetRoomId);
        BigDecimal oldPrice = pendingRoomChangeRow != null && pendingRoomChangeRow.getActualRentalPrice() != null
                ? pendingRoomChangeRow.getActualRentalPrice() : BigDecimal.ZERO;
        BigDecimal newPrice = pendingRoomChangeTargetPrice != null ? pendingRoomChangeTargetPrice : BigDecimal.ZERO;
        BigDecimal oldDeposit = pendingRoomChangeRow != null && pendingRoomChangeRow.getTotalDepositCollected() != null
                ? pendingRoomChangeRow.getTotalDepositCollected()
                : BigDecimal.ZERO;
        BigDecimal newDeposit = selectedRoomChangeDepositAmount();
        return "Thu bổ sung cọc đổi phòng " + oldRoom + " -> " + newRoom
                + " | giá cũ: " + vndFormat.format(oldPrice)
                + " | giá mới: " + vndFormat.format(newPrice)
                + " | cọc cũ: " + vndFormat.format(oldDeposit)
                + " | cọc mới: " + vndFormat.format(newDeposit)
                + " | cần thu: " + vndFormat.format(pendingRoomChangeAmountToPay) + "đ";
    }

    PendingDepositRowDto pendingPaymentRow() {
        return pendingRoomChangeRow;
    }

    String pendingTargetRoomId() {
        return pendingRoomChangeTargetRoomId;
    }

    String remarks() {
        return remarksField != null ? remarksField.getText() : null;
    }

    LocalDateTime effectiveFromOrNow() {
        if (pendingRoomChangeEffectiveFrom == null) {
            pendingRoomChangeEffectiveFrom = LocalDateTime.now();
        }
        return pendingRoomChangeEffectiveFrom;
    }

    void clearPaymentState() {
        pendingRoomChangeRow = null;
        pendingRoomChangeTargetRoomId = null;
        pendingRoomChangeTargetPrice = BigDecimal.ZERO;
        pendingRoomChangeAmountToPay = BigDecimal.ZERO;
        pendingRoomChangeReceiptId = null;
        pendingRoomChangeEffectiveFrom = null;
        roomChangeCandidates.clear();
    }

    private void refreshRoomChangeCandidates(PendingDepositRowDto row) {
        roomChangeCandidates.clear();
        if (modalRoomType == null || row == null) {
            return;
        }
        BigDecimal oldPrice = row.getActualRentalPrice() != null ? row.getActualRentalPrice() : BigDecimal.ZERO;
        String currentRoomTypeId = owner.findRoomTypeIdFromSection(row.getRoomId()).orElse(null);
        List<String> roomIds = owner.activeRoomIdsOrderedFromSection();
        Map<String, String> statuses = owner.roomStatusesForIdsFromSection(roomIds);
        Map<String, String> typeNameById = new HashMap<>();
        try {
            for (RoomTypeSummaryDto dto : owner.roomTypeSummariesForSection()) {
                typeNameById.put(dto.getRoomTypeId(), dto.getTypeName());
            }
        } catch (ServiceException ignored) {
            // Keep the original fallback behavior by showing ids when names cannot be loaded.
        }
        for (String roomId : roomIds) {
            if (roomId == null || roomId.isBlank() || roomId.equalsIgnoreCase(row.getRoomId())) {
                continue;
            }
            if (!"Vacant".equalsIgnoreCase(statuses.getOrDefault(roomId, ""))) {
                continue;
            }
            String roomTypeId = owner.findRoomTypeIdFromSection(roomId).orElse(null);
            if (roomTypeId == null || roomTypeId.isBlank()) {
                continue;
            }
            BookingStayEstimate est = owner.estimateStayForRoomsFromSection(
                    List.of(roomId),
                    row.getExpectedCheckIn(),
                    row.getExpectedCheckOut(),
                    false,
                    true,
                    1
            );
            BigDecimal newPrice = !est.lines().isEmpty() && est.lines().get(0).unitPrice() != null
                    ? est.lines().get(0).unitPrice()
                    : BigDecimal.ZERO;
            BigDecimal newDeposit = est.depositRecommended() != null ? est.depositRecommended() : BigDecimal.ZERO;
            if (newPrice.compareTo(oldPrice) < 0) {
                continue;
            }
            String roomDisplay = owner.resolveRoomDisplayNameFromSection(roomId);
            String typeDisplay = typeNameById.getOrDefault(roomTypeId, roomTypeId);
            String display = roomId + " - " + roomDisplay + " - " + typeDisplay + " - " + vndFormat.format(newPrice) + "đ";
            roomChangeCandidates.add(new RoomChangeCandidate(roomId, roomTypeId, typeDisplay, display, newPrice, newDeposit));
        }
        List<String> eligibleTypes = roomChangeCandidates.stream()
                .map(RoomChangeCandidate::roomTypeName)
                .distinct()
                .toList();
        modalRoomType.getItems().setAll(eligibleTypes);
        String currentTypeName = currentRoomTypeId != null ? typeNameById.get(currentRoomTypeId) : null;
        if (currentTypeName != null && eligibleTypes.contains(currentTypeName)) {
            modalRoomType.getSelectionModel().select(currentTypeName);
        } else if (!eligibleTypes.isEmpty()) {
            modalRoomType.getSelectionModel().selectFirst();
        } else {
            modalRoomType.getSelectionModel().clearSelection();
        }
        modalRoomType.setOnAction(e -> applyRoomChangeRoomFilter());
        if (modalNewRoom != null) {
            modalNewRoom.setOnAction(e -> updateRoomChangePricePreview());
        }
        applyRoomChangeRoomFilter();
    }

    private void applyRoomChangeRoomFilter() {
        if (modalRoomType == null) {
            return;
        }
        String selectedType = modalRoomType.getSelectionModel().getSelectedItem();
        List<RoomChangeCandidate> filtered = roomChangeCandidates.stream()
                .filter(c -> selectedType == null
                        || selectedType.equals(c.roomTypeName())
                        || selectedType.equals(c.roomTypeId()))
                .toList();
        if (modalNewRoom != null) {
            modalNewRoom.getItems().setAll(filtered.stream().map(RoomChangeCandidate::roomDisplay).toList());
            modalNewRoom.getSelectionModel().clearSelection();
        }
        renderRoomChangeCandidates(filtered);
        pendingRoomChangeTargetRoomId = null;
        pendingRoomChangeTargetPrice = BigDecimal.ZERO;
        pendingRoomChangeAmountToPay = BigDecimal.ZERO;
        updateRoomChangePricePreview();
    }

    private void renderRoomChangeCandidates(List<RoomChangeCandidate> candidates) {
        if (modalRooms == null) {
            return;
        }
        modalRooms.getChildren().clear();
        if (candidates == null || candidates.isEmpty()) {
            Label empty = new Label("Không có phòng trống phù hợp với bộ lọc.");
            empty.getStyleClass().add("selected-room-hint");
            modalRooms.getChildren().add(empty);
            if (selectedHintLabel != null) {
                selectedHintLabel.setText("Không có phòng phù hợp");
            }
            return;
        }
        if (selectedHintLabel != null) {
            selectedHintLabel.setText("Chưa chọn phòng mới");
        }
        for (RoomChangeCandidate candidate : candidates) {
            modalRooms.getChildren().add(buildRoomChangeCandidateCard(candidate));
        }
    }

    private Node buildRoomChangeCandidateCard(RoomChangeCandidate candidate) {
        VBox card = new VBox(5);
        card.getStyleClass().add("selected-room-chip");
        card.setMinWidth(170);
        card.setPrefWidth(190);
        card.setCursor(Cursor.HAND);
        Label room = new Label(owner.displayRoomNameFromSection(candidate.roomId()));
        room.getStyleClass().add("selected-room-name");
        Label type = new Label(candidate.roomTypeName());
        type.getStyleClass().add("selected-room-type");
        Label price = new Label(vndFormat.format(candidate.nightlyPrice()) + "đ");
        price.getStyleClass().add("selected-room-hint");
        Label deposit = new Label("Cọc dự kiến: " + vndFormat.format(candidate.depositAmount()) + "đ");
        deposit.getStyleClass().add("selected-room-type");
        card.getChildren().addAll(room, type, price, deposit);
        card.setOnMouseClicked(e -> selectRoomChangeCandidate(candidate));
        if (candidate.roomId().equalsIgnoreCase(nz(pendingRoomChangeTargetRoomId))) {
            card.setStyle("-fx-border-color: #5b74ff; -fx-border-width: 2px;");
        }
        return card;
    }

    private void selectRoomChangeCandidate(RoomChangeCandidate candidate) {
        if (candidate == null) {
            return;
        }
        pendingRoomChangeTargetRoomId = candidate.roomId();
        pendingRoomChangeTargetPrice = candidate.nightlyPrice();
        if (modalNewRoom != null) {
            modalNewRoom.getSelectionModel().select(candidate.roomDisplay());
        }
        if (selectedHintLabel != null) {
            selectedHintLabel.setText("Đã chọn " + owner.displayRoomNameFromSection(candidate.roomId()));
        }
        updateRoomChangePricePreview();
        String selectedType = modalRoomType != null ? modalRoomType.getSelectionModel().getSelectedItem() : null;
        List<RoomChangeCandidate> filtered = roomChangeCandidates.stream()
                .filter(c -> selectedType == null
                        || selectedType.equals(c.roomTypeName())
                        || selectedType.equals(c.roomTypeId()))
                .toList();
        renderRoomChangeCandidates(filtered);
        if (selectedHintLabel != null) {
            selectedHintLabel.setText("Đã chọn " + owner.displayRoomNameFromSection(candidate.roomId()));
        }
    }

    private void updateRoomChangePricePreview() {
        BigDecimal oldPrice = pendingRoomChangeRow != null && pendingRoomChangeRow.getActualRentalPrice() != null
                ? pendingRoomChangeRow.getActualRentalPrice() : BigDecimal.ZERO;
        String selectedRoomId = pendingRoomChangeTargetRoomId;
        BigDecimal selectedPrice = pendingRoomChangeTargetPrice != null ? pendingRoomChangeTargetPrice : BigDecimal.ZERO;
        pendingRoomChangeTargetRoomId = selectedRoomId;
        pendingRoomChangeTargetPrice = selectedPrice;
        pendingRoomChangeAmountToPay = BigDecimal.ZERO;
        if (pendingRoomChangeTargetRoomId != null) {
            pendingRoomChangeAmountToPay = pendingRoomChangeTargetPrice.subtract(oldPrice);
            if (pendingRoomChangeAmountToPay.compareTo(BigDecimal.ZERO) < 0) {
                pendingRoomChangeAmountToPay = BigDecimal.ZERO;
            }
        }
        if (pendingRoomChangeTargetRoomId == null && modalNewRoom != null) {
            String display = modalNewRoom.getSelectionModel().getSelectedItem();
            if (display != null) {
                for (RoomChangeCandidate c : roomChangeCandidates) {
                    if (display.equals(c.roomDisplay())) {
                        pendingRoomChangeTargetRoomId = c.roomId();
                        pendingRoomChangeTargetPrice = c.nightlyPrice();
                        pendingRoomChangeAmountToPay = pendingRoomChangeTargetPrice.subtract(oldPrice);
                        if (pendingRoomChangeAmountToPay.compareTo(BigDecimal.ZERO) < 0) {
                            pendingRoomChangeAmountToPay = BigDecimal.ZERO;
                        }
                        break;
                    }
                }
            }
        }
        setMoney(oldPriceLabel, oldPrice);
        setMoney(newPriceLabel, pendingRoomChangeTargetPrice);
        setMoney(deltaLabel, pendingRoomChangeAmountToPay);
        BigDecimal oldDeposit = pendingRoomChangeRow != null && pendingRoomChangeRow.getTotalDepositCollected() != null
                ? pendingRoomChangeRow.getTotalDepositCollected()
                : BigDecimal.ZERO;
        BigDecimal newDeposit = selectedRoomChangeDepositAmount();
        if (payableHintLabel != null) {
            String statusRd = pendingRoomChangeRow != null ? nz(pendingRoomChangeRow.getStatusReservationDetail()) : "";
            boolean isPendingBeforeCheckin = "Pending".equalsIgnoreCase(statusRd);
            if (isPendingBeforeCheckin && pendingRoomChangeTargetRoomId != null) {
                pendingRoomChangeAmountToPay = newDeposit.subtract(oldDeposit);
                if (pendingRoomChangeAmountToPay.compareTo(BigDecimal.ZERO) < 0) {
                    pendingRoomChangeAmountToPay = BigDecimal.ZERO;
                }
                setMoney(deltaLabel, pendingRoomChangeAmountToPay);
            }
            if (!isPendingBeforeCheckin && pendingRoomChangeAmountToPay.compareTo(BigDecimal.ZERO) > 0) {
                payableHintLabel.setText("Khách đã nhận phòng: hệ thống lưu phiếu đổi phòng, cập nhật phòng mới và ghi nhận chênh lệch giá để hóa đơn sau này xử lý.");
            } else if (pendingRoomChangeAmountToPay.compareTo(BigDecimal.ZERO) > 0) {
                payableHintLabel.setText("Trước khi nhận phòng: thu thêm phần cọc chênh lệch "
                        + vndFormat.format(pendingRoomChangeAmountToPay)
                        + "đ (cọc cũ " + vndFormat.format(oldDeposit)
                        + "đ, cọc mới " + vndFormat.format(newDeposit) + "đ).");
            } else {
                payableHintLabel.setText("Giá mới bằng giá cũ, xác nhận là hệ thống cập nhật đổi phòng ngay.");
            }
        }
        setMoney(oldDepositLabel, oldDeposit);
        setMoney(newDepositLabel, newDeposit);
        setMoney(depositDeltaLabel, pendingRoomChangeAmountToPay);
    }

    private BigDecimal selectedRoomChangeDepositAmount() {
        if (pendingRoomChangeTargetRoomId == null) {
            return BigDecimal.ZERO;
        }
        return roomChangeCandidates.stream()
                .filter(c -> pendingRoomChangeTargetRoomId.equalsIgnoreCase(c.roomId()))
                .map(RoomChangeCandidate::depositAmount)
                .findFirst()
                .orElse(BigDecimal.ZERO);
    }

    private void setMoney(Label label, BigDecimal value) {
        if (label != null) {
            label.setText(vndFormat.format(value != null ? value : BigDecimal.ZERO) + "đ");
        }
    }

    private void populateRoomTypeCombo(ComboBox<String> combo) {
        if (combo == null) {
            return;
        }
        try {
            List<RoomTypeSummaryDto> roomTypes = owner.roomTypeSummariesForSection();
            List<String> labels = new ArrayList<>();
            labels.add("Tất cả loại");
            for (RoomTypeSummaryDto dto : roomTypes) {
                labels.add(dto.getTypeName());
            }
            combo.getItems().setAll(labels);
            combo.getSelectionModel().selectFirst();
        } catch (ServiceException ex) {
            combo.getItems().setAll("Tất cả loại");
            combo.getSelectionModel().selectFirst();
        }
    }

    private void populateBookingTypeCombo(ComboBox<String> combo) {
        if (combo != null) {
            combo.getItems().setAll("Tất cả", "Đặt trước", "Vãng lai");
            combo.getSelectionModel().selectFirst();
        }
    }

    private void addStayFilterListener(TextField text, ComboBox<String> roomType, ComboBox<String> bookingType, Runnable refresh) {
        if (text != null) {
            text.textProperty().addListener((o, a, b) -> Platform.runLater(refresh));
        }
        if (roomType != null) {
            roomType.getSelectionModel().selectedIndexProperty().addListener((o, a, b) -> Platform.runLater(refresh));
        }
        if (bookingType != null) {
            bookingType.getSelectionModel().selectedIndexProperty().addListener((o, a, b) -> Platform.runLater(refresh));
        }
    }

    private boolean matchesStayFilters(PendingDepositRowDto row) {
        Optional<String> rt = selectedRoomTypeId(stayChangeRoomType);
        if (rt.isPresent() && !rt.get().equals(owner.roomTypeIdForRoomFromSection(row.getRoomId()))) {
            return false;
        }
        if (stayChangeBookingType != null) {
            int idx = stayChangeBookingType.getSelectionModel().getSelectedIndex();
            if (idx == 1 && !owner.isPreBookedRowFromSection(row)) {
                return false;
            }
            if (idx == 2 && !owner.isWalkInRowFromSection(row)) {
                return false;
            }
        }
        String q = stayChangeSearch != null && stayChangeSearch.getText() != null ? stayChangeSearch.getText().trim().toLowerCase(Locale.ROOT) : "";
        if (q.isBlank()) {
            return true;
        }
        String qDigits = owner.digitsOnlyFromSection(q);
        String haystack = (nz(row.getReservationId()) + " "
                + nz(row.getReservationDetailId()) + " "
                + owner.displayRoomNameForRowFromSection(row) + " "
                + nz(row.getRoomId()) + " "
                + nz(row.getRepresentativeGuestName())).toLowerCase(Locale.ROOT);
        return haystack.contains(q)
                || (!qDigits.isBlank() && owner.digitsOnlyFromSection(row.getRepresentativeGuestPhone()).contains(qDigits));
    }

    private Optional<String> selectedRoomTypeId(ComboBox<String> combo) {
        if (combo == null || combo.getSelectionModel().getSelectedIndex() <= 0) {
            return Optional.empty();
        }
        int idx = combo.getSelectionModel().getSelectedIndex() - 1;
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

    private void showValidation(String msg) {
        if (validationLabel == null) {
            return;
        }
        validationLabel.setText(nz(msg));
        validationLabel.setVisible(true);
        validationLabel.setManaged(true);
    }

    private void hideValidation() {
        if (validationLabel == null) {
            return;
        }
        validationLabel.setVisible(false);
        validationLabel.setManaged(false);
    }

    private String nz(String value) {
        return value == null || value.isBlank() ? "" : value.trim();
    }
}

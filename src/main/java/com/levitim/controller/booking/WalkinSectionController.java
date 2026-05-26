package com.levitim.controller.booking;

import com.levitim.dto.booking.PendingDepositRowDto;
import com.levitim.services.ServiceException;
import com.levitim.utils.ModalUtils;
import javafx.event.ActionEvent;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.Label;
import javafx.scene.control.MenuItem;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.VBox;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;

final class WalkinSectionController {

    private enum WalkinCardMode {
        EMPTY,
        IN_STAY,
        INSPECTION,
        WALKIN_PAYMENT,
        DIRTY,
        CLEANING,
        MAINTENANCE,
        NO_SHOW
    }

    private record WalkinBoxContext(
            String roomId,
            String roomStatus,
            WalkinCardMode mode,
            PendingDepositRowDto walkInRow) {
    }

    private static final DateTimeFormatter WALKIN_DTF = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private static final List<String> WALKIN_STATE_STYLE_CLASSES = List.of(
            "walkin-state--pending",
            "walkin-state--inhouse",
            "walkin-state--checkingout",
            "walkin-state--checkedout",
            "walkin-state--noshow",
            "walkin-state--vacant",
            "walkin-state--dirty",
            "walkin-state--cleaning",
            "walkin-state--maintenance"
    );

    private final BookingController owner;
    private FlowPane fpWalkinBoxes;
    private Label lblWalkinSelection;
    private FlowPane fpWalkinActions;
    private ComboBox<String> cbWalkinRoomType;
    private javafx.scene.control.TextField txtWalkinRoomSearch;
    private VBox selectedWalkinBox;
    private ContextMenu walkinActionsPopup;

    WalkinSectionController(BookingController owner) {
        this.owner = owner;
    }

    void attachWalkinRooms(FlowPane fpWalkinBoxes,
                           Label lblWalkinSelection,
                           FlowPane fpWalkinActions,
                           javafx.scene.control.TextField txtWalkinRoomSearch,
                           ComboBox<String> cbWalkinRoomType) {
        this.fpWalkinBoxes = fpWalkinBoxes;
        this.lblWalkinSelection = lblWalkinSelection;
        this.fpWalkinActions = fpWalkinActions;
        this.txtWalkinRoomSearch = txtWalkinRoomSearch;
        this.cbWalkinRoomType = cbWalkinRoomType;
    }

    void applyRoomFilter(ActionEvent event) {
        owner.rebuildWalkinRoomsFromSection();
    }

    void performWalkInBook(String roomId) {
        owner.setOpenNextBookingModalAsWalkInOnlyFromSection(true);
        owner.setSingleWalkinRoomIdFromSection(roomId != null && !roomId.isBlank() ? roomId.trim() : null);
        owner.showNewBookingModal(null);
        owner.updateModalTabDependentUiFromSection();
        owner.handleSearchAvailableRooms(null);
    }

    void startRoomCleaning(String roomId) {
        try {
            owner.startRoomCleaningFromSection(roomId);
            ModalUtils.showInfo("Dọn dẹp", "Đã chuyển phòng sang trạng thái đang dọn (Cleaning).");
            owner.reloadDataFromSection();
        } catch (ServiceException ex) {
            ModalUtils.showError("Dọn dẹp", ex.getMessage());
        }
    }

    void markRoomVacantReady(String roomId) {
        try {
            owner.markRoomVacantReadyFromSection(roomId);
            ModalUtils.showInfo("Phòng sẵn sàng", "Đã chuyển phòng về trống (Vacant).");
            owner.reloadDataFromSection();
        } catch (ServiceException ex) {
            ModalUtils.showError("Cập nhật phòng", ex.getMessage());
        }
    }

    void rebuildWalkinBoxes(List<PendingDepositRowDto> visibleRows) {
        if (fpWalkinBoxes == null) {
            return;
        }
        // Avoid auto-closing user interactions when layout is rebuilding.
        fpWalkinBoxes.getChildren().clear();

        Map<String, String> roomStatuses = new HashMap<>(owner.roomStatusByIdCacheFromSection());

        List<String> sortedRooms = owner.reservationRoomIdsFromSection().stream()
                .filter(roomId -> roomId != null && !roomId.isBlank())
                .sorted(owner::compareRoomIdAscFromSection)
                .toList();
        LocalDate today = LocalDate.now();
        boolean beforeNoonToday = LocalTime.now().isBefore(LocalTime.NOON);
        LocalDateTime defaultWalkinStart = today.atStartOfDay();
        LocalDateTime defaultWalkinEnd = today.atTime(14, 0);
        String walkinQuery = txtWalkinRoomSearch != null && txtWalkinRoomSearch.getText() != null
                ? txtWalkinRoomSearch.getText().trim().toLowerCase(Locale.ROOT) : "";
        Optional<String> walkinType = owner.selectedRoomTypeIdFromComboFromSection(cbWalkinRoomType);

        for (String roomId : sortedRooms) {
            String st = roomStatuses.getOrDefault(roomId, "Vacant");
            WalkinCardMode roomMode = walkinModeForStandaloneRoomStatus(st);
            boolean hasPendingPrebookToday = owner.hasPendingPrebookForRoomOnDateFromSection(roomId, today);
            boolean canOfferForWalkin = ("Vacant".equalsIgnoreCase(st) && (!hasPendingPrebookToday || beforeNoonToday))
                    || ("Reserved".equalsIgnoreCase(st) && hasPendingPrebookToday && beforeNoonToday);
            boolean canShowRoomState = roomMode == WalkinCardMode.DIRTY
                    || roomMode == WalkinCardMode.CLEANING
                    || roomMode == WalkinCardMode.MAINTENANCE;
            if (!canOfferForWalkin && !canShowRoomState) {
                continue;
            }
            if (!walkinQuery.isBlank()) {
                String roomName = owner.displayRoomNameFromSection(roomId).toLowerCase(Locale.ROOT);
                if (!roomId.toLowerCase(Locale.ROOT).contains(walkinQuery) && !roomName.contains(walkinQuery)) {
                    continue;
                }
            }
            if (walkinType.isPresent() && !walkinType.get().equals(owner.roomTypeIdForRoomFromSection(roomId))) {
                continue;
            }
            if (canOfferForWalkin && owner.roomConflictsWithReservationFromSection(roomId, defaultWalkinStart, defaultWalkinEnd)) {
                continue;
            }
            addWalkinRoomCard(new WalkinBoxContext(roomId, st, canOfferForWalkin ? WalkinCardMode.EMPTY : roomMode, null));
        }

        if (fpWalkinBoxes.getChildren().isEmpty()) {
            Label empty = new Label("Hôm nay chưa có phòng trống phù hợp cho khách vãng lai.");
            empty.setStyle("-fx-text-fill: #94a3b8; -fx-font-size: 13px; -fx-padding: 8;");
            fpWalkinBoxes.getChildren().add(empty);
        }
    }

    private void addWalkinRoomCard(WalkinBoxContext ctx) {
        VBox box = new VBox(8);
        box.setPrefWidth(238);
        box.getStyleClass().add("walkin-box-card");
        applyWalkinCardVisualStyle(box, ctx);
        box.setCursor(Cursor.HAND);
        box.setUserData(ctx);

        Label title = new Label(resolveWalkinCardTitle(ctx));
        title.setStyle("-fx-font-size: 15px; -fx-font-weight: 800; -fx-text-fill: #0f172a;");

        String slip = resolveWalkinCardSlip(ctx);
        Label slipLine = new Label(slip);
        slipLine.setStyle("-fx-font-size: 12px; -fx-text-fill: #475569;");
        slipLine.setVisible(!slip.isBlank());
        slipLine.setManaged(!slip.isBlank());

        Label subLine = new Label(resolveWalkinCardSubtitle(ctx));
        subLine.setStyle(resolveWalkinCardSubtitleStyle(ctx));

        Label guestLine = new Label(resolveCardGuestLine(ctx));
        guestLine.setStyle("-fx-font-size: 12px; -fx-text-fill: #334155; -fx-font-weight: 600;");

        Label customerTypeLine = new Label(resolveCardCustomerTypeLine(ctx));
        customerTypeLine.setStyle("-fx-font-size: 11px; -fx-text-fill: #64748b;");

        Label timeLine = new Label(ctx.walkInRow() != null && ctx.walkInRow().getExpectedCheckIn() != null && ctx.walkInRow().getExpectedCheckOut() != null
                ? "Nhận: " + WALKIN_DTF.format(ctx.walkInRow().getExpectedCheckIn())
                + "  |  Trả: " + WALKIN_DTF.format(ctx.walkInRow().getExpectedCheckOut())
                : "Nhận/Trả: —");
        timeLine.setStyle("-fx-font-size: 11px; -fx-text-fill: #64748b;");

        box.getChildren().addAll(title, slipLine, subLine, guestLine, customerTypeLine, timeLine);
        if (ctx.mode() == WalkinCardMode.EMPTY
                && ("Vacant".equalsIgnoreCase(ctx.roomStatus()) || "Reserved".equalsIgnoreCase(ctx.roomStatus()))) {
            Button checkIn = owner.actionButtonFromSection("Nhận phòng", () -> performWalkInBook(ctx.roomId()), "primary-btn");
            checkIn.setMaxWidth(Double.MAX_VALUE);
            box.getChildren().add(checkIn);
        }
        wireWalkinPrimaryClick(box, e -> onWalkinCardClicked(box, e));
        fpWalkinBoxes.getChildren().add(box);
    }

    private WalkinCardMode walkinModeForStandaloneRoomStatus(String status) {
        if (status == null) {
            return WalkinCardMode.EMPTY;
        }
        return switch (status.trim().toLowerCase(Locale.ROOT)) {
            case "dirty" -> WalkinCardMode.DIRTY;
            case "cleaning" -> WalkinCardMode.CLEANING;
            case "maintenance" -> WalkinCardMode.MAINTENANCE;
            default -> WalkinCardMode.EMPTY;
        };
    }

    private String resolveCardGuestLine(WalkinBoxContext ctx) {
        PendingDepositRowDto row = ctx.walkInRow();
        if (row == null) {
            return "Khách: Phòng trống";
        }
        String rep = row.getRepresentativeGuestName();
        if (rep != null && !rep.isBlank()) {
            return "Khách: " + rep.trim();
        }
        return "Khách: Chưa có thông tin";
    }

    private String resolveCardCustomerTypeLine(WalkinBoxContext ctx) {
        PendingDepositRowDto row = ctx.walkInRow();
        if (row == null) {
            return "Loại khách: Vãng lai";
        }
        if ("PreBooked".equalsIgnoreCase(nz(row.getBookingType()))) {
            return "Loại khách: Đặt trước";
        }
        if ("WalkIn".equalsIgnoreCase(nz(row.getBookingType()))) {
            return "Loại khách: Vãng lai";
        }
        return "Loại khách: —";
    }

    private String resolveWalkinCardTitle(WalkinBoxContext ctx) {
        if (ctx.mode() == WalkinCardMode.EMPTY) {
            return walkinRoomTitleVacant(ctx.roomId());
        }
        if (ctx.walkInRow() != null) {
            return walkinRoomTitle(ctx.walkInRow());
        }
        return walkinRoomTitleVacant(ctx.roomId());
    }

    private String resolveWalkinCardSlip(WalkinBoxContext ctx) {
        return switch (ctx.mode()) {
            case IN_STAY, INSPECTION -> {
                PendingDepositRowDto r = ctx.walkInRow();
                yield r != null && showWalkinDetailSlipForRow(r) ? r.getReservationDetailId() : "";
            }
            case WALKIN_PAYMENT, NO_SHOW -> ctx.walkInRow() != null ? ctx.walkInRow().getReservationDetailId() : "";
            default -> "";
        };
    }

    private String resolveWalkinCardSubtitle(WalkinBoxContext ctx) {
        return switch (ctx.mode()) {
            case EMPTY -> "Phòng trống";
            case IN_STAY, INSPECTION, NO_SHOW -> ctx.walkInRow() != null
                    ? formatWalkinCheckoutSubtitle(ctx.walkInRow())
                    : "—";
            case WALKIN_PAYMENT -> "Chờ thanh toán";
            case DIRTY -> "Cần dọn dẹp";
            case CLEANING -> "Đang dọn dẹp";
            case MAINTENANCE -> "Đang bảo trì";
        };
    }

    private String resolveWalkinCardSubtitleStyle(WalkinBoxContext ctx) {
        String base = "-fx-font-size: 12px; -fx-font-weight: 600;";
        return switch (ctx.mode()) {
            case EMPTY -> base + "-fx-text-fill: #059669;";
            case DIRTY -> base + "-fx-text-fill: #b45309;";
            case CLEANING -> base + "-fx-text-fill: #d97706;";
            case MAINTENANCE -> base + "-fx-text-fill: #dc2626;";
            default -> base + "-fx-text-fill: #1d4ed8;";
        };
    }

    private void applyWalkinCardVisualStyle(VBox box, WalkinBoxContext ctx) {
        clearWalkinStateStyleClasses(box);
        if (box == null) {
            return;
        }
        switch (ctx.mode()) {
            case IN_STAY -> {
                PendingDepositRowDto r = ctx.walkInRow();
                if (r != null) {
                    applyWalkinStateStyleForDetail(box, r.getStatusReservationDetail());
                } else {
                    box.getStyleClass().add("walkin-state--inhouse");
                }
            }
            case EMPTY -> box.getStyleClass().add("walkin-state--vacant");
            case INSPECTION -> box.getStyleClass().add("walkin-state--checkingout");
            case WALKIN_PAYMENT -> box.getStyleClass().add("walkin-state--checkedout");
            case DIRTY -> box.getStyleClass().add("walkin-state--dirty");
            case CLEANING -> box.getStyleClass().add("walkin-state--cleaning");
            case MAINTENANCE -> box.getStyleClass().add("walkin-state--maintenance");
            case NO_SHOW -> box.getStyleClass().add("walkin-state--noshow");
        }
    }

    private void onWalkinCardClicked(VBox box, MouseEvent e) {
        if (e.getButton() != MouseButton.PRIMARY) {
            return;
        }
        Object ud = box.getUserData();
        if (!(ud instanceof WalkinBoxContext ctx)) {
            return;
        }
        e.consume();
        highlightWalkinBox(box, ctx);
        dismissWalkinPopup();
        walkinActionsPopup = new ContextMenu();
        walkinActionsPopup.setAutoHide(true);
        if (!walkinActionsPopup.getStyleClass().contains("walkin-action-popup")) {
            walkinActionsPopup.getStyleClass().add("walkin-action-popup");
        }
        fillWalkinContextMenu(walkinActionsPopup, ctx);
        if (walkinActionsPopup.getItems().isEmpty()) {
            walkinActionsPopup.hide();
            return;
        }
        walkinActionsPopup.show(box, e.getScreenX(), e.getScreenY());
    }

    void dismissWalkinPopup() {
        if (walkinActionsPopup != null) {
            walkinActionsPopup.hide();
            walkinActionsPopup = null;
        }
    }

    void clearWalkinSelection() {
        dismissWalkinPopup();
        if (selectedWalkinBox != null) {
            selectedWalkinBox.getStyleClass().remove("walkin-box-selected");
            selectedWalkinBox = null;
        }
        if (fpWalkinActions != null) {
            fpWalkinActions.getChildren().clear();
        }
        if (lblWalkinSelection != null) {
            lblWalkinSelection.setText("Chọn một ô phòng để mở menu thao tác.");
        }
    }

    private void highlightWalkinBox(VBox box, WalkinBoxContext ctx) {
        if (selectedWalkinBox != null) {
            selectedWalkinBox.getStyleClass().remove("walkin-box-selected");
        }
        selectedWalkinBox = box;
        if (box != null) {
            box.getStyleClass().add("walkin-box-selected");
        }
        if (lblWalkinSelection != null) {
            lblWalkinSelection.setText(walkinSelectionSummary(ctx));
        }
        if (fpWalkinActions != null) {
            fpWalkinActions.getChildren().clear();
        }
    }

    private String walkinSelectionSummary(WalkinBoxContext ctx) {
        String name = resolveWalkinCardTitle(ctx);
        String tail = switch (ctx.mode()) {
            case EMPTY -> "Phòng trống — bấm ô để mở menu";
            case IN_STAY -> "Khách vãng lai đang lưu trú";
            case INSPECTION -> "Đang kiểm tra phòng";
            case WALKIN_PAYMENT -> "Chờ thanh toán";
            case DIRTY -> "Dirty — cần dọn";
            case CLEANING -> "Đang dọn";
            case MAINTENANCE -> "Bảo trì";
            case NO_SHOW -> "Vắng mặt (khách vãng lai)";
        };
        return name + " • " + tail;
    }

    private void fillWalkinContextMenu(ContextMenu m, WalkinBoxContext ctx) {
        m.getItems().clear();
        if (ctx.walkInRow() != null && "PreBooked".equalsIgnoreCase(nz(ctx.walkInRow().getBookingType()))) {
            owner.fillPrebookContextMenuFromSection(m, ctx.walkInRow());
            return;
        }
        switch (ctx.mode()) {
            case EMPTY -> {
                // Khách vãng lai dùng nút nhận phòng trên ô/phía trên màn hình, không mở menu nhỏ khi bấm phòng trống.
            }
            case IN_STAY -> {
                PendingDepositRowDto row = ctx.walkInRow();
                if (row != null) {
                    m.getItems().add(menu("Thêm dịch vụ", () -> owner.openServiceOrderFromSection(row)));
                    m.getItems().add(menu("Xem chi tiết", () -> owner.showBookingDetailFromSection(row)));
                    if (!owner.isShortHourlyWalkinFromSection(row)) {
                        m.getItems().add(menu("Đổi phòng", () -> owner.promptChangeRoomFromSection(row)));
                    }
                    m.getItems().add(menu("Gia hạn lưu trú", () -> owner.openStayExtensionFromSection(row)));
                    m.getItems().add(menu("Kiểm tra phòng", () -> owner.performStartInspectionFromSection(row)));
                }
            }
            case INSPECTION -> {
                PendingDepositRowDto row = ctx.walkInRow();
                if (row != null) {
                    m.getItems().add(menu("Trả phòng", () -> owner.performCompleteCheckoutFromSection(row)));
                    m.getItems().add(menu("Phụ thu", () -> owner.showDamageSurchargeDialogFromSection(row)));
                }
            }
            case WALKIN_PAYMENT -> {
                PendingDepositRowDto row = ctx.walkInRow();
                if (row != null) {
                    m.getItems().add(menu("Xem chi tiết", () -> owner.showBookingDetailFromSection(row)));
                    MenuItem pay = new MenuItem("Thanh toán");
                    boolean ready = owner.safePaymentReadyFromSection(row.getReservationId());
                    pay.setDisable(!ready);
                    pay.setOnAction(ev -> owner.performIssueInvoiceFromSection(row));
                    m.getItems().add(pay);
                }
            }
            case DIRTY -> m.getItems().add(menu("Dọn dẹp", () -> startRoomCleaning(ctx.roomId())));
            case CLEANING, MAINTENANCE -> m.getItems().add(menu("Phòng đã sẵn sàng", () -> markRoomVacantReady(ctx.roomId())));
            case NO_SHOW -> {
                PendingDepositRowDto row = ctx.walkInRow();
                if (row != null) {
                    m.getItems().add(menu("Xem chi tiết", () -> owner.showBookingDetailFromSection(row)));
                }
            }
        }
    }

    private void clearWalkinStateStyleClasses(VBox box) {
        if (box == null) {
            return;
        }
        box.getStyleClass().removeAll(WALKIN_STATE_STYLE_CLASSES);
    }

    private void applyWalkinStateStyleForDetail(VBox box, String statusRd) {
        clearWalkinStateStyleClasses(box);
        if (box == null) {
            return;
        }
        String raw = statusRd != null ? statusRd : "";
        String cls = switch (raw) {
            case "Pending" -> "walkin-state--pending";
            case "CheckedIn" -> "walkin-state--inhouse";
            case "CheckingOut" -> "walkin-state--checkingout";
            case "CheckedOut" -> "walkin-state--checkedout";
            case "NoShow" -> "walkin-state--noshow";
            default -> "walkin-state--pending";
        };
        box.getStyleClass().add(cls);
    }

    private String walkinRoomTitle(PendingDepositRowDto row) {
        if (row == null) {
            return "";
        }
        String n = row.getRoomName();
        if (n != null && !n.isBlank()) {
            return n.trim();
        }
        try {
            return owner.resolveRoomDisplayNameFromSection(row.getRoomId());
        } catch (ServiceException ex) {
            return row.getRoomId() != null ? row.getRoomId() : "";
        }
    }

    private String walkinRoomTitleVacant(String roomId) {
        try {
            return owner.resolveRoomDisplayNameFromSection(roomId);
        } catch (ServiceException ex) {
            return roomId != null ? roomId : "";
        }
    }

    private boolean showWalkinDetailSlipForRow(PendingDepositRowDto row) {
        String norm = owner.normalizeReservationDetailStatusFromSection(row.getStatusReservationDetail());
        return "ChoNhanPhong".equals(norm)
                || "DangLuuTru".equals(norm)
                || "DangKiemTraPhong".equals(norm);
    }

    private String formatWalkinCheckoutSubtitle(PendingDepositRowDto row) {
        String norm = owner.normalizeReservationDetailStatusFromSection(row.getStatusReservationDetail());
        if ("DaHuy".equals(norm)) {
            return "—";
        }
        if ("VangMat".equals(norm)) {
            if (row.getExpectedCheckOut() != null) {
                return "Vắng mặt • dự kiến trả " + WALKIN_DTF.format(row.getExpectedCheckOut());
            }
            return "Vắng mặt";
        }
        if ("DaTraPhong".equals(norm)) {
            if (row.getExpectedCheckOut() != null) {
                return "Đã trả • " + WALKIN_DTF.format(row.getExpectedCheckOut());
            }
            return "Đã trả phòng";
        }
        if (row.getExpectedCheckOut() != null) {
            return "Giờ trả (dự kiến): " + WALKIN_DTF.format(row.getExpectedCheckOut());
        }
        return "—";
    }

    private void wireWalkinPrimaryClick(VBox box, Consumer<MouseEvent> onClick) {
        box.addEventFilter(MouseEvent.MOUSE_CLICKED, e -> {
            if (e.getButton() == MouseButton.PRIMARY) {
                onClick.accept(e);
            }
        });
    }

    private MenuItem menu(String title, Runnable action) {
        MenuItem item = new MenuItem(title);
        item.setOnAction(e -> action.run());
        return item;
    }

    private String nz(String s) {
        return s == null ? "" : s.trim();
    }
}

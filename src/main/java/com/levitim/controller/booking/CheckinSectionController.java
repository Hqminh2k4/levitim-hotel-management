package com.levitim.controller.booking;

import com.levitim.controller.shell.MainShellController;
import com.levitim.dto.booking.PendingDepositRowDto;
import com.levitim.dto.booking.RoomTypeSummaryDto;
import com.levitim.entities.Guest;
import com.levitim.services.ServiceException;
import com.levitim.utils.BookingGuestPickerContext;
import com.levitim.utils.ModalUtils;
import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

final class CheckinSectionController {

    private final BookingController owner;
    private final List<Guest> guestRows = new ArrayList<>();
    private StackPane overlay;
    private Label reservationIdLabel;
    private Label reservationDetailIdLabel;
    private TextField identityField;
    private TextField guestPhoneField;
    private VBox guestRowsBox;
    private VBox reservationGuestsBox;
    private Label guestStatusLabel;
    private Label validationLabel;
    private PendingDepositRowDto pendingRow;
    private TextField todaySearch;
    private ComboBox<String> todayRoomType;
    private FlowPane todayRooms;

    CheckinSectionController(BookingController owner) {
        this.owner = owner;
    }

    void attach(StackPane overlay,
                Label reservationIdLabel,
                Label reservationDetailIdLabel,
                TextField identityField,
                TextField guestPhoneField,
                VBox guestRowsBox,
                VBox reservationGuestsBox,
                Label guestStatusLabel,
                Label validationLabel) {
        this.overlay = overlay;
        this.reservationIdLabel = reservationIdLabel;
        this.reservationDetailIdLabel = reservationDetailIdLabel;
        this.identityField = identityField;
        this.guestPhoneField = guestPhoneField;
        this.guestRowsBox = guestRowsBox;
        this.reservationGuestsBox = reservationGuestsBox;
        this.guestStatusLabel = guestStatusLabel;
        this.validationLabel = validationLabel;
    }

    void applyFilter(ActionEvent event) {
        owner.rebuildTodayCheckinFromSection();
    }

    void attachTodayCheckin(TextField todaySearch,
                            ComboBox<String> todayRoomType,
                            FlowPane todayRooms) {
        this.todaySearch = todaySearch;
        this.todayRoomType = todayRoomType;
        this.todayRooms = todayRooms;
    }

    void populateTodayCheckinFilterCombos() {
        if (todayRoomType == null) {
            return;
        }
        try {
            List<RoomTypeSummaryDto> roomTypes = owner.roomTypeSummariesForSection();
            List<String> labels = new ArrayList<>();
            labels.add("Tất cả loại");
            for (RoomTypeSummaryDto dto : roomTypes) {
                labels.add(dto.getTypeName());
            }
            todayRoomType.getItems().setAll(labels);
            todayRoomType.getSelectionModel().selectFirst();
            todayRoomType.getSelectionModel().selectedIndexProperty().addListener((o, a, b) ->
                    Platform.runLater(() -> rebuildTodayCheckinRooms(owner.loadedRowsForSection())));
        } catch (ServiceException ex) {
            todayRoomType.getItems().setAll("Tất cả loại");
            todayRoomType.getSelectionModel().selectFirst();
        }
        if (todaySearch != null) {
            todaySearch.textProperty().addListener((o, a, b) ->
                    Platform.runLater(() -> rebuildTodayCheckinRooms(owner.loadedRowsForSection())));
        }
    }

    void rebuildTodayCheckinRooms(List<PendingDepositRowDto> visibleRows) {
        if (todayRooms == null) {
            return;
        }
        todayRooms.getChildren().clear();
        LocalDate today = LocalDate.now();
        String q = todaySearch != null && todaySearch.getText() != null
                ? todaySearch.getText().trim().toLowerCase(Locale.ROOT) : "";
        String qDigits = owner.digitsOnlyFromSection(q);
        Optional<String> typeId = selectedTodayCheckinRoomTypeId();
        visibleRows.stream()
                .filter(r -> "PreBooked".equalsIgnoreCase(nz(r.getBookingType())))
                .filter(r -> "Pending".equalsIgnoreCase(nz(r.getStatusReservationDetail())))
                .filter(r -> r.getExpectedCheckIn() != null && today.equals(r.getExpectedCheckIn().toLocalDate()))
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
                .sorted(Comparator.comparing(PendingDepositRowDto::getExpectedCheckIn, Comparator.nullsLast(Comparator.naturalOrder())))
                .forEach(r -> todayRooms.getChildren().add(owner.createTodayOperationCardFromSection(r, true)));
        if (todayRooms.getChildren().isEmpty()) {
            todayRooms.getChildren().add(owner.emptyStateFromSection("Hôm nay chưa có phòng đặt trước cần nhận."));
        }
    }

    private Optional<String> selectedTodayCheckinRoomTypeId() {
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

    boolean hasPendingCheckin() {
        return pendingRow != null;
    }

    void restoreOverlay() {
        if (overlay != null) {
            overlay.setManaged(true);
            overlay.setVisible(true);
            overlay.toFront();
        }
    }

    void open(PendingDepositRowDto row) {
        if (row == null) {
            return;
        }
        if (owner.currentStaffIdFromSection() == null) {
            return;
        }
        pendingRow = row;
        if (reservationIdLabel != null) {
            reservationIdLabel.setText(nz(row.getReservationId()));
        }
        if (reservationDetailIdLabel != null) {
            reservationDetailIdLabel.setText(nz(row.getReservationDetailId()));
        }
        if (identityField != null) {
            identityField.clear();
        }
        clearGuestRows();
        renderReservationGuestChoices();
        if (guestPhoneField != null) {
            guestPhoneField.clear();
        }
        setGuestStatus("", false);
        hideValidation();
        restoreOverlay();
        if (guestPhoneField != null) {
            Platform.runLater(guestPhoneField::requestFocus);
        }
    }

    void close() {
        pendingRow = null;
        if (identityField != null) {
            identityField.clear();
        }
        clearGuestRows();
        if (reservationGuestsBox != null) {
            reservationGuestsBox.getChildren().clear();
        }
        if (guestPhoneField != null) {
            guestPhoneField.clear();
        }
        setGuestStatus("", false);
        hideValidation();
        if (overlay != null) {
            overlay.setVisible(false);
            overlay.setManaged(false);
        }
    }

    void confirm() {
        PendingDepositRowDto row = pendingRow;
        if (row == null) {
            close();
            return;
        }
        if (guestRows.isEmpty()) {
            showValidation("Vui lòng thêm ít nhất một khách nhận phòng.");
            if (guestPhoneField != null) {
                Platform.runLater(guestPhoneField::requestFocus);
            }
            return;
        }
        Optional<Guest> invalidGuest = guestRows.stream()
                .filter(g -> g.getGuestId() == null || g.getGuestId().isBlank())
                .findFirst();
        if (invalidGuest.isPresent()) {
            showValidation("Khách nhận phòng phải được chọn từ hồ sơ khách hàng có mã hệ thống.");
            return;
        }
        hideValidation();
        String staffId = owner.currentStaffIdFromSection();
        if (staffId == null) {
            return;
        }
        try {
            owner.ensureGuestsAvailableForCheckInFromSection(
                    guestRows.stream().map(Guest::getGuestId).toList(),
                    row.getReservationDetailId());
            owner.checkInPreBookedDetailFromSection(row.getReservationDetailId(), staffId);
            for (Guest guest : guestRows) {
                owner.addGuestToStayingDetailFromSection(
                        row.getReservationId(),
                        row.getReservationDetailId(),
                        guest.getGuestId(),
                        row.getBookingType());
            }
            close();
            owner.reloadDataFromSection();
        } catch (ServiceException ex) {
            ModalUtils.showError("Nhận phòng", ex.getMessage());
        }
    }

    void handleCustomerLookup(ActionEvent event) {
        String keyword = guestPhoneField != null ? guestPhoneField.getText() : null;
        if (keyword == null || keyword.trim().isBlank()) {
            showValidation("Nhập SĐT hoặc CCCD để tra cứu khách.");
            return;
        }
        try {
            List<Guest> guests = owner.searchGuestsFromSection(keyword.trim(), 20);
            if (guests.isEmpty()) {
                setGuestStatus("Không tìm thấy khách khớp SĐT/CCCD.", true);
                return;
            }
            Guest best = guests.stream()
                    .filter(g -> keyword.trim().equalsIgnoreCase(nz(g.getPhone()))
                            || keyword.trim().equalsIgnoreCase(nz(g.getIdentityCard())))
                    .findFirst()
                    .orElse(guests.get(0));
            if (best.getGuestId() == null || best.getGuestId().isBlank()) {
                showValidation("Khách tìm được chưa có mã hệ thống.");
                return;
            }
            if (isGuestAlreadyAdded(best)) {
                setGuestStatus("Khách đã có trong danh sách nhận phòng.", true);
                return;
            }
            if (!ensureGuestBelongsToPendingReservation(best)) {
                return;
            }
            addGuest(best);
            renderReservationGuestChoices();
            hideValidation();
            setGuestStatus("Đã thêm khách: " + nz(best.getFullName()), true);
        } catch (ServiceException ex) {
            ModalUtils.showError("Tra cứu khách", ex.getMessage());
        }
    }

    void goToCustomerModule(ActionEvent event) {
        MainShellController shell = MainShellController.getInstance();
        if (shell == null) {
            ModalUtils.showError("Điều hướng", "Không mở được màn hình khách hàng.");
            return;
        }
        BookingGuestPickerContext.beginPick(this::applyGuestsFromCustomerPicker);
        shell.showCustomerListFromBookingPicker();
    }

    private void applyGuestsFromCustomerPicker(List<Guest> guests) {
        if (guests == null || guests.isEmpty()) {
            return;
        }
        List<Guest> candidates = guests.stream()
                .filter(g -> g != null
                        && g.getGuestId() != null
                        && !g.getGuestId().isBlank()
                        && !isGuestAlreadyAdded(g))
                .toList();
        if (candidates.isEmpty()) {
            setGuestStatus("Các khách đã chọn đều có trong danh sách nhận phòng.", true);
            restoreOverlay();
            return;
        }
        List<Guest> guestsToAttach;
        try {
            guestsToAttach = guestsNeedingReservationAttach(candidates);
        } catch (ServiceException ex) {
            ModalUtils.showError("Kiểm tra khách thuộc phiếu", ex.getMessage());
            restoreOverlay();
            return;
        }
        if (!guestsToAttach.isEmpty() && !confirmAttachGuestsToReservation(guestsToAttach)) {
            setGuestStatus("Đã hủy bổ sung khách vào phiếu đặt phòng.", true);
            restoreOverlay();
            return;
        }
        int added = 0;
        for (Guest guest : candidates) {
            if (attachGuestToPendingReservationFromPicker(guest)) {
                addGuest(guest);
                added++;
            }
        }
        renderReservationGuestChoices();
        hideValidation();
        setGuestStatus(added > 0
                ? "Đã thêm " + added + " khách từ danh sách."
                : "Các khách đã chọn đều có trong danh sách nhận phòng.", true);
        restoreOverlay();
    }

    private List<Guest> guestsNeedingReservationAttach(List<Guest> guests) {
        if (pendingRow == null || !"PreBooked".equalsIgnoreCase(nz(pendingRow.getBookingType()))) {
            return List.of();
        }
        List<Guest> out = new ArrayList<>();
        for (Guest guest : guests) {
            if (!owner.guestBelongsToReservationFromSection(pendingRow.getReservationId(), guest.getGuestId())) {
                out.add(guest);
            }
        }
        return out;
    }

    private boolean confirmAttachGuestsToReservation(List<Guest> guests) {
        if (pendingRow == null || guests == null || guests.isEmpty()) {
            return true;
        }
        StringBuilder message = new StringBuilder();
        String reservationId = nz(pendingRow.getReservationId());
        if (guests.size() == 1) {
            Guest guest = guests.get(0);
            message.append("Bổ sung khách ")
                    .append(displayGuestLine(guest))
                    .append(" vào phiếu đặt phòng ")
                    .append(reservationId)
                    .append("?");
        } else {
            message.append("Bạn đang bổ sung ")
                    .append(guests.size())
                    .append(" khách vào phiếu đặt phòng ")
                    .append(reservationId)
                    .append(":\n");
            int limit = Math.min(guests.size(), 8);
            for (int i = 0; i < limit; i++) {
                message.append("\n- ").append(displayGuestLine(guests.get(i)));
            }
            if (guests.size() > limit) {
                message.append("\n- ... và ").append(guests.size() - limit).append(" khách khác");
            }
        }
        message.append("\n\nSau khi xác nhận, các khách này sẽ được xem là thành viên của phiếu đặt phòng và có thể được chọn để nhận phòng.");
        return ModalUtils.showConfirmation("Xác nhận bổ sung khách", message.toString());
    }

    private String displayGuestLine(Guest guest) {
        String name = nz(guest.getFullName()).isBlank() ? "Khách hàng" : nz(guest.getFullName());
        String phone = nz(guest.getPhone());
        String identity = nz(guest.getIdentityCard());
        if (!phone.isBlank()) {
            return name + " - " + phone;
        }
        if (!identity.isBlank()) {
            return name + " - CCCD: " + identity;
        }
        return name + " - " + nz(guest.getGuestId());
    }

    private void addGuest(Guest guest) {
        if (guest == null) {
            return;
        }
        guestRows.add(guest);
        renderGuestRows();
    }

    private boolean isGuestAlreadyAdded(Guest guest) {
        if (guest == null || guest.getGuestId() == null || guest.getGuestId().isBlank()) {
            return false;
        }
        return guestRows.stream().anyMatch(g -> guest.getGuestId().equals(g.getGuestId()));
    }

    private boolean ensureGuestBelongsToPendingReservation(Guest guest) {
        if (guest == null || guest.getGuestId() == null || guest.getGuestId().isBlank()) {
            showValidation("Khách nhận phòng phải có mã hệ thống.");
            return false;
        }
        if (pendingRow != null && "PreBooked".equalsIgnoreCase(nz(pendingRow.getBookingType()))) {
            try {
                if (!owner.guestBelongsToReservationFromSection(pendingRow.getReservationId(), guest.getGuestId())) {
                    showValidation("Khách này chưa thuộc phiếu đặt phòng. Hãy dùng \"Thêm từ DS\" để bổ sung khách vào phiếu trước khi nhận phòng.");
                    return false;
                }
            } catch (ServiceException ex) {
                ModalUtils.showError("Kiểm tra khách thuộc phiếu", ex.getMessage());
                return false;
            }
        }
        return true;
    }

    private boolean attachGuestToPendingReservationFromPicker(Guest guest) {
        if (guest == null || guest.getGuestId() == null || guest.getGuestId().isBlank()) {
            showValidation("Khách nhận phòng phải có mã hệ thống.");
            return false;
        }
        if (pendingRow != null && "PreBooked".equalsIgnoreCase(nz(pendingRow.getBookingType()))) {
            try {
                owner.attachGuestToReservationIfAbsentFromSection(
                        pendingRow.getReservationId(),
                        guest.getGuestId(),
                        pendingRow.getBookingType());
            } catch (ServiceException ex) {
                ModalUtils.showError("Bổ sung khách vào phiếu đặt phòng", ex.getMessage());
                return false;
            }
        }
        return true;
    }

    private void clearGuestRows() {
        guestRows.clear();
        renderGuestRows();
    }

    private void renderGuestRows() {
        if (guestRowsBox == null) {
            return;
        }
        guestRowsBox.getChildren().clear();
        for (Guest guest : guestRows) {
            HBox row = new HBox(10);
            row.setAlignment(Pos.CENTER_LEFT);
            row.getStyleClass().add("booking-modal-guest-row");

            Label name = new Label(nz(guest.getFullName()).isBlank() ? "Khách hàng" : nz(guest.getFullName()));
            name.setMinWidth(150);
            name.setMaxWidth(Double.MAX_VALUE);
            HBox.setHgrow(name, Priority.ALWAYS);
            Label phone = new Label(nz(guest.getPhone()).isBlank() ? "—" : nz(guest.getPhone()));
            phone.setMinWidth(105);
            Label identity = new Label(nz(guest.getIdentityCard()).isBlank() ? "—" : nz(guest.getIdentityCard()));
            identity.setMinWidth(120);
            Button remove = new Button("Xóa");
            remove.getStyleClass().add("booking-danger-btn");
            remove.setOnAction(e -> {
                guestRows.remove(guest);
                renderGuestRows();
                renderReservationGuestChoices();
            });
            row.getChildren().addAll(name, phone, identity, remove);
            guestRowsBox.getChildren().add(row);
        }
    }

    private void renderReservationGuestChoices() {
        if (reservationGuestsBox == null) {
            return;
        }
        reservationGuestsBox.getChildren().clear();
        if (pendingRow == null || pendingRow.getReservationId() == null || pendingRow.getReservationId().isBlank()) {
            return;
        }
        List<Guest> guests;
        try {
            guests = owner.listGuestsForReservationFromSection(pendingRow.getReservationId());
        } catch (ServiceException ex) {
            Label error = new Label("Không tải được danh sách khách của phiếu: " + ex.getMessage());
            error.setWrapText(true);
            error.setStyle("-fx-text-fill: #ef4444; -fx-font-size: 12px; -fx-font-weight: 700;");
            reservationGuestsBox.getChildren().add(error);
            return;
        }
        if (guests.isEmpty()) {
            Label empty = new Label("Phiếu này chưa có khách thành viên. Có thể thêm từ danh sách khách hàng rồi quay lại chọn.");
            empty.setWrapText(true);
            empty.setStyle("-fx-text-fill: #94a3b8; -fx-font-size: 12px; -fx-font-weight: 700;");
            reservationGuestsBox.getChildren().add(empty);
            return;
        }
        for (Guest guest : guests) {
            CheckBox cb = new CheckBox();
            cb.setSelected(isGuestAlreadyAdded(guest));
            cb.selectedProperty().addListener((obs, old, selected) -> {
                if (selected) {
                    if (!isGuestAlreadyAdded(guest)) {
                        addGuest(guest);
                    }
                } else {
                    guestRows.removeIf(g -> guest.getGuestId() != null && guest.getGuestId().equals(g.getGuestId()));
                    renderGuestRows();
                }
            });

            VBox text = new VBox(2);
            Label name = new Label(nz(guest.getFullName()).isBlank() ? "Khách hàng" : nz(guest.getFullName()));
            name.setStyle("-fx-text-fill: #0f172a; -fx-font-size: 13px; -fx-font-weight: 900;");
            Label meta = new Label((nz(guest.getPhone()).isBlank() ? "SĐT: —" : "SĐT: " + nz(guest.getPhone()))
                    + " • " + (nz(guest.getIdentityCard()).isBlank() ? "CCCD: —" : "CCCD: " + nz(guest.getIdentityCard())));
            meta.setStyle("-fx-text-fill: #64748b; -fx-font-size: 11px; -fx-font-weight: 700;");
            text.getChildren().addAll(name, meta);
            HBox.setHgrow(text, Priority.ALWAYS);

            HBox row = new HBox(10, cb, text);
            row.setAlignment(Pos.CENTER_LEFT);
            row.setStyle("-fx-background-color: #f8fafc; -fx-border-color: #e2e8f0; -fx-border-radius: 10; -fx-background-radius: 10; -fx-padding: 9 10;");
            reservationGuestsBox.getChildren().add(row);
        }
    }

    private void setGuestStatus(String message, boolean visible) {
        if (guestStatusLabel == null) {
            return;
        }
        guestStatusLabel.setText(nz(message));
        guestStatusLabel.setVisible(visible);
        guestStatusLabel.setManaged(visible);
    }

    private void showValidation(String message) {
        if (validationLabel == null) {
            return;
        }
        validationLabel.setText(nz(message));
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

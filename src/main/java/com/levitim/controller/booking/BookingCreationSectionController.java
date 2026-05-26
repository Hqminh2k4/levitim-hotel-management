package com.levitim.controller.booking;

import com.levitim.dto.booking.BookingStayEstimate;
import com.levitim.dto.booking.PendingDepositRowDto;
import com.levitim.dto.booking.ReservationGuestRoleAssignment;
import com.levitim.entities.Guest;
import com.levitim.services.ServiceException;
import com.levitim.utils.ModalUtils;
import javafx.event.ActionEvent;
import javafx.scene.control.TextField;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

final class BookingCreationSectionController {

    private final BookingController owner;
    private TextField adultsField;
    private TextField noteField;

    BookingCreationSectionController(BookingController owner) {
        this.owner = owner;
    }

    void attach(TextField adultsField, TextField noteField) {
        this.adultsField = adultsField;
        this.noteField = noteField;
    }

    void confirmNewBooking(ActionEvent event) {
        owner.debugBookingActionFromSection("BookingCreation.confirmNewBooking START");
        String staffId = owner.currentStaffIdFromSection();
        if (staffId == null) {
            owner.debugBookingActionFromSection("BookingCreation RETURN staffId is null");
            return;
        }
        if (owner.modalSelectedRoomIdsFromSection().isEmpty()) {
            owner.debugBookingActionFromSection("BookingCreation RETURN no selected rooms");
            ModalUtils.showError("Thiếu dữ liệu", "Chọn ít nhất một phòng (Tìm phòng trống rồi bấm vào thẻ phòng).");
            return;
        }
        boolean inlinePrebookForm = "create".equalsIgnoreCase(owner.currentBookingSectionFromSection());
        if (inlinePrebookForm) {
            owner.rebuildNewBookingModalCustomerTabsFromSection(false);
        }
        boolean walkinTab = !inlinePrebookForm && owner.isModalWalkinSelectedFromSection();
        String bookingType = walkinTab ? "WalkIn" : "PreBooked";
        boolean hourlyWalkin = walkinTab && owner.isWalkinHourlySelectedFromSection();
        owner.debugBookingActionFromSection("BookingCreation MODE inlinePrebookForm=" + inlinePrebookForm
                + ", walkinTab=" + walkinTab
                + ", bookingType=" + bookingType
                + ", rooms=" + owner.modalSelectedRoomIdsFromSection());
        LocalDateTime in;
        LocalDateTime out;
        try {
            if (!walkinTab && !owner.hasPrebookDateTimeInputsFromSection()) {
                owner.debugBookingActionFromSection("BookingCreation RETURN missing prebook date/time inputs");
                ModalUtils.showError("Thiếu dữ liệu", "Nhập ngày giờ nhận / trả dự kiến.");
                return;
            }
            LocalDateTime[] win = owner.resolveStayWindowFromModalFromSection(walkinTab);
            in = win[0];
            out = win[1];
            owner.debugBookingActionFromSection("BookingCreation WINDOW in=" + in + ", out=" + out);
        } catch (DateTimeParseException | IllegalArgumentException | NullPointerException ex) {
            owner.debugBookingActionFromSection("BookingCreation RETURN invalid date/time: " + safeMessage(ex));
            ModalUtils.showError("Thời gian", "Ngày giờ nhận/trả không hợp lệ. Ngày nhận phải từ ngày mai trở đi, ngày trả phải sau ngày nhận (định dạng dd/MM/yyyy HH:mm).");
            return;
        }
        int adults = 2;
        try {
            if (adultsField != null && !adultsField.getText().isBlank()) {
                adults = Math.max(1, Integer.parseInt(adultsField.getText().trim()));
            }
        } catch (NumberFormatException ignored) {
            adults = 2;
        }
        String remarks = noteField != null ? noteField.getText() : null;
        int children = owner.parseModalChildrenCountFromSection();
        String guestErr = owner.validateGuestRowsForBookingFromSection();
        if (guestErr != null) {
            owner.debugBookingActionFromSection("BookingCreation RETURN guest validation: " + guestErr);
            ModalUtils.showError("Danh sách khách", guestErr);
            return;
        }
        String capacityErr = owner.validateSelectedRoomGuestCapacityFromSection();
        if (capacityErr != null) {
            owner.debugBookingActionFromSection("BookingCreation RETURN capacity validation: " + capacityErr);
            ModalUtils.showError("Số khách", capacityErr);
            return;
        }
        try {
            String reservationIdToSave = owner.resolveDraftReservationIdFromSection();
            owner.refreshLeaderGuestForReceiptFromSection();
            if ("PreBooked".equals(bookingType)) {
                owner.debugBookingActionFromSection("BookingCreation PREBOOK estimate start reservationId=" + reservationIdToSave);
                BookingStayEstimate est = owner.estimateStayForRoomsFromSection(
                        new ArrayList<>(owner.modalSelectedRoomIdsFromSection()),
                        in,
                        out,
                        false,
                        true,
                        1);
                owner.debugBookingActionFromSection("BookingCreation PREBOOK estimate done subtotal=" + est.subtotal()
                        + ", deposit=" + est.depositRecommended()
                        + ", lines=" + (est.lines() != null ? est.lines().size() : -1));
                if (est.depositRecommended() == null || est.depositRecommended().compareTo(BigDecimal.ZERO) <= 0) {
                    owner.debugBookingActionFromSection("BookingCreation RETURN deposit is null/zero");
                    ModalUtils.showError(
                            "Tính tiền cọc",
                            "Không tính được tiền cọc cho phòng đã chọn. Kiểm tra bảng giá/loại phòng trước khi lập phiếu đặt phòng.");
                    return;
                }
                String rid = reservationIdToSave;
                List<String> roomsSnap = new ArrayList<>(owner.modalSelectedRoomIdsFromSection());
                Guest repSnap = owner.snapshotRepresentativeGuestFromSection();
                owner.preparePendingDepositForNewReservationFromSection(
                        rid,
                        staffId,
                        bookingType,
                        roomsSnap,
                        in,
                        out,
                        remarks,
                        adults,
                        hourlyWalkin,
                        est,
                        owner.snapshotReservationGuestAssignmentsFromSection());
                try {
                    owner.debugBookingActionFromSection("BookingCreation populate receipt UI start");
                    owner.populateDepositReceiptUiFromSection(est, rid, in, out, adults, children, repSnap, roomsSnap);
                    owner.debugBookingActionFromSection("BookingCreation show receipt overlay start");
                    owner.showDepositReceiptOverlayFromSection();
                    owner.debugBookingActionFromSection("BookingCreation show receipt overlay requested");
                } catch (RuntimeException uiEx) {
                    owner.debugBookingActionFromSection("BookingCreation RETURN receipt UI exception: " + safeMessage(uiEx));
                    throw new ServiceException("Không mở được phiếu thu cọc: " + safeMessage(uiEx), uiEx);
                }
            } else {
                owner.debugBookingActionFromSection("BookingCreation WALKIN branch start");
                owner.ensureGuestsAvailableForNewStayFromSection(owner.snapshotReservationGuestAssignmentsFromSection().stream()
                        .map(ReservationGuestRoleAssignment::guestId)
                        .toList());
                String rid = owner.createReservationMultiRoomFromSection(
                        reservationIdToSave,
                        staffId,
                        bookingType,
                        new ArrayList<>(owner.modalSelectedRoomIdsFromSection()),
                        in,
                        out,
                        remarks,
                        adults,
                        hourlyWalkin);
                owner.persistReservationGuestDetailsFromSection(rid, bookingType);
                // Walk-in không thu cọc/không thu trước tiền phòng; chỉ thanh toán lúc trả phòng.
                owner.clearPendingDepositStateFromSection();
                ModalUtils.showInfo("Thành công", "Đã tạo phiếu khách vãng lai. Mã: " + rid + ". Khách sẽ thanh toán khi trả phòng.");
                owner.closeNewBookingModal();
                owner.reloadDataFromSection();
            }
        } catch (ServiceException ex) {
            owner.debugBookingActionFromSection("BookingCreation CATCH ServiceException: " + safeMessage(ex));
            ModalUtils.showError("Tạo phiếu", ex.getMessage());
        }
    }

    void persistPendingReservationDraftBeforeDeposit() {
        BookingController.PendingReservationDraft draft = owner.pendingReservationDraftFromSection();
        if (draft == null) {
            return;
        }
        String rid = owner.createReservationMultiRoomFromSection(
                draft.reservationId(),
                draft.staffId(),
                draft.bookingType(),
                new ArrayList<>(draft.roomIds()),
                draft.expectedCheckIn(),
                draft.expectedCheckOut(),
                draft.remarks(),
                draft.adultCount(),
                draft.hourlyRental());
        owner.attachGuestsToReservationFromSection(rid, draft.bookingType(), draft.guests());
        List<PendingDepositRowDto> rows = owner.pendingDepositRowsFromSection().stream()
                .filter(r -> rid.equalsIgnoreCase(nz(r.getReservationId())))
                .toList();
        Map<String, PendingDepositRowDto> byRoom = new HashMap<>();
        for (PendingDepositRowDto row : rows) {
            byRoom.put(row.getRoomId(), row);
        }
        List<BookingController.PendingDepositSplit> actualSplits = new ArrayList<>();
        for (int i = 0; i < draft.roomIds().size(); i++) {
            String roomId = draft.roomIds().get(i);
            PendingDepositRowDto row = byRoom.get(roomId);
            if (row == null) {
                throw new ServiceException("Không tìm thấy chi tiết phiếu vừa tạo cho phòng " + roomId + ".");
            }
            BookingController.PendingDepositSplit old = owner.pendingDepositSplitAtFromSection(i);
            actualSplits.add(new BookingController.PendingDepositSplit(old.receiptId(), row.getReservationDetailId(), old.amount()));
        }
        owner.replacePendingDepositSplitsAfterDraftPersistFromSection(actualSplits, rid);
    }

    private static String nz(String value) {
        return value == null ? "" : value;
    }

    private static String safeMessage(Throwable throwable) {
        if (throwable == null || throwable.getMessage() == null || throwable.getMessage().isBlank()) {
            return "lỗi không xác định.";
        }
        return throwable.getMessage();
    }
}

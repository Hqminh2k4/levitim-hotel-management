package com.levitim.controller.booking;

import com.levitim.dto.booking.PendingDepositRowDto;
import com.levitim.dto.booking.RoomTypeSummaryDto;
import com.levitim.services.ServiceException;
import com.levitim.utils.ModalUtils;
import javafx.application.Platform;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.TextField;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

final class BookingDataSectionController {

    private static final List<String> RD_DETAIL_STATUSES = List.of(
            "Pending",
            "CheckedIn",
            "CheckingOut",
            "CheckedOut",
            "Cancelled",
            "NoShow"
    );

    private final BookingController owner;
    private final List<RoomTypeSummaryDto> reservationRoomTypeSummaries = new ArrayList<>();

    private TextField txtSearchBookingCode;
    private TextField txtFilterRoomNumber;
    private ComboBox<String> cbFilterReservationRoomType;
    private ComboBox<String> cbFilterReservationStatus;
    private DatePicker datePickerSearch;
    private DatePicker datePickerEndSearch;

    BookingDataSectionController(BookingController owner) {
        this.owner = owner;
    }

    void attachFilters(TextField txtSearchBookingCode,
                       TextField txtFilterRoomNumber,
                       ComboBox<String> cbFilterReservationRoomType,
                       ComboBox<String> cbFilterReservationStatus,
                       DatePicker datePickerSearch,
                       DatePicker datePickerEndSearch) {
        this.txtSearchBookingCode = txtSearchBookingCode;
        this.txtFilterRoomNumber = txtFilterRoomNumber;
        this.cbFilterReservationRoomType = cbFilterReservationRoomType;
        this.cbFilterReservationStatus = cbFilterReservationStatus;
        this.datePickerSearch = datePickerSearch;
        this.datePickerEndSearch = datePickerEndSearch;
    }

    void reloadData() {
        try {
            owner.setReservationRoomIdsFromSection(owner.activeRoomIdsOrderedFromSection());
            owner.replaceLoadedRowsFromSection(owner.pendingDepositRowsFromSection());
            prefetchBookingCaches();
            owner.refreshFilteredRowsAndVisualsFromSection();
        } catch (ServiceException ex) {
            owner.clearRowsAndReservationRoomsAfterLoadFailureFromSection();
            owner.setSummaryTextFromSection("Không tải được dữ liệu");
            ModalUtils.showError("Lỗi tải dữ liệu", ex.getMessage());
        }
    }

    void prefetchBookingCaches() {
        owner.clearBookingCachesFromSection();
        try {
            owner.putRoomStatusesFromSection(owner.roomStatusesForIdsFromSection(owner.reservationRoomIdsFromSection()));
        } catch (ServiceException ignored) {
            // keep empty cache; UI will fallback
        }
        for (PendingDepositRowDto r : owner.loadedRowsForSection()) {
            if (r.getRoomId() != null && r.getRoomName() != null && !r.getRoomName().isBlank()) {
                owner.cacheRoomDisplayNameFromSection(r.getRoomId(), r.getRoomName().trim());
            }
        }
        for (String roomId : owner.reservationRoomIdsFromSection()) {
            if (roomId == null || roomId.isBlank()) {
                continue;
            }
            try {
                owner.cacheRoomTypeIdFromSection(roomId, owner.findRoomTypeIdFromSection(roomId).orElse(null));
            } catch (ServiceException ignored) {
                // keep null -> filtered out when type filter selected
            }
            if (!owner.hasRoomDisplayNameFromSection(roomId)) {
                try {
                    owner.cacheRoomDisplayNameFromSection(roomId, owner.resolveRoomDisplayNameFromSection(roomId));
                } catch (ServiceException ignored) {
                    owner.cacheRoomDisplayNameFromSection(roomId, roomId);
                }
            }
        }
        try {
            owner.addRoomTypeSummariesToUiCacheFromSection(owner.roomTypeSummariesDirectFromSection());
        } catch (ServiceException ignored) {
            // card area may show empty; non-fatal
        }
    }

    void refreshFilteredRowsAndVisuals() {
        List<PendingDepositRowDto> filtered = computeFilteredRows();
        owner.setFilteredRowsFromSection(filtered);
        owner.setSummaryTextFromSection("Đã tải " + owner.loadedRowsCountFromSection() + " dòng từ DB — hiển thị " + filtered.size() + " dòng"
                + (reservationToolbarFiltersActive() ? " (đang lọc)" : ""));
        owner.scheduleRebuildBookingLikeVisualsFromSection();
    }

    void populateReservationFilterCombos() {
        if (cbFilterReservationRoomType != null) {
            try {
                reservationRoomTypeSummaries.clear();
                reservationRoomTypeSummaries.addAll(owner.roomTypeSummariesForSection());
                List<String> labels = new ArrayList<>();
                labels.add("Tất cả loại");
                for (RoomTypeSummaryDto dto : reservationRoomTypeSummaries) {
                    labels.add(dto.getTypeName());
                }
                cbFilterReservationRoomType.getItems().setAll(labels);
                cbFilterReservationRoomType.getSelectionModel().selectFirst();
            } catch (ServiceException ex) {
                cbFilterReservationRoomType.getItems().setAll("Tất cả loại");
                cbFilterReservationRoomType.getSelectionModel().selectFirst();
            }
            cbFilterReservationRoomType.getSelectionModel().selectedIndexProperty().addListener((o, a, b) ->
                    Platform.runLater(owner::refreshFilteredRowsAndVisualsFromSection));
        }
        if (cbFilterReservationStatus != null) {
            List<String> stLabels = new ArrayList<>();
            stLabels.add("Tất cả trạng thái");
            for (String st : RD_DETAIL_STATUSES) {
                stLabels.add(rdStatusLabelVi(st));
            }
            cbFilterReservationStatus.getItems().setAll(stLabels);
            cbFilterReservationStatus.getSelectionModel().selectFirst();
            cbFilterReservationStatus.getSelectionModel().selectedIndexProperty().addListener((o, a, b) ->
                    Platform.runLater(owner::refreshFilteredRowsAndVisualsFromSection));
        }
    }

    Optional<String> selectedReservationRoomTypeId() {
        if (cbFilterReservationRoomType == null || cbFilterReservationRoomType.getSelectionModel().getSelectedIndex() <= 0) {
            return Optional.empty();
        }
        int idx = cbFilterReservationRoomType.getSelectionModel().getSelectedIndex() - 1;
        if (idx >= 0 && idx < reservationRoomTypeSummaries.size()) {
            return Optional.of(reservationRoomTypeSummaries.get(idx).getRoomTypeId());
        }
        return Optional.empty();
    }

    String selectedRdStatusFilterOrNull() {
        if (cbFilterReservationStatus == null) {
            return null;
        }
        int i = cbFilterReservationStatus.getSelectionModel().getSelectedIndex();
        if (i <= 0) {
            return null;
        }
        return RD_DETAIL_STATUSES.get(i - 1);
    }

    List<PendingDepositRowDto> computeFilteredRows() {
        String resRaw = txtSearchBookingCode != null ? txtSearchBookingCode.getText() : "";
        List<PendingDepositRowDto> base = owner.filterRowsByReservationIdFromSection(owner.loadedRowsForSection(), resRaw);
        String roomQ = txtFilterRoomNumber != null ? txtFilterRoomNumber.getText().trim().toLowerCase(Locale.ROOT) : "";
        Optional<String> typeId = selectedReservationRoomTypeId();
        String stFilt = selectedRdStatusFilterOrNull();
        List<PendingDepositRowDto> out = new ArrayList<>();
        for (PendingDepositRowDto r : base) {
            if (!roomQ.isEmpty()) {
                String disp = owner.displayRoomNameForRowFromSection(r).toLowerCase(Locale.ROOT);
                String rid = r.getRoomId() != null ? r.getRoomId().toLowerCase(Locale.ROOT) : "";
                if (!disp.contains(roomQ) && !rid.contains(roomQ)) {
                    continue;
                }
            }
            if (typeId.isPresent()) {
                String rt = owner.roomTypeIdForRoomFromSection(r.getRoomId());
                if (rt == null || !typeId.get().equals(rt)) {
                    continue;
                }
            }
            if (stFilt != null) {
                String s = r.getStatusReservationDetail();
                boolean match = stFilt.equalsIgnoreCase(s);
                if (!match) {
                    continue;
                }
            }
            if (datePickerSearch != null && datePickerSearch.getValue() != null) {
                LocalDate from = datePickerSearch.getValue();
                LocalDate to = datePickerEndSearch != null && datePickerEndSearch.getValue() != null
                        ? datePickerEndSearch.getValue() : from;
                if (!to.isAfter(from)) {
                    to = from.plusDays(1);
                    if (datePickerEndSearch != null && !to.equals(datePickerEndSearch.getValue())) {
                        datePickerEndSearch.setValue(to);
                    }
                }
                if (!rowOverlapsDateRange(r, from, to)) {
                    continue;
                }
            }
            out.add(r);
        }
        return out;
    }

    boolean rowOverlapsDateRange(PendingDepositRowDto row, LocalDate from, LocalDate to) {
        if (row == null || from == null || to == null) {
            return true;
        }
        if (row.getExpectedCheckIn() == null || row.getExpectedCheckOut() == null) {
            return true;
        }
        LocalDate ci = row.getExpectedCheckIn().toLocalDate();
        LocalDate co = row.getExpectedCheckOut().toLocalDate();
        return !ci.isAfter(to) && !co.isBefore(from);
    }

    boolean reservationToolbarFiltersActive() {
        if (txtSearchBookingCode != null && !txtSearchBookingCode.getText().trim().isEmpty()) {
            return true;
        }
        if (txtFilterRoomNumber != null && !txtFilterRoomNumber.getText().trim().isEmpty()) {
            return true;
        }
        if (cbFilterReservationRoomType != null && cbFilterReservationRoomType.getSelectionModel().getSelectedIndex() > 0) {
            return true;
        }
        if (cbFilterReservationStatus != null && cbFilterReservationStatus.getSelectionModel().getSelectedIndex() > 0) {
            return true;
        }
        return false;
    }

    private static String rdStatusLabelVi(String raw) {
        if (raw == null || raw.isBlank()) {
            return "";
        }
        return switch (raw) {
            case "Pending" -> "Chờ nhận phòng";
            case "CheckedIn" -> "Đang lưu trú";
            case "CheckingOut" -> "Đang kiểm tra phòng";
            case "CheckedOut" -> "Đã trả phòng";
            case "Cancelled" -> "Đã hủy";
            case "NoShow" -> "Vắng mặt";
            default -> raw;
        };
    }
}

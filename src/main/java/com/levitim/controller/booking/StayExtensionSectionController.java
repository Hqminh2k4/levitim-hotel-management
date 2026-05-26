package com.levitim.controller.booking;

import com.levitim.dto.booking.PendingDepositRowDto;
import com.levitim.dto.booking.RoomTypeSummaryDto;
import com.levitim.services.ServiceException;
import com.levitim.utils.ModalUtils;
import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

final class StayExtensionSectionController {

    private static final DateTimeFormatter DTF_TIME_UI = DateTimeFormatter.ofPattern("HH:mm");

    private final BookingController owner;
    private StackPane overlay;
    private Label contextLabel;
    private Label oldCheckoutLabel;
    private TextField hoursField;
    private TextField newCheckoutField;
    private Label previewLabel;
    private TextArea remarksField;
    private PendingDepositRowDto pendingRow;
    private boolean syncing;
    private TextField stayExtensionSearch;
    private ComboBox<String> stayExtensionRoomType;
    private VBox stayExtensionRows;

    StayExtensionSectionController(BookingController owner) {
        this.owner = owner;
    }

    void attach(StackPane overlay,
                Label contextLabel,
                Label oldCheckoutLabel,
                TextField hoursField,
                TextField newCheckoutField,
                Label previewLabel,
                TextArea remarksField) {
        this.overlay = overlay;
        this.contextLabel = contextLabel;
        this.oldCheckoutLabel = oldCheckoutLabel;
        this.hoursField = hoursField;
        this.newCheckoutField = newCheckoutField;
        this.previewLabel = previewLabel;
        this.remarksField = remarksField;

        if (this.hoursField != null) {
            this.hoursField.textProperty().addListener((o, a, b) -> handleHoursChanged());
        }
        if (this.newCheckoutField != null) {
            this.newCheckoutField.textProperty().addListener((o, a, b) -> handleCheckoutChanged());
        }
    }

    void attachStayExtensionRows(TextField stayExtensionSearch,
                                 ComboBox<String> stayExtensionRoomType,
                                 VBox stayExtensionRows) {
        this.stayExtensionSearch = stayExtensionSearch;
        this.stayExtensionRoomType = stayExtensionRoomType;
        this.stayExtensionRows = stayExtensionRows;
    }

    void populateStayExtensionFilterCombos() {
        populateRoomTypeCombo(stayExtensionRoomType);
        addStayFilterListener(stayExtensionSearch, stayExtensionRoomType, () -> rebuildStayExtensionRows(owner.loadedRowsForSection()));
    }

    void applyFilter(ActionEvent event) {
        owner.rebuildStayExtensionFromSection();
    }

    void rebuildStayExtensionRows(List<PendingDepositRowDto> source) {
        if (stayExtensionRows == null) {
            return;
        }
        stayExtensionRows.getChildren().clear();
        source.stream()
                .filter(owner::isCheckedInRowFromSection)
                .filter(owner::isWalkInHourlyRowFromSection)
                .filter(this::matchesStayFilters)
                .sorted(Comparator.comparing(PendingDepositRowDto::getExpectedCheckOut, Comparator.nullsLast(Comparator.naturalOrder())))
                .forEach(r -> stayExtensionRows.getChildren().add(owner.createStayActionRowFromSection(
                        r,
                        "Gia hạn",
                        owner::openStayExtensionFromSection)));
        if (stayExtensionRows.getChildren().isEmpty()) {
            stayExtensionRows.getChildren().add(owner.emptyStateFromSection("Không có khách vãng lai thuê theo giờ đang lưu trú phù hợp để gia hạn."));
        }
    }

    void open(PendingDepositRowDto row) {
        if (row == null) {
            return;
        }
        if (!"WalkIn".equalsIgnoreCase(row.getBookingType())) {
            ModalUtils.showError("Gia hạn", "Chỉ áp dụng cho khách vãng lai.");
            return;
        }
        if (owner.currentStaffIdFromSection() == null) {
            ModalUtils.showError("Thiếu phiên", "Không xác định được nhân viên đăng nhập.");
            return;
        }
        pendingRow = row;
        LocalDateTime oldCheckout = row.getExpectedCheckOut();
        syncing = true;
        try {
            if (contextLabel != null) {
                contextLabel.setText("Mã phiếu: " + nz(row.getReservationId())
                        + "\nMã chi tiết: " + nz(row.getReservationDetailId())
                        + "\nPhòng: " + owner.displayRoomNameFromSection(row.getRoomId())
                        + "\nLoại thuê: " + (Boolean.TRUE.equals(row.getRentalType()) ? "Theo giờ" : "Theo đêm")
                        + "\nTổng thời gian hiện tại: " + formatDurationLabel(totalStayMinutes(row, oldCheckout)));
            }
            if (oldCheckoutLabel != null) {
                oldCheckoutLabel.setText(oldCheckout != null ? oldCheckout.toLocalTime().format(DTF_TIME_UI) : "--:--");
            }
            if (hoursField != null) {
                hoursField.setText("1");
            }
            if (newCheckoutField != null) {
                newCheckoutField.setText(oldCheckout != null ? oldCheckout.plusHours(1).toLocalTime().format(DTF_TIME_UI) : "");
            }
            if (remarksField != null) {
                remarksField.clear();
            }
        } finally {
            syncing = false;
        }
        refreshPreview();
        if (overlay != null) {
            overlay.setManaged(true);
            overlay.setVisible(true);
            overlay.toFront();
        }
    }

    void close() {
        pendingRow = null;
        if (overlay != null) {
            overlay.setVisible(false);
            overlay.setManaged(false);
        }
    }

    void confirm() {
        if (pendingRow == null) {
            return;
        }
        String staffId = owner.currentStaffIdFromSection();
        if (staffId == null) {
            ModalUtils.showError("Thiếu phiên", "Không xác định được nhân viên đăng nhập.");
            return;
        }
        LocalDateTime newCheckout;
        try {
            newCheckout = resolveCheckoutFromUi();
        } catch (RuntimeException e) {
            ModalUtils.showError("Gia hạn", e.getMessage() != null ? e.getMessage() : "Giờ trả mới không hợp lệ. Vui lòng nhập HH:mm.");
            return;
        }
        String remarks = remarksField != null ? remarksField.getText() : null;
        try {
            owner.extendWalkInStayFromSection(pendingRow.getReservationDetailId(), staffId, newCheckout, remarks);
            ModalUtils.showInfo("Thành công", "Đã lưu phiếu gia hạn và cập nhật phiếu đặt phòng.");
            close();
            owner.reloadDataFromSection();
        } catch (ServiceException ex) {
            ModalUtils.showError("Gia hạn", ex.getMessage());
        }
    }

    private void handleHoursChanged() {
        if (syncing || pendingRow == null) {
            return;
        }
        try {
            LocalDateTime oldCheckout = pendingRow.getExpectedCheckOut();
            long minutes = parseHoursToMinutes(hoursField != null ? hoursField.getText() : null);
            if (oldCheckout != null && newCheckoutField != null) {
                syncing = true;
                newCheckoutField.setText(oldCheckout.plusMinutes(minutes).toLocalTime().format(DTF_TIME_UI));
            }
        } catch (IllegalArgumentException ignored) {
            // Preview below will show the validation message.
        } finally {
            syncing = false;
            refreshPreview();
        }
    }

    private void handleCheckoutChanged() {
        if (syncing || pendingRow == null) {
            return;
        }
        try {
            LocalDateTime oldCheckout = pendingRow.getExpectedCheckOut();
            LocalDateTime newCheckout = resolveCheckoutFromUi();
            long minutes = oldCheckout != null ? Duration.between(oldCheckout, newCheckout).toMinutes() : 0;
            if (minutes > 0 && hoursField != null) {
                syncing = true;
                hoursField.setText(formatHoursFromMinutes(minutes));
            }
        } catch (RuntimeException ignored) {
            // Preview below will show the validation message.
        } finally {
            syncing = false;
            refreshPreview();
        }
    }

    private void refreshPreview() {
        if (previewLabel == null || pendingRow == null) {
            return;
        }
        try {
            LocalDateTime newCheckout = resolveCheckoutFromUi();
            long addedMinutes = Duration.between(pendingRow.getExpectedCheckOut(), newCheckout).toMinutes();
            long totalMinutes = totalStayMinutes(pendingRow, newCheckout);
            boolean convertsToNight = Boolean.TRUE.equals(pendingRow.getRentalType()) && totalMinutes > 8 * 60L;
            previewLabel.setStyle("-fx-background-color: #ecfdf5; -fx-background-radius: 12px; -fx-padding: 12 14; -fx-text-fill: #047857; -fx-font-size: 13px;");
            if (convertsToNight) {
                previewLabel.setText("Gia hạn " + formatDurationLabel(addedMinutes)
                        + " · Tổng thời gian " + formatDurationLabel(totalMinutes)
                        + ". Vượt 8 giờ nên hệ thống sẽ chuyển sang giá đêm, chốt giờ trả 12:00 ngày hôm sau và áp dụng phụ thu nhận sớm nếu có.");
            } else {
                previewLabel.setText("Gia hạn " + formatDurationLabel(addedMinutes)
                        + " · Tổng thời gian " + formatDurationLabel(totalMinutes)
                        + ". Hệ thống chỉ cập nhật giờ trả dự kiến, chưa chuyển sang giá đêm.");
            }
        } catch (RuntimeException ex) {
            previewLabel.setStyle("-fx-background-color: #fef2f2; -fx-background-radius: 12px; -fx-padding: 12 14; -fx-text-fill: #dc2626; -fx-font-size: 13px;");
            previewLabel.setText(ex.getMessage() != null ? ex.getMessage() : "Giờ trả mới không hợp lệ.");
        }
    }

    private LocalDateTime resolveCheckoutFromUi() {
        String raw = newCheckoutField != null ? newCheckoutField.getText() : null;
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("Nhập giờ trả mới.");
        }
        LocalDateTime checkout = checkoutFromTime(parseTime(raw.trim()));
        LocalDateTime oldCheckout = pendingRow != null ? pendingRow.getExpectedCheckOut() : null;
        if (checkout == null || oldCheckout == null || !checkout.isAfter(oldCheckout)) {
            throw new IllegalArgumentException("Giờ trả mới phải sau giờ trả cũ.");
        }
        return checkout;
    }

    private LocalDateTime checkoutFromTime(LocalTime time) {
        if (pendingRow == null || pendingRow.getExpectedCheckOut() == null || time == null) {
            return null;
        }
        LocalDateTime oldCheckout = pendingRow.getExpectedCheckOut();
        LocalDateTime candidate = LocalDateTime.of(oldCheckout.toLocalDate(), time);
        if (!candidate.isAfter(oldCheckout)) {
            candidate = candidate.plusDays(1);
        }
        return candidate;
    }

    private LocalTime parseTime(String raw) {
        LocalTime parsed = parseFlexibleTime(raw, null);
        if (parsed == null) {
            throw new DateTimeParseException("Invalid stay extension time", raw == null ? "" : raw, 0);
        }
        return parsed;
    }

    private LocalTime parseFlexibleTime(String raw, LocalTime fallback) {
        if (raw == null || raw.isBlank()) {
            return fallback;
        }
        String normalized = raw.trim().replace('h', ':').replace('H', ':');
        if (normalized.matches("^\\d{1,2}$")) {
            normalized = normalized + ":00";
        }
        try {
            return LocalTime.parse(normalized, DateTimeFormatter.ofPattern("H:mm"));
        } catch (DateTimeParseException ignored) {
            try {
                return LocalTime.parse(normalized, DateTimeFormatter.ofPattern("HH:mm"));
            } catch (DateTimeParseException ex) {
                return fallback;
            }
        }
    }

    private long parseHoursToMinutes(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("Nhập số giờ gia hạn.");
        }
        try {
            BigDecimal hours = new BigDecimal(raw.trim().replace(",", "."));
            if (hours.compareTo(BigDecimal.ZERO) <= 0) {
                throw new IllegalArgumentException("Số giờ gia hạn phải lớn hơn 0.");
            }
            return hours.multiply(BigDecimal.valueOf(60)).setScale(0, RoundingMode.HALF_UP).longValueExact();
        } catch (ArithmeticException | NumberFormatException ex) {
            throw new IllegalArgumentException("Số giờ gia hạn không hợp lệ.");
        }
    }

    private String formatHoursFromMinutes(long minutes) {
        BigDecimal hours = BigDecimal.valueOf(minutes)
                .divide(BigDecimal.valueOf(60), 2, RoundingMode.HALF_UP)
                .stripTrailingZeros();
        return hours.toPlainString();
    }

    private String formatDurationLabel(long minutes) {
        long safe = Math.max(0, minutes);
        long hours = safe / 60;
        long remainingMinutes = safe % 60;
        return remainingMinutes == 0 ? hours + " giờ" : hours + " giờ " + remainingMinutes + " phút";
    }

    private long totalStayMinutes(PendingDepositRowDto row, LocalDateTime checkout) {
        if (row == null || row.getExpectedCheckIn() == null || checkout == null) {
            return 0;
        }
        return Math.max(0, Duration.between(row.getExpectedCheckIn(), checkout).toMinutes());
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

    private void addStayFilterListener(TextField text, ComboBox<String> roomType, Runnable refresh) {
        if (text != null) {
            text.textProperty().addListener((o, a, b) -> Platform.runLater(refresh));
        }
        if (roomType != null) {
            roomType.getSelectionModel().selectedIndexProperty().addListener((o, a, b) -> Platform.runLater(refresh));
        }
    }

    private boolean matchesStayFilters(PendingDepositRowDto row) {
        Optional<String> rt = selectedRoomTypeId(stayExtensionRoomType);
        if (rt.isPresent() && !rt.get().equals(owner.roomTypeIdForRoomFromSection(row.getRoomId()))) {
            return false;
        }
        String q = stayExtensionSearch != null && stayExtensionSearch.getText() != null ? stayExtensionSearch.getText().trim().toLowerCase(Locale.ROOT) : "";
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

    private String nz(String value) {
        return value == null || value.isBlank() ? "--" : value.trim();
    }
}

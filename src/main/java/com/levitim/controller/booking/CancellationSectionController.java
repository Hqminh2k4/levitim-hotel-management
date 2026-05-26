package com.levitim.controller.booking;

import com.levitim.dto.booking.PendingDepositRowDto;
import com.levitim.services.ServiceException;
import com.levitim.utils.ModalUtils;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

final class CancellationSectionController {

    private static final DateTimeFormatter DTF_DATETIME_UI = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final DateTimeFormatter DTF_DATE_UI = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final BookingController owner;
    private final NumberFormat vndFormat = NumberFormat.getNumberInstance(Locale.forLanguageTag("vi-VN"));

    private record CancellationRefundPreview(BigDecimal deposit,
                                             BigDecimal refundPercent,
                                             BigDecimal refundAmount,
                                             BigDecimal retentionAmount,
                                             long hoursBeforeCheckIn,
                                             String policyLabel) {
    }

    CancellationSectionController(BookingController owner) {
        this.owner = owner;
    }

    void cancelPending(PendingDepositRowDto row) {
        if (row == null) {
            return;
        }
        String staffId = owner.currentStaffIdFromSection();
        if (staffId == null) {
            ModalUtils.showError("Hủy phòng", "Cần đăng nhập tài khoản nhân viên để hủy và ghi phiếu hoàn.");
            return;
        }
        CancellationRefundPreview preview = buildCancellationRefundPreview(row);
        if (!showCancellationRefundDialog(row, preview)) {
            return;
        }
        try {
            owner.cancelPendingDetailFromSection(row.getReservationDetailId(), staffId);
            ModalUtils.showInfo(
                    "Thành công",
                    "Đã hủy phòng và ghi nhận hoàn cọc.");
            owner.reloadDataFromSection();
        } catch (ServiceException ex) {
            ModalUtils.showError("Hủy phòng", ex.getMessage());
        }
    }

    void cancelReservation(String reservationId) {
        if (reservationId == null || reservationId.isBlank()) {
            return;
        }
        List<PendingDepositRowDto> pendingLines = owner.loadedRowsForSection().stream()
                .filter(r -> reservationId.equalsIgnoreCase(nz(r.getReservationId())))
                .filter(r -> "Pending".equalsIgnoreCase(nz(r.getStatusReservationDetail())))
                .toList();
        if (pendingLines.isEmpty()) {
            ModalUtils.showError("Hủy đặt phòng", "Phiếu đặt phòng này không còn chi tiết nào ở trạng thái chờ nhận phòng.");
            return;
        }
        boolean ok = ModalUtils.showConfirmation(
                "Hủy đặt phòng",
                "Hủy " + pendingLines.size() + " phòng còn chờ nhận của phiếu " + reservationId + "?");
        if (!ok) {
            return;
        }
        CancellationRefundPreview preview = buildCancellationRefundPreviewForReservation(pendingLines);
        if (!showCancellationRefundDialog(pendingLines.get(0), preview)) {
            return;
        }
        String staffId = owner.currentStaffIdFromSection();
        if (staffId == null) {
            return;
        }
        try {
            for (PendingDepositRowDto line : pendingLines) {
                owner.cancelPendingDetailFromSection(line.getReservationDetailId(), staffId);
            }
            ModalUtils.showInfo("Thành công", "Đã hủy toàn bộ các phòng còn chờ nhận của phiếu " + reservationId + ".");
            owner.reloadDataFromSection();
        } catch (ServiceException ex) {
            ModalUtils.showError("Hủy đặt phòng", ex.getMessage());
            owner.reloadDataFromSection();
        }
    }

    private CancellationRefundPreview buildCancellationRefundPreview(PendingDepositRowDto row) {
        BigDecimal deposit = row != null && row.getTotalDepositCollected() != null
                ? row.getTotalDepositCollected()
                : BigDecimal.ZERO;
        long hoursBefore = 0;
        if (row != null && row.getExpectedCheckIn() != null) {
            hoursBefore = ChronoUnit.HOURS.between(LocalDateTime.now(), row.getExpectedCheckIn());
        }
        long totalHours = row != null && row.getBookingDate() != null && row.getExpectedCheckIn() != null
                ? ChronoUnit.HOURS.between(row.getBookingDate(), row.getExpectedCheckIn())
                : 0;
        BigDecimal remainingPercent = totalHours > 0
                ? BigDecimal.valueOf(hoursBefore)
                        .multiply(new BigDecimal("100"))
                        .divide(BigDecimal.valueOf(totalHours), 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;
        BigDecimal percent;
        String label;
        if (remainingPercent.compareTo(new BigDecimal("70")) >= 0) {
            percent = new BigDecimal("100");
            label = "Còn ≥ 70% thời gian trước nhận phòng: hoàn 100% tiền cọc";
        } else if (remainingPercent.compareTo(new BigDecimal("30")) >= 0) {
            percent = new BigDecimal("50");
            label = "Còn 30–70% thời gian trước nhận phòng: mất 50% tiền cọc";
        } else {
            percent = BigDecimal.ZERO;
            label = "Còn < 30% thời gian trước nhận phòng: mất 100% tiền cọc";
        }
        BigDecimal refund = deposit.multiply(percent)
                .divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);
        BigDecimal retention = deposit.subtract(refund).setScale(2, RoundingMode.HALF_UP);
        return new CancellationRefundPreview(deposit, percent, refund, retention, hoursBefore, label);
    }

    private CancellationRefundPreview buildCancellationRefundPreviewForReservation(List<PendingDepositRowDto> pendingLines) {
        if (pendingLines == null || pendingLines.isEmpty()) {
            return new CancellationRefundPreview(BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, 0, "Không có dòng hủy.");
        }
        CancellationRefundPreview first = buildCancellationRefundPreview(pendingLines.get(0));
        BigDecimal deposit = pendingLines.stream()
                .map(PendingDepositRowDto::getTotalDepositCollected)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal refund = deposit.multiply(first.refundPercent())
                .divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);
        BigDecimal retention = deposit.subtract(refund).setScale(2, RoundingMode.HALF_UP);
        return new CancellationRefundPreview(deposit, first.refundPercent(), refund, retention, first.hoursBeforeCheckIn(), first.policyLabel());
    }

    private boolean showCancellationRefundDialog(PendingDepositRowDto row, CancellationRefundPreview preview) {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Xác nhận hủy phòng");
        dialog.setHeaderText(null);
        ButtonType okType = new ButtonType("Xác nhận hoàn tiền", ButtonBar.ButtonData.OK_DONE);
        ButtonType cancelType = new ButtonType("Đóng", ButtonBar.ButtonData.CANCEL_CLOSE);
        dialog.getDialogPane().getButtonTypes().setAll(okType, cancelType);

        VBox content = new VBox(16);
        content.getStyleClass().add("refund-voucher-root");

        VBox header = new VBox(6);
        Label title = new Label("Xác nhận hủy phòng và hoàn cọc");
        title.getStyleClass().add("refund-voucher-title");
        Label badge = new Label(preview.policyLabel());
        badge.getStyleClass().add(preview.retentionAmount().compareTo(BigDecimal.ZERO) > 0
                ? "refund-voucher-badge-warning"
                : "refund-voucher-badge-ok");
        header.getChildren().addAll(title, badge);

        VBox body = new VBox(14);
        body.getStyleClass().add("refund-voucher-body");

        HBox infoGrid = new HBox(28);
        infoGrid.getChildren().addAll(
                buildRefundInfoColumn("Đặt phòng",
                        "Mã phiếu", nz(row.getReservationId()),
                        "Mã chi tiết", nz(row.getReservationDetailId()),
                        "Phòng", owner.displayRoomNameFromSection(row.getRoomId()),
                        "Loại phòng", owner.resolveRoomTypeNameForAvailableCardFromSection(row.getRoomId())),
                buildRefundInfoColumn("Khách hàng",
                        "Khách đại diện", nz(row.getRepresentativeGuestName()).isBlank() ? "Chưa có" : nz(row.getRepresentativeGuestName()),
                        "Số điện thoại", nz(row.getRepresentativeGuestPhone()).isBlank() ? "—" : nz(row.getRepresentativeGuestPhone()),
                        "Nhận phòng", fmtDateTime(row.getExpectedCheckIn()),
                        "Trả phòng", fmtDateTime(row.getExpectedCheckOut()))
        );

        VBox totals = new VBox(0);
        totals.getStyleClass().add("refund-voucher-total-box");
        totals.getChildren().addAll(
                refundMoneyRow("Tiền cọc đã thu", preview.deposit(), "refund-total-normal"),
                refundMoneyRow("Số tiền hoàn cho khách (" + preview.refundPercent().stripTrailingZeros().toPlainString() + "%)", preview.refundAmount(), "refund-total-refund"),
                refundMoneyRow("Doanh thu giữ cọc", preview.retentionAmount(), "refund-total-retention")
        );

        Label warning = new Label(preview.retentionAmount().compareTo(BigDecimal.ZERO) > 0
                ? "Sau xác nhận: lưu phiếu hoàn, ghi nhận phần cọc giữ lại, hủy phòng và chuyển phòng về trống."
                : "Sau xác nhận: lưu phiếu hoàn, hủy phòng và chuyển phòng về trống.");
        warning.setWrapText(true);
        warning.getStyleClass().add("refund-voucher-note");
        body.getChildren().addAll(infoGrid, totals, warning);
        content.getChildren().addAll(header, body);

        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scroll.setPrefViewportWidth(660);
        scroll.setPrefViewportHeight(430);
        scroll.setMaxHeight(480);
        scroll.getStyleClass().add("refund-voucher-scroll");

        dialog.getDialogPane().setContent(scroll);
        ModalUtils.applyStylesheet(dialog.getDialogPane());
        dialog.getDialogPane().getStyleClass().add("refund-voucher-dialog");
        dialog.getDialogPane().setMinWidth(680);
        dialog.getDialogPane().setPrefWidth(720);
        dialog.initStyle(javafx.stage.StageStyle.TRANSPARENT);
        dialog.setOnShown(e -> {
            if (dialog.getDialogPane().getScene() != null) {
                dialog.getDialogPane().getScene().setFill(javafx.scene.paint.Color.TRANSPARENT);
            }
            Node ok = dialog.getDialogPane().lookupButton(okType);
            if (ok != null) {
                ok.getStyleClass().add("primary-button");
            }
            Node cancel = dialog.getDialogPane().lookupButton(cancelType);
            if (cancel != null) {
                cancel.getStyleClass().add("cancel-button");
            }
        });
        Optional<ButtonType> result = dialog.showAndWait();
        return result.isPresent() && result.get() == okType;
    }

    private String fmtDateTime(LocalDateTime value) {
        return value == null ? "—" : value.format(DTF_DATETIME_UI);
    }

    private VBox buildCancellationRetentionInvoiceSection(PendingDepositRowDto row, CancellationRefundPreview preview) {
        if (preview == null || preview.retentionAmount().compareTo(BigDecimal.ZERO) <= 0) {
            return null;
        }
        VBox section = new VBox(14);
        section.getStyleClass().add("refund-retention-invoice");

        HBox head = new HBox(12);
        head.setAlignment(Pos.CENTER_LEFT);
        VBox text = new VBox(3);
        Label title = refundSectionTitle("HÓA ĐƠN DOANH THU GIỮ CỌC");
        Label subtitle = new Label("Hóa đơn được lập riêng cho phần tiền cọc không hoàn, không cần phương thức thanh toán.");
        subtitle.setWrapText(true);
        subtitle.getStyleClass().add("refund-voucher-muted");
        text.getChildren().addAll(title, subtitle);
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Label amount = new Label(vndFormat.format(preview.retentionAmount()) + "đ");
        amount.getStyleClass().add("refund-invoice-amount");
        head.getChildren().addAll(text, spacer, amount);

        HBox infoGrid = new HBox(44);
        infoGrid.getChildren().addAll(
                buildRefundInfoColumn("THÔNG TIN PHIẾU ĐẶT",
                        "Mã phiếu đặt phòng", nz(row.getReservationId()),
                        "Mã chi tiết đặt phòng", nz(row.getReservationDetailId()),
                        "Khách đại diện", nz(row.getRepresentativeGuestName()).isBlank() ? "—" : nz(row.getRepresentativeGuestName()),
                        "Số điện thoại", nz(row.getRepresentativeGuestPhone()).isBlank() ? "—" : nz(row.getRepresentativeGuestPhone())),
                buildRefundInfoColumn("THÔNG TIN HÓA ĐƠN",
                        "Lý do", "Hủy phòng, chuyển phần cọc không hoàn thành doanh thu",
                        "Thời điểm hủy", preview.hoursBeforeCheckIn() + " giờ trước nhận phòng",
                        "Phòng", owner.displayRoomNameFromSection(row.getRoomId()),
                        "Loại phòng", owner.resolveRoomTypeNameForAvailableCardFromSection(row.getRoomId()))
        );

        VBox total = new VBox(0);
        total.getStyleClass().add("refund-voucher-total-box");
        total.getChildren().add(refundMoneyRow("Số tiền ghi nhận doanh thu", preview.retentionAmount(), "refund-total-retention"));
        section.getChildren().addAll(head, infoGrid, total);
        return section;
    }

    private VBox buildRefundInfoColumn(String title, String... labelValuePairs) {
        VBox column = new VBox(16);
        column.setMinWidth(330);
        HBox.setHgrow(column, Priority.ALWAYS);
        column.getChildren().add(refundSectionTitle(title));
        for (int i = 0; i + 1 < labelValuePairs.length; i += 2) {
            VBox pair = new VBox(4);
            Label label = new Label(labelValuePairs[i]);
            label.getStyleClass().add("refund-voucher-field-label");
            Label value = new Label(labelValuePairs[i + 1]);
            value.setWrapText(true);
            value.getStyleClass().add("refund-voucher-field-value");
            pair.getChildren().addAll(label, value);
            column.getChildren().add(pair);
        }
        return column;
    }

    private Label refundSectionTitle(String text) {
        Label label = new Label(text);
        label.getStyleClass().add("refund-voucher-section-title");
        return label;
    }

    private String refundPolicyToneClass(BigDecimal refundPercent) {
        BigDecimal percent = refundPercent != null ? refundPercent : BigDecimal.ZERO;
        if (percent.compareTo(new BigDecimal("100")) >= 0) {
            return "refund-policy-green";
        }
        if (percent.compareTo(new BigDecimal("50")) >= 0) {
            return "refund-policy-yellow";
        }
        return "refund-policy-red";
    }

    private HBox refundTableRow(boolean header, String room, String roomType, String detailId, String deposit) {
        HBox row = new HBox(16);
        row.getStyleClass().add(header ? "refund-voucher-table-header" : "refund-voucher-table-row");
        row.getChildren().addAll(
                refundTableCell(room, 1.1, header, Pos.CENTER_LEFT),
                refundTableCell(roomType, 1.35, header, Pos.CENTER_LEFT),
                refundTableCell(detailId, 1.15, header, Pos.CENTER_LEFT),
                refundTableCell(deposit, 1, header, Pos.CENTER_RIGHT)
        );
        return row;
    }

    private Label refundTableCell(String text, double widthFactor, boolean header, Pos alignment) {
        Label label = new Label(text != null ? text : "");
        label.setWrapText(true);
        label.setAlignment(alignment);
        label.setPrefWidth(170 * widthFactor);
        label.getStyleClass().add(header ? "refund-voucher-table-head-cell" : "refund-voucher-table-cell");
        return label;
    }

    private VBox refundDateBox(LocalDateTime value, String caption) {
        VBox box = new VBox(6);
        box.setAlignment(Pos.CENTER);
        box.getStyleClass().add("refund-date-card");
        Label date = new Label(value != null ? value.toLocalDate().format(DTF_DATE_UI) : "—");
        date.getStyleClass().add("refund-date-main");
        Label cap = new Label(caption);
        cap.getStyleClass().add("refund-date-caption");
        box.getChildren().addAll(date, cap);
        return box;
    }

    private HBox refundMoneyRow(String labelText, BigDecimal amount, String styleClass) {
        HBox row = new HBox(16);
        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().addAll("refund-money-row", styleClass);
        Label label = new Label(labelText);
        label.getStyleClass().add("refund-money-label");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Label value = new Label(vndFormat.format(amount != null ? amount : BigDecimal.ZERO) + "đ");
        value.getStyleClass().add("refund-money-value");
        row.getChildren().addAll(label, spacer, value);
        return row;
    }

    private String nz(String value) {
        return value == null || value.isBlank() ? "" : value.trim();
    }
}

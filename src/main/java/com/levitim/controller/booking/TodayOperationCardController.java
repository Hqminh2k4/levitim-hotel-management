package com.levitim.controller.booking;

import com.levitim.dto.booking.PendingDepositRowDto;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.time.LocalDateTime;

final class TodayOperationCardController {

    private final BookingController owner;

    TodayOperationCardController(BookingController owner) {
        this.owner = owner;
    }

    Node createTodayOperationCard(PendingDepositRowDto row, boolean checkinMode) {
        VBox card = new VBox(9);
        card.setPrefWidth(250);
        card.getStyleClass().add("walkin-box-card");
        card.getStyleClass().add(checkinMode ? "walkin-state--pending" : ("NoShow".equalsIgnoreCase(nz(row.getStatusReservationDetail())) ? "walkin-state--noshow" : "walkin-state--checkingout"));
        Label room = new Label(owner.displayRoomNameForRowFromSection(row));
        room.setStyle("-fx-font-size: 16px; -fx-font-weight: 900; -fx-text-fill: #0f172a;");
        Label guest = new Label("Khách: " + nz(row.getRepresentativeGuestName()));
        guest.setWrapText(true);
        guest.setStyle("-fx-font-size: 12px; -fx-text-fill: #334155; -fx-font-weight: 700;");
        boolean pendingNoShow = !checkinMode
                && "Pending".equalsIgnoreCase(nz(row.getStatusReservationDetail()))
                && owner.noShowEligibleAtFromSection(row) != null
                && !LocalDateTime.now().isBefore(owner.noShowEligibleAtFromSection(row));
        Label time = new Label(checkinMode
                ? "Nhận dự kiến: " + owner.formatDateTimeOrDashFromSection(row.getExpectedCheckIn())
                : pendingNoShow
                        ? "Quá hạn nhận: " + owner.formatDateTimeOrDashFromSection(row.getExpectedCheckIn())
                        : "Trả dự kiến: " + owner.formatDateTimeOrDashFromSection(row.getExpectedCheckOut()));
        time.setWrapText(true);
        time.setStyle("-fx-font-size: 12px; -fx-text-fill: #64748b;");
        Label slip = new Label("Mã CT: " + nz(row.getReservationDetailId()));
        slip.setStyle("-fx-font-size: 11px; -fx-text-fill: #64748b;");
        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);
        Node action;
        if (checkinMode) {
            action = owner.actionButtonFromSection("Nhận phòng", () -> owner.performPreBookedCheckInFromSection(row), "primary-btn");
        } else if ("NoShow".equalsIgnoreCase(nz(row.getStatusReservationDetail()))) {
            action = owner.actionButtonFromSection("Xuất hóa đơn", () -> owner.performIssueInvoiceFromSection(row), "booking-warn-btn");
        } else if (pendingNoShow) {
            action = owner.actionButtonFromSection("Vắng mặt", () -> owner.performNoShowFromSection(row), "booking-warn-btn");
        } else if ("CheckingOut".equalsIgnoreCase(nz(row.getStatusReservationDetail()))) {
            HBox actions = new HBox(8);
            actions.setAlignment(Pos.CENTER_RIGHT);
            Button surcharge = owner.actionButtonFromSection("Phụ thu", () -> owner.showDamageSurchargeDialogFromSection(row), "booking-neutral-btn");
            Button checkout = owner.actionButtonFromSection("Trả phòng", () -> owner.performCompleteCheckoutFromSection(row), "booking-danger-btn");
            checkout.setStyle("-fx-background-color: #ef4444; -fx-text-fill: white; -fx-border-color: #dc2626; -fx-border-radius: 8; -fx-background-radius: 8;");
            surcharge.setMaxWidth(Double.MAX_VALUE);
            checkout.setMaxWidth(Double.MAX_VALUE);
            HBox.setHgrow(surcharge, Priority.ALWAYS);
            HBox.setHgrow(checkout, Priority.ALWAYS);
            actions.getChildren().addAll(surcharge, checkout);
            action = actions;
        } else {
            action = owner.actionButtonFromSection("Kiểm tra phòng", () -> owner.performStartInspectionFromSection(row), "primary-btn");
        }
        if (action instanceof Button btn) {
            btn.setMaxWidth(Double.MAX_VALUE);
        }
        card.getChildren().addAll(room, guest, time, slip, spacer, action);
        return card;
    }

    private String nz(String value) {
        return value == null || value.isBlank() ? "" : value.trim();
    }
}

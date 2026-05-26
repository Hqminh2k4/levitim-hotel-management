package com.levitim.controller.booking;

import com.levitim.dto.booking.PendingDepositRowDto;
import com.levitim.dto.booking.ServiceUsageSummary;
import com.levitim.entities.Guest;
import com.levitim.services.ServiceException;
import com.levitim.utils.ModalUtils;
import javafx.event.ActionEvent;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

final class BookingListSectionController {

    private final BookingController owner;
    private StackPane detailOverlay;
    private Label overlayTitle;
    private VBox detailRowsBox;
    private Button addServiceButton;
    private Label detailReservationDetailId;
    private Label detailReservationId;
    private Label detailRoom;
    private Label detailBookingType;
    private Label detailStatus;
    private Label detailExpectedCheckIn;
    private Label detailExpectedCheckOut;
    private Label detailPrice;
    private Label detailRoomTotal;
    private Label detailDeposit;
    private PendingDepositRowDto pendingDetailRow;
    private VBox reservationListBox;

    BookingListSectionController(BookingController owner) {
        this.owner = owner;
    }

    void attachDetailOverlay(StackPane detailOverlay,
                             Label overlayTitle,
                             VBox detailRowsBox,
                             Button addServiceButton,
                             Label detailReservationDetailId,
                             Label detailReservationId,
                             Label detailRoom,
                             Label detailBookingType,
                             Label detailStatus,
                             Label detailExpectedCheckIn,
                             Label detailExpectedCheckOut,
                             Label detailPrice,
                             Label detailRoomTotal,
                             Label detailDeposit) {
        this.detailOverlay = detailOverlay;
        this.overlayTitle = overlayTitle;
        this.detailRowsBox = detailRowsBox;
        this.addServiceButton = addServiceButton;
        this.detailReservationDetailId = detailReservationDetailId;
        this.detailReservationId = detailReservationId;
        this.detailRoom = detailRoom;
        this.detailBookingType = detailBookingType;
        this.detailStatus = detailStatus;
        this.detailExpectedCheckIn = detailExpectedCheckIn;
        this.detailExpectedCheckOut = detailExpectedCheckOut;
        this.detailPrice = detailPrice;
        this.detailRoomTotal = detailRoomTotal;
        this.detailDeposit = detailDeposit;
    }

    void attachReservationList(VBox reservationListBox) {
        this.reservationListBox = reservationListBox;
    }

    void applyFilter(ActionEvent event) {
        owner.applyReservationFilterFromSection();
    }

    void refresh(ActionEvent event) {
        owner.refreshReservationListFromSection();
    }

    void rebuildReservationList(List<PendingDepositRowDto> visibleRows) {
        if (reservationListBox == null) {
            return;
        }
        reservationListBox.getChildren().clear();
        Map<String, List<PendingDepositRowDto>> grouped = visibleRows.stream()
                .filter(r -> "PreBooked".equalsIgnoreCase(nz(r.getBookingType())))
                .filter(r -> r.getReservationId() != null && !r.getReservationId().isBlank())
                .collect(Collectors.groupingBy(PendingDepositRowDto::getReservationId));
        if (grouped.isEmpty()) {
            reservationListBox.getChildren().add(owner.emptyStateFromSection("Không có phiếu đặt phòng phù hợp bộ lọc."));
            return;
        }
        grouped.entrySet().stream()
                .sorted(Map.Entry.comparingByKey(String.CASE_INSENSITIVE_ORDER))
                .forEach(entry -> reservationListBox.getChildren().add(createReservationListCard(entry.getKey(), entry.getValue())));
    }

    Node createReservationListCard(String reservationId, List<PendingDepositRowDto> details) {
        VBox card = new VBox(10);
        card.setStyle("-fx-background-color: white; -fx-background-radius: 14; -fx-border-color: #e2e8f0; -fx-border-radius: 14; -fx-padding: 16; -fx-effect: dropshadow(three-pass-box, rgba(15,23,42,0.06), 12, 0, 0, 3);");
        PendingDepositRowDto first = details.stream().findFirst().orElse(null);
        HBox header = new HBox(10);
        header.setAlignment(Pos.CENTER_LEFT);
        Label code = new Label(nz(reservationId));
        code.setStyle("-fx-font-size: 16px; -fx-font-weight: 900; -fx-text-fill: #0f172a;");
        Label status = new Label(summarizeReservationStatusForCard(details));
        status.setStyle("-fx-background-color: #eef2ff; -fx-background-radius: 999; -fx-padding: 4 10; -fx-text-fill: #4338ca; -fx-font-weight: 800; -fx-font-size: 11px;");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        header.getChildren().addAll(code, status, spacer);

        FlowPane chips = new FlowPane(8, 8);
        for (PendingDepositRowDto row : details.stream().sorted(Comparator.comparing(PendingDepositRowDto::getRoomId, Comparator.nullsLast(String::compareToIgnoreCase))).toList()) {
            Label chip = new Label(owner.displayRoomNameForRowFromSection(row) + " · " + owner.mapReservationStatusViFromSection(row.getStatusReservationDetail()));
            chip.setStyle("-fx-background-color: #f8fafc; -fx-border-color: #e2e8f0; -fx-border-radius: 999; -fx-background-radius: 999; -fx-padding: 5 10; -fx-text-fill: #334155; -fx-font-size: 12px; -fx-font-weight: 700;");
            chips.getChildren().add(chip);
        }

        Label meta = new Label("Khách: " + (first != null ? nz(first.getRepresentativeGuestName()) : "—")
                + "    Nhận: " + (first != null ? owner.formatDateTimeOrDashFromSection(first.getExpectedCheckIn()) : "—")
                + "    Trả: " + (first != null ? owner.formatDateTimeOrDashFromSection(first.getExpectedCheckOut()) : "—"));
        meta.setWrapText(true);
        meta.setStyle("-fx-text-fill: #64748b; -fx-font-size: 12px; -fx-font-weight: 600;");

        HBox actions = new HBox(8);
        actions.setAlignment(Pos.CENTER_RIGHT);
        Button detail = owner.actionButtonFromSection("Xem chi tiết", () -> showReservationDetailOverlay(reservationId), "booking-soft-btn");
        Button cancel = owner.actionButtonFromSection("Hủy đặt phòng", () -> owner.performCancelReservationFromSection(reservationId), "booking-danger-btn");
        boolean hasCheckedInOrLater = details.stream().anyMatch(r -> {
            String st = nz(r.getStatusReservationDetail());
            return "CheckedIn".equalsIgnoreCase(st) || "CheckingOut".equalsIgnoreCase(st) || "CheckedOut".equalsIgnoreCase(st);
        });
        boolean canCancelWhole = !hasCheckedInOrLater
                && details.stream().anyMatch(r -> "Pending".equalsIgnoreCase(nz(r.getStatusReservationDetail())));
        cancel.setDisable(!canCancelWhole);
        actions.getChildren().addAll(detail, cancel);
        card.getChildren().addAll(header, meta, chips, actions);
        return card;
    }

    String summarizeReservationStatusForCard(List<PendingDepositRowDto> details) {
        if (details == null || details.isEmpty()) {
            return "—";
        }
        List<String> statuses = details.stream()
                .map(r -> nz(r.getStatusReservationDetail()))
                .filter(s -> !s.isBlank())
                .distinct()
                .toList();
        if (statuses.size() == 1) {
            return owner.mapReservationStatusViFromSection(statuses.get(0));
        }
        return "Đang xử lý";
    }

    void showBookingDetail(PendingDepositRowDto row) {
        if (row == null) {
            return;
        }
        if (detailOverlay != null) {
            pendingDetailRow = row;
            setDetailValue(detailReservationDetailId, row.getReservationDetailId());
            setDetailValue(detailReservationId, row.getReservationId());
            setDetailValue(detailRoom, owner.displayRoomNameForRowFromSection(row));
            setDetailValue(detailBookingType, "WalkIn".equalsIgnoreCase(row.getBookingType()) ? "Khách vãng lai" : "Khách đặt trước");
            setDetailValue(detailStatus, owner.mapReservationStatusViFromSection(row.getStatusReservationDetail()));
            setDetailValue(detailExpectedCheckIn, owner.formatDateTimeOrDashFromSection(row.getExpectedCheckIn()));
            setDetailValue(detailExpectedCheckOut, owner.formatDateTimeOrDashFromSection(row.getExpectedCheckOut()));
            setDetailValue(detailPrice, owner.formatMoneyOrDashFromSection(row.getActualRentalPrice()));
            setDetailValue(detailRoomTotal, owner.formatMoneyOrDashFromSection(row.getTotalRoomCharge()));
            setDetailValue(detailDeposit, owner.formatMoneyOrDashFromSection(row.getTotalDepositCollected()));
            boolean canAddSvc = "CheckedIn".equals(row.getStatusReservationDetail());
            if (addServiceButton != null) {
                addServiceButton.setVisible(canAddSvc);
                addServiceButton.setManaged(canAddSvc);
            }
            if (overlayTitle != null) {
                overlayTitle.setText("CHI TIẾT PHÒNG " + owner.displayRoomNameForRowFromSection(row));
            }
            if (detailRowsBox != null) {
                detailRowsBox.getChildren().clear();
                detailRowsBox.getChildren().add(createReservationDetailLine(row));
                detailRowsBox.getChildren().add(createGuestsInRoomNode(row));
            }
            detailOverlay.setVisible(true);
            detailOverlay.toFront();
            return;
        }
        String msg = """
                Mã chi tiết: %s
                Mã đặt: %s
                Phòng: %s
                Loại: %s
                Trạng thái: %s
                Nhận dự kiến: %s
                Trả dự kiến: %s
                Giá thuê: %s
                Tổng tiền phòng: %s
                Cọc đã ghi nhận: %s
                """.formatted(
                nz(row.getReservationDetailId()),
                nz(row.getReservationId()),
                owner.displayRoomNameForRowFromSection(row),
                "WalkIn".equalsIgnoreCase(row.getBookingType()) ? "Khách vãng lai" : "Khách đặt trước",
                owner.mapReservationStatusViFromSection(row.getStatusReservationDetail()),
                owner.formatDateTimeOrDashFromSection(row.getExpectedCheckIn()),
                owner.formatDateTimeOrDashFromSection(row.getExpectedCheckOut()),
                owner.formatMoneyOrDashFromSection(row.getActualRentalPrice()),
                owner.formatMoneyOrDashFromSection(row.getTotalRoomCharge()),
                owner.formatMoneyOrDashFromSection(row.getTotalDepositCollected())
        );
        ModalUtils.showInfo("Chi tiết đặt phòng", msg);
    }

    void showReservationDetailOverlay(String reservationId) {
        if (detailOverlay == null || reservationId == null || reservationId.isBlank()) {
            return;
        }
        List<PendingDepositRowDto> details = owner.loadedRowsForSection().stream()
                .filter(r -> reservationId.equalsIgnoreCase(nz(r.getReservationId())))
                .sorted(Comparator.comparing(PendingDepositRowDto::getRoomId, Comparator.nullsLast(String::compareToIgnoreCase)))
                .toList();
        if (details.isEmpty()) {
            ModalUtils.showError("Chi tiết đặt phòng", "Không tìm thấy chi tiết của phiếu " + reservationId + ".");
            return;
        }
        PendingDepositRowDto first = details.get(0);
        pendingDetailRow = first;
        setDetailValue(detailReservationDetailId, details.size() + " phòng");
        setDetailValue(detailReservationId, reservationId);
        setDetailValue(detailRoom, details.stream().map(owner::displayRoomNameForRowFromSection).collect(Collectors.joining(", ")));
        setDetailValue(detailBookingType, "WalkIn".equalsIgnoreCase(first.getBookingType()) ? "Khách vãng lai" : "Khách đặt trước");
        setDetailValue(detailStatus, summarizeReservationStatuses(details));
        setDetailValue(detailExpectedCheckIn, owner.formatDateTimeOrDashFromSection(first.getExpectedCheckIn()));
        setDetailValue(detailExpectedCheckOut, owner.formatDateTimeOrDashFromSection(first.getExpectedCheckOut()));
        BigDecimal totalPrice = details.stream()
                .map(PendingDepositRowDto::getActualRentalPrice)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalRoomCharge = details.stream()
                .map(PendingDepositRowDto::getTotalRoomCharge)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalDeposit = details.stream()
                .map(PendingDepositRowDto::getTotalDepositCollected)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        setDetailValue(detailPrice, owner.formatMoneyOrDashFromSection(totalPrice));
        setDetailValue(detailRoomTotal, owner.formatMoneyOrDashFromSection(totalRoomCharge));
        setDetailValue(detailDeposit, owner.formatMoneyOrDashFromSection(totalDeposit));
        if (overlayTitle != null) {
            overlayTitle.setText("CHI TIẾT PHIẾU ĐẶT PHÒNG " + reservationId);
        }
        if (addServiceButton != null) {
            addServiceButton.setVisible(false);
            addServiceButton.setManaged(false);
        }
        if (detailRowsBox != null) {
            detailRowsBox.getChildren().clear();
            for (PendingDepositRowDto detail : details) {
                detailRowsBox.getChildren().add(createReservationDetailLine(detail));
                detailRowsBox.getChildren().add(createGuestsInRoomNode(detail));
            }
        }
        detailOverlay.setVisible(true);
        detailOverlay.toFront();
    }

    void closeDetailOverlay(ActionEvent event) {
        pendingDetailRow = null;
        if (detailRowsBox != null) {
            detailRowsBox.getChildren().clear();
        }
        if (addServiceButton != null) {
            addServiceButton.setVisible(false);
            addServiceButton.setManaged(false);
        }
        if (detailOverlay != null) {
            detailOverlay.setVisible(false);
        }
    }

    void addServiceFromDetail(ActionEvent event) {
        if (pendingDetailRow == null) {
            return;
        }
        PendingDepositRowDto row = pendingDetailRow;
        if (detailOverlay != null) {
            detailOverlay.setVisible(false);
        }
        owner.openServiceOrderFromSection(row);
    }

    private String summarizeReservationStatuses(List<PendingDepositRowDto> details) {
        return details.stream()
                .map(r -> owner.mapReservationStatusViFromSection(r.getStatusReservationDetail()))
                .distinct()
                .collect(Collectors.joining(", "));
    }

    private Node createReservationDetailLine(PendingDepositRowDto row) {
        VBox line = new VBox(8);
        line.setStyle("-fx-background-color: #f8fafc; -fx-border-color: #e2e8f0; -fx-border-radius: 12; -fx-background-radius: 12; -fx-padding: 12 14;");
        HBox top = new HBox(10);
        top.setAlignment(Pos.CENTER_LEFT);
        Label room = new Label(owner.displayRoomNameForRowFromSection(row));
        room.setStyle("-fx-font-size: 14px; -fx-font-weight: 900; -fx-text-fill: #0f172a;");
        Label status = new Label(owner.mapReservationStatusViFromSection(row.getStatusReservationDetail()));
        status.setStyle("-fx-background-color: #eef2ff; -fx-background-radius: 999; -fx-padding: 3 9; -fx-text-fill: #4338ca; -fx-font-weight: 800; -fx-font-size: 11px;");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        top.getChildren().addAll(room, status, spacer);

        Label meta = new Label("Mã chi tiết: " + nz(row.getReservationDetailId())
                + "    Nhận: " + owner.formatDateTimeOrDashFromSection(row.getExpectedCheckIn())
                + "    Trả: " + owner.formatDateTimeOrDashFromSection(row.getExpectedCheckOut())
                + "    Giá: " + owner.formatMoneyOrDashFromSection(row.getActualRentalPrice())
                + "    Tổng: " + owner.formatMoneyOrDashFromSection(row.getTotalRoomCharge())
                + "    Cọc: " + owner.formatMoneyOrDashFromSection(row.getTotalDepositCollected()));
        meta.setWrapText(true);
        meta.setStyle("-fx-text-fill: #475569; -fx-font-size: 12px; -fx-font-weight: 600;");

        HBox actions = new HBox(8);
        actions.setAlignment(Pos.CENTER_RIGHT);
        if ("CheckedIn".equalsIgnoreCase(nz(row.getStatusReservationDetail()))) {
            Button service = owner.actionButtonFromSection("Thêm dịch vụ", () -> {
                closeDetailOverlay(null);
                owner.openServiceOrderFromSection(row);
            }, "booking-soft-btn");
            actions.getChildren().add(service);
        }
        Button change = owner.actionButtonFromSection("Đổi phòng", () -> {
            closeDetailOverlay(null);
            owner.promptChangeRoomFromSection(row);
        }, "booking-neutral-btn");
        Button cancel = owner.actionButtonFromSection("Hủy phòng", () -> {
            closeDetailOverlay(null);
            owner.performCancelPendingFromSection(row);
        }, "booking-danger-btn");
        String detailStatus = nz(row.getStatusReservationDetail());
        boolean canBeforeCheckin = "Pending".equalsIgnoreCase(detailStatus)
                && (row.getExpectedCheckIn() == null || LocalDateTime.now().isBefore(row.getExpectedCheckIn()));
        boolean canChangeRoom = canBeforeCheckin || "CheckedIn".equalsIgnoreCase(detailStatus);
        change.setDisable(!canChangeRoom);
        cancel.setDisable(!canBeforeCheckin);
        actions.getChildren().addAll(change, cancel);
        line.getChildren().addAll(top, meta, createServiceUsageList(row), actions);
        return line;
    }

    private Node createServiceUsageList(PendingDepositRowDto row) {
        VBox box = new VBox(6);
        box.setStyle("-fx-background-color: #ffffff; -fx-border-color: #e5e7eb; -fx-border-radius: 10; -fx-background-radius: 10; -fx-padding: 10 12;");

        Label title = new Label("Dịch vụ đã gọi");
        title.setStyle("-fx-text-fill: #526dff; -fx-font-size: 12px; -fx-font-weight: 900;");
        box.getChildren().add(title);

        List<ServiceUsageSummary> usages;
        try {
            usages = owner.listServiceUsagesForDetailFromSection(row.getReservationDetailId());
        } catch (ServiceException e) {
            Label err = new Label(e.getMessage());
            err.setWrapText(true);
            err.setStyle("-fx-text-fill: #ef4444; -fx-font-size: 11px; -fx-font-weight: 700;");
            box.getChildren().add(err);
            return box;
        }

        if (usages.isEmpty()) {
            Label empty = new Label("Chưa ghi nhận dịch vụ.");
            empty.setStyle("-fx-text-fill: #94a3b8; -fx-font-size: 11px; -fx-font-weight: 700;");
            box.getChildren().add(empty);
            return box;
        }

        for (ServiceUsageSummary usage : usages) {
            HBox item = new HBox(10);
            item.setAlignment(Pos.CENTER_LEFT);
            Label name = new Label(nz(usage.serviceName()) + " x" + usage.quantity());
            name.setWrapText(true);
            name.setStyle("-fx-text-fill: #0f172a; -fx-font-size: 12px; -fx-font-weight: 800;");
            HBox.setHgrow(name, Priority.ALWAYS);
            Label time = new Label(owner.formatDateTimeOrDashFromSection(usage.usageTime()));
            time.setStyle("-fx-text-fill: #94a3b8; -fx-font-size: 11px; -fx-font-weight: 700;");
            Label amount = new Label(owner.formatMoneyOrDashFromSection(usage.totalAmount()));
            amount.setStyle("-fx-text-fill: #0f172a; -fx-font-size: 12px; -fx-font-weight: 900;");
            item.getChildren().addAll(name, time, amount);
            box.getChildren().add(item);
        }
        return box;
    }

    private Node createGuestsInRoomNode(PendingDepositRowDto row) {
        VBox box = new VBox(6);
        box.setStyle("-fx-background-color: #f8fafc; -fx-border-color: #e2e8f0; -fx-border-radius: 10; -fx-background-radius: 10; -fx-padding: 10 12;");
        Label title = new Label("Khách trong phòng " + owner.displayRoomNameForRowFromSection(row));
        title.setStyle("-fx-text-fill: #334155; -fx-font-size: 12px; -fx-font-weight: 900;");
        box.getChildren().add(title);
        try {
            List<Guest> guests = owner.listGuestsForDetailFromSection(row.getReservationDetailId());
            if (guests.isEmpty()) {
                Label empty = new Label("Chưa ghi nhận khách cụ thể cho phòng này.");
                empty.setStyle("-fx-text-fill: #64748b; -fx-font-size: 12px;");
                box.getChildren().add(empty);
            } else {
                for (Guest guest : guests) {
                    Label line = new Label(nz(guest.getFullName())
                            + " · CCCD/Hộ chiếu: " + nz(guest.getIdentityCard())
                            + " · SĐT: " + nz(guest.getPhone()));
                    line.setWrapText(true);
                    line.setStyle("-fx-text-fill: #0f172a; -fx-font-size: 12px; -fx-font-weight: 700;");
                    box.getChildren().add(line);
                }
            }
        } catch (ServiceException ex) {
            Label err = new Label(ex.getMessage());
            err.setWrapText(true);
            err.setStyle("-fx-text-fill: #dc2626; -fx-font-size: 12px;");
            box.getChildren().add(err);
        }
        return box;
    }

    private void setDetailValue(Label target, String value) {
        if (target != null) {
            target.setText(value == null || value.isBlank() ? "—" : value.trim());
        }
    }

    private String nz(String value) {
        return value == null || value.isBlank() ? "" : value.trim();
    }
}

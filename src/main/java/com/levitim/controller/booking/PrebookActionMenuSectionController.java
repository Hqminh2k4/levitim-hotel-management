package com.levitim.controller.booking;

import com.levitim.dto.booking.PendingDepositRowDto;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.MenuItem;

final class PrebookActionMenuSectionController {

    private final BookingController owner;

    PrebookActionMenuSectionController(BookingController owner) {
        this.owner = owner;
    }

    void fill(ContextMenu menu, PendingDepositRowDto row) {
        menu.getItems().clear();
        if (row == null) {
            return;
        }
        String norm = owner.normalizeReservationDetailStatusFromSection(row.getStatusReservationDetail());
        switch (norm) {
            case "ChoNhanPhong" -> {
                menu.getItems().add(menuItem("Nhận phòng", () -> owner.performPreBookedCheckInFromSection(row)));
                menu.getItems().add(menuItem("Đổi phòng", () -> owner.promptChangeRoomFromSection(row)));
                menu.getItems().add(menuItem("Hủy phòng", () -> owner.performCancelPendingFromSection(row)));
                menu.getItems().add(menuItem("Vắng mặt", () -> owner.performNoShowFromSection(row)));
                menu.getItems().add(menuItem("Xem chi tiết", () -> owner.showBookingDetailFromSection(row)));
            }
            case "DangLuuTru" -> {
                menu.getItems().add(menuItem("Thêm dịch vụ", () -> owner.openServiceOrderFromSection(row)));
                if (!owner.isShortHourlyWalkinFromSection(row)) {
                    menu.getItems().add(menuItem("Đổi phòng", () -> owner.promptChangeRoomFromSection(row)));
                }
                menu.getItems().add(menuItem("Kiểm tra phòng", () -> owner.performStartInspectionFromSection(row)));
                menu.getItems().add(menuItem("Xem chi tiết", () -> owner.showBookingDetailFromSection(row)));
            }
            case "DangKiemTraPhong" -> {
                menu.getItems().add(menuItem("Trả phòng", () -> owner.performCompleteCheckoutFromSection(row)));
                menu.getItems().add(menuItem("Phụ thu", () -> owner.showDamageSurchargeDialogFromSection(row)));
            }
            case "DaTraPhong" -> {
                menu.getItems().add(menuItem("Xem chi tiết", () -> owner.showBookingDetailFromSection(row)));
                MenuItem pay = new MenuItem("Thanh toán");
                boolean ready = owner.safePaymentReadyFromSection(row.getReservationId());
                pay.setDisable(!ready);
                if (!ready) {
                    pay.setStyle("-fx-opacity: 0.55;");
                }
                pay.setOnAction(ev -> owner.performIssueInvoiceFromSection(row));
                menu.getItems().add(pay);
            }
            case "DaHuy", "VangMat" -> menu.getItems().add(menuItem("Xem chi tiết", () -> owner.showBookingDetailFromSection(row)));
            default -> menu.getItems().add(menuItem("Xem chi tiết", () -> owner.showBookingDetailFromSection(row)));
        }
    }

    private MenuItem menuItem(String title, Runnable action) {
        MenuItem item = new MenuItem(title);
        item.setOnAction(e -> action.run());
        return item;
    }
}

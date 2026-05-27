package com.levitim.controller.booking;

import com.levitim.controller.shell.MainShellController;
import com.levitim.dto.booking.ReservationGuestRoleAssignment;
import com.levitim.entities.Guest;
import com.levitim.services.ServiceException;
import com.levitim.utils.BookingGuestPickerContext;
import com.levitim.utils.ModalUtils;
import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

final class BookingGuestSectionController {

    private final BookingController owner;
    private final List<ModalGuestRow> modalGuestRows = new ArrayList<>();
    private VBox rowsBox;
    private Label statusLabel;
    private TextField searchField;
    private Guest modalSelectedGuest;
    private boolean suppressLeaderCascade;

    BookingGuestSectionController(BookingController owner) {
        this.owner = owner;
    }

    void attach(VBox rowsBox, Label statusLabel, TextField searchField) {
        this.rowsBox = rowsBox;
        this.statusLabel = statusLabel;
        this.searchField = searchField;
    }

    void handleCheckCustomer(ActionEvent event) {
        String keyword = searchField != null ? searchField.getText() : null;
        if (keyword == null || keyword.trim().isBlank()) {
            ModalUtils.showError("Tra cứu khách", "Nhập SĐT hoặc CCCD để tra cứu.");
            return;
        }
        try {
            List<Guest> guests = owner.searchGuestsFromSection(keyword.trim(), 20);
            if (guests.isEmpty()) {
                modalSelectedGuest = null;
                if (statusLabel != null) {
                    statusLabel.setText("Không tìm thấy khách khớp SĐT/CCCD.");
                }
                return;
            }
            Guest best = guests.stream()
                    .filter(g -> keyword.trim().equalsIgnoreCase(nz(g.getPhone()))
                            || keyword.trim().equalsIgnoreCase(nz(g.getIdentityCard())))
                    .findFirst()
                    .orElse(guests.get(0));
            if (best.getGuestId() == null || best.getGuestId().isBlank()) {
                ModalUtils.showError("Tra cứu khách", "Khách tìm được chưa có mã trong hệ thống — lưu hồ sơ khách trước khi thêm vào phiếu.");
                return;
            }
            if (isGuestAlreadyOnList(best)) {
                if (statusLabel != null) {
                    statusLabel.setText("Khách đã có trong danh sách trên phiếu.");
                }
                owner.scrollNewBookingModalToCustomerSectionFromSection();
                return;
            }
            addModalGuestRow(modalGuestRows.isEmpty(), best);
            ensureExactlyOneRepresentative();
            refreshLeaderGuestForReceipt();
            owner.updateModalGuestCountFromSection();
            if (statusLabel != null) {
                statusLabel.setText("Đã thêm khách: " + nz(best.getFullName()));
            }
            owner.scrollNewBookingModalToCustomerSectionFromSection();
        } catch (ServiceException ex) {
            ModalUtils.showError("Tra cứu khách", ex.getMessage());
        }
    }

    void clear() {
        modalGuestRows.clear();
        modalSelectedGuest = null;
        if (rowsBox != null) {
            rowsBox.getChildren().clear();
        }
        owner.updateModalGuestCountFromSection();
    }

    int guestCount() {
        return modalGuestRows.size();
    }

    String validateGuestRowsForBooking() {
        if (rowsBox == null || modalGuestRows.isEmpty()) {
            return "Thêm ít nhất một khách trên phiếu.";
        }
        long leaders = modalGuestRows.stream().filter(r -> r.chkRep.isSelected()).count();
        if (leaders != 1) {
            return "Chọn đúng một khách đại diện (ô «Đại diện»).";
        }
        for (ModalGuestRow r : modalGuestRows) {
            if (r.guestId == null || r.guestId.isBlank()) {
                return "Mỗi khách phải được chọn từ tra cứu hoặc module Khách hàng (có mã khách).";
            }
            if (r.tfName.getText() == null || r.tfName.getText().isBlank()) {
                return "Thiếu họ tên trên một dòng khách — kiểm tra dữ liệu khách hàng.";
            }
            if (r.tfCccd.getText() == null || r.tfCccd.getText().isBlank()) {
                return "Thiếu CCCD / hộ chiếu trên một dòng khách — cập nhật hồ sơ khách trước.";
            }
            if (r.tfPhone.getText() == null || r.tfPhone.getText().isBlank()) {
                return "Thiếu SĐT trên một dòng khách — cập nhật hồ sơ khách trước.";
            }
        }
        ModalGuestRow representative = modalGuestRows.stream()
                .filter(r -> r.chkRep.isSelected())
                .findFirst()
                .orElse(null);
        if (representative == null || representativeEmail(representative).isBlank()) {
            return "Khách đại diện phải có email trong hồ sơ để gửi QR cọc/chứng từ.";
        }
        return null;
    }

    List<ReservationGuestRoleAssignment> snapshotReservationGuestAssignments() throws ServiceException {
        List<ReservationGuestRoleAssignment> assigns = new ArrayList<>();
        for (ModalGuestRow row : modalGuestRows) {
            String guestId = resolveGuestIdForRow(row);
            assigns.add(new ReservationGuestRoleAssignment(guestId, row.chkRep.isSelected()));
        }
        return List.copyOf(assigns);
    }

    void refreshLeaderGuestForReceipt() {
        modalGuestRows.stream().filter(r -> r.chkRep.isSelected()).findFirst().ifPresentOrElse(r -> {
            try {
                if (r.guestId != null && !r.guestId.isBlank()) {
                    modalSelectedGuest = owner.findGuestByIdFromSection(r.guestId).orElse(buildGuestFromRow(r));
                } else {
                    modalSelectedGuest = buildGuestFromRow(r);
                }
            } catch (ServiceException e) {
                modalSelectedGuest = buildGuestFromRow(r);
            }
        }, () -> modalSelectedGuest = null);
    }

    Guest snapshotRepresentativeGuest() {
        Guest source = modalSelectedGuest;
        if (source == null) {
            return null;
        }
        Guest guest = new Guest();
        guest.setGuestId(source.getGuestId());
        guest.setFullName(source.getFullName());
        guest.setIdentityCard(source.getIdentityCard());
        guest.setPhone(source.getPhone());
        guest.setEmail(source.getEmail());
        guest.setGuestAddress(source.getGuestAddress());
        guest.setGender(source.getGender());
        guest.setDateOfBirth(source.getDateOfBirth());
        guest.setNationality(source.getNationality());
        return guest;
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
        List<Guest> withId = guests.stream()
                .filter(g -> g.getGuestId() != null && !g.getGuestId().isBlank())
                .toList();
        if (withId.isEmpty()) {
            if (statusLabel != null) {
                statusLabel.setText("Các khách đã chọn thiếu mã hệ thống — không thể thêm vào phiếu.");
            }
            return;
        }
        Guest first = withId.get(0);
        if (searchField != null) {
            searchField.setText(nz(first.getPhone()));
        }
        int added = 0;
        for (Guest guest : withId) {
            if (!isGuestAlreadyOnList(guest)) {
                addModalGuestRow(false, guest);
                added++;
            }
        }
        ensureExactlyOneRepresentative();
        refreshLeaderGuestForReceipt();
        owner.updateModalGuestCountFromSection();
        if (statusLabel != null) {
            statusLabel.setText(added > 0
                    ? "Đã thêm " + added + " khách từ danh sách."
                    : "Các khách đã chọn đều có trên phiếu.");
        }
        owner.scrollNewBookingModalToCustomerSectionFromSection();
        if (withId.size() > 1) {
            String extra = withId.subList(1, withId.size()).stream()
                    .map(Guest::getFullName)
                    .filter(Objects::nonNull)
                    .map(String::trim)
                    .filter(s -> !s.isEmpty())
                    .collect(Collectors.joining(", "));
            if (!extra.isEmpty()) {
                owner.appendSelectedGuestNoteFromSection("Thành viên kèm: " + extra);
            }
        }
        owner.restoreNewBookingOverlayFromSection();
    }

    private void addModalGuestRow(boolean leader, Guest fromDb) {
        if (rowsBox == null || fromDb == null) {
            return;
        }
        ModalGuestRow row = new ModalGuestRow(leader, fromDb);
        modalGuestRows.add(row);
        rowsBox.getChildren().add(row.root);
    }

    private boolean isGuestAlreadyOnList(Guest guest) {
        if (guest == null || guest.getGuestId() == null || guest.getGuestId().isBlank()) {
            return false;
        }
        for (ModalGuestRow row : modalGuestRows) {
            if (guest.getGuestId().equals(row.guestId)) {
                return true;
            }
        }
        return false;
    }

    private void ensureExactlyOneRepresentative() {
        if (modalGuestRows.isEmpty()) {
            return;
        }
        List<ModalGuestRow> leaders = modalGuestRows.stream().filter(r -> r.chkRep.isSelected()).toList();
        if (leaders.isEmpty()) {
            suppressLeaderCascade = true;
            try {
                modalGuestRows.get(0).chkRep.setSelected(true);
            } finally {
                suppressLeaderCascade = false;
            }
            return;
        }
        if (leaders.size() > 1) {
            suppressLeaderCascade = true;
            try {
                for (int i = 1; i < leaders.size(); i++) {
                    leaders.get(i).chkRep.setSelected(false);
                }
            } finally {
                suppressLeaderCascade = false;
            }
        }
    }

    private String resolveGuestIdForRow(ModalGuestRow row) throws ServiceException {
        if (row.guestId != null && !row.guestId.isBlank()) {
            return row.guestId.trim();
        }
        throw new ServiceException("Khách trên phiếu phải có mã trong hệ thống — không tạo khách mới từ modal đặt phòng.");
    }

    private Guest buildGuestFromRow(ModalGuestRow row) {
        Guest guest = new Guest();
        guest.setGuestId(row.guestId);
        guest.setFullName(row.tfName.getText() != null ? row.tfName.getText().trim() : "");
        guest.setIdentityCard(row.tfCccd.getText() != null ? row.tfCccd.getText().trim() : "");
        guest.setPhone(row.tfPhone.getText() != null ? row.tfPhone.getText().trim() : "");
        guest.setEmail(null);
        guest.setNationality(row.tfNat.getText() != null && !row.tfNat.getText().isBlank() ? row.tfNat.getText().trim() : "Việt Nam");
        return guest;
    }

    private String representativeEmail(ModalGuestRow row) {
        if (row == null || row.guestId == null || row.guestId.isBlank()) {
            return "";
        }
        try {
            return owner.findGuestByIdFromSection(row.guestId)
                    .map(Guest::getEmail)
                    .map(String::trim)
                    .orElse("");
        } catch (ServiceException ignored) {
            return "";
        }
    }

    private final class ModalGuestRow {
        final CheckBox chkRep = new CheckBox("Đại diện");
        final TextField tfName = new TextField();
        final TextField tfCccd = new TextField();
        final TextField tfPhone = new TextField();
        final TextField tfNat = new TextField();
        final Button btnRemove = new Button("Xóa");
        final HBox root = new HBox(10);
        String guestId;

        ModalGuestRow(boolean leader, Guest fromDb) {
            root.getStyleClass().add("booking-modal-guest-row");
            root.setAlignment(Pos.CENTER_LEFT);
            chkRep.getStyleClass().add("booking-guest-rep-check");
            tfName.setPromptText("Họ và tên");
            tfCccd.setPromptText("CCCD / Passport");
            tfPhone.setPromptText("SĐT");
            tfNat.setPromptText("Quốc tịch");
            tfName.setPrefWidth(170);
            tfCccd.setPrefWidth(130);
            tfPhone.setPrefWidth(120);
            tfNat.setPrefWidth(110);
            tfName.getStyleClass().add("modern-input");
            tfCccd.getStyleClass().add("modern-input");
            tfPhone.getStyleClass().add("modern-input");
            tfNat.getStyleClass().add("modern-input");
            btnRemove.getStyleClass().add("booking-danger-btn");
            btnRemove.setMinWidth(56);
            HBox.setHgrow(tfName, Priority.ALWAYS);
            for (TextField tf : List.of(tfName, tfCccd, tfPhone, tfNat)) {
                tf.setEditable(false);
                tf.setFocusTraversable(false);
                tf.getStyleClass().add("booking-modal-guest-readonly");
            }

            guestId = fromDb.getGuestId();
            tfName.setText(nz(fromDb.getFullName()));
            tfCccd.setText(nz(fromDb.getIdentityCard()));
            tfPhone.setText(nz(fromDb.getPhone()));
            tfNat.setText(nz(fromDb.getNationality()).isEmpty() ? "Việt Nam" : fromDb.getNationality());
            chkRep.setSelected(leader);
            chkRep.selectedProperty().addListener((obs, was, now) -> {
                if (suppressLeaderCascade) {
                    return;
                }
                if (Boolean.TRUE.equals(now)) {
                    suppressLeaderCascade = true;
                    try {
                        for (ModalGuestRow other : modalGuestRows) {
                            if (other != this) {
                                other.chkRep.setSelected(false);
                            }
                        }
                    } finally {
                        suppressLeaderCascade = false;
                    }
                } else {
                    Platform.runLater(() -> {
                        if (suppressLeaderCascade) {
                            return;
                        }
                        if (modalGuestRows.stream().noneMatch(x -> x.chkRep.isSelected()) && !modalGuestRows.isEmpty()) {
                            suppressLeaderCascade = true;
                            try {
                                modalGuestRows.get(0).chkRep.setSelected(true);
                            } finally {
                                suppressLeaderCascade = false;
                            }
                        }
                    });
                }
            });
            btnRemove.setOnAction(e -> removeThisRow());
            root.getChildren().addAll(chkRep, tfName, tfCccd, tfPhone, tfNat, btnRemove);
        }

        void removeThisRow() {
            modalGuestRows.remove(this);
            if (rowsBox != null) {
                rowsBox.getChildren().remove(root);
            }
            if (!modalGuestRows.isEmpty() && modalGuestRows.stream().noneMatch(x -> x.chkRep.isSelected())) {
                suppressLeaderCascade = true;
                try {
                    modalGuestRows.get(0).chkRep.setSelected(true);
                } finally {
                    suppressLeaderCascade = false;
                }
            }
            refreshLeaderGuestForReceipt();
            owner.updateModalGuestCountFromSection();
        }
    }

    private static String nz(String value) {
        return value != null ? value : "";
    }
}

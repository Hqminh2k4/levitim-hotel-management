package com.levitim.controller.booking;

import com.levitim.controller.shell.MainShellController;
import com.levitim.dto.booking.PendingDepositRowDto;
import com.levitim.dto.booking.RoomTypeSummaryDto;
import com.levitim.dto.booking.ServiceOrderLine;
import com.levitim.entities.ExtraService;
import com.levitim.entities.Guest;
import com.levitim.services.ServiceException;
import com.levitim.utils.BookingGuestPickerContext;
import com.levitim.utils.ModalUtils;
import com.levitim.utils.PersonalInfoValidator;
import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Spinner;
import javafx.scene.control.SpinnerValueFactory;
import javafx.scene.control.TextField;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

final class StayServiceSectionController {

    private final BookingController owner;
    private final NumberFormat vndFormat = NumberFormat.getNumberInstance(Locale.forLanguageTag("vi-VN"));
    private final List<ServiceOrderUiBinding> bindings = new ArrayList<>();
    private StackPane overlay;
    private Label titleLabel;
    private Label bookingRefLabel;
    private Label totalLabel;
    private VBox itemsBox;
    @SuppressWarnings("unused")
    private Button addFromDetailButton;
    private PendingDepositRowDto targetRow;
    private PendingDepositRowDto pendingStayGuestRow;
    private TextField staySearch;
    private ComboBox<String> stayRoomType;
    private ComboBox<String> stayBookingType;
    private FlowPane stayRooms;

    private record ServiceOrderUiBinding(ExtraService service, Spinner<Integer> qtySpinner, Label lineTotalLabel) {
    }

    StayServiceSectionController(BookingController owner) {
        this.owner = owner;
    }

    void attach(StackPane overlay,
                Label titleLabel,
                Label bookingRefLabel,
                Label totalLabel,
                VBox itemsBox,
                Button addFromDetailButton) {
        this.overlay = overlay;
        this.titleLabel = titleLabel;
        this.bookingRefLabel = bookingRefLabel;
        this.totalLabel = totalLabel;
        this.itemsBox = itemsBox;
        this.addFromDetailButton = addFromDetailButton;
    }

    void attachStayRooms(TextField staySearch,
                         ComboBox<String> stayRoomType,
                         ComboBox<String> stayBookingType,
                         FlowPane stayRooms) {
        this.staySearch = staySearch;
        this.stayRoomType = stayRoomType;
        this.stayBookingType = stayBookingType;
        this.stayRooms = stayRooms;
    }

    void populateStayServiceFilterCombos() {
        populateRoomTypeCombo(stayRoomType);
        populateBookingTypeCombo(stayBookingType);
        addStayFilterListener(staySearch, stayRoomType, stayBookingType, () -> rebuildStayServiceRooms(owner.loadedRowsForSection()));
    }

    void applyFilter(ActionEvent event) {
        owner.rebuildStayServiceFromSection();
    }

    void rebuildStayServiceRooms(List<PendingDepositRowDto> source) {
        if (stayRooms == null) {
            return;
        }
        stayRooms.getChildren().clear();
        source.stream()
                .filter(owner::isCheckedInRowFromSection)
                .filter(this::matchesStayFilters)
                .sorted(Comparator.comparing(PendingDepositRowDto::getExpectedCheckOut, Comparator.nullsLast(Comparator.naturalOrder())))
                .forEach(r -> stayRooms.getChildren().add(owner.createStayServiceCardFromSection(r)));
        if (stayRooms.getChildren().isEmpty()) {
            stayRooms.getChildren().add(owner.emptyStateFromSection("Chưa có phòng đang lưu trú phù hợp bộ lọc."));
        }
    }

    Node createStayServiceCard(PendingDepositRowDto row) {
        VBox card = new VBox(9);
        card.setPrefWidth(260);
        card.getStyleClass().add("walkin-box-card");
        card.getStyleClass().add("walkin-state--inhouse");
        Label room = new Label(owner.displayRoomNameForRowFromSection(row));
        room.setStyle("-fx-font-size: 16px; -fx-font-weight: 900; -fx-text-fill: #0f172a;");
        Label guest = new Label("Khách: " + nz(row.getRepresentativeGuestName()));
        guest.setWrapText(true);
        guest.setStyle("-fx-font-size: 12px; -fx-text-fill: #334155; -fx-font-weight: 700;");
        Label meta = new Label((owner.isWalkInRowFromSection(row) ? "Vãng lai" : "Đặt trước")
                + " · " + nz(row.getReservationDetailId())
                + "\nTrả dự kiến: " + owner.formatDateTimeOrDashFromSection(row.getExpectedCheckOut()));
        meta.setWrapText(true);
        meta.setStyle("-fx-font-size: 12px; -fx-text-fill: #64748b;");
        Region sp = new Region();
        VBox.setVgrow(sp, Priority.ALWAYS);
        HBox actions = new HBox(8);
        actions.setAlignment(Pos.CENTER_RIGHT);
        Button detailBtn = owner.actionButtonFromSection("Chi tiết", () -> owner.showBookingDetailFromSection(row), "booking-soft-btn");
        Button guestBtn = owner.actionButtonFromSection("Thêm khách", () -> openStayGuestDialog(row), "booking-neutral-btn");
        Button svcBtn = owner.actionButtonFromSection("Dịch vụ", () -> owner.openServiceOrderFromSection(row), "primary-btn");
        for (Button button : List.of(detailBtn, guestBtn, svcBtn)) {
            button.setStyle("-fx-font-size: 11px; -fx-padding: 7 9;");
            button.setWrapText(true);
        }
        actions.getChildren().addAll(detailBtn, guestBtn, svcBtn);
        card.getChildren().addAll(room, guest, meta, sp, actions);
        return card;
    }

    Node createStayActionRow(PendingDepositRowDto row,
                             String actionText,
                             java.util.function.Consumer<PendingDepositRowDto> action) {
        HBox line = new HBox(12);
        line.setAlignment(Pos.CENTER_LEFT);
        line.getStyleClass().add("booking-detail-row-card");
        VBox info = new VBox(5);
        HBox.setHgrow(info, Priority.ALWAYS);
        Label top = new Label(owner.displayRoomNameForRowFromSection(row) + " · " + nz(row.getReservationDetailId()));
        top.setStyle("-fx-font-size: 14px; -fx-font-weight: 800; -fx-text-fill: #0f172a;");
        Label meta = new Label((owner.isWalkInRowFromSection(row) ? "Vãng lai" : "Đặt trước")
                + " · Khách: " + nz(row.getRepresentativeGuestName())
                + " · Trả: " + owner.formatDateTimeOrDashFromSection(row.getExpectedCheckOut()));
        meta.setWrapText(true);
        meta.setStyle("-fx-font-size: 12px; -fx-text-fill: #64748b;");
        info.getChildren().addAll(top, meta);
        Button btn = owner.actionButtonFromSection(actionText, () -> action.accept(row), "primary-btn");
        line.getChildren().addAll(info, btn);
        return line;
    }

    void open(PendingDepositRowDto row) {
        if (row == null) {
            return;
        }
        if (overlay == null || itemsBox == null) {
            ModalUtils.showWarning(
                    null,
                    "Dịch vụ",
                    "Thiếu overlay",
                    "Giao diện chưa có overlay «Gọi dịch vụ». Hãy dùng BookingView/ReservationBoardView đầy đủ.",
                    null
            );
            return;
        }
        targetRow = row;
        bindings.clear();
        itemsBox.getChildren().clear();
        if (titleLabel != null) {
            titleLabel.setText("GỌI DỊCH VỤ — " + owner.displayRoomNameForRowFromSection(row));
        }
        if (bookingRefLabel != null) {
            bookingRefLabel.setText(
                    "Mã chi tiết: " + nz(row.getReservationDetailId()) + "  ·  Phiếu: " + nz(row.getReservationId())
            );
        }
        List<ExtraService> catalog;
        try {
            catalog = owner.listActiveExtraServicesFromSection();
        } catch (ServiceException ex) {
            ModalUtils.showError(null, "Dịch vụ", "Không tải được", ex.getMessage(), null);
            targetRow = null;
            return;
        }
        if (catalog.isEmpty()) {
            ModalUtils.showWarning(
                    null,
                    "Dịch vụ",
                    "Chưa có danh mục",
                    "Chưa có mục nào trong ExtraService (đang hoạt động, đơn giá > 0). Thêm dữ liệu vào CSDL để gọi món.",
                    null
            );
            targetRow = null;
            return;
        }
        for (ExtraService service : catalog) {
            itemsBox.getChildren().add(createServiceRow(service));
        }
        refreshGrandTotal();
        overlay.setVisible(true);
        overlay.toFront();
    }

    void close(ActionEvent event) {
        if (overlay != null) {
            overlay.setVisible(false);
        }
        targetRow = null;
        bindings.clear();
        if (itemsBox != null) {
            itemsBox.getChildren().clear();
        }
    }

    void confirm(ActionEvent event) {
        if (targetRow == null) {
            close(null);
            return;
        }
        List<ServiceOrderLine> lines = new ArrayList<>();
        for (ServiceOrderUiBinding binding : bindings) {
            int quantity = binding.qtySpinner().getValue() != null ? binding.qtySpinner().getValue() : 0;
            if (quantity >= 1) {
                lines.add(new ServiceOrderLine(binding.service().getServiceId(), quantity));
            }
        }
        if (lines.isEmpty()) {
            ModalUtils.showWarning(
                    null,
                    "Dịch vụ",
                    "Chưa chọn dịch vụ",
                    "Hãy nhập số lượng lớn hơn 0 cho ít nhất một dịch vụ.",
                    null
            );
            return;
        }
        try {
            owner.recordExtraServicesForStayingDetailFromSection(targetRow.getReservationDetailId(), lines);
            String roomName = owner.displayRoomNameForRowFromSection(targetRow);
            ModalUtils.showInfo(
                    null,
                    "Dịch vụ",
                    "Đã thêm dịch vụ",
                    "Đã ghi nhận " + lines.size() + " dịch vụ cho phòng " + roomName + ".",
                    null
            );
            close(null);
        } catch (ServiceException ex) {
            ModalUtils.showError(null, "Dịch vụ", "Không lưu được", ex.getMessage(), null);
        }
    }

    void openStayGuestDialog(PendingDepositRowDto row) {
        if (row == null) {
            return;
        }
        Dialog<Guest> dialog = new Dialog<>();
        if (owner.ownerWindowFromSection() != null) {
            dialog.initOwner(owner.ownerWindowFromSection());
        }
        dialog.setTitle("Thêm khách lưu trú");
        dialog.setHeaderText(owner.displayRoomNameForRowFromSection(row) + " · " + nz(row.getReservationDetailId()));
        ButtonType saveType = new ButtonType("Lưu khách", ButtonBar.ButtonData.OK_DONE);
        ButtonType pickType = new ButtonType("Chọn từ danh sách", ButtonBar.ButtonData.OTHER);
        dialog.getDialogPane().getButtonTypes().addAll(saveType, pickType, ButtonType.CANCEL);

        TextField name = new TextField();
        name.setPromptText("Họ và tên");
        name.setMaxWidth(Double.MAX_VALUE);
        TextField cccd = new TextField();
        cccd.setPromptText("12 chữ số CCCD");
        cccd.setMaxWidth(Double.MAX_VALUE);
        TextField passport = new TextField();
        passport.setPromptText("6-15 ký tự chữ/số, có ít nhất 1 chữ cái");
        passport.setMaxWidth(Double.MAX_VALUE);
        TextField phone = new TextField();
        phone.setPromptText("Số điện thoại");
        phone.setMaxWidth(Double.MAX_VALUE);

        GridPane grid = new GridPane();
        grid.setHgap(14);
        grid.setVgap(14);
        grid.getStyleClass().add("guest-form-grid");
        grid.setStyle("-fx-padding: 20; -fx-background-color: white;");

        ColumnConstraints col1 = new ColumnConstraints();
        col1.setMinWidth(150);
        col1.setPrefWidth(150);
        ColumnConstraints col2 = new ColumnConstraints();
        col2.setHgrow(Priority.ALWAYS);
        grid.getColumnConstraints().addAll(col1, col2);

        Label lblName = new Label("Họ và tên *");
        lblName.setStyle("-fx-font-weight: 700; -fx-text-fill: #334155; -fx-min-width: 150;");
        Label lblCccd = new Label("CCCD");
        lblCccd.setStyle("-fx-font-weight: 700; -fx-text-fill: #334155; -fx-min-width: 150;");
        Label lblPassport = new Label("Hộ chiếu");
        lblPassport.setStyle("-fx-font-weight: 700; -fx-text-fill: #334155; -fx-min-width: 150;");
        Label lblPhone = new Label("SĐT *");
        lblPhone.setStyle("-fx-font-weight: 700; -fx-text-fill: #334155; -fx-min-width: 150;");

        grid.add(lblName, 0, 0);
        grid.add(name, 1, 0);
        grid.add(lblCccd, 0, 1);
        grid.add(cccd, 1, 1);
        grid.add(lblPassport, 0, 2);
        grid.add(passport, 1, 2);
        grid.add(lblPhone, 0, 3);
        grid.add(phone, 1, 3);

        dialog.getDialogPane().setContent(grid);
        ModalUtils.applyStylesheet(dialog.getDialogPane());
        dialog.getDialogPane().getStyleClass().add("app-alert-prompt");
        dialog.getDialogPane().setMinWidth(480);
        dialog.initStyle(javafx.stage.StageStyle.TRANSPARENT);

        dialog.setOnShown(e -> {
            if (dialog.getDialogPane().getScene() != null) {
                dialog.getDialogPane().getScene().setFill(javafx.scene.paint.Color.TRANSPARENT);
            }
            Node ok = dialog.getDialogPane().lookupButton(saveType);
            if (ok instanceof javafx.scene.control.Button b && !b.getStyleClass().contains("primary-button")) {
                b.getStyleClass().add("primary-button");
            }
            Node p = dialog.getDialogPane().lookupButton(pickType);
            if (p instanceof javafx.scene.control.Button b && !b.getStyleClass().contains("secondary-button")) {
                b.getStyleClass().add("secondary-button");
            }
            Node cancel = dialog.getDialogPane().lookupButton(ButtonType.CANCEL);
            if (cancel instanceof javafx.scene.control.Button b && !b.getStyleClass().contains("cancel-button")) {
                b.getStyleClass().add("cancel-button");
            }
        });

        Node pickBtn = dialog.getDialogPane().lookupButton(pickType);
        if (pickBtn != null) {
            pickBtn.addEventFilter(ActionEvent.ACTION, e -> {
                e.consume();
                dialog.close();
                openStayGuestPicker(row);
            });
        }
        Node saveBtn = dialog.getDialogPane().lookupButton(saveType);
        if (saveBtn != null) {
            saveBtn.addEventFilter(ActionEvent.ACTION, e -> {
                String identityError = PersonalInfoValidator.validateGuestIdentityChoice(cccd.getText(), passport.getText());
                if (identityError != null) {
                    e.consume();
                    ModalUtils.showError("Thêm khách lưu trú", identityError);
                    return;
                }
                String nameError = PersonalInfoValidator.validateRequiredName(name.getText(), "họ tên");
                if (nameError != null) {
                    e.consume();
                    ModalUtils.showError("Thêm khách lưu trú", nameError);
                    return;
                }
                String phoneError = PersonalInfoValidator.validateRequiredPhone(phone.getText());
                if (phoneError != null) {
                    e.consume();
                    ModalUtils.showError("Thêm khách lưu trú", phoneError);
                }
            });
        }

        dialog.setResultConverter(bt -> {
            if (bt != saveType) {
                return null;
            }
            Guest guest = new Guest();
            guest.setFullName(name.getText() != null ? name.getText().trim() : "");
            guest.setIdentityCard(PersonalInfoValidator.chooseGuestIdentity(cccd.getText(), passport.getText()));
            guest.setPhone(phone.getText() != null ? phone.getText().trim() : "");
            guest.setNationality("Việt Nam");
            return guest;
        });
        dialog.showAndWait().ifPresent(guest -> saveAndAttachStayGuest(row, guest, true));
    }

    private void openStayGuestPicker(PendingDepositRowDto row) {
        MainShellController shell = MainShellController.getInstance();
        if (shell == null) {
            return;
        }
        pendingStayGuestRow = row;
        owner.setSuppressBookingOverlayOnGuestReturnFromSection(true);
        BookingGuestPickerContext.beginPick(guests -> {
            if (guests != null && !guests.isEmpty() && pendingStayGuestRow != null) {
                saveAndAttachStayGuest(pendingStayGuestRow, guests.get(0), false);
            }
            pendingStayGuestRow = null;
        });
        shell.showCustomerListFromBookingPicker();
    }

    private void saveAndAttachStayGuest(PendingDepositRowDto row, Guest guest, boolean createNew) {
        try {
            if (createNew) {
                owner.saveGuestFromSection(guest, true);
            }
            owner.addGuestToStayingDetailFromSection(row.getReservationId(), row.getReservationDetailId(), guest.getGuestId(), row.getBookingType());
            ModalUtils.showInfo("Thêm khách lưu trú", "Đã thêm khách vào chi tiết " + row.getReservationDetailId() + ".");
            owner.reloadDataFromSection();
        } catch (ServiceException ex) {
            ModalUtils.showError("Thêm khách lưu trú", ex.getMessage());
        }
    }

    private HBox createServiceRow(ExtraService service) {
        HBox rowBox = new HBox(10);
        rowBox.setAlignment(Pos.CENTER_LEFT);
        rowBox.setStyle("-fx-padding: 8 10; -fx-background-color: #f8fafc; -fx-background-radius: 8;");
        Label nameCol = new Label(service.getServiceName());
        nameCol.setMinWidth(160);
        nameCol.setPrefWidth(200);
        nameCol.setMaxWidth(220);
        nameCol.setWrapText(true);
        nameCol.setStyle("-fx-text-fill: #0f172a; -fx-font-weight: 700; -fx-font-size: 13px;");
        BigDecimal unitPrice = service.getPrice() != null ? service.getPrice() : BigDecimal.ZERO;
        Label unitCol = new Label(vndFormat.format(unitPrice) + "đ / đơn vị");
        unitCol.setStyle("-fx-text-fill: #334155; -fx-min-width: 120; -fx-font-size: 12px; -fx-font-weight: 700;");
        Spinner<Integer> quantitySpinner = new Spinner<>(new SpinnerValueFactory.IntegerSpinnerValueFactory(0, 999, 0));
        quantitySpinner.setEditable(true);
        quantitySpinner.setPrefWidth(76);
        Label lineTotal = new Label("0đ");
        lineTotal.setStyle("-fx-text-fill: #0f172a; -fx-font-weight: bold; -fx-min-width: 96; -fx-alignment: CENTER_RIGHT;");
        Runnable updateLine = () -> {
            int quantity = quantitySpinner.getValue() != null ? quantitySpinner.getValue() : 0;
            BigDecimal lineAmount = unitPrice.multiply(BigDecimal.valueOf(quantity));
            lineTotal.setText(vndFormat.format(lineAmount) + "đ");
            refreshGrandTotal();
        };
        quantitySpinner.valueProperty().addListener((o, a, b) -> updateLine.run());
        bindings.add(new ServiceOrderUiBinding(service, quantitySpinner, lineTotal));
        Label quantityLabel = new Label("SL:");
        quantityLabel.setStyle("-fx-text-fill: #64748b;");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        rowBox.getChildren().addAll(nameCol, unitCol, spacer, quantityLabel, quantitySpinner, lineTotal);
        return rowBox;
    }

    private void refreshGrandTotal() {
        if (totalLabel == null) {
            return;
        }
        BigDecimal sum = BigDecimal.ZERO;
        for (ServiceOrderUiBinding binding : bindings) {
            int quantity = binding.qtySpinner().getValue() != null ? binding.qtySpinner().getValue() : 0;
            BigDecimal price = binding.service().getPrice() != null ? binding.service().getPrice() : BigDecimal.ZERO;
            sum = sum.add(price.multiply(BigDecimal.valueOf(quantity)));
        }
        totalLabel.setText(vndFormat.format(sum) + "đ");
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

    private void populateBookingTypeCombo(ComboBox<String> combo) {
        if (combo != null) {
            combo.getItems().setAll("Tất cả", "Đặt trước", "Vãng lai");
            combo.getSelectionModel().selectFirst();
        }
    }

    private void addStayFilterListener(TextField text, ComboBox<String> roomType, ComboBox<String> bookingType, Runnable refresh) {
        if (text != null) {
            text.textProperty().addListener((o, a, b) -> Platform.runLater(refresh));
        }
        if (roomType != null) {
            roomType.getSelectionModel().selectedIndexProperty().addListener((o, a, b) -> Platform.runLater(refresh));
        }
        if (bookingType != null) {
            bookingType.getSelectionModel().selectedIndexProperty().addListener((o, a, b) -> Platform.runLater(refresh));
        }
    }

    private boolean matchesStayFilters(PendingDepositRowDto row) {
        Optional<String> rt = selectedRoomTypeId(stayRoomType);
        if (rt.isPresent() && !rt.get().equals(owner.roomTypeIdForRoomFromSection(row.getRoomId()))) {
            return false;
        }
        if (stayBookingType != null) {
            int idx = stayBookingType.getSelectionModel().getSelectedIndex();
            if (idx == 1 && !owner.isPreBookedRowFromSection(row)) {
                return false;
            }
            if (idx == 2 && !owner.isWalkInRowFromSection(row)) {
                return false;
            }
        }
        String q = staySearch != null && staySearch.getText() != null ? staySearch.getText().trim().toLowerCase(Locale.ROOT) : "";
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

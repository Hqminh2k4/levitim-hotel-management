package com.levitim.controller.booking;

import com.levitim.dto.booking.BookingStayEstimate;
import com.levitim.dto.booking.BookingStayEstimateLine;
import com.levitim.dto.booking.PendingDepositRowDto;
import com.levitim.dto.booking.RoomTypeSummaryDto;
import com.levitim.services.ServiceException;
import javafx.event.ActionEvent;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DateCell;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TabPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import com.levitim.utils.BookingIds;
import com.levitim.utils.ModalUtils;

import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

final class BookingFormSectionController {

    private static final DateTimeFormatter DTF_DATETIME_UI = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final DateTimeFormatter DTF_DATE_UI = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final BookingController owner;
    private final NumberFormat vndFormat = NumberFormat.getNumberInstance(Locale.forLanguageTag("vi-VN"));

    private TabPane tabCustomerType;
    private Button btnQuickSelectRooms;
    private Button btnCloseNewBooking;
    private VBox vboxWalkinTimeInputs;
    private Region boxCheckinDateTime;
    private Region boxCheckoutDateTime;
    private Region summaryDepositRow;
    private DatePicker dpPrebookCheckinDate;
    private DatePicker dpPrebookCheckoutDate;
    private DatePicker dpWalkinDate;
    private TextField txtCheckinTime;
    private TextField txtCheckoutTime;
    private TextField txtWalkinCheckinHour;
    private TextField txtWalkinDurationHours;
    private TextField txtWalkinCheckoutDateTime;
    private ComboBox<String> cbxLoaiThue;
    private TextField txtSearchRoomNumber;
    private ComboBox<String> cbxLoaiPhongFilter;
    private FlowPane fpAvailableRooms;
    private VBox boxSelectedRooms;
    private FlowPane fpSelectedRooms;
    private Label lblSelectedRoomsHint;
    private Label lblSelectedCount;
    private VBox vboxPriceDetails;
    private Label lblSummaryRoom;
    private Label lblSummaryRoomPrice;
    private Label lblSummaryTotal;
    private Label lblSummaryDeposit;
    private Label lblNewBookingTitle;
    private Label lblNewBookingSubtitle;
    private Label lblSearchStatus;
    private TextField txtMaDatPhong;
    private TextField txtBookingDate;
    private TextField txtAdults;
    private TextField txtNote;
    private TextField txtSearchPhone;
    private TextField txtChildren;
    private List<String> selectedRoomIds = List.of();
    private List<RoomTypeSummaryDto> roomTypeSummariesCache = List.of();

    private boolean prebookDateSyncing;
    private boolean rentalTypeSyncing;

    BookingFormSectionController(BookingController owner) {
        this.owner = owner;
    }

    void attach(TabPane tabCustomerType,
                Button btnQuickSelectRooms,
                Button btnCloseNewBooking,
                VBox vboxWalkinTimeInputs,
                Region boxCheckinDateTime,
                Region boxCheckoutDateTime,
                Region summaryDepositRow,
                DatePicker dpPrebookCheckinDate,
                DatePicker dpPrebookCheckoutDate,
                DatePicker dpWalkinDate,
                TextField txtCheckinTime,
                TextField txtCheckoutTime,
                TextField txtWalkinCheckinHour,
                TextField txtWalkinDurationHours,
                TextField txtWalkinCheckoutDateTime,
                ComboBox<String> cbxLoaiThue) {
        this.tabCustomerType = tabCustomerType;
        this.btnQuickSelectRooms = btnQuickSelectRooms;
        this.btnCloseNewBooking = btnCloseNewBooking;
        this.vboxWalkinTimeInputs = vboxWalkinTimeInputs;
        this.boxCheckinDateTime = boxCheckinDateTime;
        this.boxCheckoutDateTime = boxCheckoutDateTime;
        this.summaryDepositRow = summaryDepositRow;
        this.dpPrebookCheckinDate = dpPrebookCheckinDate;
        this.dpPrebookCheckoutDate = dpPrebookCheckoutDate;
        this.dpWalkinDate = dpWalkinDate;
        this.txtCheckinTime = txtCheckinTime;
        this.txtCheckoutTime = txtCheckoutTime;
        this.txtWalkinCheckinHour = txtWalkinCheckinHour;
        this.txtWalkinDurationHours = txtWalkinDurationHours;
        this.txtWalkinCheckoutDateTime = txtWalkinCheckoutDateTime;
        this.cbxLoaiThue = cbxLoaiThue;
    }

    void attachRoomSelection(TextField txtSearchRoomNumber,
                             ComboBox<String> cbxLoaiPhongFilter,
                             FlowPane fpAvailableRooms,
                             VBox boxSelectedRooms,
                             FlowPane fpSelectedRooms,
                             Label lblSelectedRoomsHint,
                             Label lblSelectedCount,
                             VBox vboxPriceDetails,
                             Label lblSummaryRoom,
                             Label lblSummaryRoomPrice,
                             Label lblSummaryTotal,
                             Label lblSummaryDeposit,
                             List<String> selectedRoomIds,
                             List<RoomTypeSummaryDto> roomTypeSummariesCache) {
        this.txtSearchRoomNumber = txtSearchRoomNumber;
        this.cbxLoaiPhongFilter = cbxLoaiPhongFilter;
        this.fpAvailableRooms = fpAvailableRooms;
        this.boxSelectedRooms = boxSelectedRooms;
        this.fpSelectedRooms = fpSelectedRooms;
        this.lblSelectedRoomsHint = lblSelectedRoomsHint;
        this.lblSelectedCount = lblSelectedCount;
        this.vboxPriceDetails = vboxPriceDetails;
        this.lblSummaryRoom = lblSummaryRoom;
        this.lblSummaryRoomPrice = lblSummaryRoomPrice;
        this.lblSummaryTotal = lblSummaryTotal;
        this.lblSummaryDeposit = lblSummaryDeposit;
        this.selectedRoomIds = selectedRoomIds != null ? selectedRoomIds : List.of();
        this.roomTypeSummariesCache = roomTypeSummariesCache != null ? roomTypeSummariesCache : List.of();
    }

    void attachGuestCounts(TextField txtChildren) {
        this.txtChildren = txtChildren;
    }

    void attachNewBookingState(Label lblNewBookingTitle,
                               Label lblNewBookingSubtitle,
                               TextField txtMaDatPhong,
                               TextField txtBookingDate,
                               TextField txtAdults,
                               TextField txtChildren,
                               TextField txtNote,
                               TextField txtSearchPhone,
                               Label lblSearchStatus) {
        this.lblNewBookingTitle = lblNewBookingTitle;
        this.lblNewBookingSubtitle = lblNewBookingSubtitle;
        this.txtMaDatPhong = txtMaDatPhong;
        this.txtBookingDate = txtBookingDate;
        this.txtAdults = txtAdults;
        this.txtChildren = txtChildren;
        this.txtNote = txtNote;
        this.txtSearchPhone = txtSearchPhone;
        this.lblSearchStatus = lblSearchStatus;
    }

    void prepareNewBookingForm(boolean forceWalkInOnly) {
        // Nếu user đang đứng ở tab "Khách vãng lai" ngoài main và bấm "+ Đặt phòng"
        // thì mặc định mở modal theo walk-in (đúng với UI đang xem).
        boolean openWalkIn = forceWalkInOnly
                || owner.isOpenNextBookingModalAsWalkInOnlyFromSection()
                || "walkin".equals(owner.currentBookingSectionFromSection());
        owner.setOpenNextBookingModalAsWalkInOnlyFromSection(false);
        if (openWalkIn) {
            owner.setOpenNextBookingModalAsWalkInOnlyFromSection(false);
            owner.rebuildNewBookingModalCustomerTabsFromSection(true);
        } else {
            owner.rebuildNewBookingModalCustomerTabsFromSection(false);
        }
        if (lblNewBookingTitle != null) {
            lblNewBookingTitle.setText(openWalkIn ? "PHIẾU NHẬN PHÒNG KHÁCH VÃNG LAI" : "ĐẶT PHÒNG MỚI");
        }
        if (lblNewBookingSubtitle != null) {
            lblNewBookingSubtitle.setText(openWalkIn
                    ? "Lập phiếu nhận phòng và ghi nhận đang ở cho các phòng đã chọn"
                    : "Hệ thống quản lý đặt phòng thông minh");
        }
        owner.clearBookingGuestsFromSection();
        selectedRoomIds.clear();
        updateSelectedRoomCountLabel();
        if (fpAvailableRooms != null) {
            fpAvailableRooms.getChildren().clear();
        }
        String draftReservationId = BookingIds.prefixed("RSV");
        owner.setDraftReservationIdFromSection(draftReservationId);
        if (txtMaDatPhong != null) {
            txtMaDatPhong.setText(draftReservationId);
        }
        if (txtBookingDate != null) {
            txtBookingDate.setText(LocalDate.now().format(DTF_DATE_UI));
        }
        LocalDateTime defIn = minPrebookCheckinDate().atTime(14, 0);
        LocalDateTime defOut = minPrebookCheckinDate().plusDays(1).atTime(12, 0);
        if (txtCheckinTime != null) {
            txtCheckinTime.setText(defIn.format(DTF_DATETIME_UI));
        }
        if (txtCheckoutTime != null) {
            txtCheckoutTime.setText(defOut.format(DTF_DATETIME_UI));
        }
        if (dpPrebookCheckinDate != null) {
            dpPrebookCheckinDate.setValue(defIn.toLocalDate());
        }
        if (dpPrebookCheckoutDate != null) {
            dpPrebookCheckoutDate.setValue(defOut.toLocalDate());
        }
        if (dpWalkinDate != null) {
            LocalDate defaultWalkinDate = LocalTime.now().isAfter(LocalTime.of(14, 0))
                    ? LocalDate.now().plusDays(1)
                    : LocalDate.now();
            dpWalkinDate.setValue(defaultWalkinDate);
        }
        if (txtWalkinCheckinHour != null) {
            txtWalkinCheckinHour.setText(LocalTime.now().truncatedTo(ChronoUnit.MINUTES).format(DateTimeFormatter.ofPattern("HH:mm")));
        }
        if (txtWalkinDurationHours != null) {
            txtWalkinDurationHours.setText(isWalkinHourlySelected() ? "2" : "12");
        }
        recalcWalkinCheckoutPreview();
        updateModalTabDependentUi();
        if (txtAdults != null) {
            txtAdults.setText("2");
        }
        if (txtChildren != null) {
            txtChildren.setText("0");
        }
        if (txtNote != null) {
            txtNote.clear();
        }
        if (txtSearchPhone != null) {
            txtSearchPhone.clear();
        }
        if (lblSearchStatus != null) {
            lblSearchStatus.setText("Tra cứu hoặc «Thêm mới KH» để thêm khách; chọn đúng một đại diện.");
        }
        refreshModalPriceSummary();
    }

    void setupPrebookDatePickers() {
        if (dpPrebookCheckinDate != null) {
            dpPrebookCheckinDate.setDayCellFactory(picker -> new DateCell() {
                @Override
                public void updateItem(LocalDate item, boolean empty) {
                    super.updateItem(item, empty);
                    setDisable(empty || item == null || item.isBefore(minPrebookCheckinDate()));
                }
            });
            dpPrebookCheckinDate.valueProperty().addListener((obs, oldValue, newValue) -> {
                if (prebookDateSyncing || newValue == null) {
                    return;
                }
                LocalDate normalized = newValue.isBefore(minPrebookCheckinDate()) ? minPrebookCheckinDate() : newValue;
                applyPrebookPickerDate(dpPrebookCheckinDate, txtCheckinTime, normalized, LocalTime.of(14, 0));
                LocalDate checkoutMin = normalized.plusDays(1);
                LocalDate currentCheckout = readDateFromText(txtCheckoutTime);
                if (currentCheckout == null || currentCheckout.isBefore(checkoutMin)) {
                    applyPrebookPickerDate(dpPrebookCheckoutDate, txtCheckoutTime, checkoutMin, LocalTime.of(12, 0));
                }
            });
        }
        if (dpPrebookCheckoutDate != null) {
            dpPrebookCheckoutDate.setDayCellFactory(picker -> new DateCell() {
                @Override
                public void updateItem(LocalDate item, boolean empty) {
                    super.updateItem(item, empty);
                    setDisable(empty || item == null || !item.isAfter(minPrebookCheckoutDate()));
                }
            });
            dpPrebookCheckoutDate.valueProperty().addListener((obs, oldValue, newValue) -> {
                if (prebookDateSyncing || newValue == null) {
                    return;
                }
                LocalDate min = minPrebookCheckoutDate().plusDays(1);
                LocalDate normalized = newValue.isBefore(min) ? min : newValue;
                applyPrebookPickerDate(dpPrebookCheckoutDate, txtCheckoutTime, normalized, LocalTime.of(12, 0));
            });
        }
    }

    void applyPrebookPickerDate(DatePicker picker, TextField target, LocalDate date, LocalTime fallbackTime) {
        if (date == null || target == null) {
            return;
        }
        prebookDateSyncing = true;
        try {
            LocalTime time = readTimeFromText(target, fallbackTime);
            target.setText(LocalDateTime.of(date, time).format(DTF_DATETIME_UI));
            if (picker != null) {
                picker.setValue(date);
            }
        } finally {
            prebookDateSyncing = false;
        }
        owner.refreshModalPriceSummaryFromSection();
    }

    void syncPrebookDatePickersFromText() {
        if (prebookDateSyncing) {
            return;
        }
        prebookDateSyncing = true;
        try {
            LocalDate checkin = readDateFromText(txtCheckinTime);
            LocalDate checkout = readDateFromText(txtCheckoutTime);
            if (dpPrebookCheckinDate != null && checkin != null) {
                dpPrebookCheckinDate.setValue(checkin);
            }
            if (dpPrebookCheckoutDate != null && checkout != null) {
                dpPrebookCheckoutDate.setValue(checkout);
            }
        } finally {
            prebookDateSyncing = false;
        }
    }

    LocalDate readDateFromText(TextField field) {
        if (field == null || field.getText() == null || field.getText().isBlank()) {
            return null;
        }
        try {
            return LocalDateTime.parse(field.getText().trim(), DTF_DATETIME_UI).toLocalDate();
        } catch (RuntimeException ignored) {
            return null;
        }
    }

    LocalTime readTimeFromText(TextField field, LocalTime fallback) {
        if (field == null || field.getText() == null || field.getText().isBlank()) {
            return fallback;
        }
        try {
            return LocalDateTime.parse(field.getText().trim(), DTF_DATETIME_UI).toLocalTime();
        } catch (RuntimeException ignored) {
            return fallback;
        }
    }

    LocalDate minPrebookCheckinDate() {
        return LocalTime.now().isAfter(LocalTime.of(14, 0))
                ? LocalDate.now().plusDays(1)
                : LocalDate.now();
    }

    LocalDate minPrebookCheckoutDate() {
        LocalDate checkin = readDateFromText(txtCheckinTime);
        return checkin != null ? checkin : minPrebookCheckinDate();
    }

    LocalDateTime[] resolveStayWindowFromModal(boolean walkinTab) {
        if (walkinTab) {
            LocalDate d = dpWalkinDate != null && dpWalkinDate.getValue() != null
                    ? dpWalkinDate.getValue() : LocalDate.now();
            LocalTime tIn = parseFlexibleTime(txtWalkinCheckinHour != null ? txtWalkinCheckinHour.getText() : "14:00", LocalTime.of(14, 0));
            boolean hourly = isWalkinHourlySelected();
            LocalDateTime in = LocalDateTime.of(d, tIn);
            if (!hourly) {
                LocalDate outDate = tIn.isBefore(LocalTime.NOON) ? d : d.plusDays(1);
                LocalDateTime out = LocalDateTime.of(outDate, LocalTime.NOON);
                if (!out.isAfter(in)) {
                    out = LocalDateTime.of(d.plusDays(1), LocalTime.NOON);
                }
                return new LocalDateTime[] {in, out};
            }
            int hours = 12;
            try {
                if (txtWalkinDurationHours != null && !txtWalkinDurationHours.getText().isBlank()) {
                    hours = Integer.parseInt(txtWalkinDurationHours.getText().trim());
                }
            } catch (NumberFormatException ignored) {
                hours = 2;
            }
            if (hours < 2) {
                hours = 2;
                if (txtWalkinDurationHours != null) {
                    txtWalkinDurationHours.setText("2");
                }
            }
            return new LocalDateTime[] {in, in.plusHours(hours)};
        }
        LocalDateTime in = LocalDateTime.parse(txtCheckinTime.getText().trim(), DTF_DATETIME_UI);
        LocalDateTime out = LocalDateTime.parse(txtCheckoutTime.getText().trim(), DTF_DATETIME_UI);
        validatePrebookStayWindow(in, out);
        return new LocalDateTime[] {in, out};
    }

    void validatePrebookStayWindow(LocalDateTime in, LocalDateTime out) {
        if (in == null || out == null) {
            throw new IllegalArgumentException("Missing prebook stay window.");
        }
        if (in.toLocalDate().isBefore(minPrebookCheckinDate())) {
            throw new IllegalArgumentException("Ngày nhận phòng phải từ ngày mai trở đi.");
        }
        if (!out.toLocalDate().isAfter(in.toLocalDate())) {
            throw new IllegalArgumentException("Ngày trả phòng phải sau ngày nhận phòng.");
        }
        if (!out.isAfter(in)) {
            throw new IllegalArgumentException("Giờ trả phòng phải sau giờ nhận phòng.");
        }
    }

    void updateModalTabDependentUi() {
        configureRentalTypeComboForModalTab();
        boolean walkin = owner.isModalWalkinSelectedFromSection();
        owner.enforceSingleSelectionForWalkinFromSection();
        if (btnQuickSelectRooms != null) {
            btnQuickSelectRooms.setVisible(!walkin);
            btnQuickSelectRooms.setManaged(!walkin);
        }
        if (vboxWalkinTimeInputs != null) {
            vboxWalkinTimeInputs.setVisible(walkin);
            vboxWalkinTimeInputs.setManaged(walkin);
        }
        if (boxCheckinDateTime != null) {
            boxCheckinDateTime.setVisible(!walkin);
            boxCheckinDateTime.setManaged(!walkin);
        }
        if (boxCheckoutDateTime != null) {
            boxCheckoutDateTime.setVisible(!walkin);
            boxCheckoutDateTime.setManaged(!walkin);
        }
        if (btnCloseNewBooking != null) {
            boolean modalClose = walkin || !"create".equals(owner.currentBookingSectionFromSection());
            btnCloseNewBooking.setVisible(modalClose);
            btnCloseNewBooking.setManaged(modalClose);
        }
        if (summaryDepositRow != null) {
            summaryDepositRow.setVisible(!walkin);
            summaryDepositRow.setManaged(!walkin);
        }
        syncWalkinRentalTypeControls(null, cbxLoaiThue != null ? cbxLoaiThue.getSelectionModel().getSelectedIndex() : -1);
        recalcWalkinCheckoutPreview();
        owner.refreshModalPriceSummaryFromSection();
    }

    /**
     * Tab khách đặt trước: chỉ nghỉ đêm (ẩn thuê giờ). Tab vãng lai: giữ cả hai lựa chọn.
     */
    void configureRentalTypeComboForModalTab() {
        if (cbxLoaiThue == null) {
            return;
        }
        boolean walkin = owner.isModalWalkinSelectedFromSection();
        int prev = cbxLoaiThue.getSelectionModel().getSelectedIndex();
        if (walkin) {
            rentalTypeSyncing = true;
            String singleWalkinRoomId = owner.singleWalkinRoomIdFromSection();
            boolean forceHourly = singleWalkinRoomId != null
                    && owner.hasPendingPrebookForRoomOnDateFromSection(singleWalkinRoomId, owner.walkinFormDateOrTodayFromSection());
            if (forceHourly) {
                cbxLoaiThue.getItems().setAll("Thuê theo giờ");
                cbxLoaiThue.getSelectionModel().selectFirst();
                cbxLoaiThue.setDisable(true);
                if (txtWalkinDurationHours != null) {
                    txtWalkinDurationHours.setText("2");
                }
            } else {
                cbxLoaiThue.setDisable(false);
                cbxLoaiThue.getItems().setAll("Nghỉ đêm", "Thuê theo giờ");
                if (prev == 1) {
                    cbxLoaiThue.getSelectionModel().select(1);
                } else {
                    cbxLoaiThue.getSelectionModel().selectFirst();
                }
            }
            rentalTypeSyncing = false;
        } else {
            rentalTypeSyncing = true;
            cbxLoaiThue.getItems().setAll("Nghỉ đêm");
            cbxLoaiThue.getSelectionModel().selectFirst();
            cbxLoaiThue.setDisable(true);
            rentalTypeSyncing = false;
        }
    }

    void handleRentalTypeSelectionChanged(Number oldIndex, Number newIndex) {
        if (rentalTypeSyncing || !owner.isModalWalkinSelectedFromSection()) {
            return;
        }
        syncWalkinRentalTypeControls(oldIndex, newIndex);
        recalcWalkinCheckoutPreview();
    }

    void syncWalkinRentalTypeControls(Number oldIndex, Number newIndex) {
        if (!owner.isModalWalkinSelectedFromSection() || txtWalkinDurationHours == null) {
            return;
        }
        int prev = oldIndex != null ? oldIndex.intValue() : -1;
        int next = newIndex != null ? newIndex.intValue() : cbxLoaiThue.getSelectionModel().getSelectedIndex();
        if (next == 1) {
            String cur = txtWalkinDurationHours.getText() != null ? txtWalkinDurationHours.getText().trim() : "";
            if (prev == 0 || cur.isBlank() || "12".equals(cur)) {
                txtWalkinDurationHours.setText("2");
            }
        } else if (next == 0 && prev == 1) {
            txtWalkinDurationHours.setText("12");
        }
    }

    boolean isWalkinHourlySelected() {
        if (cbxLoaiThue == null) {
            return false;
        }
        String selected = cbxLoaiThue.getSelectionModel().getSelectedItem();
        return selected != null && selected.toLowerCase(Locale.ROOT).contains("giờ");
    }

    void recalcWalkinCheckoutPreview() {
        if (txtWalkinCheckoutDateTime == null) {
            return;
        }
        try {
            LocalDate d = dpWalkinDate != null && dpWalkinDate.getValue() != null
                    ? dpWalkinDate.getValue() : LocalDate.now();
            LocalTime tIn = parseFlexibleTime(txtWalkinCheckinHour != null ? txtWalkinCheckinHour.getText() : "14:00", LocalTime.of(14, 0));
            if (!isWalkinHourlySelected()) {
                LocalDate outDate = tIn.isBefore(LocalTime.NOON) ? d : d.plusDays(1);
                LocalDateTime out = LocalDateTime.of(outDate, LocalTime.NOON);
                LocalDateTime in = LocalDateTime.of(d, tIn);
                if (!out.isAfter(in)) {
                    out = LocalDateTime.of(d.plusDays(1), LocalTime.NOON);
                }
                txtWalkinCheckoutDateTime.setText(out.format(DTF_DATETIME_UI));
                owner.refreshModalPriceSummaryFromSection();
                return;
            }
            int hours = 12;
            try {
                if (txtWalkinDurationHours != null && !txtWalkinDurationHours.getText().isBlank()) {
                    hours = Integer.parseInt(txtWalkinDurationHours.getText().trim());
                }
            } catch (NumberFormatException ignored) {
                hours = 2;
            }
            if (hours < 2) {
                hours = 2;
                if (txtWalkinDurationHours != null) {
                    txtWalkinDurationHours.setText("2");
                }
            }
            LocalDateTime out = LocalDateTime.of(d, tIn).plusHours(hours);
            txtWalkinCheckoutDateTime.setText(out.format(DTF_DATETIME_UI));
        } catch (Exception e) {
            txtWalkinCheckoutDateTime.setText("—");
        }
        owner.refreshModalPriceSummaryFromSection();
    }

    void populateRoomTypeFilterCombo() {
        if (cbxLoaiPhongFilter == null) {
            return;
        }
        try {
            roomTypeSummariesCache.clear();
            roomTypeSummariesCache.addAll(owner.roomTypeSummariesForSection());
            List<String> labels = new ArrayList<>();
            labels.add("Tất cả loại");
            for (RoomTypeSummaryDto dto : roomTypeSummariesCache) {
                labels.add(dto.getTypeName());
            }
            cbxLoaiPhongFilter.getItems().setAll(labels);
            cbxLoaiPhongFilter.getSelectionModel().selectFirst();
        } catch (ServiceException ex) {
            cbxLoaiPhongFilter.getItems().setAll("Tất cả loại");
            cbxLoaiPhongFilter.getSelectionModel().selectFirst();
        }
    }

    Optional<String> selectedRoomTypeFilterId() {
        if (cbxLoaiPhongFilter == null || cbxLoaiPhongFilter.getSelectionModel().getSelectedIndex() <= 0) {
            return Optional.empty();
        }
        int idx = cbxLoaiPhongFilter.getSelectionModel().getSelectedIndex() - 1;
        if (idx >= 0 && idx < roomTypeSummariesCache.size()) {
            return Optional.of(roomTypeSummariesCache.get(idx).getRoomTypeId());
        }
        return Optional.empty();
    }

    void handleSearchAvailableRooms(ActionEvent event) {
        if (fpAvailableRooms == null) {
            return;
        }
        fpAvailableRooms.getChildren().clear();
        try {
            List<String> roomIds = owner.activeRoomIdsOrderedFromSection();
            Map<String, String> statuses = owner.roomStatusesForIdsFromSection(roomIds);
            String qRoom = txtSearchRoomNumber != null ? txtSearchRoomNumber.getText().trim().toLowerCase() : "";
            Optional<String> typeFilter = selectedRoomTypeFilterId();
            LocalDateTime[] desiredWindow = resolveDesiredAvailableRoomWindow();
            for (String roomId : roomIds) {
                if (owner.singleWalkinRoomIdFromSection() != null && owner.isModalWalkinSelectedFromSection()
                        && !owner.singleWalkinRoomIdFromSection().equalsIgnoreCase(roomId)) {
                    continue;
                }
                String status = statuses.getOrDefault(roomId, "");
                LocalDate desiredDate = desiredWindow != null ? desiredWindow[0].toLocalDate() : walkinFormDateOrToday();
                boolean pendingPrebookToday = owner.isModalWalkinSelectedFromSection()
                        && hasPendingPrebookForRoomOnDate(roomId, desiredDate);
                boolean pendingPrebookOfferOpen = pendingPrebookToday && isWalkinPrebookOfferWindowOpen(desiredDate);
                boolean roomCanBeOffered = "Vacant".equals(status) && (!pendingPrebookToday || pendingPrebookOfferOpen)
                        || "Reserved".equals(status) && pendingPrebookOfferOpen;
                if (!roomCanBeOffered) {
                    continue;
                }
                if (desiredWindow != null && roomConflictsWithReservation(roomId, desiredWindow[0], desiredWindow[1])) {
                    continue;
                }
                if (!qRoom.isEmpty()) {
                    String disp = owner.displayRoomNameFromSection(roomId).toLowerCase();
                    if (!roomId.toLowerCase().contains(qRoom) && !disp.contains(qRoom)) {
                        continue;
                    }
                }
                if (typeFilter.isPresent()) {
                    Optional<String> rt = owner.findRoomTypeIdFromSection(roomId);
                    if (rt.isEmpty() || !typeFilter.get().equals(rt.get())) {
                        continue;
                    }
                }
                HBox card = buildSelectableRoomCard(roomId);
                fpAvailableRooms.getChildren().add(card);
            }
            if (owner.singleWalkinRoomIdFromSection() != null && owner.isModalWalkinSelectedFromSection() && selectedRoomIds.isEmpty()
                    && fpAvailableRooms.getChildren().size() == 1) {
                selectedRoomIds.add(owner.singleWalkinRoomIdFromSection());
            }
        } catch (ServiceException ex) {
            ModalUtils.showError("Phòng trống", ex.getMessage());
        }
        refreshAvailableRoomTilesHighlight();
        updateSelectedRoomCountLabel();
        refreshModalPriceSummary();
    }

    private boolean isWalkinPrebookOfferWindowOpen(LocalDate date) {
        return date != null
                && LocalDate.now().equals(date)
                && LocalTime.now().isBefore(LocalTime.NOON);
    }

    LocalDateTime[] resolveDesiredAvailableRoomWindow() {
        try {
            return resolveStayWindowFromModal(owner.isModalWalkinSelectedFromSection());
        } catch (DateTimeParseException | IllegalArgumentException | NullPointerException ex) {
            return null;
        }
    }

    boolean roomConflictsWithReservation(String roomId, LocalDateTime desiredStart, LocalDateTime desiredEnd) {
        if (roomId == null || desiredStart == null || desiredEnd == null || !desiredStart.isBefore(desiredEnd)) {
            return false;
        }
        for (PendingDepositRowDto row : owner.loadedRowsForSection()) {
            if (row == null || !roomId.equals(row.getRoomId())) {
                continue;
            }
            if (!isBlockingReservationStatus(row.getStatusReservationDetail())) {
                continue;
            }
            LocalDateTime start = row.getExpectedCheckIn();
            LocalDateTime end = row.getExpectedCheckOut();
            if (start != null && end != null && start.isBefore(desiredEnd) && desiredStart.isBefore(end)) {
                return true;
            }
        }
        return false;
    }

    LocalDate walkinFormDateOrToday() {
        return dpWalkinDate != null && dpWalkinDate.getValue() != null
                ? dpWalkinDate.getValue()
                : LocalDate.now();
    }

    boolean hasPendingPrebookForRoomOnDate(String roomId, LocalDate date) {
        if (roomId == null || date == null) {
            return false;
        }
        return owner.loadedRowsForSection().stream()
                .filter(r -> r != null && roomId.equalsIgnoreCase(nz(r.getRoomId())))
                .filter(r -> "PreBooked".equalsIgnoreCase(nz(r.getBookingType())))
                .filter(r -> "Pending".equalsIgnoreCase(nz(r.getStatusReservationDetail())))
                .map(PendingDepositRowDto::getExpectedCheckIn)
                .filter(Objects::nonNull)
                .anyMatch(dt -> date.equals(dt.toLocalDate()));
    }

    static boolean isBlockingReservationStatus(String status) {
        if (status == null || status.isBlank()) {
            return false;
        }
        return switch (status.trim().toLowerCase(Locale.ROOT)) {
            case "cancelled", "checkedout", "noshow" -> false;
            default -> true;
        };
    }

    HBox buildSelectableRoomCard(String roomId) {
        HBox card = new HBox(8);
        card.getProperties().put("roomId", roomId);
        card.setAlignment(Pos.CENTER_LEFT);
        card.getStyleClass().add("walkin-box-card");
        card.setCursor(Cursor.HAND);
        card.setStyle("-fx-padding: 10 14; -fx-background-radius: 8; -fx-border-color: #e2e8f0; -fx-border-radius: 8;");
        String name = owner.displayRoomNameFromSection(roomId);
        Label lbl = new Label(name + "  •  " + resolveRoomTypeNameForAvailableCard(roomId));
        lbl.getStyleClass().add("booking-room-pick-label");
        card.getChildren().add(lbl);
        card.setOnMouseClicked(e -> {
            if (owner.singleWalkinRoomIdFromSection() != null && owner.isModalWalkinSelectedFromSection()) {
                selectedRoomIds.clear();
                selectedRoomIds.add(roomId);
                refreshAvailableRoomTilesHighlight();
                updateSelectedRoomCountLabel();
                refreshModalPriceSummary();
                return;
            }
            if (selectedRoomIds.contains(roomId)) {
                selectedRoomIds.remove(roomId);
            } else {
                selectedRoomIds.add(roomId);
            }
            refreshAvailableRoomTilesHighlight();
            updateSelectedRoomCountLabel();
            refreshModalPriceSummary();
        });
        return card;
    }

    String resolveRoomTypeNameForAvailableCard(String roomId) {
        try {
            Optional<String> rtId = owner.findRoomTypeIdFromSection(roomId);
            if (rtId.isEmpty()) {
                return "Loại phòng";
            }
            String typeId = rtId.get();
            for (RoomTypeSummaryDto dto : owner.roomTypeSummariesForSection()) {
                if (typeId.equals(dto.getRoomTypeId()) && dto.getTypeName() != null && !dto.getTypeName().isBlank()) {
                    return dto.getTypeName().trim();
                }
            }
            for (RoomTypeSummaryDto dto : roomTypeSummariesCache) {
                if (typeId.equals(dto.getRoomTypeId()) && dto.getTypeName() != null && !dto.getTypeName().isBlank()) {
                    return dto.getTypeName().trim();
                }
            }
            return typeId;
        } catch (ServiceException ex) {
            return "Loại phòng";
        }
    }

    void refreshAvailableRoomTilesHighlight() {
        if (fpAvailableRooms == null) {
            return;
        }
        for (Node n : fpAvailableRooms.getChildren()) {
            if (n instanceof HBox h) {
                Object id = h.getProperties().get("roomId");
                if (id instanceof String rid) {
                    boolean sel = selectedRoomIds.contains(rid);
                    h.setStyle(sel
                            ? "-fx-padding: 10 14; -fx-background-radius: 8; -fx-border-color: #6366f1; -fx-border-width: 2; -fx-background-color: #eef2ff;"
                            : "-fx-padding: 10 14; -fx-background-radius: 8; -fx-border-color: #e2e8f0; -fx-border-radius: 8;");
                }
            }
        }
    }

    void updateSelectedRoomCountLabel() {
        if (lblSelectedCount != null) {
            lblSelectedCount.setText("Đã chọn: " + selectedRoomIds.size() + " phòng");
        }
        refreshSelectedRoomsPanel();
    }

    void refreshSelectedRoomsPanel() {
        if (fpSelectedRooms == null) {
            return;
        }
        fpSelectedRooms.getChildren().clear();
        boolean empty = selectedRoomIds.isEmpty();
        if (boxSelectedRooms != null) {
            boxSelectedRooms.setManaged(!empty);
            boxSelectedRooms.setVisible(!empty);
        }
        if (lblSelectedRoomsHint != null) {
            lblSelectedRoomsHint.setText(empty ? "Chưa chọn phòng" : selectedRoomIds.size() + " phòng");
        }
        if (empty) {
            return;
        }
        for (String roomId : selectedRoomIds) {
            fpSelectedRooms.getChildren().add(buildSelectedRoomChip(roomId));
        }
    }

    HBox buildSelectedRoomChip(String roomId) {
        HBox chip = new HBox(8);
        chip.setAlignment(Pos.CENTER_LEFT);
        chip.getStyleClass().add("selected-room-chip");

        VBox textBox = new VBox(2);
        Label roomName = new Label(owner.displayRoomNameFromSection(roomId));
        roomName.getStyleClass().add("selected-room-name");
        Label roomType = new Label(resolveRoomTypeNameForAvailableCard(roomId));
        roomType.getStyleClass().add("selected-room-type");
        textBox.getChildren().addAll(roomName, roomType);

        Button remove = new Button("x");
        remove.getStyleClass().add("selected-room-remove-btn");
        remove.setOnAction(e -> {
            selectedRoomIds.remove(roomId);
            refreshAvailableRoomTilesHighlight();
            updateSelectedRoomCountLabel();
            refreshModalPriceSummary();
        });
        chip.getChildren().addAll(textBox, remove);
        return chip;
    }

    /** Cập nhật “Tóm tắt chi phí dự kiến” qua IBookingService.estimateStayForRooms (main.md B/J; implemented_plan §6). */
    void refreshModalPriceSummary() {
        if (lblSummaryRoom == null) {
            return;
        }
        if (selectedRoomIds.isEmpty()) {
            lblSummaryRoom.setText("--- chưa chọn phòng ---");
            if (lblSummaryRoomPrice != null) {
                lblSummaryRoomPrice.setText("—");
            }
            if (lblSummaryTotal != null) {
                lblSummaryTotal.setText("—");
            }
            if (lblSummaryDeposit != null) {
                lblSummaryDeposit.setText(owner.isModalWalkinSelectedFromSection() ? "Không cần trả trước" : "—");
            }
            if (vboxPriceDetails != null) {
                vboxPriceDetails.getChildren().clear();
            }
            return;
        }
        boolean walkin = owner.isModalWalkinSelectedFromSection();
        boolean hourlyUi = isWalkinHourlySelected();
        boolean useHourly = walkin && hourlyUi;
        boolean depositRule = !walkin;
        int minUnits = walkin && hourlyUi ? 2 : 1;
        try {
            LocalDateTime[] win = resolveStayWindowFromModal(walkin);
            BookingStayEstimate est = owner.estimateStayForRoomsFromSection(
                    new ArrayList<>(selectedRoomIds),
                    win[0],
                    win[1],
                    useHourly,
                    depositRule,
                    minUnits);
            lblSummaryRoom.setText(selectedRoomIds.size() + " phòng × " + est.unitCount() + " " + est.unitLabelVi());
            if (lblSummaryRoomPrice != null) {
                lblSummaryRoomPrice.setText(vndFormat.format(est.subtotal()) + "đ");
            }
            if (lblSummaryTotal != null) {
                lblSummaryTotal.setText(vndFormat.format(est.subtotal()) + "đ");
            }
            if (lblSummaryDeposit != null) {
                lblSummaryDeposit.setText(depositRule
                        ? vndFormat.format(est.depositRecommended()) + "đ"
                        : "Không cần trả trước");
            }
            if (vboxPriceDetails != null) {
                vboxPriceDetails.getChildren().clear();
                for (BookingStayEstimateLine line : est.lines()) {
                    HBox row = new HBox(8);
                    row.setAlignment(Pos.CENTER_LEFT);
                    Label l = new Label(line.roomDisplayName() + " (" + line.roomTypeName() + ") × " + line.units() + " " + line.unitLabelVi());
                    l.getStyleClass().add("sub-text");
                    Region sp = new Region();
                    HBox.setHgrow(sp, Priority.ALWAYS);
                    Label p = new Label(vndFormat.format(line.lineTotal()) + "đ");
                    p.setStyle("-fx-text-fill: #334155; -fx-font-size: 12px;");
                    row.getChildren().addAll(l, sp, p);
                    vboxPriceDetails.getChildren().add(row);
                }
            }
        } catch (DateTimeParseException | IllegalArgumentException | NullPointerException | ServiceException ex) {
            lblSummaryRoom.setText(selectedRoomIds.size() + " phòng — kiểm tra ngày giờ nhận/trả");
            if (lblSummaryRoomPrice != null) {
                lblSummaryRoomPrice.setText("—");
            }
            if (lblSummaryTotal != null) {
                lblSummaryTotal.setText("—");
            }
            if (lblSummaryDeposit != null) {
                lblSummaryDeposit.setText(owner.isModalWalkinSelectedFromSection() ? "Không cần trả trước" : "—");
            }
            if (vboxPriceDetails != null) {
                vboxPriceDetails.getChildren().clear();
            }
        }
    }

    void handleSelectQuick10(ActionEvent event) {
        handleSearchAvailableRooms(null);
        if (fpAvailableRooms == null) {
            return;
        }
        int n = Math.min(10, fpAvailableRooms.getChildren().size());
        for (int i = 0; i < n; i++) {
            Node node = fpAvailableRooms.getChildren().get(i);
            if (node instanceof HBox h && h.getProperties().get("roomId") instanceof String rid) {
                if (!selectedRoomIds.contains(rid)) {
                    selectedRoomIds.add(rid);
                }
            }
        }
        refreshAvailableRoomTilesHighlight();
        updateSelectedRoomCountLabel();
        refreshModalPriceSummary();
    }

    void enforceSingleSelectionForWalkin() {
        // Walk-in now supports receiving multiple rooms in one slip.
    }

    void handleClearSelectedRooms(ActionEvent event) {
        selectedRoomIds.clear();
        refreshAvailableRoomTilesHighlight();
        updateSelectedRoomCountLabel();
        refreshModalPriceSummary();
    }

    int parseModalChildrenCount() {
        try {
            if (txtChildren != null && !txtChildren.getText().isBlank()) {
                return Math.max(0, Integer.parseInt(txtChildren.getText().trim()));
            }
        } catch (NumberFormatException ignored) {
        }
        return 0;
    }

    String validateSelectedRoomGuestCapacity() {
        int guests = owner.bookingGuestCountFromSection();
        if (guests <= 0 || selectedRoomIds.isEmpty()) {
            return null;
        }
        int totalCapacity = 0;
        for (String roomId : selectedRoomIds) {
            int capacity = maxOccupancyForRoom(roomId);
            if (selectedRoomIds.size() == 1 && guests > capacity) {
                return "Phòng " + owner.displayRoomNameFromSection(roomId) + " chỉ cho phép tối đa " + capacity + " khách.";
            }
            totalCapacity += capacity;
        }
        if (selectedRoomIds.size() > 1 && guests > totalCapacity) {
            return "Các phòng đã chọn chỉ cho phép tối đa " + totalCapacity + " khách.";
        }
        return null;
    }

    int maxOccupancyForRoom(String roomId) {
        Optional<String> typeId = owner.findRoomTypeIdFromSection(roomId);
        if (typeId.isEmpty()) {
            return 1;
        }
        return owner.roomTypeSummaryUiCacheFromSection().stream()
                .filter(t -> typeId.get().equals(t.getRoomTypeId()))
                .findFirst()
                .map(RoomTypeSummaryDto::getMaxOccupancy)
                .orElse(1);
    }

    private static LocalTime parseFlexibleTime(String raw, LocalTime fallback) {
        if (raw == null || raw.isBlank()) {
            return fallback;
        }
        String s = raw.trim();
        try {
            if (s.length() <= 5 && s.contains(":")) {
                String[] p = s.split(":");
                int h = Integer.parseInt(p[0].trim());
                int m = p.length > 1 ? Integer.parseInt(p[1].trim()) : 0;
                return LocalTime.of(h, m);
            }
            return LocalTime.parse(s);
        } catch (Exception e) {
            return fallback;
        }
    }

    private static String nz(String s) {
        return s == null ? "" : s.trim();
    }
}

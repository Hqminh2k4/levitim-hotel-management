package com.levitim.services.impl;

import com.levitim.dao.impl.DepositReceiptDAO;
import com.levitim.dao.impl.DepositReceiptDraftDAO;
import com.levitim.dao.impl.ExtraServiceDAO;
import com.levitim.dao.impl.GuestDetailDAO;
import com.levitim.dao.impl.InvoiceDAO;
import com.levitim.dao.impl.InvoiceDetailDAO;
import com.levitim.dao.impl.PromotionDAO;
import com.levitim.dao.impl.RefundReceiptDAO;
import com.levitim.dao.impl.ReservationDAO;
import com.levitim.dao.impl.ReservationDetailDAO;
import com.levitim.dao.impl.RoomAssetDAO;
import com.levitim.dao.impl.RoomChangeRecordDAO;
import com.levitim.dao.impl.RoomDAO;
import com.levitim.dao.impl.RoomRateDAO;
import com.levitim.dao.impl.RoomTypeDAO;
import com.levitim.dao.impl.ServiceUsageDAO;
import com.levitim.dao.impl.ShiftRecordDAO;
import com.levitim.dao.impl.StayExtensionDAO;
import com.levitim.dao.impl.StaffDAO;
import com.levitim.dao.impl.SurchargePolicyDAO;
import com.levitim.dao.impl.SurchargeRecordDAO;
import com.levitim.config.EnvReader;
import com.levitim.dao.interfaces.IDepositReceiptDAO;
import com.levitim.dao.interfaces.IDepositReceiptDraftDAO;
import com.levitim.dao.interfaces.IExtraServiceDAO;
import com.levitim.dao.interfaces.IGuestDetailDAO;
import com.levitim.dao.interfaces.IInvoiceDAO;
import com.levitim.dao.interfaces.IInvoiceDetailDAO;
import com.levitim.dao.interfaces.IPromotionDAO;
import com.levitim.dao.interfaces.IRefundReceiptDAO;
import com.levitim.dao.interfaces.IRoomAssetDAO;
import com.levitim.dao.interfaces.IRoomChangeRecordDAO;
import com.levitim.dao.interfaces.IReservationDAO;
import com.levitim.dao.interfaces.IReservationDetailDAO;
import com.levitim.dao.interfaces.IRoomDAO;
import com.levitim.dao.interfaces.IRoomRateDAO;
import com.levitim.dao.interfaces.IRoomTypeDAO;
import com.levitim.dao.interfaces.IServiceUsageDAO;
import com.levitim.dao.interfaces.IShiftRecordDAO;
import com.levitim.dao.interfaces.IStayExtensionDAO;
import com.levitim.dao.interfaces.ISurchargePolicyDAO;
import com.levitim.dao.interfaces.ISurchargeRecordDAO;
import com.levitim.dto.booking.BookingStayEstimate;
import com.levitim.dto.booking.BookingStayEstimateLine;
import com.levitim.dto.booking.DamageSurchargeOrderLine;
import com.levitim.dto.booking.DepositDraftLine;
import com.levitim.dto.booking.DepositReceiptSlice;
import com.levitim.dto.booking.PendingDepositRowDto;
import com.levitim.dto.booking.ReservationGuestRoleAssignment;
import com.levitim.dto.booking.RoomTypeSummaryDto;
import com.levitim.dto.booking.ServiceOrderLine;
import com.levitim.dto.booking.ServiceUsageSummary;
import com.levitim.dto.invoice.CheckoutInvoiceChargeLine;
import com.levitim.dto.invoice.CheckoutInvoiceDraft;
import com.levitim.dto.invoice.CheckoutInvoiceRoomBreakdown;
import com.levitim.dto.invoice.CheckoutInvoiceRoomLine;
import com.levitim.dto.invoice.CheckoutInvoiceTotals;
import com.levitim.dto.invoice.CheckoutPaymentRequest;
import com.levitim.entities.ExtraService;
import com.levitim.entities.Guest;
import com.levitim.entities.GuestDetail;
import com.levitim.entities.Promotion;
import com.levitim.entities.Reservation;
import com.levitim.entities.ReservationDetail;
import com.levitim.entities.Room;
import com.levitim.entities.RoomAsset;
import com.levitim.entities.RoomChangeRecord;
import com.levitim.entities.ServiceUsage;
import com.levitim.entities.Staff;
import com.levitim.entities.SurchargePolicy;
import com.levitim.services.ServiceException;
import com.levitim.services.interfaces.IBookingService;
import com.levitim.utils.BookingIds;
import com.levitim.utils.EffectiveDateRanges;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.SQLException;
import java.sql.Time;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public class BookingService implements IBookingService {

    public static final String STATUS_RD_AFTER_CHECK_IN = "CheckedIn";
    private static final String STATUS_CHECKING_OUT = "CheckingOut";
    private static final String STATUS_CHECKED_OUT = "CheckedOut";
    private static final BigDecimal HUNDRED = new BigDecimal("100");
    private static final BigDecimal DEFAULT_REDUCED_VAT_RATE = new BigDecimal("8");
    private static final BigDecimal DEFAULT_STANDARD_VAT_RATE = new BigDecimal("10");
    private static final LocalDate DEFAULT_REDUCED_VAT_UNTIL = LocalDate.of(2026, 12, 31);

    private final IDepositReceiptDAO depositReceiptDAO;
    private final IDepositReceiptDraftDAO depositReceiptDraftDAO;
    private final IRoomTypeDAO roomTypeDAO;
    private final IRoomDAO roomDAO;
    private final IRoomRateDAO roomRateDAO;
    private final IReservationDAO reservationDAO;
    private final IReservationDetailDAO reservationDetailDAO;
    private final ISurchargePolicyDAO surchargePolicyDAO;
    private final ISurchargeRecordDAO surchargeRecordDAO;
    private final IRoomChangeRecordDAO roomChangeRecordDAO;
    private final IShiftRecordDAO shiftRecordDAO;
    private final IInvoiceDAO invoiceDAO;
    private final IInvoiceDetailDAO invoiceDetailDAO;
    private final IGuestDetailDAO guestDetailDAO;
    private final IExtraServiceDAO extraServiceDAO;
    private final IServiceUsageDAO serviceUsageDAO;
    private final IPromotionDAO promotionDAO;
    private final IRefundReceiptDAO refundReceiptDAO;
    private final IRoomAssetDAO roomAssetDAO;
    private final IStayExtensionDAO stayExtensionDAO;

    public BookingService() {
        this(
                new DepositReceiptDAO(),
                new DepositReceiptDraftDAO(),
                new RoomTypeDAO(),
                new RoomDAO(),
                new RoomRateDAO(),
                new ReservationDAO(),
                new ReservationDetailDAO(),
                new SurchargePolicyDAO(),
                new SurchargeRecordDAO(),
                new RoomChangeRecordDAO(),
                new ShiftRecordDAO(),
                new InvoiceDAO(),
                new InvoiceDetailDAO(),
                new GuestDetailDAO(),
                new ExtraServiceDAO(),
                new ServiceUsageDAO(),
                new PromotionDAO(),
                new RefundReceiptDAO(),
                new RoomAssetDAO(),
                new StayExtensionDAO()
        );
    }

    public BookingService(IDepositReceiptDAO depositReceiptDAO,
                          IRoomTypeDAO roomTypeDAO,
                          IRoomDAO roomDAO,
                          IRoomRateDAO roomRateDAO) {
        this(
                depositReceiptDAO,
                new DepositReceiptDraftDAO(),
                roomTypeDAO,
                roomDAO,
                roomRateDAO,
                new ReservationDAO(),
                new ReservationDetailDAO(),
                new SurchargePolicyDAO(),
                new SurchargeRecordDAO(),
                new RoomChangeRecordDAO(),
                new IShiftRecordDAO() {
                    @Override public List<com.levitim.entities.ShiftRecord> findAllOrdered() { return List.of(); }
                    @Override public Optional<com.levitim.entities.ShiftRecord> findById(String id) { return Optional.empty(); }
                    @Override public void insert(com.levitim.entities.ShiftRecord r) {}
                    @Override public int update(com.levitim.entities.ShiftRecord r) { return 0; }
                    @Override public int deleteById(String id) { return 0; }
                    @Override public boolean existsAssignment(String sId, String shId, LocalDateTime d, String ex) { return false; }
                    @Override public Optional<String> findOpenRecordIdForStaff(String sId) { return Optional.of("MOCK_SHIFT_001"); }
                    @Override public Optional<String> findLatestOpenRecordId() { return Optional.of("MOCK_SHIFT_001"); }
                },
                new InvoiceDAO(),
                new InvoiceDetailDAO(),
                new GuestDetailDAO(),
                new ExtraServiceDAO(),
                new ServiceUsageDAO(),
                new PromotionDAO(),
                new RefundReceiptDAO(),
                new RoomAssetDAO(),
                new StayExtensionDAO()
        );
    }

    public BookingService(IDepositReceiptDAO depositReceiptDAO,
                          IRoomTypeDAO roomTypeDAO,
                          IRoomDAO roomDAO,
                          IRoomRateDAO roomRateDAO,
                          IReservationDAO reservationDAO,
                          IReservationDetailDAO reservationDetailDAO) {
        this(
                depositReceiptDAO,
                new DepositReceiptDraftDAO(),
                roomTypeDAO,
                roomDAO,
                roomRateDAO,
                reservationDAO,
                reservationDetailDAO,
                new SurchargePolicyDAO(),
                new SurchargeRecordDAO(),
                new RoomChangeRecordDAO(),
                new ShiftRecordDAO(),
                new InvoiceDAO(),
                new InvoiceDetailDAO(),
                new GuestDetailDAO(),
                new ExtraServiceDAO(),
                new ServiceUsageDAO(),
                new PromotionDAO(),
                new RefundReceiptDAO(),
                new RoomAssetDAO(),
                new StayExtensionDAO()
        );
    }

    public BookingService(IDepositReceiptDAO depositReceiptDAO,
                          IDepositReceiptDraftDAO depositReceiptDraftDAO,
                          IRoomTypeDAO roomTypeDAO,
                          IRoomDAO roomDAO,
                          IRoomRateDAO roomRateDAO,
                          IReservationDAO reservationDAO,
                          IReservationDetailDAO reservationDetailDAO,
                          ISurchargePolicyDAO surchargePolicyDAO,
                          ISurchargeRecordDAO surchargeRecordDAO,
                          IRoomChangeRecordDAO roomChangeRecordDAO,
                          IShiftRecordDAO shiftRecordDAO,
                          IInvoiceDAO invoiceDAO,
                          IInvoiceDetailDAO invoiceDetailDAO,
                          IGuestDetailDAO guestDetailDAO,
                          IExtraServiceDAO extraServiceDAO,
                          IServiceUsageDAO serviceUsageDAO,
                          IPromotionDAO promotionDAO,
                          IRefundReceiptDAO refundReceiptDAO,
                          IRoomAssetDAO roomAssetDAO,
                          IStayExtensionDAO stayExtensionDAO) {
        this.depositReceiptDAO = depositReceiptDAO;
        this.depositReceiptDraftDAO = depositReceiptDraftDAO;
        this.roomTypeDAO = roomTypeDAO;
        this.roomDAO = roomDAO;
        this.roomRateDAO = roomRateDAO;
        this.reservationDAO = reservationDAO;
        this.reservationDetailDAO = reservationDetailDAO;
        this.surchargePolicyDAO = surchargePolicyDAO;
        this.surchargeRecordDAO = surchargeRecordDAO;
        this.roomChangeRecordDAO = roomChangeRecordDAO;
        this.shiftRecordDAO = shiftRecordDAO;
        this.invoiceDAO = invoiceDAO;
        this.invoiceDetailDAO = invoiceDetailDAO;
        this.guestDetailDAO = guestDetailDAO;
        this.extraServiceDAO = extraServiceDAO;
        this.serviceUsageDAO = serviceUsageDAO;
        this.promotionDAO = promotionDAO;
        this.refundReceiptDAO = refundReceiptDAO;
        this.roomAssetDAO = roomAssetDAO;
        this.stayExtensionDAO = stayExtensionDAO;
    }

    @Override
    public List<PendingDepositRowDto> getPendingDepositRows() {
        try {
            return depositReceiptDAO.findPendingDepositRows();
        } catch (SQLException e) {
            throw new ServiceException("Không thể tải danh sách đặt phòng: " + e.getMessage());
        }
    }

    @Override
    public boolean isReservationReadyForPayment(String reservationId) {
        try {
            return depositReceiptDAO.isReservationReadyForPayment(reservationId);
        } catch (SQLException e) {
            throw new ServiceException("Không thể kiểm tra trạng thái thanh toán: " + e.getMessage());
        }
    }

    @Override
    public List<String> getActiveRoomIdsOrdered() {
        try {
            List<String> ids = new ArrayList<>(roomDAO.findActiveRoomIds());
            ids.sort(Comparator.comparingInt(this::trailingNumberForRoom).thenComparing(String::compareToIgnoreCase));
            return ids;
        } catch (SQLException e) {
            throw new ServiceException("Không thể tải danh sách phòng: " + e.getMessage());
        }
    }

    @Override
    public String resolveRoomDisplayName(String roomId) {
        if (roomId == null || roomId.isBlank()) {
            return "";
        }
        String id = roomId.trim();
        try {
            Optional<Room> r = roomDAO.findByRoomId(id);
            if (r.isPresent()) {
                String name = r.get().getRoomName();
                if (name != null && !name.isBlank()) {
                    return name.trim();
                }
            }
        } catch (SQLException e) {
            throw new ServiceException("Không thể tải thông tin phòng: " + e.getMessage());
        }
        return id;
    }

    @Override
    public Map<String, String> getRoomStatusesForIds(List<String> roomIds) {
        if (roomIds == null || roomIds.isEmpty()) {
            return new HashMap<>();
        }
        try {
            return new HashMap<>(roomDAO.findStatusRoomByRoomIds(roomIds));
        } catch (SQLException e) {
            throw new ServiceException("Không thể tải trạng thái phòng: " + e.getMessage());
        }
    }

    @Override
    public Optional<String> findRoomTypeId(String roomId) {
        if (roomId == null || roomId.isBlank()) {
            return Optional.empty();
        }
        try {
            return roomDAO.findByRoomId(roomId.trim()).map(Room::getRoomTypeId);
        } catch (SQLException e) {
            throw new ServiceException("Không tải được loại phòng: " + e.getMessage());
        }
    }

    @Override
    public void startRoomCleaning(String roomId) {
        if (roomId == null || roomId.isBlank()) {
            throw new ServiceException("Thiếu mã phòng.");
        }
        try {
            Room r = roomDAO.findByRoomId(roomId.trim())
                    .orElseThrow(() -> new ServiceException("Không tìm thấy phòng."));
            if (!"Dirty".equalsIgnoreCase(r.getStatusRoom())) {
                throw new ServiceException("Chỉ bắt đầu dọn khi phòng đang ở trạng thái Dirty.");
            }
            int n = roomDAO.updateStatusRoom(r.getRoomId(), "Cleaning");
            if (n == 0) {
                throw new ServiceException("Không cập nhật được trạng thái phòng.");
            }
        } catch (SQLException e) {
            throw new ServiceException("Lỗi dọn dẹp: " + e.getMessage());
        }
    }

    @Override
    public void markRoomVacantReady(String roomId) {
        if (roomId == null || roomId.isBlank()) {
            throw new ServiceException("Thiếu mã phòng.");
        }
        try {
            Room r = roomDAO.findByRoomId(roomId.trim())
                    .orElseThrow(() -> new ServiceException("Không tìm thấy phòng."));
            String st = r.getStatusRoom();
            if (!"Cleaning".equalsIgnoreCase(st) && !"Maintenance".equalsIgnoreCase(st)) {
                throw new ServiceException("Chỉ đánh dấu sẵn sàng khi phòng đang Cleaning hoặc Maintenance.");
            }
            int n = roomDAO.updateStatusRoom(r.getRoomId(), "Vacant");
            if (n == 0) {
                throw new ServiceException("Không cập nhật được trạng thái phòng.");
            }
        } catch (SQLException e) {
            throw new ServiceException("Lỗi cập nhật phòng sẵn sàng: " + e.getMessage());
        }
    }

    private int trailingNumberForRoom(String roomId) {
        if (roomId == null) {
            return Integer.MAX_VALUE;
        }
        String digits = roomId.replaceAll("\\D+", "");
        if (digits.isEmpty()) {
            return Integer.MAX_VALUE;
        }
        try {
            return Integer.parseInt(digits);
        } catch (NumberFormatException ex) {
            return Integer.MAX_VALUE;
        }
    }

    @Override
    public List<RoomTypeSummaryDto> getRoomTypeSummaries() {
        try {
            List<IRoomTypeDAO.RoomTypeRow> types = roomTypeDAO.findAllActive();
            Map<String, IRoomDAO.RoomCountRow> counts = roomDAO.countByRoomType();
            Map<String, Map<Integer, BigDecimal>> priceMap = roomRateDAO.findCurrentPriceMap();
            List<RoomTypeSummaryDto> out = new ArrayList<>();
            for (IRoomTypeDAO.RoomTypeRow t : types) {
                IRoomDAO.RoomCountRow c = counts.get(t.roomTypeId());
                int total = c != null ? c.totalRooms() : 0;
                int vacant = c != null ? c.vacantCount() : 0;
                Map<Integer, BigDecimal> p = priceMap.getOrDefault(t.roomTypeId(), Map.of());
                BigDecimal night = p.get(0);
                BigDecimal hour = p.get(1);
                out.add(new RoomTypeSummaryDto(
                        t.roomTypeId(),
                        t.typeName(),
                        t.maxOccupancy(),
                        vacant,
                        total,
                        night,
                        hour
                ));
            }
            return out;
        } catch (SQLException e) {
            throw new ServiceException("Không thể tải loại phòng / giá: " + e.getMessage());
        }
    }

    @Override
    public BookingStayEstimate estimateStayForRooms(List<String> roomIds,
                                                    LocalDateTime checkIn,
                                                    LocalDateTime checkOut,
                                                    boolean useHourlyRentalUnits,
                                                    boolean applyDepositRulePreBooked,
                                                    int minBillableUnits) {
        if (roomIds == null || roomIds.isEmpty()) {
            return BookingStayEstimate.empty();
        }
        if (checkIn == null || checkOut == null) {
            throw new ServiceException("Thiếu thời gian nhận/trả để ước tính giá.");
        }
        if (!checkOut.isAfter(checkIn)) {
            throw new ServiceException("Thời gian trả phải sau thời gian nhận.");
        }
        int minU = Math.max(1, minBillableUnits);
        final long units;
        final String unitLabelVi;
        if (useHourlyRentalUnits) {
            long minutes = Duration.between(checkIn, checkOut).toMinutes();
            long hours = Math.max(minU, (minutes + 59) / 60);
            units = hours;
            unitLabelVi = "giờ";
        } else {
            long days = ChronoUnit.DAYS.between(checkIn.toLocalDate(), checkOut.toLocalDate());
            units = Math.max(minU, days);
            unitLabelVi = "đêm";
        }

        List<RoomTypeSummaryDto> summaries = getRoomTypeSummaries();
        Map<String, RoomTypeSummaryDto> byType = new HashMap<>();
        for (RoomTypeSummaryDto s : summaries) {
            byType.put(s.getRoomTypeId(), s);
        }

        List<BookingStayEstimateLine> lines = new ArrayList<>();
        BigDecimal subtotal = BigDecimal.ZERO;

        for (String rawId : roomIds) {
            if (rawId == null || rawId.isBlank()) {
                continue;
            }
            String rid = rawId.trim();
            Optional<String> typeIdOpt = findRoomTypeId(rid);
            if (typeIdOpt.isEmpty()) {
                continue;
            }
            RoomTypeSummaryDto typeDto = byType.get(typeIdOpt.get());
            String typeName = typeDto != null ? typeDto.getTypeName() : typeIdOpt.get();
            BigDecimal unitPrice = BigDecimal.ZERO;
            if (typeDto != null) {
                if (useHourlyRentalUnits) {
                    if (typeDto.getHourlyPrice() != null) {
                        unitPrice = typeDto.getHourlyPrice();
                    } else if (typeDto.getNightlyPrice() != null) {
                        unitPrice = typeDto.getNightlyPrice();
                    }
                } else {
                    if (typeDto.getNightlyPrice() != null) {
                        unitPrice = typeDto.getNightlyPrice();
                    } else if (typeDto.getHourlyPrice() != null) {
                        unitPrice = typeDto.getHourlyPrice();
                    }
                }
            }
            BigDecimal lineTotal = unitPrice.multiply(BigDecimal.valueOf(units));
            if (!useHourlyRentalUnits) {
                lineTotal = lineTotal.add(earlyCheckInSurcharge(typeIdOpt.get(), checkIn, unitPrice));
            }
            String disp = resolveRoomDisplayName(rid);
            lines.add(new BookingStayEstimateLine(disp, typeName, units, unitLabelVi, unitPrice, lineTotal));
            subtotal = subtotal.add(lineTotal);
        }

        BigDecimal deposit = BigDecimal.ZERO;
        if (applyDepositRulePreBooked && !useHourlyRentalUnits) {
            for (BookingStayEstimateLine line : lines) {
                if (line.unitPrice() != null) {
                    deposit = deposit.add(line.unitPrice().multiply(new BigDecimal("0.5")).setScale(0, RoundingMode.HALF_UP));
                }
            }
        }
        return new BookingStayEstimate(subtotal, deposit, units, unitLabelVi, List.copyOf(lines));
    }

    private BigDecimal earlyCheckInSurcharge(String roomTypeId, LocalDateTime checkIn, BigDecimal nightlyPrice) {
        if (roomTypeId == null || checkIn == null || nightlyPrice == null || nightlyPrice.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO;
        }
        try {
            Optional<SurchargePolicy> opt = surchargePolicyDAO.findEffective(roomTypeId, "EarlyCheckIn", checkIn);
            if (opt.isEmpty()) {
                return BigDecimal.ZERO;
            }
            SurchargePolicy policy = opt.get();
            if (!isTimeInsidePolicyWindow(checkIn.toLocalTime(), policy.getTimeFrom(), policy.getTimeTo())) {
                return BigDecimal.ZERO;
            }
            BigDecimal percent = policy.getPenaltyPercent();
            if (percent == null || percent.compareTo(BigDecimal.ZERO) <= 0) {
                return BigDecimal.ZERO;
            }
            return nightlyPrice.multiply(percent).divide(HUNDRED, 0, RoundingMode.HALF_UP);
        } catch (SQLException ignored) {
            return BigDecimal.ZERO;
        }
    }

    private static boolean isTimeInsidePolicyWindow(LocalTime time, LocalTime from, LocalTime to) {
        if (time == null) {
            return false;
        }
        if (from == null && to == null) {
            return true;
        }
        if (from == null) {
            return time.isBefore(to);
        }
        if (to == null) {
            return !time.isBefore(from);
        }
        if (from.equals(to)) {
            return true;
        }
        if (from.isBefore(to)) {
            return !time.isBefore(from) && time.isBefore(to);
        }
        return !time.isBefore(from) || time.isBefore(to);
    }

    @Override
    public void collectDeposit(String staffId,
                               String reservationDetailId,
                               BigDecimal amount,
                               boolean bankTransfer,
                               String remarks) {
        collectDeposit(null, staffId, reservationDetailId, amount, bankTransfer, remarks);
    }

    @Override
    public void collectDeposit(String receiptId,
                               String staffId,
                               String reservationDetailId,
                               BigDecimal amount,
                               boolean bankTransfer,
                               String remarks) {
        if (staffId == null || staffId.isBlank()) {
            throw new ServiceException("Thiếu staffId phiên đăng nhập.");
        }
        if (reservationDetailId == null || reservationDetailId.isBlank()) {
            throw new ServiceException("Vui lòng chọn dòng đặt phòng cần thu cọc.");
        }
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ServiceException("Số tiền cọc phải lớn hơn 0.");
        }
        String resolvedReceiptId = (receiptId == null || receiptId.isBlank()) ? generateReceiptId() : receiptId.trim();
        try {
            String openShiftId = shiftRecordDAO.findOpenRecordIdForStaff(staffId.trim())
                    .orElseThrow(() -> new ServiceException("Không tìm thấy ca làm việc đang mở của bạn. Vui lòng mở ca trước khi thực hiện giao dịch thu cọc."));
            depositReceiptDAO.insertDepositReceipt(
                    resolvedReceiptId,
                    staffId.trim(),
                    openShiftId,
                    reservationDetailId.trim(),
                    amount,
                    bankTransfer,
                    remarks,
                    LocalDateTime.now()
            );
        } catch (SQLException e) {
            throw new ServiceException("Không thể lưu phiếu thu cọc: " + e.getMessage());
        }
    }

    @Override
    public void replaceDepositReceiptDrafts(String reservationId, List<DepositDraftLine> lines) {
        if (reservationId == null || reservationId.isBlank()) {
            throw new ServiceException("Thiếu mã phiếu đặt phòng.");
        }
        if (lines == null || lines.isEmpty()) {
            throw new ServiceException("Không có dòng cọc dự kiến.");
        }
        try {
            depositReceiptDraftDAO.replaceDraftsForReservation(reservationId.trim(), lines);
        } catch (SQLException e) {
            throw new ServiceException("Không lưu được phiếu cọc chờ (DepositReceiptDraft). Chạy script tạo bảng trong docs/final.sql hoặc kiểm tra DB: " + e.getMessage());
        }
    }

    @Override
    public void clearDepositReceiptDrafts(String reservationId) {
        if (reservationId == null || reservationId.isBlank()) {
            return;
        }
        try {
            depositReceiptDraftDAO.deleteByReservationId(reservationId.trim());
        } catch (SQLException e) {
            throw new ServiceException("Không xóa được phiếu cọc chờ: " + e.getMessage());
        }
    }

    @Override
    public void ensureCanCollectDeposit(String staffId) {
        if (staffId == null || staffId.isBlank()) {
            throw new ServiceException("Thiếu staffId phiên đăng nhập.");
        }
        try {
            shiftRecordDAO.findOpenRecordIdForStaff(staffId.trim())
                    .orElseThrow(() -> new ServiceException("Không tìm thấy ca làm việc đang mở của bạn. Vui lòng mở ca trước khi thực hiện giao dịch thu cọc."));
        } catch (SQLException e) {
            throw new ServiceException("Không kiểm tra được ca làm trước khi thu cọc: " + e.getMessage());
        }
    }

    @Override
    public void cancelUnpaidPreBookedReservation(String reservationId) {
        if (reservationId == null || reservationId.isBlank()) {
            return;
        }
        String rid = reservationId.trim();
        try {
            Reservation r = loadReservationOrThrow(rid);
            if (!"PreBooked".equalsIgnoreCase(r.getBookingType())) {
                return;
            }
            if ("Cancelled".equalsIgnoreCase(r.getStatusReservation())) {
                return;
            }
            BigDecimal collected = depositReceiptDAO.sumDepositAmountForReservation(rid);
            if (collected != null && collected.compareTo(BigDecimal.ZERO) > 0) {
                throw new ServiceException("Phiếu đã có tiền cọc, hãy dùng chức năng hủy đặt phòng để lập phiếu hoàn.");
            }
            List<ReservationDetail> details = reservationDetailDAO.findByReservationId(rid);
            for (ReservationDetail detail : details) {
                if (detail == null || !"Pending".equalsIgnoreCase(detail.getStatusRD())) {
                    continue;
                }
                reservationDetailDAO.updateStatusRD(detail.getDetailId(), "Cancelled");
                Optional<Room> room = roomDAO.findByRoomId(detail.getRoomId());
                if (room.isPresent() && "Reserved".equalsIgnoreCase(room.get().getStatusRoom())) {
                    roomDAO.updateStatusRoom(detail.getRoomId(), "Vacant");
                }
            }
            reservationDAO.updateStatusReservation(rid, "Cancelled");
            clearDepositReceiptDrafts(rid);
        } catch (ServiceException e) {
            throw e;
        } catch (SQLException e) {
            throw new ServiceException("Không hủy được phiếu chưa thu cọc: " + e.getMessage());
        }
    }

    @Override
    public List<PendingDepositRowDto> filterRowsByReservationId(List<PendingDepositRowDto> rows, String reservationId) {
        if (rows == null) {
            return List.of();
        }
        if (reservationId == null || reservationId.isBlank()) {
            return new ArrayList<>(rows);
        }
        String key = reservationId.trim();
        String keyLower = key.toLowerCase();
        String phoneDigits = digitsOnly(key);
        boolean phoneLookup = key.matches("[\\d\\s+().-]+") && phoneDigits.length() >= 4;
        return rows.stream()
                .filter(r -> equalsIgnoreCase(r.getReservationId(), keyLower)
                        || equalsIgnoreCase(r.getReservationDetailId(), keyLower)
                        || (phoneLookup && containsPhoneDigits(r.getRepresentativeGuestPhone(), phoneDigits)))
                .toList();
    }

    private static boolean equalsIgnoreCase(String value, String normalizedNeedle) {
        return value != null && normalizedNeedle != null && value.toLowerCase().equals(normalizedNeedle);
    }

    private static boolean containsPhoneDigits(String phone, String queryDigits) {
        return queryDigits != null
                && !queryDigits.isBlank()
                && phone != null
                && digitsOnly(phone).contains(queryDigits);
    }

    private static String digitsOnly(String value) {
        if (value == null || value.isBlank()) {
            return "";
        }
        return value.replaceAll("\\D+", "");
    }

    @Override
    public void checkInPreBookedDetail(String reservationDetailId, String staffId) {
        checkInPreBookedDetailByIdentity(reservationDetailId, staffId, null);
    }

    @Override
    public void checkInPreBookedDetailByIdentity(String reservationDetailId, String staffId, String identityCard) {
        if (staffId == null || staffId.isBlank()) {
            throw new ServiceException("Thiếu nhân viên đăng nhập để nhận phòng.");
        }
        if (reservationDetailId == null || reservationDetailId.isBlank()) {
            throw new ServiceException("Thiếu mã chi tiết đặt phòng.");
        }
        String detailId = reservationDetailId.trim();
        try {
            Optional<ReservationDetail> detailOpt = reservationDetailDAO.findByDetailId(detailId);
            if (detailOpt.isEmpty()) {
                throw new ServiceException("Không tìm thấy chi tiết đặt phòng.");
            }
            ReservationDetail detail = detailOpt.get();
            Optional<Reservation> resOpt = reservationDAO.findById(detail.getReservationId());
            if (resOpt.isEmpty()) {
                throw new ServiceException("Không tìm thấy phiếu đặt phòng.");
            }
            Reservation reservation = resOpt.get();
            if ("Cancelled".equalsIgnoreCase(reservation.getStatusReservation())) {
                throw new ServiceException("Phiếu đặt phòng đã hủy, không thể nhận phòng.");
            }
            if (!"PreBooked".equalsIgnoreCase(reservation.getBookingType())) {
                throw new ServiceException("Chỉ áp dụng nhận phòng cho khách đặt trước.");
            }
            List<ReservationDetail> allDetails = reservationDetailDAO.findByReservationId(reservation.getReservationId());
            List<String> roomIds = allDetails.stream().map(ReservationDetail::getRoomId).toList();
            BookingStayEstimate est = estimateStayForRooms(
                    roomIds,
                    reservation.getExpectedCheckIn(),
                    reservation.getExpectedCheckOut(),
                    false,
                    true,
                    1
            );
            BigDecimal requiredDeposit = est.depositRecommended();
            BigDecimal collected = depositReceiptDAO.sumDepositAmountForReservation(reservation.getReservationId());
            if (collected == null || collected.compareTo(requiredDeposit) < 0) {
                throw new ServiceException("Phiếu đặt trước chưa thanh toán đủ tiền cọc. Yêu cầu: " + requiredDeposit + ", đã thu: " + (collected == null ? BigDecimal.ZERO : collected));
            }
            if (!"Pending".equals(detail.getStatusRD())) {
                throw new ServiceException("Chỉ nhận phòng khi chi tiết đang ở trạng thái chờ nhận phòng.");
            }
            String cccd = identityCard != null ? identityCard.trim() : "";
            if (!cccd.isBlank()) {
                boolean inReservation = guestDetailDAO.existsGuestIdentityInReservation(reservation.getReservationId(), cccd);
                if (!inReservation) {
                    throw new ServiceException("CCCD/Hộ chiếu không nằm trong danh sách khách của phiếu " + reservation.getReservationId() + ".");
                }
                int assigned = guestDetailDAO.assignDetailForGuestIdentity(reservation.getReservationId(), cccd, detailId);
                if (assigned == 0) {
                    throw new ServiceException("Khách đã được gán phòng khác hoặc không thể gán vào chi tiết nhận phòng này.");
                }
            }
            LocalDateTime now = LocalDateTime.now();
            int n = reservationDetailDAO.updateCheckIn(detailId, now, STATUS_RD_AFTER_CHECK_IN);
            if (n == 0) {
                throw new ServiceException("Không cập nhật được nhận phòng (0 dòng).");
            }
            if ("Pending".equalsIgnoreCase(reservation.getStatusReservation())) {
                reservationDAO.updateStatusReservation(reservation.getReservationId(), "CheckedIn");
            }
            roomDAO.updateStatusRoom(detail.getRoomId(), "Occupied");
            tryRecordEarlyCheckInSurcharge(detail, reservation, staffId.trim(), now);
        } catch (SQLException e) {
            throw new ServiceException("Lỗi khi nhận phòng: " + e.getMessage());
        }
    }

    private void tryRecordEarlyCheckInSurcharge(ReservationDetail detail,
                                                Reservation reservation,
                                                String staffId,
                                                LocalDateTime checkInTime) throws SQLException {
        if (reservation.getExpectedCheckIn() == null || checkInTime == null) {
            return;
        }
        if (Boolean.TRUE.equals(detail.getRentalType())) {
            return;
        }
        if (!checkInTime.isBefore(reservation.getExpectedCheckIn())) {
            return;
        }
        Optional<Room> roomOpt = roomDAO.findByRoomId(detail.getRoomId());
        if (roomOpt.isEmpty()) {
            return;
        }
        Optional<SurchargePolicy> polOpt = surchargePolicyDAO.findEffective(
                roomOpt.get().getRoomTypeId(), "EarlyCheckIn", checkInTime);
        if (polOpt.isEmpty()) {
            return;
        }
        SurchargePolicy pol = polOpt.get();
        LocalTime t = checkInTime.toLocalTime();
        if (pol.getTimeFrom() != null && pol.getTimeTo() != null) {
            if (t.isBefore(pol.getTimeFrom()) || t.isAfter(pol.getTimeTo())) {
                return;
            }
        }
        String surchargeId = BookingIds.prefixed("SR");
        surchargeRecordDAO.insertSurchargeRecord(
                surchargeId,
                detail.getDetailId(),
                staffId,
                "Phụ thu nhận phòng sớm",
                checkInTime);
        Time st = pol.getTimeFrom() != null ? Time.valueOf(pol.getTimeFrom()) : Time.valueOf(LocalTime.MIDNIGHT);
        Time en = pol.getTimeTo() != null ? Time.valueOf(pol.getTimeTo()) : Time.valueOf(LocalTime.of(23, 59, 59));
        int minSafe = pol.getMinSafeTime() != null ? pol.getMinSafeTime() : 0;
        surchargeRecordDAO.insertTimeSurchargeDetail(
                BookingIds.prefixed("TS"),
                surchargeId,
                pol.getPolicyId(),
                "EarlyCheckIn",
                st,
                en,
                pol.getPenaltyPercent(),
                minSafe);
    }

    @Override
    public void startRoomInspection(String reservationDetailId) {
        startRoomInspection(reservationDetailId, null);
    }

    @Override
    public void startRoomInspection(String reservationDetailId, String staffId) {
        String detailId = requireDetailId(reservationDetailId);
        try {
            ReservationDetail d = loadDetailOrThrow(detailId);
            if (!"CheckedIn".equals(d.getStatusRD())) {
            throw new ServiceException("Chỉ kiểm tra phòng khi khách đang lưu trú.");
            }
            LocalDateTime actualCheckout = LocalDateTime.now();
            int n = reservationDetailDAO.updateCheckOut(detailId, actualCheckout, STATUS_CHECKING_OUT);
            if (n == 0) {
                throw new ServiceException("Không cập nhật được trạng thái kiểm tra phòng.");
            }
            if (staffId != null && !staffId.isBlank()) {
                Reservation reservation = loadReservationOrThrow(d.getReservationId());
                recordLateCheckoutSurchargeIfNeeded(d, reservation, staffId.trim(), actualCheckout);
            }
        } catch (SQLException e) {
            throw new ServiceException("Lỗi kiểm tra phòng: " + e.getMessage());
        }
    }

    private void recordLateCheckoutSurchargeIfNeeded(ReservationDetail detail,
                                                     Reservation reservation,
                                                     String staffId,
                                                     LocalDateTime actualCheckout) throws SQLException {
        if (reservation.getExpectedCheckOut() == null || actualCheckout == null || !actualCheckout.isAfter(reservation.getExpectedCheckOut())) {
            return;
        }
        if ("WalkIn".equalsIgnoreCase(reservation.getBookingType()) && Boolean.TRUE.equals(detail.getRentalType())) {
            return;
        }
        Optional<Room> roomOpt = roomDAO.findByRoomId(detail.getRoomId());
        if (roomOpt.isEmpty()) {
            return;
        }
        String category = Boolean.TRUE.equals(detail.getRentalType()) ? "LateCheckOutByHour" : "LateCheckOutByNight";
        Optional<SurchargePolicy> policyOpt = surchargePolicyDAO.findEffective(roomOpt.get().getRoomTypeId(), category, actualCheckout);
        if (policyOpt.isEmpty()) {
            return;
        }
        SurchargePolicy policy = policyOpt.get();
        long lateMinutes = Duration.between(reservation.getExpectedCheckOut(), actualCheckout).toMinutes();
        int safeMinutes = policy.getMinSafeTime() != null ? policy.getMinSafeTime() : 0;
        if (lateMinutes <= safeMinutes) {
            return;
        }
        String surchargeId = BookingIds.prefixed("SR");
        surchargeRecordDAO.insertSurchargeRecord(
                surchargeId,
                detail.getDetailId(),
                staffId,
                "Phụ thu trả trễ",
                actualCheckout);
        Time st = Time.valueOf(policy.getTimeFrom() != null ? policy.getTimeFrom() : reservation.getExpectedCheckOut().toLocalTime());
        Time en = Time.valueOf(policy.getTimeTo() != null ? policy.getTimeTo() : actualCheckout.toLocalTime());
        surchargeRecordDAO.insertTimeSurchargeDetail(
                BookingIds.prefixed("TS"),
                surchargeId,
                policy.getPolicyId(),
                category,
                st,
                en,
                policy.getPenaltyPercent(),
                safeMinutes);
    }

    @Override
    public void completeCheckout(String reservationDetailId) {
        String detailId = requireDetailId(reservationDetailId);
        try {
            ReservationDetail d = loadDetailOrThrow(detailId);
            if (!STATUS_CHECKING_OUT.equals(d.getStatusRD())) {
            throw new ServiceException("Chỉ trả phòng sau bước kiểm tra phòng.");
            }
            int n = reservationDetailDAO.updateStatusRD(detailId, STATUS_CHECKED_OUT);
            if (n == 0) {
                throw new ServiceException("Không cập nhật được trả phòng.");
            }
            roomDAO.updateStatusRoom(d.getRoomId(), "Dirty");
        } catch (SQLException e) {
            throw new ServiceException("Lỗi trả phòng: " + e.getMessage());
        }
    }

    @Override
    public void cancelPendingDetail(String reservationDetailId, String staffId) {
        if (staffId == null || staffId.isBlank()) {
            throw new ServiceException("Thiếu nhân viên thực hiện.");
        }
        String detailId = requireDetailId(reservationDetailId);
        String sid = staffId.trim();
        try {
            ReservationDetail d = loadDetailOrThrow(detailId);
            Reservation r = loadReservationOrThrow(d.getReservationId());
            if (!"Pending".equals(d.getStatusRD())) {
                throw new ServiceException("Chỉ hủy khi chi tiết còn ở trạng thái chờ nhận phòng.");
            }
            if (!"PreBooked".equalsIgnoreCase(r.getBookingType())) {
                throw new ServiceException("Chỉ hủy phòng theo cách này với khách đặt trước.");
            }
            LocalDateTime cancelTime = LocalDateTime.now();
            CancellationRefundRule rule = resolveCancelRefundRule(r.getBookingDate(), r.getExpectedCheckIn(), cancelTime);
            List<DepositReceiptSlice> slices = depositReceiptDAO.listDepositReceiptsForDetail(detailId);
            BigDecimal currentDeposit = slices.stream()
                    .map(DepositReceiptSlice::depositAmount)
                    .filter(v -> v != null)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal currentRefund = currentDeposit
                    .multiply(rule.refundPercent())
                    .divide(HUNDRED, 2, RoundingMode.HALF_UP);
            String cancellationInvoiceShiftId = null;
            BigDecimal retentionAfterCancel = currentDeposit.subtract(currentRefund).setScale(2, RoundingMode.HALF_UP);
            boolean hasRetentionAfterCancel = retentionAfterCancel.compareTo(BigDecimal.ZERO) > 0;
            if (hasRetentionAfterCancel && !invoiceDAO.existsForReservation(r.getReservationId())) {
                BigDecimal requiredRetention = retentionAfterCancel.setScale(0, RoundingMode.HALF_UP);
                cancellationInvoiceShiftId = resolveOpenShiftIdForRevenue(sid)
                        .orElseThrow(() -> new ServiceException(
                                "Không có ca làm đang mở. Trường hợp hủy này có doanh thu giữ cọc "
                                        + requiredRetention
                                        + "đ nên cần mở ca trước khi xác nhận hoàn tiền."));
            }
            String openShiftId = shiftRecordDAO.findOpenRecordIdForStaff(sid)
                    .orElseThrow(() -> new ServiceException("Không tìm thấy ca làm việc đang mở của bạn. Vui lòng mở ca trước khi thực hiện giao dịch hoàn cọc."));
            for (DepositReceiptSlice s : slices) {
                BigDecimal refundAmt = s.depositAmount()
                        .multiply(rule.refundPercent())
                        .divide(HUNDRED, 2, RoundingMode.HALF_UP);
                refundReceiptDAO.insert(
                        BookingIds.prefixed("RF"),
                        sid,
                        openShiftId,
                        s.receiptId(),
                        refundAmt,
                        cancelTime,
                        s.bankTransfer(),
                        "Hoàn cọc khi hủy đặt trước: " + rule.policyLabel()
                                + ", còn " + rule.hoursBeforeCheckIn() + " giờ trước nhận phòng.");
            }
            reservationDetailDAO.updateStatusRD(detailId, "Cancelled");
            Optional<Room> room = roomDAO.findByRoomId(d.getRoomId());
            if (room.isPresent() && ("Reserved".equals(room.get().getStatusRoom()) || "Occupied".equals(room.get().getStatusRoom()))) {
                roomDAO.updateStatusRoom(d.getRoomId(), "Vacant");
            }
            String resId = r.getReservationId();
            List<ReservationDetail> fresh = reservationDetailDAO.findByReservationId(resId);
            boolean allCancelled = fresh.stream().allMatch(x -> "Cancelled".equals(x.getStatusRD()));
            if (allCancelled) {
                reservationDAO.updateStatusReservation(resId, "Cancelled");
            }
            if (hasRetentionAfterCancel || allCancelled) {
                issueCancellationRetentionInvoiceIfNeeded(resId, sid, fresh, r, cancellationInvoiceShiftId);
            }
        } catch (ServiceException e) {
            throw e;
        } catch (SQLException e) {
            throw new ServiceException("Lỗi hủy phòng: " + e.getMessage());
        }
    }

    @Override
    public void markNoShowPreBookedDetail(String reservationDetailId) {
        throw new ServiceException("Cần nhân viên thực hiện để lập hóa đơn giữ 100% cọc khách vắng mặt.");
    }

    @Override
    public void markNoShowPreBookedDetail(String reservationDetailId, String staffId) {
        if (staffId == null || staffId.isBlank()) {
            throw new ServiceException("Cần nhân viên thực hiện để lập hóa đơn giữ 100% cọc khách vắng mặt.");
        }
        String detailId = requireDetailId(reservationDetailId);
        try {
            ReservationDetail d = loadDetailOrThrow(detailId);
            Reservation r = loadReservationOrThrow(d.getReservationId());
            if (!"PreBooked".equalsIgnoreCase(r.getBookingType())) {
                throw new ServiceException("Chỉ đánh dấu vắng mặt cho đặt trước.");
            }
            if (!"Pending".equals(d.getStatusRD())) {
                    throw new ServiceException("Chỉ áp dụng khi chi tiết đang chờ nhận phòng.");
            }
            if (r.getExpectedCheckIn() != null) {
                LocalDateTime noShowEligibleAt = r.getExpectedCheckIn().toLocalDate().plusDays(1).atStartOfDay();
                if (LocalDateTime.now().isBefore(noShowEligibleAt)) {
                    throw new ServiceException("Chỉ chuyển vắng mặt sau "
                            + noShowEligibleAt
                            + " nếu khách vẫn chưa nhận phòng.");
                }
            }
            reservationDetailDAO.updateStatusRD(detailId, "NoShow");
            roomDAO.updateStatusRoom(d.getRoomId(), "Vacant");
            issueNoShowDepositInvoiceForDetailIfNeeded(r.getReservationId(), staffId.trim(), d, r);
            List<ReservationDetail> fresh = reservationDetailDAO.findByReservationId(r.getReservationId());
            if (fresh.stream().allMatch(x -> "NoShow".equals(x.getStatusRD()) || "Cancelled".equals(x.getStatusRD()))) {
                reservationDAO.updateStatusReservation(r.getReservationId(), "NoShow");
            }
        } catch (SQLException e) {
            throw new ServiceException("Lỗi vắng mặt: " + e.getMessage());
        }
    }

    @Override
    public void changeRoomForDetail(String reservationDetailId, String newRoomId, String staffId, String remarks) {
        changeRoomForDetail(reservationDetailId, newRoomId, staffId, remarks, LocalDateTime.now());
    }

    @Override
    public void changeRoomForDetail(String reservationDetailId,
                                    String newRoomId,
                                    String staffId,
                                    String remarks,
                                    LocalDateTime effectiveFrom) {
        if (staffId == null || staffId.isBlank()) {
            throw new ServiceException("Thiếu nhân viên thực hiện.");
        }
        String detailId = requireDetailId(reservationDetailId);
        if (newRoomId == null || newRoomId.isBlank()) {
            throw new ServiceException("Thiếu mã phòng mới.");
        }
        String newR = newRoomId.trim();
        try {
            ReservationDetail d = loadDetailOrThrow(detailId);
            Reservation r = loadReservationOrThrow(d.getReservationId());
            if ("Cancelled".equalsIgnoreCase(r.getStatusReservation())) {
                throw new ServiceException("Phiếu đã hủy.");
            }
            boolean beforeStay = "Pending".equals(d.getStatusRD());
            boolean inStay = "CheckedIn".equals(d.getStatusRD());
            if (!beforeStay && !inStay) {
                throw new ServiceException("Chỉ đổi phòng khi đang chờ nhận phòng hoặc đang lưu trú.");
            }
            if (newR.equalsIgnoreCase(d.getRoomId())) {
                throw new ServiceException("Phòng mới trùng phòng hiện tại.");
            }
            Room newRoom = roomDAO.findByRoomId(newR).orElseThrow(() -> new ServiceException("Không tìm thấy phòng mới."));
            if (Boolean.FALSE.equals(newRoom.getIsActive())) {
                throw new ServiceException("Phòng mới không hoạt động.");
            }
            if (!"Vacant".equals(newRoom.getStatusRoom())) {
                throw new ServiceException("Phòng mới phải đang trống (Vacant).");
            }
            BigDecimal newPrice = nightlyRateForRoomType(newRoom.getRoomTypeId());
            BigDecimal oldPrice = d.getActualRentalPrice();
            if (newPrice.compareTo(oldPrice) < 0) {
                throw new ServiceException("Giá phòng mới không được thấp hơn giá hiện tại (chỉ đổi ngang giá trở lên).");
            }
            if (beforeStay && newPrice.compareTo(oldPrice) > 0) {
                BigDecimal requiredDeposit = newPrice.divide(BigDecimal.valueOf(2), 0, RoundingMode.HALF_UP);
                BigDecimal collectedDeposit = depositReceiptDAO.sumDepositAmountForDetail(detailId);
                BigDecimal missingDeposit = requiredDeposit.subtract(collectedDeposit != null ? collectedDeposit : BigDecimal.ZERO);
                if (missingDeposit.compareTo(BigDecimal.ZERO) > 0) {
                    throw new ServiceException("Cần thu thêm cọc " + missingDeposit.setScale(0, RoundingMode.HALF_UP)
                            + "đ trước khi đổi sang phòng giá cao hơn.");
                }
            }
            String rid = BookingIds.prefixed("RC");
            roomChangeRecordDAO.insert(
                    rid,
                    detailId,
                    d.getRoomId(),
                    newR,
                    oldPrice,
                    newPrice,
                    remarks,
                    effectiveFrom != null ? effectiveFrom : LocalDateTime.now(),
                    LocalDateTime.now(),
                    staffId.trim());
            reservationDetailDAO.updateRoomAndPrice(detailId, newR, newPrice, null);
            roomDAO.updateStatusRoom(d.getRoomId(), "Vacant");
            roomDAO.updateStatusRoom(newR, inStay ? "Occupied" : "Reserved");
        } catch (ServiceException e) {
            throw e;
        } catch (SQLException e) {
            throw new ServiceException("Lỗi đổi phòng: " + e.getMessage());
        }
    }

    @Override
    public String createWalkInReservation(String staffId, String roomId, LocalDateTime expectedCheckIn, LocalDateTime expectedCheckOut) {
        if (staffId == null || staffId.isBlank()) {
            throw new ServiceException("Thiếu nhân viên.");
        }
        if (roomId == null || roomId.isBlank()) {
            throw new ServiceException("Thiếu mã phòng.");
        }
        if (expectedCheckIn == null || expectedCheckOut == null || !expectedCheckIn.isBefore(expectedCheckOut)) {
            throw new ServiceException("Thời gian nhận/trả không hợp lệ.");
        }
        try {
            Room room = roomDAO.findByRoomId(roomId.trim()).orElseThrow(() -> new ServiceException("Không tìm thấy phòng."));
            if (!"Vacant".equals(room.getStatusRoom())) {
            throw new ServiceException("Phòng không trống, không thể tạo phiếu khách vãng lai.");
            }
            BigDecimal price = nightlyRateForRoomType(room.getRoomTypeId());
            String resId = BookingIds.prefixed("RSV");
            String detId = BookingIds.prefixed("RD");
            Reservation res = new Reservation();
            res.setReservationId(resId);
            res.setStaffId(staffId.trim());
            res.setExpectedCheckIn(expectedCheckIn);
            res.setExpectedCheckOut(expectedCheckOut);
            res.setAdultCount(1);
            res.setBookingType("WalkIn");
            res.setStatusReservation("CheckedIn");
            reservationDAO.insertReservation(res);
            ReservationDetail det = new ReservationDetail();
            det.setDetailId(detId);
            det.setReservationId(resId);
            det.setRoomId(room.getRoomId());
            det.setActualRentalPrice(price);
            det.setRentalType(false);
            det.setStatusRD(STATUS_RD_AFTER_CHECK_IN);
            reservationDetailDAO.insertDetail(det);
            reservationDetailDAO.updateCheckIn(detId, LocalDateTime.now(), STATUS_RD_AFTER_CHECK_IN);
            roomDAO.updateStatusRoom(room.getRoomId(), "Occupied");
            return resId;
        } catch (ServiceException e) {
            throw e;
        } catch (SQLException e) {
            throw new ServiceException("Lỗi tạo phiếu khách vãng lai: " + e.getMessage());
        }
    }

    @Override
    public String createPreBookedReservation(String staffId, String roomId, LocalDateTime expectedCheckIn, LocalDateTime expectedCheckOut) {
        if (staffId == null || staffId.isBlank()) {
            throw new ServiceException("Thiếu nhân viên.");
        }
        if (roomId == null || roomId.isBlank()) {
            throw new ServiceException("Thiếu mã phòng.");
        }
        if (expectedCheckIn == null || expectedCheckOut == null || !expectedCheckIn.isBefore(expectedCheckOut)) {
            throw new ServiceException("Thời gian nhận/trả không hợp lệ.");
        }
        try {
            Room room = roomDAO.findByRoomId(roomId.trim()).orElseThrow(() -> new ServiceException("Không tìm thấy phòng."));
            if (!"Vacant".equals(room.getStatusRoom())) {
                throw new ServiceException("Phòng không trống, không thể tạo đặt trước.");
            }
            BigDecimal price = nightlyRateForRoomType(room.getRoomTypeId());
            String resId = BookingIds.prefixed("RSV");
            String detId = BookingIds.prefixed("RD");
            Reservation res = new Reservation();
            res.setReservationId(resId);
            res.setStaffId(staffId.trim());
            res.setExpectedCheckIn(expectedCheckIn);
            res.setExpectedCheckOut(expectedCheckOut);
            res.setAdultCount(1);
            res.setBookingType("PreBooked");
            res.setStatusReservation("Pending");
            reservationDAO.insertReservation(res);
            ReservationDetail det = new ReservationDetail();
            det.setDetailId(detId);
            det.setReservationId(resId);
            det.setRoomId(room.getRoomId());
            det.setActualRentalPrice(price);
            det.setRentalType(false);
            det.setStatusRD("Pending");
            reservationDetailDAO.insertDetail(det);
            roomDAO.updateStatusRoom(room.getRoomId(), "Reserved");
            return resId;
        } catch (ServiceException e) {
            throw e;
        } catch (SQLException e) {
            throw new ServiceException("Lỗi tạo đặt trước: " + e.getMessage());
        }
    }

    @Override
    public String createReservationMultiRoom(String staffId,
                                             String bookingType,
                                             List<String> roomIds,
                                             LocalDateTime expectedCheckIn,
                                             LocalDateTime expectedCheckOut,
                                             String remarks,
                                             Integer adultCount) {
        return createReservationMultiRoom(null, staffId, bookingType, roomIds, expectedCheckIn, expectedCheckOut, remarks, adultCount, false);
    }

    @Override
    public String createReservationMultiRoom(String reservationId,
                                             String staffId,
                                             String bookingType,
                                             List<String> roomIds,
                                             LocalDateTime expectedCheckIn,
                                             LocalDateTime expectedCheckOut,
                                             String remarks,
                                             Integer adultCount) {
        return createReservationMultiRoom(reservationId, staffId, bookingType, roomIds, expectedCheckIn, expectedCheckOut, remarks, adultCount, false);
    }

    @Override
    public String createReservationMultiRoom(String reservationId,
                                             String staffId,
                                             String bookingType,
                                             List<String> roomIds,
                                             LocalDateTime expectedCheckIn,
                                             LocalDateTime expectedCheckOut,
                                             String remarks,
                                             Integer adultCount,
                                             boolean useHourlyRentalUnits) {
        if (staffId == null || staffId.isBlank()) {
            throw new ServiceException("Thiếu nhân viên.");
        }
        if (bookingType == null || bookingType.isBlank()) {
            throw new ServiceException("Thiếu loại phiếu.");
        }
        if (!"PreBooked".equals(bookingType) && !"WalkIn".equals(bookingType)) {
            throw new ServiceException("Loại phiếu không hợp lệ.");
        }
        if (roomIds == null || roomIds.isEmpty()) {
            throw new ServiceException("Chọn ít nhất một phòng.");
        }
        if (expectedCheckIn == null || expectedCheckOut == null || !expectedCheckIn.isBefore(expectedCheckOut)) {
            throw new ServiceException("Thời gian nhận/trả không hợp lệ.");
        }
        String resolvedReservationId = reservationId != null && !reservationId.isBlank()
                ? reservationId.trim()
                : BookingIds.prefixed("RSV");
        List<String> distinct = roomIds.stream()
                .map(String::trim)
                .filter(s -> !s.isBlank())
                .distinct()
                .toList();
        if (distinct.isEmpty()) {
            throw new ServiceException("Chọn ít nhất một phòng.");
        }
        if ("WalkIn".equalsIgnoreCase(bookingType) && distinct.size() != 1) {
            throw new ServiceException("Khách vãng lai chỉ được tạo một phòng trên mỗi phiếu.");
        }
        try {
            for (String roomId : distinct) {
                Room room = roomDAO.findByRoomId(roomId).orElseThrow(() -> new ServiceException("Không tìm thấy phòng: " + roomId));
                boolean isReserved = "Reserved".equals(room.getStatusRoom());
                boolean isVacant = "Vacant".equals(room.getStatusRoom());
                if ("WalkIn".equalsIgnoreCase(bookingType)) {
                    if (!isVacant && !isReserved) {
                        throw new ServiceException("Phòng " + roomId + " không trống.");
                    }
                    boolean hasPendingPrebook = ensureWalkInBeforePendingPrebook(roomId, expectedCheckIn, expectedCheckOut);
                    if (hasPendingPrebook && !useHourlyRentalUnits) {
                        throw new ServiceException("Phòng " + roomId + " đã có khách đặt trước trong ngày, khách vãng lai chỉ được thuê theo giờ.");
                    }
                    if (!hasPendingPrebook && isReserved) {
                        throw new ServiceException("Phòng " + roomId + " không trống.");
                    }
                } else {
                    if (!isVacant) {
                        throw new ServiceException("Phòng " + roomId + " không trống.");
                    }
                }
            }
            Reservation res = new Reservation();
            res.setReservationId(resolvedReservationId);
            res.setStaffId(staffId.trim());
            res.setExpectedCheckIn(expectedCheckIn);
            res.setExpectedCheckOut(expectedCheckOut);
            res.setAdultCount(adultCount != null && adultCount > 0 ? adultCount : 1);
            res.setRemarks(remarks);
            res.setBookingType(bookingType);
            boolean walkInBooking = "WalkIn".equalsIgnoreCase(bookingType);
            boolean hourlyRental = walkInBooking && useHourlyRentalUnits;
            res.setStatusReservation(walkInBooking ? "CheckedIn" : "Pending");
            reservationDAO.insertReservation(res);
            for (String roomId : distinct) {
                Room room = roomDAO.findByRoomId(roomId).orElseThrow();
                BookingStayEstimate est = estimateStayForRooms(
                        List.of(room.getRoomId()),
                        expectedCheckIn,
                        expectedCheckOut,
                        hourlyRental,
                        false,
                        hourlyRental ? 2 : 1);
                BigDecimal price = est.subtotal();
                String detId = BookingIds.prefixed("RD");
                ReservationDetail det = new ReservationDetail();
                det.setDetailId(detId);
                det.setReservationId(resolvedReservationId);
                det.setRoomId(room.getRoomId());
                det.setActualRentalPrice(price);
                det.setRentalType(hourlyRental);
                det.setStatusRD(walkInBooking ? STATUS_RD_AFTER_CHECK_IN : "Pending");
                reservationDetailDAO.insertDetail(det);
                if (walkInBooking) {
                    reservationDetailDAO.updateCheckIn(detId, LocalDateTime.now(), STATUS_RD_AFTER_CHECK_IN);
                    roomDAO.updateStatusRoom(room.getRoomId(), "Occupied");
                } else {
                    roomDAO.updateStatusRoom(room.getRoomId(), "Reserved");
                }
            }
            return resolvedReservationId;
        } catch (ServiceException e) {
            throw e;
        } catch (SQLException e) {
            throw new ServiceException("Lỗi tạo phiếu nhiều phòng: " + e.getMessage());
        }
    }

    @Override
    public void attachGuestsToReservation(String reservationId,
                                          String bookingType,
                                          List<ReservationGuestRoleAssignment> guests) {
        if (reservationId == null || reservationId.isBlank()) {
            throw new ServiceException("Thiếu mã phiếu đặt phòng.");
        }
        if (!"PreBooked".equals(bookingType) && !"WalkIn".equals(bookingType)) {
            throw new ServiceException("Loại phiếu không hợp lệ.");
        }
        if (guests == null || guests.isEmpty()) {
            throw new ServiceException("Cần ít nhất một khách trên phiếu.");
        }
        long leaders = guests.stream().filter(ReservationGuestRoleAssignment::leader).count();
        if (leaders != 1) {
            throw new ServiceException("Chọn đúng một khách đại diện trên phiếu.");
        }
        for (ReservationGuestRoleAssignment a : guests) {
            if (a.guestId() == null || a.guestId().isBlank()) {
                throw new ServiceException("Danh sách khách có dòng thiếu mã khách (guestId).");
            }
        }
        boolean walkIn = "WalkIn".equalsIgnoreCase(bookingType);
        try {
            for (ReservationGuestRoleAssignment a : guests) {
                GuestDetail gd = new GuestDetail();
                String gdid = BookingIds.prefixed("GD");
                if (gdid.length() > 20) {
                    gdid = gdid.substring(0, 20);
                }
                gd.setGuestDetailId(gdid);
                gd.setReservationId(reservationId.trim());
                gd.setDetailId(null);
                gd.setGuestId(a.guestId().trim());
                if (walkIn) {
                    gd.setGuestRole(null);
                } else {
                    gd.setGuestRole(a.leader() ? "LEADER" : "MEMBER");
                }
                guestDetailDAO.insertGuestDetail(gd);
            }
        } catch (SQLException e) {
            throw new ServiceException("Không ghi được GuestDetail: " + e.getMessage());
        }
    }

    @Override
    public void addGuestToStayingDetail(String reservationId, String reservationDetailId, String guestId, String bookingType) {
        if (reservationId == null || reservationId.isBlank()) {
            throw new ServiceException("Thiếu mã phiếu đặt phòng.");
        }
        if (reservationDetailId == null || reservationDetailId.isBlank()) {
            throw new ServiceException("Thiếu mã chi tiết đặt phòng.");
        }
        if (guestId == null || guestId.isBlank()) {
            throw new ServiceException("Thiếu mã khách.");
        }
        try {
            ReservationDetail detail = loadDetailOrThrow(reservationDetailId.trim());
            int currentGuests = guestDetailDAO.countGuestsForDetail(reservationDetailId.trim());
            int maxGuests = maxOccupancyForRoom(detail.getRoomId());
            if (currentGuests + 1 > maxGuests) {
                throw new ServiceException("Phòng đã đủ số khách tối đa (" + maxGuests + " người).");
            }
            if (guestDetailDAO.existsActiveStayForGuest(guestId.trim(), reservationDetailId.trim())) {
                throw new ServiceException("Khách " + guestId.trim() + " đang lưu trú ở phòng khác, không thể nhận cùng lúc 2 phòng.");
            }
            if ("PreBooked".equalsIgnoreCase(bookingType)) {
                if (!guestDetailDAO.existsGuestDetailForReservationAndGuest(reservationId.trim(), guestId.trim())) {
                    throw new ServiceException("Khách " + guestId.trim() + " không thuộc phiếu đặt phòng " + reservationId.trim() + ".");
                }
                int assigned = guestDetailDAO.assignDetailForGuestId(reservationId.trim(), guestId.trim(), reservationDetailId.trim());
                if (assigned == 0) {
                    throw new ServiceException("Khách " + guestId.trim() + " đã được gán phòng khác hoặc không thể gán vào phòng nhận này.");
                }
                return;
            }
            GuestDetail gd = new GuestDetail();
            String gdid = BookingIds.prefixed("GD");
            if (gdid.length() > 20) {
                gdid = gdid.substring(0, 20);
            }
            gd.setGuestDetailId(gdid);
            gd.setReservationId(reservationId.trim());
            gd.setDetailId(reservationDetailId.trim());
            gd.setGuestId(guestId.trim());
            gd.setGuestRole("PreBooked".equalsIgnoreCase(bookingType) ? "MEMBER" : null);
            guestDetailDAO.insertGuestDetail(gd);
        } catch (SQLException e) {
            throw new ServiceException("Không ghi được khách lưu trú: " + e.getMessage());
        }
    }

    @Override
    public void ensureGuestsAvailableForCheckIn(List<String> guestIds, String reservationDetailId) {
        if (guestIds == null || guestIds.isEmpty()) {
            return;
        }
        String detailId = requireDetailId(reservationDetailId);
        try {
            ReservationDetail detail = loadDetailOrThrow(detailId);
            Reservation reservation = loadReservationOrThrow(detail.getReservationId());
            int guestCount = (int) guestIds.stream()
                    .filter(g -> g != null && !g.isBlank())
                    .distinct()
                    .count();
            int maxGuests = maxOccupancyForRoom(detail.getRoomId());
            if (guestCount > maxGuests) {
                throw new ServiceException("Phòng chỉ cho phép tối đa " + maxGuests + " khách.");
            }
            for (String guestId : guestIds) {
                if (guestId == null || guestId.isBlank()) {
                    continue;
                }
                if (guestDetailDAO.existsActiveStayForGuest(guestId.trim(), detailId)) {
                    throw new ServiceException("Khách " + guestId.trim() + " đang lưu trú ở phòng khác, không thể nhận cùng lúc 2 phòng.");
                }
                if ("PreBooked".equalsIgnoreCase(reservation.getBookingType())
                        && !guestDetailDAO.existsGuestDetailForReservationAndGuest(reservation.getReservationId(), guestId.trim())) {
                    throw new ServiceException("Khách " + guestId.trim() + " không thuộc phiếu đặt phòng " + reservation.getReservationId() + ".");
                }
            }
        } catch (SQLException e) {
            throw new ServiceException("Không kiểm tra được trạng thái lưu trú của khách: " + e.getMessage());
        }
    }

    @Override
    public boolean guestBelongsToReservation(String reservationId, String guestId) {
        if (reservationId == null || reservationId.isBlank() || guestId == null || guestId.isBlank()) {
            return false;
        }
        try {
            return guestDetailDAO.existsGuestDetailForReservationAndGuest(reservationId.trim(), guestId.trim());
        } catch (SQLException e) {
            throw new ServiceException("Không kiểm tra được khách thuộc phiếu: " + e.getMessage());
        }
    }

    @Override
    public void attachGuestToReservationIfAbsent(String reservationId, String guestId, String bookingType) {
        if (reservationId == null || reservationId.isBlank()) {
            throw new ServiceException("Thiếu mã phiếu đặt phòng.");
        }
        if (guestId == null || guestId.isBlank()) {
            throw new ServiceException("Thiếu mã khách.");
        }
        try {
            if (guestDetailDAO.existsGuestDetailForReservationAndGuest(reservationId.trim(), guestId.trim())) {
                return;
            }
            GuestDetail gd = new GuestDetail();
            String gdid = BookingIds.prefixed("GD");
            if (gdid.length() > 20) {
                gdid = gdid.substring(0, 20);
            }
            gd.setGuestDetailId(gdid);
            gd.setReservationId(reservationId.trim());
            gd.setDetailId(null);
            gd.setGuestId(guestId.trim());
            gd.setGuestRole("PreBooked".equalsIgnoreCase(bookingType) ? "MEMBER" : null);
            guestDetailDAO.insertGuestDetail(gd);
        } catch (SQLException e) {
            throw new ServiceException("Không gắn được khách vào phiếu đặt phòng: " + e.getMessage());
        }
    }

    @Override
    public void ensureGuestsAvailableForNewStay(List<String> guestIds) {
        if (guestIds == null || guestIds.isEmpty()) {
            return;
        }
        try {
            for (String guestId : guestIds) {
                if (guestId == null || guestId.isBlank()) {
                    continue;
                }
                if (guestDetailDAO.existsActiveStayForGuest(guestId.trim(), null)) {
                    throw new ServiceException("Khách " + guestId.trim() + " đang lưu trú ở phòng khác, không thể nhận cùng lúc 2 phòng.");
                }
            }
        } catch (SQLException e) {
            throw new ServiceException("Không kiểm tra được trạng thái lưu trú của khách: " + e.getMessage());
        }
    }

    @Override
    public List<Guest> listGuestsForDetail(String reservationDetailId) {
        String detailId = requireDetailId(reservationDetailId);
        try {
            return guestDetailDAO.findGuestsForDetail(detailId);
        } catch (SQLException e) {
            throw new ServiceException("Không tải được danh sách khách trong phòng: " + e.getMessage());
        }
    }

    @Override
    public List<Guest> listGuestsForReservation(String reservationId) {
        if (reservationId == null || reservationId.isBlank()) {
            return List.of();
        }
        try {
            return guestDetailDAO.findGuestsForReservation(reservationId.trim());
        } catch (SQLException e) {
            throw new ServiceException("Không tải được danh sách khách của phiếu đặt phòng: " + e.getMessage());
        }
    }

    @Override
    public Optional<String> findRepresentativeEmailForReservation(String reservationId) {
        if (reservationId == null || reservationId.isBlank()) {
            return Optional.empty();
        }
        try {
            return guestDetailDAO.findRepresentativeForReservation(reservationId.trim())
                    .map(Guest::getEmail)
                    .map(String::trim)
                    .filter(email -> !email.isBlank());
        } catch (SQLException e) {
            throw new ServiceException("Không tải được thư điện tử của khách đại diện: " + e.getMessage());
        }
    }

    @Override
    public CheckoutInvoiceDraft buildCheckoutInvoiceDraft(String reservationId, String staffId) {
        if (staffId == null || staffId.isBlank()) {
            throw new ServiceException("Thiếu nhân viên lập hóa đơn.");
        }
        if (reservationId == null || reservationId.isBlank()) {
            throw new ServiceException("Thiếu mã phiếu đặt phòng.");
        }
        String rid = reservationId.trim();
        try {
            Reservation res = loadReservationOrThrow(rid);
            List<ReservationDetail> details = reservationDetailDAO.findByReservationId(rid);
            if (details.isEmpty()) {
                throw new ServiceException("Phiếu đặt phòng chưa có chi tiết phòng.");
            }
            LocalDateTime issueTime = LocalDateTime.now();
            List<ServiceUsage> serviceUsages = serviceUsageDAO.findByReservationId(rid);
            List<ISurchargeRecordDAO.DamageChargeRow> damageCharges = surchargeRecordDAO.findDamageChargesByReservationId(rid);
            List<ISurchargeRecordDAO.TimeChargeRow> timeCharges = surchargeRecordDAO.findTimeChargesByReservationId(rid);
            List<WalkInHourlyLateCharge> hourlyLateCharges = walkInHourlyLateCharges(res, details);
            List<RoomChangeRecord> roomChanges = roomChangeRecordDAO.findByReservationId(rid);
            BigDecimal totalRoom = BigDecimal.ZERO;
            List<CheckoutInvoiceRoomLine> roomLines = new ArrayList<>();
            List<CheckoutInvoiceRoomBreakdown> breakdowns = new ArrayList<>();
            Map<String, String> roomTypeNames = roomTypeDAO.findAllOrdered().stream()
                    .collect(HashMap::new, (m, t) -> m.put(t.roomTypeId(), t.typeName()), HashMap::putAll);
            for (ReservationDetail detail : details) {
                if (detail == null || "Cancelled".equalsIgnoreCase(detail.getStatusRD())) {
                    continue;
                }
                boolean noShowDetail = isNoShowDetail(detail);
                List<RoomChangeRecord> detailRoomChanges = roomChanges.stream()
                        .filter(rc -> detail.getDetailId().equalsIgnoreCase(rc.getReservationDetailId()))
                        .sorted(Comparator
                                .comparing((RoomChangeRecord rc) -> rc.getEffectiveFrom() != null ? rc.getEffectiveFrom() : rc.getCreatedAt(),
                                        Comparator.nullsLast(Comparator.naturalOrder()))
                                .thenComparing(RoomChangeRecord::getRecordId, Comparator.nullsLast(String::compareTo)))
                        .toList();
                List<RoomChargeSegment> roomChargeSegments = noShowDetail
                        ? List.of()
                        : checkoutRoomChargeSegments(res, detail, detailRoomChanges);
                BigDecimal amount = noShowDetail
                        ? BigDecimal.ZERO
                        : roomChargeSegments.stream().map(RoomChargeSegment::amount).reduce(BigDecimal.ZERO, BigDecimal::add);
                totalRoom = totalRoom.add(amount);
                Room room = roomDAO.findByRoomId(detail.getRoomId()).orElse(null);
                String roomName = room != null && room.getRoomName() != null && !room.getRoomName().isBlank() ? room.getRoomName() : detail.getRoomId();
                String roomType = room != null ? roomTypeNames.getOrDefault(room.getRoomTypeId(), room.getRoomTypeId()) : "—";
                BigDecimal qty = noShowDetail ? BigDecimal.ONE : checkoutRoomQuantity(res, detail);
                String unit = noShowDetail ? "Phiếu" : Boolean.TRUE.equals(detail.getRentalType()) ? "Giờ" : "Đêm";
                BigDecimal unitPrice = qty.compareTo(BigDecimal.ZERO) > 0 ? amount.divide(qty, 0, RoundingMode.HALF_UP) : amount;
                String duration = noShowDetail ? "Giữ cọc khách vắng mặt" : qty.stripTrailingZeros().toPlainString() + " " + unit.toLowerCase(Locale.ROOT);
                roomLines.add(new CheckoutInvoiceRoomLine(detail.getDetailId(), detail.getRoomId(), roomName, roomType, unitPrice, qty, unit, duration, amount));
                List<CheckoutInvoiceChargeLine> roomCharges = new ArrayList<>();
                if (noShowDetail) {
                    String roomChargeLabel = "Giữ 100% cọc khách vắng mặt - phòng " + roomName;
                    roomCharges.add(new CheckoutInvoiceChargeLine("RoomCharge", detail.getDetailId(), roomChargeLabel, qty, unit, unitPrice, amount, res.getExpectedCheckIn(), res.getExpectedCheckOut(), detail.getStatusRD()));
                } else {
                    for (RoomChargeSegment segment : roomChargeSegments) {
                        boolean proratedRoomChange = isProratedRoomChangeSegment(segment);
                        BigDecimal previewAmount = segment.amount().compareTo(BigDecimal.ZERO) > 0
                                ? segment.amount()
                                : BigDecimal.ZERO;
                        roomCharges.add(new CheckoutInvoiceChargeLine(
                                "RoomCharge",
                                segment.referenceId(),
                                segment.description(),
                                segment.quantity(),
                                unit,
                                segment.unitPrice(),
                                previewAmount,
                                segment.start(),
                                segment.end(),
                                proratedRoomChange ? null : segment.note()));
                    }
                }
                List<CheckoutInvoiceChargeLine> services = serviceUsages.stream()
                        .filter(u -> detail.getDetailId().equalsIgnoreCase(u.getReservationDetailId()))
                        .map(u -> {
                            BigDecimal q = BigDecimal.valueOf(Math.max(1, u.getQuantity()));
                            BigDecimal unitAmount = u.getUnitPrice() != null ? u.getUnitPrice() : BigDecimal.ZERO;
                            BigDecimal lineTotal = unitAmount.multiply(q);
                            String name = u.getRemarks() != null && !u.getRemarks().isBlank() ? u.getRemarks() : u.getServiceId();
                            return new CheckoutInvoiceChargeLine("ServiceCharge", u.getUsageId(), "Dịch vụ " + name, q, "Lần", unitAmount, lineTotal, u.getUsageTime(), u.getUsageTime(), null);
                        })
                        .toList();
                List<CheckoutInvoiceChargeLine> deposits = depositReceiptDAO.listDepositReceiptsForDetail(detail.getDetailId()).stream()
                        .map(dr -> new CheckoutInvoiceChargeLine("Deposit",
                                dr.receiptId(),
                                "Phiếu thu cọc " + dr.receiptId() + " (" + (dr.bankTransfer() ? "Chuyển khoản" : "Tiền mặt") + ")",
                                BigDecimal.ONE,
                                "Phiếu",
                                dr.depositAmount(),
                                dr.depositAmount(),
                                null,
                                null,
                                noShowDetail ? "Cọc khách vắng mặt đã chuyển doanh thu, không trừ ở thanh toán cuối" : "Khoản đã thu, được trừ khi thanh toán"))
                        .toList();
                List<CheckoutInvoiceChargeLine> surcharges = new ArrayList<>();
                damageCharges.stream()
                        .filter(c -> detail.getDetailId().equalsIgnoreCase(c.detailId()))
                        .forEach(c -> {
                            BigDecimal q = BigDecimal.valueOf(Math.max(1, c.quantity()));
                            BigDecimal unitAmount = c.unitPrice() != null ? c.unitPrice() : BigDecimal.ZERO;
                            surcharges.add(new CheckoutInvoiceChargeLine("DamageCharge", c.surchargeDetailId(), "Phụ thu hư hại " + c.assetName(), q, "Tài sản", unitAmount, unitAmount.multiply(q), c.createdAt(), c.createdAt(), c.remarks()));
                        });
                timeCharges.stream()
                        .filter(c -> detail.getDetailId().equalsIgnoreCase(c.detailId()))
                        .forEach(c -> {
                            TimeChargeAmount amountInfo = timeChargeAmount(c);
                            surcharges.add(new CheckoutInvoiceChargeLine("TimeSurcharge", c.surchargeDetailId(), "Phụ thu thời gian " + timeSurchargeCategoryVi(c.category()), BigDecimal.ONE, "Lần", amountInfo.totalAmount(), amountInfo.totalAmount(), c.createdAt(), c.createdAt(), "Cơ sở " + amountInfo.baseAmount().setScale(0, RoundingMode.HALF_UP) + "đ, tỷ lệ " + amountInfo.percent() + "%"));
                        });
                hourlyLateCharges.stream()
                        .filter(c -> detail.getDetailId().equalsIgnoreCase(c.detail().getDetailId()))
                        .forEach(c -> surcharges.add(new CheckoutInvoiceChargeLine("TimeSurcharge", c.detail().getDetailId(), "Phụ thu trả trễ thuê giờ", BigDecimal.valueOf(c.extraHours()), "Giờ", c.hourlyRate(), c.totalAmount(), res.getExpectedCheckOut(), c.detail().getActualCheckOutTime(), "Trễ " + c.lateMinutes() + " phút")));
                List<CheckoutInvoiceChargeLine> adjustments = new ArrayList<>();
                breakdowns.add(new CheckoutInvoiceRoomBreakdown(detail.getDetailId(), detail.getRoomId(), roomName, roomCharges, services, deposits, surcharges, adjustments));
            }
            BigDecimal totalService = serviceUsages.stream()
                    .map(u -> (u.getUnitPrice() != null ? u.getUnitPrice() : BigDecimal.ZERO).multiply(BigDecimal.valueOf(Math.max(1, u.getQuantity()))))
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal totalSurcharge = totalDamageCharges(damageCharges)
                    .add(totalTimeCharges(timeCharges))
                    .add(hourlyLateCharges.stream().map(WalkInHourlyLateCharge::totalAmount).reduce(BigDecimal.ZERO, BigDecimal::add));
            BigDecimal deposit = checkoutDepositCredit(details);
            BigDecimal refunded = BigDecimal.ZERO;
            PromotionDiscount promotionDiscount = resolveAutomaticPromotionDiscount(totalRoom.add(totalService), issueTime);
            BigDecimal discount = promotionDiscount.amount();
            BigDecimal gross = totalRoom.add(totalService).add(totalSurcharge).subtract(discount).setScale(0, RoundingMode.HALF_UP);
            BigDecimal net = gross.subtract(deposit).setScale(0, RoundingMode.HALF_UP);
            if (net.compareTo(BigDecimal.ZERO) < 0) {
                net = BigDecimal.ZERO;
            }
            Guest representative = guestDetailDAO.findRepresentativeForReservation(rid).orElse(null);
            Staff invoiceStaff = new StaffDAO().findById(staffId.trim());
            CheckoutInvoiceTotals totals = new CheckoutInvoiceTotals(totalRoom, totalService, totalSurcharge, discount, deposit, refunded, gross, net);
            return new CheckoutInvoiceDraft(
                    BookingIds.prefixed("INV"),
                    rid,
                    res.getBookingType(),
                    res.getStatusReservation(),
                    staffId.trim(),
                    invoiceStaff != null && invoiceStaff.getFullName() != null && !invoiceStaff.getFullName().isBlank()
                            ? invoiceStaff.getFullName()
                            : staffId.trim(),
                    representative != null ? representative.getFullName() : null,
                    representative != null ? representative.getPhone() : null,
                    issueTime,
                    res.getExpectedCheckIn(),
                    res.getExpectedCheckOut(),
                    promotionDiscount.promoCode(),
                    roomLines,
                    breakdowns,
                    totals);
        } catch (ServiceException e) {
            throw e;
        } catch (SQLException e) {
            throw new ServiceException("Không dựng được phiếu thanh toán: " + e.getMessage());
        }
    }

    @Override
    public String confirmCheckoutInvoicePayment(CheckoutPaymentRequest request) {
        if (request == null) {
            throw new ServiceException("Thiếu thông tin thanh toán.");
        }
        buildCheckoutInvoiceDraft(request.reservationId(), request.staffId());
        issueInvoiceAndPay(request.reservationId(), request.staffId(), request.bankTransfer());
        try {
            return invoiceDAO.findInvoiceIdByReservation(request.reservationId()).orElse(null);
        } catch (SQLException e) {
            throw new ServiceException("Đã thanh toán nhưng không đọc được mã hóa đơn: " + e.getMessage());
        }
    }

    private BigDecimal checkoutRoomQuantity(Reservation reservation, ReservationDetail detail) {
        if (Boolean.TRUE.equals(detail.getRentalType())) {
            LocalDateTime start = detail.getActualCheckInTime() != null ? detail.getActualCheckInTime() : reservation.getExpectedCheckIn();
            LocalDateTime end = detail.getActualCheckOutTime() != null ? detail.getActualCheckOutTime() : reservation.getExpectedCheckOut();
            if (start != null && end != null && end.isAfter(start)) {
                long hours = Math.max(1, ChronoUnit.HOURS.between(start, end));
                return BigDecimal.valueOf(hours);
            }
            return BigDecimal.ONE;
        }
        LocalDateTime start = detail.getActualCheckInTime() != null ? detail.getActualCheckInTime() : reservation.getExpectedCheckIn();
        LocalDateTime end = detail.getActualCheckOutTime() != null ? detail.getActualCheckOutTime() : reservation.getExpectedCheckOut();
        if (start != null && end != null && end.isAfter(start)) {
            long days = Math.max(1, ChronoUnit.DAYS.between(start.toLocalDate(), end.toLocalDate()));
            return BigDecimal.valueOf(days);
        }
        return BigDecimal.ONE;
    }

    private BigDecimal nightlyRoomQuantity(LocalDateTime start, LocalDateTime end) {
        if (start != null && end != null && end.isAfter(start)) {
            long days = Math.max(1, ChronoUnit.DAYS.between(start.toLocalDate(), end.toLocalDate()));
            return BigDecimal.valueOf(days);
        }
        return BigDecimal.ONE;
    }

    private List<RoomChangeRecord> roomChangesForDetail(List<RoomChangeRecord> roomChanges, String detailId) {
        if (roomChanges == null || detailId == null || detailId.isBlank()) {
            return List.of();
        }
        return roomChanges.stream()
                .filter(rc -> rc != null && detailId.equalsIgnoreCase(rc.getReservationDetailId()))
                .sorted(Comparator
                        .comparing((RoomChangeRecord rc) -> rc.getEffectiveFrom() != null ? rc.getEffectiveFrom() : rc.getCreatedAt(),
                                Comparator.nullsLast(Comparator.naturalOrder()))
                        .thenComparing(RoomChangeRecord::getRecordId, Comparator.nullsLast(String::compareTo)))
                .toList();
    }

    private List<RoomChargeSegment> checkoutRoomChargeSegments(Reservation reservation,
                                                               ReservationDetail detail,
                                                               List<RoomChangeRecord> roomChanges) {
        if (reservation == null || detail == null) {
            return List.of();
        }
        LocalDateTime stayStart = detail.getActualCheckInTime() != null ? detail.getActualCheckInTime() : reservation.getExpectedCheckIn();
        LocalDateTime stayEnd = detail.getActualCheckOutTime() != null ? detail.getActualCheckOutTime() : reservation.getExpectedCheckOut();
        LocalDateTime roomChargeEnd = !Boolean.TRUE.equals(detail.getRentalType())
                && reservation.getExpectedCheckOut() != null
                && stayStart != null
                && reservation.getExpectedCheckOut().isAfter(stayStart)
                ? reservation.getExpectedCheckOut()
                : stayEnd;
        if (stayStart == null || stayEnd == null || !stayEnd.isAfter(stayStart)) {
            BigDecimal amount = detail.getActualRentalPrice() != null ? detail.getActualRentalPrice() : BigDecimal.ZERO;
            return List.of(new RoomChargeSegment(
                    detail.getDetailId(),
                    detail.getRoomId(),
                    "Tiền phòng " + detail.getRoomId(),
                    BigDecimal.ONE,
                    amount,
                    amount,
                    stayStart,
                    stayEnd,
                    null));
        }

        BigDecimal totalQty = checkoutRoomQuantity(reservation, detail);
        if (!Boolean.TRUE.equals(detail.getRentalType())) {
            totalQty = nightlyRoomQuantity(stayStart, roomChargeEnd);
        }
        BigDecimal totalDurationNanos = durationNanos(stayStart, roomChargeEnd);
        List<RoomChangeRecord> changes = roomChangesForDetail(roomChanges, detail.getDetailId());
        if (changes.isEmpty()) {
            BigDecimal amount = detail.getActualRentalPrice() != null ? detail.getActualRentalPrice() : BigDecimal.ZERO;
            BigDecimal unit = totalQty.compareTo(BigDecimal.ZERO) > 0
                    ? amount.divide(totalQty, 2, RoundingMode.HALF_UP)
                    : amount;
            return List.of(new RoomChargeSegment(
                    detail.getDetailId() + "-ROOM-1",
                    detail.getRoomId(),
                    "Tiền phòng " + detail.getRoomId(),
                    totalQty,
                    unit,
                    amount.setScale(0, RoundingMode.HALF_UP),
                    stayStart,
                    roomChargeEnd,
                    null));
        }
        if (!Boolean.TRUE.equals(detail.getRentalType())) {
            return nightlyRoomChangeSegments(detail, changes, stayStart, roomChargeEnd, totalQty);
        }

        String currentRoomId = detail.getRoomId();
        BigDecimal currentUnitPrice = detail.getActualRentalPrice() != null ? detail.getActualRentalPrice() : BigDecimal.ZERO;
        RoomChangeRecord first = changes.get(0);
        currentRoomId = safe(first.getOldRoomId(), detail.getRoomId());
        currentUnitPrice = first.getOldUnitPrice() != null
                ? normalizeOriginalUnitPrice(first.getOldUnitPrice(), totalQty)
                : normalizeOriginalUnitPrice(currentUnitPrice, totalQty);

        LocalDateTime cursor = stayStart;
        List<RoomChargeSegment> segments = new ArrayList<>();
        int index = 1;
        for (RoomChangeRecord change : changes) {
            LocalDateTime effective = change.getEffectiveFrom() != null ? change.getEffectiveFrom() : change.getCreatedAt();
            if (effective == null) {
                continue;
            }
            if (!effective.isAfter(stayStart)) {
                currentRoomId = safe(change.getNewRoomId(), currentRoomId);
                currentUnitPrice = change.getNewUnitPrice() != null ? change.getNewUnitPrice() : currentUnitPrice;
                continue;
            }
            if (!effective.isBefore(stayEnd)) {
                break;
            }
            if (effective.isAfter(cursor)) {
                segments.add(roomChargeSegment(detail, currentRoomId, currentUnitPrice, cursor, effective, totalQty, totalDurationNanos, index++, changes.size() > 0));
            }
            cursor = effective;
            currentRoomId = safe(change.getNewRoomId(), currentRoomId);
            currentUnitPrice = change.getNewUnitPrice() != null ? change.getNewUnitPrice() : currentUnitPrice;
        }
        if (cursor.isBefore(stayEnd) || segments.isEmpty()) {
            segments.add(roomChargeSegment(detail, currentRoomId, currentUnitPrice, cursor, stayEnd, totalQty, totalDurationNanos, index, changes.size() > 0));
        }
        return segments;
    }

    private List<RoomChargeSegment> nightlyRoomChangeSegments(ReservationDetail detail,
                                                              List<RoomChangeRecord> changes,
                                                              LocalDateTime stayStart,
                                                              LocalDateTime stayEnd,
                                                              BigDecimal totalQty) {
        int totalNights = Math.max(1, totalQty.setScale(0, RoundingMode.CEILING).intValue());
        RoomChangeRecord effectiveChange = changes.stream()
                .filter(change -> {
                    LocalDateTime effective = change.getEffectiveFrom() != null ? change.getEffectiveFrom() : change.getCreatedAt();
                    return effective != null && effective.isAfter(stayStart) && effective.isBefore(stayEnd);
                })
                .findFirst()
                .orElseGet(() -> changes.get(changes.size() - 1));

        String newRoomId = safe(effectiveChange.getNewRoomId(), detail.getRoomId());
        BigDecimal newUnitPrice = effectiveChange.getNewUnitPrice() != null
                ? effectiveChange.getNewUnitPrice()
                : normalizeOriginalUnitPrice(detail.getActualRentalPrice(), totalQty);

        if (totalNights <= 1) {
            return List.of(nightlyRoomChargeSegment(
                    detail,
                    newRoomId,
                    newUnitPrice,
                    BigDecimal.ONE,
                    stayStart,
                    stayEnd,
                    1,
                    "Tiền phòng " + roomDisplayName(newRoomId) + " - 1 đêm",
                    "Đổi phòng " + compactRoomNameForReceipt(oldRoomIdForChange(effectiveChange, detail)) + "->" + compactRoomNameForReceipt(newRoomId)));
        }

        LocalDateTime effective = effectiveChange.getEffectiveFrom() != null
                ? effectiveChange.getEffectiveFrom()
                : effectiveChange.getCreatedAt();
        LocalDate changeNight = effective != null ? effective.toLocalDate() : stayStart.toLocalDate();
        int oldNights = (int) Math.max(0, ChronoUnit.DAYS.between(stayStart.toLocalDate(), changeNight));
        oldNights = Math.min(oldNights, totalNights - 1);
        int newNights = totalNights - oldNights;

        String oldRoomId = safe(effectiveChange.getOldRoomId(), detail.getRoomId());
        BigDecimal oldUnitPrice = effectiveChange.getOldUnitPrice() != null
                ? normalizeOriginalUnitPrice(effectiveChange.getOldUnitPrice(), totalQty)
                : normalizeOriginalUnitPrice(detail.getActualRentalPrice(), totalQty);
        LocalDateTime splitTime = stayStart.plusDays(oldNights);

        List<RoomChargeSegment> segments = new ArrayList<>();
        int index = 1;
        if (oldNights > 0) {
            segments.add(nightlyRoomChargeSegment(
                    detail,
                    oldRoomId,
                    oldUnitPrice,
                    BigDecimal.valueOf(oldNights),
                    stayStart,
                    splitTime,
                    index++,
                    "Tiền phòng " + roomDisplayName(oldRoomId) + " - trước đổi phòng",
                    null));
        }
        segments.add(nightlyRoomChargeSegment(
                detail,
                newRoomId,
                newUnitPrice,
                BigDecimal.valueOf(newNights),
                splitTime,
                stayEnd,
                index,
                "Tiền phòng " + roomDisplayName(newRoomId) + " - sau đổi phòng",
                null));
        return segments;
    }

    private RoomChargeSegment nightlyRoomChargeSegment(ReservationDetail detail,
                                                       String roomId,
                                                       BigDecimal unitPrice,
                                                       BigDecimal nights,
                                                       LocalDateTime start,
                                                       LocalDateTime end,
                                                       int index,
                                                       String description,
                                                       String note) {
        BigDecimal safeUnit = unitPrice != null ? unitPrice : BigDecimal.ZERO;
        BigDecimal qty = nights != null && nights.compareTo(BigDecimal.ZERO) > 0 ? nights : BigDecimal.ONE;
        BigDecimal amount = safeUnit.multiply(qty).setScale(0, RoundingMode.HALF_UP);
        String ref = detail.getDetailId() + "-ROOM-" + index;
        return new RoomChargeSegment(ref, safe(roomId, detail.getRoomId()), description, qty, safeUnit, amount, start, end, note);
    }

    private String oldRoomIdForChange(RoomChangeRecord change, ReservationDetail detail) {
        return change != null ? safe(change.getOldRoomId(), detail.getRoomId()) : detail.getRoomId();
    }

    private BigDecimal normalizeOriginalUnitPrice(BigDecimal recordedPrice, BigDecimal totalQty) {
        BigDecimal price = recordedPrice != null ? recordedPrice : BigDecimal.ZERO;
        if (totalQty != null && totalQty.compareTo(BigDecimal.ONE) > 0) {
            return price.divide(totalQty, 2, RoundingMode.HALF_UP);
        }
        return price;
    }

    private RoomChargeSegment roomChargeSegment(ReservationDetail detail,
                                                String roomId,
                                                BigDecimal unitPrice,
                                                LocalDateTime start,
                                                LocalDateTime end,
                                                BigDecimal totalQty,
                                                BigDecimal totalDurationNanos,
                                                int index,
                                                boolean changedRoom) {
        BigDecimal safeUnit = unitPrice != null ? unitPrice : BigDecimal.ZERO;
        BigDecimal segmentNanos = durationNanos(start, end);
        BigDecimal qty = totalQty.multiply(segmentNanos)
                .divide(totalDurationNanos.max(BigDecimal.ONE), 4, RoundingMode.HALF_UP);
        if (qty.compareTo(BigDecimal.ZERO) <= 0) {
            qty = new BigDecimal("0.0001");
        }
        BigDecimal amount = safeUnit.multiply(qty).setScale(0, RoundingMode.HALF_UP);
        String ref = detail.getDetailId() + "-ROOM-" + index;
        String description = changedRoom
                ? "Tiền phòng " + roomDisplayName(roomId) + " (giai đoạn " + index + ")"
                : "Tiền phòng " + safe(roomId, detail.getRoomId());
        String note = changedRoom
                ? "Tính theo tỷ lệ thời gian sử dụng trong tổng thời gian lưu trú"
                : null;
        return new RoomChargeSegment(ref, safe(roomId, detail.getRoomId()), description, qty, safeUnit, amount, start, end, note);
    }

    private static BigDecimal durationNanos(LocalDateTime start, LocalDateTime end) {
        if (start == null || end == null || !end.isAfter(start)) {
            return BigDecimal.ONE;
        }
        long nanos = Duration.between(start, end).toNanos();
        return BigDecimal.valueOf(Math.max(1L, nanos));
    }

    private String roomDisplayName(String roomId) {
        String id = safe(roomId, "");
        if (id.isBlank()) {
            return "";
        }
        try {
            return roomDAO.findByRoomId(id)
                    .map(Room::getRoomName)
                    .filter(name -> name != null && !name.isBlank())
                    .map(this::compactRoomName)
                    .orElse(id);
        } catch (SQLException e) {
            return id;
        }
    }

    private String compactRoomName(String roomName) {
        String name = safe(roomName, "").trim();
        if (name.regionMatches(true, 0, "Phòng", 0, "Phòng".length())) {
            name = name.substring("Phòng".length()).trim();
        }
        return name.isBlank() ? roomName : name;
    }

    private String compactRoomNameForReceipt(String roomId) {
        String display = roomDisplayName(roomId);
        return compactRoomName(display);
    }

    private boolean isProratedRoomChangeSegment(RoomChargeSegment segment) {
        return segment != null
                && segment.note() != null
                && segment.note().toLowerCase(Locale.ROOT).contains("tỷ lệ thời gian");
    }

    private BigDecimal includedVat(BigDecimal grossAmount, LocalDate atDate) {
        BigDecimal gross = grossAmount != null ? grossAmount : BigDecimal.ZERO;
        BigDecimal rate = vatRate(atDate);
        if (gross.compareTo(BigDecimal.ZERO) <= 0 || rate.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO;
        }
        return gross.multiply(rate)
                .divide(HUNDRED.add(rate), 0, RoundingMode.HALF_UP);
    }

    private BigDecimal vatRate(LocalDate atDate) {
        String override = EnvReader.get("HOTEL_VAT_RATE", "").trim();
        if (!override.isBlank()) {
            try {
                return new BigDecimal(override.replace(",", "."));
            } catch (NumberFormatException ignored) {
                // Fall back to legal default below.
            }
        }
        LocalDate date = atDate != null ? atDate : LocalDate.now();
        return !date.isAfter(DEFAULT_REDUCED_VAT_UNTIL)
                ? DEFAULT_REDUCED_VAT_RATE
                : DEFAULT_STANDARD_VAT_RATE;
    }

    @Override
    public void issueInvoiceAndPay(String reservationId, String staffId, boolean bankTransfer) {
        if (staffId == null || staffId.isBlank()) {
            throw new ServiceException("Thiếu nhân viên.");
        }
        if (reservationId == null || reservationId.isBlank()) {
            throw new ServiceException("Thiếu mã phiếu.");
        }
        String rid = reservationId.trim();
        try {
            if (!depositReceiptDAO.isReservationReadyForPayment(rid)) {
            throw new ServiceException("Chưa đủ điều kiện: tất cả chi tiết phải đã trả phòng hoặc vắng mặt.");
            }
            String shiftId = shiftRecordDAO.findOpenRecordIdForStaff(staffId.trim())
                    .orElseThrow(() -> new ServiceException("Không có ca làm đang mở cho nhân viên. Mở ca trước khi lập hóa đơn."));
            Reservation res = loadReservationOrThrow(rid);
            if (res.getExpectedCheckIn() == null || res.getExpectedCheckOut() == null) {
                throw new ServiceException("Phiếu thiếu thời gian nhận/trả dự kiến — không lập hóa đơn.");
            }
            List<ReservationDetail> details = reservationDetailDAO.findByReservationId(rid);
            List<RoomChangeRecord> roomChanges = roomChangeRecordDAO.findByReservationId(rid);
            LocalDateTime payTime = LocalDateTime.now();
            BigDecimal totalRoom = BigDecimal.ZERO;
            for (ReservationDetail d : details) {
                if ("Cancelled".equalsIgnoreCase(d.getStatusRD())) {
                    continue;
                }
                if (isNoShowDetail(d)) {
                    continue;
                } else {
                    totalRoom = totalRoom.add(checkoutRoomChargeSegments(res, d, roomChangesForDetail(roomChanges, d.getDetailId()))
                            .stream()
                            .map(RoomChargeSegment::amount)
                            .reduce(BigDecimal.ZERO, BigDecimal::add));
                }
            }
            List<ServiceUsage> serviceUsages = serviceUsageDAO.findByReservationId(rid);
            BigDecimal totalService = serviceUsages.stream()
                    .map(u -> (u.getUnitPrice() != null ? u.getUnitPrice() : BigDecimal.ZERO)
                            .multiply(BigDecimal.valueOf(u.getQuantity())))
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            List<ISurchargeRecordDAO.DamageChargeRow> damageCharges = surchargeRecordDAO.findDamageChargesByReservationId(rid);
            List<ISurchargeRecordDAO.TimeChargeRow> timeCharges = surchargeRecordDAO.findTimeChargesByReservationId(rid);
            BigDecimal totalSurcharge = totalDamageCharges(damageCharges)
                    .add(totalTimeCharges(timeCharges))
                    .add(calculateWalkInHourlyLateSurcharge(res, details));
            BigDecimal deposit = checkoutDepositCredit(details);
            BigDecimal refunded = BigDecimal.ZERO;
            PromotionDiscount promotionDiscount = resolveAutomaticPromotionDiscount(totalRoom.add(totalService), payTime);
            BigDecimal discount = promotionDiscount.amount();
            BigDecimal gross = totalRoom.add(totalService).add(totalSurcharge).subtract(discount);
            BigDecimal net = gross.subtract(deposit).setScale(0, RoundingMode.HALF_UP);
            if (net.compareTo(BigDecimal.ZERO) < 0) {
                net = BigDecimal.ZERO;
            }
            Optional<String> existingInvoiceId = invoiceDAO.findInvoiceIdByReservation(rid);
            String invId = existingInvoiceId.orElseGet(() -> BookingIds.prefixed("INV"));
            String invoiceRemarks = "Tự động ghi nhận hóa đơn, đã trừ cọc và giảm giá.";
            if (existingInvoiceId.isPresent()) {
                invoiceDAO.updatePaymentSnapshot(
                        invId,
                        payTime,
                        promotionDiscount.promoCode(),
                        totalRoom,
                        totalService,
                        totalSurcharge,
                        discount,
                        deposit,
                        refunded,
                        net,
                        bankTransfer,
                        invoiceRemarks);
            } else {
                invoiceDAO.insertInvoice(
                        invId,
                        shiftId,
                        rid,
                        payTime,
                        promotionDiscount.promoCode(),
                        totalRoom,
                        totalService,
                        totalSurcharge,
                        discount,
                        deposit,
                        refunded,
                        net,
                        bankTransfer,
                        invoiceRemarks);
            }
            for (ReservationDetail d : details) {
                if ("Cancelled".equalsIgnoreCase(d.getStatusRD())
                        || !STATUS_CHECKED_OUT.equals(d.getStatusRD())) {
                    continue;
                }
                for (RoomChargeSegment segment : checkoutRoomChargeSegments(res, d, roomChangesForDetail(roomChanges, d.getDetailId()))) {
                    if (invoiceDetailDAO.existsLine(invId, d.getDetailId(), "RoomCharge", segment.referenceId())) {
                        continue;
                    }
                    BigDecimal lineAmt = segment.amount().compareTo(BigDecimal.ZERO) > 0 ? segment.amount() : new BigDecimal("0.01");
                    boolean proratedRoomChange = isProratedRoomChangeSegment(segment);
                    invoiceDetailDAO.insertLine(
                            BookingIds.prefixed("LI"),
                            invId,
                            d.getDetailId(),
                            "RoomCharge",
                            segment.referenceId(),
                            segment.description(),
                            segment.quantity(),
                            Boolean.TRUE.equals(d.getRentalType()) ? "Hour" : "Night",
                            segment.unitPrice().compareTo(BigDecimal.ZERO) > 0 ? segment.unitPrice() : new BigDecimal("0.01"),
                            includedVat(lineAmt, payTime.toLocalDate()),
                            lineAmt,
                            segment.start(),
                            segment.end(),
                            proratedRoomChange ? null : segment.note());
                }
            }
            for (ServiceUsage usage : serviceUsages) {
                BigDecimal unitPrice = usage.getUnitPrice() != null ? usage.getUnitPrice() : BigDecimal.ZERO;
                BigDecimal quantity = BigDecimal.valueOf(Math.max(1, usage.getQuantity()));
                BigDecimal lineTotal = unitPrice.multiply(quantity);
                if (lineTotal.compareTo(BigDecimal.ZERO) <= 0) {
                    continue;
                }
                String serviceName = usage.getRemarks() != null && !usage.getRemarks().isBlank()
                        ? usage.getRemarks()
                        : usage.getServiceId();
                invoiceDetailDAO.insertLine(
                        BookingIds.prefixed("LI"),
                        invId,
                        usage.getReservationDetailId(),
                        "ServiceCharge",
                        usage.getUsageId(),
                        "Dịch vụ " + serviceName,
                        quantity,
                        "Item",
                        unitPrice,
                        includedVat(lineTotal, payTime.toLocalDate()),
                        lineTotal,
                        usage.getUsageTime(),
                        usage.getUsageTime(),
                        null);
            }
            insertDamageChargeLines(invId, damageCharges);
            insertTimeChargeLines(invId, timeCharges);
            insertWalkInHourlyLateSurchargeLines(invId, res, details);
            reservationDAO.updateStatusReservation(rid, "CheckedOut");
        } catch (ServiceException e) {
            throw e;
        } catch (SQLException e) {
            throw new ServiceException("Lỗi hóa đơn: " + e.getMessage());
        }
    }

    @Override
    public List<ExtraService> listActiveExtraServices() {
        try {
            return extraServiceDAO.findActiveBillable();
        } catch (SQLException e) {
            throw new ServiceException("Không tải được danh mục dịch vụ: " + e.getMessage());
        }
    }

    @Override
    public List<RoomAsset> listCompensatableRoomAssets() {
        try {
            return roomAssetDAO.findCompensatableActive();
        } catch (SQLException e) {
            throw new ServiceException("Không tải được danh mục tài sản phụ thu: " + e.getMessage());
        }
    }

    @Override
    public List<RoomAsset> listCompensatableRoomAssets(String roomId) {
        if (roomId == null || roomId.isBlank()) {
            return List.of();
        }
        try {
            return roomAssetDAO.findCompensatableActiveByRoomId(roomId.trim());
        } catch (SQLException e) {
            throw new ServiceException("Không tải được tài sản của phòng " + roomId + ": " + e.getMessage());
        }
    }

    @Override
    public void recordDamageSurcharge(String reservationDetailId,
                                      String staffId,
                                      List<DamageSurchargeOrderLine> lines,
                                      String remarks) {
        String detId = requireDetailId(reservationDetailId);
        if (staffId == null || staffId.isBlank()) {
            throw new ServiceException("Thiếu nhân viên ghi phụ thu.");
        }
        if (lines == null || lines.isEmpty()) {
            throw new ServiceException("Chưa chọn tài sản hư hại.");
        }
        try {
            ReservationDetail d = loadDetailOrThrow(detId);
            if (!STATUS_CHECKING_OUT.equals(d.getStatusRD()) && !STATUS_RD_AFTER_CHECK_IN.equals(d.getStatusRD())) {
                throw new ServiceException("Chỉ ghi phụ thu khi phòng đang lưu trú hoặc đang kiểm tra trả phòng.");
            }
            Map<String, RoomAsset> roomAssetsById = new HashMap<>();
            for (RoomAsset asset : roomAssetDAO.findCompensatableActiveByRoomId(d.getRoomId())) {
                if (asset.getAssetId() != null) {
                    roomAssetsById.put(asset.getAssetId().trim(), asset);
                }
            }
            record ValidDamageLine(RoomAsset asset, int quantity, BigDecimal unitPrice) {
            }
            List<ValidDamageLine> validLines = new ArrayList<>();
            for (DamageSurchargeOrderLine line : lines) {
                if (line == null || line.assetId() == null || line.assetId().isBlank() || line.quantity() < 1) {
                    continue;
                }
                RoomAsset asset = roomAssetsById.get(line.assetId().trim());
                if (asset == null) {
                    throw new ServiceException("Tài sản đã chọn không thuộc phòng đang phụ thu hoặc chưa được khai báo số lượng.");
                }
                if (Boolean.FALSE.equals(asset.getIsActive())) {
                    throw new ServiceException("Tài sản «" + asset.getAssetName() + "» đã ngừng áp dụng.");
                }
                int available = asset.getAmount() != null ? Math.max(0, asset.getAmount()) : 0;
                int alreadyCharged = surchargeRecordDAO.sumDamageQuantityForDetailAsset(detId, asset.getAssetId());
                if (alreadyCharged > 0) {
                    throw new ServiceException("Tài sản «" + asset.getAssetName()
                            + "» đã được ghi phụ thu trước đó, không thể ghi phụ thu lại cùng tài sản.");
                }
                int remaining = Math.max(0, available - alreadyCharged);
                if (remaining <= 0) {
                    throw new ServiceException("Tài sản «" + asset.getAssetName()
                            + "» đã được phụ thu đủ số lượng của phòng, không thể phụ thu thêm.");
                }
                if (line.quantity() > remaining) {
                    throw new ServiceException("Số lượng phụ thu «" + asset.getAssetName()
                            + "» vượt quá số lượng còn được phụ thu (" + remaining
                            + "/" + available + ", đã phụ thu " + alreadyCharged + ").");
                }
                BigDecimal unit = asset.getCompensationPrice() != null ? asset.getCompensationPrice() : BigDecimal.ZERO;
                if (unit.compareTo(BigDecimal.ZERO) <= 0) {
                    throw new ServiceException("Tài sản «" + asset.getAssetName() + "» chưa có đơn giá đền bù hợp lệ.");
                }
                validLines.add(new ValidDamageLine(asset, line.quantity(), unit));
            }
            if (validLines.isEmpty()) {
                throw new ServiceException("Không có dòng phụ thu hợp lệ.");
            }
            String surchargeId = BookingIds.prefixed("SR");
            surchargeRecordDAO.insertSurchargeRecord(
                    surchargeId,
                    detId,
                    staffId.trim(),
                    remarks != null && !remarks.isBlank() ? remarks.trim() : "Phụ thu hư hại tài sản",
                    LocalDateTime.now());
            for (ValidDamageLine line : validLines) {
                surchargeRecordDAO.insertDamageSurchargeDetail(
                        BookingIds.prefixed("DS"),
                        surchargeId,
                        line.asset().getAssetId(),
                        line.quantity(),
                        line.unitPrice());
            }
        } catch (ServiceException e) {
            throw e;
        } catch (SQLException e) {
            throw new ServiceException("Không ghi được phụ thu tài sản: " + e.getMessage());
        }
    }

    @Override
    public int damageQuantityAlreadyCharged(String reservationDetailId, String assetId) {
        String detId = requireDetailId(reservationDetailId);
        if (assetId == null || assetId.isBlank()) {
            return 0;
        }
        try {
            return surchargeRecordDAO.sumDamageQuantityForDetailAsset(detId, assetId.trim());
        } catch (SQLException e) {
            throw new ServiceException("Không kiểm tra được số lượng tài sản đã phụ thu: " + e.getMessage());
        }
    }

    @Override
    public void recordExtraServicesForStayingDetail(String reservationDetailId, List<ServiceOrderLine> lines) {
        String detId = requireDetailId(reservationDetailId);
        if (lines == null || lines.isEmpty()) {
            throw new ServiceException("Chưa chọn dịch vụ nào.");
        }
        try {
            ReservationDetail d = loadDetailOrThrow(detId);
            String st = d.getStatusRD();
            if (!STATUS_RD_AFTER_CHECK_IN.equals(st)) {
            throw new ServiceException("Chỉ ghi dịch vụ khi phòng đang lưu trú.");
            }
            List<ServiceUsage> batch = new ArrayList<>();
            LocalDateTime now = LocalDateTime.now();
            for (ServiceOrderLine line : lines) {
                if (line == null || line.serviceId() == null || line.serviceId().isBlank() || line.quantity() < 1) {
                    continue;
                }
                ExtraService svc = extraServiceDAO.findById(line.serviceId().trim())
                        .orElseThrow(() -> new ServiceException("Không tìm thấy dịch vụ: " + line.serviceId()));
                if (svc.getIsActive() != null && !svc.getIsActive()) {
                    throw new ServiceException("Dịch vụ «" + svc.getServiceName() + "» đã ngừng kinh doanh.");
                }
                if (svc.getPrice() == null || svc.getPrice().compareTo(BigDecimal.ZERO) <= 0) {
                    throw new ServiceException("Dịch vụ «" + svc.getServiceName() + "» chưa có đơn giá hợp lệ.");
                }
                ServiceUsage u = new ServiceUsage();
                u.setUsageId(BookingIds.prefixed("USG"));
                u.setReservationDetailId(detId);
                u.setServiceId(svc.getServiceId());
                u.setQuantity(line.quantity());
                u.setUnitPrice(svc.getPrice());
                u.setUsageTime(now);
                u.setRemarks(null);
                batch.add(u);
            }
            if (batch.isEmpty()) {
                throw new ServiceException("Chưa có dòng hợp lệ (chọn số lượng ≥ 1 cho ít nhất một dịch vụ).");
            }
            serviceUsageDAO.insertAll(batch);
        } catch (ServiceException e) {
            throw e;
        } catch (SQLException e) {
            throw new ServiceException("Không ghi được dịch vụ: " + e.getMessage());
        }
    }

    @Override
    public List<ServiceUsageSummary> listServiceUsagesForDetail(String reservationDetailId) {
        String detId = requireDetailId(reservationDetailId);
        try {
            return serviceUsageDAO.findSummariesByReservationDetailId(detId);
        } catch (SQLException e) {
            throw new ServiceException("Không tải được danh sách dịch vụ đã gọi: " + e.getMessage());
        }
    }

    @Override
    public void extendWalkInStay(String reservationDetailId,
                                 String staffId,
                                 LocalDateTime newExpectedCheckOut,
                                 String remarks) {
        if (staffId == null || staffId.isBlank()) {
            throw new ServiceException("Thiếu nhân viên.");
        }
        if (newExpectedCheckOut == null) {
            throw new ServiceException("Thiếu thời gian trả mới.");
        }
        String detId = requireDetailId(reservationDetailId);
        try {
            ReservationDetail d = loadDetailOrThrow(detId);
            Reservation r = loadReservationOrThrow(d.getReservationId());
            if (!"WalkIn".equalsIgnoreCase(r.getBookingType())) {
            throw new ServiceException("Chỉ gia hạn ở màn này cho khách vãng lai.");
            }
            if (!STATUS_RD_AFTER_CHECK_IN.equals(d.getStatusRD()) && !"CheckedIn".equals(d.getStatusRD())) {
                throw new ServiceException("Chỉ gia hạn khi đang lưu trú.");
            }
            LocalDateTime oldOut = r.getExpectedCheckOut();
            if (oldOut == null || !newExpectedCheckOut.isAfter(oldOut)) {
                throw new ServiceException("Thời gian trả mới phải sau thời gian trả hiện tại của phiếu.");
            }
            ensureWalkInBeforePendingPrebook(d.getRoomId(), r.getExpectedCheckIn(), newExpectedCheckOut);
            long addMinutes = java.time.Duration.between(oldOut, newExpectedCheckOut).toMinutes();
            if (addMinutes <= 0) {
                throw new ServiceException("Thời lượng gia hạn không hợp lệ.");
            }
            Room room = roomDAO.findByRoomId(d.getRoomId())
                    .orElseThrow(() -> new ServiceException("Không tìm thấy phòng."));
            BigDecimal nightly = nightlyRateForRoomType(room.getRoomTypeId());
            BigDecimal oldPrice = d.getActualRentalPrice() != null ? d.getActualRentalPrice() : BigDecimal.ZERO;
            boolean hourlyStay = Boolean.TRUE.equals(d.getRentalType());
            BigDecimal newPrice;
            Boolean newRentalType = d.getRentalType();
            if (!hourlyStay) {
                long extraNights = ChronoUnit.DAYS.between(oldOut.toLocalDate(), newExpectedCheckOut.toLocalDate());
                if (extraNights < 1) {
                    extraNights = 1;
                }
                newPrice = oldPrice.add(nightly.multiply(BigDecimal.valueOf(extraNights))).setScale(2, RoundingMode.HALF_UP);
            } else {
                long totalMinutes = java.time.Duration.between(r.getExpectedCheckIn(), newExpectedCheckOut).toMinutes();
                if (totalMinutes > 8 * 60L) {
                    newRentalType = false;
                    LocalDateTime normalizedOut = LocalDateTime.of(r.getExpectedCheckIn().toLocalDate().plusDays(1), LocalTime.NOON);
                    if (!normalizedOut.isAfter(oldOut)) {
                        normalizedOut = LocalDateTime.of(oldOut.toLocalDate().plusDays(1), LocalTime.NOON);
                    }
                    newExpectedCheckOut = normalizedOut;
                    newPrice = nightly.add(earlyCheckInSurcharge(room.getRoomTypeId(), r.getExpectedCheckIn(), nightly))
                            .setScale(2, RoundingMode.HALF_UP);
                } else {
                    newPrice = oldPrice;
                }
            }
            stayExtensionDAO.insert(
                    BookingIds.prefixed("EXT"),
                    detId,
                    oldOut,
                    newExpectedCheckOut,
                    oldPrice,
                    newPrice,
                    LocalDateTime.now(),
                    staffId.trim(),
                    remarks);
            reservationDAO.updateExpectedCheckOut(r.getReservationId(), newExpectedCheckOut);
            reservationDetailDAO.updateRoomAndPrice(detId, d.getRoomId(), newPrice, newRentalType);
        } catch (ServiceException e) {
            throw e;
        } catch (SQLException e) {
            throw new ServiceException("Lỗi gia hạn: " + e.getMessage());
        }
    }

    private boolean ensureWalkInBeforePendingPrebook(String roomId,
                                                     LocalDateTime expectedCheckIn,
                                                     LocalDateTime expectedCheckOut) throws SQLException {
        if (roomId == null || expectedCheckIn == null || expectedCheckOut == null) {
            return false;
        }
        boolean hasPendingPrebook = false;
        LocalDate date = expectedCheckIn.toLocalDate();
        LocalDate endDate = expectedCheckOut.toLocalDate();
        while (!date.isAfter(endDate)) {
            Optional<LocalDateTime> nextPreBookOpt = reservationDetailDAO.findFirstPendingPreBookedCheckInForRoomOnDate(roomId, date);
            if (nextPreBookOpt.isPresent()) {
                hasPendingPrebook = true;
                LocalDateTime limit = nextPreBookOpt.get();
                if (limit.toLocalTime().equals(LocalTime.of(14, 0))) {
                    limit = date.atTime(12, 0);
                }
                if (expectedCheckOut.isAfter(limit)) {
                    throw new ServiceException("Phòng " + roomId
                            + " đã có khách đặt trước trong ngày, khách vãng lai phải trả phòng trước hoặc đúng "
                            + limit.toLocalTime() + ".");
                }
            }
            date = date.plusDays(1);
        }
        return hasPendingPrebook;
    }

    private BigDecimal checkoutDepositCredit(List<ReservationDetail> details) throws SQLException {
        if (details == null || details.isEmpty()) {
            return BigDecimal.ZERO;
        }
        BigDecimal total = BigDecimal.ZERO;
        for (ReservationDetail detail : details) {
            if (detail == null || isNoShowDetail(detail) || "Cancelled".equalsIgnoreCase(detail.getStatusRD())) {
                continue;
            }
            total = total.add(depositReceiptDAO.sumDepositAmountForDetail(detail.getDetailId()));
        }
        return total;
    }

    private BigDecimal cancellationRetention(List<ReservationDetail> details) throws SQLException {
        if (details == null || details.isEmpty()) {
            return BigDecimal.ZERO;
        }
        BigDecimal total = BigDecimal.ZERO;
        for (ReservationDetail detail : details) {
            if (detail == null || !"Cancelled".equalsIgnoreCase(detail.getStatusRD())) {
                continue;
            }
            BigDecimal deposit = depositReceiptDAO.sumDepositAmountForDetail(detail.getDetailId());
            BigDecimal refunded = refundReceiptDAO.sumRefundedForReservationDetail(detail.getDetailId());
            BigDecimal retained = deposit.subtract(refunded).setScale(2, RoundingMode.HALF_UP);
            if (retained.compareTo(BigDecimal.ZERO) > 0) {
                total = total.add(retained);
            }
        }
        return total;
    }

    private BigDecimal noShowDepositRevenue(List<ReservationDetail> details) throws SQLException {
        if (details == null || details.isEmpty()) {
            return BigDecimal.ZERO;
        }
        BigDecimal total = BigDecimal.ZERO;
        for (ReservationDetail detail : details) {
            if (isNoShowDetail(detail)) {
                total = total.add(depositReceiptDAO.sumDepositAmountForDetail(detail.getDetailId()));
            }
        }
        return total;
    }

    private BigDecimal hourlyRateForRoomType(String roomTypeId) throws SQLException {
        Map<String, Map<Integer, BigDecimal>> map = roomRateDAO.findCurrentPriceMap();
        BigDecimal p = map.getOrDefault(roomTypeId, Map.of()).get(1);
        return p != null && p.compareTo(BigDecimal.ZERO) > 0 ? p : BigDecimal.ZERO;
    }

    private BigDecimal nightlyRateForRoomType(String roomTypeId) throws SQLException {
        Map<String, Map<Integer, BigDecimal>> map = roomRateDAO.findCurrentPriceMap();
        BigDecimal p = map.getOrDefault(roomTypeId, Map.of()).get(0);
        if (p == null || p.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ServiceException("Chưa có giá đêm (RoomRate) cho loại phòng " + roomTypeId);
        }
        return p;
    }

    private int maxOccupancyForRoom(String roomId) throws SQLException {
        Room room = roomDAO.findByRoomId(roomId)
                .orElseThrow(() -> new ServiceException("Không tìm thấy phòng."));
        return roomTypeDAO.findAllOrdered().stream()
                .filter(t -> t.roomTypeId().equals(room.getRoomTypeId()))
                .findFirst()
                .map(IRoomTypeDAO.RoomTypeRow::maxOccupancy)
                .orElse(1);
    }

    private static String requireDetailId(String reservationDetailId) {
        if (reservationDetailId == null || reservationDetailId.isBlank()) {
            throw new ServiceException("Thiếu mã chi tiết đặt phòng.");
        }
        return reservationDetailId.trim();
    }

    private ReservationDetail loadDetailOrThrow(String detailId) throws SQLException {
        return reservationDetailDAO.findByDetailId(detailId)
                .orElseThrow(() -> new ServiceException("Không tìm thấy chi tiết đặt phòng."));
    }

    private Reservation loadReservationOrThrow(String reservationId) throws SQLException {
        return reservationDAO.findById(reservationId)
                .orElseThrow(() -> new ServiceException("Không tìm thấy phiếu đặt phòng."));
    }

    /**
     * Chính sách hủy đặt trước:
     * còn >= 70% thời gian từ lúc đặt đến check-in: hoàn 100%;
     * còn 30-70%: hoàn 50%; còn < 30%: không hoàn.
     */
    private static CancellationRefundRule resolveCancelRefundRule(LocalDateTime bookingDate,
                                                                  LocalDateTime expectedCheckIn,
                                                                  LocalDateTime cancelTime) {
        LocalDateTime now = cancelTime != null ? cancelTime : LocalDateTime.now();
        long hoursBefore = expectedCheckIn != null ? ChronoUnit.HOURS.between(now, expectedCheckIn) : 0;
        long totalHours = bookingDate != null && expectedCheckIn != null
                ? ChronoUnit.HOURS.between(bookingDate, expectedCheckIn)
                : 0;
        BigDecimal remainingPercent = totalHours > 0
                ? BigDecimal.valueOf(hoursBefore)
                        .multiply(HUNDRED)
                        .divide(BigDecimal.valueOf(totalHours), 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;
        if (remainingPercent.compareTo(new BigDecimal("70")) >= 0) {
            return new CancellationRefundRule(HUNDRED, hoursBefore, "còn ≥ 70% thời gian trước nhận phòng, hoàn 100%");
        }
        if (remainingPercent.compareTo(new BigDecimal("30")) >= 0) {
            return new CancellationRefundRule(new BigDecimal("50"), hoursBefore, "còn 30–70% thời gian trước nhận phòng, mất 50% cọc");
        }
        return new CancellationRefundRule(BigDecimal.ZERO, hoursBefore, "còn < 30% thời gian trước nhận phòng, mất 100% cọc");
    }

    private record CancellationRefundRule(BigDecimal refundPercent, long hoursBeforeCheckIn, String policyLabel) {
    }

    /**
     * Một {@code Invoice} duy nhất / {@code reservationId}: lập khi phát sinh doanh thu giữ cọc và chưa có hóa đơn.
     */
    private void issueCancellationRetentionInvoiceIfNeeded(String reservationId,
                                                          String staffId,
                                                          List<ReservationDetail> detailsAfterCancel,
                                                          Reservation reservation,
                                                          String prevalidatedShiftId) throws SQLException {
        BigDecimal totalRetention = BigDecimal.ZERO;
        BigDecimal totalDeposits = BigDecimal.ZERO;
        BigDecimal totalRefunded = BigDecimal.ZERO;
        List<ReservationDetail> lines = new ArrayList<>();
        Optional<String> existingInvoiceId = invoiceDAO.findInvoiceIdByReservation(reservationId);
        for (ReservationDetail det : detailsAfterCancel) {
            if (!"Cancelled".equals(det.getStatusRD())) {
                continue;
            }
            if (existingInvoiceId.isPresent()
                    && invoiceDetailDAO.existsLine(existingInvoiceId.get(), det.getDetailId(), "RoomCharge", det.getDetailId())) {
                continue;
            }
            BigDecimal dep = depositReceiptDAO.sumDepositAmountForDetail(det.getDetailId());
            BigDecimal ref = refundReceiptDAO.sumRefundedForReservationDetail(det.getDetailId());
            totalDeposits = totalDeposits.add(dep);
            totalRefunded = totalRefunded.add(ref);
            BigDecimal retention = dep.subtract(ref).setScale(2, RoundingMode.HALF_UP);
            if (retention.compareTo(BigDecimal.ZERO) > 0) {
                totalRetention = totalRetention.add(retention);
                lines.add(det);
            }
        }
        if (totalRetention.compareTo(BigDecimal.ZERO) <= 0) {
            return;
        }
        LocalDateTime invoiceTime = LocalDateTime.now();
        String invId;
        if (existingInvoiceId.isPresent()) {
            invId = existingInvoiceId.get();
            invoiceDAO.addCancellationRetentionTotals(invId, totalRetention, totalDeposits, totalRefunded, totalRetention);
        } else {
            String shiftId = prevalidatedShiftId != null && !prevalidatedShiftId.isBlank()
                    ? prevalidatedShiftId
                    : resolveOpenShiftIdForRevenue(staffId)
                            .orElseThrow(() -> new ServiceException(
                                    "Không có ca làm đang mở. Cần mở ca trước khi lập hóa đơn giữ cọc sau hủy."));
            invId = BookingIds.prefixed("INV");
            invoiceDAO.insertInvoice(
                    invId,
                    shiftId,
                    reservationId,
                    invoiceTime,
                    null,
                    totalRetention,
                    BigDecimal.ZERO,
                    BigDecimal.ZERO,
                    BigDecimal.ZERO,
                    totalDeposits,
                    totalRefunded,
                    totalRetention,
                    false,
                    "Hóa đơn giữ cọc sau hủy phòng đặt trước (doanh thu phần không hoàn).");
        }
        LocalDateTime in = reservation.getExpectedCheckIn();
        LocalDateTime out = reservation.getExpectedCheckOut();
        for (ReservationDetail det : lines) {
            BigDecimal dep = depositReceiptDAO.sumDepositAmountForDetail(det.getDetailId());
            BigDecimal ref = refundReceiptDAO.sumRefundedForReservationDetail(det.getDetailId());
            BigDecimal retention = dep.subtract(ref).setScale(2, RoundingMode.HALF_UP);
            invoiceDetailDAO.insertLine(
                    BookingIds.prefixed("LI"),
                    invId,
                    det.getDetailId(),
                    "RoomCharge",
                    det.getDetailId(),
                    "Giữ cọc (hủy đặt trước) — phòng " + det.getRoomId(),
                    BigDecimal.ONE,
                    "Night",
                    retention,
                    BigDecimal.ZERO,
                    retention,
                    in,
                    out,
                    null);
        }
    }

    private Optional<String> resolveOpenShiftIdForRevenue(String staffId) throws SQLException {
        Optional<String> own = shiftRecordDAO.findOpenRecordIdForStaff(staffId);
        if (own.isPresent()) {
            return own;
        }
        Optional<String> latest = shiftRecordDAO.findLatestOpenRecordId();
        if (latest.isPresent()) {
            return latest;
        }
        return Optional.empty();
    }

    private boolean isNoShowDetail(ReservationDetail detail) {
        return detail != null && "NoShow".equalsIgnoreCase(detail.getStatusRD());
    }

    private void issueNoShowDepositInvoiceForDetailIfNeeded(String reservationId,
                                                            String staffId,
                                                            ReservationDetail detail,
                                                            Reservation reservation) throws SQLException {
        BigDecimal deposit = depositReceiptDAO.sumDepositAmountForDetail(detail.getDetailId());
        if (deposit.compareTo(BigDecimal.ZERO) <= 0) {
            return;
        }
        String invId;
        Optional<String> existingInvoiceId = invoiceDAO.findInvoiceIdByReservation(reservationId);
        if (existingInvoiceId.isPresent()) {
            invId = existingInvoiceId.get();
            if (invoiceDetailDAO.existsLine(invId, detail.getDetailId(), "RoomCharge", detail.getDetailId())) {
                return;
            }
            invoiceDAO.addCancellationRetentionTotals(invId, deposit, BigDecimal.ZERO, BigDecimal.ZERO, deposit);
        } else {
            String shiftId = shiftRecordDAO.findOpenRecordIdForStaff(staffId)
                    .orElseThrow(() -> new ServiceException(
                            "Không có ca làm đang mở nên không lập được hóa đơn giữ cọc khách vắng mặt."));
            invId = BookingIds.prefixed("INV");
            invoiceDAO.insertInvoice(
                    invId,
                    shiftId,
                    reservationId,
                    LocalDateTime.now(),
                    null,
                    deposit,
                    BigDecimal.ZERO,
                    BigDecimal.ZERO,
                    BigDecimal.ZERO,
                    BigDecimal.ZERO,
                    BigDecimal.ZERO,
                    deposit,
                    false,
                    "Hóa đơn khách vắng mặt: giữ 100% tiền cọc đặt trước.");
        }
        invoiceDetailDAO.insertLine(
                BookingIds.prefixed("LI"),
                invId,
                detail.getDetailId(),
                "RoomCharge",
                detail.getDetailId(),
                "Giữ 100% cọc khách vắng mặt - phòng " + detail.getRoomId(),
                BigDecimal.ONE,
                "Night",
                deposit,
                includedVat(deposit, LocalDate.now()),
                deposit,
                reservation.getExpectedCheckIn(),
                reservation.getExpectedCheckOut(),
                null);
    }

    private BigDecimal totalDamageCharges(List<ISurchargeRecordDAO.DamageChargeRow> rows) {
        if (rows == null) {
            return BigDecimal.ZERO;
        }
        return rows.stream()
                .map(row -> (row.unitPrice() != null ? row.unitPrice() : BigDecimal.ZERO)
                        .multiply(BigDecimal.valueOf(Math.max(1, row.quantity()))))
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(0, RoundingMode.HALF_UP);
    }

    private BigDecimal totalTimeCharges(List<ISurchargeRecordDAO.TimeChargeRow> rows) {
        if (rows == null) {
            return BigDecimal.ZERO;
        }
        return rows.stream()
                .map(row -> timeChargeAmount(row).totalAmount())
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(0, RoundingMode.HALF_UP);
    }

    private TimeChargeAmount timeChargeAmount(ISurchargeRecordDAO.TimeChargeRow row) {
        BigDecimal base = row.baseAmount() != null ? row.baseAmount() : BigDecimal.ZERO;
        BigDecimal percent = row.penaltyPercentage() != null ? row.penaltyPercentage() : BigDecimal.ZERO;
        BigDecimal amount = base.multiply(percent).divide(HUNDRED, 0, RoundingMode.HALF_UP);
        return new TimeChargeAmount(base, percent, amount);
    }

    private void insertDamageChargeLines(String invoiceId, List<ISurchargeRecordDAO.DamageChargeRow> rows) throws SQLException {
        if (rows == null) {
            return;
        }
        for (ISurchargeRecordDAO.DamageChargeRow row : rows) {
            BigDecimal unit = row.unitPrice() != null ? row.unitPrice() : BigDecimal.ZERO;
            BigDecimal qty = BigDecimal.valueOf(Math.max(1, row.quantity()));
            BigDecimal total = unit.multiply(qty);
            if (total.compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }
            invoiceDetailDAO.insertLine(
                    BookingIds.prefixed("LI"),
                    invoiceId,
                    row.detailId(),
                    "DamageCharge",
                    row.surchargeDetailId(),
                    "Phụ thu hư hại " + row.assetName(),
                    qty,
                    "Item",
                    unit,
                    includedVat(total, LocalDate.now()),
                    total,
                    row.createdAt(),
                    row.createdAt(),
                    row.remarks());
        }
    }

    private void insertTimeChargeLines(String invoiceId, List<ISurchargeRecordDAO.TimeChargeRow> rows) throws SQLException {
        if (rows == null) {
            return;
        }
        for (ISurchargeRecordDAO.TimeChargeRow row : rows) {
            TimeChargeAmount amount = timeChargeAmount(row);
            if (amount.totalAmount().compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }
            invoiceDetailDAO.insertLine(
                    BookingIds.prefixed("LI"),
                    invoiceId,
                    row.detailId(),
                    "TimeSurcharge",
                    row.surchargeDetailId(),
                    "Phụ thu thời gian " + timeSurchargeCategoryVi(row.category()),
                    BigDecimal.ONE,
                    "Item",
                    amount.totalAmount(),
                    includedVat(amount.totalAmount(), LocalDate.now()),
                    amount.totalAmount(),
                    row.createdAt(),
                    row.createdAt(),
                    "Cơ sở " + amount.baseAmount().setScale(0, RoundingMode.HALF_UP) + "đ, tỷ lệ " + amount.percent() + "%");
        }
    }

    private static String timeSurchargeCategoryVi(String category) {
        return switch (category == null ? "" : category.trim()) {
            case "EarlyCheckIn" -> "nhận phòng sớm";
            case "LateCheckOutByHour" -> "trả phòng trễ theo giờ";
            case "LateCheckOutByNight" -> "trả phòng trễ theo đêm";
            default -> category == null || category.isBlank() ? "phụ thu" : category.trim();
        };
    }

    private PromotionDiscount resolveAutomaticPromotionDiscount(BigDecimal discountBase, LocalDateTime at) throws SQLException {
        BigDecimal base = discountBase != null ? discountBase : BigDecimal.ZERO;
        Promotion best = null;
        BigDecimal bestDiscount = BigDecimal.ZERO;
        for (Promotion promotion : promotionDAO.findAllOrdered()) {
            if (!EffectiveDateRanges.isEffectiveAt(promotion.getValidFrom(), promotion.getValidTo(), at)) {
                continue;
            }
            BigDecimal minPrice = promotion.getMinPrice() != null ? promotion.getMinPrice() : BigDecimal.ZERO;
            if (base.compareTo(minPrice) < 0) {
                continue;
            }
            BigDecimal percent = promotion.getDiscountPercentage() != null ? promotion.getDiscountPercentage() : BigDecimal.ZERO;
            BigDecimal discount = base.multiply(percent).divide(HUNDRED, 0, RoundingMode.HALF_UP);
            if (discount.compareTo(bestDiscount) > 0) {
                best = promotion;
                bestDiscount = discount;
            }
        }
        return best != null ? new PromotionDiscount(best.getPromoCode(), bestDiscount) : new PromotionDiscount(null, BigDecimal.ZERO);
    }

    private void insertRoomChangeSnapshotLines(String invoiceId, List<RoomChangeRecord> records, Reservation reservation) throws SQLException {
        if (records == null) {
            return;
        }
        for (RoomChangeRecord record : records) {
            BigDecimal oldPrice = record.getOldUnitPrice() != null ? record.getOldUnitPrice() : BigDecimal.ZERO;
            BigDecimal newPrice = record.getNewUnitPrice() != null ? record.getNewUnitPrice() : BigDecimal.ZERO;
            if (newPrice.compareTo(oldPrice) <= 0) {
                continue;
            }
            invoiceDetailDAO.insertLine(
                    BookingIds.prefixed("LI"),
                    invoiceId,
                    record.getReservationDetailId(),
                    "RoomChangeCharge",
                    record.getRecordId(),
                    "Đổi phòng: giá cũ " + record.getOldRoomId() + " → giá mới " + record.getNewRoomId(),
                    BigDecimal.ONE,
                    "Night",
                    newPrice.subtract(oldPrice),
                    includedVat(newPrice.subtract(oldPrice), LocalDate.now()),
                    newPrice.subtract(oldPrice),
                    record.getCreatedAt() != null ? record.getCreatedAt() : reservation.getExpectedCheckIn(),
                    reservation.getExpectedCheckOut(),
                    "Snapshot giá cũ " + oldPrice.setScale(0, RoundingMode.HALF_UP)
                            + "đ, giá mới " + newPrice.setScale(0, RoundingMode.HALF_UP) + "đ");
        }
    }

    private record TimeChargeAmount(BigDecimal baseAmount, BigDecimal percent, BigDecimal totalAmount) {
    }

    private record PromotionDiscount(String promoCode, BigDecimal amount) {
    }

    private BigDecimal calculateWalkInHourlyLateSurcharge(Reservation reservation, List<ReservationDetail> details) throws SQLException {
        BigDecimal total = BigDecimal.ZERO;
        for (WalkInHourlyLateCharge charge : walkInHourlyLateCharges(reservation, details)) {
            total = total.add(charge.totalAmount());
        }
        return total.setScale(0, RoundingMode.HALF_UP);
    }

    private void insertWalkInHourlyLateSurchargeLines(String invoiceId, Reservation reservation, List<ReservationDetail> details) throws SQLException {
        for (WalkInHourlyLateCharge charge : walkInHourlyLateCharges(reservation, details)) {
            invoiceDetailDAO.insertLine(
                    BookingIds.prefixed("LI"),
                    invoiceId,
                    charge.detail().getDetailId(),
                    "TimeSurcharge",
                    charge.detail().getDetailId(),
                    "Phụ thu trả trễ thuê giờ — phòng " + charge.detail().getRoomId(),
                    BigDecimal.valueOf(charge.extraHours()),
                    "Hour",
                    charge.hourlyRate(),
                    includedVat(charge.totalAmount(), LocalDate.now()),
                    charge.totalAmount(),
                    reservation.getExpectedCheckOut(),
                    charge.detail().getActualCheckOutTime(),
                    "Trễ " + charge.lateMinutes() + " phút; áp dụng công thức thuê giờ sau 15 phút an toàn.");
        }
    }

    private List<WalkInHourlyLateCharge> walkInHourlyLateCharges(Reservation reservation, List<ReservationDetail> details) throws SQLException {
        if (reservation == null || !"WalkIn".equalsIgnoreCase(reservation.getBookingType()) || reservation.getExpectedCheckOut() == null) {
            return List.of();
        }
        List<WalkInHourlyLateCharge> charges = new ArrayList<>();
        for (ReservationDetail detail : details) {
            if (detail == null || !Boolean.TRUE.equals(detail.getRentalType()) || detail.getActualCheckOutTime() == null) {
                continue;
            }
            long lateMinutes = Duration.between(reservation.getExpectedCheckOut(), detail.getActualCheckOutTime()).toMinutes();
            if (lateMinutes <= 15) {
                continue;
            }
            Optional<Room> room = roomDAO.findByRoomId(detail.getRoomId());
            if (room.isEmpty()) {
                continue;
            }
            BigDecimal hourlyRate = hourlyRateForRoomType(room.get().getRoomTypeId());
            if (hourlyRate.compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }
            long n = lateMinutes + 15;
            long extraHours = n / 60 + 1;
            BigDecimal total = hourlyRate.multiply(BigDecimal.valueOf(extraHours)).setScale(0, RoundingMode.HALF_UP);
            charges.add(new WalkInHourlyLateCharge(detail, lateMinutes, extraHours, hourlyRate, total));
        }
        return charges;
    }

    private static String formatMoneyPlain(BigDecimal value) {
        BigDecimal amount = value != null ? value : BigDecimal.ZERO;
        return String.format("%,.0fđ", amount.setScale(0, RoundingMode.HALF_UP));
    }

    private static String safe(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value.trim();
    }

    private record RoomChargeSegment(String referenceId,
                                     String roomId,
                                     String description,
                                     BigDecimal quantity,
                                     BigDecimal unitPrice,
                                     BigDecimal amount,
                                     LocalDateTime start,
                                     LocalDateTime end,
                                     String note) {
    }

    private record WalkInHourlyLateCharge(ReservationDetail detail,
                                          long lateMinutes,
                                          long extraHours,
                                          BigDecimal hourlyRate,
                                          BigDecimal totalAmount) {
    }

    private String generateReceiptId() {
        String token = UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase();
        return "DR" + token;
    }
}

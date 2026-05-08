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
import com.levitim.dao.impl.SurchargePolicyDAO;
import com.levitim.dao.impl.SurchargeRecordDAO;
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
import com.levitim.entities.GuestDetail;
import com.levitim.entities.Promotion;
import com.levitim.entities.Reservation;
import com.levitim.entities.ReservationDetail;
import com.levitim.entities.Room;
import com.levitim.entities.RoomAsset;
import com.levitim.entities.RoomChangeRecord;
import com.levitim.entities.ServiceUsage;
import com.levitim.entities.SurchargePolicy;
import com.levitim.services.ServiceException;
import com.levitim.services.interfaces.IBookingService;
import com.levitim.utils.BookingIds;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.SQLException;
import java.sql.Time;
import java.time.Duration;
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
        if (applyDepositRulePreBooked && subtotal.compareTo(BigDecimal.ZERO) > 0) {
            deposit = subtotal.divide(BigDecimal.valueOf(2), 0, RoundingMode.HALF_UP);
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
            depositReceiptDAO.insertDepositReceipt(
                    resolvedReceiptId,
                    staffId.trim(),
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
                throw new ServiceException("Chỉ áp dụng nhận phòng cho khách đặt trước (PreBooked).");
            }
            BigDecimal collected = depositReceiptDAO.sumDepositAmountForReservation(reservation.getReservationId());
            if (collected == null || collected.compareTo(BigDecimal.ZERO) <= 0) {
                throw new ServiceException("Phiếu đặt trước chưa thanh toán tiền cọc. Vui lòng hoàn tất phiếu thu cọc trước khi nhận phòng.");
            }
            if (!"Pending".equals(detail.getStatusRD())) {
                throw new ServiceException("Chỉ nhận phòng khi chi tiết đang ở trạng thái Chờ nhận phòng (Pending).");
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
                "Early check-in (snapshot)",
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
                throw new ServiceException("Chỉ kiểm tra phòng khi đang lưu trú (CheckedIn).");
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
                throw new ServiceException("Chỉ trả phòng sau bước kiểm tra phòng (CheckingOut).");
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
                throw new ServiceException("Chỉ hủy khi chi tiết còn ở trạng thái Chờ nhận phòng (Pending).");
            }
            if (!"PreBooked".equalsIgnoreCase(r.getBookingType())) {
                throw new ServiceException("Luồng hủy này chỉ cho đặt trước (PreBooked).");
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
            for (DepositReceiptSlice s : slices) {
                BigDecimal refundAmt = s.depositAmount()
                        .multiply(rule.refundPercent())
                        .divide(HUNDRED, 2, RoundingMode.HALF_UP);
                refundReceiptDAO.insert(
                        BookingIds.prefixed("RF"),
                        sid,
                        s.receiptId(),
                        refundAmt,
                        cancelTime,
                        s.bankTransfer(),
                        "Hoàn cọc khi hủy đặt trước (Pending): " + rule.policyLabel()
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
        throw new ServiceException("Cần nhân viên thực hiện để lập hóa đơn giữ 100% cọc NoShow.");
    }

    @Override
    public void markNoShowPreBookedDetail(String reservationDetailId, String staffId) {
        if (staffId == null || staffId.isBlank()) {
            throw new ServiceException("Cần nhân viên thực hiện để lập hóa đơn giữ 100% cọc NoShow.");
        }
        String detailId = requireDetailId(reservationDetailId);
        try {
            ReservationDetail d = loadDetailOrThrow(detailId);
            Reservation r = loadReservationOrThrow(d.getReservationId());
            if (!"PreBooked".equalsIgnoreCase(r.getBookingType())) {
                throw new ServiceException("Chỉ đánh dấu vắng mặt cho đặt trước.");
            }
            if (!"Pending".equals(d.getStatusRD())) {
                throw new ServiceException("Chỉ áp dụng khi chi tiết đang Pending.");
            }
            if (r.getExpectedCheckIn() != null) {
                LocalDateTime noShowEligibleAt = r.getExpectedCheckIn().toLocalDate().plusDays(1).atTime(12, 0);
                if (LocalDateTime.now().isBefore(noShowEligibleAt)) {
                    throw new ServiceException("Chỉ chuyển NoShow sau "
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
                throw new ServiceException("Chỉ đổi phòng khi Pending hoặc đang lưu trú.");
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
                throw new ServiceException("Phòng không trống, không thể tạo Walk-in.");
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
            throw new ServiceException("Lỗi tạo Walk-in: " + e.getMessage());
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
                if (!"Vacant".equals(room.getStatusRoom())) {
                    throw new ServiceException("Phòng " + roomId + " không trống.");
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
                BigDecimal amount = detail.getActualRentalPrice() != null ? detail.getActualRentalPrice() : BigDecimal.ZERO;
                totalRoom = totalRoom.add(amount);
                Room room = roomDAO.findByRoomId(detail.getRoomId()).orElse(null);
                String roomName = room != null && room.getRoomName() != null && !room.getRoomName().isBlank() ? room.getRoomName() : detail.getRoomId();
                String roomType = room != null ? roomTypeNames.getOrDefault(room.getRoomTypeId(), room.getRoomTypeId()) : "—";
                BigDecimal qty = checkoutRoomQuantity(res, detail);
                String unit = Boolean.TRUE.equals(detail.getRentalType()) ? "Giờ" : "Đêm";
                BigDecimal unitPrice = qty.compareTo(BigDecimal.ZERO) > 0 ? amount.divide(qty, 0, RoundingMode.HALF_UP) : amount;
                String duration = qty.stripTrailingZeros().toPlainString() + " " + unit.toLowerCase(Locale.ROOT);
                roomLines.add(new CheckoutInvoiceRoomLine(detail.getDetailId(), detail.getRoomId(), roomName, roomType, unitPrice, qty, unit, duration, amount));
                List<CheckoutInvoiceChargeLine> roomCharges = new ArrayList<>();
                roomCharges.add(new CheckoutInvoiceChargeLine("RoomCharge", detail.getDetailId(), "Tiền phòng " + roomName, qty, unit, unitPrice, amount, res.getExpectedCheckIn(), res.getExpectedCheckOut(), detail.getStatusRD()));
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
                        .map(dr -> new CheckoutInvoiceChargeLine("Deposit", dr.receiptId(), "Phiếu thu cọc " + dr.receiptId() + " (" + (dr.bankTransfer() ? "Chuyển khoản" : "Tiền mặt") + ")", BigDecimal.ONE, "Phiếu", dr.depositAmount(), dr.depositAmount(), null, null, "Khoản đã thu, được trừ khi thanh toán"))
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
                            surcharges.add(new CheckoutInvoiceChargeLine("TimeSurcharge", c.surchargeDetailId(), "Phụ thu thời gian " + c.category(), BigDecimal.ONE, "Lần", amountInfo.totalAmount(), amountInfo.totalAmount(), c.createdAt(), c.createdAt(), "Cơ sở " + amountInfo.baseAmount().setScale(0, RoundingMode.HALF_UP) + "đ, tỷ lệ " + amountInfo.percent() + "%"));
                        });
                hourlyLateCharges.stream()
                        .filter(c -> detail.getDetailId().equalsIgnoreCase(c.detail().getDetailId()))
                        .forEach(c -> surcharges.add(new CheckoutInvoiceChargeLine("TimeSurcharge", c.detail().getDetailId(), "Phụ thu trả trễ thuê giờ", BigDecimal.valueOf(c.extraHours()), "Giờ", c.hourlyRate(), c.totalAmount(), res.getExpectedCheckOut(), c.detail().getActualCheckOutTime(), "Trễ " + c.lateMinutes() + " phút")));
                List<CheckoutInvoiceChargeLine> adjustments = new ArrayList<>();
                roomChanges.stream()
                        .filter(rc -> detail.getDetailId().equalsIgnoreCase(rc.getReservationDetailId()))
                        .forEach(rc -> {
                            BigDecimal oldPrice = rc.getOldUnitPrice() != null ? rc.getOldUnitPrice() : BigDecimal.ZERO;
                            BigDecimal newPrice = rc.getNewUnitPrice() != null ? rc.getNewUnitPrice() : BigDecimal.ZERO;
                            BigDecimal delta = newPrice.subtract(oldPrice);
                            if (delta.compareTo(BigDecimal.ZERO) > 0) {
                                adjustments.add(new CheckoutInvoiceChargeLine("RoomChangeCharge", rc.getRecordId(), "Đổi phòng " + rc.getOldRoomId() + " → " + rc.getNewRoomId(), BigDecimal.ONE, "Lần", delta, delta, rc.getCreatedAt(), res.getExpectedCheckOut(), null));
                            }
                        });
                breakdowns.add(new CheckoutInvoiceRoomBreakdown(detail.getDetailId(), detail.getRoomId(), roomName, roomCharges, services, deposits, surcharges, adjustments));
            }
            BigDecimal totalService = serviceUsages.stream()
                    .map(u -> (u.getUnitPrice() != null ? u.getUnitPrice() : BigDecimal.ZERO).multiply(BigDecimal.valueOf(Math.max(1, u.getQuantity()))))
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal totalSurcharge = totalDamageCharges(damageCharges)
                    .add(totalTimeCharges(timeCharges))
                    .add(hourlyLateCharges.stream().map(WalkInHourlyLateCharge::totalAmount).reduce(BigDecimal.ZERO, BigDecimal::add));
            BigDecimal deposit = depositReceiptDAO.sumDepositAmountForReservation(rid);
            BigDecimal refunded = refundReceiptDAO.sumRefundedForReservation(rid);
            PromotionDiscount promotionDiscount = resolveAutomaticPromotionDiscount(totalRoom.add(totalService), issueTime);
            BigDecimal discount = promotionDiscount.amount();
            BigDecimal gross = totalRoom.add(totalService).add(totalSurcharge).subtract(discount).setScale(0, RoundingMode.HALF_UP);
            BigDecimal net = gross.subtract(deposit).subtract(refunded).setScale(0, RoundingMode.HALF_UP);
            if (net.compareTo(BigDecimal.ZERO) < 0) {
                net = BigDecimal.ZERO;
            }
            PendingDepositRowDto representative = depositReceiptDAO.findPendingDepositRows().stream()
                    .filter(r -> rid.equalsIgnoreCase(r.getReservationId()))
                    .findFirst()
                    .orElse(null);
            CheckoutInvoiceTotals totals = new CheckoutInvoiceTotals(totalRoom, totalService, totalSurcharge, discount, deposit, refunded, gross, net);
            return new CheckoutInvoiceDraft(
                    BookingIds.prefixed("INV"),
                    rid,
                    res.getBookingType(),
                    res.getStatusReservation(),
                    staffId.trim(),
                    staffId.trim(),
                    representative != null ? representative.getRepresentativeGuestName() : null,
                    representative != null ? representative.getRepresentativeGuestPhone() : null,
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
                throw new ServiceException("Chưa đủ điều kiện: tất cả chi tiết phải CheckedOut.");
            }
            String shiftId = shiftRecordDAO.findOpenRecordIdForStaff(staffId.trim())
                    .orElseThrow(() -> new ServiceException("Không có ca làm đang mở cho nhân viên. Mở ca trước khi lập hóa đơn."));
            Reservation res = loadReservationOrThrow(rid);
            if (res.getExpectedCheckIn() == null || res.getExpectedCheckOut() == null) {
                throw new ServiceException("Phiếu thiếu thời gian nhận/trả dự kiến — không lập hóa đơn.");
            }
            List<ReservationDetail> details = reservationDetailDAO.findByReservationId(rid);
            LocalDateTime payTime = LocalDateTime.now();
            BigDecimal totalRoom = BigDecimal.ZERO;
            for (ReservationDetail d : details) {
                if (!"Cancelled".equals(d.getStatusRD()) && d.getActualRentalPrice() != null) {
                    totalRoom = totalRoom.add(d.getActualRentalPrice());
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
            BigDecimal deposit = depositReceiptDAO.sumDepositAmountForReservation(rid);
            BigDecimal refunded = refundReceiptDAO.sumRefundedForReservation(rid);
            PromotionDiscount promotionDiscount = resolveAutomaticPromotionDiscount(totalRoom.add(totalService), payTime);
            BigDecimal discount = promotionDiscount.amount();
            BigDecimal net = totalRoom.add(totalService).add(totalSurcharge).subtract(deposit).subtract(refunded).subtract(discount).setScale(0, RoundingMode.HALF_UP);
            if (net.compareTo(BigDecimal.ZERO) < 0) {
                net = BigDecimal.ZERO;
            }
            String invId = BookingIds.prefixed("INV");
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
                    "Auto snapshot — đã trừ cọc, hoàn tiền và giảm giá.");
            for (ReservationDetail d : details) {
                if ("Cancelled".equals(d.getStatusRD()) || !STATUS_CHECKED_OUT.equals(d.getStatusRD())) {
                    continue;
                }
                long nights = Math.max(1, ChronoUnit.DAYS.between(
                        res.getExpectedCheckIn().toLocalDate(),
                        res.getExpectedCheckOut().toLocalDate()));
                BigDecimal lineTotal = d.getActualRentalPrice() != null ? d.getActualRentalPrice() : BigDecimal.ZERO;
                BigDecimal lineAmt = lineTotal.compareTo(BigDecimal.ZERO) > 0 ? lineTotal : new BigDecimal("0.01");
                BigDecimal unit = lineAmt.divide(BigDecimal.valueOf(nights), 2, RoundingMode.HALF_UP);
                if (unit.compareTo(BigDecimal.ZERO) <= 0) {
                    unit = new BigDecimal("0.01");
                }
                invoiceDetailDAO.insertLine(
                        BookingIds.prefixed("LI"),
                        invId,
                        d.getDetailId(),
                        "RoomCharge",
                        d.getDetailId(),
                        "Tiền phòng " + d.getRoomId(),
                        BigDecimal.valueOf(nights),
                        "Night",
                        unit,
                        BigDecimal.ZERO,
                        lineAmt,
                        res.getExpectedCheckIn(),
                        res.getExpectedCheckOut(),
                        null);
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
                        BigDecimal.ZERO,
                        lineTotal,
                        usage.getUsageTime(),
                        usage.getUsageTime(),
                        null);
            }
            insertDamageChargeLines(invId, damageCharges);
            insertTimeChargeLines(invId, timeCharges);
            insertWalkInHourlyLateSurchargeLines(invId, res, details);
            insertRoomChangeSnapshotLines(invId, roomChangeRecordDAO.findByReservationId(rid), res);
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
            String surchargeId = BookingIds.prefixed("SR");
            surchargeRecordDAO.insertSurchargeRecord(
                    surchargeId,
                    detId,
                    staffId.trim(),
                    remarks != null && !remarks.isBlank() ? remarks.trim() : "Phụ thu hư hại tài sản",
                    LocalDateTime.now());
            int inserted = 0;
            BigDecimal total = BigDecimal.ZERO;
            for (DamageSurchargeOrderLine line : lines) {
                if (line == null || line.assetId() == null || line.assetId().isBlank() || line.quantity() < 1) {
                    continue;
                }
                RoomAsset asset = roomAssetDAO.findById(line.assetId().trim())
                        .orElseThrow(() -> new ServiceException("Không tìm thấy tài sản: " + line.assetId()));
                if (asset.getRoomId() == null || !asset.getRoomId().equalsIgnoreCase(d.getRoomId())) {
                    throw new ServiceException("Tài sản «" + asset.getAssetName() + "» không thuộc phòng đang phụ thu.");
                }
                if (Boolean.FALSE.equals(asset.getIsActive())) {
                    throw new ServiceException("Tài sản «" + asset.getAssetName() + "» đã ngừng áp dụng.");
                }
                BigDecimal unit = asset.getCompensationPrice() != null ? asset.getCompensationPrice() : BigDecimal.ZERO;
                if (unit.compareTo(BigDecimal.ZERO) <= 0) {
                    throw new ServiceException("Tài sản «" + asset.getAssetName() + "» chưa có đơn giá đền bù hợp lệ.");
                }
                surchargeRecordDAO.insertDamageSurchargeDetail(
                        BookingIds.prefixed("DS"),
                        surchargeId,
                        asset.getAssetId(),
                        line.quantity(),
                        unit);
                total = total.add(unit.multiply(BigDecimal.valueOf(line.quantity())));
                inserted++;
            }
            if (inserted == 0) {
                throw new ServiceException("Không có dòng phụ thu hợp lệ.");
            }
        } catch (ServiceException e) {
            throw e;
        } catch (SQLException e) {
            throw new ServiceException("Không ghi được phụ thu tài sản: " + e.getMessage());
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
                throw new ServiceException("Chỉ ghi dịch vụ khi phòng đang lưu trú (CheckedIn).");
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
                throw new ServiceException("Gia hạn form này chỉ cho khách vãng lai (WalkIn).");
            }
            if (!STATUS_RD_AFTER_CHECK_IN.equals(d.getStatusRD()) && !"CheckedIn".equals(d.getStatusRD())) {
                throw new ServiceException("Chỉ gia hạn khi đang lưu trú.");
            }
            LocalDateTime oldOut = r.getExpectedCheckOut();
            if (oldOut == null || !newExpectedCheckOut.isAfter(oldOut)) {
                throw new ServiceException("Thời gian trả mới phải sau thời gian trả hiện tại của phiếu.");
            }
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
            return new CancellationRefundRule(HUNDRED, hoursBefore, "còn ≥ 70% thời gian trước check-in, hoàn 100%");
        }
        if (remainingPercent.compareTo(new BigDecimal("30")) >= 0) {
            return new CancellationRefundRule(new BigDecimal("50"), hoursBefore, "còn 30–70% thời gian trước check-in, mất 50% cọc");
        }
        return new CancellationRefundRule(BigDecimal.ZERO, hoursBefore, "còn < 30% thời gian trước check-in, mất 100% cọc");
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
            invoiceDAO.addCancellationRetentionTotals(invId, deposit, deposit, BigDecimal.ZERO, BigDecimal.ZERO);
        } else {
            String shiftId = shiftRecordDAO.findOpenRecordIdForStaff(staffId)
                    .orElseThrow(() -> new ServiceException(
                            "Không có ca làm đang mở — không lập được hóa đơn NoShow giữ 100% cọc."));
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
                    deposit,
                    BigDecimal.ZERO,
                    BigDecimal.ZERO,
                    false,
                    "Hóa đơn NoShow: giữ 100% tiền cọc đặt trước.");
        }
        invoiceDetailDAO.insertLine(
                BookingIds.prefixed("LI"),
                invId,
                detail.getDetailId(),
                "RoomCharge",
                detail.getDetailId(),
                "Giữ 100% cọc NoShow — phòng " + detail.getRoomId(),
                BigDecimal.ONE,
                "Night",
                deposit,
                BigDecimal.ZERO,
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
                    BigDecimal.ZERO,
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
                    "Phụ thu thời gian " + row.category(),
                    BigDecimal.ONE,
                    "Item",
                    amount.totalAmount(),
                    BigDecimal.ZERO,
                    amount.totalAmount(),
                    row.createdAt(),
                    row.createdAt(),
                    "Base " + amount.baseAmount().setScale(0, RoundingMode.HALF_UP) + "đ, tỷ lệ " + amount.percent() + "%");
        }
    }

    private PromotionDiscount resolveAutomaticPromotionDiscount(BigDecimal discountBase, LocalDateTime at) throws SQLException {
        BigDecimal base = discountBase != null ? discountBase : BigDecimal.ZERO;
        Promotion best = null;
        BigDecimal bestDiscount = BigDecimal.ZERO;
        for (Promotion promotion : promotionDAO.findAllOrdered()) {
            if (promotion.getValidFrom() != null && at.isBefore(promotion.getValidFrom())) {
                continue;
            }
            if (promotion.getValidTo() != null && at.isAfter(promotion.getValidTo())) {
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
                    BigDecimal.ZERO,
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
                    BigDecimal.ZERO,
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

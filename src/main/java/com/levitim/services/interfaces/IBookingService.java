package com.levitim.services.interfaces;

import com.levitim.dto.booking.BookingStayEstimate;
import com.levitim.dto.booking.DamageSurchargeOrderLine;
import com.levitim.dto.booking.DepositDraftLine;
import com.levitim.dto.booking.PendingDepositRowDto;
import com.levitim.dto.booking.ReservationGuestRoleAssignment;
import com.levitim.dto.booking.RoomTypeSummaryDto;
import com.levitim.dto.booking.ServiceOrderLine;
import com.levitim.dto.booking.ServiceUsageSummary;
import com.levitim.dto.invoice.CheckoutInvoiceDraft;
import com.levitim.dto.invoice.CheckoutPaymentRequest;
import com.levitim.entities.ExtraService;
import com.levitim.entities.Guest;
import com.levitim.entities.RoomAsset;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Booking workflow: Gantt, deposits, check-in/out, room change, walk-in, invoice.
 */
public interface IBookingService {

    List<PendingDepositRowDto> getPendingDepositRows();

    boolean isReservationReadyForPayment(String reservationId);

    List<String> getActiveRoomIdsOrdered();

    /** Display name from {@code Room.roomName}, or {@code roomId} if missing. */
    String resolveRoomDisplayName(String roomId);

    /** Active {@code Room.statusRoom} values keyed by {@code roomId}. */
    Map<String, String> getRoomStatusesForIds(List<String> roomIds);

    Optional<String> findRoomTypeId(String roomId);

    /** Dirty → Cleaning (bắt đầu dọn dẹp). */
    void startRoomCleaning(String roomId);

    /** Cleaning hoặc Maintenance → Vacant (phòng sẵn sàng). */
    void markRoomVacantReady(String roomId);

    List<RoomTypeSummaryDto> getRoomTypeSummaries();

    /**
     * Ước tính tiền phòng (đọc {@code Room} + giá loại từ {@code RoomRate}), không ghi DB.
     * <ul>
     *   <li>Đặt trước theo đêm: {@code useHourlyRentalUnits=false}, cọc 50% khi {@code applyDepositRulePreBooked} (theo {@code main.md} B).</li>
     *   <li>Vãng lai: {@code applyDepositRulePreBooked=false}; thuê giờ tối thiểu 2 giờ — truyền {@code minBillableUnits=2} (theo {@code main.md} J).</li>
     * </ul>
     */
    BookingStayEstimate estimateStayForRooms(List<String> roomIds,
                                               LocalDateTime checkIn,
                                               LocalDateTime checkOut,
                                               boolean useHourlyRentalUnits,
                                               boolean applyDepositRulePreBooked,
                                               int minBillableUnits);

    void collectDeposit(String staffId,
                        String reservationDetailId,
                        BigDecimal amount,
                        boolean bankTransfer,
                        String remarks);

    void collectDeposit(String receiptId,
                        String staffId,
                        String reservationDetailId,
                        BigDecimal amount,
                        boolean bankTransfer,
                        String remarks);

    void ensureCanCollectDeposit(String staffId);

    /**
     * Ghi (thay thế) các dòng cọc dự kiến theo từng {@code ReservationDetail} trước khi xác nhận thanh toán.
     */
    void replaceDepositReceiptDrafts(String reservationId, List<DepositDraftLine> lines);

    void clearDepositReceiptDrafts(String reservationId);

    /**
     * Hủy phiếu đặt trước vừa tạo nhưng chưa thu cọc; dùng khi user đóng bước thanh toán cọc.
     */
    void cancelUnpaidPreBookedReservation(String reservationId);

    List<PendingDepositRowDto> filterRowsByReservationId(List<PendingDepositRowDto> rows, String reservationId);

    void checkInPreBookedDetail(String reservationDetailId, String staffId);

    void checkInPreBookedDetailByIdentity(String reservationDetailId, String staffId, String identityCard);

    void startRoomInspection(String reservationDetailId);

    void startRoomInspection(String reservationDetailId, String staffId);

    void completeCheckout(String reservationDetailId);

    /**
     * Hủy một chi tiết đặt trước đang Pending: hoàn cọc theo tỷ lệ thời gian còn lại trước check-in,
     * khi toàn bộ chi tiết phiếu đều đã hủy, lập một hóa đơn tổng hợp phần giữ cọc
     * (theo {@code final.sql}, một {@code Invoice} / {@code reservationId}).
     */
    void cancelPendingDetail(String reservationDetailId, String staffId);

    void markNoShowPreBookedDetail(String reservationDetailId);

    void markNoShowPreBookedDetail(String reservationDetailId, String staffId);

    void changeRoomForDetail(String reservationDetailId, String newRoomId, String staffId, String remarks);

    void changeRoomForDetail(String reservationDetailId,
                             String newRoomId,
                             String staffId,
                             String remarks,
                             java.time.LocalDateTime effectiveFrom);

    /** @return new {@code reservationId} */
    String createWalkInReservation(String staffId, String roomId, LocalDateTime expectedCheckIn, LocalDateTime expectedCheckOut);

    /** @return new {@code reservationId} — {@code bookingType} PreBooked, phòng Reserved. */
    String createPreBookedReservation(String staffId, String roomId, LocalDateTime expectedCheckIn, LocalDateTime expectedCheckOut);

    /**
     * Một phiếu, nhiều phòng; mỗi phòng một {@code ReservationDetail}, phòng chuyển {@code Reserved}.
     * {@code bookingType}: {@code PreBooked} hoặc {@code WalkIn}.
     */
    String createReservationMultiRoom(String staffId,
                                       String bookingType,
                                       List<String> roomIds,
                                       LocalDateTime expectedCheckIn,
                                       LocalDateTime expectedCheckOut,
                                       String remarks,
                                       Integer adultCount);

    /**
     * Tạo phiếu nhiều phòng với mã đã được hiển thị sẵn trên form; chỉ persist khi user xác nhận.
     */
    String createReservationMultiRoom(String reservationId,
                                       String staffId,
                                       String bookingType,
                                       List<String> roomIds,
                                       LocalDateTime expectedCheckIn,
                                       LocalDateTime expectedCheckOut,
                                       String remarks,
                                       Integer adultCount);

    String createReservationMultiRoom(String reservationId,
                                       String staffId,
                                       String bookingType,
                                       List<String> roomIds,
                                       LocalDateTime expectedCheckIn,
                                       LocalDateTime expectedCheckOut,
                                       String remarks,
                                       Integer adultCount,
                                       boolean useHourlyRentalUnits);

    /**
     * Ghi {@code GuestDetail} theo {@code final.sql}: mỗi khách một dòng, gắn {@code reservationId}
     * (và {@code detailId} dòng chi tiết đầu tiên nếu có). Đặt trước: đúng một LEADER, còn lại MEMBER;
     * Walk-in: {@code guestRole} để NULL.
     */
    void attachGuestsToReservation(String reservationId, String bookingType, List<ReservationGuestRoleAssignment> guests);

    void addGuestToStayingDetail(String reservationId, String reservationDetailId, String guestId, String bookingType);

    void ensureGuestsAvailableForCheckIn(List<String> guestIds, String reservationDetailId);

    boolean guestBelongsToReservation(String reservationId, String guestId);

    void attachGuestToReservationIfAbsent(String reservationId, String guestId, String bookingType);

    void ensureGuestsAvailableForNewStay(List<String> guestIds);

    List<Guest> listGuestsForDetail(String reservationDetailId);

    List<Guest> listGuestsForReservation(String reservationId);

    Optional<String> findRepresentativeEmailForReservation(String reservationId);

    CheckoutInvoiceDraft buildCheckoutInvoiceDraft(String reservationId, String staffId);

    String confirmCheckoutInvoicePayment(CheckoutPaymentRequest request);

    void issueInvoiceAndPay(String reservationId, String staffId, boolean bankTransfer);

    /** Dịch vụ đang kinh doanh, đơn giá &gt; 0 (ExtraService). */
    List<ExtraService> listActiveExtraServices();

    List<RoomAsset> listCompensatableRoomAssets();

    List<RoomAsset> listCompensatableRoomAssets(String roomId);

    void recordDamageSurcharge(String reservationDetailId, String staffId, List<DamageSurchargeOrderLine> lines, String remarks);

    int damageQuantityAlreadyCharged(String reservationDetailId, String assetId);

    /**
     * Ghi {@code ServiceUsage} cho một {@code ReservationDetail} đang lưu trú ({@code CheckedIn}).
     */
    void recordExtraServicesForStayingDetail(String reservationDetailId, List<ServiceOrderLine> lines);

    List<ServiceUsageSummary> listServiceUsagesForDetail(String reservationDetailId);

    /**
     * Gia hạn Walk-in: ghi {@code StayExtension}, cập nhật {@code Reservation.expectedCheckOut} và giá/loại thuê chi tiết.
     */
    void extendWalkInStay(String reservationDetailId, String staffId, LocalDateTime newExpectedCheckOut, String remarks);
}

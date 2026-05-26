package com.levitim.dao.impl;

import com.levitim.config.DatabaseConnection;
import com.levitim.dto.stats.AssociationTransaction;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class AssociationMiningDAO {

    public List<AssociationTransaction> findCompletedReservationTransactions(LocalDate from, LocalDate to) throws SQLException {
        Map<String, Set<String>> baskets = new LinkedHashMap<>();
        try (Connection conn = DatabaseConnection.getConnection()) {
            loadReservationFacts(conn, from, to, baskets);
            if (baskets.isEmpty()) {
                return List.of();
            }
            loadRoomFacts(conn, from, to, baskets);
            loadGuestFacts(conn, from, to, baskets);
            loadServiceFacts(conn, from, to, baskets);
            loadSurchargeFacts(conn, from, to, baskets);
        }
        return baskets.entrySet().stream()
                .filter(e -> e.getValue().size() >= 2)
                .map(e -> new AssociationTransaction(e.getKey(), e.getValue()))
                .toList();
    }

    private void loadReservationFacts(Connection conn, LocalDate from, LocalDate to, Map<String, Set<String>> baskets) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("""
                SELECT r.reservationId, r.bookingType, r.statusReservation, r.expectedCheckIn, r.expectedCheckOut,
                       r.adultCount, i.paymentMethod, i.promoCode, i.totalRoomCharge, i.totalServiceCharge,
                       i.totalSurcharge, i.totalDiscount, i.totalDepositCollected, i.totalRefunded, i.netPayableAmount,
                       COUNT(DISTINCT rd.detailId) AS roomCount,
                       SUM(CASE WHEN rd.rentalType = 1 THEN 1 ELSE 0 END) AS hourlyRooms,
                       SUM(CASE WHEN rd.statusRD = 'NoShow' THEN 1 ELSE 0 END) AS noShowRooms,
                       SUM(CASE WHEN rd.statusRD = 'Cancelled' THEN 1 ELSE 0 END) AS cancelledRooms
                FROM Invoice i
                INNER JOIN Reservation r ON r.reservationId = i.reservationId
                LEFT JOIN ReservationDetail rd ON rd.reservationId = r.reservationId
                WHERE CAST(COALESCE(i.paymentDate, i.issueDate) AS DATE) BETWEEN ? AND ?
                GROUP BY r.reservationId, r.bookingType, r.statusReservation, r.expectedCheckIn, r.expectedCheckOut,
                         r.adultCount, i.paymentMethod, i.promoCode, i.totalRoomCharge, i.totalServiceCharge,
                         i.totalSurcharge, i.totalDiscount, i.totalDepositCollected, i.totalRefunded, i.netPayableAmount
                """)) {
            ps.setDate(1, Date.valueOf(from));
            ps.setDate(2, Date.valueOf(to));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String reservationId = rs.getString("reservationId");
                    Set<String> items = basket(baskets, reservationId);
                    add(items, "Kiểu đặt: " + bookingTypeVi(rs.getString("bookingType")));
                    add(items, "Trạng thái phiếu: " + statusVi(rs.getString("statusReservation")));
                    add(items, rs.getBoolean("paymentMethod") ? "Thanh toán: Chuyển khoản" : "Thanh toán: Tiền mặt");
                    if (notBlank(rs.getString("promoCode")) || positive(rs.getBigDecimal("totalDiscount"))) {
                        add(items, "Có giảm giá/khuyến mãi");
                    }
                    if (positive(rs.getBigDecimal("totalDepositCollected"))) {
                        add(items, "Có cọc");
                    }
                    if (positive(rs.getBigDecimal("totalRefunded"))) {
                        add(items, "Có hoàn tiền");
                    }
                    if (positive(rs.getBigDecimal("totalSurcharge"))) {
                        add(items, "Có phụ thu");
                    }
                    if (positive(rs.getBigDecimal("totalServiceCharge"))) {
                        add(items, "Có dịch vụ");
                    }
                    int roomCount = rs.getInt("roomCount");
                    add(items, roomCount > 1 ? "Số phòng: Nhiều phòng" : "Số phòng: 1 phòng");
                    if (rs.getInt("hourlyRooms") > 0) {
                        add(items, "Hình thức thuê: Theo giờ");
                    } else {
                        add(items, "Hình thức thuê: Qua đêm");
                    }
                    if (rs.getInt("noShowRooms") > 0) {
                        add(items, "Kết quả: Có vắng mặt");
                    }
                    if (rs.getInt("cancelledRooms") > 0) {
                        add(items, "Kết quả: Có hủy phòng");
                    }
                    int adults = Math.max(1, rs.getInt("adultCount"));
                    add(items, adults >= 4 || roomCount > 1 ? "Khách: Nhóm/đoàn" : adults == 1 ? "Khách: Đi một mình" : "Khách: Cặp đôi/nhóm nhỏ");
                    long nights = 1;
                    if (rs.getTimestamp("expectedCheckIn") != null && rs.getTimestamp("expectedCheckOut") != null) {
                        nights = Math.max(1, ChronoUnit.DAYS.between(
                                rs.getTimestamp("expectedCheckIn").toLocalDateTime().toLocalDate(),
                                rs.getTimestamp("expectedCheckOut").toLocalDateTime().toLocalDate()));
                    }
                    add(items, stayBucket(nights));
                    add(items, revenueBucket(rs.getBigDecimal("netPayableAmount")));
                    BigDecimal service = safe(rs.getBigDecimal("totalServiceCharge"));
                    BigDecimal net = safe(rs.getBigDecimal("netPayableAmount"));
                    if (net.compareTo(BigDecimal.ZERO) > 0
                            && service.multiply(BigDecimal.valueOf(100)).divide(net, 0, java.math.RoundingMode.HALF_UP).compareTo(BigDecimal.valueOf(25)) >= 0) {
                        add(items, "Dịch vụ chiếm tỷ trọng cao");
                    }
                }
            }
        }
    }

    private void loadRoomFacts(Connection conn, LocalDate from, LocalDate to, Map<String, Set<String>> baskets) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("""
                SELECT DISTINCT r.reservationId, rt.typeName, rt.maxOccupancy
                FROM Invoice i
                INNER JOIN Reservation r ON r.reservationId = i.reservationId
                INNER JOIN ReservationDetail rd ON rd.reservationId = r.reservationId
                INNER JOIN Room room ON room.roomId = rd.roomId
                INNER JOIN RoomType rt ON rt.roomTypeId = room.roomTypeId
                WHERE CAST(COALESCE(i.paymentDate, i.issueDate) AS DATE) BETWEEN ? AND ?
                """)) {
            ps.setDate(1, Date.valueOf(from));
            ps.setDate(2, Date.valueOf(to));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Set<String> items = basket(baskets, rs.getString("reservationId"));
                    add(items, "Loại phòng: " + clean(rs.getString("typeName")));
                }
            }
        }
    }

    private void loadGuestFacts(Connection conn, LocalDate from, LocalDate to, Map<String, Set<String>> baskets) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("""
                SELECT r.reservationId,
                       COUNT(DISTINCT gd.guestId) AS guestCount,
                       SUM(CASE WHEN g.nationality IS NULL OR g.nationality = '' OR g.nationality IN ('Vietnam', N'Việt Nam', N'Viet Nam') THEN 1 ELSE 0 END) AS vnGuests,
                       COUNT(DISTINCT g.nationality) AS nationalityCount
                FROM Invoice i
                INNER JOIN Reservation r ON r.reservationId = i.reservationId
                LEFT JOIN GuestDetail gd ON gd.reservationId = r.reservationId
                LEFT JOIN Guest g ON g.guestId = gd.guestId
                WHERE CAST(COALESCE(i.paymentDate, i.issueDate) AS DATE) BETWEEN ? AND ?
                GROUP BY r.reservationId
                """)) {
            ps.setDate(1, Date.valueOf(from));
            ps.setDate(2, Date.valueOf(to));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Set<String> items = basket(baskets, rs.getString("reservationId"));
                    int count = rs.getInt("guestCount");
                    if (count > 0) {
                        add(items, count >= 4 ? "Số khách thực tế: Nhóm/đoàn" : count == 1 ? "Số khách thực tế: 1 khách" : "Số khách thực tế: 2-3 khách");
                        add(items, rs.getInt("vnGuests") >= count ? "Quốc tịch: Việt Nam" : "Quốc tịch: Có khách nước ngoài");
                        if (rs.getInt("nationalityCount") > 1) {
                            add(items, "Quốc tịch: Nhiều quốc tịch");
                        }
                    }
                }
            }
        }
    }

    private void loadServiceFacts(Connection conn, LocalDate from, LocalDate to, Map<String, Set<String>> baskets) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("""
                SELECT DISTINCT r.reservationId, es.serviceName
                FROM Invoice i
                INNER JOIN Reservation r ON r.reservationId = i.reservationId
                INNER JOIN ReservationDetail rd ON rd.reservationId = r.reservationId
                INNER JOIN ServiceUsage su ON su.reservationDetailId = rd.detailId
                INNER JOIN ExtraService es ON es.serviceId = su.serviceId
                WHERE CAST(COALESCE(i.paymentDate, i.issueDate) AS DATE) BETWEEN ? AND ?
                """)) {
            ps.setDate(1, Date.valueOf(from));
            ps.setDate(2, Date.valueOf(to));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String service = clean(rs.getString("serviceName"));
                    Set<String> items = basket(baskets, rs.getString("reservationId"));
                    add(items, "Dịch vụ: " + service);
                    String group = serviceGroup(service);
                    if (notBlank(group)) {
                        add(items, group);
                    }
                }
            }
        }
    }

    private void loadSurchargeFacts(Connection conn, LocalDate from, LocalDate to, Map<String, Set<String>> baskets) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("""
                SELECT DISTINCT r.reservationId, tsd.surchargeCategory, ra.assetName
                FROM Invoice i
                INNER JOIN Reservation r ON r.reservationId = i.reservationId
                INNER JOIN ReservationDetail rd ON rd.reservationId = r.reservationId
                INNER JOIN SurchargeRecord sr ON sr.reservationDetailId = rd.detailId
                LEFT JOIN TimeSurchargeDetail tsd ON tsd.surchargeId = sr.surchargeId
                LEFT JOIN DamageSurchargeDetail dsd ON dsd.surchargeId = sr.surchargeId
                LEFT JOIN RoomAsset ra ON ra.assetId = dsd.assetId
                WHERE CAST(COALESCE(i.paymentDate, i.issueDate) AS DATE) BETWEEN ? AND ?
                """)) {
            ps.setDate(1, Date.valueOf(from));
            ps.setDate(2, Date.valueOf(to));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Set<String> items = basket(baskets, rs.getString("reservationId"));
                    String category = rs.getString("surchargeCategory");
                    if (notBlank(category)) {
                        add(items, "Phụ thu: " + surchargeVi(category));
                    }
                    String asset = rs.getString("assetName");
                    if (notBlank(asset)) {
                        add(items, "Phụ thu: Hư hại tài sản");
                        add(items, "Tài sản hư hại: " + clean(asset));
                    }
                }
            }
        }
    }

    private Set<String> basket(Map<String, Set<String>> baskets, String reservationId) {
        return baskets.computeIfAbsent(reservationId, k -> new LinkedHashSet<>());
    }

    private void add(Set<String> items, String item) {
        if (notBlank(item)) {
            items.add(item.trim());
        }
    }

    private String bookingTypeVi(String value) {
        return "WalkIn".equalsIgnoreCase(value) ? "Vãng lai" : "Đặt trước";
    }

    private String statusVi(String value) {
        return switch (value == null ? "" : value) {
            case "CheckedOut" -> "Đã trả phòng";
            case "CheckedIn" -> "Đang lưu trú";
            case "Cancelled" -> "Đã hủy";
            case "NoShow" -> "Vắng mặt";
            default -> "Đang xử lý";
        };
    }

    private String stayBucket(long nights) {
        if (nights <= 1) {
            return "Thời lượng: 1 đêm";
        }
        if (nights <= 3) {
            return "Thời lượng: 2-3 đêm";
        }
        return "Thời lượng: Trên 3 đêm";
    }

    private String revenueBucket(BigDecimal amount) {
        BigDecimal value = safe(amount);
        if (value.compareTo(BigDecimal.valueOf(1_000_000)) < 0) {
            return "Doanh thu: Thấp";
        }
        if (value.compareTo(BigDecimal.valueOf(3_000_000)) <= 0) {
            return "Doanh thu: Trung bình";
        }
        return "Doanh thu: Cao";
    }

    private String serviceGroup(String serviceName) {
        String s = normalize(serviceName);
        if (s.contains("buffet") || s.contains("an") || s.contains("uong") || s.contains("breakfast") || s.contains("food")) {
            return "Nhóm dịch vụ: F&B";
        }
        if (s.contains("giat") || s.contains("laundry") || s.contains("ui")) {
            return "Nhóm dịch vụ: Giặt ủi";
        }
        if (s.contains("spa") || s.contains("massage")) {
            return "Nhóm dịch vụ: Spa";
        }
        return null;
    }

    private String surchargeVi(String category) {
        return switch (category) {
            case "EarlyCheckIn" -> "Nhận phòng sớm";
            case "LateCheckOutByNight" -> "Trả phòng trễ theo đêm";
            case "LateCheckOutByHour" -> "Trả phòng trễ theo giờ";
            default -> clean(category);
        };
    }

    private static boolean notBlank(String value) {
        return value != null && !value.isBlank();
    }

    private static boolean positive(BigDecimal value) {
        return value != null && value.compareTo(BigDecimal.ZERO) > 0;
    }

    private static BigDecimal safe(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private static String clean(String value) {
        return value == null || value.isBlank() ? "Không xác định" : value.trim();
    }

    private static String normalize(String value) {
        if (value == null) {
            return "";
        }
        String s = java.text.Normalizer.normalize(value.toLowerCase(), java.text.Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
        return s.replace('đ', 'd');
    }
}

package com.levitim.services.impl;

import com.levitim.dao.impl.RoomDAO;
import com.levitim.dao.impl.RoomRateDAO;
import com.levitim.dao.impl.RoomTypeDAO;
import com.levitim.dao.interfaces.IRoomDAO;
import com.levitim.dao.interfaces.IRoomRateDAO;
import com.levitim.dao.interfaces.IRoomTypeDAO;
import com.levitim.entities.Room;
import com.levitim.entities.RoomRate;
import com.levitim.services.ServiceException;
import com.levitim.utils.BookingIds;
import com.levitim.services.interfaces.IRoomService;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public class RoomService implements IRoomService {

    private final IRoomDAO roomDAO;
    private final IRoomTypeDAO roomTypeDAO;
    private final IRoomRateDAO roomRateDAO;

    public RoomService() {
        this(new RoomDAO(), new RoomTypeDAO(), new RoomRateDAO());
    }

    public RoomService(IRoomDAO roomDAO, IRoomTypeDAO roomTypeDAO) {
        this(roomDAO, roomTypeDAO, new RoomRateDAO());
    }

    public RoomService(IRoomDAO roomDAO, IRoomTypeDAO roomTypeDAO, IRoomRateDAO roomRateDAO) {
        this.roomDAO = roomDAO;
        this.roomTypeDAO = roomTypeDAO;
        this.roomRateDAO = roomRateDAO;
    }

    @Override
    public List<Room> listActiveRooms() throws ServiceException {
        try {
            return roomDAO.findRoomsOrdered(true);
        } catch (SQLException e) {
            throw new ServiceException("Không tải được danh sách phòng: " + e.getMessage());
        }
    }

    @Override
    public List<Room> listAllRoomsOrdered() throws ServiceException {
        try {
            return roomDAO.findRoomsOrdered(false);
        } catch (SQLException e) {
            throw new ServiceException("Không tải được danh sách phòng: " + e.getMessage());
        }
    }

    @Override
    public List<IRoomTypeDAO.RoomTypeRow> listRoomTypes() throws ServiceException {
        try {
            return roomTypeDAO.findAllActive();
        } catch (SQLException e) {
            throw new ServiceException("Không tải được loại phòng: " + e.getMessage());
        }
    }

    @Override
    public List<IRoomTypeDAO.RoomTypeRow> listAllRoomTypes() throws ServiceException {
        try {
            return roomTypeDAO.findAllOrdered();
        } catch (SQLException e) {
            throw new ServiceException("Không tải được loại phòng: " + e.getMessage());
        }
    }

    @Override
    public List<Room> filterRooms(List<Room> source, String keyword, String statusRoomOrNull, String roomTypeIdOrNull) {
        if (source == null) {
            return List.of();
        }
        String q = keyword != null ? keyword.trim().toLowerCase() : "";
        return source.stream()
                .filter(r -> statusRoomOrNull == null || statusRoomOrNull.isBlank()
                        || statusRoomOrNull.equalsIgnoreCase(r.getStatusRoom()))
                .filter(r -> roomTypeIdOrNull == null || roomTypeIdOrNull.isBlank()
                        || roomTypeIdOrNull.equals(r.getRoomTypeId()))
                .filter(r -> q.isEmpty()
                        || (r.getRoomId() != null && r.getRoomId().toLowerCase().contains(q))
                        || (r.getRoomName() != null && r.getRoomName().toLowerCase().contains(q))
                        || (r.getRoomTypeId() != null && r.getRoomTypeId().toLowerCase().contains(q)))
                .collect(Collectors.toCollection(ArrayList::new));
    }

    @Override
    public void saveRoom(Room room, boolean isNew) throws ServiceException {
        if (room == null) {
            throw new ServiceException("Thiếu thông tin phòng.");
        }
        String normalizedRoomName = normalizeRoomName(room.getRoomName());
        room.setRoomName(normalizedRoomName);
        if (room.getRoomTypeId() == null || room.getRoomTypeId().isBlank()) {
            throw new ServiceException("Chọn loại phòng.");
        }
        String st = room.getStatusRoom() != null && !room.getStatusRoom().isBlank() ? room.getStatusRoom().trim() : "Vacant";
        boolean active = room.getIsActive() == null || Boolean.TRUE.equals(room.getIsActive());

        if (active) {
            try {
                boolean typeActive = roomTypeDAO.findAllActive().stream()
                        .anyMatch(t -> t.roomTypeId().equals(room.getRoomTypeId()));
                if (!typeActive) {
                    throw new ServiceException("Loại phòng '" + room.getRoomTypeId() + "' đang ngừng kinh doanh. Không thể kích hoạt phòng.");
                }
            } catch (SQLException e) {
                throw new ServiceException("Lỗi kiểm tra trạng thái loại phòng: " + e.getMessage());
            }
        }

        try {
            String roomId = room.getRoomId() != null ? room.getRoomId().trim() : "";
            for (Room existing : roomDAO.findRoomsOrdered(false)) {
                if (existing.getRoomName() != null
                        && existing.getRoomName().trim().equalsIgnoreCase(normalizedRoomName)
                        && (roomId.isBlank() || !roomId.equalsIgnoreCase(existing.getRoomId()))) {
                    throw new ServiceException("Tên phòng đã tồn tại.");
                }
            }
            if (isNew) {
                if (room.getRoomId() == null || room.getRoomId().isBlank()) {
                    room.setRoomId(BookingIds.prefixed("RM", 10));
                }
                if (roomDAO.findByRoomId(room.getRoomId().trim()).isPresent()) {
                    throw new ServiceException("Mã phòng đã tồn tại.");
                }
                roomDAO.insertRoom(room.getRoomId(), room.getRoomName(), room.getRoomTypeId(), st, active);
            } else {
                int n = roomDAO.updateRoom(room.getRoomId(), room.getRoomName(), room.getRoomTypeId(), st, active);
                if (n == 0) {
                    throw new ServiceException("Không cập nhật được phòng (có thể sai mã).");
                }
            }
        } catch (SQLException e) {
            throw new ServiceException("Lỗi lưu phòng: " + e.getMessage());
        }
    }

    private static String normalizeRoomName(String raw) {
        String value = raw == null ? "" : raw.trim();
        String number = value;
        if (value.regionMatches(true, 0, "Phòng", 0, "Phòng".length())) {
            number = value.substring("Phòng".length()).trim();
        }
        if (!number.matches("\\d{1,4}")) {
            throw new ServiceException("Số phòng chỉ được nhập 1-4 chữ số.");
        }
        int numeric = Integer.parseInt(number);
        if (numeric <= 0) {
            throw new ServiceException("Số phòng phải lớn hơn 0.");
        }
        String displayNumber = number.length() <= 3 ? String.format("%03d", numeric) : String.valueOf(numeric);
        return "Phòng " + displayNumber;
    }

    @Override
    public void setRoomActive(String roomId, boolean active) throws ServiceException {
        if (roomId == null || roomId.isBlank()) {
            throw new ServiceException("Thiếu mã phòng.");
        }
        try {
            int n = roomDAO.updateRoomActive(roomId.trim(), active);
            if (n == 0) {
                throw new ServiceException("Không cập nhật được trạng thái kinh doanh phòng.");
            }
        } catch (SQLException e) {
            throw new ServiceException("Lỗi cập nhật phòng: " + e.getMessage());
        }
    }

    @Override
    public void updateRoomStatus(String roomId, String statusRoom) throws ServiceException {
        if (roomId == null || roomId.isBlank() || statusRoom == null || statusRoom.isBlank()) {
            throw new ServiceException("Thiếu mã phòng hoặc trạng thái.");
        }
        try {
            int n = roomDAO.updateStatusRoom(roomId.trim(), statusRoom.trim());
            if (n == 0) {
                throw new ServiceException("Không cập nhật được trạng thái phòng.");
            }
        } catch (SQLException e) {
            throw new ServiceException("Lỗi cập nhật trạng thái: " + e.getMessage());
        }
    }

    @Override
    public void saveRoomType(String roomTypeId, String typeName, int maxOccupancy, boolean isActive) throws ServiceException {
        String normalizedRoomTypeId = roomTypeId == null ? "" : roomTypeId.trim();
        if (typeName == null || typeName.isBlank()) {
            throw new ServiceException("Thiếu tên loại phòng.");
        }
        if (maxOccupancy < 1) {
            throw new ServiceException("Sức chứa tối đa phải >= 1.");
        }
        try {
            if (!isActive) {
                List<Room> rooms = roomDAO.findRoomsOrdered(false);
                for (Room room : rooms) {
                    if (normalizedRoomTypeId.equals(room.getRoomTypeId()) && Boolean.TRUE.equals(room.getIsActive())) {
                        String st = room.getStatusRoom();
                        if ("Reserved".equalsIgnoreCase(st) || "Occupied".equalsIgnoreCase(st)) {
                            throw new ServiceException("Còn phòng thuộc loại này đang Giữ chỗ hoặc Đang ở. Không thể ngừng kinh doanh loại phòng.");
                        }
                    }
                }
            }

            if (normalizedRoomTypeId.isBlank()) {
                normalizedRoomTypeId = BookingIds.prefixed("RT");
            }
            int n = roomTypeDAO.updateRoomType(normalizedRoomTypeId, typeName.trim(), maxOccupancy, isActive);
            if (n == 0) {
                int inserted = roomTypeDAO.insertRoomType(normalizedRoomTypeId, typeName.trim(), maxOccupancy, isActive);
                if (inserted == 0) {
                    throw new ServiceException("Không lưu được loại phòng mới.");
                }
            }

            if (!isActive) {
                roomDAO.updateRoomsActiveByType(normalizedRoomTypeId, false);
            }
        } catch (SQLException e) {
            throw new ServiceException("Lỗi lưu loại phòng: " + e.getMessage());
        }
    }

    @Override
    public List<RoomRate> listRoomRates() throws ServiceException {
        try {
            return roomRateDAO.findAllOrdered();
        } catch (SQLException e) {
            throw new ServiceException("Không tải được bảng giá phòng: " + e.getMessage());
        }
    }

    @Override
    public void saveRoomRate(RoomRate rate, boolean isNew) throws ServiceException {
        if (rate == null) {
            throw new ServiceException("Thiếu bảng giá phòng.");
        }
        if (rate.getRoomTypeId() == null || rate.getRoomTypeId().isBlank()) {
            throw new ServiceException("Chọn loại phòng.");
        }
        if (rate.getRentalType() == null) {
            throw new ServiceException("Chọn hình thức thuê.");
        }
        if (rate.getBasePrice() == null || rate.getBasePrice().compareTo(BigDecimal.ZERO) <= 0) {
            throw new ServiceException("Đơn giá phải lớn hơn 0.");
        }
        if (rate.getValidFrom() == null) {
            throw new ServiceException("Chọn ngày hiệu lực từ.");
        }
        if (rate.getValidTo() != null && !rate.getValidTo().isAfter(rate.getValidFrom())) {
            throw new ServiceException("Ngày hiệu lực đến phải sau ngày hiệu lực từ.");
        }
        try {
            ensureNoOverlappingRoomRate(rate, isNew);
            if (isNew) {
                if (rate.getRateId() == null || rate.getRateId().isBlank()) {
                    rate.setRateId(BookingIds.prefixed("RR"));
                }
                roomRateDAO.insert(rate);
            } else if (roomRateDAO.update(rate) == 0) {
                throw new ServiceException("Không cập nhật được bảng giá phòng.");
            }
        } catch (SQLException e) {
            throw new ServiceException("Lỗi lưu bảng giá phòng: " + e.getMessage());
        }
    }

    private void ensureNoOverlappingRoomRate(RoomRate rate, boolean isNew) throws SQLException {
        for (RoomRate existing : roomRateDAO.findAllOrdered()) {
            if (sameText(existing.getRateId(), rate.getRateId())) {
                continue;
            }
            if (!sameText(existing.getRoomTypeId(), rate.getRoomTypeId())) {
                continue;
            }
            if (!Boolean.valueOf(Boolean.TRUE.equals(existing.getRentalType()))
                    .equals(Boolean.valueOf(Boolean.TRUE.equals(rate.getRentalType())))) {
                continue;
            }
            if (dateRangesOverlap(existing.getValidFrom(), existing.getValidTo(), rate.getValidFrom(), rate.getValidTo())) {
                if (existing.getValidTo() == null
                        && existing.getValidFrom() != null
                        && rate.getValidFrom().isAfter(existing.getValidFrom())) {
                    RoomRate closed = new RoomRate();
                    closed.setRateId(existing.getRateId());
                    closed.setRoomTypeId(existing.getRoomTypeId());
                    closed.setRentalType(existing.getRentalType());
                    closed.setBasePrice(existing.getBasePrice());
                    closed.setValidFrom(existing.getValidFrom());
                    closed.setValidTo(rate.getValidFrom().minusSeconds(1));
                    roomRateDAO.update(closed);
                    continue;
                }
                throw new ServiceException("Đã có bảng giá hiệu lực trùng khoảng thời gian cho cùng loại phòng và hình thức thuê.");
            }
        }
    }

    private static boolean dateRangesOverlap(LocalDateTime aFrom, LocalDateTime aTo,
                                             LocalDateTime bFrom, LocalDateTime bTo) {
        LocalDateTime aEnd = aTo == null ? LocalDateTime.MAX : aTo;
        LocalDateTime bEnd = bTo == null ? LocalDateTime.MAX : bTo;
        return !aEnd.isBefore(bFrom) && !bEnd.isBefore(aFrom);
    }

    private static boolean sameText(String a, String b) {
        return a != null && b != null && a.trim().equalsIgnoreCase(b.trim());
    }
}

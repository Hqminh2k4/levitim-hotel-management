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
        if (room == null || room.getRoomId() == null || room.getRoomId().isBlank()) {
            throw new ServiceException("Thiếu mã phòng.");
        }
        if (room.getRoomTypeId() == null || room.getRoomTypeId().isBlank()) {
            throw new ServiceException("Chọn loại phòng.");
        }
        String st = room.getStatusRoom() != null && !room.getStatusRoom().isBlank() ? room.getStatusRoom().trim() : "Vacant";
        boolean active = room.getIsActive() == null || Boolean.TRUE.equals(room.getIsActive());
        try {
            if (isNew) {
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
        if (roomTypeId == null || roomTypeId.isBlank()) {
            throw new ServiceException("Thiếu mã loại phòng.");
        }
        if (typeName == null || typeName.isBlank()) {
            throw new ServiceException("Thiếu tên loại phòng.");
        }
        if (maxOccupancy < 1) {
            throw new ServiceException("Sức chứa tối đa phải >= 1.");
        }
        try {
            int n = roomTypeDAO.updateRoomType(roomTypeId.trim(), typeName.trim(), maxOccupancy, isActive);
            if (n == 0) {
                throw new ServiceException("Không cập nhật được loại phòng.");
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
        if (rate.getBasePrice() == null || rate.getBasePrice().compareTo(BigDecimal.ZERO) < 0) {
            throw new ServiceException("Đơn giá không hợp lệ.");
        }
        if (rate.getValidFrom() == null) {
            throw new ServiceException("Chọn ngày hiệu lực từ.");
        }
        try {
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
}

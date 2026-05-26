package com.levitim.services.interfaces;

import com.levitim.dao.interfaces.IRoomTypeDAO;
import com.levitim.entities.Room;
import com.levitim.entities.RoomRate;
import com.levitim.services.ServiceException;

import java.util.List;

public interface IRoomService {

    List<Room> listActiveRooms() throws ServiceException;

    /** Tất cả phòng (kể cả ngưng KD) — màn quản lý. */
    List<Room> listAllRoomsOrdered() throws ServiceException;

    List<IRoomTypeDAO.RoomTypeRow> listRoomTypes() throws ServiceException;

    List<IRoomTypeDAO.RoomTypeRow> listAllRoomTypes() throws ServiceException;

    /** Lọc client-side theo từ khóa (mã/tên/loại), trạng thái, loại phòng; null/blank = bỏ lọc đó. */
    List<Room> filterRooms(List<Room> source, String keyword, String statusRoomOrNull, String roomTypeIdOrNull);

    void saveRoom(Room room, boolean isNew) throws ServiceException;

    void setRoomActive(String roomId, boolean active) throws ServiceException;

    void updateRoomStatus(String roomId, String statusRoom) throws ServiceException;

    void startRoomCleaning(String roomId) throws ServiceException;

    void markRoomReady(String roomId) throws ServiceException;

    void saveRoomType(String roomTypeId, String typeName, int maxOccupancy, boolean isActive) throws ServiceException;

    List<RoomRate> listRoomRates() throws ServiceException;

    void saveRoomRate(RoomRate rate, boolean isNew) throws ServiceException;
}

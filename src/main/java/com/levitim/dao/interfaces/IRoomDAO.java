package com.levitim.dao.interfaces;

import com.levitim.entities.Room;

import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Persistence for {@code Room} (final.sql).
 */
public interface IRoomDAO {

    record RoomCountRow(String roomTypeId, int totalRooms, int vacantCount) {
    }

    List<String> findActiveRoomIds() throws SQLException;

    Map<String, RoomCountRow> countByRoomType() throws SQLException;

    Optional<Room> findByRoomId(String roomId) throws SQLException;

    int updateStatusRoom(String roomId, String statusRoom) throws SQLException;

    /** roomId → statusRoom for the given ids (missing ids omitted). */
    Map<String, String> findStatusRoomByRoomIds(List<String> roomIds) throws SQLException;

    /**
     * {@code onlyActive=true}: chỉ {@code isActive=1} (dùng cho đặt phòng).
     * {@code onlyActive=false}: tất cả phòng (màn quản lý).
     */
    List<Room> findRoomsOrdered(boolean onlyActive) throws SQLException;

    /** @deprecated dùng {@link #findRoomsOrdered(boolean)}; giữ để tương thích gọi cũ. */
    default List<Room> findAllActiveRoomsOrdered() throws SQLException {
        return findRoomsOrdered(true);
    }

    int insertRoom(String roomId, String roomName, String roomTypeId, String statusRoom, boolean isActive) throws SQLException;

    int updateRoom(String roomId, String roomName, String roomTypeId, String statusRoom, boolean isActive) throws SQLException;

    int updateRoomActive(String roomId, boolean isActive) throws SQLException;

    int updateRoomsActiveByType(String roomTypeId, boolean isActive) throws SQLException;
}

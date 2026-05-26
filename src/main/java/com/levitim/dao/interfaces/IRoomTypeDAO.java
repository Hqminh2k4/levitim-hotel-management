package com.levitim.dao.interfaces;

import java.sql.SQLException;
import java.util.List;

/**
 * Persistence for {@code RoomType} (final.sql).
 */
public interface IRoomTypeDAO {

    record RoomTypeRow(String roomTypeId, String typeName, int maxOccupancy, Boolean isActive) {
    }

    List<RoomTypeRow> findAllActive() throws SQLException;

    List<RoomTypeRow> findAllOrdered() throws SQLException;

    int updateRoomType(String roomTypeId, String typeName, int maxOccupancy, boolean isActive) throws SQLException;

    int insertRoomType(String roomTypeId, String typeName, int maxOccupancy, boolean isActive) throws SQLException;
}

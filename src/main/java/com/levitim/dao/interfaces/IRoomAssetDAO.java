package com.levitim.dao.interfaces;

import com.levitim.entities.RoomAsset;

import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public interface IRoomAssetDAO {

    List<RoomAsset> findCompensatableActive() throws SQLException;

    List<RoomAsset> findCompensatableActiveByRoomId(String roomId) throws SQLException;

    List<RoomAsset> findRoomDetailsByAssetId(String assetId) throws SQLException;

    Optional<RoomAsset> findById(String assetId) throws SQLException;

    List<RoomAsset> findAllOrdered() throws SQLException;

    void insert(RoomAsset a) throws SQLException;

    int update(RoomAsset a) throws SQLException;

    void replaceRoomDetails(String assetId, Map<String, Integer> roomAmounts) throws SQLException;

    int deleteById(String assetId) throws SQLException;
}

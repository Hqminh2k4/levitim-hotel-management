package com.levitim.dao.interfaces;

import com.levitim.entities.RoomAsset;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public interface IRoomAssetDAO {

    List<RoomAsset> findCompensatableActive() throws SQLException;

    List<RoomAsset> findCompensatableActiveByRoomId(String roomId) throws SQLException;

    Optional<RoomAsset> findById(String assetId) throws SQLException;

    List<RoomAsset> findAllOrdered() throws SQLException;

    void insert(RoomAsset a) throws SQLException;

    int update(RoomAsset a) throws SQLException;

    int deleteById(String assetId) throws SQLException;
}

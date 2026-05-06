package com.levitim.dao.interfaces;

import com.levitim.entities.Guest;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/**
 * Bảng {@code Guest} (final.sql).
 */
public interface IGuestDAO {

    List<Guest> findTopOrderByName(int limit) throws SQLException;

    /**
     * Tìm theo họ tên / CCCD hoặc hộ chiếu / SĐT (LIKE, không phân biệt hoa thường theo collation DB).
     */
    List<Guest> searchByKeyword(String keywordContains, int limit) throws SQLException;

    Optional<Guest> findByGuestId(String guestId) throws SQLException;

    /**
     * Khớp CCCD/hộ chiếu (trim, không phân biệt khoảng trắng đầu cuối).
     */
    Optional<Guest> findByIdentityCard(String identityCard) throws SQLException;

    long countAll() throws SQLException;

    void insertGuest(Guest guest) throws SQLException;

    int updateGuest(Guest guest) throws SQLException;

    int deleteGuest(String guestId) throws SQLException;
}

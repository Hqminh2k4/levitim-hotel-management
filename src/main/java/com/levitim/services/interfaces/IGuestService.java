package com.levitim.services.interfaces;

import com.levitim.dto.customer.GuestExcelImportOutcome;
import com.levitim.entities.Guest;
import com.levitim.services.ServiceException;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

public interface IGuestService {

    List<Guest> searchGuests(String keywordOrNull, int limit) throws ServiceException;

    Optional<Guest> findById(String guestId) throws ServiceException;

    boolean reservationExists(String reservationId) throws ServiceException;

    void saveGuest(Guest guest, boolean isNew) throws ServiceException;

    /**
     * Đọc file mẫu có hàng «Mã phiếu đặt phòng»: upsert {@link Guest} theo CCCD, thêm {@code GuestDetail} nếu chưa có.
     */
    GuestExcelImportOutcome importGuestsFromReservationExcel(Path xlsxPath) throws ServiceException;

    void deleteGuest(String guestId) throws ServiceException;

    long countGuests() throws ServiceException;
}

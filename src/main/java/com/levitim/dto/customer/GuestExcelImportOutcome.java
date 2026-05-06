package com.levitim.dto.customer;

/** Kết quả nhập Excel khách kèm gắn phiếu đặt phòng. */
public record GuestExcelImportOutcome(
        int dataRowsInFile,
        int rowsInvalid,
        int rowsFailed,
        int guestsInserted,
        int guestsUpdated,
        int guestDetailsAdded,
        String reservationId
) {
}

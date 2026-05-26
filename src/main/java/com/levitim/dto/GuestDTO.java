package com.levitim.dto;

public final class GuestDTO {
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

    /**
     * Một thư trong hộp IMAP có đính kèm .xlsx (hiển thị trong bảng chọn thư).
     *
     * @param messageNumber số thứ tự thư trong thư mục IMAP (dùng khi tải lại để trích file).
     */
    public record GuestReplyMailRow(
            int messageNumber,
            String subject,
            String fromDisplay,
            String receivedAtDisplay,
            String xlsxAttachmentSummary
    ) {
    }
}

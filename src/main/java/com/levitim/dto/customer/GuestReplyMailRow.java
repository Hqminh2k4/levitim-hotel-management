package com.levitim.dto.customer;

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

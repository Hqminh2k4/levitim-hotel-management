package com.levitim.services.impl;

import com.levitim.dao.impl.GuestDAO;
import com.levitim.dao.impl.GuestDetailDAO;
import com.levitim.dao.impl.ReservationDAO;
import com.levitim.dao.interfaces.IGuestDAO;
import com.levitim.dao.interfaces.IGuestDetailDAO;
import com.levitim.dao.interfaces.IReservationDAO;
import com.levitim.dto.customer.GuestExcelImportOutcome;
import com.levitim.entities.Guest;
import com.levitim.entities.GuestDetail;
import com.levitim.services.ServiceException;
import com.levitim.services.interfaces.IGuestService;
import com.levitim.utils.BookingIds;
import com.levitim.utils.GuestExcelTemplateUtil;
import com.levitim.utils.GuestExcelTemplateUtil.ExcelGuestRow;
import com.levitim.utils.GuestExcelTemplateUtil.GuestImportBundle;
import com.levitim.utils.JdbcFriendlyMessages;

import java.nio.file.Path;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public class GuestService implements IGuestService {

    private final IGuestDAO guestDAO;
    private final IGuestDetailDAO guestDetailDAO;
    private final IReservationDAO reservationDAO;

    public GuestService() {
        this(new GuestDAO(), new GuestDetailDAO(), new ReservationDAO());
    }

    public GuestService(IGuestDAO guestDAO) {
        this(guestDAO, new GuestDetailDAO(), new ReservationDAO());
    }

    public GuestService(IGuestDAO guestDAO, IGuestDetailDAO guestDetailDAO, IReservationDAO reservationDAO) {
        this.guestDAO = guestDAO;
        this.guestDetailDAO = guestDetailDAO;
        this.reservationDAO = reservationDAO;
    }

    @Override
    public List<Guest> searchGuests(String keywordOrNull, int limit) throws ServiceException {
        try {
            if (keywordOrNull == null || keywordOrNull.isBlank()) {
                return guestDAO.findTopOrderByName(limit);
            }
            return guestDAO.searchByKeyword(keywordOrNull.trim(), limit);
        } catch (SQLException e) {
            throw new ServiceException("Không tải được danh sách khách. Vui lòng thử lại.");
        }
    }

    @Override
    public Optional<Guest> findById(String guestId) throws ServiceException {
        try {
            return guestDAO.findByGuestId(guestId);
        } catch (SQLException e) {
            throw new ServiceException("Không tải được thông tin khách. Vui lòng thử lại.");
        }
    }

    @Override
    public boolean reservationExists(String reservationId) throws ServiceException {
        if (reservationId == null || reservationId.isBlank()) {
            return false;
        }
        try {
            return reservationDAO.findById(reservationId.trim()).isPresent();
        } catch (SQLException e) {
            throw new ServiceException("Không kiểm tra được phiếu đặt phòng.");
        }
    }

    @Override
    public void saveGuest(Guest guest, boolean isNew) throws ServiceException {
        if (guest == null) {
            throw new ServiceException("Thiếu dữ liệu khách.");
        }
        if (guest.getFullName() == null || guest.getFullName().isBlank()) {
            throw new ServiceException("Nhập họ tên.");
        }
        String idCard = guest.getIdentityCard() != null ? guest.getIdentityCard().trim() : "";
        if (idCard.isBlank()) {
            throw new ServiceException("Nhập số CCCD hoặc số hộ chiếu (tối đa 15 ký tự).");
        }
        if (idCard.length() > 15) {
            throw new ServiceException("Số CCCD hoặc hộ chiếu tối đa 15 ký tự.");
        }
        if (!idCard.matches("[\\dA-Za-z]+")) {
            throw new ServiceException("Số CCCD/hộ chiếu chỉ gồm chữ và số (không dấu cách).");
        }
        guest.setIdentityCard(idCard);
        String phone = guest.getPhone() != null ? guest.getPhone().replaceAll("\\s+", "").trim() : "";
        if (phone.isBlank()) {
            throw new ServiceException("Nhập SĐT.");
        }
        if (phone.length() > 15) {
            throw new ServiceException("Số điện thoại tối đa 15 ký tự.");
        }
        if (!phone.matches("[+]?\\d{8,15}")) {
            throw new ServiceException("Số điện thoại không hợp lệ (chỉ chữ số, có thể có + ở đầu).");
        }
        guest.setPhone(phone);
        String email = guest.getEmail() != null ? guest.getEmail().trim() : "";
        if (!email.isBlank()) {
            if (email.length() > 100) {
                throw new ServiceException("Email tối đa 100 ký tự.");
            }
            if (!email.matches("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")) {
                throw new ServiceException("Email không hợp lệ.");
            }
            guest.setEmail(email);
        } else {
            guest.setEmail(null);
        }
        try {
            if (isNew) {
                String id = BookingIds.prefixed("GT");
                String gid = id.length() > 20 ? id.substring(0, 20) : id;
                guest.setGuestId(gid);
                guestDAO.insertGuest(guest);
            } else {
                if (guest.getGuestId() == null || guest.getGuestId().isBlank()) {
                    throw new ServiceException("Thiếu mã khách.");
                }
                int n = guestDAO.updateGuest(guest);
                if (n == 0) {
                    throw new ServiceException("Không cập nhật được (kiểm tra mã khách).");
                }
            }
        } catch (SQLException e) {
            throw new ServiceException(JdbcFriendlyMessages.forGuestSave(e));
        }
    }

    @Override
    public GuestExcelImportOutcome importGuestsFromReservationExcel(Path xlsxPath) throws ServiceException {
        if (xlsxPath == null) {
            throw new ServiceException("Chưa chọn file Excel.");
        }
        final GuestImportBundle bundle;
        try {
            bundle = GuestExcelTemplateUtil.readGuestImportBundle(xlsxPath);
        } catch (IllegalArgumentException e) {
            throw new ServiceException(e.getMessage());
        } catch (Exception e) {
            throw new ServiceException("Không đọc được file Excel. Hãy dùng mẫu từ phần mềm.");
        }
        String rid = bundle.reservationIdOrNull();
        if (rid == null || rid.isBlank()) {
            throw new ServiceException(
                    "File không có mã phiếu đặt phòng ở hàng «"
                            + GuestExcelTemplateUtil.META_RESERVATION_LABEL
                            + "». Hãy tạo file bằng nút «Gửi Excel mẫu» hoặc nhập đúng mẫu."
            );
        }
        rid = rid.trim();
        try {
            if (reservationDAO.findById(rid).isEmpty()) {
                throw new ServiceException("Mã phiếu «" + rid + "» không tồn tại trong hệ thống.");
            }
        } catch (SQLException e) {
            throw new ServiceException("Không kiểm tra được phiếu đặt phòng.");
        }

        List<ExcelGuestRow> rows = bundle.rows();
        int rowsInvalid = 0;
        int rowsFailed = 0;
        int guestsInserted = 0;
        int guestsUpdated = 0;
        int guestDetailsAdded = 0;
        int dataRows = 0;

        for (ExcelGuestRow row : rows) {
            dataRows++;
            if (row.problem() != null) {
                rowsInvalid++;
                continue;
            }
            Guest fromExcel = row.guest();
            try {
                Optional<Guest> existing = guestDAO.findByIdentityCard(fromExcel.getIdentityCard());
                String guestId;
                if (existing.isPresent()) {
                    Guest merged = mergeGuestForUpsert(existing.get(), fromExcel);
                    guestDAO.updateGuest(merged);
                    guestId = merged.getGuestId();
                    guestsUpdated++;
                } else {
                    saveGuest(fromExcel, true);
                    guestId = fromExcel.getGuestId();
                    guestsInserted++;
                }
                if (!guestDetailDAO.existsGuestDetailForReservationAndGuest(rid, guestId)) {
                    GuestDetail gd = new GuestDetail();
                    String gdid = BookingIds.prefixed("GD");
                    if (gdid.length() > 20) {
                        gdid = gdid.substring(0, 20);
                    }
                    gd.setGuestDetailId(gdid);
                    gd.setReservationId(rid);
                    gd.setDetailId(null);
                    gd.setGuestId(guestId);
                    gd.setGuestRole(null);
                    guestDetailDAO.insertGuestDetail(gd);
                    guestDetailsAdded++;
                }
            } catch (SQLException e) {
                rowsFailed++;
            } catch (ServiceException e) {
                rowsFailed++;
            }
        }
        return new GuestExcelImportOutcome(
                dataRows,
                rowsInvalid,
                rowsFailed,
                guestsInserted,
                guestsUpdated,
                guestDetailsAdded,
                rid
        );
    }

    private static Guest mergeGuestForUpsert(Guest existing, Guest fromExcel) {
        existing.setFullName(fromExcel.getFullName());
        existing.setIdentityCard(fromExcel.getIdentityCard());
        existing.setPhone(fromExcel.getPhone());
        existing.setEmail(fromExcel.getEmail());
        existing.setGuestAddress(fromExcel.getGuestAddress());
        existing.setGender(fromExcel.getGender());
        existing.setDateOfBirth(fromExcel.getDateOfBirth());
        if (fromExcel.getNationality() != null && !fromExcel.getNationality().isBlank()) {
            existing.setNationality(fromExcel.getNationality().trim());
        }
        return existing;
    }

    @Override
    public void deleteGuest(String guestId) throws ServiceException {
        if (guestId == null || guestId.isBlank()) {
            throw new ServiceException("Thiếu mã khách.");
        }
        try {
            int n = guestDAO.deleteGuest(guestId.trim());
            if (n == 0) {
                throw new ServiceException("Không xóa được (mã không tồn tại hoặc đang được tham chiếu).");
            }
        } catch (SQLException e) {
            throw new ServiceException("Không xóa được khách. Vui lòng thử lại hoặc liên hệ hỗ trợ.");
        }
    }

    @Override
    public long countGuests() throws ServiceException {
        try {
            return guestDAO.countAll();
        } catch (SQLException e) {
            throw new ServiceException("Không đếm được khách. Vui lòng thử lại.");
        }
    }
}

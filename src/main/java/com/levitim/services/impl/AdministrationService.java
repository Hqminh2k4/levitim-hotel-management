package com.levitim.services.impl;

import com.levitim.dao.interfaces.ICashFloatConfigDAO;
import com.levitim.dao.interfaces.IExtraServiceDAO;
import com.levitim.dao.interfaces.IPromotionDAO;
import com.levitim.dao.interfaces.IRoomAssetDAO;
import com.levitim.dao.interfaces.IRoomTypeDAO;
import com.levitim.dao.interfaces.IShiftDAO;
import com.levitim.dao.interfaces.IShiftRecordDAO;
import com.levitim.dao.interfaces.IStaffDAO;
import com.levitim.dao.interfaces.ISurchargePolicyDAO;
import com.levitim.dao.interfaces.IUserAccountDAO;
import com.levitim.dao.impl.CashFloatConfigDAO;
import com.levitim.dao.impl.ExtraServiceDAO;
import com.levitim.dao.impl.PromotionDAO;
import com.levitim.dao.impl.RoomAssetDAO;
import com.levitim.dao.impl.RoomTypeDAO;
import com.levitim.dao.impl.ShiftDAO;
import com.levitim.dao.impl.ShiftRecordDAO;
import com.levitim.dao.impl.StaffDAO;
import com.levitim.dao.impl.SurchargePolicyDAO;
import com.levitim.dao.impl.UserAccountDAO;
import com.levitim.dto.admin.UserAccountTableRow;
import com.levitim.entities.CashFloatConfig;
import com.levitim.entities.ExtraService;
import com.levitim.entities.Promotion;
import com.levitim.entities.RoomAsset;
import com.levitim.entities.Shift;
import com.levitim.entities.ShiftRecord;
import com.levitim.entities.Staff;
import com.levitim.entities.SurchargePolicy;
import com.levitim.entities.UserAccount;
import com.levitim.services.ServiceException;
import com.levitim.utils.BookingIds;
import com.levitim.utils.PasswordUtils;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;

/**
 * CRUD quản trị: Staff, UserAccount, ExtraService, Promotion, Shift, SurchargePolicy, RoomAsset — bám {@code final.sql}.
 */
public class AdministrationService {

    private final IStaffDAO staffDAO;
    private final IUserAccountDAO userAccountDAO;
    private final IPromotionDAO promotionDAO;
    private final IExtraServiceDAO extraServiceDAO;
    private final IShiftDAO shiftDAO;
    private final IShiftRecordDAO shiftRecordDAO;
    private final ICashFloatConfigDAO cashFloatConfigDAO;
    private final ISurchargePolicyDAO surchargePolicyDAO;
    private final IRoomAssetDAO roomAssetDAO;
    private final IRoomTypeDAO roomTypeDAO;

    public AdministrationService() {
        this(new StaffDAO(), new UserAccountDAO(), new PromotionDAO(), new ExtraServiceDAO(), new ShiftDAO(),
                new ShiftRecordDAO(), new CashFloatConfigDAO(), new SurchargePolicyDAO(), new RoomAssetDAO(), new RoomTypeDAO());
    }

    public AdministrationService(IStaffDAO staffDAO,
                                 IUserAccountDAO userAccountDAO,
                                 IPromotionDAO promotionDAO,
                                 IExtraServiceDAO extraServiceDAO,
                                 IShiftDAO shiftDAO,
                                 IShiftRecordDAO shiftRecordDAO,
                                 ICashFloatConfigDAO cashFloatConfigDAO,
                                 ISurchargePolicyDAO surchargePolicyDAO,
                                 IRoomAssetDAO roomAssetDAO,
                                 IRoomTypeDAO roomTypeDAO) {
        this.staffDAO = staffDAO;
        this.userAccountDAO = userAccountDAO;
        this.promotionDAO = promotionDAO;
        this.extraServiceDAO = extraServiceDAO;
        this.shiftDAO = shiftDAO;
        this.shiftRecordDAO = shiftRecordDAO;
        this.cashFloatConfigDAO = cashFloatConfigDAO;
        this.surchargePolicyDAO = surchargePolicyDAO;
        this.roomAssetDAO = roomAssetDAO;
        this.roomTypeDAO = roomTypeDAO;
    }

    public List<Staff> listStaff() {
        try {
            return staffDAO.findAllOrdered();
        } catch (SQLException e) {
            throw new ServiceException("Không tải được nhân viên: " + e.getMessage(), e);
        }
    }

    public Staff findStaffById(String staffId) {
        if (staffId == null || staffId.isBlank()) {
            return null;
        }
        try {
            return staffDAO.findById(staffId.trim());
        } catch (SQLException e) {
            throw new ServiceException("Không tải được nhân viên: " + e.getMessage(), e);
        }
    }

    public void saveStaff(Staff s, boolean isNew) {
        validateStaff(s);
        try {
            if (isNew) {
                if (s.getStaffId() == null || s.getStaffId().isBlank()) {
                    s.setStaffId(BookingIds.prefixed("ST"));
                }
                staffDAO.insert(s);
            } else {
                if (staffDAO.update(s) == 0) {
                    throw new ServiceException("Không cập nhật được nhân viên (mã không tồn tại?).");
                }
            }
        } catch (SQLException e) {
            throw new ServiceException("Lỗi lưu nhân viên: " + e.getMessage(), e);
        }
    }

    public void deleteStaff(String staffId) {
        if (staffId == null || staffId.isBlank()) {
            throw new ServiceException("Thiếu mã nhân viên.");
        }
        try {
            if (userAccountDAO.countByStaffId(staffId) > 0) {
                throw new ServiceException("Không xóa được: nhân viên còn tài khoản đăng nhập. Xóa tài khoản trước.");
            }
            if (staffDAO.deleteById(staffId) == 0) {
                throw new ServiceException("Không xóa được nhân viên.");
            }
        } catch (SQLException e) {
            throw new ServiceException("Lỗi xóa nhân viên: " + e.getMessage(), e);
        }
    }

    private static void validateStaff(Staff s) {
        if (s.getIdentityCard() == null || s.getIdentityCard().isBlank()) {
            throw new ServiceException("Thiếu CCCD.");
        }
        if (s.getFullName() == null || s.getFullName().isBlank()) {
            throw new ServiceException("Thiếu họ tên.");
        }
        if (s.getDateOfBirth() == null || s.getHireDate() == null) {
            throw new ServiceException("Thiếu ngày sinh hoặc ngày vào làm.");
        }
        if (s.getPhone() == null || s.getPhone().isBlank() || s.getEmail() == null || s.getEmail().isBlank()) {
            throw new ServiceException("Thiếu SĐT hoặc email.");
        }
        if (s.getStaffPosition() == null || s.getStaffPosition().isBlank()) {
            throw new ServiceException("Thiếu chức vụ.");
        }
    }

    public List<UserAccountTableRow> listAccounts() {
        try {
            return userAccountDAO.listAllWithStaff();
        } catch (SQLException e) {
            throw new ServiceException("Không tải được tài khoản: " + e.getMessage(), e);
        }
    }

    public List<String> listAccountStaffIds() {
        try {
            return userAccountDAO.listAllWithStaff().stream()
                    .map(UserAccountTableRow::staffId)
                    .toList();
        } catch (SQLException e) {
            throw new ServiceException("Không tải được tài khoản: " + e.getMessage(), e);
        }
    }

    public List<IRoomTypeDAO.RoomTypeRow> listRoomTypesOrdered() {
        try {
            return roomTypeDAO.findAllOrdered();
        } catch (SQLException e) {
            throw new ServiceException("Không tải loại phòng: " + e.getMessage(), e);
        }
    }

    public void createAccount(String staffId, String username, String plainPassword, String roleName) {
        if (staffId == null || staffId.isBlank()) {
            throw new ServiceException("Chọn nhân viên.");
        }
        if (username == null || username.isBlank()) {
            throw new ServiceException("Thiếu tên đăng nhập.");
        }
        if (plainPassword == null || plainPassword.length() < 6) {
            throw new ServiceException("Mật khẩu ban đầu cần ít nhất 6 ký tự.");
        }
        if (roleName == null || (!"USER".equalsIgnoreCase(roleName) && !"ADMIN".equalsIgnoreCase(roleName))) {
            throw new ServiceException("Vai trò chỉ được USER hoặc ADMIN.");
        }
        try {
            if (userAccountDAO.countByStaffId(staffId) > 0) {
                throw new ServiceException("Nhân viên này đã có tài khoản.");
            }
            if (userAccountDAO.existsUsername(username)) {
                throw new ServiceException("Tên đăng nhập đã tồn tại.");
            }
            UserAccount ua = new UserAccount();
            ua.setAccountId(BookingIds.prefixed("UA"));
            ua.setStaffId(staffId.trim());
            ua.setRoleName(roleName.trim().toUpperCase());
            ua.setUsername(username.trim());
            ua.setPasswordHash(PasswordUtils.hashPassword(plainPassword));
            ua.setIsActive(true);
            userAccountDAO.insertAccount(ua);
        } catch (SQLException e) {
            throw new ServiceException("Không tạo được tài khoản: " + e.getMessage(), e);
        }
    }

    public void updateAccountMeta(String accountId, String roleName, boolean active) {
        if (accountId == null || accountId.isBlank()) {
            throw new ServiceException("Thiếu mã tài khoản.");
        }
        if (roleName == null || (!"USER".equalsIgnoreCase(roleName) && !"ADMIN".equalsIgnoreCase(roleName))) {
            throw new ServiceException("Vai trò chỉ được USER hoặc ADMIN.");
        }
        try {
            if (userAccountDAO.updateAccountMeta(accountId, roleName.trim().toUpperCase(), active) == 0) {
                throw new ServiceException("Không cập nhật được tài khoản.");
            }
        } catch (SQLException e) {
            throw new ServiceException("Lỗi cập nhật tài khoản: " + e.getMessage(), e);
        }
    }

    public void deleteAccount(String accountId) {
        if (accountId == null || accountId.isBlank()) {
            throw new ServiceException("Thiếu mã tài khoản.");
        }
        try {
            if (userAccountDAO.deleteByAccountId(accountId) == 0) {
                throw new ServiceException("Không xóa được tài khoản.");
            }
        } catch (SQLException e) {
            throw new ServiceException("Lỗi xóa tài khoản: " + e.getMessage(), e);
        }
    }

    public List<ExtraService> listExtraServices() {
        try {
            return extraServiceDAO.findAllOrdered();
        } catch (SQLException e) {
            throw new ServiceException("Không tải dịch vụ: " + e.getMessage(), e);
        }
    }

    public void saveExtraService(ExtraService e, boolean isNew) {
        validateExtra(e);
        try {
            if (isNew) {
                if (e.getServiceId() == null || e.getServiceId().isBlank()) {
                    e.setServiceId(BookingIds.prefixed("SV"));
                }
                extraServiceDAO.insert(e);
            } else {
                if (extraServiceDAO.update(e) == 0) {
                    throw new ServiceException("Không cập nhật được dịch vụ.");
                }
            }
        } catch (SQLException ex) {
            throw new ServiceException("Lỗi lưu dịch vụ: " + ex.getMessage(), ex);
        }
    }

    public void deleteExtraService(String id) {
        try {
            if (extraServiceDAO.deleteById(id) == 0) {
                throw new ServiceException("Không xóa được dịch vụ (có thể đang được dùng).");
            }
        } catch (SQLException e) {
            throw new ServiceException("Lỗi xóa dịch vụ: " + e.getMessage(), e);
        }
    }

    private static void validateExtra(ExtraService e) {
        if (e.getServiceName() == null || e.getServiceName().isBlank()) {
            throw new ServiceException("Thiếu tên dịch vụ.");
        }
        if (e.getPrice() == null || e.getPrice().compareTo(java.math.BigDecimal.ZERO) < 0) {
            throw new ServiceException("Đơn giá không hợp lệ.");
        }
    }

    public List<Promotion> listPromotions() {
        try {
            return promotionDAO.findAllOrdered();
        } catch (SQLException e) {
            throw new ServiceException("Không tải khuyến mãi: " + e.getMessage(), e);
        }
    }

    public void savePromotion(Promotion p, boolean isNew) {
        validatePromotion(p);
        try {
            if (isNew) {
                if (p.getPromoCode() == null || p.getPromoCode().isBlank()) {
                    p.setPromoCode(BookingIds.prefixed("KM"));
                }
                promotionDAO.insert(p);
            } else {
                if (promotionDAO.update(p) == 0) {
                    throw new ServiceException("Không cập nhật được khuyến mãi.");
                }
            }
        } catch (SQLException e) {
            throw new ServiceException("Lỗi lưu khuyến mãi: " + e.getMessage(), e);
        }
    }

    public void deletePromotion(String code) {
        try {
            if (promotionDAO.deleteByCode(code) == 0) {
                throw new ServiceException("Không xóa được mã khuyến mãi.");
            }
        } catch (SQLException e) {
            throw new ServiceException("Lỗi xóa khuyến mãi: " + e.getMessage(), e);
        }
    }

    private static void validatePromotion(Promotion p) {
        if (p.getPromoName() == null || p.getPromoName().isBlank()) {
            throw new ServiceException("Thiếu tên chương trình.");
        }
        if (p.getValidFrom() == null || p.getValidTo() == null || !p.getValidTo().isAfter(p.getValidFrom())) {
            throw new ServiceException("Khoảng thời gian khuyến mãi không hợp lệ.");
        }
        if (p.getDiscountPercentage() == null
                || p.getDiscountPercentage().doubleValue() <= 0
                || p.getDiscountPercentage().doubleValue() >= 100) {
            throw new ServiceException("% giảm phải trong (0, 100).");
        }
        if (p.getMinPrice() == null || p.getMinPrice().signum() <= 0) {
            throw new ServiceException("Giá tối thiểu áp dụng phải > 0.");
        }
    }

    public List<Shift> listShifts() {
        try {
            return shiftDAO.findAllOrdered();
        } catch (SQLException e) {
            throw new ServiceException("Không tải ca làm: " + e.getMessage(), e);
        }
    }

    public void saveShift(Shift s, boolean isNew) {
        if (s.getStartTime() == null || s.getEndTime() == null) {
            throw new ServiceException("Thiếu giờ bắt đầu/kết thúc ca.");
        }
        try {
            if (isNew) {
                if (s.getShiftId() == null || s.getShiftId().isBlank()) {
                    s.setShiftId(BookingIds.prefixed("SH"));
                }
                shiftDAO.insert(s);
            } else {
                if (shiftDAO.update(s) == 0) {
                    throw new ServiceException("Không cập nhật được ca.");
                }
            }
        } catch (SQLException e) {
            throw new ServiceException("Lỗi lưu ca: " + e.getMessage(), e);
        }
    }

    public void deleteShift(String shiftId) {
        try {
            if (shiftDAO.deactivateById(shiftId) == 0) {
                throw new ServiceException("Không ngưng hoạt động được ca.");
            }
        } catch (SQLException e) {
            throw new ServiceException("Lỗi ngưng hoạt động ca: " + e.getMessage(), e);
        }
    }

    public List<CashFloatConfig> listCashFloatConfigs() {
        try {
            return cashFloatConfigDAO.findAllOrdered();
        } catch (SQLException e) {
            throw new ServiceException("Không tải cấu hình tiền đầu ca: " + e.getMessage(), e);
        }
    }

    public void saveCashFloatConfig(CashFloatConfig config, boolean isNew) {
        validateCashFloatConfig(config);
        try {
            if (isNew) {
                if (config.getConfigId() == null || config.getConfigId().isBlank()) {
                    config.setConfigId(BookingIds.prefixed("CF"));
                }
                cashFloatConfigDAO.insert(config);
            } else {
                if (cashFloatConfigDAO.update(config) == 0) {
                    throw new ServiceException("Không cập nhật được cấu hình tiền định mức ca.");
                }
            }
        } catch (SQLException e) {
            throw new ServiceException("Lỗi lưu cấu hình tiền định mức ca: " + e.getMessage(), e);
        }
    }

    public void deleteCashFloatConfig(String configId) {
        try {
            if (cashFloatConfigDAO.deleteById(configId) == 0) {
                throw new ServiceException("Không xóa được cấu hình tiền định mức ca.");
            }
        } catch (SQLException e) {
            throw new ServiceException("Lỗi xóa cấu hình tiền định mức ca: " + e.getMessage(), e);
        }
    }

    private static void validateCashFloatConfig(CashFloatConfig config) {
        if (config.getFloatAmount() == null || config.getFloatAmount().signum() < 0) {
            throw new ServiceException("Số tiền định mức phải >= 0.");
        }
        if (config.getValidFrom() == null) {
            throw new ServiceException("Chọn ngày hiệu lực từ.");
        }
        if (config.getValidTo() != null && !config.getValidTo().isAfter(config.getValidFrom())) {
            throw new ServiceException("Ngày hiệu lực đến phải sau ngày hiệu lực từ.");
        }
    }

    public List<ShiftRecord> listShiftRecords() {
        try {
            return shiftRecordDAO.findAllOrdered();
        } catch (SQLException e) {
            throw new ServiceException("Không tải phân công ca: " + e.getMessage(), e);
        }
    }

    public void saveShiftRecord(ShiftRecord record, boolean isNew) {
        validateShiftRecord(record);
        try {
            String excludingRecordId = isNew ? null : record.getRecordId();
            if (shiftRecordDAO.existsAssignment(record.getStaffId(), record.getShiftId(), record.getWorkingDate(), excludingRecordId)) {
                throw new ServiceException("Nhân viên đã được phân công vào ca này trong ngày đã chọn.");
            }
            if (isNew) {
                if (record.getRecordId() == null || record.getRecordId().isBlank()) {
                    record.setRecordId(BookingIds.prefixed("SR"));
                }
                shiftRecordDAO.insert(record);
            } else {
                if (shiftRecordDAO.update(record) == 0) {
                    throw new ServiceException("Không cập nhật được phân công ca.");
                }
            }
        } catch (SQLException e) {
            throw new ServiceException("Lỗi lưu phân công ca: " + e.getMessage(), e);
        }
    }

    public void deleteShiftRecord(String recordId) {
        try {
            if (shiftRecordDAO.deleteById(recordId) == 0) {
                throw new ServiceException("Không xóa được phân công ca.");
            }
        } catch (SQLException e) {
            throw new ServiceException("Lỗi xóa phân công ca: " + e.getMessage(), e);
        }
    }

    public void markShiftRecordVaulted(String recordId) {
        if (recordId == null || recordId.isBlank()) {
            throw new ServiceException("Thiếu mã phân công ca.");
        }
        try {
            ShiftRecord record = shiftRecordDAO.findById(recordId.trim())
                    .orElseThrow(() -> new ServiceException("Không tìm thấy phân công ca."));
            record.setIsVaulted(true);
            if (shiftRecordDAO.update(record) == 0) {
                throw new ServiceException("Không cập nhật được trạng thái nộp két.");
            }
        } catch (SQLException e) {
            throw new ServiceException("Lỗi cập nhật nộp két: " + e.getMessage(), e);
        }
    }

    private static void validateShiftRecord(ShiftRecord record) {
        if (record.getShiftId() == null || record.getShiftId().isBlank()) {
            throw new ServiceException("Chọn ca làm.");
        }
        if (record.getStaffId() == null || record.getStaffId().isBlank()) {
            throw new ServiceException("Chọn nhân viên.");
        }
        if (record.getWorkingDate() == null) {
            throw new ServiceException("Chọn ngày làm.");
        }
        if (record.getFloatConfigId() == null || record.getFloatConfigId().isBlank()) {
            throw new ServiceException("Chọn cấu hình tiền đầu ca.");
        }
        if (record.getActualCloseTime() != null && record.getActualOpenTime() == null) {
            throw new ServiceException("Có giờ đóng ca thì phải nhập giờ mở ca.");
        }
        if (record.getActualOpenTime() != null
                && record.getActualCloseTime() != null
                && !record.getActualCloseTime().isAfter(record.getActualOpenTime())) {
            throw new ServiceException("Giờ đóng ca phải sau giờ mở ca.");
        }
        if (record.getCashCollected() == null) {
            record.setCashCollected(BigDecimal.ZERO);
        }
        if (record.getTransferCollected() == null) {
            record.setTransferCollected(BigDecimal.ZERO);
        }
        if (record.getTransferPaidOut() == null) {
            record.setTransferPaidOut(BigDecimal.ZERO);
        }
        if (record.getIsVaulted() == null) {
            record.setIsVaulted(false);
        }
    }

    public List<SurchargePolicy> listSurchargePolicies() {
        try {
            return surchargePolicyDAO.findAllOrdered();
        } catch (SQLException e) {
            throw new ServiceException("Không tải cấu hình phụ thu thời gian: " + e.getMessage(), e);
        }
    }

    public void saveSurchargePolicy(SurchargePolicy p, boolean isNew) {
        validateSurchargePolicy(p);
        try {
            if (isNew) {
                if (p.getPolicyId() == null || p.getPolicyId().isBlank()) {
                    p.setPolicyId(BookingIds.prefixed("SP"));
                }
                surchargePolicyDAO.insert(p);
            } else {
                if (surchargePolicyDAO.update(p) == 0) {
                    throw new ServiceException("Không cập nhật được chính sách (mã không tồn tại?).");
                }
            }
        } catch (SQLException e) {
            throw new ServiceException("Lỗi lưu chính sách phụ thu: " + e.getMessage(), e);
        }
    }

    public void deleteSurchargePolicy(String policyId) {
        try {
            if (surchargePolicyDAO.deleteById(policyId) == 0) {
                throw new ServiceException("Không xóa được chính sách (có thể đang được dùng ở TimeSurchargeDetail).");
            }
        } catch (SQLException e) {
            throw new ServiceException("Lỗi xóa chính sách: " + e.getMessage(), e);
        }
    }

    private static void validateSurchargePolicy(SurchargePolicy p) {
        if (p.getRoomTypeId() == null || p.getRoomTypeId().isBlank()) {
            throw new ServiceException("Chọn loại phòng.");
        }
        if (p.getSurchargeType() == null || p.getSurchargeType().isBlank()) {
            throw new ServiceException("Chọn loại phụ thu thời gian.");
        }
        if (p.getPenaltyPercent() == null
                || p.getPenaltyPercent().doubleValue() < 0
                || p.getPenaltyPercent().doubleValue() > 100) {
            throw new ServiceException("Phần trăm phạt phải trong [0, 100].");
        }
        if (p.getValidFrom() == null) {
            throw new ServiceException("Thiếu ngày hiệu lực từ.");
        }
    }

    public List<RoomAsset> listRoomAssets() {
        try {
            return roomAssetDAO.findAllOrdered();
        } catch (SQLException e) {
            throw new ServiceException("Không tải danh mục tài sản: " + e.getMessage(), e);
        }
    }

    public void saveRoomAsset(RoomAsset a, boolean isNew) {
        validateRoomAsset(a);
        try {
            if (isNew) {
                if (a.getAssetId() == null || a.getAssetId().isBlank()) {
                    a.setAssetId(BookingIds.prefixed("AS"));
                }
                roomAssetDAO.insert(a);
            } else {
                if (roomAssetDAO.update(a) == 0) {
                    throw new ServiceException("Không cập nhật được tài sản.");
                }
            }
        } catch (SQLException e) {
            throw new ServiceException("Lỗi lưu tài sản: " + e.getMessage(), e);
        }
    }

    public void deleteRoomAsset(String assetId) {
        try {
            if (roomAssetDAO.deleteById(assetId) == 0) {
                throw new ServiceException("Không xóa được tài sản (có thể đang được dùng ở DamageSurchargeDetail).");
            }
        } catch (SQLException e) {
            throw new ServiceException("Lỗi xóa tài sản: " + e.getMessage(), e);
        }
    }

    private static void validateRoomAsset(RoomAsset a) {
        if (a.getAssetName() == null || a.getAssetName().isBlank()) {
            throw new ServiceException("Thiếu tên tài sản.");
        }
        if (a.getCompensationPrice() == null || a.getCompensationPrice().signum() <= 0) {
            throw new ServiceException("Đơn giá đền bù phải > 0.");
        }
        if (a.getConditionStatus() == null || a.getConditionStatus().isBlank()) {
            throw new ServiceException("Chọn trạng thái tài sản.");
        }
    }
}

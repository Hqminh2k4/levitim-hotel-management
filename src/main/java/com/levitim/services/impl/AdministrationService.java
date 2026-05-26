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
import com.levitim.dao.impl.RoomDAO;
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
import com.levitim.entities.Room;
import com.levitim.entities.RoomAsset;
import com.levitim.entities.Shift;
import com.levitim.entities.ShiftRecord;
import com.levitim.entities.Staff;
import com.levitim.entities.SurchargePolicy;
import com.levitim.entities.UserAccount;
import com.levitim.services.ServiceException;
import com.levitim.utils.BookingIds;
import com.levitim.utils.EffectiveDateRanges;
import com.levitim.utils.PasswordUtils;
import com.levitim.utils.PersonalInfoValidator;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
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
        String identity = PersonalInfoValidator.normalizeIdentity(s.getIdentityCard());
        String identityError = PersonalInfoValidator.validateVietnamCccd(identity, "CCCD nhân viên");
        if (identityError != null) {
            throw new ServiceException(identityError);
        }
        s.setIdentityCard(identity);
        String nameError = PersonalInfoValidator.validateRequiredName(s.getFullName(), "họ tên nhân viên");
        if (nameError != null) {
            throw new ServiceException(nameError);
        }
        s.setFullName(PersonalInfoValidator.normalizeName(s.getFullName()));
        if (s.getDateOfBirth() == null || s.getHireDate() == null) {
            throw new ServiceException("Thiếu ngày sinh hoặc ngày vào làm.");
        }
        String phone = PersonalInfoValidator.normalizePhone(s.getPhone());
        String phoneError = PersonalInfoValidator.validateRequiredPhone(phone);
        if (phoneError != null) {
            throw new ServiceException(phoneError);
        }
        s.setPhone(phone);
        String email = PersonalInfoValidator.normalizeEmail(s.getEmail());
        if (email.isBlank()) {
            throw new ServiceException("Nhập thư điện tử.");
        }
        String emailError = PersonalInfoValidator.validateOptionalEmail(email);
        if (emailError != null) {
            throw new ServiceException(emailError);
        }
        s.setEmail(email);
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

    public boolean hasActiveAccountForStaff(String staffId) {
        if (staffId == null || staffId.isBlank()) {
            return false;
        }
        try {
            return userAccountDAO.hasActiveAccountForStaff(staffId.trim());
        } catch (SQLException e) {
            throw new ServiceException("Không kiểm tra được tài khoản nhân viên: " + e.getMessage(), e);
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
            ensureNoOverlappingCashFloatConfig(config, isNew);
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
            Shift shift = shiftDAO.findById(record.getShiftId().trim())
                    .orElseThrow(() -> new ServiceException("Ca làm không tồn tại."));
            ensureStaffCanBeAssignedToShift(record.getStaffId());
            ensureShiftRecordStillAssignable(record, shift);
            ensureCurrentCashFloatConfig(record);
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

    private void ensureNoOverlappingCashFloatConfig(CashFloatConfig config, boolean isNew) throws SQLException {
        for (CashFloatConfig existing : cashFloatConfigDAO.findAllOrdered()) {
            if (sameText(existing.getConfigId(), config.getConfigId())) {
                continue;
            }
            if (dateRangesOverlap(existing.getValidFrom(), existing.getValidTo(), config.getValidFrom(), config.getValidTo())) {
                if (isNew && existing.getValidTo() == null
                        && existing.getValidFrom() != null
                        && config.getValidFrom().isAfter(existing.getValidFrom())) {
                    CashFloatConfig closed = new CashFloatConfig();
                    closed.setConfigId(existing.getConfigId());
                    closed.setFloatAmount(existing.getFloatAmount());
                    closed.setValidFrom(existing.getValidFrom());
                    closed.setValidTo(config.getValidFrom().minusSeconds(1));
                    closed.setRemarks(existing.getRemarks());
                    cashFloatConfigDAO.update(closed);
                    continue;
                }
                throw new ServiceException("Đã có cấu hình tiền định mức hiệu lực trùng khoảng thời gian.");
            }
        }
    }

    private void ensureStaffCanBeAssignedToShift(String staffId) throws SQLException {
        Staff staff = staffDAO.findById(staffId);
        if (staff == null) {
            throw new ServiceException("Nhân viên không tồn tại.");
        }
        if (!"Receptionist".equalsIgnoreCase(staff.getStaffPosition())
                && !"Lễ tân".equalsIgnoreCase(staff.getStaffPosition())) {
            throw new ServiceException("Chỉ nhân viên lễ tân mới được phân công vào ca lễ tân.");
        }
        if (!userAccountDAO.hasActiveAccountForStaff(staffId)) {
            throw new ServiceException("Nhân viên " + staff.getStaffId()
                    + " chưa có tài khoản đang hoạt động, không thể phân công hoặc chuyển giao ca.");
        }
    }

    private static void ensureShiftRecordStillAssignable(ShiftRecord record, Shift shift) {
        LocalDateTime shiftEnd = shiftEnd(record.getWorkingDate(), shift.getStartTime(), shift.getEndTime());
        if (shiftEnd != null && !shiftEnd.isAfter(LocalDateTime.now())) {
            throw new ServiceException("Ca làm này đã qua giờ kết thúc, không thể phân công hoặc chuyển giao.");
        }
    }

    private static LocalDateTime shiftEnd(LocalDateTime workingDate, LocalTime startTime, LocalTime endTime) {
        if (workingDate == null || startTime == null || endTime == null) {
            return null;
        }
        LocalDate date = workingDate.toLocalDate();
        if (!endTime.isAfter(startTime)) {
            date = date.plusDays(1);
        }
        return LocalDateTime.of(date, endTime);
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

    private void ensureCurrentCashFloatConfig(ShiftRecord record) throws SQLException {
        CashFloatConfig config = cashFloatConfigDAO.findById(record.getFloatConfigId())
                .orElseThrow(() -> new ServiceException("Cấu hình tiền đầu ca không tồn tại."));
        if (!EffectiveDateRanges.isEffectiveNow(config.getValidFrom(), config.getValidTo())) {
            throw new ServiceException("Cấu hình tiền đầu ca đã ngoài khoảng hiệu lực.");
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
            ensureNoOverlappingSurchargePolicy(p, isNew);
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
                || p.getPenaltyPercent().doubleValue() <= 0
                || p.getPenaltyPercent().doubleValue() > 100) {
            throw new ServiceException("Phần trăm phụ thu phải trong (0, 100].");
        }
        if (!"EarlyCheckIn".equalsIgnoreCase(p.getSurchargeType())
                && (p.getMinSafeTime() == null || p.getMinSafeTime() < 0)) {
            throw new ServiceException("Nhập thời gian miễn phí cho phụ thu trả trễ.");
        }
        if (p.getValidFrom() == null) {
            throw new ServiceException("Thiếu ngày hiệu lực từ.");
        }
        if (p.getValidTo() != null && !p.getValidTo().isAfter(p.getValidFrom())) {
            throw new ServiceException("Ngày hiệu lực đến phải sau ngày hiệu lực từ.");
        }
    }


    public List<RoomAsset> listRoomAssets() {
        try {
            return roomAssetDAO.findAllOrdered();
        } catch (SQLException e) {
            throw new ServiceException("Không tải danh mục tài sản: " + e.getMessage(), e);
        }
    }

    private void ensureNoOverlappingSurchargePolicy(SurchargePolicy policy, boolean isNew) throws SQLException {
        for (SurchargePolicy existing : surchargePolicyDAO.findAllOrdered()) {
            if (sameText(existing.getPolicyId(), policy.getPolicyId())) {
                continue;
            }
            if (!sameText(existing.getRoomTypeId(), policy.getRoomTypeId())
                    || !sameText(existing.getSurchargeType(), policy.getSurchargeType())) {
                continue;
            }
            if (dateRangesOverlap(existing.getValidFrom(), existing.getValidTo(), policy.getValidFrom(), policy.getValidTo())) {
                if (isNew && existing.getValidTo() == null
                        && existing.getValidFrom() != null
                        && policy.getValidFrom().isAfter(existing.getValidFrom())) {
                    SurchargePolicy closed = new SurchargePolicy();
                    closed.setPolicyId(existing.getPolicyId());
                    closed.setRoomTypeId(existing.getRoomTypeId());
                    closed.setSurchargeType(existing.getSurchargeType());
                    closed.setTimeFrom(existing.getTimeFrom());
                    closed.setTimeTo(existing.getTimeTo());
                    closed.setMinSafeTime(existing.getMinSafeTime());
                    closed.setPenaltyPercent(existing.getPenaltyPercent());
                    closed.setValidFrom(existing.getValidFrom());
                    closed.setValidTo(policy.getValidFrom().minusSeconds(1));
                    surchargePolicyDAO.update(closed);
                    continue;
                }
                throw new ServiceException("Đã có chính sách phụ thu hiệu lực trùng khoảng thời gian cho cùng loại phòng và loại phụ thu.");
            }
        }
    }

    private static boolean dateRangesOverlap(LocalDateTime aFrom, LocalDateTime aTo,
                                             LocalDateTime bFrom, LocalDateTime bTo) {
        LocalDateTime aEnd = aTo == null ? LocalDateTime.MAX : aTo;
        LocalDateTime bEnd = bTo == null ? LocalDateTime.MAX : bTo;
        return !aEnd.isBefore(bFrom) && !bEnd.isBefore(aFrom);
    }

    private static boolean sameText(String a, String b) {
        return a != null && b != null && a.trim().equalsIgnoreCase(b.trim());
    }

    public List<Room> listAllRooms() {
        try {
            return new RoomDAO().findRoomsOrdered(false);
        } catch (SQLException e) {
            throw new ServiceException("Không tải danh sách phòng: " + e.getMessage(), e);
        }
    }

    public List<RoomAsset> listRoomAssetDetails(String assetId) {
        try {
            return roomAssetDAO.findRoomDetailsByAssetId(assetId);
        } catch (SQLException e) {
            throw new ServiceException("Không tải chi tiết tài sản theo phòng: " + e.getMessage(), e);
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
            roomAssetDAO.replaceRoomDetails(a.getAssetId(), a.getRoomAssignments());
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
        if (a.getRoomAssignments() == null || a.getRoomAssignments().isEmpty()) {
            throw new ServiceException("Chọn ít nhất một phòng áp dụng tài sản.");
        }
        for (Integer amount : a.getRoomAssignments().values()) {
            if (amount == null || amount <= 0) {
                throw new ServiceException("Số lượng tài sản theo phòng phải lớn hơn 0.");
            }
        }
    }
}

package com.levitim.services;

import com.levitim.dao.impl.UserAccountDAO;
import com.levitim.dao.interfaces.IUserAccountDAO;
import com.levitim.entities.UserAccount;
import com.levitim.utils.EmailUtils;
import com.levitim.utils.PasswordUtils;

import javax.mail.MessagingException;
import java.sql.SQLException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Authentication and password reset orchestration (Controller-facing API).
 */
public class AuthService {

    private static final int MIN_PASSWORD_LENGTH = 6;
    private static final long OTP_TTL_MS = 10 * 60 * 1000L;

    private final IUserAccountDAO userAccountDAO;

    private final ConcurrentHashMap<String, OtpRecord> otpByNormalizedEmail = new ConcurrentHashMap<>();

    public AuthService() {
        this(new UserAccountDAO());
    }

    public AuthService(IUserAccountDAO userAccountDAO) {
        this.userAccountDAO = userAccountDAO;
    }

    /**
     * Validates credentials and returns the active {@link UserAccount}.
     */
    public UserAccount authenticate(String username, String password) {
        if (username == null || username.trim().isEmpty()) {
            throw new AuthenticationException("Vui lòng nhập tên đăng nhập!");
        }
        if (password == null || password.trim().isEmpty()) {
            throw new AuthenticationException("Vui lòng nhập mật khẩu!");
        }
        try {
            UserAccount account = userAccountDAO.findByUsername(username.trim());
            if (account == null) {
                throw new AuthenticationException("Tài khoản không tồn tại!");
            }
            if (account.getIsActive() == null || !account.getIsActive()) {
                throw new AuthenticationException("Tài khoản đã bị khóa, vui lòng liên hệ quản lý!");
            }
            if (!PasswordUtils.checkPassword(password, account.getPasswordHash())) {
                throw new AuthenticationException("Mật khẩu không chính xác!");
            }
            if (!PasswordUtils.isBcryptHash(account.getPasswordHash())) {
                String upgradedHash = PasswordUtils.hashPassword(password);
                if (!userAccountDAO.updatePasswordHash(account.getUsername(), upgradedHash)) {
                    throw new AuthenticationException("Không thể nâng cấp bảo mật mật khẩu.");
                }
                account.setPasswordHash(upgradedHash);
            }
            return account;
        } catch (SQLException e) {
            throw new AuthenticationException("Lỗi cơ sở dữ liệu: " + e.getMessage());
        }
    }

    /**
     * Generates an OTP, stores it briefly, and emails it to the staff mailbox.
     */
    public void sendPasswordResetOtp(String email) throws MessagingException {
        if (email == null || email.trim().isEmpty()) {
            throw new AuthenticationException("Vui lòng nhập thư điện tử!");
        }
        try {
            UserAccount account = userAccountDAO.findByStaffEmail(email.trim());
            if (account == null) {
                throw new AuthenticationException("Không tìm thấy tài khoản khớp với thư điện tử này!");
            }
            if (account.getIsActive() == null || !account.getIsActive()) {
                throw new AuthenticationException("Tài khoản đã bị khóa, vui lòng liên hệ quản lý!");
            }
            String code = String.format("%06d", ThreadLocalRandom.current().nextInt(1_000_000));
            String key = normalizeEmail(email);
            otpByNormalizedEmail.put(key, new OtpRecord(code, System.currentTimeMillis() + OTP_TTL_MS, account.getUsername()));
            EmailUtils.sendOtpEmail(email.trim(), code);
        } catch (SQLException e) {
            throw new AuthenticationException("Lỗi cơ sở dữ liệu: " + e.getMessage());
        }
    }

    /**
     * Validates the OTP for the pending reset (does not consume it).
     */
    public void assertPasswordResetOtp(String email, String otp) {
        if (email == null || email.trim().isEmpty()) {
            throw new AuthenticationException("Thiếu thư điện tử xác thực.");
        }
        if (otp == null || otp.trim().length() < 6) {
            throw new AuthenticationException("Vui lòng nhập đủ 6 số của mã xác nhận.");
        }
        String key = normalizeEmail(email);
        OtpRecord record = otpByNormalizedEmail.get(key);
        if (record == null) {
            throw new AuthenticationException("Mã xác nhận không hợp lệ hoặc đã hết hạn. Gửi lại mã.");
        }
        if (System.currentTimeMillis() > record.expiresAtEpochMs) {
            otpByNormalizedEmail.remove(key);
            throw new AuthenticationException("Mã xác nhận đã hết hạn. Gửi lại mã.");
        }
        if (!record.otp.equals(otp.trim())) {
            throw new AuthenticationException("Mã xác nhận không chính xác!");
        }
    }

    /**
     * Verifies OTP and persists a BCrypt password hash for the linked account.
     */
    public void verifyOtpAndResetPassword(String email, String otp, String newPassword) {
        if (email == null || email.trim().isEmpty()) {
            throw new AuthenticationException("Thiếu thư điện tử xác thực.");
        }
        validateNewPassword(newPassword);
        assertPasswordResetOtp(email, otp);
        String key = normalizeEmail(email);
        OtpRecord record = otpByNormalizedEmail.get(key);
        if (record == null) {
            throw new AuthenticationException("Mã xác nhận không hợp lệ hoặc đã hết hạn. Gửi lại mã.");
        }
        try {
            boolean ok = userAccountDAO.updatePasswordHash(record.username, PasswordUtils.hashPassword(newPassword));
            otpByNormalizedEmail.remove(key);
            if (!ok) {
                throw new AuthenticationException("Không thể cập nhật mật khẩu.");
            }
        } catch (SQLException e) {
            throw new AuthenticationException("Lỗi cơ sở dữ liệu: " + e.getMessage());
        }
    }

    /**
     * Changes password for a logged-in user after verifying the current password.
     */
    public void changePassword(String username, String oldPassword, String newPassword) {
        authenticate(username, oldPassword);
        validateNewPassword(newPassword);
        try {
            boolean ok = userAccountDAO.updatePasswordHash(username.trim(), PasswordUtils.hashPassword(newPassword));
            if (!ok) {
                throw new AuthenticationException("Không thể cập nhật mật khẩu.");
            }
        } catch (SQLException e) {
            throw new AuthenticationException("Lỗi cơ sở dữ liệu: " + e.getMessage());
        }
    }

    private void validateNewPassword(String newPassword) {
        if (newPassword == null || newPassword.length() < MIN_PASSWORD_LENGTH) {
            throw new AuthenticationException("Mật khẩu mới phải có ít nhất " + MIN_PASSWORD_LENGTH + " ký tự.");
        }
    }

    private static String normalizeEmail(String email) {
        return email.trim().toLowerCase();
    }

    private static final class OtpRecord {
        final String otp;
        final long expiresAtEpochMs;
        final String username;

        OtpRecord(String otp, long expiresAtEpochMs, String username) {
            this.otp = otp;
            this.expiresAtEpochMs = expiresAtEpochMs;
            this.username = username;
        }
    }
}

package com.levitim.utils;

import java.util.Properties;
import javax.mail.Message;
import javax.mail.MessagingException;
import javax.mail.PasswordAuthentication;
import javax.mail.Session;
import javax.mail.Transport;
import javax.mail.internet.InternetAddress;
import javax.mail.internet.MimeMessage;

public class EmailUtils {
    private static final String SMTP_HOST = "smtp.gmail.com";
    private static final String SMTP_PORT = "587";

    private static String USERNAME = "";
    private static String PASSWORD = "";

    public static void configureCredentials(String username, String password) {
        USERNAME = username;
        PASSWORD = password;
    }

    public static void sendOtpEmail(String recipientEmail, String otpCode) throws MessagingException {
        if (USERNAME == null || USERNAME.trim().isEmpty() || PASSWORD == null || PASSWORD.trim().isEmpty()) {
            throw new MessagingException("Chưa cấu hình mail.username và mail.password trong application.properties!");
        }

        Properties prop = new Properties();
        prop.put("mail.smtp.host", SMTP_HOST);
        prop.put("mail.smtp.port", SMTP_PORT);
        prop.put("mail.smtp.auth", "true");
        prop.put("mail.smtp.starttls.enable", "true");

        Session session = Session.getInstance(prop, new javax.mail.Authenticator() {
            protected PasswordAuthentication getPasswordAuthentication() {
                return new PasswordAuthentication(USERNAME, PASSWORD);
            }
        });

        Message message = new MimeMessage(session);
        message.setFrom(new InternetAddress(USERNAME));
        message.setRecipients(Message.RecipientType.TO, InternetAddress.parse(recipientEmail));
        message.setSubject("[LeViTim Hotel] Mã xác thực Đổi mật khẩu");

        String htmlContent = "<div style='font-family: Arial, sans-serif; max-width: 600px; margin: auto; border: 1px solid #ddd; border-radius: 10px; padding: 20px;'>"
                + "<h2 style='color: #0066FF; text-align: center;'>LeViTim Hotel Management</h2>"
                + "<p>Xin chào,</p>"
                + "<p>Bạn đã yêu cầu đặt lại mật khẩu cho tài khoản hệ thống LeViTim.</p>"
                + "<p>Mã xác nhận (OTP) của bạn là:</p>"
                + "<h1 style='background: #f1f5f9; padding: 15px; text-align: center; border-radius: 5px; color: #4e32d6; letter-spacing: 5px;'><b>" + otpCode + "</b></h1>"
                + "<p style='color: red;'><i>Lưu ý: Mã này chỉ có giá trị trong thời gian ngắn và tuyệt đối không chia sẻ cho bất kỳ ai!</i></p>"
                + "<hr>"
                + "<p style='font-size: 12px; color: #94a3b8; text-align: center;'>© 2026 LeViTim Hotel Security System</p>"
                + "</div>";

        message.setContent(htmlContent, "text/html; charset=utf-8");
        Transport.send(message);
    }
}

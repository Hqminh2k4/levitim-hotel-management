package com.levitim.utils;

import com.levitim.config.EnvReader;

import javax.mail.Message;
import javax.mail.MessagingException;
import javax.mail.Multipart;
import javax.mail.PasswordAuthentication;
import javax.mail.Session;
import javax.mail.Transport;
import javax.mail.internet.InternetAddress;
import javax.mail.internet.MimeBodyPart;
import javax.mail.internet.MimeMessage;
import javax.mail.internet.MimeMultipart;
import javax.mail.internet.MimeUtility;
import java.io.IOException;
import java.io.InputStream;
import java.io.UnsupportedEncodingException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Properties;

/**
 * Sends transactional email (e.g. password reset OTP) via SMTP.
 */
public final class EmailUtils {

    private static final String SMTP_HOST = "smtp.gmail.com";
    private static final String SMTP_PORT = "587";

    private static String username = "";
    private static String password = "";

    private EmailUtils() {
    }

    public static void configureCredentials(String user, String pass) {
        username = user != null ? user : "";
        password = pass != null ? pass : "";
    }

    /**
     * Đọc {@code mail.username} / {@code mail.password} từ .env, biến môi trường hoặc {@code application.properties} (classpath).
     * Dùng chung cho OTP và gửi file mẫu Excel.
     */
    public static void configureFromEnvironment() {
        Properties prop = new Properties();
        try (InputStream input = EmailUtils.class.getClassLoader().getResourceAsStream("application.properties")) {
            if (input != null) {
                prop.load(input);
            }
        } catch (IOException ex) {
            System.err.println("application.properties not loaded: " + ex.getMessage());
        }
        String user = EnvReader.get("mail.username", "").trim();
        String pass = EnvReader.get("mail.password", "").trim();
        if (user.isEmpty()) {
            user = prop.getProperty("mail.username", "").trim();
        }
        if (pass.isEmpty()) {
            pass = prop.getProperty("mail.password", "").trim();
        }
        if (user.isEmpty()) {
            user = EnvReader.get("MAIL_USERNAME", "");
        }
        if (pass.isEmpty()) {
            pass = EnvReader.get("MAIL_PASSWORD", "");
        }
        configureCredentials(user, pass);
    }

    /**
     * Tài khoản dùng chung SMTP / IMAP (sau khi gọi {@link #configureFromEnvironment()}).
     */
    public record MailSessionCredentials(String username, String password) {
    }

    /**
     * Đảm bảo đã nạp cấu hình và có user/pass mail (App Password Gmail).
     */
    public static MailSessionCredentials requireMailCredentials() throws MessagingException {
        configureFromEnvironment();
        if (username == null || username.trim().isEmpty() || password == null || password.trim().isEmpty()) {
            throw new MessagingException("Chưa cấu hình gửi thư trong phần mềm.");
        }
        return new MailSessionCredentials(username.trim(), password);
    }

    /**
     * Gửi email kèm một file đính kèm (ví dụ .xlsx) qua SMTP đã cấu hình.
     */
    public static void sendEmailWithAttachment(
            String recipientEmail,
            String subject,
            String plainTextBody,
            Path attachmentPath,
            String attachmentDisplayNameOrNull
    ) throws MessagingException, IOException {
        sendEmailWithAttachments(
                recipientEmail,
                subject,
                plainTextBody,
                List.of(attachmentPath),
                java.util.Collections.singletonList(attachmentDisplayNameOrNull)
        );
    }

    /**
     * Gửi email kèm nhiều file (Word + Excel, …) qua SMTP.
     *
     * @param attachmentDisplayNamesOrNull tên hiển thị từng file (cùng thứ tự); phần tử null → lấy tên file trên đĩa
     */
    public static void sendEmailWithAttachments(
            String recipientEmail,
            String subject,
            String plainTextBody,
            List<Path> attachmentPaths,
            List<String> attachmentDisplayNamesOrNull
    ) throws MessagingException, IOException {
        configureFromEnvironment();
        if (username == null || username.trim().isEmpty() || password == null || password.trim().isEmpty()) {
            throw new MessagingException("Chưa cấu hình gửi thư trong phần mềm.");
        }
        if (recipientEmail == null || recipientEmail.isBlank()) {
            throw new MessagingException("Thiếu thư điện tử người nhận.");
        }
        if (attachmentPaths == null || attachmentPaths.isEmpty()) {
            throw new MessagingException("Thiếu tệp đính kèm.");
        }
        for (Path p : attachmentPaths) {
            if (p == null || !Files.isRegularFile(p)) {
                throw new MessagingException("Tệp đính kèm không tồn tại hoặc không đọc được.");
            }
        }

        Properties prop = new Properties();
        prop.put("mail.smtp.host", SMTP_HOST);
        prop.put("mail.smtp.port", SMTP_PORT);
        prop.put("mail.smtp.auth", "true");
        prop.put("mail.smtp.starttls.enable", "true");

        Session session = Session.getInstance(prop, new javax.mail.Authenticator() {
            @Override
            protected PasswordAuthentication getPasswordAuthentication() {
                return new PasswordAuthentication(username, password);
            }
        });

        Message message = new MimeMessage(session);
        message.setFrom(new InternetAddress(username));
        message.setRecipients(Message.RecipientType.TO, InternetAddress.parse(recipientEmail.trim()));

        message.setSubject(MimeUtility.encodeText(subject, StandardCharsets.UTF_8.name(), null));

        MimeBodyPart textPart = new MimeBodyPart();
        textPart.setText(plainTextBody != null ? plainTextBody : "", StandardCharsets.UTF_8.name());

        Multipart mp = new MimeMultipart();
        mp.addBodyPart(textPart);

        for (int i = 0; i < attachmentPaths.size(); i++) {
            Path attachmentPath = attachmentPaths.get(i);
            MimeBodyPart filePart = new MimeBodyPart();
            filePart.attachFile(attachmentPath.toFile());
            String fn;
            if (attachmentDisplayNamesOrNull != null && i < attachmentDisplayNamesOrNull.size()) {
                String custom = attachmentDisplayNamesOrNull.get(i);
                fn = custom != null && !custom.isBlank()
                        ? custom.trim()
                        : attachmentPath.getFileName().toString();
            } else {
                fn = attachmentPath.getFileName().toString();
            }
            try {
                filePart.setFileName(MimeUtility.encodeText(fn, StandardCharsets.UTF_8.name(), "B"));
            } catch (UnsupportedEncodingException e) {
                filePart.setFileName(fn);
            }
            mp.addBodyPart(filePart);
        }
        message.setContent(mp);

        Transport.send(message);
    }

    public static void sendOtpEmail(String recipientEmail, String otpCode) throws MessagingException {
        configureFromEnvironment();
        if (username == null || username.trim().isEmpty() || password == null || password.trim().isEmpty()) {
            throw new MessagingException("Chưa cấu hình gửi thư trong phần mềm.");
        }

        Properties prop = new Properties();
        prop.put("mail.smtp.host", SMTP_HOST);
        prop.put("mail.smtp.port", SMTP_PORT);
        prop.put("mail.smtp.auth", "true");
        prop.put("mail.smtp.starttls.enable", "true");

        Session session = Session.getInstance(prop, new javax.mail.Authenticator() {
            @Override
            protected PasswordAuthentication getPasswordAuthentication() {
                return new PasswordAuthentication(username, password);
            }
        });

        Message message = new MimeMessage(session);
        message.setFrom(new InternetAddress(username));
        message.setRecipients(Message.RecipientType.TO, InternetAddress.parse(recipientEmail));
        message.setSubject("[LeViTiM Hotel] Mã xác nhận đặt lại mật khẩu");

        String htmlContent = "<div style='font-family: Arial, sans-serif; max-width: 600px; margin: auto; border: 1px solid #ddd; border-radius: 10px; padding: 20px;'>"
                + "<h2 style='color: #0066FF; text-align: center;'>LeViTiM Hotel</h2>"
                + "<p>Xin chào,</p>"
                + "<p>Bạn vừa yêu cầu đặt lại mật khẩu cho tài khoản LeViTiM.</p>"
                + "<p>Mã xác nhận của bạn là:</p>"
                + "<h1 style='background: #f1f5f9; padding: 15px; text-align: center; border-radius: 5px; color: #4e32d6; letter-spacing: 5px;'><b>" + otpCode + "</b></h1>"
                + "<p style='color: red;'><i>Không chia sẻ mã này cho người khác.</i></p>"
                + "<hr>"
                + "<p style='font-size: 12px; color: #94a3b8; text-align: center;'>&copy; LeViTiM Hotel</p>"
                + "</div>";

        message.setContent(htmlContent, "text/html; charset=utf-8");
        Transport.send(message);
    }

    public static void sendPlainEmail(String recipientEmail, String subject, String plainTextBody) throws MessagingException {
        configureFromEnvironment();
        if (username == null || username.trim().isEmpty() || password == null || password.trim().isEmpty()) {
            throw new MessagingException("Chưa cấu hình gửi thư trong phần mềm.");
        }
        if (recipientEmail == null || recipientEmail.isBlank()) {
            throw new MessagingException("Thiếu thư điện tử người nhận.");
        }

        Properties prop = new Properties();
        prop.put("mail.smtp.host", SMTP_HOST);
        prop.put("mail.smtp.port", SMTP_PORT);
        prop.put("mail.smtp.auth", "true");
        prop.put("mail.smtp.starttls.enable", "true");

        Session session = Session.getInstance(prop, new javax.mail.Authenticator() {
            @Override
            protected PasswordAuthentication getPasswordAuthentication() {
                return new PasswordAuthentication(username, password);
            }
        });

        Message message = new MimeMessage(session);
        message.setFrom(new InternetAddress(username));
        message.setRecipients(Message.RecipientType.TO, InternetAddress.parse(recipientEmail.trim()));
        try {
            message.setSubject(MimeUtility.encodeText(subject != null ? subject : "", StandardCharsets.UTF_8.name(), null));
        } catch (UnsupportedEncodingException e) {
            MessagingException wrapped = new MessagingException("Không mã hóa được tiêu đề thư.");
            wrapped.initCause(e);
            throw wrapped;
        }
        message.setText(plainTextBody != null ? plainTextBody : "");
        Transport.send(message);
    }

    public static void sendShiftHandoverOtpEmail(String recipientEmail, String otpCode) throws MessagingException {
        configureFromEnvironment();
        if (username == null || username.trim().isEmpty() || password == null || password.trim().isEmpty()) {
            throw new MessagingException("Chưa cấu hình gửi thư trong phần mềm.");
        }

        Properties prop = new Properties();
        prop.put("mail.smtp.host", SMTP_HOST);
        prop.put("mail.smtp.port", SMTP_PORT);
        prop.put("mail.smtp.auth", "true");
        prop.put("mail.smtp.starttls.enable", "true");

        Session session = Session.getInstance(prop, new javax.mail.Authenticator() {
            @Override
            protected PasswordAuthentication getPasswordAuthentication() {
                return new PasswordAuthentication(username, password);
            }
        });

        Message message = new MimeMessage(session);
        message.setFrom(new InternetAddress(username));
        message.setRecipients(Message.RecipientType.TO, InternetAddress.parse(recipientEmail));
        message.setSubject("[LeViTiM Hotel] Mã xác nhận bàn giao ca");

        String htmlContent = "<div style='font-family: Arial, sans-serif; max-width: 600px; margin: auto; border: 1px solid #ddd; border-radius: 10px; padding: 20px;'>"
                + "<h2 style='color: #0066FF; text-align: center;'>LeViTiM Hotel</h2>"
                + "<p>Xin chào,</p>"
                + "<p>Bạn là lễ tân ca sau. Vui lòng dùng mã dưới đây để xác nhận bàn giao ca.</p>"
                + "<h1 style='background: #f1f5f9; padding: 15px; text-align: center; border-radius: 5px; color: #4e32d6; letter-spacing: 5px;'><b>" + otpCode + "</b></h1>"
                + "<p style='color: red;'><i>Mã chỉ có hiệu lực trong 1 phút. Không chia sẻ mã này cho người khác.</i></p>"
                + "<hr>"
                + "<p style='font-size: 12px; color: #94a3b8; text-align: center;'>&copy; LeViTiM Hotel</p>"
                + "</div>";

        message.setContent(htmlContent, "text/html; charset=utf-8");
        Transport.send(message);
    }
}


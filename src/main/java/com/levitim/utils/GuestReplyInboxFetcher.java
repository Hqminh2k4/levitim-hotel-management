package com.levitim.utils;

import com.levitim.config.EnvReader;
import com.levitim.dto.GuestDTO.GuestReplyMailRow;

import javax.mail.FetchProfile;
import javax.mail.Folder;
import javax.mail.Message;
import javax.mail.MessagingException;
import javax.mail.Multipart;
import javax.mail.Part;
import javax.mail.Session;
import javax.mail.Store;
import javax.mail.internet.MimeUtility;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Properties;

/**
 * Đọc hộp thư IMAP (Gmail App Password) để tìm thư có đính kèm .xlsx — cùng tài khoản với SMTP.
 * Thư mục: {@code mail.imap.folder} trong .env (mặc định {@code INBOX}).
 */
public final class GuestReplyInboxFetcher {

    private static final String IMAPS_HOST = "imap.gmail.com";
    private static final int IMAPS_PORT = 993;

    private static final DateTimeFormatter DT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")
            .withZone(ZoneId.systemDefault());

    private GuestReplyInboxFetcher() {
    }

    public static String imapFolderName() {
        return EnvReader.get("mail.imap.folder", "INBOX").trim();
    }

    /**
     * Quét {@code scanLastMessages} thư mới nhất trong thư mục; chỉ trả thư có ít nhất một .xlsx (đọc nội dung để kiểm tra).
     */
    public static List<GuestReplyMailRow> listRecentMessagesWithXlsx(int scanLastMessages) throws MessagingException {
        EmailUtils.MailSessionCredentials cred = EmailUtils.requireMailCredentials();
        int n = Math.max(1, Math.min(scanLastMessages, 200));
        Properties props = new Properties();
        props.put("mail.store.protocol", "imaps");
        props.put("mail.imaps.host", IMAPS_HOST);
        props.put("mail.imaps.port", String.valueOf(IMAPS_PORT));
        props.put("mail.imaps.ssl.enable", "true");
        props.put("mail.imap.ssl.enable", "true");
        props.put("mail.imaps.connectiontimeout", "20000");
        props.put("mail.imaps.timeout", "20000");

        Session session = Session.getInstance(props);
        Store store = session.getStore("imaps");
        try {
            store.connect(IMAPS_HOST, cred.username(), cred.password());
            String folderName = imapFolderName();
            Folder folder = store.getFolder(folderName);
            if (!folder.exists()) {
                throw new MessagingException(
                        "Không tìm thấy thư mục IMAP «" + folderName + "». Kiểm tra mail.imap.folder trong .env (vd. INBOX hoặc tên nhãn Gmail)."
                );
            }
            folder.open(Folder.READ_ONLY);
            try {
                int total = folder.getMessageCount();
                if (total <= 0) {
                    return List.of();
                }
                int from = Math.max(1, total - n + 1);
                Message[] msgs = folder.getMessages(from, total);
                FetchProfile fp = new FetchProfile();
                fp.add(FetchProfile.Item.ENVELOPE);
                folder.fetch(msgs, fp);

                List<GuestReplyMailRow> out = new ArrayList<>();
                for (int i = msgs.length - 1; i >= 0; i--) {
                    Message m = msgs[i];
                    try {
                        List<String> xlsxNames = listXlsxAttachmentNames(m);
                        if (xlsxNames.isEmpty()) {
                            continue;
                        }
                        String subj = m.getSubject() != null ? m.getSubject() : "(Không tiêu đề)";
                        if (!isExpectedReplySubject(subj)) {
                            continue;
                        }
                        String fromDisp = formatFrom(m);
                        Date rd = m.getReceivedDate() != null ? m.getReceivedDate() : m.getSentDate();
                        String when = rd != null ? DT.format(Instant.ofEpochMilli(rd.getTime())) : "—";
                        String summary = String.join(", ", xlsxNames);
                        out.add(new GuestReplyMailRow(m.getMessageNumber(), subj, fromDisp, when, summary));
                    } catch (Exception ignored) {
                        // bỏ qua thư lỗi cấu trúc
                    }
                }
                return out;
            } finally {
                folder.close(false);
            }
        } finally {
            store.close();
        }
    }

    /**
     * Mở lại thư mục, lấy thư theo {@code messageNumber}, trích file .xlsx đầu tiên ra file tạm.
     */
    public static Path extractFirstXlsxToTemp(int messageNumber) throws Exception {
        EmailUtils.MailSessionCredentials cred = EmailUtils.requireMailCredentials();
        Properties props = new Properties();
        props.put("mail.store.protocol", "imaps");
        props.put("mail.imaps.host", IMAPS_HOST);
        props.put("mail.imaps.port", String.valueOf(IMAPS_PORT));
        props.put("mail.imaps.ssl.enable", "true");
        props.put("mail.imaps.connectiontimeout", "20000");
        props.put("mail.imaps.timeout", "20000");

        Session session = Session.getInstance(props);
        Store store = session.getStore("imaps");
        try {
            store.connect(IMAPS_HOST, cred.username(), cred.password());
            Folder folder = store.getFolder(imapFolderName());
            folder.open(Folder.READ_ONLY);
            try {
                Message m = folder.getMessage(messageNumber);
                Path tmp = Files.createTempFile("levitim_mail_xlsx_", ".xlsx");
                Path extracted = extractFirstXlsxFromMessage(m, tmp);
                if (extracted == null) {
                    Files.deleteIfExists(tmp);
                    throw new MessagingException("Thư không còn file .xlsx đính kèm hoặc không đọc được.");
                }
                return extracted;
            } finally {
                folder.close(false);
            }
        } finally {
            store.close();
        }
    }

    private static String formatFrom(Message m) throws MessagingException {
        if (m.getFrom() != null && m.getFrom().length > 0) {
            return m.getFrom()[0].toString();
        }
        return "—";
    }

    private static List<String> listXlsxAttachmentNames(Message m) throws Exception {
        List<String> names = new ArrayList<>();
        collectXlsxFileNames(m.getContent(), names);
        return names;
    }

    private static void collectXlsxFileNames(Object content, List<String> names) throws Exception {
        if (content instanceof Multipart mp) {
            for (int i = 0; i < mp.getCount(); i++) {
                collectXlsxFileNames(mp.getBodyPart(i), names);
            }
            return;
        }
        if (content instanceof Part p) {
            if (p.isMimeType("multipart/*")) {
                collectXlsxFileNames(p.getContent(), names);
                return;
            }
            String fn = p.getFileName();
            if (fn != null && isXlsxFileName(MimeUtility.decodeText(fn))) {
                names.add(MimeUtility.decodeText(fn));
            }
        }
    }

    private static Path extractFirstXlsxFromMessage(Message m, Path preferredPath) throws Exception {
        return extractFirstXlsxFromContent(m.getContent(), preferredPath);
    }

    private static Path extractFirstXlsxFromContent(Object content, Path preferredPath) throws Exception {
        if (content instanceof Multipart mp) {
            for (int i = 0; i < mp.getCount(); i++) {
                Path p = extractFirstXlsxFromContent(mp.getBodyPart(i), preferredPath);
                if (p != null) {
                    return p;
                }
            }
            return null;
        }
        if (content instanceof Part p) {
            if (p.isMimeType("multipart/*")) {
                return extractFirstXlsxFromContent(p.getContent(), preferredPath);
            }
            String fn = p.getFileName();
            if (fn != null && isXlsxFileName(MimeUtility.decodeText(fn))) {
                try (InputStream in = p.getInputStream()) {
                    Files.copy(in, preferredPath, StandardCopyOption.REPLACE_EXISTING);
                }
                return preferredPath;
            }
        }
        return null;
    }

    private static boolean isXlsxFileName(String fn) {
        if (fn == null) {
            return false;
        }
        return fn.toLowerCase(Locale.ROOT).endsWith(".xlsx");
    }

    private static boolean isExpectedReplySubject(String subject) {
        if (subject == null) {
            return false;
        }
        String s = subject.trim();
        String prefix = GuestImportInstructionDocxUtil.REPLY_SUBJECT_PREFIX;
        if (!s.regionMatches(true, 0, prefix, 0, prefix.length())) {
            return false;
        }
        String suffix = s.substring(prefix.length()).trim();
        return !suffix.isBlank() && suffix.matches("[A-Za-z0-9_-]+");
    }
}

package com.levitim.controller.customer;

import com.levitim.controller.shell.MainShellController;
import com.levitim.dto.customer.GuestExcelImportOutcome;
import com.levitim.dto.GuestDTO.GuestReplyMailRow;
import javafx.scene.Node;
import com.levitim.entities.Guest;
import com.levitim.services.ServiceException;
import com.levitim.services.impl.GuestService;
import com.levitim.services.interfaces.IGuestService;
import com.levitim.utils.ModalUtils;
import com.levitim.utils.BookingGuestPickerContext;
import com.levitim.utils.EmailUtils;
import com.levitim.utils.GuestExcelTemplateUtil;
import com.levitim.utils.GuestImportInstructionDocxUtil;
import com.levitim.utils.GuestReplyInboxFetcher;
import com.levitim.utils.PersonalInfoValidator;
import javafx.application.Platform;
import javafx.beans.binding.Bindings;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.SelectionMode;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Window;

import java.awt.Desktop;
import java.io.File;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;

import javax.mail.MessagingException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class CustomerListController {

    private static final int LIMIT = 300;
    private final IGuestService guestService = new GuestService();

    @FXML
    private TextField txtSearch;
    @FXML
    private TableView<Guest> tableGuests;
    @FXML
    private TableColumn<Guest, String> colName;
    @FXML
    private TableColumn<Guest, String> colCccd;
    @FXML
    private TableColumn<Guest, String> colPhone;
    @FXML
    private TableColumn<Guest, String> colNat;
    @FXML
    private TableColumn<Guest, String> colGender;
    @FXML
    private TableColumn<Guest, Guest> colActions;
    @FXML
    private HBox pickerBanner;
    @FXML
    private Button btnSendToBooking;
    @FXML
    private StackPane modalOverlay;
    @FXML
    private StackPane sendTemplateOverlay;
    @FXML
    private StackPane sendTemplateSuccessOverlay;
    @FXML
    private Label lblSendTemplateSuccessSummary;
    @FXML
    private TextField txtSendReservationId;
    @FXML
    private TextField txtSendEmail;
    @FXML
    private Label lblModalTitle;
    @FXML
    private TextField txtFullName;
    @FXML
    private TextField txtCccd;
    @FXML
    private TextField txtPassport;
    @FXML
    private TextField txtPhone;
    @FXML
    private TextField txtEmail;
    @FXML
    private TextField txtAddress;
    @FXML
    private TextField txtNationality;
    @FXML
    private ComboBox<String> cbGender;
    @FXML
    private DatePicker dpDob;

    private final ObservableList<Guest> data = FXCollections.observableArrayList();
    /** null = đang thêm mới */
    private String editingGuestId;

    @FXML
    public void initialize() {
        if (modalOverlay != null) {
            modalOverlay.managedProperty().bind(modalOverlay.visibleProperty());
        }
        if (sendTemplateOverlay != null) {
            sendTemplateOverlay.managedProperty().bind(sendTemplateOverlay.visibleProperty());
        }
        if (sendTemplateSuccessOverlay != null) {
            sendTemplateSuccessOverlay.managedProperty().bind(sendTemplateSuccessOverlay.visibleProperty());
        }
        if (cbGender != null) {
            cbGender.getItems().setAll("Không ghi", "Nam", "Nữ");
            cbGender.getSelectionModel().selectFirst();
        }
        colName.setCellValueFactory(new PropertyValueFactory<>("fullName"));
        colCccd.setCellValueFactory(new PropertyValueFactory<>("identityCard"));
        colPhone.setCellValueFactory(new PropertyValueFactory<>("phone"));
        colNat.setCellValueFactory(new PropertyValueFactory<>("nationality"));
        colGender.setCellValueFactory(cf -> {
            Guest g = cf.getValue();
            if (g == null || g.getGender() == null) {
                return new SimpleStringProperty("—");
            }
            return new SimpleStringProperty(Boolean.TRUE.equals(g.getGender()) ? "Nam" : "Nữ");
        });
        colActions.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue()));
        colActions.setCellFactory(col -> new TableCell<>() {
            private final Button btnEdit = new Button("Sửa");
            private final HBox box = new HBox(8, btnEdit);

            {
                box.setAlignment(Pos.CENTER_LEFT);
                btnEdit.getStyleClass().setAll("guest-row-edit-btn");
                btnEdit.setOnAction(e -> {
                    Guest g = getItem();
                    openEdit(g);
                });
            }

            @Override
            protected void updateItem(Guest item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                } else {
                    setGraphic(box);
                }
            }
        });
        tableGuests.setItems(data);
        tableGuests.getSelectionModel().setSelectionMode(SelectionMode.MULTIPLE);
        tableGuests.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        refreshGuestPickBanner();
        reload("", List.of());
    }

    public void refreshGuestPickBanner() {
        boolean on = BookingGuestPickerContext.isPicking();
        if (pickerBanner != null) {
            pickerBanner.setVisible(on);
            pickerBanner.setManaged(on);
        }
        if (btnSendToBooking != null) {
            btnSendToBooking.setVisible(on);
            btnSendToBooking.setManaged(on);
        }
    }

    @FXML
    public void handleOpenSendGuestTemplate(ActionEvent event) {
        if (txtSendReservationId != null) {
            txtSendReservationId.clear();
        }
        if (txtSendEmail != null) {
            txtSendEmail.clear();
        }
        if (sendTemplateOverlay != null) {
            sendTemplateOverlay.setVisible(true);
        }
    }

    @FXML
    public void handleCloseSendTemplate(ActionEvent event) {
        if (sendTemplateOverlay != null) {
            sendTemplateOverlay.setVisible(false);
        }
    }

    @FXML
    public void handleCloseSendTemplateSuccess(ActionEvent event) {
        if (sendTemplateSuccessOverlay != null) {
            sendTemplateSuccessOverlay.setVisible(false);
        }
    }

    @FXML
    public void handleConfirmSendGuestTemplate(ActionEvent event) {
        Window ow = ownerWindow();
        String rid = txtSendReservationId != null ? txtSendReservationId.getText().trim() : "";
        String em = txtSendEmail != null ? txtSendEmail.getText().trim() : "";
        if (rid.isBlank()) {
            ModalUtils.showError(ow, "Gửi tệp mẫu", "Thiếu mã phiếu", "Vui lòng nhập mã phiếu đặt phòng.", null);
            return;
        }
        if (em.isBlank() || !em.matches("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")) {
            ModalUtils.showError(ow, "Gửi tệp mẫu", "Thư điện tử chưa hợp lệ", "Nhập đúng địa chỉ thư điện tử của khách đại diện.", null);
            return;
        }
        try {
            if (!guestService.reservationExists(rid)) {
                ModalUtils.showError(ow, "Gửi tệp mẫu", "Không có phiếu", "Mã phiếu «" + rid + "» không tồn tại trong hệ thống.", null);
                return;
            }
        } catch (ServiceException e) {
            ModalUtils.showError(ow, "Gửi tệp mẫu", "Lỗi hệ thống", "Không kiểm tra được phiếu đặt phòng.", null);
            return;
        }
        String safeRid = rid.replaceAll("[^A-Za-z0-9_-]+", "_");
        final String attachXlsxName = "mau_khai_bao_khach_" + safeRid + ".xlsx";

        Path xlsxTmp = null;
        Path docTmp = null;
        try {
            xlsxTmp = Files.createTempFile("levitim_kh_", ".xlsx");
            docTmp = Files.createTempFile("levitim_kh_huongdan_", ".docx");
            GuestExcelTemplateUtil.writeDataOnlyTemplateXlsx(Files.newOutputStream(xlsxTmp), rid);
            GuestImportInstructionDocxUtil.writeInstructionDocx(Files.newOutputStream(docTmp), rid);
        } catch (Exception ex) {
            deleteTempQuiet(xlsxTmp);
            deleteTempQuiet(docTmp);
            ModalUtils.showError(ow, "Gửi tệp mẫu", "Không tạo được tệp tạm", ex.getMessage(), null);
            return;
        }

        final String subject = "Phiếu khai báo khách đoàn — Khách sạn LeViTiM";
        final String replySubject = GuestImportInstructionDocxUtil.replySubjectLine(rid);
        final String plainBody =
                "Đính kèm 2 file:\n\n"
                        + "• File Word (.docx): hướng dẫn quy ước; có khung «Sao chép tiêu đề thư» để copy dán vào Subject khi gửi lại Excel. "
                        + "Nên mở và đọc Word trước khi điền Excel.\n\n"
                        + "• File Excel (.xlsx): chỉ bảng nhập liệu và dòng «"
                        + GuestExcelTemplateUtil.META_RESERVATION_LABEL
                        + "». Mỗi khách một dòng dưới tiêu đề màu xanh.\n\n"
                        + "Mã phiếu đặt phòng: " + rid + ".\n"
                        + "BẮT BUỘC khi gửi lại: đặt đúng Subject là «" + replySubject + "».\n\n"
                        + "—\nLeViTiM Hotel";

        final Path xlsxPathFinal = xlsxTmp;
        final Path docPathFinal = docTmp;
        try {
            EmailUtils.sendEmailWithAttachments(
                    em,
                    subject,
                    plainBody,
                    List.of(docPathFinal, xlsxPathFinal),
                    List.of("LeViTiM_HuongDanNhapLieu.docx", attachXlsxName)
            );
            deleteTempQuiet(xlsxPathFinal);
            deleteTempQuiet(docPathFinal);
            if (sendTemplateOverlay != null) {
                sendTemplateOverlay.setVisible(false);
            }
            if (lblSendTemplateSuccessSummary != null) {
                lblSendTemplateSuccessSummary.setText(
                        "Thư đã gửi tới «" + em + "» với 2 tệp đính kèm. "
                                + "Không lưu bản sao trên máy khách sạn."
                );
            }
            if (sendTemplateSuccessOverlay != null) {
                sendTemplateSuccessOverlay.setVisible(true);
            }
            return;
        } catch (MessagingException smtpEx) {
            String detail = smtpEx.getMessage() != null ? smtpEx.getMessage() : smtpEx.getClass().getSimpleName();
            boolean noSmtpConfig = detail.contains("Chưa cấu hình gửi thư")
                    || detail.contains("Chưa cấu hình SMTP")
                    || detail.contains("Configure mail.username")
                    || detail.contains("mail.username");
            if (!noSmtpConfig) {
                deleteTempQuiet(xlsxPathFinal);
                deleteTempQuiet(docPathFinal);
                if (sendTemplateOverlay != null) {
                    sendTemplateOverlay.setVisible(false);
                }
                ModalUtils.showError(
                        ow,
                        "Gửi tệp mẫu",
                        "Không gửi được thư",
                        detail,
                        null
                );
                return;
            }
        } catch (java.io.IOException ioEx) {
            deleteTempQuiet(xlsxPathFinal);
            deleteTempQuiet(docPathFinal);
            if (sendTemplateOverlay != null) {
                sendTemplateOverlay.setVisible(false);
            }
            ModalUtils.showError(
                    ow,
                    "Gửi tệp mẫu",
                    "Không đọc được tệp để gửi",
                    ioEx.getMessage() != null ? ioEx.getMessage() : "Lỗi I/O",
                    null
            );
            return;
        }

        xlsxPathFinal.toFile().deleteOnExit();
        docPathFinal.toFile().deleteOnExit();

        boolean openedMail = false;
        try {
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.MAIL)) {
                String subj = URLEncoder.encode(subject, StandardCharsets.UTF_8).replace("+", "%20");
                String body = URLEncoder.encode(plainBody, StandardCharsets.UTF_8).replace("+", "%20");
                URI mailto = URI.create("mailto:" + em + "?subject=" + subj + "&body=" + body);
                Desktop.getDesktop().mail(mailto);
                openedMail = true;
            }
        } catch (Exception ignored) {
        }
        if (sendTemplateOverlay != null) {
            sendTemplateOverlay.setVisible(false);
        }
        if (openedMail) {
            ModalUtils.showWarning(
                    ow,
                    "Gửi tệp mẫu",
                    "Chưa cấu hình gửi mail tự động",
                    "Chưa gửi tự động được. Phần mềm đã mở hộp thư để gửi thủ công.\n\n"
                            + "Vui lòng đính kèm 2 tệp tạm này trước khi gửi:\n"
                            + docPathFinal.toAbsolutePath() + "\n"
                            + xlsxPathFinal.toAbsolutePath(),
                    null
            );
        } else {
            deleteTempQuiet(xlsxPathFinal);
            deleteTempQuiet(docPathFinal);
            ModalUtils.showWarning(
                    ow,
                    "Gửi tệp mẫu",
                    "Chưa gửi được thư",
                    "Không mở được hộp thư để gửi thủ công. Vui lòng kiểm tra cấu hình gửi thư của phần mềm.",
                    null
            );
        }
    }

    private static void deleteTempQuiet(Path path) {
        if (path == null) {
            return;
        }
        try {
            Files.deleteIfExists(path);
        } catch (IOException ignored) {
        }
    }

    private void runGuestExcelImport(Path filePath, Window ow) {
        try {
            GuestExcelImportOutcome outcome = guestService.importGuestsFromReservationExcel(filePath);
            String keyword = txtSearch != null ? txtSearch.getText() : "";
            reload(keyword, List.of());

            if (outcome.dataRowsInFile() == 0) {
                ModalUtils.showWarning(
                        ow,
                        "Nhập từ Excel",
                        "Không có dữ liệu khách",
                        "Trong file không có dòng nào bên dưới tiêu đề bảng (màu xanh), hoặc các dòng đang trống.",
                        null
                );
                return;
            }

            String summary = "Phiếu «" + outcome.reservationId() + "»: "
                    + outcome.guestDetailsAdded() + " liên kết khách–phiếu (GuestDetail mới), "
                    + outcome.guestsInserted() + " khách mới, "
                    + outcome.guestsUpdated() + " khách đã cập nhật theo CCCD.";
            if (outcome.rowsInvalid() > 0) {
                summary += " Có " + outcome.rowsInvalid() + " dòng trong file chưa đạt định dạng.";
            }
            if (outcome.rowsFailed() > 0) {
                summary += " Có " + outcome.rowsFailed() + " dòng không lưu được (trùng SĐT/CCCD với bản ghi khác, hoặc lỗi CSDL).";
            }

            if (outcome.rowsInvalid() == 0 && outcome.rowsFailed() == 0
                    && (outcome.guestDetailsAdded() > 0 || outcome.guestsInserted() > 0 || outcome.guestsUpdated() > 0)) {
                ModalUtils.showInfo(ow, "Nhập từ Excel", "Hoàn tất", summary, null);
            } else if (outcome.guestDetailsAdded() > 0 || outcome.guestsInserted() > 0 || outcome.guestsUpdated() > 0) {
                ModalUtils.showWarning(ow, "Nhập từ Excel", "Nhập xong một phần", summary, null);
            } else {
                ModalUtils.showError(ow, "Nhập từ Excel", "Chưa ghi được dữ liệu", summary, null);
            }
        } catch (ServiceException ex) {
            ModalUtils.showError(ow, "Nhập từ Excel", "Không nhập được", ex.getMessage(), null);
        } catch (IllegalArgumentException ex) {
            ModalUtils.showError(ow, "Nhập từ Excel", "File chưa đúng", ex.getMessage(), null);
        } catch (Exception ex) {
            ModalUtils.showError(
                    ow,
                    "Nhập từ Excel",
                    "Không đọc được file",
                    "File có thể bị hỏng hoặc không đúng mẫu .xlsx. Hãy dùng «Gửi Excel mẫu» rồi thử lại.",
                    null
            );
        }
    }

    private void handleImportGuestsExcelFromLocalFile() {
        FileChooser fc = new FileChooser();
        fc.setTitle("Chọn file Excel khách đã gửi lại (.xlsx có mã phiếu)");
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("Excel (*.xlsx)", "*.xlsx"));
        if (tableGuests == null || tableGuests.getScene() == null || tableGuests.getScene().getWindow() == null) {
            return;
        }
        File file = fc.showOpenDialog(tableGuests.getScene().getWindow());
        if (file == null) {
            return;
        }
        runGuestExcelImport(file.toPath(), ownerWindow());
    }

    private void openGuestExcelImportDialog() {
        Window ow = ownerWindow();
        if (ow == null) {
            return;
        }

        Dialog<Void> dialog = new Dialog<>();
        dialog.initOwner(ow);
        dialog.setTitle("Nhập tệp khách gửi");
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        ModalUtils.applyStylesheet(dialog.getDialogPane());
        dialog.getDialogPane().getStyleClass().add("app-alert-prompt");
        dialog.setResizable(true);

        Label hint = new Label(
                "Chọn thư phản hồi của khách trong thư mục «"
                        + GuestReplyInboxFetcher.imapFolderName()
                        + "».\n"
                        + "Danh sách chỉ hiển thị thư đúng mã phiếu đặt phòng."
        );
        hint.setWrapText(true);
        hint.setStyle("-fx-text-fill: #475569; -fx-font-size: 13px;");
        Label status = new Label("Đang tải danh sách thư…");
        status.setStyle("-fx-text-fill: #0f172a; -fx-font-weight: 700;");

        TableView<GuestReplyMailRow> table = new TableView<>();
        TableColumn<GuestReplyMailRow, String> colSubj = new TableColumn<>("Tiêu đề");
        colSubj.setPrefWidth(260);
        colSubj.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().subject()));
        TableColumn<GuestReplyMailRow, String> colFrom = new TableColumn<>("Người gửi");
        colFrom.setPrefWidth(200);
        colFrom.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().fromDisplay()));
        TableColumn<GuestReplyMailRow, String> colWhen = new TableColumn<>("Nhận");
        colWhen.setPrefWidth(130);
        colWhen.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().receivedAtDisplay()));
        TableColumn<GuestReplyMailRow, String> colXlsx = new TableColumn<>("File .xlsx");
        colXlsx.setPrefWidth(180);
        colXlsx.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().xlsxAttachmentSummary()));
        table.getColumns().add(colSubj);
        table.getColumns().add(colFrom);
        table.getColumns().add(colWhen);
        table.getColumns().add(colXlsx);

        Button btnReload = new Button("Tải lại");
        btnReload.getStyleClass().add("secondary-button");
        Button btnImport = new Button("Nhập từ thư đã chọn");
        btnImport.getStyleClass().add("primary-button");
        Button btnLocal = new Button("Chọn file trên máy…");
        btnLocal.getStyleClass().add("secondary-button");

        SimpleBooleanProperty extracting = new SimpleBooleanProperty(false);
        btnImport.disableProperty().bind(
                Bindings.or(
                        Bindings.createBooleanBinding(
                                () -> table.getSelectionModel().getSelectedItem() == null,
                                table.getSelectionModel().selectedItemProperty()
                        ),
                        extracting
                )
        );

        HBox actions = new HBox(10, btnReload, btnImport, btnLocal);
        actions.setAlignment(Pos.CENTER_LEFT);

        VBox root = new VBox(12, hint, status, table, actions);
        VBox.setVgrow(table, Priority.ALWAYS);
        root.setPrefWidth(760);
        root.setPrefHeight(420);
        root.setStyle("-fx-padding: 20; -fx-background-color: white;");
        dialog.getDialogPane().setContent(root);

        dialog.initStyle(javafx.stage.StageStyle.TRANSPARENT);
        dialog.setOnShown(e -> {
            if (dialog.getDialogPane().getScene() != null) {
                dialog.getDialogPane().getScene().setFill(javafx.scene.paint.Color.TRANSPARENT);
            }
            Node cancel = dialog.getDialogPane().lookupButton(ButtonType.CLOSE);
            if (cancel instanceof javafx.scene.control.Button b && !b.getStyleClass().contains("cancel-button")) {
                b.getStyleClass().add("cancel-button");
            }
        });

        Runnable loadMails = () -> {
            Platform.runLater(() -> {
                status.setText("Đang tải…");
                btnReload.setDisable(true);
            });
            try {
                List<GuestReplyMailRow> rows = GuestReplyInboxFetcher.listRecentMessagesWithXlsx(80);
                Platform.runLater(() -> {
                    table.setItems(FXCollections.observableArrayList(rows));
                    if (rows.isEmpty()) {
                        status.setText(
                                "Không thấy thư có .xlsx trong 80 thư gần nhất của «"
                                        + GuestReplyInboxFetcher.imapFolderName()
                                        + "» thỏa Subject mẫu «" + GuestImportInstructionDocxUtil.REPLY_SUBJECT_PREFIX + "<MaPhieu>». "
                                        + "Bật IMAP trên Gmail hoặc thử «Tải lại» / chọn file trên máy."
                        );
                    } else {
                        status.setText(
                                "Tìm thấy " + rows.size()
                                        + " thư có .xlsx — chọn một dòng rồi «Nhập từ thư đã chọn»."
                        );
                    }
                    btnReload.setDisable(false);
                });
            } catch (Exception ex) {
                Platform.runLater(() -> {
                    status.setText("Không đọc được hộp thư.");
                    btnReload.setDisable(false);
                    ModalUtils.showError(
                            ow,
                            "Hộp thư IMAP",
                            "Không tải được danh sách",
                            ex.getMessage() != null ? ex.getMessage() : ex.toString(),
                            null
                    );
                });
            }
        };

        btnReload.setOnAction(e -> new Thread(loadMails, "levitim-imap-list").start());

        btnImport.setOnAction(e -> {
            GuestReplyMailRow row = table.getSelectionModel().getSelectedItem();
            if (row == null) {
                return;
            }
            extracting.set(true);
            new Thread(() -> {
                try {
                    Path temp = GuestReplyInboxFetcher.extractFirstXlsxToTemp(row.messageNumber());
                    Platform.runLater(() -> {
                        try {
                            runGuestExcelImport(temp, ow);
                        } finally {
                            deleteTempQuiet(temp);
                            extracting.set(false);
                            dialog.close();
                        }
                    });
                } catch (Exception ex) {
                    Platform.runLater(() -> {
                        extracting.set(false);
                        ModalUtils.showError(
                                ow,
                                "Hộp thư IMAP",
                                "Không tải được file .xlsx",
                                ex.getMessage() != null ? ex.getMessage() : ex.toString(),
                                null
                        );
                    });
                }
            }, "levitim-imap-extract").start();
        });

        btnLocal.setOnAction(e -> {
            dialog.close();
            handleImportGuestsExcelFromLocalFile();
        });

        new Thread(loadMails, "levitim-imap-list").start();
        dialog.showAndWait();
    }

    @FXML
    public void handleImportGuestsExcel(ActionEvent event) {
        if (tableGuests == null || tableGuests.getScene() == null || tableGuests.getScene().getWindow() == null) {
            return;
        }
        openGuestExcelImportDialog();
    }

    @FXML
    public void handleSendGuestsToBooking(ActionEvent event) {
        if (!BookingGuestPickerContext.isPicking()) {
            ModalUtils.showInfo(
                    ownerWindow(),
                    "Khách hàng",
                    null,
                    "Chức năng này chỉ dùng khi mở từ form đặt phòng (nút Thêm mới KH).",
                    null
            );
            return;
        }
        ObservableList<Guest> sel = tableGuests.getSelectionModel().getSelectedItems();
        if (sel == null || sel.isEmpty()) {
            ModalUtils.showError(
                    ownerWindow(),
                    "Chọn khách",
                    "Chưa chọn khách",
                    "Hãy chọn ít nhất một dòng trong bảng (giữ Ctrl hoặc Shift để chọn nhiều dòng).",
                    null
            );
            return;
        }
        List<Guest> copy = new ArrayList<>(sel);
        BookingGuestPickerContext.complete(copy);
        MainShellController shell = MainShellController.getInstance();
        if (shell != null) {
            shell.returnToBookingAfterGuestSelection();
        }
    }

    @FXML
    public void handleAddGuest(ActionEvent event) {
        openNew();
    }

    @FXML
    public void handleSearch(ActionEvent event) {
        String q = txtSearch != null ? txtSearch.getText() : "";
        reload(q);
    }

    @FXML
    public void handleReload(ActionEvent event) {
        if (txtSearch != null) {
            txtSearch.clear();
        }
        reload("", List.of());
    }

    @FXML
    public void handleCloseModal(ActionEvent event) {
        closeModal();
    }

    @FXML
    public void handleSaveGuest(ActionEvent event) {
        String identityError = PersonalInfoValidator.validateGuestIdentityChoice(
                txtCccd != null ? txtCccd.getText() : null,
                txtPassport != null ? txtPassport.getText() : null
        );
        if (identityError != null) {
            ModalUtils.showError(ownerWindow(), "Khách hàng", "Định danh chưa hợp lệ", identityError, null);
            return;
        }
        Guest g = new Guest();
        boolean isNew = editingGuestId == null;
        if (!isNew) {
            g.setGuestId(editingGuestId);
        }
        g.setFullName(txtFullName != null ? txtFullName.getText() : null);
        g.setIdentityCard(PersonalInfoValidator.chooseGuestIdentity(
                txtCccd != null ? txtCccd.getText() : null,
                txtPassport != null ? txtPassport.getText() : null
        ));
        g.setPhone(txtPhone != null ? txtPhone.getText() : null);
        g.setEmail(txtEmail != null && !txtEmail.getText().isBlank() ? txtEmail.getText() : null);
        g.setGuestAddress(txtAddress != null && !txtAddress.getText().isBlank() ? txtAddress.getText() : null);
        String nat = txtNationality != null ? txtNationality.getText() : null;
        g.setNationality(nat != null && !nat.isBlank() ? nat.trim() : "Vietnam");
        String gsel = cbGender != null ? cbGender.getValue() : null;
        if ("Nam".equals(gsel)) {
            g.setGender(true);
        } else if ("Nữ".equals(gsel)) {
            g.setGender(false);
        } else {
            g.setGender(null);
        }
        LocalDate d = dpDob != null ? dpDob.getValue() : null;
        g.setDateOfBirth(d != null ? d.atStartOfDay() : null);
        try {
            guestService.saveGuest(g, isNew);
            closeModal();
            List<String> newFirst = isNew && g.getGuestId() != null && !g.getGuestId().isBlank()
                    ? List.of(g.getGuestId())
                    : List.of();
            reload(txtSearch != null ? txtSearch.getText() : "", newFirst);
            if (isNew) {
                ModalUtils.showInfo(
                        ownerWindow(),
                        "Khách hàng",
                        "Đã thêm khách",
                        "Thông tin đã được lưu. Khách mới hiển thị ở đầu danh sách.",
                        null
                );
            } else {
                ModalUtils.showInfo(
                        ownerWindow(),
                        "Khách hàng",
                        "Đã cập nhật",
                        "Thông tin khách đã được lưu.",
                        null
                );
            }
        } catch (ServiceException ex) {
            ModalUtils.showError(
                    ownerWindow(),
                    "Khách hàng",
                    "Chưa lưu được",
                    ex.getMessage(),
                    null
            );
        }
    }

    private void openNew() {
        editingGuestId = null;
        if (lblModalTitle != null) {
            lblModalTitle.setText("Thêm khách");
        }
        clearForm();
        showModal(true);
    }

    private void openEdit(Guest g) {
        if (g == null) {
            return;
        }
        editingGuestId = g.getGuestId();
        if (lblModalTitle != null) {
            lblModalTitle.setText("Sửa khách");
        }
        if (txtFullName != null) {
            txtFullName.setText(g.getFullName());
        }
        if (txtCccd != null) {
            txtCccd.clear();
        }
        if (txtPassport != null) {
            txtPassport.clear();
        }
        String identity = g.getIdentityCard();
        if (PersonalInfoValidator.isVietnamCccd(identity)) {
            if (txtCccd != null) {
                txtCccd.setText(identity);
            }
        } else if (txtPassport != null) {
            txtPassport.setText(identity != null ? identity : "");
        }
        if (txtPhone != null) {
            txtPhone.setText(g.getPhone());
        }
        if (txtEmail != null) {
            txtEmail.setText(g.getEmail() != null ? g.getEmail() : "");
        }
        if (txtAddress != null) {
            txtAddress.setText(g.getGuestAddress() != null ? g.getGuestAddress() : "");
        }
        if (txtNationality != null) {
            txtNationality.setText(g.getNationality() != null ? g.getNationality() : "");
        }
        if (g.getGender() == null) {
            cbGender.getSelectionModel().select("Không ghi");
        } else {
            cbGender.getSelectionModel().select(Boolean.TRUE.equals(g.getGender()) ? "Nam" : "Nữ");
        }
        LocalDateTime dob = g.getDateOfBirth();
        if (dpDob != null) {
            dpDob.setValue(dob != null ? dob.toLocalDate() : null);
        }
        showModal(true);
    }

    private void clearForm() {
        if (txtFullName != null) {
            txtFullName.clear();
        }
        if (txtCccd != null) {
            txtCccd.clear();
        }
        if (txtPassport != null) {
            txtPassport.clear();
        }
        if (txtPhone != null) {
            txtPhone.clear();
        }
        if (txtEmail != null) {
            txtEmail.clear();
        }
        if (txtAddress != null) {
            txtAddress.clear();
        }
        if (txtNationality != null) {
            txtNationality.clear();
        }
        if (cbGender != null) {
            cbGender.getSelectionModel().selectFirst();
        }
        if (dpDob != null) {
            dpDob.setValue(null);
        }
    }

    private void showModal(boolean v) {
        if (modalOverlay != null) {
            modalOverlay.setVisible(v);
        }
    }

    private void closeModal() {
        showModal(false);
        editingGuestId = null;
    }

    private void reload(String keyword) {
        reload(keyword, List.of());
    }

    /**
     * {@code newGuestIdsFirstInOrder}: mã khách vừa thêm (theo thứ tự), đưa lên đầu bảng sau khi tải lại từ CSDL.
     */
    private void reload(String keyword, List<String> newGuestIdsFirstInOrder) {
        try {
            List<Guest> raw = guestService.searchGuests(keyword == null ? "" : keyword, LIMIT);
            if (newGuestIdsFirstInOrder == null || newGuestIdsFirstInOrder.isEmpty()) {
                data.setAll(raw);
                return;
            }
            Map<String, Integer> rank = new HashMap<>();
            for (int i = 0; i < newGuestIdsFirstInOrder.size(); i++) {
                rank.putIfAbsent(newGuestIdsFirstInOrder.get(i), i);
            }
            List<Guest> fresh = new ArrayList<>();
            List<Guest> rest = new ArrayList<>();
            for (Guest g : raw) {
                if (rank.containsKey(g.getGuestId())) {
                    fresh.add(g);
                } else {
                    rest.add(g);
                }
            }
            fresh.sort(Comparator.comparingInt(g -> rank.getOrDefault(g.getGuestId(), 0)));
            List<Guest> merged = new ArrayList<>(fresh.size() + rest.size());
            merged.addAll(fresh);
            merged.addAll(rest);
            data.setAll(merged);
        } catch (ServiceException ex) {
            data.clear();
            ModalUtils.showError(
                    ownerWindow(),
                    "Khách hàng",
                    "Không tải được danh sách",
                    ex.getMessage(),
                    null
            );
        }
    }

    private Window ownerWindow() {
        if (tableGuests != null && tableGuests.getScene() != null && tableGuests.getScene().getWindow() != null) {
            return tableGuests.getScene().getWindow();
        }
        return null;
    }

}

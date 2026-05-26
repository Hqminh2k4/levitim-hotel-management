package com.levitim.controller.document;

import com.levitim.dto.document.DocumentDepositReceiptRow;
import com.levitim.dto.document.DocumentExpenseVoucherRow;
import com.levitim.dto.document.DocumentRefundReceiptRow;
import com.levitim.dto.document.DocumentReservationLookupRow;
import com.levitim.dto.document.DocumentRoomChangeRow;
import com.levitim.dto.document.DocumentStayExtensionRow;
import com.levitim.dto.document.DocumentSurchargeRow;
import com.levitim.entities.Invoice;
import com.levitim.entities.InvoiceDetail;
import com.levitim.services.ServiceException;
import com.levitim.services.impl.DocumentLookupService;
import com.levitim.services.impl.InvoiceCatalogService;
import com.levitim.services.impl.InvoicePdfExportService;
import com.levitim.utils.ModalUtils;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;

import java.io.File;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

/**
 * Tra cứu chứng từ: phiếu đặt phòng, thu cọc, đổi phòng, gia hạn, hoàn tiền.
 */
public class DocumentOverviewController {

    private static final DateTimeFormatter DT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final NumberFormat MONEY = NumberFormat.getNumberInstance(Locale.forLanguageTag("vi-VN"));

    private final DocumentLookupService lookupService = new DocumentLookupService();
    private final InvoiceCatalogService invoiceService = new InvoiceCatalogService();
    private final InvoicePdfExportService invoicePdfExportService = new InvoicePdfExportService();

    @FXML
    private StackPane rootStack;
    @FXML
    private ToggleGroup docTabGroup;
    @FXML
    private ToggleButton tabReservation;
    @FXML
    private ToggleButton tabDeposit;
    @FXML
    private ToggleButton tabRoomChange;
    @FXML
    private ToggleButton tabExtension;
    @FXML
    private ToggleButton tabSurcharge;
    @FXML
    private ToggleButton tabRefund;
    @FXML
    private ToggleButton tabExpense;
    @FXML
    private ToggleButton tabInvoice;
    @FXML
    private VBox panelReservation;
    @FXML
    private VBox panelDeposit;
    @FXML
    private VBox panelRoomChange;
    @FXML
    private VBox panelExtension;
    @FXML
    private VBox panelSurcharge;
    @FXML
    private VBox panelRefund;
    @FXML
    private VBox panelExpense;
    @FXML
    private VBox panelInvoice;

    @FXML
    private TextField fResId;
    @FXML
    private ComboBox<String> cbResBookingType;
    @FXML
    private ComboBox<String> cbResStatus;
    @FXML
    private DatePicker dpResFrom;
    @FXML
    private DatePicker dpResTo;
    @FXML
    private TableView<DocumentReservationLookupRow> tableRes;

    @FXML
    private TextField fDepCode;
    @FXML
    private DatePicker dpDepFrom;
    @FXML
    private DatePicker dpDepTo;
    @FXML
    private TableView<DocumentDepositReceiptRow> tableDep;

    @FXML
    private TextField fChgCode;
    @FXML
    private DatePicker dpChgFrom;
    @FXML
    private DatePicker dpChgTo;
    @FXML
    private TableView<DocumentRoomChangeRow> tableChg;

    @FXML
    private TextField fExtCode;
    @FXML
    private DatePicker dpExtFrom;
    @FXML
    private DatePicker dpExtTo;
    @FXML
    private TableView<DocumentStayExtensionRow> tableExt;

    @FXML
    private TextField fRefCode;
    @FXML
    private DatePicker dpRefFrom;
    @FXML
    private DatePicker dpRefTo;
    @FXML
    private TableView<DocumentRefundReceiptRow> tableRef;

    @FXML
    private TextField fExpCode;
    @FXML
    private ComboBox<String> cbExpStatus;
    @FXML
    private DatePicker dpExpFrom;
    @FXML
    private DatePicker dpExpTo;
    @FXML
    private TableView<DocumentExpenseVoucherRow> tableExp;

    @FXML
    private TextField fSurCode;
    @FXML
    private DatePicker dpSurFrom;
    @FXML
    private DatePicker dpSurTo;
    @FXML
    private TableView<DocumentSurchargeRow> tableSur;

    @FXML
    private TextField fInvCode;
    @FXML
    private DatePicker dpInvFrom;
    @FXML
    private DatePicker dpInvTo;
    @FXML
    private TableView<Invoice> tableInv;

    @FXML
    public void initialize() {
        if (cbResBookingType != null) {
            cbResBookingType.getItems().setAll("", "Đặt trước", "Vãng lai");
            cbResBookingType.getSelectionModel().selectFirst();
        }
        if (cbResStatus != null) {
            cbResStatus.getItems().setAll(
                    "",
                    "Chờ xử lý",
                    "Đã xác nhận",
                    "Đã nhận phòng",
                    "Đã trả phòng",
                    "Đã hủy",
                    "Vắng mặt"
            );
            cbResStatus.getSelectionModel().selectFirst();
        }
        if (cbExpStatus != null) {
            cbExpStatus.getItems().setAll("", "Đã duyệt", "Từ chối");
            cbExpStatus.getSelectionModel().selectFirst();
        }
        bindDocTabs();
        setupReservationTable();
        setupDepositTable();
        setupRoomChangeTable();
        setupExtensionTable();
        setupSurchargeTable();
        setupRefundTable();
        setupExpenseTable();
        setupInvoiceTable();
        docTabGroup.selectToggle(tabReservation);
        showPanelForSelection();
        runSearchReservation(null);
    }

    private void bindDocTabs() {
        docTabGroup.selectedToggleProperty().addListener((obs, o, n) -> {
            showPanelForSelection();
            if (n == tabReservation) {
                runSearchReservation(null);
            } else if (n == tabDeposit) {
                runSearchDeposit(null);
            } else if (n == tabRoomChange) {
                runSearchRoomChange(null);
            } else if (n == tabExtension) {
                runSearchExtension(null);
            } else if (n == tabSurcharge) {
                runSearchSurcharge(null);
            } else if (n == tabRefund) {
                runSearchRefund(null);
            } else if (n == tabExpense) {
                runSearchExpense(null);
            } else if (n == tabInvoice) {
                runSearchInvoice(null);
            }
        });
    }

    private void showPanelForSelection() {
        ToggleButton sel = (ToggleButton) docTabGroup.getSelectedToggle();
        panelReservation.setVisible(sel == tabReservation);
        panelReservation.setManaged(sel == tabReservation);
        panelDeposit.setVisible(sel == tabDeposit);
        panelDeposit.setManaged(sel == tabDeposit);
        panelRoomChange.setVisible(sel == tabRoomChange);
        panelRoomChange.setManaged(sel == tabRoomChange);
        panelExtension.setVisible(sel == tabExtension);
        panelExtension.setManaged(sel == tabExtension);
        panelSurcharge.setVisible(sel == tabSurcharge);
        panelSurcharge.setManaged(sel == tabSurcharge);
        panelRefund.setVisible(sel == tabRefund);
        panelRefund.setManaged(sel == tabRefund);
        panelExpense.setVisible(sel == tabExpense);
        panelExpense.setManaged(sel == tabExpense);
        panelInvoice.setVisible(sel == tabInvoice);
        panelInvoice.setManaged(sel == tabInvoice);
    }

    private Window owner() {
        if (rootStack != null && rootStack.getScene() != null && rootStack.getScene().getWindow() != null) {
            return rootStack.getScene().getWindow();
        }
        return null;
    }

    private static String fmtDt(LocalDateTime t) {
        return t == null ? "—" : t.format(DT);
    }

    private static String fmtMoney(BigDecimal v) {
        if (v == null) {
            return "—";
        }
        return MONEY.format(v);
    }

    private void setupReservationTable() {
        TableColumn<DocumentReservationLookupRow, String> c0 = new TableColumn<>("Mã phiếu");
        c0.setCellValueFactory(c -> new SimpleStringProperty(str(c.getValue().reservationId())));
        c0.setPrefWidth(120);
        TableColumn<DocumentReservationLookupRow, String> c1 = new TableColumn<>("Ngày đặt");
        c1.setCellValueFactory(c -> new SimpleStringProperty(fmtDt(c.getValue().bookingDate())));
        c1.setPrefWidth(130);
        TableColumn<DocumentReservationLookupRow, String> c2 = new TableColumn<>("Loại");
        c2.setCellValueFactory(c -> new SimpleStringProperty(bookingTypeVi(c.getValue().bookingType())));
        c2.setPrefWidth(90);
        TableColumn<DocumentReservationLookupRow, String> c3 = new TableColumn<>("Trạng thái");
        c3.setCellValueFactory(c -> new SimpleStringProperty(reservationStatusVi(c.getValue().statusReservation())));
        c3.setPrefWidth(100);
        TableColumn<DocumentReservationLookupRow, String> c4 = new TableColumn<>("Dự kiến vào");
        c4.setCellValueFactory(c -> new SimpleStringProperty(fmtDt(c.getValue().expectedCheckIn())));
        c4.setPrefWidth(130);
        TableColumn<DocumentReservationLookupRow, String> c5 = new TableColumn<>("Dự kiến ra");
        c5.setCellValueFactory(c -> new SimpleStringProperty(fmtDt(c.getValue().expectedCheckOut())));
        c5.setPrefWidth(130);
        TableColumn<DocumentReservationLookupRow, String> c6 = new TableColumn<>("Người lớn");
        c6.setCellValueFactory(c -> {
            Integer n = c.getValue().adultCount();
            return new SimpleStringProperty(n == null ? "—" : String.valueOf(n));
        });
        c6.setPrefWidth(72);
        TableColumn<DocumentReservationLookupRow, String> c7 = new TableColumn<>("NV");
        c7.setCellValueFactory(c -> new SimpleStringProperty(str(c.getValue().staffId())));
        c7.setPrefWidth(90);
        setColumns(tableRes, c0, c1, c2, c3, c4, c5, c6, c7);
        tableRes.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
    }

    private void setupDepositTable() {
        TableColumn<DocumentDepositReceiptRow, String> c0 = new TableColumn<>("Mã phiếu thu");
        c0.setCellValueFactory(c -> new SimpleStringProperty(str(c.getValue().receiptId())));
        TableColumn<DocumentDepositReceiptRow, String> c1 = new TableColumn<>("Mã chi tiết");
        c1.setCellValueFactory(c -> new SimpleStringProperty(str(c.getValue().reservationDetailId())));
        TableColumn<DocumentDepositReceiptRow, String> c2 = new TableColumn<>("Mã phiếu đặt");
        c2.setCellValueFactory(c -> new SimpleStringProperty(str(c.getValue().reservationId())));
        TableColumn<DocumentDepositReceiptRow, String> c3 = new TableColumn<>("Số tiền");
        c3.setCellValueFactory(c -> new SimpleStringProperty(fmtMoney(c.getValue().depositAmount())));
        TableColumn<DocumentDepositReceiptRow, String> c4 = new TableColumn<>("Thời điểm");
        c4.setCellValueFactory(c -> new SimpleStringProperty(fmtDt(c.getValue().paymentTime())));
        TableColumn<DocumentDepositReceiptRow, String> c5 = new TableColumn<>("Hình thức");
        c5.setCellValueFactory(c -> new SimpleStringProperty(str(c.getValue().paymentMethodLabel())));
        TableColumn<DocumentDepositReceiptRow, String> c6 = new TableColumn<>("NV");
        c6.setCellValueFactory(c -> new SimpleStringProperty(str(c.getValue().staffId())));
        setColumns(tableDep, c0, c1, c2, c3, c4, c5, c6);
        tableDep.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
    }

    private void setupRoomChangeTable() {
        TableColumn<DocumentRoomChangeRow, String> c0 = new TableColumn<>("Mã bản ghi");
        c0.setCellValueFactory(c -> new SimpleStringProperty(str(c.getValue().recordId())));
        TableColumn<DocumentRoomChangeRow, String> c1 = new TableColumn<>("Mã chi tiết");
        c1.setCellValueFactory(c -> new SimpleStringProperty(str(c.getValue().reservationDetailId())));
        TableColumn<DocumentRoomChangeRow, String> c2 = new TableColumn<>("Mã phiếu");
        c2.setCellValueFactory(c -> new SimpleStringProperty(str(c.getValue().reservationId())));
        TableColumn<DocumentRoomChangeRow, String> c3 = new TableColumn<>("Phòng cũ");
        c3.setCellValueFactory(c -> new SimpleStringProperty(str(c.getValue().oldRoomId())));
        TableColumn<DocumentRoomChangeRow, String> c4 = new TableColumn<>("Phòng mới");
        c4.setCellValueFactory(c -> new SimpleStringProperty(str(c.getValue().newRoomId())));
        TableColumn<DocumentRoomChangeRow, String> c5 = new TableColumn<>("Giá cũ");
        c5.setCellValueFactory(c -> new SimpleStringProperty(fmtMoney(c.getValue().oldUnitPrice())));
        TableColumn<DocumentRoomChangeRow, String> c6 = new TableColumn<>("Giá mới");
        c6.setCellValueFactory(c -> new SimpleStringProperty(fmtMoney(c.getValue().newUnitPrice())));
        TableColumn<DocumentRoomChangeRow, String> c7 = new TableColumn<>("Thời điểm");
        c7.setCellValueFactory(c -> new SimpleStringProperty(fmtDt(c.getValue().createdAt())));
        TableColumn<DocumentRoomChangeRow, String> c8 = new TableColumn<>("NV");
        c8.setCellValueFactory(c -> new SimpleStringProperty(str(c.getValue().staffId())));
        setColumns(tableChg, c0, c1, c2, c3, c4, c5, c6, c7, c8);
        tableChg.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
    }

    private void setupExtensionTable() {
        TableColumn<DocumentStayExtensionRow, String> c0 = new TableColumn<>("Mã gia hạn");
        c0.setCellValueFactory(c -> new SimpleStringProperty(str(c.getValue().extensionId())));
        TableColumn<DocumentStayExtensionRow, String> c1 = new TableColumn<>("Mã chi tiết");
        c1.setCellValueFactory(c -> new SimpleStringProperty(str(c.getValue().reservationDetailId())));
        TableColumn<DocumentStayExtensionRow, String> c2 = new TableColumn<>("Mã phiếu");
        c2.setCellValueFactory(c -> new SimpleStringProperty(str(c.getValue().reservationId())));
        TableColumn<DocumentStayExtensionRow, String> c3 = new TableColumn<>("Ra cũ");
        c3.setCellValueFactory(c -> new SimpleStringProperty(fmtDt(c.getValue().oldCheckOutTime())));
        TableColumn<DocumentStayExtensionRow, String> c4 = new TableColumn<>("Ra mới");
        c4.setCellValueFactory(c -> new SimpleStringProperty(fmtDt(c.getValue().newCheckOutTime())));
        TableColumn<DocumentStayExtensionRow, String> c5 = new TableColumn<>("Giá cũ");
        c5.setCellValueFactory(c -> new SimpleStringProperty(fmtMoney(c.getValue().oldPrice())));
        TableColumn<DocumentStayExtensionRow, String> c6 = new TableColumn<>("Giá mới");
        c6.setCellValueFactory(c -> new SimpleStringProperty(fmtMoney(c.getValue().newPrice())));
        TableColumn<DocumentStayExtensionRow, String> c7 = new TableColumn<>("Tạo lúc");
        c7.setCellValueFactory(c -> new SimpleStringProperty(fmtDt(c.getValue().createdAt())));
        TableColumn<DocumentStayExtensionRow, String> c8 = new TableColumn<>("NV");
        c8.setCellValueFactory(c -> new SimpleStringProperty(str(c.getValue().createdByStaffId())));
        setColumns(tableExt, c0, c1, c2, c3, c4, c5, c6, c7, c8);
        tableExt.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
    }

    private void setupRefundTable() {
        TableColumn<DocumentRefundReceiptRow, String> c0 = new TableColumn<>("Mã hoàn");
        c0.setCellValueFactory(c -> new SimpleStringProperty(str(c.getValue().refundId())));
        TableColumn<DocumentRefundReceiptRow, String> c1 = new TableColumn<>("Mã phiếu thu");
        c1.setCellValueFactory(c -> new SimpleStringProperty(str(c.getValue().receiptId())));
        TableColumn<DocumentRefundReceiptRow, String> c2 = new TableColumn<>("Mã chi tiết");
        c2.setCellValueFactory(c -> new SimpleStringProperty(str(c.getValue().reservationDetailId())));
        TableColumn<DocumentRefundReceiptRow, String> c3 = new TableColumn<>("Mã phiếu đặt");
        c3.setCellValueFactory(c -> new SimpleStringProperty(str(c.getValue().reservationId())));
        TableColumn<DocumentRefundReceiptRow, String> c4 = new TableColumn<>("Số tiền");
        c4.setCellValueFactory(c -> new SimpleStringProperty(fmtMoney(c.getValue().refundAmount())));
        TableColumn<DocumentRefundReceiptRow, String> c5 = new TableColumn<>("Ngày hoàn");
        c5.setCellValueFactory(c -> new SimpleStringProperty(fmtDt(c.getValue().refundDate())));
        TableColumn<DocumentRefundReceiptRow, String> c6 = new TableColumn<>("Hình thức");
        c6.setCellValueFactory(c -> new SimpleStringProperty(str(c.getValue().refundMethodLabel())));
        TableColumn<DocumentRefundReceiptRow, String> c7 = new TableColumn<>("NV");
        c7.setCellValueFactory(c -> new SimpleStringProperty(str(c.getValue().staffId())));
        setColumns(tableRef, c0, c1, c2, c3, c4, c5, c6, c7);
        tableRef.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
    }

    private void setupSurchargeTable() {
        TableColumn<DocumentSurchargeRow, String> c0 = new TableColumn<>("Mã phụ thu");
        c0.setCellValueFactory(c -> new SimpleStringProperty(str(c.getValue().surchargeId())));
        TableColumn<DocumentSurchargeRow, String> c1 = new TableColumn<>("Mã chi tiết");
        c1.setCellValueFactory(c -> new SimpleStringProperty(str(c.getValue().reservationDetailId())));
        TableColumn<DocumentSurchargeRow, String> c2 = new TableColumn<>("Mã phiếu đặt");
        c2.setCellValueFactory(c -> new SimpleStringProperty(str(c.getValue().reservationId())));
        TableColumn<DocumentSurchargeRow, String> c3 = new TableColumn<>("Thời điểm");
        c3.setCellValueFactory(c -> new SimpleStringProperty(fmtDt(c.getValue().createdAt())));
        TableColumn<DocumentSurchargeRow, String> c4 = new TableColumn<>("NV lập");
        c4.setCellValueFactory(c -> new SimpleStringProperty(str(c.getValue().createdByStaffId())));
        TableColumn<DocumentSurchargeRow, String> c5 = new TableColumn<>("Dòng thời gian");
        c5.setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().timeLineCount())));
        TableColumn<DocumentSurchargeRow, String> c6 = new TableColumn<>("Dòng tài sản");
        c6.setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().damageLineCount())));
        TableColumn<DocumentSurchargeRow, String> c7 = new TableColumn<>("Phụ thu giờ");
        c7.setCellValueFactory(c -> new SimpleStringProperty(fmtMoney(c.getValue().timeAmount())));
        TableColumn<DocumentSurchargeRow, String> c8 = new TableColumn<>("Đền bù tài sản");
        c8.setCellValueFactory(c -> new SimpleStringProperty(fmtMoney(c.getValue().damageAmount())));
        TableColumn<DocumentSurchargeRow, String> c9 = new TableColumn<>("Tổng phụ thu");
        c9.setCellValueFactory(c -> new SimpleStringProperty(fmtMoney(c.getValue().totalAmount())));
        TableColumn<DocumentSurchargeRow, String> c10 = new TableColumn<>("Ghi chú");
        c10.setCellValueFactory(c -> new SimpleStringProperty(str(c.getValue().remarks())));
        setColumns(tableSur, c0, c1, c2, c3, c4, c5, c6, c7, c8, c9, c10);
        tableSur.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
    }

    private void setupExpenseTable() {
        TableColumn<DocumentExpenseVoucherRow, String> c0 = new TableColumn<>("Mã phiếu chi");
        c0.setCellValueFactory(c -> new SimpleStringProperty(str(c.getValue().voucherId())));
        c0.setPrefWidth(120);
        TableColumn<DocumentExpenseVoucherRow, String> c1 = new TableColumn<>("Mã ca");
        c1.setCellValueFactory(c -> new SimpleStringProperty(str(c.getValue().shiftRecordId())));
        c1.setPrefWidth(110);
        TableColumn<DocumentExpenseVoucherRow, String> c2 = new TableColumn<>("Người yêu cầu");
        c2.setCellValueFactory(c -> new SimpleStringProperty(staffLabel(c.getValue().requesterStaffId(), c.getValue().requesterName())));
        c2.setPrefWidth(180);
        TableColumn<DocumentExpenseVoucherRow, String> c3 = new TableColumn<>("Số tiền");
        c3.setCellValueFactory(c -> new SimpleStringProperty(fmtMoney(c.getValue().expenseAmount())));
        c3.setPrefWidth(120);
        TableColumn<DocumentExpenseVoucherRow, String> c4 = new TableColumn<>("Ngày yêu cầu");
        c4.setCellValueFactory(c -> new SimpleStringProperty(fmtDt(c.getValue().expenseDate())));
        c4.setPrefWidth(140);
        TableColumn<DocumentExpenseVoucherRow, String> c5 = new TableColumn<>("Trạng thái");
        c5.setCellValueFactory(c -> new SimpleStringProperty(expenseStatusVi(c.getValue().approvalStatus())));
        c5.setPrefWidth(105);
        TableColumn<DocumentExpenseVoucherRow, String> c6 = new TableColumn<>("Người duyệt");
        c6.setCellValueFactory(c -> new SimpleStringProperty(staffLabel(c.getValue().approvedByStaffId(), c.getValue().approvedByName())));
        c6.setPrefWidth(180);
        TableColumn<DocumentExpenseVoucherRow, String> c7 = new TableColumn<>("Duyệt lúc");
        c7.setCellValueFactory(c -> new SimpleStringProperty(fmtDt(c.getValue().approvedAt())));
        c7.setPrefWidth(140);
        TableColumn<DocumentExpenseVoucherRow, String> c8 = new TableColumn<>("Nội dung chi");
        c8.setCellValueFactory(c -> new SimpleStringProperty(str(c.getValue().remarks())));
        c8.setPrefWidth(240);
        TableColumn<DocumentExpenseVoucherRow, String> c9 = new TableColumn<>("Ghi chú duyệt");
        c9.setCellValueFactory(c -> new SimpleStringProperty(str(c.getValue().approvalRemarks())));
        c9.setPrefWidth(220);
        setColumns(tableExp, c0, c1, c2, c3, c4, c5, c6, c7, c8, c9);
        tableExp.setColumnResizePolicy(TableView.UNCONSTRAINED_RESIZE_POLICY);
    }

    private void setupInvoiceTable() {
        TableColumn<Invoice, String> c0 = new TableColumn<>("Mã HĐ");
        c0.setCellValueFactory(c -> new SimpleStringProperty(str(c.getValue().getInvoiceId())));
        c0.setPrefWidth(92);
        TableColumn<Invoice, String> c1 = new TableColumn<>("Ngày lập");
        c1.setCellValueFactory(c -> new SimpleStringProperty(fmtDt(c.getValue().getIssueDate())));
        c1.setPrefWidth(140);
        TableColumn<Invoice, String> c2 = new TableColumn<>("Mã ca");
        c2.setCellValueFactory(c -> new SimpleStringProperty(str(c.getValue().getShiftRecordId())));
        c2.setPrefWidth(100);
        TableColumn<Invoice, String> c3 = new TableColumn<>("Mã phiếu đặt");
        c3.setCellValueFactory(c -> new SimpleStringProperty(str(c.getValue().getReservationId())));
        c3.setPrefWidth(120);
        TableColumn<Invoice, String> c4 = new TableColumn<>("Ngày thanh toán");
        c4.setCellValueFactory(c -> new SimpleStringProperty(fmtDt(c.getValue().getPaymentDate())));
        c4.setPrefWidth(150);
        TableColumn<Invoice, String> c5 = new TableColumn<>("KM");
        c5.setCellValueFactory(c -> new SimpleStringProperty(str(c.getValue().getPromoCode())));
        c5.setPrefWidth(80);
        TableColumn<Invoice, String> c6 = new TableColumn<>("Tiền phòng");
        c6.setCellValueFactory(c -> new SimpleStringProperty(fmtMoney(c.getValue().getTotalRoomCharge())));
        c6.setPrefWidth(120);
        TableColumn<Invoice, String> c7 = new TableColumn<>("Dịch vụ");
        c7.setCellValueFactory(c -> new SimpleStringProperty(fmtMoney(c.getValue().getTotalServiceCharge())));
        c7.setPrefWidth(115);
        TableColumn<Invoice, String> c8 = new TableColumn<>("Phụ thu");
        c8.setCellValueFactory(c -> new SimpleStringProperty(fmtMoney(c.getValue().getTotalSurcharge())));
        c8.setPrefWidth(105);
        TableColumn<Invoice, String> c9 = new TableColumn<>("Giảm giá");
        c9.setCellValueFactory(c -> new SimpleStringProperty(fmtMoney(c.getValue().getTotalDiscount())));
        c9.setPrefWidth(105);
        TableColumn<Invoice, String> c10 = new TableColumn<>("Cọc đã thu");
        c10.setCellValueFactory(c -> new SimpleStringProperty(fmtMoney(c.getValue().getTotalDepositCollected())));
        c10.setPrefWidth(120);
        TableColumn<Invoice, String> c11 = new TableColumn<>("Đã hoàn");
        c11.setCellValueFactory(c -> new SimpleStringProperty(fmtMoney(c.getValue().getTotalRefunded())));
        c11.setPrefWidth(110);
        TableColumn<Invoice, String> c12 = new TableColumn<>("Phải trả");
        c12.setCellValueFactory(c -> new SimpleStringProperty(fmtMoney(c.getValue().getNetPayableAmount())));
        c12.setPrefWidth(125);
        TableColumn<Invoice, String> c13 = new TableColumn<>("PTTT");
        c13.setCellValueFactory(c -> new SimpleStringProperty(Boolean.TRUE.equals(c.getValue().getPaymentMethod()) ? "Chuyển khoản" : "Tiền mặt"));
        c13.setPrefWidth(125);
        TableColumn<Invoice, String> c14 = new TableColumn<>("Ghi chú");
        c14.setCellValueFactory(c -> new SimpleStringProperty(str(c.getValue().getRemarks())));
        c14.setPrefWidth(220);
        setColumns(tableInv, c0, c1, c2, c3, c4, c5, c6, c7, c8, c9, c10, c11, c12, c13, c14);
        tableInv.setColumnResizePolicy(TableView.UNCONSTRAINED_RESIZE_POLICY);
    }

    private static String str(String s) {
        return s == null || s.isBlank() ? "—" : s;
    }

    private static String bookingTypeVi(String value) {
        return switch (value == null ? "" : value.trim()) {
            case "PreBooked" -> "Đặt trước";
            case "WalkIn" -> "Vãng lai";
            default -> str(value);
        };
    }

    private static String bookingTypeDb(String value) {
        return switch (value == null ? "" : value.trim()) {
            case "Đặt trước" -> "PreBooked";
            case "Vãng lai" -> "WalkIn";
            default -> value == null ? "" : value.trim();
        };
    }

    private static String reservationStatusVi(String value) {
        return switch (value == null ? "" : value.trim()) {
            case "Pending" -> "Chờ xử lý";
            case "Confirmed" -> "Đã xác nhận";
            case "CheckedIn" -> "Đã nhận phòng";
            case "CheckedOut" -> "Đã trả phòng";
            case "Cancelled" -> "Đã hủy";
            case "NoShow" -> "Vắng mặt";
            default -> str(value);
        };
    }

    private static String reservationStatusDb(String value) {
        return switch (value == null ? "" : value.trim()) {
            case "Chờ xử lý" -> "Pending";
            case "Đã xác nhận" -> "Confirmed";
            case "Đã nhận phòng" -> "CheckedIn";
            case "Đã trả phòng" -> "CheckedOut";
            case "Đã hủy" -> "Cancelled";
            case "Vắng mặt" -> "NoShow";
            default -> value == null ? "" : value.trim();
        };
    }

    private static String expenseStatusVi(String value) {
        return switch (value == null ? "" : value.trim()) {
            case "Approved" -> "Đã duyệt";
            case "Rejected" -> "Từ chối";
            case "Pending" -> "Chờ duyệt";
            default -> str(value);
        };
    }

    private static String expenseStatusDb(String value) {
        return switch (value == null ? "" : value.trim()) {
            case "Đã duyệt" -> "Approved";
            case "Từ chối" -> "Rejected";
            case "Chờ duyệt" -> "Pending";
            default -> value == null ? "" : value.trim();
        };
    }

    private static String staffLabel(String staffId, String fullName) {
        String id = staffId == null || staffId.isBlank() ? "" : staffId.trim();
        String name = fullName == null || fullName.isBlank() ? "" : fullName.trim();
        if (id.isEmpty() && name.isEmpty()) {
            return "—";
        }
        if (id.isEmpty()) {
            return name;
        }
        if (name.isEmpty()) {
            return id;
        }
        return id + " - " + name;
    }

    @FXML
    public void runSearchReservation(ActionEvent e) {
        try {
            String bt = bookingTypeDb(cbResBookingType.getValue() != null ? cbResBookingType.getValue() : "");
            String st = reservationStatusDb(cbResStatus.getValue() != null ? cbResStatus.getValue() : "");
            List<DocumentReservationLookupRow> list = lookupService.searchReservations(
                    textOrNull(fResId),
                    bt,
                    st,
                    dpResFrom.getValue(),
                    dpResTo.getValue()
            );
            tableRes.setItems(FXCollections.observableArrayList(list));
        } catch (ServiceException ex) {
            ModalUtils.showError(owner(), "Chứng từ", "Không tải được", ex.getMessage(), null);
        }
    }

    @FXML
    public void refreshReservationList(ActionEvent e) {
        runSearchReservation(e);
    }

    @FXML
    public void runSearchDeposit(ActionEvent e) {
        try {
            List<DocumentDepositReceiptRow> list = lookupService.searchDepositReceipts(
                    textOrNull(fDepCode),
                    dpDepFrom.getValue(),
                    dpDepTo.getValue()
            );
            tableDep.setItems(FXCollections.observableArrayList(list));
        } catch (ServiceException ex) {
            ModalUtils.showError(owner(), "Chứng từ", "Không tải được", ex.getMessage(), null);
        }
    }

    @FXML
    public void runSearchRoomChange(ActionEvent e) {
        try {
            List<DocumentRoomChangeRow> list = lookupService.searchRoomChanges(
                    textOrNull(fChgCode),
                    dpChgFrom.getValue(),
                    dpChgTo.getValue()
            );
            tableChg.setItems(FXCollections.observableArrayList(list));
        } catch (ServiceException ex) {
            ModalUtils.showError(owner(), "Chứng từ", "Không tải được", ex.getMessage(), null);
        }
    }

    @FXML
    public void runSearchExtension(ActionEvent e) {
        try {
            List<DocumentStayExtensionRow> list = lookupService.searchStayExtensions(
                    textOrNull(fExtCode),
                    dpExtFrom.getValue(),
                    dpExtTo.getValue()
            );
            tableExt.setItems(FXCollections.observableArrayList(list));
        } catch (ServiceException ex) {
            ModalUtils.showError(owner(), "Chứng từ", "Không tải được", ex.getMessage(), null);
        }
    }

    @FXML
    public void runSearchRefund(ActionEvent e) {
        try {
            List<DocumentRefundReceiptRow> list = lookupService.searchRefundReceipts(
                    textOrNull(fRefCode),
                    dpRefFrom.getValue(),
                    dpRefTo.getValue()
            );
            tableRef.setItems(FXCollections.observableArrayList(list));
        } catch (ServiceException ex) {
            ModalUtils.showError(owner(), "Chứng từ", "Không tải được", ex.getMessage(), null);
        }
    }

    @FXML
    public void runSearchSurcharge(ActionEvent e) {
        try {
            List<DocumentSurchargeRow> list = lookupService.searchSurcharges(
                    textOrNull(fSurCode),
                    dpSurFrom.getValue(),
                    dpSurTo.getValue()
            );
            tableSur.setItems(FXCollections.observableArrayList(list));
        } catch (ServiceException ex) {
            ModalUtils.showError(owner(), "Phiếu phụ thu", "Không tải được", ex.getMessage(), null);
        }
    }

    @FXML
    public void runSearchExpense(ActionEvent e) {
        try {
            List<DocumentExpenseVoucherRow> list = lookupService.searchExpenseVouchers(
                    textOrNull(fExpCode),
                    expenseStatusDb(cbExpStatus.getValue() != null ? cbExpStatus.getValue() : ""),
                    dpExpFrom.getValue(),
                    dpExpTo.getValue()
            );
            tableExp.setItems(FXCollections.observableArrayList(list));
        } catch (ServiceException ex) {
            ModalUtils.showError(owner(), "Phiếu chi", "Không tải được", ex.getMessage(), null);
        }
    }

    @FXML
    public void runSearchInvoice(ActionEvent e) {
        try {
            List<Invoice> list = invoiceService.searchInvoicesByPaymentDate(
                    textOrNull(fInvCode),
                    dpInvFrom.getValue(),
                    dpInvTo.getValue(),
                    300
            );
            tableInv.setItems(FXCollections.observableArrayList(list));
        } catch (ServiceException ex) {
            ModalUtils.showError(owner(), "Hóa đơn", "Không tải được", ex.getMessage(), null);
        }
    }

    @FXML
    public void showInvoiceDetails(ActionEvent e) {
        Invoice selected = tableInv.getSelectionModel().getSelectedItem();
        if (selected == null) {
            ModalUtils.showError(owner(), "Hóa đơn", "Chưa chọn hóa đơn", "Vui lòng chọn một dòng hóa đơn.", null);
            return;
        }
        try {
            List<InvoiceDetail> lines = invoiceService.listLines(selected.getInvoiceId());
            showInvoiceDetailDialog(selected, lines);
        } catch (ServiceException ex) {
            ModalUtils.showError(owner(), "Hóa đơn", "Không tải được chi tiết", ex.getMessage(), null);
        }
    }

    @FXML
    public void printInvoicePdf(ActionEvent e) {
        Invoice selected = tableInv.getSelectionModel().getSelectedItem();
        if (selected == null) {
            ModalUtils.showError(owner(), "Hóa đơn", "Chưa chọn hóa đơn", "Vui lòng chọn một dòng hóa đơn.", null);
            return;
        }
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Lưu hóa đơn PDF");
        chooser.setInitialFileName("HoaDon_" + safeFileName(selected.getInvoiceId()) + ".pdf");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("PDF", "*.pdf"));
        File target = chooser.showSaveDialog(owner());
        if (target == null) {
            return;
        }
        try {
            List<InvoiceDetail> lines = invoiceService.listLines(selected.getInvoiceId());
            invoicePdfExportService.export(selected, lines, target);
            ModalUtils.showInfo(owner(), "Hóa đơn", "Xuất PDF thành công", target.getAbsolutePath(), null);
        } catch (ServiceException ex) {
            ModalUtils.showError(owner(), "Hóa đơn", "Không xuất được PDF", ex.getMessage(), null);
        }
    }

    private String safeFileName(String value) {
        if (value == null || value.isBlank()) {
            return "hoa_don";
        }
        return value.trim().replaceAll("[^a-zA-Z0-9._-]", "_");
    }

    private void showInvoiceDetailDialog(Invoice invoice, List<InvoiceDetail> lines) {
        Stage stage = new Stage();
        stage.setTitle("Chi tiết hóa đơn");
        Window parent = owner();
        if (parent != null) {
            stage.initOwner(parent);
            stage.initModality(Modality.WINDOW_MODAL);
        }

        GridPane summary = new GridPane();
        summary.setHgap(18);
        summary.setVgap(8);
        summary.getStyleClass().add("invoice-detail-summary");
        addSummary(summary, 0, "Ngày lập", fmtDt(invoice.getIssueDate()));
        addSummary(summary, 1, "Ngày thanh toán", fmtDt(invoice.getPaymentDate()));
        addSummary(summary, 2, "Mã ca", str(invoice.getShiftRecordId()));
        addSummary(summary, 3, "Phương thức", Boolean.TRUE.equals(invoice.getPaymentMethod()) ? "Chuyển khoản" : "Tiền mặt");

        TableView<InvoiceDetail> table = new TableView<>();
        table.setItems(FXCollections.observableArrayList(lines == null ? List.of() : lines));
        table.setColumnResizePolicy(TableView.UNCONSTRAINED_RESIZE_POLICY);
        table.setPrefHeight(360);
        table.setMinHeight(260);
        table.getStyleClass().add("guest-master-table");

        TableColumn<InvoiceDetail, String> c0 = detailColumn("Mã dòng", 92, v -> str(v.getLineItemId()));
        TableColumn<InvoiceDetail, String> c1 = detailColumn("Mã CT đặt", 100, v -> str(v.getReservationDetailId()));
        TableColumn<InvoiceDetail, String> c2 = detailColumn("Loại dòng", 130, v -> lineTypeVi(v.getLineType()));
        TableColumn<InvoiceDetail, String> c3 = detailColumn("Nội dung", 320, this::detailDescription);
        TableColumn<InvoiceDetail, String> c4 = detailColumn("SL", 70, v -> proratedRoomLine(v) ? "1" : fmtQty(v.getQuantity()));
        TableColumn<InvoiceDetail, String> c5 = detailColumn("ĐVT", 80, v -> proratedRoomLine(v) ? "Giai đoạn" : unitVi(v.getUnitOfMeasure()));
        TableColumn<InvoiceDetail, String> c6 = detailColumn("Đơn giá", 115, v -> fmtMoney(proratedRoomLine(v) ? v.getTotalAmount() : v.getUnitPrice()));
        TableColumn<InvoiceDetail, String> c7 = detailColumn("Thuế", 95, v -> fmtMoney(v.getTaxAmount()));
        TableColumn<InvoiceDetail, String> c8 = detailColumn("Thành tiền", 125, v -> fmtMoney(v.getTotalAmount()));
        setColumns(table, c0, c1, c2, c3, c4, c5, c6, c7, c8);

        GridPane totals = new GridPane();
        totals.setHgap(18);
        totals.setVgap(8);
        totals.getStyleClass().add("invoice-detail-summary");
        addSummary(totals, 0, "Tiền phòng", fmtMoney(invoice.getTotalRoomCharge()));
        addSummary(totals, 1, "Dịch vụ", fmtMoney(invoice.getTotalServiceCharge()));
        addSummary(totals, 2, "Phụ thu", fmtMoney(invoice.getTotalSurcharge()));
        addSummary(totals, 3, "Giảm giá", fmtMoney(invoice.getTotalDiscount()));
        addSummary(totals, 4, "Cọc đã thu", fmtMoney(invoice.getTotalDepositCollected()));
        addSummary(totals, 5, "Phải trả", fmtMoney(invoice.getNetPayableAmount()));

        Label title = new Label("Chi tiết hóa đơn " + str(invoice.getInvoiceId()));
        title.setStyle("-fx-font-size: 22px; -fx-font-weight: 900; -fx-text-fill: #312e81;");
        Label subtitle = new Label("Phiếu đặt " + str(invoice.getReservationId()));
        subtitle.setStyle("-fx-font-size: 13px; -fx-font-weight: 700; -fx-text-fill: #64748b;");
        Button close = new Button("Đóng");
        close.getStyleClass().add("guest-toolbar-btn-slate");
        close.setOnAction(e -> stage.close());
        HBox header = new HBox(14, new VBox(2, title, subtitle), close);
        header.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(header.getChildren().get(0), Priority.ALWAYS);

        VBox content = new VBox(12, header, summary, table, totals);
        content.getStyleClass().add("invoice-detail-window");
        content.setStyle("-fx-font-family: 'Segoe UI', 'Arial', sans-serif;");
        content.setPrefWidth(1080);
        content.setPrefHeight(560);
        VBox.setVgrow(table, Priority.ALWAYS);
        Scene scene = new Scene(content);
        scene.getStylesheets().add(getClass().getResource("/css/app.css").toExternalForm());
        stage.setScene(scene);
        stage.setMinWidth(980);
        stage.setMinHeight(560);
        stage.showAndWait();
    }

    private void addSummary(GridPane grid, int row, String label, String value) {
        Label l = new Label(label);
        l.setStyle("-fx-font-weight: 800; -fx-text-fill: #475569;");
        Label v = new Label(value);
        v.setStyle("-fx-text-fill: #0f172a;");
        HBox box = new HBox(10, l, v);
        box.setStyle("-fx-padding: 4 0;");
        grid.add(box, row % 4, row / 4);
    }

    private TableColumn<InvoiceDetail, String> detailColumn(String title, double width, java.util.function.Function<InvoiceDetail, String> mapper) {
        TableColumn<InvoiceDetail, String> column = new TableColumn<>(title);
        column.setCellValueFactory(c -> new SimpleStringProperty(mapper.apply(c.getValue())));
        column.setPrefWidth(width);
        return column;
    }

    @SafeVarargs
    private static <T> void setColumns(TableView<T> table, TableColumn<T, ?>... columns) {
        table.getColumns().setAll(columns);
    }

    private String detailDescription(InvoiceDetail line) {
        String base = str(line.getDescriptionText());
        if (proratedRoomLine(line) && !base.contains(" đêm") && !base.contains(" giờ")) {
            base += " (" + fmtQty(line.getQuantity()) + " " + proratedUnitLabel(line) + ")";
        }
        if (line != null && "RoomCharge".equalsIgnoreCase(line.getLineType())
                && line.getRemarks() != null && line.getRemarks().trim().startsWith("Đổi phòng ")) {
            base += "\n" + line.getRemarks().trim();
        }
        if (line.getChargeStartTime() == null && line.getChargeEndTime() == null) {
            return base;
        }
        return base + "\n" + fmtDt(line.getChargeStartTime()) + " - " + fmtDt(line.getChargeEndTime());
    }

    private static boolean proratedRoomLine(InvoiceDetail line) {
        if (line == null || !"RoomCharge".equalsIgnoreCase(line.getLineType())) {
            return false;
        }
        String unit = str(line.getUnitOfMeasure());
        String desc = str(line.getDescriptionText()).toLowerCase(Locale.ROOT);
        String remarks = str(line.getRemarks()).toLowerCase(Locale.ROOT);
        return "Stage".equalsIgnoreCase(unit)
                || desc.contains("giai đoạn")
                || remarks.contains("tỷ lệ thời gian");
    }

    private static String proratedUnitLabel(InvoiceDetail line) {
        String unit = str(line.getUnitOfMeasure()).toLowerCase(Locale.ROOT);
        return unit.contains("hour") || unit.contains("giờ") ? "giờ" : "đêm";
    }

    private static String fmtQty(BigDecimal value) {
        if (value == null) {
            return "—";
        }
        return value.setScale(Math.max(0, value.scale()), RoundingMode.HALF_UP).stripTrailingZeros().toPlainString();
    }

    private static String lineTypeVi(String value) {
        if (value == null || value.isBlank()) {
            return "—";
        }
        return switch (value.trim()) {
            case "RoomCharge" -> "Tiền phòng";
            case "ServiceCharge" -> "Dịch vụ";
            case "TimeSurcharge" -> "Phụ thu thời gian";
            case "DamageCharge", "DamageSurcharge" -> "Phụ thu hư hỏng";
            case "RoomChangeCharge" -> "Đổi phòng";
            case "StayExtensionCharge" -> "Gia hạn lưu trú";
            case "Discount" -> "Giảm giá";
            default -> value.trim();
        };
    }

    private static String unitVi(String value) {
        if (value == null || value.isBlank()) {
            return "—";
        }
        return switch (value.trim()) {
            case "Night" -> "Đêm";
            case "Hour" -> "Giờ";
            case "Stage" -> "Giai đoạn";
            case "Item" -> "Món";
            default -> value.trim();
        };
    }

    private static String textOrNull(TextField f) {
        if (f == null || f.getText() == null) {
            return "";
        }
        return f.getText().trim();
    }
}

package com.levitim.controller.document;

import com.levitim.dto.document.DocumentDepositReceiptRow;
import com.levitim.dto.document.DocumentRefundReceiptRow;
import com.levitim.dto.document.DocumentReservationLookupRow;
import com.levitim.dto.document.DocumentRoomChangeRow;
import com.levitim.dto.document.DocumentStayExtensionRow;
import com.levitim.services.ServiceException;
import com.levitim.services.impl.DocumentLookupService;
import com.levitim.utils.ModalUtils;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Window;

import java.math.BigDecimal;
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
    private static final NumberFormat MONEY = NumberFormat.getNumberInstance(new Locale("vi", "VN"));

    private final DocumentLookupService lookupService = new DocumentLookupService();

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
    private ToggleButton tabRefund;
    @FXML
    private VBox panelReservation;
    @FXML
    private VBox panelDeposit;
    @FXML
    private VBox panelRoomChange;
    @FXML
    private VBox panelExtension;
    @FXML
    private VBox panelRefund;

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
    public void initialize() {
        if (cbResBookingType != null) {
            cbResBookingType.getItems().setAll("", "PreBooked", "WalkIn");
            cbResBookingType.getSelectionModel().selectFirst();
        }
        if (cbResStatus != null) {
            cbResStatus.getItems().setAll(
                    "",
                    "Pending",
                    "Confirmed",
                    "CheckedIn",
                    "CheckedOut",
                    "Cancelled",
                    "NoShow"
            );
            cbResStatus.getSelectionModel().selectFirst();
        }
        bindDocTabs();
        setupReservationTable();
        setupDepositTable();
        setupRoomChangeTable();
        setupExtensionTable();
        setupRefundTable();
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
            } else if (n == tabRefund) {
                runSearchRefund(null);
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
        panelRefund.setVisible(sel == tabRefund);
        panelRefund.setManaged(sel == tabRefund);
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
        c2.setCellValueFactory(c -> new SimpleStringProperty(str(c.getValue().bookingType())));
        c2.setPrefWidth(90);
        TableColumn<DocumentReservationLookupRow, String> c3 = new TableColumn<>("Trạng thái");
        c3.setCellValueFactory(c -> new SimpleStringProperty(str(c.getValue().statusReservation())));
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
        tableRes.getColumns().setAll(c0, c1, c2, c3, c4, c5, c6, c7);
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
        tableDep.getColumns().setAll(c0, c1, c2, c3, c4, c5, c6);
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
        tableChg.getColumns().setAll(c0, c1, c2, c3, c4, c5, c6, c7, c8);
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
        tableExt.getColumns().setAll(c0, c1, c2, c3, c4, c5, c6, c7, c8);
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
        tableRef.getColumns().setAll(c0, c1, c2, c3, c4, c5, c6, c7);
        tableRef.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
    }

    private static String str(String s) {
        return s == null || s.isBlank() ? "—" : s;
    }

    @FXML
    public void runSearchReservation(ActionEvent e) {
        try {
            String bt = cbResBookingType.getValue() != null ? cbResBookingType.getValue() : "";
            String st = cbResStatus.getValue() != null ? cbResStatus.getValue() : "";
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

    private static String textOrNull(TextField f) {
        if (f == null || f.getText() == null) {
            return "";
        }
        return f.getText().trim();
    }
}

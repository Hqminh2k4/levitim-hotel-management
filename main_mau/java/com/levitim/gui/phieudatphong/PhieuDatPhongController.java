package com.levitim.gui.phieudatphong;

import com.levitim.utils.AlertUtils;
import com.levitim.utils.ValidationUtils;
import com.levitim.config.AppDependencies;
import com.levitim.dao.BangGiaDao;
import com.levitim.dao.ChiTietCaLamDao;
import com.levitim.dao.ChiTietDichVuDao;
import com.levitim.dao.HoaDonDao;
import com.levitim.dao.LoaiPhongDao;
import com.levitim.dao.NhanVienDao;
import com.levitim.dao.QuanLyDatPhongDao;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.shape.Line;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.levitim.dto.hoadon.ChiTietHoaDonDto;
import com.levitim.dto.hoadon.DichVuTheoPhongDto;
import com.levitim.dto.hoadon.TienPhongTheoPhongDto;
import com.levitim.dto.hoadon.TongHopHoaDonDto;
import com.levitim.dto.phieudatphong.LichDatPhongDto;
import com.levitim.dto.phieudatphong.PhongDoiDto;
import com.levitim.dto.phieudatphong.PhongDto;
import com.levitim.dto.phieudatphong.TaoPhieuDatPhongRequestDto;
import com.levitim.dao.KhachHangDao;
import com.levitim.entity.KhachHang;
import org.apache.poi.xwpf.usermodel.ParagraphAlignment;
import org.apache.poi.xwpf.usermodel.TableWidthType;
import org.apache.poi.xwpf.usermodel.TextAlignment;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.apache.poi.xwpf.usermodel.XWPFRun;
import org.apache.poi.xwpf.usermodel.XWPFTable;
import org.apache.poi.xwpf.usermodel.XWPFTableRow;
import org.apache.poi.util.Units;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTTblWidth;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTTcBorders;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTBorder;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTSectPr;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTPageMar;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.STBorder;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.STTblWidth;
import vn.payos.PayOS;
import vn.payos.model.v2.paymentRequests.CreatePaymentLinkRequest;
import vn.payos.model.v2.paymentRequests.CreatePaymentLinkResponse;
import vn.payos.model.v2.paymentRequests.PaymentLink;
import vn.payos.model.v2.paymentRequests.PaymentLinkItem;
import vn.payos.model.v2.paymentRequests.PaymentLinkStatus;

public class PhieuDatPhongController {
    private static String getTransferAccountNumber() {
        return com.levitim.utils.ConfigUtils.getProperty(
                "payment.transfer.account.number",
                com.levitim.utils.ConfigUtils.getProperty("qr.account.number", "0934021467")
        );
    }

    private static String getTransferAccountName() {
        return com.levitim.utils.ConfigUtils.getProperty(
                "payment.transfer.account.name",
                com.levitim.utils.ConfigUtils.getProperty("qr.account.name", "Khách Sạn LeViTiM")
        );
    }

    @FXML
    private HBox dateHeaderBox;
    @FXML
    private VBox roomColumnBox;
    @FXML
    private AnchorPane timelineArea;
    @FXML
    private StackPane overlayCheckout;
    @FXML
    private StackPane overlayNewBooking;
    @FXML
    private StackPane overlayReceiptModal;
    @FXML
    private Label lblCheckoutRoom;
    @FXML
    private Label lblCheckoutCustomer;
    @FXML
    private DatePicker datePickerSearch;
    @FXML
    private FlowPane fpRoomTypeCards;
    @FXML
    private TextField txtSearchBookingCode;
    @FXML
    private TextField txtSearchRoomNumber;
    @FXML
    private ComboBox<String> cbRoomType;
    @FXML
    private ComboBox<String> cbStatus;

    // CHI TIẾT LOẠI PHÒNG OVERLAY
    @FXML private StackPane overlayRoomTypeDetails;
    @FXML private Label lblDetailTypeName, lblDetailCapacity;
    @FXML private Label lblPriceHourly, lblPriceNightly, lblPriceDaily;

    // UI Form Đặt Phòng & Phiếu Thu Cọc
    @FXML private ComboBox<String> cbxLoaiThue;
    @FXML private ComboBox<String> cbxLoaiPhongFilter;
    @FXML private FlowPane fpAvailableRooms;
    @FXML private Label lblSelectedCount;
    @FXML private VBox vboxPriceDetails;
    @FXML
    private Label lblSummaryRoom;
    @FXML
    private Label lblSummaryRoomPrice;
    @FXML
    private Label lblSummaryTotal;
    @FXML
    private Label lblSummaryDeposit;
    @FXML
    private javafx.scene.image.ImageView qrImageView;
    // Variables for pending payment
    private TaoPhieuDatPhongRequestDto pendingBookingReq;
    private long pendingAmount;

    // Multi-room selection state
    private List<PhongDto> selectedRooms = new ArrayList<>();
    private List<PhongDto> availableRoomsList = new ArrayList<>();

    // Receipt Modal Labels
    @FXML
    private Label lblReceiptPhieuThu, lblReceiptMaDP, lblReceiptNhanVien, lblReceiptNgayTT;
    @FXML
    private Label lblReceiptTenKH, lblReceiptCCCD, lblReceiptSDT, lblReceiptEmail;
    @FXML
    private Label lblReceiptPhong, lblReceiptNgayNhan, lblReceiptNgayTra, lblReceiptDem, lblReceiptKhach;
    @FXML
    private Label lblReceiptTienPhongDesc, lblReceiptTienPhong, lblReceiptTong, lblReceiptCoc, lblReceiptConLai;
    @FXML
    private Label lblReceiptNganHang, lblReceiptSoTaiKhoan, lblReceiptChuTaiKhoan, lblReceiptSoTien;
    @FXML
    private Label lblReceiptSignKH, lblReceiptSignKHTime, lblReceiptSignNV, lblReceiptSignNVTime;
    @FXML private Label lblPaymentStatus;
    @FXML private Button btnConfirmPayment;
    @FXML private Label lblWaitStatus;
    
    // Deposit Multi-method components
    @FXML private Button btnPayTransferDeposit, btnPayCashDeposit, btnDepositModeQR, btnDepositModeManual;
    @FXML private VBox paneDepositTransfer, paneDepositCash, paneDepositManual;
    @FXML private HBox paneDepositQR;
    @FXML private HBox boxDepositCashSuggestions;
    @FXML private Button btnDepositSuggest1, btnDepositSuggest2, btnDepositSuggest3;
    @FXML private TextField txtDepositCashReceived, txtDepositTransferNote;
    @FXML private Label lblDepositChange;

    // Checkout Invoice Modal Fields
    @FXML private StackPane overlayCheckoutInvoice;
    @FXML private VBox checkoutInvoiceContent;
    @FXML private VBox invoiceLineItemsBox;
    @FXML private Label lblInvMaHD, lblInvNgay, lblInvStatus;
    @FXML private Label lblInvTenKH, lblInvSDT;
    @FXML private Label lblInvPhong, lblInvThoiGian;
    @FXML private Label lblInvTienPhong, lblInvTienDV, lblInvTienPhuThu, lblInvTienKM, lblInvTienCoc, lblInvTongCuoi;
    @FXML private Label lblInvNganHang, lblInvSoTK, lblInvChuTK, lblInvSoTienQR;
    @FXML private Label lblInvPaymentStatus;
    @FXML private Button btnFinalizeCheckout;
    @FXML private javafx.scene.image.ImageView checkoutQrImageView;
    
    // Checkout Multi-method components
    @FXML private Button btnPayTransferCheckout, btnPayCashCheckout, btnCheckoutModeQR, btnCheckoutModeManual;
    @FXML private VBox paneCheckoutTransfer, paneCheckoutCash, paneCheckoutManual;
    @FXML private HBox paneCheckoutQR;
    @FXML private HBox boxCheckoutCashSuggestions;
    @FXML private Button btnCheckoutSuggest1, btnCheckoutSuggest2, btnCheckoutSuggest3;
    @FXML private TextField txtCheckoutPromoCode;
    @FXML private TextField txtCheckoutCashReceived, txtCheckoutTransferNote;
    @FXML private Label lblCheckoutChange;

    // Polling state
    private javafx.animation.Timeline paymentPollingTimeline;
    private javafx.animation.Timeline checkoutPollingTimeline; // Polling riêng cho checkout
    private boolean isCheckingPayment = false;
    private boolean isCheckingCheckoutPayment = false;
    private boolean isDepositTransferPaid = false;
    private boolean isCheckoutTransferPaid = false;
    private String currentBillCode;
    private long currentPendingAmount;
    private String currentCheckoutPromoCode;

    @FXML
    private FlowPane roomGridBox;
    @FXML
    private VBox vboxCheckinToday;
    @FXML
    private VBox vboxCheckoutToday;
    @FXML private Label lblStatDangO, lblStatDatTruoc, lblStatDangDon, lblStatTrong, lblStatBaoTri;
    @FXML private Label lblHeaderDate;

    // UI Form Nhập
    @FXML
    private TextField txtMaDatPhong;
    @FXML
    private TextField txtBookingDate;
    @FXML
    private TextField txtCheckinTime;
    @FXML
    private TextField txtCheckoutTime;
    @FXML
    private VBox boxCheckinDateTime;
    @FXML
    private VBox boxCheckoutDateTime;
    @FXML
    private VBox vboxWalkinTimeInputs;
    @FXML
    private DatePicker dpWalkinDate;
    @FXML
    private TextField txtWalkinCheckinHour;
    @FXML
    private TextField txtWalkinDurationHours;
    @FXML
    private TextField txtWalkinCheckoutDateTime;
    @FXML
    private Label lblWalkinTimeHint;
    @FXML
    private TextField txtAdults;
    @FXML
    private TextField txtChildren;
    @FXML
    private TextField txtNote;

    @FXML
    private HBox summaryDepositRow;
    @FXML
    private HBox paymentMethodHeaderBox;
    @FXML
    private HBox paymentMethodButtonBox;

    @FXML private Label lblBookingHelp, lblWalkinHelp;

    // Tiền tệ
    private java.text.DecimalFormat formatter = new java.text.DecimalFormat("#,###");

    // PayOS Client
    private PayOS payOS;

    // Tìm kiếm khách hàng (Module hóa)
    @FXML
    private StackPane rootPane; // ID gốc để tìm Sidebar
    @FXML
    private TextField txtSearchPhone;
    @FXML
    private TabPane tabCustomerType;
    @FXML
    private VBox paneCustomerResult;
    @FXML
    private Label lblResName, lblResCCCD, lblResNat, lblSearchStatus;

    private KhachHangDao khDAO = AppDependencies.khachHangDao();
    private QuanLyDatPhongDao bookingDAO = AppDependencies.quanLyDatPhongDao();
    private HoaDonDao invoiceDAO = AppDependencies.hoaDonDao();
    private BangGiaDao bangGiaDAO = AppDependencies.bangGiaDao();
    private LoaiPhongDao loaiPhongDAO = AppDependencies.loaiPhongDao();
    private ChiTietCaLamDao chiTietCaLamDao = AppDependencies.chiTietCaLamDao();
    private NhanVienDao nhanVienDAO = AppDependencies.nhanVienDao();
    private ChiTietDichVuDao chiTietDichVuDAO = AppDependencies.chiTietDichVuDao();
    private com.levitim.service.DatPhongDichVuService datPhongDichVuService =
            new com.levitim.service.DatPhongDichVuService();

    // Service Order Modal
    @FXML private StackPane overlayServiceOrder;
    @FXML private VBox vboxServiceItems;
    @FXML private Label lblSvcTitle, lblSvcBookingRef, lblSvcTotal;
    private LichDatPhongDto currentServiceBooking;
    private java.util.List<com.levitim.entity.DichVu> allDichVu = new java.util.ArrayList<>();
    private java.util.Map<String, Spinner<Integer>> serviceSpinners = new java.util.HashMap<>();
    
    private KhachHang selectedKH = null;
    private String currentCheckoutMaDatPhong = null; // dùng cho checkout invoice

    private final int ROW_HEIGHT = 60;
    private final int ROOM_COL_WIDTH = 200;
    private int dayWidthAdjusted = 95;
    private final int DAYS_TO_SHOW = 9;

    private LocalDate currentStartDate = LocalDate.now();
    private HBox currentProcessingBlock = null;
    private LichDatPhongDto currentProcessingBooking = null;

    private List<PhongDto> roomsList = new ArrayList<>();
    private List<LichDatPhongDto> bookingsList = new ArrayList<>();
    private boolean customerTabListenerInitialized = false;
    private boolean walkinTimeListenerInitialized = false;
    private static final DateTimeFormatter BOOKING_DATE_TIME_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private enum CustomerBookingMode {
        BOOKING_CUSTOMER,
        WALKIN_CUSTOMER
    }

    // Static fields to preserve state across navigation
    public static List<PhongDto> pendingSelectedRooms = new ArrayList<>();
    public static List<PhongDto> pendingAvailableRooms = new ArrayList<>(); // Ghi nhớ cả kết quả tìm kiếm
    public static boolean isReturningFromCustomer = false;
    public static boolean isReturningFromCustomerForCheckin = false;
    public static String pendingCheckinMaDatPhong = null;
    public static String pendingCheckinMaPhong = null;
    public static LocalDate pendingCheckinNgayNhan = null;

    private CustomerBookingMode resolveCustomerMode() {
        if (tabCustomerType == null || tabCustomerType.getSelectionModel().getSelectedIndex() == 0) {
            return CustomerBookingMode.BOOKING_CUSTOMER;
        }
        return CustomerBookingMode.WALKIN_CUSTOMER;
    }

    private boolean isOvernightSelected() {
        return cbxLoaiThue == null || cbxLoaiThue.getValue() == null || "Nghỉ đêm".equals(cbxLoaiThue.getValue());
    }

    private void applyCustomerModeUi() {
        CustomerBookingMode mode = resolveCustomerMode();
        String currentLoaiThue = cbxLoaiThue != null ? cbxLoaiThue.getValue() : null;

        if (cbxLoaiThue != null) {
            if (mode == CustomerBookingMode.BOOKING_CUSTOMER) {
                // Khách đặt phòng: Chỉ cho Nghỉ đêm
                if (cbxLoaiThue.getItems().size() != 1 || !cbxLoaiThue.getItems().contains("Nghỉ đêm")) {
                    cbxLoaiThue.getItems().setAll("Nghỉ đêm");
                    cbxLoaiThue.setValue("Nghỉ đêm");
                }
                cbxLoaiThue.setDisable(true);
            } else {
                // Khách vãng lai: Cho phép chọn Nghỉ giờ hoặc Nghỉ đêm
                if (cbxLoaiThue.getItems().size() != 2) {
                    cbxLoaiThue.getItems().setAll("Nghỉ giờ", "Nghỉ đêm");
                }
                if (currentLoaiThue == null || (!currentLoaiThue.equals("Nghỉ giờ") && !currentLoaiThue.equals("Nghỉ đêm"))) {
                    // Mặc định nghỉ đêm để UI vãng lai giống giao diện khách đặt phòng
                    cbxLoaiThue.setValue("Nghỉ đêm");
                } else {
                    cbxLoaiThue.setValue(currentLoaiThue);
                }
                cbxLoaiThue.setDisable(false);
            }
        }

        boolean isBookingMode = (mode == CustomerBookingMode.BOOKING_CUSTOMER);
        String selectedLoaiThue = cbxLoaiThue != null ? cbxLoaiThue.getValue() : "Nghỉ đêm";
        boolean isOvernight = "Nghỉ đêm".equals(selectedLoaiThue);

        // Khối ngày/giờ vẫn hiển thị cho booking + walk-in nghỉ đêm
        boolean showDateTimeUi = isBookingMode || (mode == CustomerBookingMode.WALKIN_CUSTOMER && isOvernight);

        if (summaryDepositRow != null) {
            // Chỉ khách đặt phòng mới hiển thị dòng cọc 50%
            summaryDepositRow.setVisible(isBookingMode);
            summaryDepositRow.setManaged(isBookingMode);
        }
        if (paymentMethodHeaderBox != null) {
            // Form bước 1 không còn hiển thị phương thức thanh toán
            paymentMethodHeaderBox.setVisible(false);
            paymentMethodHeaderBox.setManaged(false);
        }
        if (paymentMethodButtonBox != null) {
            paymentMethodButtonBox.setVisible(false);
            paymentMethodButtonBox.setManaged(false);
        }
        if (boxCheckinDateTime != null) {
            boxCheckinDateTime.setVisible(showDateTimeUi);
            boxCheckinDateTime.setManaged(showDateTimeUi);
        }
        if (boxCheckoutDateTime != null) {
            boxCheckoutDateTime.setVisible(showDateTimeUi);
            boxCheckoutDateTime.setManaged(showDateTimeUi);
        }
        if (vboxWalkinTimeInputs != null) {
            boolean showWalkinHourlyUI = (mode == CustomerBookingMode.WALKIN_CUSTOMER && !isOvernight);
            vboxWalkinTimeInputs.setVisible(showWalkinHourlyUI);
            vboxWalkinTimeInputs.setManaged(showWalkinHourlyUI);
        }

        // Cập nhật text trợ giúp
        if (lblWalkinHelp != null && mode == CustomerBookingMode.WALKIN_CUSTOMER) {
            if (isOvernight) {
                lblWalkinHelp.setText("Khách vãng lai (Nghỉ đêm): hãy chọn ngày/giờ nhận và trả phòng dự kiến.");
            } else {
                lblWalkinHelp.setText("Khách vãng lai (Nghỉ giờ): vào là nhận phòng ngay, giờ trả tự động theo giờ vào + số giờ ở.");
            }
        }

        // Khởi tạo mặc định nếu là mode vãng lai nhưng chuyển sang nghỉ đêm
        if (mode == CustomerBookingMode.WALKIN_CUSTOMER) {
            if (isOvernight) {
                // Set mặc định nếu chưa có
                if (txtCheckinTime != null && txtCheckinTime.getText().isEmpty()) {
                    txtCheckinTime.setText(LocalDateTime.now().format(BOOKING_DATE_TIME_FMT));
                }
                if (txtCheckoutTime != null && txtCheckoutTime.getText().isEmpty()) {
                    txtCheckoutTime.setText(LocalDateTime.now().toLocalDate().plusDays(1).atTime(12, 0).format(BOOKING_DATE_TIME_FMT));
                }
            } else {
                if (dpWalkinDate != null && dpWalkinDate.getValue() == null) {
                    dpWalkinDate.setValue(LocalDate.now());
                }
                if (txtWalkinCheckinHour != null && txtWalkinCheckinHour.getText().trim().isEmpty()) {
                    LocalDateTime now = LocalDateTime.now().withSecond(0).withNano(0);
                    txtWalkinCheckinHour.setText(now.format(DateTimeFormatter.ofPattern("HH:mm")));
                }
                if (txtWalkinDurationHours != null && txtWalkinDurationHours.getText().trim().isEmpty()) {
                    txtWalkinDurationHours.setText("2");
                }
                updateWalkinDateTimeInputs();
            }
        }
        calculateTemporaryPrice();
    }

    private void initWalkinTimeListeners() {
        if (walkinTimeListenerInitialized) return;
        if (dpWalkinDate != null) {
            dpWalkinDate.valueProperty().addListener((obs, oldV, newV) -> updateWalkinDateTimeInputs());
        }
        if (txtWalkinCheckinHour != null) {
            txtWalkinCheckinHour.textProperty().addListener((obs, oldV, newV) -> updateWalkinDateTimeInputs());
        }
        if (txtWalkinDurationHours != null) {
            txtWalkinDurationHours.textProperty().addListener((obs, oldV, newV) -> updateWalkinDateTimeInputs());
        }
        walkinTimeListenerInitialized = true;
    }

    private void updateWalkinDateTimeInputs() {
        if (resolveCustomerMode() != CustomerBookingMode.WALKIN_CUSTOMER) return;
        if (isOvernightSelected()) return;
        if (dpWalkinDate == null || txtWalkinCheckinHour == null || txtWalkinDurationHours == null
                || txtCheckinTime == null || txtCheckoutTime == null) {
            return;
        }
        try {
            LocalDate date = dpWalkinDate.getValue();
            if (date == null) {
                date = LocalDate.now();
                dpWalkinDate.setValue(date);
            }

            String hhmm = txtWalkinCheckinHour.getText() == null ? "" : txtWalkinCheckinHour.getText().trim();
            LocalTime checkinTime;
            if (hhmm.matches("^\\d{1,2}$")) {
                int hourOnly = Integer.parseInt(hhmm);
                if (hourOnly < 0 || hourOnly > 23) throw new IllegalArgumentException();
                checkinTime = LocalTime.of(hourOnly, 0);
                txtWalkinCheckinHour.setText(String.format("%02d:00", hourOnly));
            } else {
                checkinTime = LocalTime.parse(hhmm, DateTimeFormatter.ofPattern("H:mm"));
            }

            int duration = Integer.parseInt(txtWalkinDurationHours.getText().trim());
            if (duration < 1) {
                throw new IllegalArgumentException();
            }

            LocalDateTime checkin = LocalDateTime.of(date, checkinTime);
            LocalDateTime checkout = checkin.plusHours(duration);

            txtCheckinTime.setText(checkin.format(BOOKING_DATE_TIME_FMT));
            txtCheckoutTime.setText(checkout.format(BOOKING_DATE_TIME_FMT));
            if (txtWalkinCheckoutDateTime != null) {
                txtWalkinCheckoutDateTime.setText(checkout.format(BOOKING_DATE_TIME_FMT));
            }
            if (lblWalkinTimeHint != null) {
                lblWalkinTimeHint.setStyle("-fx-text-fill: #16a34a; -fx-font-style: italic;");
                lblWalkinTimeHint.setText("Giờ trả phòng tự động theo giờ vào + số giờ ở.");
            }
        } catch (Exception ex) {
            if (txtWalkinCheckoutDateTime != null) {
                txtWalkinCheckoutDateTime.clear();
            }
            if (lblWalkinTimeHint != null) {
                lblWalkinTimeHint.setStyle("-fx-text-fill: #dc2626; -fx-font-style: italic;");
                lblWalkinTimeHint.setText("Dữ liệu chưa hợp lệ. Giờ vào dạng HH:mm và số giờ ở phải >= 1.");
            }
        }
    }

    @FXML
    public void initialize() {
        try {
        // Listener để tự động co giãn Gantt khi resize màn hình
        rootPane.widthProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal.doubleValue() > 100) {
                renderGanttChart();
            }
        });
        
        // Sử dụng Platform.runLater để đảm bảo rootPane đã được render và có width
        Platform.runLater(() -> {
            loadDataFromDB();
            if (rootPane.getWidth() > 100) {
                renderGanttChart();
            }
            handlePendingCustomerReturnFlows();
        });

        renderRightPanel();
        setupClock();
        initPayOS();

        // Set ngày hôm nay lên DatePicker
        if (datePickerSearch != null)
            datePickerSearch.setValue(LocalDate.now());

        setupFilters();
        
        // Theo dõi khách hàng mới từ KhachHangController (dành cho trường hợp nạp tay)
        checkLastAddedCustomer();
        
        initPaymentLogic();
        } catch (Exception e) {
            System.err.println("=== CRITICAL ERROR IN INITIALIZE ===");
            e.printStackTrace();
        }
    }

    // Được gọi mỗi lần màn hình Đặt phòng được hiển thị lại từ cache sidebar.
    public void onViewActivated() {
        Platform.runLater(this::handlePendingCustomerReturnFlows);
    }

    private void handlePendingCustomerReturnFlows() {
        if (isReturningFromCustomer) {
            if (!pendingSelectedRooms.isEmpty()) {
                selectedRooms.clear();
                selectedRooms.addAll(pendingSelectedRooms);
                pendingSelectedRooms.clear();
            }
            if (!pendingAvailableRooms.isEmpty()) {
                availableRoomsList.clear();
                availableRoomsList.addAll(pendingAvailableRooms);
                pendingAvailableRooms.clear();
            }
            isReturningFromCustomer = false;
            showNewBookingModal(null);
            // Tìm kh mới thêm
            checkLastAddedCustomer();
        }

        if (!isReturningFromCustomerForCheckin) {
            return;
        }

        if (bookingsList == null || bookingsList.isEmpty()) {
            loadDataFromDB();
        }

        LichDatPhongDto pendingBooking = null;
        for (LichDatPhongDto item : bookingsList) {
            if (item.maDatPhong.equals(pendingCheckinMaDatPhong) && item.maPhong.equals(pendingCheckinMaPhong)) {
                pendingBooking = item;
                break;
            }
        }

        // Nếu không thấy trong khung ngày hiện tại, tự nhảy lịch về ngày nhận phòng cần check-in.
        if (pendingBooking == null && pendingCheckinNgayNhan != null) {
            currentStartDate = pendingCheckinNgayNhan;
            if (datePickerSearch != null) {
                datePickerSearch.setValue(currentStartDate);
            }
            loadDataFromDB();
            for (LichDatPhongDto item : bookingsList) {
                if (item.maDatPhong.equals(pendingCheckinMaDatPhong) && item.maPhong.equals(pendingCheckinMaPhong)) {
                    pendingBooking = item;
                    break;
                }
            }
        }

        if (pendingBooking == null) {
            AlertUtils.showError("Lỗi", "Không tìm thấy phòng cần check-in sau khi quay lại từ Quản lý khách hàng.");
        } else {
            KhachHang handoffCustomer = com.levitim.gui.khachhang.KhachHangController.lastAddedCustomer;
            String prefill = null;
            if (handoffCustomer == null) {
                String handoffPhone = com.levitim.gui.khachhang.KhachHangController.lastAddedCustomerPhone;
                if (handoffPhone != null && !handoffPhone.isBlank()) {
                    handoffCustomer = khDAO.findByPhone(handoffPhone);
                }
            }
            if (handoffCustomer != null && handoffCustomer.getSoDienThoai() != null) {
                prefill = handoffCustomer.getSoDienThoai();
            }
            if ((prefill == null || prefill.isBlank()) && com.levitim.gui.khachhang.KhachHangController.lastAddedCustomerPhone != null) {
                prefill = com.levitim.gui.khachhang.KhachHangController.lastAddedCustomerPhone;
            }
            if (handoffCustomer == null && prefill != null && !prefill.isBlank()) {
                handoffCustomer = khDAO.findByPhone(prefill);
            }
            if (handoffCustomer == null) {
                handoffCustomer = khDAO.getLatestCustomer();
                if (prefill == null && handoffCustomer != null) {
                    prefill = handoffCustomer.getSoDienThoai();
                }
            }
            beginCheckinFlow(
                    pendingBooking,
                    null,
                    0,
                    prefill,
                    handoffCustomer
            );
            // Dùng xong dữ liệu handoff để tránh đổ nhầm cho flow sau.
            com.levitim.gui.khachhang.KhachHangController.lastAddedCustomer = null;
            com.levitim.gui.khachhang.KhachHangController.lastAddedCustomerPhone = null;
        }

        isReturningFromCustomerForCheckin = false;
        pendingCheckinMaDatPhong = null;
        pendingCheckinMaPhong = null;
        pendingCheckinNgayNhan = null;
    }

    private void setupFilters() {
        if (cbRoomType != null) {
            cbRoomType.getItems().clear();
            cbRoomType.getItems().add("Tất cả");
            List<com.levitim.entity.LoaiPhong> allTypes = loaiPhongDAO.findAll();
            for (com.levitim.entity.LoaiPhong lp : allTypes) {
                cbRoomType.getItems().add(lp.getTenLoaiPhong());
            }
            cbRoomType.setValue("Tất cả");
            cbRoomType.setOnAction(e -> loadDataFromDB());
        }
        if (cbStatus != null) {
            cbStatus.getItems().addAll("Tất cả", "Chờ nhận phòng", "Đang lưu trú", "Đang kiểm tra phòng", "Đã trả phòng", "Đã hủy", "Vắng mặt");
            cbStatus.setValue("Tất cả");
            cbStatus.setOnAction(e -> loadDataFromDB());
        }
        if (txtSearchBookingCode != null) {
            txtSearchBookingCode.textProperty().addListener((obs, oldV, newV) -> loadDataFromDB());
        }
        if (txtSearchRoomNumber != null) {
            txtSearchRoomNumber.textProperty().addListener((obs, oldV, newV) -> {
                loadDataFromDB();
            });
        }
    }

    private void initPayOS() {
        try {
            String clientId = com.levitim.utils.ConfigUtils.getProperty("payos.client.id");
            String apiKey = com.levitim.utils.ConfigUtils.getProperty("payos.api.key");
            String checksumKey = com.levitim.utils.ConfigUtils.getProperty("payos.checksum.key");

            if (clientId != null && apiKey != null && checksumKey != null) {
                this.payOS = new PayOS(clientId, apiKey, checksumKey);
            }
        } catch (Exception e) {
            System.err.println("Lỗi khởi tạo PayOS: " + e.getMessage());
        }
    }

    private void loadDataFromDB() {
        // Lấy toàn bộ phòng về
        List<PhongDto> allRooms = bookingDAO.getAllRooms();

        // Lấy booking trong khoảng thời gian hiện tại
        LocalDate endDate = currentStartDate.plusDays(DAYS_TO_SHOW);
        List<LichDatPhongDto> rawBookings = bookingDAO.getBookingsBetweenDates(currentStartDate, endDate);
        
        // Filter Logic
        roomsList = new ArrayList<>();
        String searchBookingCode = txtSearchBookingCode != null ? txtSearchBookingCode.getText().trim().toLowerCase() : "";
        String searchRoomNo = txtSearchRoomNumber != null ? txtSearchRoomNumber.getText().trim().toLowerCase() : "";
        String searchStatus = (cbStatus != null && cbStatus.getValue() != null) ? cbStatus.getValue() : "Tất cả";
        String searchType = (cbRoomType != null && cbRoomType.getValue() != null) ? cbRoomType.getValue() : "Tất cả";

        bookingsList = new ArrayList<>();
        for (LichDatPhongDto booking : rawBookings) {
            String normalizedStatus = chuanHoaTrangThaiGantt(booking.trangThai);
            boolean matchBookingCode = searchBookingCode.isEmpty()
                    || (booking.maDatPhong != null && booking.maDatPhong.toLowerCase().contains(searchBookingCode));
            boolean matchRoom = searchRoomNo.isEmpty()
                    || (booking.maPhong != null && booking.maPhong.toLowerCase().contains(searchRoomNo));
            boolean matchStatus = "Tất cả".equals(searchStatus) || khopTrangThaiLoc(searchStatus, normalizedStatus);
            if (matchBookingCode && matchRoom && matchStatus) {
                booking.trangThai = normalizedStatus;
                bookingsList.add(booking);
            }
        }
        
        for (PhongDto r : allRooms) {
            boolean matchesNo = searchRoomNo.isEmpty() || r.tenPhong.toLowerCase().contains(searchRoomNo);
            
            boolean matchesType = "Tất cả".equals(searchType) || 
                                  (r.loaiPhong != null && r.loaiPhong.contains(searchType));
                                  
            // Bộ lọc trạng thái mới áp dụng theo trạng thái ChiTietPhieuDatPhong ở bookingsList.
            // Không lọc room inventory theo trạng thái Phong để tránh che mất các block theo mã phiếu.
            boolean matchesStatus = true;
            
            if (matchesNo && matchesType && matchesStatus) {
                roomsList.add(r);
            }
        }

        // Luôn đảm bảo các phòng đang có booking trong khoảng ngày xem sẽ xuất hiện trên Gantt,
        // kể cả khi filter trạng thái hiện tại không khớp.
        for (LichDatPhongDto booking : bookingsList) {
            boolean exists = false;
            for (PhongDto room : roomsList) {
                if (room.maPhong.equals(booking.maPhong)) {
                    exists = true;
                    break;
                }
            }
            if (!exists) {
                for (PhongDto room : allRooms) {
                    if (room.maPhong.equals(booking.maPhong)) {
                        roomsList.add(room);
                        break;
                    }
                }
            }
        }

        renderGanttChart();
        renderBottomPanel(allRooms); // Pass allRooms to keep accurate totals in cards even when filtered

        // ComboBox loại phòng filter trong form đặt phòng 
        if (cbxLoaiPhongFilter != null && cbxLoaiPhongFilter.getItems().isEmpty()) {
            cbxLoaiPhongFilter.getItems().add("Tất cả loại phòng");
            List<com.levitim.entity.LoaiPhong> allTypes = loaiPhongDAO.findAll();
            for (com.levitim.entity.LoaiPhong lp : allTypes) {
                cbxLoaiPhongFilter.getItems().add(lp.getTenLoaiPhong());
            }
            cbxLoaiPhongFilter.setValue("Tất cả loại phòng");
        }
    }

    @FXML
    public void handleNextDate(ActionEvent event) {
        currentStartDate = currentStartDate.plusDays(DAYS_TO_SHOW); 
        if (datePickerSearch != null)
            datePickerSearch.setValue(currentStartDate);
        loadDataFromDB();
    }

    @FXML
    public void handlePrevDate(ActionEvent event) {
        currentStartDate = currentStartDate.minusDays(DAYS_TO_SHOW); 
        if (datePickerSearch != null)
            datePickerSearch.setValue(currentStartDate);
        loadDataFromDB();
    }

    @FXML
    public void handleDateJump(ActionEvent event) {
        if (datePickerSearch != null && datePickerSearch.getValue() != null) {
            currentStartDate = datePickerSearch.getValue();
            loadDataFromDB();
        }
    }

    private void renderGanttChart() {
        // Guard: Nếu chưa có chiều rộng thì không vẽ để tránh ArithmeticException hoặc lỗi layout
        if (rootPane == null || rootPane.getWidth() < 100) return;

        dateHeaderBox.getChildren().clear();
        roomColumnBox.getChildren().clear();
        timelineArea.getChildren().clear();

        // 1. Tính toán độ rộng cột ngày linh hoạt - Đảm bảo không có scroll ngang
        // Trừ đi: outer ScrollPane padding (40) + timeline-container padding (48) + border (2) + scrollbar (17) + safety (3)
        double totalPadding = 110;
        double totalAvailableWidth = rootPane.getWidth() - ROOM_COL_WIDTH - totalPadding;
        
        // Luôn chia đều cho DAYS_TO_SHOW để vừa khít màn hình
        dayWidthAdjusted = (int) Math.floor(totalAvailableWidth / DAYS_TO_SHOW);
        
        // Giới hạn tối thiểu để ko bị quá nhỏ
        if (dayWidthAdjusted < 60) dayWidthAdjusted = 60; 

        double totalTimelineWidth = DAYS_TO_SHOW * dayWidthAdjusted;
        
        timelineArea.setMinWidth(totalTimelineWidth);
        timelineArea.setPrefWidth(totalTimelineWidth);
        timelineArea.setMaxWidth(totalTimelineWidth);
        
        dateHeaderBox.setMinWidth(totalTimelineWidth);
        dateHeaderBox.setPrefWidth(totalTimelineWidth);
        dateHeaderBox.setMaxWidth(totalTimelineWidth);
        
        // Cố định chiều rộng cột phòng
        roomColumnBox.setMinWidth(ROOM_COL_WIDTH);
        roomColumnBox.setPrefWidth(ROOM_COL_WIDTH);
        roomColumnBox.setMaxWidth(ROOM_COL_WIDTH);

        // 1. Vẽ Header Ngày Tháng
        for (int i = 0; i < DAYS_TO_SHOW; i++) {
            LocalDate d = currentStartDate.plusDays(i);
            VBox headerCell = new VBox(2);
            headerCell.setAlignment(Pos.CENTER);
            headerCell.setPrefWidth(dayWidthAdjusted);
            headerCell.setMinWidth(dayWidthAdjusted);
            headerCell.getStyleClass().add("date-header-cell");

            Label lblDay = new Label(String.valueOf(d.getDayOfMonth()));
            lblDay.getStyleClass().add("gantt-day-lbl");

            Label lblDow = new Label("Thứ " + (d.getDayOfWeek().getValue() + 1));
            if (d.getDayOfWeek().getValue() == 7)
                lblDow.setText("Chủ Nhật");
            if (d.getDayOfWeek().getValue() == 6)
                lblDow.setText("Thứ Bảy");
            lblDow.getStyleClass().add("gantt-dow-lbl");

            headerCell.getChildren().addAll(lblDay, lblDow);
            dateHeaderBox.getChildren().add(headerCell);
        }

        // 2. Vẽ Lưới Grid
        for (int i = 0; i <= DAYS_TO_SHOW; i++) {
            Line vLine = new Line(i * dayWidthAdjusted, 0, i * dayWidthAdjusted, roomsList.size() * ROW_HEIGHT);
            vLine.getStyleClass().add("timeline-grid-line");
            timelineArea.getChildren().add(vLine);
        }
        for (int i = 0; i <= roomsList.size(); i++) {
            Line hLine = new Line(0, i * ROW_HEIGHT, DAYS_TO_SHOW * dayWidthAdjusted, i * ROW_HEIGHT);
            hLine.getStyleClass().add("timeline-row-line");
            timelineArea.getChildren().add(hLine);
        }

        // 3. Vẽ Cột Phòng Bên Trái
        for (int i = 0; i < roomsList.size(); i++) {
            PhongDto r = roomsList.get(i);
            VBox roomCell = new VBox();
            roomCell.setPrefHeight(ROW_HEIGHT);
            roomCell.setPrefWidth(ROOM_COL_WIDTH);
            roomCell.setMinWidth(ROOM_COL_WIDTH);
            roomCell.setMaxWidth(ROOM_COL_WIDTH);
            roomCell.setAlignment(Pos.CENTER_LEFT);
            roomCell.getStyleClass().add("room-column-cell");

            Label lblRoom = new Label(r.tenPhong);
            lblRoom.getStyleClass().add("room-name-lbl");
            Label lblType = new Label(r.loaiPhong);
            lblType.getStyleClass().addAll("text-xs", "text-slate-400");


            roomCell.getChildren().addAll(lblRoom, lblType);
            roomColumnBox.getChildren().add(roomCell);
        }

        // 4. Vẽ CÁC KHỐI TIMELINE ĐẶT PHÒNG
        for (LichDatPhongDto b : bookingsList) {
            createBookingBlock(b);
        }
    }

    private void renderRightPanel() {
        if (vboxCheckinToday == null || vboxCheckoutToday == null)
            return;
        vboxCheckinToday.getChildren().clear();
        vboxCheckoutToday.getChildren().clear();

        HBox row1 = createCheckInOutRow("TB", "Trần Thị B", "Deluxe - P.301", "14:30", "#3b82f6");
        HBox row2 = createCheckInOutRow("LC", "Lê Văn C", "Suite - P.501", "15:00", "#e11d48");
        vboxCheckinToday.getChildren().addAll(row1, row2);

        HBox row3 = createCheckInOutRow("HE", "Hoàng Minh E", "Deluxe - P.202", "11:00", "#f59e0b");
        vboxCheckoutToday.getChildren().add(row3);
    }

    private HBox createCheckInOutRow(String shortName, String name, String sub, String time, String colorStr) {
        HBox row = new HBox(10);
        row.setAlignment(Pos.CENTER_LEFT);

        StackPane avatarBox = new StackPane();
        javafx.scene.shape.Circle avt = new javafx.scene.shape.Circle(15,
                javafx.scene.paint.Color.web(colorStr).deriveColor(0, 1, 1, 0.15));
        Label lblShort = new Label(shortName);
        lblShort.setStyle("-fx-text-fill: " + colorStr + "; -fx-font-size: 11px; -fx-font-weight: bold;");
        avatarBox.getChildren().addAll(avt, lblShort);

        VBox infoBox = new VBox(2);
        Label lblName = new Label(name);
        lblName.setStyle("-fx-font-weight: bold; -fx-font-size: 11px;");
        Label lblSub = new Label(sub);
        lblSub.setStyle("-fx-text-fill: #94a3b8; -fx-font-size: 10px;");
        infoBox.getChildren().addAll(lblName, lblSub);

        Region r = new Region();
        HBox.setHgrow(r, Priority.ALWAYS);

        Label lblTime = new Label(time);
        lblTime.setStyle("-fx-text-fill: #3b82f6; -fx-font-size: 10px;");

        row.getChildren().addAll(avatarBox, infoBox, r, lblTime);
        return row;
    }

    private void renderBottomPanel(List<PhongDto> allRooms) {
        if (fpRoomTypeCards == null)
            return;
        fpRoomTypeCards.getChildren().clear();

        java.util.List<com.levitim.entity.LoaiPhong> allTypes = loaiPhongDAO.findAll();
        
        for (com.levitim.entity.LoaiPhong type : allTypes) {
            String typeName = type.getTenLoaiPhong();
            VBox card = new VBox();
            card.getStyleClass().add("room-type-card");
            card.setCursor(javafx.scene.Cursor.HAND);
            card.setOnMouseClicked(e -> showRoomTypeDetails(type));

            HBox header = new HBox();
            header.getStyleClass().add("room-type-header");
            header.setAlignment(Pos.CENTER_LEFT);

            Label titleLabel = new Label(typeName);
            titleLabel.getStyleClass().add("room-type-name");
            titleLabel.setWrapText(true); // Đảm bảo hiện full tên
            
            Region spacer = new Region();
            HBox.setHgrow(spacer, Priority.ALWAYS);
            
            int total = 0;
            int avail = 0;
            for (PhongDto p : allRooms) {
                if (typeName.equals(p.loaiPhong)) {
                    total++;
                    if ("PhongTrong".equals(p.trangThaiSuDung) || "Trống".equals(p.trangThaiSuDung) || p.trangThaiSuDung == null) {
                        avail++;
                    }
                }
            }
            
            Label statsPill = new Label(avail + "/" + total + " trống");
            statsPill.getStyleClass().add("room-type-stats-pill");
            if (avail == 0 && total > 0) {
                 statsPill.setStyle("-fx-background-color: #fee2e2; -fx-text-fill: #e11d48;");
            }
            
            header.getChildren().addAll(titleLabel, spacer, statsPill);

            HBox priceBox = new HBox(5);
            priceBox.setAlignment(Pos.BOTTOM_LEFT);
            com.levitim.entity.BangGia gia = bangGiaDAO.findPrice(type.getMaLoaiPhong(), "NghiDem");
            Double p = (gia != null) ? gia.getDonGia() : 0.0;
            
            Label priceLbl = new Label(formatter.format(p));
            priceLbl.getStyleClass().add("price-tag");
            Label unitLbl = new Label("đ / đêm");
            unitLbl.getStyleClass().add("price-unit");
            priceBox.getChildren().addAll(priceLbl, unitLbl);

            ProgressBar pb = new ProgressBar(total > 0 ? (double) avail / total : 0);
            pb.setMaxWidth(Double.MAX_VALUE);
            pb.getStyleClass().add("availability-bar");
            if (avail == 0) pb.getStyleClass().add("bar-amber");
            else if (avail == total) pb.getStyleClass().add("bar-emerald");

            Button actionBtn = new Button("Chi tiết giá");
            actionBtn.getStyleClass().add("card-action-btn");
            actionBtn.setMaxWidth(Double.MAX_VALUE);
            actionBtn.setOnAction(e -> showRoomTypeDetails(type));

            card.getChildren().addAll(header, priceBox, pb, actionBtn);
            fpRoomTypeCards.getChildren().add(card);
        }
    }

    private void showRoomTypeDetails(com.levitim.entity.LoaiPhong lp) {
        if (overlayRoomTypeDetails == null) return;
        
        lblDetailTypeName.setText(lp.getTenLoaiPhong().toUpperCase());
        lblDetailCapacity.setText("Sức chứa tối đa: " + lp.getSoLuongKhachToiDa() + " người");
        
        // Load giá từ DB
        java.util.List<com.levitim.entity.BangGia> prices = bangGiaDAO.findByLoaiPhong(lp.getMaLoaiPhong());
        
        lblPriceHourly.setText("---");
        lblPriceNightly.setText("---");
        lblPriceDaily.setText("---");
        
        for (com.levitim.entity.BangGia bg : prices) {
            String formatted = formatter.format(bg.getDonGia()) + "đ";
            if ("NghiGio".equals(bg.getLoaiThue())) lblPriceHourly.setText(formatted);
            else if ("NghiDem".equals(bg.getLoaiThue())) lblPriceNightly.setText(formatted);
            else if ("NghiNgay".equals(bg.getLoaiThue())) lblPriceDaily.setText(formatted);
        }
        
        overlayRoomTypeDetails.setVisible(true);
        // Animation subtle
        overlayRoomTypeDetails.setOpacity(0);
        javafx.animation.FadeTransition ft = new javafx.animation.FadeTransition(javafx.util.Duration.millis(300), overlayRoomTypeDetails);
        ft.setFromValue(0);
        ft.setToValue(1);
        ft.play();
    }

    @FXML
    private void closeRoomTypeDetails() {
        if (overlayRoomTypeDetails != null) {
            javafx.animation.FadeTransition ft = new javafx.animation.FadeTransition(javafx.util.Duration.millis(200), overlayRoomTypeDetails);
            ft.setFromValue(1);
            ft.setToValue(0);
            ft.setOnFinished(e -> overlayRoomTypeDetails.setVisible(false));
            ft.play();
        }
    }

    private void createBookingBlock(LichDatPhongDto b) {
        long daysOffset = ChronoUnit.DAYS.between(currentStartDate, b.ngayNhan);
        long endOffset = daysOffset + b.durationDays;

        // Nếu cục đặt phòng này nằm hoàn toàn ngoài 7 ngày đang xem -> Bỏ qua không render
        if (endOffset <= 0 || daysOffset >= DAYS_TO_SHOW) {
            return;
        }

        double xPos = Math.max(0, daysOffset * dayWidthAdjusted);
        double endPos = Math.min(DAYS_TO_SHOW * dayWidthAdjusted, endOffset * dayWidthAdjusted);
        double width = endPos - xPos - 6;

        HBox block = new HBox();
        block.setAlignment(Pos.CENTER_LEFT);
        block.getStyleClass().add("booking-block");
        refreshBlockStyle(block, b.trangThai);

        block.setPrefWidth(width);
        block.setPrefHeight(ROW_HEIGHT - 16);

        if (width > 40) { // Đủ rộng mới chèn được Text
            Label lblText = new Label(b.tenKhachHang);
            lblText.getStyleClass().add("booking-text");
            block.getChildren().add(lblText);
        }

        // Tìm vị trí dòng của phòng
        int rIdx = -1;
        for (int i = 0; i < roomsList.size(); i++) {
            if (roomsList.get(i).maPhong.equals(b.maPhong)) {
                rIdx = i;
                break;
            }
        }
        if (rIdx == -1)
            return; // Khong tim thay phong tren luoi

        AnchorPane.setLeftAnchor(block, xPos + 3);
        AnchorPane.setTopAnchor(block, (double) rIdx * ROW_HEIGHT + 8);

        setupContextMenuForBlock(block, b, rIdx);
        timelineArea.getChildren().add(block);
    }

    private String chuanHoaTrangThaiGantt(String rawStatus) {
        if (rawStatus == null || rawStatus.isBlank()) {
            return "ChoNhanPhong";
        }
        return switch (rawStatus) {
            case "DAT_TRUOC", "ChoNhanPhong" -> "ChoNhanPhong";
            case "DANG_O", "DaNhanPhong", "DangLuuTru" -> "DangLuuTru";
            case "DangKiemTraPhong" -> "DangKiemTraPhong";
            case "DaTraPhong" -> "DaTraPhong";
            case "DaHuy" -> "DaHuy";
            case "VangMat" -> "VangMat";
            default -> rawStatus;
        };
    }

    private boolean khopTrangThaiLoc(String luaChonLoc, String trangThaiChuan) {
        return switch (luaChonLoc) {
            case "Chờ nhận phòng" -> "ChoNhanPhong".equals(trangThaiChuan);
            case "Đang lưu trú" -> "DangLuuTru".equals(trangThaiChuan);
            case "Đang kiểm tra phòng" -> "DangKiemTraPhong".equals(trangThaiChuan);
            case "Đã trả phòng" -> "DaTraPhong".equals(trangThaiChuan);
            case "Đã hủy" -> "DaHuy".equals(trangThaiChuan);
            case "Vắng mặt" -> "VangMat".equals(trangThaiChuan);
            default -> true;
        };
    }

    private void refreshBlockStyle(HBox block, String status) {
        String normalizedStatus = chuanHoaTrangThaiGantt(status);
        block.getStyleClass().removeAll(
                "status-dat-truoc",
                "status-dang-o",
                "status-dang-kiem-tra",
                "status-da-tra",
                "status-da-huy",
                "status-vang-mat"
        );
        switch (normalizedStatus) {
            case "ChoNhanPhong" -> block.getStyleClass().add("status-dat-truoc");
            case "DangLuuTru" -> block.getStyleClass().add("status-dang-o");
            case "DangKiemTraPhong" -> block.getStyleClass().add("status-dang-kiem-tra");
            case "DaTraPhong" -> block.getStyleClass().add("status-da-tra");
            case "DaHuy" -> block.getStyleClass().add("status-da-huy");
            case "VangMat" -> block.getStyleClass().add("status-vang-mat");
            default -> block.getStyleClass().add("status-dat-truoc");
        }
    }

    private void setupContextMenuForBlock(HBox block, LichDatPhongDto b, int rIdx) {
        ContextMenu ctx = new ContextMenu();
        String normalizedStatus = chuanHoaTrangThaiGantt(b.trangThai);
        if ("ChoNhanPhong".equals(normalizedStatus)) {
            MenuItem itemCheckin = new MenuItem("Nhận phòng (Check-in)");
            itemCheckin.setOnAction(e -> beginCheckinFlow(b, block, rIdx, null, null));
            MenuItem itemChangeRoom = new MenuItem("Đổi phòng (Room change)");
            itemChangeRoom.setOnAction(e -> showChangeRoomFlow(b));
            MenuItem itemCancelBooking = new MenuItem("Hủy phòng (Cancellation)");
            itemCancelBooking.setOnAction(e -> cancelPendingRoomFlow(b));
            MenuItem itemNoShow = new MenuItem("Đánh dấu vắng mặt");
            itemNoShow.setOnAction(e -> showNoShowOptions(b));
            ctx.getItems().add(itemCheckin);
            ctx.getItems().add(itemChangeRoom);
            ctx.getItems().add(itemCancelBooking);
            ctx.getItems().add(itemNoShow);
        } else if ("DangLuuTru".equals(normalizedStatus)) {
            MenuItem itemChangeRoom = new MenuItem("Đổi phòng (Room change)");
            itemChangeRoom.setOnAction(e -> showChangeRoomFlow(b));
            MenuItem itemCheckRoom = new MenuItem("Kiểm tra phòng");
            itemCheckRoom.setOnAction(e -> AlertUtils.showInfo("Thông báo", "Vui lòng dùng luồng kiểm tra phòng ở màn hình chi tiết để ghi nhận thời gian trả thực tế."));
            MenuItem itemCheckout = new MenuItem("Trả phòng / Thanh toán");
            itemCheckout.setOnAction(e -> {
                currentProcessingBlock = block;
                currentProcessingBooking = b;
                // Bỏ qua modal "overlayCheckout" bị hardcode cũ
                // Trực tiếp mở modal hóa đơn checkout đầy đủ đã tích hợp tính toán và QR
                showCheckoutInvoice(b);
            });
            
            MenuItem itemService = new MenuItem("Đặt dịch vụ");
            itemService.setOnAction(e -> {
                showServiceOrderModal(b);
            });
            
            ctx.getItems().add(itemChangeRoom);
            ctx.getItems().add(itemCheckRoom);
            ctx.getItems().add(itemCheckout);
            ctx.getItems().add(itemService);
        } else if ("DangKiemTraPhong".equals(normalizedStatus)) {
            MenuItem itemCheckout = new MenuItem("Trả phòng / Thanh toán");
            itemCheckout.setOnAction(e -> {
                currentProcessingBlock = block;
                currentProcessingBooking = b;
                showCheckoutInvoice(b);
            });
            ctx.getItems().add(itemCheckout);
        }
        MenuItem itemDetail = new MenuItem("Xem chi tiết");
        itemDetail.setOnAction(e -> showExistingBookingDetail(b));
        ctx.getItems().add(itemDetail);

        block.setOnContextMenuRequested(event -> ctx.show(block, event.getScreenX(), event.getScreenY()));
        block.setOnMouseClicked(event -> {
            if (event.getButton().name().equals("PRIMARY"))
                ctx.show(block, event.getScreenX(), event.getScreenY());
        });
    }

    private void cancelPendingRoomFlow(LichDatPhongDto booking) {
        long hoursBeforeCheckin = java.time.Duration.between(LocalDateTime.now(), booking.ngayNhan.atTime(14, 0)).toHours();
        String policyText;
        if (hoursBeforeCheckin >= 72) {
            policyText = "Hủy trước 72 giờ: hoàn 100% tiền cọc.";
        } else if (hoursBeforeCheckin >= 48) {
            policyText = "Hủy từ 48 giờ đến dưới 72 giờ: hoàn 50% tiền cọc, giữ lại 50% vào doanh thu.";
        } else {
            policyText = "Hủy dưới 48 giờ: không hoàn tiền cọc (toàn bộ cọc ghi nhận doanh thu).";
        }

        Dialog<ButtonType> confirm = new Dialog<>();
        confirm.setTitle("Xác nhận hủy phòng");
        confirm.setHeaderText(null);
        confirm.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        confirm.getDialogPane().setStyle("-fx-background-color: #f8fafc;");
        confirm.getDialogPane().setPrefWidth(620);
        Button closeBtn = (Button) confirm.getDialogPane().lookupButton(ButtonType.CLOSE);
        if (closeBtn != null) {
            closeBtn.setVisible(false);
            closeBtn.setManaged(false);
        }

        VBox card = new VBox(12);
        card.setStyle("-fx-background-color: white; -fx-background-radius: 12; -fx-border-radius: 12; -fx-border-color: #e2e8f0; -fx-padding: 16;");
        Label title = new Label("HỦY ĐẶT PHÒNG - " + booking.maPhong);
        title.setStyle("-fx-font-size: 20px; -fx-font-weight: bold; -fx-text-fill: #e11d48;");
        Label info = new Label("Mã phiếu: " + booking.maDatPhong + "\nKhách: " + booking.tenKhachHang);
        info.setStyle("-fx-font-size: 13px; -fx-text-fill: #334155;");
        Label policy = new Label(policyText);
        policy.setWrapText(true);
        policy.setStyle("-fx-font-size: 13px; -fx-text-fill: #0f172a; -fx-background-color: #fff7ed; -fx-padding: 10; -fx-background-radius: 8; -fx-border-color: #fed7aa; -fx-border-radius: 8;");

        Button btnCancel = new Button("Không hủy");
        btnCancel.setStyle("-fx-background-color: white; -fx-text-fill: #334155; -fx-border-color: #cbd5e1; -fx-border-radius: 8; -fx-background-radius: 8; -fx-padding: 8 16; -fx-font-weight: bold;");
        Button btnOk = new Button("Xác nhận hủy phòng");
        btnOk.setStyle("-fx-background-color: #ef4444; -fx-text-fill: white; -fx-border-radius: 8; -fx-background-radius: 8; -fx-padding: 8 16; -fx-font-weight: bold;");
        HBox actions = new HBox(10, btnCancel, btnOk);
        actions.setAlignment(Pos.CENTER_RIGHT);

        final boolean[] approved = {false};
        btnCancel.setOnAction(e -> confirm.close());
        btnOk.setOnAction(e -> {
            approved[0] = true;
            confirm.close();
        });

        card.getChildren().addAll(title, info, policy, actions);
        confirm.getDialogPane().setContent(card);
        confirm.showAndWait();
        if (!approved[0]) return;

        var currentUser = com.levitim.utils.SessionManager.getInstance().getCurrentUser();
        String maNV = currentUser != null ? currentUser.getMaNhanVien() : "NV001";
        var currentShift = chiTietCaLamDao.findCurrentShift(maNV);
        String maShift = currentShift != null ? currentShift.getMaChiTietCaLam() : "CTCL025";

        boolean success = bookingDAO.cancelPendingRoom(booking.maDatPhong, booking.maPhong, maShift, maNV);
        if (success) {
            AlertUtils.showInfo("Thành công", "Đã hủy phòng " + booking.maPhong + ".\n" + policyText);
            loadDataFromDB();
        } else {
            AlertUtils.showError("Lỗi", "Không thể hủy phòng. Vui lòng kiểm tra trạng thái đặt phòng.");
        }
    }

    private void showChangeRoomFlow(LichDatPhongDto booking) {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Phiếu đổi phòng - " + booking.maPhong);
        dialog.setHeaderText(null);
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        dialog.getDialogPane().setStyle("-fx-background-color: linear-gradient(to bottom right, #f8fafc, #f1f5f9);");
        dialog.getDialogPane().setPrefWidth(1020);
        dialog.getDialogPane().setPrefHeight(760);
        dialog.getDialogPane().setMinWidth(980);
        dialog.getDialogPane().setMinHeight(700);
        Button closeBtn = (Button) dialog.getDialogPane().lookupButton(ButtonType.CLOSE);
        if (closeBtn != null) {
            closeBtn.setText("Đóng");
            closeBtn.setStyle("-fx-background-color: white; -fx-border-color: #cbd5e1; -fx-border-radius: 8; -fx-background-radius: 8; -fx-padding: 8 16; -fx-text-fill: #334155;");
        }

        VBox wrapper = new VBox(16);
        wrapper.setFillWidth(true);
        wrapper.setStyle("-fx-background-color: white; -fx-background-radius: 14; -fx-border-radius: 14; -fx-border-color: #e2e8f0; -fx-padding: 20;");

        VBox headerCard = new VBox(8);
        headerCard.setStyle("-fx-background-color: #eef2ff; -fx-background-radius: 12; -fx-padding: 12 14;");
        Label title = new Label("PHIẾU ĐỔI PHÒNG");
        title.setStyle("-fx-font-size: 22px; -fx-font-weight: 800; -fx-text-fill: #4338ca;");
        HBox badgeRow = new HBox(8);
        badgeRow.setAlignment(Pos.CENTER_LEFT);
        Label badgeRule = new Label("Chỉ đổi cùng/giá cao hơn");
        badgeRule.setStyle("-fx-background-color: #dbeafe; -fx-text-fill: #1d4ed8; -fx-background-radius: 999; -fx-padding: 4 10; -fx-font-size: 11px; -fx-font-weight: 700;");
        Label badgeStatus = new Label("Phòng mới phải còn trống");
        badgeStatus.setStyle("-fx-background-color: #dcfce7; -fx-text-fill: #166534; -fx-background-radius: 999; -fx-padding: 4 10; -fx-font-size: 11px; -fx-font-weight: 700;");
        badgeRow.getChildren().addAll(badgeRule, badgeStatus);
        Label bookingInfo = new Label("Mã đặt phòng: " + booking.maDatPhong + "  |  Phòng hiện tại: " + booking.maPhong + "  |  Khách: " + booking.tenKhachHang);
        bookingInfo.setStyle("-fx-font-size: 13px; -fx-text-fill: #1e293b; -fx-font-weight: 700;");
        headerCard.getChildren().addAll(title, badgeRow, bookingInfo);

        TableView<PhongDoiDto> tblRooms = new TableView<>();
        tblRooms.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        TableColumn<PhongDoiDto, String> colMa = new TableColumn<>("Mã phòng mới");
        colMa.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().maPhong));
        TableColumn<PhongDoiDto, String> colTen = new TableColumn<>("Tên phòng");
        colTen.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().tenPhong));
        TableColumn<PhongDoiDto, String> colLoai = new TableColumn<>("Loại phòng");
        colLoai.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().loaiPhong));
        TableColumn<PhongDoiDto, Double> colGia = new TableColumn<>("Giá phòng mới");
        colGia.setCellValueFactory(data -> new SimpleObjectProperty<>(data.getValue().donGiaMoi));
        colGia.setCellFactory(c -> new TableCell<>() {
            @Override
            protected void updateItem(Double item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : formatter.format(item) + "đ");
            }
        });
        TableColumn<PhongDoiDto, Double> colDiff = new TableColumn<>("Chênh lệch");
        colDiff.setCellValueFactory(data -> new SimpleObjectProperty<>(data.getValue().chenhLech));
        colDiff.setCellFactory(c -> new TableCell<>() {
            @Override
            protected void updateItem(Double item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle("");
                    return;
                }
                setText((item >= 0 ? "+" : "") + formatter.format(item) + "đ");
                setStyle(item > 0 ? "-fx-text-fill:#dc2626; -fx-font-weight:700;" : "-fx-text-fill:#16a34a; -fx-font-weight:700;");
            }
        });
        tblRooms.getColumns().add(colMa);
        tblRooms.getColumns().add(colTen);
        tblRooms.getColumns().add(colLoai);
        tblRooms.getColumns().add(colGia);
        tblRooms.getColumns().add(colDiff);
        tblRooms.setPlaceholder(new Label("Không có phòng phù hợp để đổi."));
        tblRooms.setMinHeight(320);
        tblRooms.setPrefHeight(360);
        tblRooms.setStyle("-fx-background-color: white; -fx-border-color: #e2e8f0; -fx-border-radius: 10; -fx-background-radius: 10; -fx-font-size: 13px;");

        ObservableList<PhongDoiDto> allRoomOptions = FXCollections.observableArrayList();
        ObservableList<PhongDoiDto> roomOptions = FXCollections.observableArrayList();
        allRoomOptions.setAll(bookingDAO.getAvailableUpgradeRooms(booking.maDatPhong, booking.maPhong));
        roomOptions.setAll(allRoomOptions);
        tblRooms.setItems(roomOptions);

        TextField txtRoomSearch = new TextField();
        txtRoomSearch.setPromptText("Tìm theo mã/tên phòng...");
        txtRoomSearch.setStyle("-fx-background-radius: 10; -fx-border-radius: 10; -fx-border-color: #e2e8f0; -fx-padding: 10 12;");
        HBox.setHgrow(txtRoomSearch, Priority.ALWAYS);

        ComboBox<String> cbLoaiPhongFilter = new ComboBox<>();
        cbLoaiPhongFilter.setPrefWidth(210);
        cbLoaiPhongFilter.setStyle("-fx-background-radius: 10; -fx-border-radius: 10; -fx-border-color: #e2e8f0;");
        cbLoaiPhongFilter.getItems().add("Tất cả loại phòng");
        for (PhongDoiDto d : allRoomOptions) {
            if (d.loaiPhong != null && !cbLoaiPhongFilter.getItems().contains(d.loaiPhong)) {
                cbLoaiPhongFilter.getItems().add(d.loaiPhong);
            }
        }
        cbLoaiPhongFilter.getSelectionModel().selectFirst();

        Runnable applyRoomFilter = () -> {
            String kw = txtRoomSearch.getText() == null ? "" : txtRoomSearch.getText().trim().toLowerCase();
            String loai = cbLoaiPhongFilter.getValue();
            roomOptions.setAll(allRoomOptions.filtered(item -> {
                boolean matchKeyword = kw.isBlank()
                        || (item.maPhong != null && item.maPhong.toLowerCase().contains(kw))
                        || (item.tenPhong != null && item.tenPhong.toLowerCase().contains(kw));
                boolean matchType = loai == null || loai.equals("Tất cả loại phòng")
                        || (item.loaiPhong != null && item.loaiPhong.equalsIgnoreCase(loai));
                return matchKeyword && matchType;
            }));
        };
        txtRoomSearch.textProperty().addListener((obs, o, n) -> applyRoomFilter.run());
        cbLoaiPhongFilter.valueProperty().addListener((obs, o, n) -> applyRoomFilter.run());

        HBox filterRow = new HBox(10, txtRoomSearch, cbLoaiPhongFilter);
        filterRow.setAlignment(Pos.CENTER_LEFT);

        VBox tableCard = new VBox(8);
        tableCard.setStyle("-fx-background-color: #ffffff; -fx-background-radius: 12; -fx-border-color: #e2e8f0; -fx-border-radius: 12; -fx-padding: 10;");
        Label lblTableHint = new Label("Danh sách phòng khả dụng (cuộn để xem thêm)");
        lblTableHint.setStyle("-fx-font-size: 12px; -fx-text-fill: #64748b; -fx-font-weight: 700;");
        VBox.setVgrow(tblRooms, Priority.ALWAYS);
        tableCard.getChildren().addAll(lblTableHint, tblRooms);

        VBox summaryCard = new VBox(6);
        summaryCard.setStyle("-fx-background-color: #f8fafc; -fx-background-radius: 10; -fx-padding: 10 12; -fx-border-color: #e2e8f0; -fx-border-radius: 10;");
        Label lblSelected = new Label("Chưa chọn phòng mới.");
        lblSelected.setStyle("-fx-font-size: 12px; -fx-text-fill: #475569;");
        Label lblPayment = new Label("Không cần thu thêm.");
        lblPayment.setStyle("-fx-font-size: 12px; -fx-text-fill: #16a34a; -fx-font-weight: 700;");
        summaryCard.getChildren().addAll(lblSelected, lblPayment);

        VBox paymentCard = new VBox(10);
        paymentCard.setStyle("-fx-background-color: #f8fafc; -fx-background-radius: 10; -fx-padding: 12; -fx-border-color: #e2e8f0; -fx-border-radius: 10;");
        paymentCard.setManaged(false);
        paymentCard.setVisible(false);

        Label lblPaymentTitle = new Label("THANH TOÁN CHÊNH LỆCH");
        lblPaymentTitle.setStyle("-fx-font-size: 12px; -fx-font-weight: 800; -fx-text-fill: #334155;");

        Label lblMethod = new Label("PHƯƠNG THỨC THANH TOÁN");
        lblMethod.setStyle("-fx-font-size: 12px; -fx-font-weight: 800; -fx-text-fill: #4f46e5;");
        Button btnMethodTransfer = new Button("💳 Chuyển khoản");
        Button btnMethodCash = new Button("💵 Tiền mặt");
        btnMethodTransfer.setStyle("-fx-background-color: #eef2ff; -fx-text-fill: #4338ca; -fx-background-radius: 6; -fx-padding: 6 12; -fx-font-size: 13px;");
        btnMethodCash.setStyle("-fx-background-color: #4f6bed; -fx-text-fill: white; -fx-background-radius: 6; -fx-padding: 6 12; -fx-font-size: 13px;");
        HBox paymentMethods = new HBox(10, btnMethodTransfer, btnMethodCash);
        paymentMethods.setAlignment(Pos.CENTER_LEFT);

        TextField txtCashReceived = new TextField();
        txtCashReceived.setPromptText("Số tiền khách đưa...");
        txtCashReceived.setStyle("-fx-background-radius: 10; -fx-border-radius: 10; -fx-border-color: #e2e8f0; -fx-padding: 10 12;");
        Label lblCashChange = new Label("Tiền thừa: 0đ");
        lblCashChange.setStyle("-fx-font-size: 12px; -fx-font-weight: 700; -fx-text-fill: #16a34a;");
        Label lblCashReceivedTitle = new Label("TIỀN KHÁCH ĐƯA");
        lblCashReceivedTitle.setStyle("-fx-font-size: 12px; -fx-font-weight: 700; -fx-text-fill: #94a3b8;");
        VBox cashInputBox = new VBox(6, lblCashReceivedTitle, txtCashReceived);
        Label lblCashChangeTitle = new Label("TIỀN THỐI LẠI");
        lblCashChangeTitle.setStyle("-fx-font-size: 12px; -fx-font-weight: 700; -fx-text-fill: #94a3b8;");
        VBox cashChangeBox = new VBox(6, lblCashChangeTitle, lblCashChange);
        HBox cashTopRow = new HBox(16, cashInputBox, cashChangeBox);
        HBox.setHgrow(cashInputBox, Priority.ALWAYS);
        cashInputBox.setPrefWidth(500);
        Button btnCashFillDue = new Button("Điền số phải thu");
        btnCashFillDue.setStyle("-fx-background-color: #eef2ff; -fx-text-fill: #4f6bed; -fx-background-radius: 6; -fx-padding: 6 12; -fx-font-weight: 700;");
        VBox cashBox = new VBox(10, cashTopRow, btnCashFillDue);
        cashBox.setStyle("-fx-background-color: #ffffff; -fx-border-color: #dbe3f0; -fx-border-radius: 10; -fx-background-radius: 10; -fx-padding: 12 14;");
        cashBox.setManaged(false);
        cashBox.setVisible(false);

        CheckBox cbTransferConfirmed = new CheckBox("Đã xác nhận khách chuyển khoản thành công");
        cbTransferConfirmed.setStyle("-fx-text-fill: #334155; -fx-font-size: 12px;");
        cbTransferConfirmed.setManaged(false);
        cbTransferConfirmed.setVisible(false);
        Label lblTransferStatus = new Label("⏳ PENDING: Đang chờ khách chuyển khoản...");
        lblTransferStatus.setStyle("-fx-font-size: 12px; -fx-text-fill: #f59e0b; -fx-font-weight: 700;");
        lblTransferStatus.setManaged(false);
        lblTransferStatus.setVisible(false);
        javafx.scene.image.ImageView ivTransferQr = new javafx.scene.image.ImageView();
        ivTransferQr.setFitWidth(170);
        ivTransferQr.setFitHeight(170);
        ivTransferQr.setPreserveRatio(true);
        ivTransferQr.setManaged(false);
        ivTransferQr.setVisible(false);

        HBox cashSuggestBox = new HBox(8);
        cashSuggestBox.setAlignment(Pos.CENTER_LEFT);
        cashSuggestBox.setManaged(false);
        cashSuggestBox.setVisible(false);
        Button btnCashS1 = new Button();
        Button btnCashS2 = new Button();
        Button btnCashS3 = new Button();
        Button btnCashExact = new Button("Đúng số cần trả");
        for (Button b : List.of(btnCashS1, btnCashS2, btnCashS3, btnCashExact)) {
            b.setStyle("-fx-background-color: #eef2ff; -fx-text-fill: #4338ca; -fx-background-radius: 999; -fx-padding: 6 12; -fx-font-weight: 700;");
        }
        cashSuggestBox.getChildren().addAll(btnCashS1, btnCashS2, btnCashS3, btnCashExact);
        cashBox.getChildren().add(cashSuggestBox);

        final String bankName = "MB Bank (Ngân hàng Quân đội)";
        final String accNumLabel = getTransferAccountNumber();
        final String accNameLabel = getTransferAccountName();
        Label lblBankTitle = new Label("Ngân hàng");
        lblBankTitle.setStyle("-fx-font-size: 12px; -fx-text-fill: #94a3b8;");
        Label lblBankName = new Label(bankName);
        lblBankName.setStyle("-fx-font-size: 22px; -fx-font-weight: 700; -fx-text-fill: #0f172a;");
        Label lblAccTitle = new Label("Số tài khoản");
        lblAccTitle.setStyle("-fx-font-size: 12px; -fx-text-fill: #94a3b8;");
        Label lblAccNum = new Label(accNumLabel);
        lblAccNum.setStyle("-fx-font-size: 20px; -fx-font-weight: 700; -fx-text-fill: #4f6bed;");
        Label lblAccNameTitle = new Label("Chủ tài khoản");
        lblAccNameTitle.setStyle("-fx-font-size: 12px; -fx-text-fill: #94a3b8;");
        Label lblAccName = new Label(accNameLabel);
        lblAccName.setStyle("-fx-font-size: 22px; -fx-font-weight: 700; -fx-text-fill: #0f172a;");
        VBox transferInfoBox = new VBox(6, lblBankTitle, lblBankName, lblAccTitle, lblAccNum, lblAccNameTitle, lblAccName, cbTransferConfirmed, lblTransferStatus);
        transferInfoBox.setAlignment(Pos.TOP_LEFT);
        Label lblQrCaption = new Label("QR Thanh toán");
        lblQrCaption.setStyle("-fx-font-size: 12px; -fx-text-fill: #94a3b8;");
        VBox transferQrBox = new VBox(8, ivTransferQr, lblQrCaption);
        transferQrBox.setAlignment(Pos.TOP_CENTER);
        HBox transferBody = new HBox(18, transferQrBox, transferInfoBox);
        transferBody.setAlignment(Pos.TOP_LEFT);
        VBox transferBox = new VBox(10, transferBody);
        transferBox.setStyle("-fx-background-color: #ffffff; -fx-border-color: #dbe3f0; -fx-border-radius: 10; -fx-background-radius: 10; -fx-padding: 12 14;");
        transferBox.setManaged(false);
        transferBox.setVisible(false);
        paymentCard.getChildren().addAll(lblPaymentTitle, lblMethod, paymentMethods, transferBox, cashBox);

        TextArea txtNote = new TextArea();
        txtNote.setPromptText("Ghi chú đổi phòng...");
        txtNote.setPrefRowCount(2);
        txtNote.setStyle("-fx-background-radius: 10; -fx-border-radius: 10; -fx-border-color: #e2e8f0;");
        Label lblNote = new Label("Ghi chú");
        lblNote.setStyle("-fx-font-size: 12px; -fx-font-weight: 700; -fx-text-fill: #475569;");

        final PhongDoiDto[] selectedRoom = new PhongDoiDto[1];
        final double[] diffAmount = {0};
        final boolean[] transferPaid = {false};
        final long[] transferOrderCode = {0L};
        final javafx.animation.Timeline[] transferPolling = new javafx.animation.Timeline[1];
        final Button[] btnConfirmRef = new Button[1];

        Runnable stopTransferPolling = () -> {
            if (transferPolling[0] != null) {
                transferPolling[0].stop();
                transferPolling[0] = null;
            }
        };

        Runnable startTransferPolling = () -> {
            stopTransferPolling.run();
            if (transferOrderCode[0] <= 0 || payOS == null) {
                return;
            }
            transferPolling[0] = new javafx.animation.Timeline(new javafx.animation.KeyFrame(javafx.util.Duration.seconds(2), ev -> {
                new Thread(() -> {
                    try {
                        PaymentLink link = payOS.paymentRequests().get(transferOrderCode[0]);
                        PaymentLinkStatus status = link.getStatus();
                        System.out.println("ROOM_CHANGE_TRANSFER status=" + status + ", orderCode=" + transferOrderCode[0]);
                        if (PaymentLinkStatus.PAID.equals(status)) {
                            transferPaid[0] = true;
                            Platform.runLater(() -> {
                                cbTransferConfirmed.setSelected(true);
                                lblTransferStatus.setText("✅ Đã xác nhận chuyển khoản thành công.");
                                lblTransferStatus.setStyle("-fx-font-size: 12px; -fx-text-fill: #16a34a; -fx-font-weight: 700;");
                            });
                            stopTransferPolling.run();
                        } else if (PaymentLinkStatus.CANCELLED.equals(status) || PaymentLinkStatus.EXPIRED.equals(status)) {
                            Platform.runLater(() -> {
                                lblTransferStatus.setText("⚠️ QR đã hết hạn/hủy, vui lòng đổi sang tiền mặt hoặc mở lại.");
                                lblTransferStatus.setStyle("-fx-font-size: 12px; -fx-text-fill: #dc2626; -fx-font-weight: 700;");
                            });
                            stopTransferPolling.run();
                        } else {
                            Platform.runLater(() -> {
                                lblTransferStatus.setText("⏳ PENDING: Đang chờ khách chuyển khoản...");
                                lblTransferStatus.setStyle("-fx-font-size: 12px; -fx-text-fill: #f59e0b; -fx-font-weight: 700;");
                            });
                        }
                    } catch (Exception ignored) {
                    }
                }).start();
            }));
            transferPolling[0].setCycleCount(javafx.animation.Animation.INDEFINITE);
            transferPolling[0].play();
        };

        final boolean[] transferMode = {false};
        Runnable updateConfirmAvailability = () -> {
            Button confirmBtn = btnConfirmRef[0];
            if (confirmBtn == null) return;

            if (selectedRoom[0] == null) {
                confirmBtn.setDisable(true);
                return;
            }

            if (diffAmount[0] <= 0) {
                confirmBtn.setDisable(false);
                return;
            }

            if (transferMode[0]) {
                boolean transferOk = cbTransferConfirmed.isSelected() || transferPaid[0];
                confirmBtn.setDisable(!transferOk);
            } else {
                String raw = txtCashReceived.getText() == null ? "" : txtCashReceived.getText().replaceAll("[^0-9]", "");
                long received = raw.isBlank() ? 0 : Long.parseLong(raw);
                confirmBtn.setDisable(received < (long) diffAmount[0]);
            }
        };
        Runnable generateTransferQr = () -> {
            if (!(diffAmount[0] > 0 && transferMode[0])) {
                return;
            }
            transferPaid[0] = false;
            cbTransferConfirmed.setSelected(false);
            lblTransferStatus.setText("⏳ PENDING: Đang chờ khách chuyển khoản...");
            lblTransferStatus.setStyle("-fx-font-size: 12px; -fx-text-fill: #f59e0b; -fx-font-weight: 700;");
            long amount = (long) diffAmount[0];
            long orderCode = System.currentTimeMillis();
            transferOrderCode[0] = orderCode;

            if (payOS != null) {
                new Thread(() -> {
                    try {
                        PaymentLinkItem item = PaymentLinkItem.builder()
                                .name("Thu chenh lech doi phong")
                                .quantity(1)
                                .price(amount)
                                .build();
                        String desc = "DoiPhong " + booking.maDatPhong;
                        if (desc.length() > 25) {
                            desc = desc.substring(0, 25);
                        }
                        CreatePaymentLinkRequest req = CreatePaymentLinkRequest.builder()
                                .orderCode(orderCode)
                                .amount(amount)
                                .description(desc)
                                .items(List.of(item))
                                .cancelUrl("https://levitim.com/cancel")
                                .returnUrl("https://levitim.com/return")
                                .build();
                        CreatePaymentLinkResponse resp = payOS.paymentRequests().create(req);
                        System.out.println("ROOM_CHANGE_TRANSFER created orderCode=" + orderCode + ", amount=" + amount);
                        String encoded = java.net.URLEncoder.encode(resp.getCheckoutUrl(), java.nio.charset.StandardCharsets.UTF_8);
                        String qrUrl = "https://api.qrserver.com/v1/create-qr-code/?size=320x320&data=" + encoded;
                        Platform.runLater(() -> ivTransferQr.setImage(new javafx.scene.image.Image(qrUrl, true)));
                        startTransferPolling.run();
                    } catch (Exception ex) {
                        String bankCode = com.levitim.utils.ConfigUtils.getProperty("qr.bank.code", "vietinbank");
                        String accNum = accNumLabel;
                        String accName = accNameLabel;
                        String addInfo = java.net.URLEncoder.encode("DOIPHONG " + booking.maDatPhong, java.nio.charset.StandardCharsets.UTF_8);
                        String qrFallback = String.format(
                                "https://img.vietqr.io/image/%s-%s-compact2.png?amount=%d&addInfo=%s&accountName=%s",
                                bankCode, accNum, amount, addInfo,
                                java.net.URLEncoder.encode(accName, java.nio.charset.StandardCharsets.UTF_8)
                        );
                        Platform.runLater(() -> {
                            ivTransferQr.setImage(new javafx.scene.image.Image(qrFallback, true));
                            lblTransferStatus.setText("⏳ PENDING: Chờ xác nhận chuyển khoản (VietQR).");
                            lblTransferStatus.setStyle("-fx-font-size: 12px; -fx-text-fill: #f59e0b; -fx-font-weight: 700;");
                        });
                    }
                }).start();
            }
        };

        Runnable refreshPaymentUi = () -> {
            boolean needPayment = diffAmount[0] > 0;
            paymentCard.setManaged(needPayment);
            paymentCard.setVisible(needPayment);
            boolean cash = needPayment && !transferMode[0];
            cashBox.setManaged(cash);
            cashBox.setVisible(cash);
            cashSuggestBox.setManaged(cash);
            cashSuggestBox.setVisible(cash);
            boolean transfer = needPayment && transferMode[0];
            transferBox.setManaged(transfer);
            transferBox.setVisible(transfer);
            cbTransferConfirmed.setManaged(transfer);
            cbTransferConfirmed.setVisible(transfer);
            lblTransferStatus.setManaged(transfer);
            lblTransferStatus.setVisible(transfer);
            ivTransferQr.setManaged(transfer);
            ivTransferQr.setVisible(transfer);
            if (!needPayment) {
                lblPayment.setText("Không cần thu thêm (phòng mới cùng giá).");
                lblPayment.setStyle("-fx-font-size: 12px; -fx-text-fill: #16a34a; -fx-font-weight: 700;");
                stopTransferPolling.run();
            } else {
                lblPayment.setText("Cần thu thêm: " + formatter.format(diffAmount[0]) + "đ");
                lblPayment.setStyle("-fx-font-size: 12px; -fx-text-fill: #dc2626; -fx-font-weight: 700;");
                String raw = txtCashReceived.getText() == null ? "" : txtCashReceived.getText().replaceAll("[^0-9]", "");
                long received = raw.isBlank() ? 0 : Long.parseLong(raw);
                long change = received - (long) diffAmount[0];
                if (change >= 0) {
                    lblCashChange.setText("Tiền thừa: " + formatter.format(change) + "đ");
                    lblCashChange.setStyle("-fx-font-size: 12px; -fx-font-weight: 700; -fx-text-fill: #16a34a;");
                } else {
                    lblCashChange.setText("Còn thiếu: " + formatter.format(Math.abs(change)) + "đ");
                    lblCashChange.setStyle("-fx-font-size: 12px; -fx-font-weight: 700; -fx-text-fill: #dc2626;");
                }
                if (transfer) {
                    generateTransferQr.run();
                } else {
                    stopTransferPolling.run();
                }
            }
            updateConfirmAvailability.run();
        };
        btnMethodCash.setOnAction(e -> {
            transferMode[0] = false;
            btnMethodCash.setStyle("-fx-background-color: #4f6bed; -fx-text-fill: white; -fx-background-radius: 6; -fx-padding: 6 12; -fx-font-size: 13px;");
            btnMethodTransfer.setStyle("-fx-background-color: #eef2ff; -fx-text-fill: #4338ca; -fx-background-radius: 6; -fx-padding: 6 12; -fx-font-size: 13px;");
            refreshPaymentUi.run();
        });
        btnMethodTransfer.setOnAction(e -> {
            transferMode[0] = true;
            btnMethodTransfer.setStyle("-fx-background-color: #4f6bed; -fx-text-fill: white; -fx-background-radius: 6; -fx-padding: 6 12; -fx-font-size: 13px;");
            btnMethodCash.setStyle("-fx-background-color: #eef2ff; -fx-text-fill: #4338ca; -fx-background-radius: 6; -fx-padding: 6 12; -fx-font-size: 13px;");
            refreshPaymentUi.run();
        });

        Runnable updateCashSuggestions = () -> {
            String raw = txtCashReceived.getText() == null ? "" : txtCashReceived.getText().replaceAll("[^0-9]", "");
            long base = raw.isBlank() ? 0L : Long.parseLong(raw);
            if (base > 0 && base < 1000) {
                long s1 = base * 1000L;
                long s2 = base * 10000L;
                long s3 = base * 100000L;
                btnCashS1.setText(formatter.format(s1) + "đ");
                btnCashS2.setText(formatter.format(s2) + "đ");
                btnCashS3.setText(formatter.format(s3) + "đ");
            } else {
                long need = (long) diffAmount[0];
                long s1 = need;
                long s2 = ((need + 49999) / 50000) * 50000;
                long s3 = ((need + 99999) / 100000) * 100000;
                btnCashS1.setText(formatter.format(s1) + "đ");
                btnCashS2.setText(formatter.format(Math.max(s2, s1)) + "đ");
                btnCashS3.setText(formatter.format(Math.max(s3, Math.max(s2, s1))) + "đ");
            }
        };
        btnCashS1.setOnAction(e -> txtCashReceived.setText(btnCashS1.getText().replaceAll("[^0-9]", "")));
        btnCashS2.setOnAction(e -> txtCashReceived.setText(btnCashS2.getText().replaceAll("[^0-9]", "")));
        btnCashS3.setOnAction(e -> txtCashReceived.setText(btnCashS3.getText().replaceAll("[^0-9]", "")));
        btnCashExact.setOnAction(e -> txtCashReceived.setText(String.valueOf((long) diffAmount[0])));
        btnCashFillDue.setOnAction(e -> txtCashReceived.setText(String.valueOf((long) diffAmount[0])));

        txtCashReceived.textProperty().addListener((obs, oldV, newV) -> {
            if (newV != null && !newV.matches("\\d*")) {
                txtCashReceived.setText(newV.replaceAll("[^\\d]", ""));
                return;
            }
            updateCashSuggestions.run();
            refreshPaymentUi.run();
        });
        cbTransferConfirmed.selectedProperty().addListener((obs, oldV, newV) -> updateConfirmAvailability.run());

        tblRooms.getSelectionModel().selectedItemProperty().addListener((obs, oldV, newV) -> {
            selectedRoom[0] = newV;
            if (newV == null) {
                diffAmount[0] = 0;
                lblSelected.setText("Chưa chọn phòng mới.");
            } else {
                diffAmount[0] = Math.max(0, newV.chenhLech);
                lblSelected.setText("Đổi từ phòng " + booking.maPhong + " sang phòng " + newV.maPhong + " | Giá mới: " + formatter.format(newV.donGiaMoi) + "đ");
            }
            updateCashSuggestions.run();
            refreshPaymentUi.run();
        });
        refreshPaymentUi.run();

        Button btnReload = new Button("Làm mới danh sách");
        btnReload.setStyle("-fx-background-color: #eef2ff; -fx-text-fill: #4338ca; -fx-background-radius: 10; -fx-border-radius: 10; -fx-border-color: #c7d2fe; -fx-padding: 8 16; -fx-font-weight: bold;");
        btnReload.setOnAction(e -> {
            allRoomOptions.setAll(bookingDAO.getAvailableUpgradeRooms(booking.maDatPhong, booking.maPhong));
            cbLoaiPhongFilter.getItems().clear();
            cbLoaiPhongFilter.getItems().add("Tất cả loại phòng");
            for (PhongDoiDto d : allRoomOptions) {
                if (d.loaiPhong != null && !cbLoaiPhongFilter.getItems().contains(d.loaiPhong)) {
                    cbLoaiPhongFilter.getItems().add(d.loaiPhong);
                }
            }
            cbLoaiPhongFilter.getSelectionModel().selectFirst();
            applyRoomFilter.run();
        });

        Button btnCancel = new Button("Hủy");
        btnCancel.setStyle("-fx-background-color: #fff1f2; -fx-text-fill: #be123c; -fx-background-radius: 10; -fx-border-radius: 10; -fx-border-color: #fecdd3; -fx-padding: 10 20; -fx-font-weight: bold;");
        Button btnConfirm = new Button("Xác nhận đổi phòng");
        btnConfirm.setStyle("-fx-background-color: #10b981; -fx-text-fill: white; -fx-background-radius: 10; -fx-border-radius: 10; -fx-padding: 10 20; -fx-font-weight: bold;");
        btnConfirm.setDisable(true);
        btnConfirmRef[0] = btnConfirm;
        updateConfirmAvailability.run();
        btnCancel.setOnAction(e -> {
            stopTransferPolling.run();
            dialog.close();
        });
        btnConfirm.setOnAction(e -> {
            if (selectedRoom[0] == null) {
                AlertUtils.showError("Thiếu dữ liệu", "Vui lòng chọn phòng mới để đổi.");
                return;
            }
            String paymentMethod = "KhongThuThem";
            if (diffAmount[0] > 0) {
                if (!transferMode[0]) {
                    String raw = txtCashReceived.getText() == null ? "" : txtCashReceived.getText().replaceAll("[^0-9]", "");
                    long received = raw.isBlank() ? 0 : Long.parseLong(raw);
                    if (received < (long) diffAmount[0]) {
                        AlertUtils.showError("Thiếu thanh toán", "Số tiền khách đưa chưa đủ phần chênh lệch.");
                        return;
                    }
                    // Khi xác nhận thu tiền mặt, dừng ngay trạng thái pending chuyển khoản.
                    stopTransferPolling.run();
                    transferPaid[0] = false;
                    cbTransferConfirmed.setSelected(false);
                    lblTransferStatus.setText("⏹ Đã tắt theo dõi chuyển khoản (đang xử lý tiền mặt).");
                    lblTransferStatus.setStyle("-fx-font-size: 12px; -fx-text-fill: #64748b; -fx-font-weight: 700;");
                    paymentMethod = "TienMat";
                } else {
                    if (!cbTransferConfirmed.isSelected() && !transferPaid[0]) {
                        AlertUtils.showError("Thiếu xác nhận", "Vui lòng xác nhận chuyển khoản thành công.");
                        return;
                    }
                    paymentMethod = "ChuyenKhoan";
                }
            }
            var currentUser = com.levitim.utils.SessionManager.getInstance().getCurrentUser();
            String maNV = currentUser != null ? currentUser.getMaNhanVien() : "NV001";
            boolean ok = bookingDAO.changeRoom(
                    booking.maDatPhong,
                    booking.maPhong,
                    selectedRoom[0].maPhong,
                    paymentMethod,
                    maNV,
                    txtNote.getText()
            );
            if (!ok) {
                AlertUtils.showError("Đổi phòng thất bại", "Không thể đổi phòng. Vui lòng kiểm tra điều kiện phòng trống/giá phòng.");
                return;
            }
            stopTransferPolling.run();
            AlertUtils.showInfo("Thành công", "Đã đổi phòng " + booking.maPhong + " -> " + selectedRoom[0].maPhong + " và cập nhật dữ liệu.");
            dialog.close();
            loadDataFromDB();
        });

        HBox actionRow = new HBox(10, btnReload, new Region(), btnCancel, btnConfirm);
        HBox.setHgrow(actionRow.getChildren().get(1), Priority.ALWAYS);
        actionRow.setAlignment(Pos.CENTER_RIGHT);

        wrapper.getChildren().addAll(
                headerCard, filterRow, tableCard, summaryCard,
                paymentCard, lblNote, txtNote, actionRow
        );
        ScrollPane contentScroll = new ScrollPane(wrapper);
        contentScroll.setFitToWidth(true);
        contentScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        contentScroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        contentScroll.setStyle("-fx-background-color: transparent; -fx-background: transparent;");
        dialog.getDialogPane().setContent(contentScroll);
        dialog.setOnHidden(e -> stopTransferPolling.run());
        dialog.showAndWait();
    }

    private void beginCheckinFlow(LichDatPhongDto booking, HBox block, int rIdx, String prefillKeyword, KhachHang preselectedCustomer) {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Check-in phòng " + booking.maPhong);
        dialog.setHeaderText(null);
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        dialog.getDialogPane().setStyle("-fx-background-color: #f8fafc;");
        dialog.getDialogPane().setPrefWidth(760);
        dialog.getDialogPane().setPrefHeight(560);

        Button closeBtn = (Button) dialog.getDialogPane().lookupButton(ButtonType.CLOSE);
        if (closeBtn != null) {
            closeBtn.setText("Đóng");
            closeBtn.setStyle("-fx-background-color: white; -fx-border-color: #cbd5e1; -fx-border-radius: 8; -fx-background-radius: 8; -fx-padding: 8 16; -fx-text-fill: #334155;");
        }

        VBox wrapper = new VBox(16);
        wrapper.setMinHeight(500);
        wrapper.setPrefHeight(500);
        wrapper.setStyle("-fx-background-color: white; -fx-background-radius: 12; -fx-border-radius: 12; -fx-border-color: #e2e8f0; -fx-padding: 20;");

        Label title = new Label("THÔNG TIN KHÁCH HÀNG");
        title.setStyle("-fx-font-size: 20px; -fx-font-weight: bold; -fx-text-fill: #4f46e5;");
        Label subtitle = new Label("Tra cứu khách hàng nhanh");
        subtitle.setStyle("-fx-font-size: 13px; -fx-text-fill: #64748b;");

        TextField txtKeyword = new TextField(prefillKeyword == null ? "" : prefillKeyword);
        txtKeyword.setPromptText("SĐT hoặc CCCD khách hàng...");
        txtKeyword.setStyle("-fx-background-radius: 10; -fx-border-radius: 10; -fx-border-color: #e2e8f0; -fx-padding: 11 14; -fx-font-size: 14px;");
        HBox.setHgrow(txtKeyword, Priority.ALWAYS);

        Button btnLookup = new Button("Kiểm tra");
        btnLookup.setStyle("-fx-background-color: #e0e7ff; -fx-text-fill: #4338ca; -fx-background-radius: 10; -fx-border-radius: 10; -fx-border-color: #c7d2fe; -fx-padding: 10 18; -fx-font-weight: bold;");
        Button btnAddCustomer = new Button("Thêm mới KH");
        btnAddCustomer.setStyle("-fx-background-color: white; -fx-text-fill: #334155; -fx-background-radius: 10; -fx-border-radius: 10; -fx-border-color: #cbd5e1; -fx-padding: 10 18; -fx-font-weight: bold;");
        HBox searchRow = new HBox(10, txtKeyword, btnLookup, btnAddCustomer);
        searchRow.setAlignment(Pos.CENTER_LEFT);

        Label lblStatus = new Label("Nhập SĐT/CCCD rồi nhấn Kiểm tra.");
        lblStatus.setStyle("-fx-text-fill: #64748b; -fx-font-size: 12px;");
        if (prefillKeyword != null && !prefillKeyword.isBlank()) {
            lblStatus.setText("Đã thêm KH thành công, mời xác nhận check-in.");
            lblStatus.setStyle("-fx-text-fill: #10b981; -fx-font-size: 12px; -fx-font-weight: bold;");
        }

        VBox customerBox = new VBox(8);
        customerBox.setStyle("-fx-background-color: #f8fafc; -fx-background-radius: 12; -fx-padding: 14; -fx-border-color: #dbeafe; -fx-border-radius: 12;");
        customerBox.setVisible(false);
        customerBox.setManaged(false);
        Label lblName = new Label();
        lblName.setStyle("-fx-font-size: 14px; -fx-font-weight: 700; -fx-text-fill: #0f172a;");
        Label lblMeta = new Label();
        lblMeta.setStyle("-fx-font-size: 12px; -fx-text-fill: #475569;");
        customerBox.getChildren().addAll(lblName, lblMeta);

        Button btnConfirm = new Button("Xác nhận check-in");
        btnConfirm.setDisable(true);
        btnConfirm.setStyle("-fx-background-color: #10b981; -fx-text-fill: white; -fx-background-radius: 10; -fx-border-radius: 10; -fx-padding: 10 20; -fx-font-weight: bold;");
        Button btnCancel = new Button("Hủy");
        btnCancel.setStyle("-fx-background-color: #fff1f2; -fx-text-fill: #be123c; -fx-background-radius: 10; -fx-border-radius: 10; -fx-border-color: #fecdd3; -fx-padding: 10 20; -fx-font-weight: bold;");
        HBox actionRow = new HBox(10, btnCancel, btnConfirm);
        actionRow.setAlignment(Pos.CENTER_RIGHT);

        final KhachHang[] foundCustomer = new KhachHang[1];
        java.util.function.Consumer<KhachHang> applyCustomerToUi = kh -> {
            if (kh == null) return;
            foundCustomer[0] = kh;
            lblStatus.setText("Đã tìm thấy khách hàng, có thể check-in.");
            lblStatus.setStyle("-fx-text-fill: #10b981; -fx-font-size: 12px; -fx-font-weight: bold;");
            lblName.setText("Tên khách hàng: " + (kh.getHoTenKH() != null ? kh.getHoTenKH() : "N/A"));
            lblMeta.setText("CCCD: " + (kh.getCccd() != null ? kh.getCccd() : "---")
                    + "   |   SĐT: " + (kh.getSoDienThoai() != null ? kh.getSoDienThoai() : "---"));
            customerBox.setVisible(true);
            customerBox.setManaged(true);
            btnConfirm.setDisable(false);
        };
        Runnable lookupAction = () -> {
            String keyword = txtKeyword.getText() == null ? "" : txtKeyword.getText().trim();
            if (keyword.isEmpty()) {
                lblStatus.setText("Vui lòng nhập SĐT hoặc CCCD.");
                lblStatus.setStyle("-fx-text-fill: #ef4444; -fx-font-size: 12px;");
                foundCustomer[0] = null;
                btnConfirm.setDisable(true);
                customerBox.setVisible(false);
                customerBox.setManaged(false);
                return;
            }
            boolean isPhone = ValidationUtils.isVietnamPhone(keyword);
            boolean isCitizen = ValidationUtils.isCitizenIdLike(keyword);
            if (!isPhone && !isCitizen) {
                lblStatus.setText("SĐT/CCCD không đúng định dạng.");
                lblStatus.setStyle("-fx-text-fill: #ef4444; -fx-font-size: 12px;");
                foundCustomer[0] = null;
                btnConfirm.setDisable(true);
                customerBox.setVisible(false);
                customerBox.setManaged(false);
                return;
            }

            KhachHang kh = isPhone ? khDAO.findByPhone(keyword) : khDAO.findByCitizenId(keyword);
            if (kh == null) {
                lblStatus.setText("Không tìm thấy khách hàng. Nhấn 'Thêm mới KH' để tạo mới.");
                lblStatus.setStyle("-fx-text-fill: #f59e0b; -fx-font-size: 12px; -fx-font-weight: bold;");
                btnConfirm.setDisable(true);
                customerBox.setVisible(false);
                customerBox.setManaged(false);
                return;
            }
            applyCustomerToUi.accept(kh);
        };

        btnLookup.setOnAction(e -> lookupAction.run());
        txtKeyword.setOnAction(e -> lookupAction.run());

        // Khi vừa quay lại từ tab Khách hàng, nếu đã có object KH thì đổ thẳng vào popup.
        // Fallback: nếu chỉ có keyword thì vẫn tra cứu tự động như cũ.
        if (preselectedCustomer != null) {
            if (preselectedCustomer.getSoDienThoai() != null && !preselectedCustomer.getSoDienThoai().isBlank()) {
                txtKeyword.setText(preselectedCustomer.getSoDienThoai());
            }
            applyCustomerToUi.accept(preselectedCustomer);
            lblStatus.setText("Đã thêm KH thành công, tự động điền thông tin để check-in.");
            lblStatus.setStyle("-fx-text-fill: #10b981; -fx-font-size: 12px; -fx-font-weight: bold;");
        } else if (prefillKeyword != null && !prefillKeyword.isBlank()) {
            lookupAction.run();
        }

        btnAddCustomer.setOnAction(e -> {
            pendingCheckinMaDatPhong = booking.maDatPhong;
            pendingCheckinMaPhong = booking.maPhong;
            pendingCheckinNgayNhan = booking.ngayNhan;
            isReturningFromCustomerForCheckin = true;
            com.levitim.gui.khachhang.KhachHangController.autoOpenAddCustomerModal = true;
            dialog.close();
            try {
                javafx.scene.Scene scene = rootPane.getScene();
                Button btnCust = (Button) scene.lookup("#btnCustomer");
                if (btnCust != null) {
                    btnCust.fire();
                } else {
                    AlertUtils.showError("Lỗi", "Không tìm thấy nút chuyển sang Quản lý khách hàng.");
                }
            } catch (Exception ex) {
                AlertUtils.showError("Lỗi", "Không thể mở module Quản lý khách hàng.");
            }
        });

        btnConfirm.setOnAction(e -> {
            if (foundCustomer[0] == null) {
                lookupAction.run();
                if (foundCustomer[0] == null) return;
            }
            boolean success = bookingDAO.checkIn(booking.maDatPhong, booking.maPhong, foundCustomer[0].getMaKH());
            if (success) {
                booking.trangThai = "DangLuuTru";
                if (block != null) {
                    refreshBlockStyle(block, booking.trangThai);
                    setupContextMenuForBlock(block, booking, rIdx);
                }
                AlertUtils.showInfo("Thành công",
                        "Đã check-in phòng " + booking.maPhong + " cho khách " + foundCustomer[0].getHoTenKH()
                                + ".\nHồ sơ phiếu thu theo phòng đã được tạo/cập nhật.");
                dialog.close();
                loadDataFromDB();
            } else {
                AlertUtils.showError("Lỗi", "Không thể Check-in. Vui lòng thử lại!");
            }
        });
        btnCancel.setOnAction(e -> dialog.close());

        wrapper.getChildren().addAll(title, subtitle, searchRow, lblStatus, customerBox, actionRow);
        dialog.getDialogPane().setContent(wrapper);
        dialog.showAndWait();
    }

    private void showNoShowOptions(LichDatPhongDto b) {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Xử lý vắng mặt");
        confirm.setHeaderText("Khách không đến nhận phòng");
        confirm.setContentText("Chọn phạm vi xử lý vắng mặt.");

        ButtonType individual = new ButtonType("Cá nhân");
        ButtonType wholeBooking = new ButtonType("Toàn bộ");
        ButtonType cancel = new ButtonType("Hủy", ButtonBar.ButtonData.CANCEL_CLOSE);
        confirm.getButtonTypes().setAll(individual, wholeBooking, cancel);

        java.util.Optional<ButtonType> result = confirm.showAndWait();
        if (result.isEmpty() || result.get() == cancel) {
            return;
        }

        boolean allRooms = result.get() == wholeBooking;
        processNoShowAndSettle(b, allRooms);
    }

    private void processNoShowAndSettle(LichDatPhongDto b, boolean allRooms) {
        LocalDateTime hanNoShow = b.ngayNhan.atTime(12, 0).plusDays(1);
        if (LocalDateTime.now().isBefore(hanNoShow)) {
            AlertUtils.showError(
                    "Chưa đến thời điểm xử lý vắng mặt",
                    "Chỉ được chuyển vắng mặt sau 12:00 trưa hôm sau ngày nhận phòng dự kiến."
            );
            return;
        }

        boolean ok = bookingDAO.markNoShow(b.maDatPhong, b.maPhong, allRooms);
        if (!ok) {
            AlertUtils.showError("Lỗi", "Không thể cập nhật trạng thái vắng mặt.");
            return;
        }

        var currentUser = com.levitim.utils.SessionManager.getInstance().getCurrentUser();
        String maNV = currentUser != null ? currentUser.getMaNhanVien() : "NV001";
        var currentShift = chiTietCaLamDao.findCurrentShift(maNV);
        String maShift = currentShift != null ? currentShift.getMaChiTietCaLam() : "CTCL025";

        boolean settled = invoiceDAO.saveNoShowInvoice(b.maDatPhong, b.maPhong, maShift, allRooms);
        if (!settled) {
            AlertUtils.showError("Lỗi", "Đã cập nhật vắng mặt nhưng không thể kết sổ doanh thu cọc.");
            loadDataFromDB();
            return;
        }

        AlertUtils.showInfo("Thành công", allRooms
                ? "Đã xử lý vắng mặt toàn bộ và kết sổ cọc thành doanh thu."
                : "Đã xử lý vắng mặt cá nhân và kết sổ cọc thành doanh thu.");
        loadDataFromDB();
    }

    private void showServiceOrderModal(LichDatPhongDto booking) {
        currentServiceBooking = booking;
        if (lblSvcTitle != null) lblSvcTitle.setText("GỌI DỊCH VỤ - PHÒNG " + booking.maPhong);
        if (lblSvcBookingRef != null) lblSvcBookingRef.setText("Mã ĐP: " + booking.maDatPhong + " | Khách: " + booking.tenKhachHang);

        // Load services from DB
        allDichVu = loadAllDichVu();
        serviceSpinners.clear();
        if (vboxServiceItems != null) vboxServiceItems.getChildren().clear();

        java.text.DecimalFormat fmt = new java.text.DecimalFormat("#,###");
        boolean alt = false;
        for (com.levitim.entity.DichVu dv : allDichVu) {
            if (!dv.isTrangThaiKinhDoanh()) continue;

            HBox card = new HBox();
            card.setAlignment(Pos.CENTER_LEFT);
            card.setSpacing(12);
            card.setStyle("-fx-background-color: " + (alt ? "#f8fafc" : "white") + "; -fx-padding: 12 15; -fx-border-color: #e2e8f0; -fx-border-radius: 8; -fx-background-radius: 8;");

            // Icon dịch vụ
            Label icon = new Label("🛎");
            icon.setStyle("-fx-font-size: 18px;");

            // Info
            VBox info = new VBox(2);
            Label lblName = new Label(dv.getTenDichVu());
            lblName.setStyle("-fx-font-weight: bold; -fx-font-size: 13px; -fx-text-fill: #1e293b;");
            Label lblPrice = new Label(fmt.format(dv.getDonGia()) + "đ");
            lblPrice.setStyle("-fx-text-fill: #5c7cfa; -fx-font-weight: bold; -fx-font-size: 12px;");

            String stockColor = "HetHang".equals(dv.getTrangThai()) ? "#ef4444" : "#10b981";
            String stockText = "HetHang".equals(dv.getTrangThai()) ? "Hết" : "Còn " + dv.getSoLuongTonKho();
            Label lblStock = new Label(stockText);
            lblStock.setStyle("-fx-text-fill: " + stockColor + "; -fx-font-size: 10px;");

            info.getChildren().addAll(lblName, lblPrice, lblStock);
            HBox.setHgrow(info, Priority.ALWAYS);

            // Spinner số lượng
            int maxQty = "HetHang".equals(dv.getTrangThai()) ? 0 : Math.max(dv.getSoLuongTonKho(), 0);
            Spinner<Integer> spinner = new Spinner<>(0, maxQty, 0);
            spinner.setPrefWidth(80);
            spinner.setEditable(true);
            spinner.setStyle("-fx-font-size: 12px;");
            spinner.valueProperty().addListener((obs, oldV, newV) -> recalcServiceTotal());
            serviceSpinners.put(dv.getMaDichVu(), spinner);

            // Thành tiền
            Label lblSubTotal = new Label("0đ");
            lblSubTotal.setPrefWidth(90);
            lblSubTotal.setAlignment(Pos.CENTER_RIGHT);
            lblSubTotal.setStyle("-fx-font-weight: bold; -fx-text-fill: #1e293b; -fx-font-size: 12px;");
            spinner.valueProperty().addListener((obs, oldV, newV) -> {
                lblSubTotal.setText(fmt.format(newV * dv.getDonGia()) + "đ");
            });

            card.getChildren().addAll(icon, info, spinner, lblSubTotal);
            if (vboxServiceItems != null) vboxServiceItems.getChildren().add(card);
            alt = !alt;
        }

        recalcServiceTotal();
        if (overlayServiceOrder != null) overlayServiceOrder.setVisible(true);
    }

    private java.util.List<com.levitim.entity.DichVu> loadAllDichVu() {
        return datPhongDichVuService.getAllActiveServices();
    }

    private void recalcServiceTotal() {
        double total = 0;
        java.text.DecimalFormat fmt = new java.text.DecimalFormat("#,###");
        for (com.levitim.entity.DichVu dv : allDichVu) {
            Spinner<Integer> sp = serviceSpinners.get(dv.getMaDichVu());
            if (sp != null && sp.getValue() > 0) {
                total += sp.getValue() * dv.getDonGia();
            }
        }
        if (lblSvcTotal != null) lblSvcTotal.setText(fmt.format(total) + "đ");
    }

    @FXML
    private void confirmServiceOrder() {
        if (currentServiceBooking == null) return;

        // Tìm maChiTietPhieuDatPhong
        String maCtPDP = findMaChiTietPhieuDatPhong(currentServiceBooking.maDatPhong, currentServiceBooking.maPhong);
        if (maCtPDP == null) {
            AlertUtils.showError("Lỗi", "Không tìm thấy chi tiết phiếu đặt phòng cho phòng " + currentServiceBooking.maPhong);
            return;
        }

        int count = 0;
        for (com.levitim.entity.DichVu dv : allDichVu) {
            Spinner<Integer> sp = serviceSpinners.get(dv.getMaDichVu());
            if (sp != null && sp.getValue() > 0) {
                com.levitim.entity.ChiTietDichVu ctdv = new com.levitim.entity.ChiTietDichVu();
                ctdv.setMaChiTietPhieuDatPhong(maCtPDP);
                ctdv.setMaDichVu(dv.getMaDichVu());
                ctdv.setSoLuong(sp.getValue());
                ctdv.setThoiDiemSuDung(java.time.LocalDateTime.now());
                ctdv.setGhiChu("Gọi từ module đặt phòng");
                boolean ok = chiTietDichVuDAO.create(ctdv);
                if (ok) count++;
            }
        }

        if (count > 0) {
            AlertUtils.showInfo("Thành công", "Đã ghi nhận " + count + " dịch vụ cho phòng " + currentServiceBooking.maPhong + ".");
        } else {
            AlertUtils.showInfo("Thông báo", "Chưa có dịch vụ nào được chọn.");
        }
        closeServiceOrderModal();
    }

    @FXML
    private void closeServiceOrderModal() {
        if (overlayServiceOrder != null) overlayServiceOrder.setVisible(false);
        currentServiceBooking = null;
    }

    private String findMaChiTietPhieuDatPhong(String maDatPhong, String maPhong) {
        return datPhongDichVuService.getMaChiTietPhieuDatPhong(maDatPhong, maPhong);
    }

    @FXML
    public void confirmCheckout(ActionEvent event) {
        // Đóng modal xác nhận trả phòng nhỏ
        if (overlayCheckout != null) overlayCheckout.setVisible(false);

        // Mở modal Hóa Đơn Trả Phòng
        if (currentProcessingBooking != null) {
            showCheckoutInvoice(currentProcessingBooking);
        }
    }

    @FXML
    public void finalizeCheckout(ActionEvent event) {
        if (paneCheckoutCash != null && paneCheckoutCash.isVisible()) {
            String receivedStr = txtCheckoutCashReceived.getText().replaceAll("[^0-9]", "");
            if (receivedStr.isEmpty()) {
                AlertUtils.showError("Cảnh báo", "Vui lòng nhập số tiền khách đưa.");
                return;
            }
            long received = Long.parseLong(receivedStr);
            long total = (long) currentPendingAmount;
            if (received < total) {
                AlertUtils.showError("Cảnh báo", "Số tiền khách đưa chưa đủ để thanh toán.");
                return;
            }
            stopCheckoutPolling();
            finalizeCheckoutDB("TienMat");
        } else if (paneCheckoutManual != null && paneCheckoutManual.isVisible()) {
            String note = txtCheckoutTransferNote.getText();
            System.out.println("Thanh toán chuyển khoản tay: " + note);
            stopCheckoutPolling();
            finalizeCheckoutDB("ChuyenKhoan");
        } else {
            // Chuyển khoản QR (tự động) hoặc mặc định
            if (currentPendingAmount > 0 && !isCheckoutTransferPaid) {
                AlertUtils.showError("Cảnh báo", "Chưa nhận được thanh toán chuyển khoản.");
                return;
            }
            stopCheckoutPolling();
            finalizeCheckoutDB("ChuyenKhoan");
        }
    }

    @FXML
    public void closeCheckoutModal(ActionEvent event) {
        overlayCheckout.setVisible(false);
        currentProcessingBlock = null;
        currentProcessingBooking = null;
    }

    private void showCheckoutInvoice(LichDatPhongDto b) {
        currentCheckoutMaDatPhong = b.maDatPhong;
        currentCheckoutPromoCode = null;
        java.text.DecimalFormat fmt = new java.text.DecimalFormat("#,###");
        DateTimeFormatter dfUI = DateTimeFormatter.ofPattern("dd/MM/yyyy");

        // Tính toán hóa đơn trong thread để không block UI
        new Thread(() -> {
            TongHopHoaDonDto summary = invoiceDAO.getInvoiceSummary(b.maDatPhong);

            Platform.runLater(() -> {
                if (overlayCheckoutInvoice == null) return;

                // Header
                String maHD = "HD-" + System.currentTimeMillis() % 100000;
                if (lblInvMaHD != null) lblInvMaHD.setText(maHD);
                if (lblInvNgay != null) lblInvNgay.setText("Ngày lập: " + LocalDate.now().format(dfUI));

                // Thông tin KH & Phòng (lấy từ DB)
                if (lblInvTenKH != null) lblInvTenKH.setText(b.tenKhachHang);
                if (lblInvSDT != null) lblInvSDT.setText(b.soDienThoai != null ? b.soDienThoai : "---");
                if (lblInvPhong != null) lblInvPhong.setText(b.maPhong);
                if (lblInvThoiGian != null)
                    lblInvThoiGian.setText(b.ngayNhan.format(dfUI) + " → " + b.ngayTra.format(dfUI));
                if (txtCheckoutPromoCode != null) txtCheckoutPromoCode.clear();

                // Bảng doanh mục chi tiết
                if (invoiceLineItemsBox != null) {
                    invoiceLineItemsBox.getChildren().clear();
                    boolean alt = false;
                    for (ChiTietHoaDonDto d : summary.details) {
                        HBox row = new HBox();
                        row.setStyle("-fx-padding: 10 15; -fx-background-color: " + (alt ? "#f8fafc" : "white") + ";");
                        Label lblDesc = new Label(d.moTa);
                        lblDesc.setStyle("-fx-font-size: 12px; -fx-text-fill: #334155;");
                        HBox.setHgrow(lblDesc, Priority.ALWAYS);
                        lblDesc.setMaxWidth(Double.MAX_VALUE);

                        String mauTien = d.thanhTien < 0 ? "-fx-text-fill: #10b981;" : "-fx-text-fill: #1e293b;";
                        Label lblSL = new Label(String.valueOf(Math.abs(d.soLuong)));
                        lblSL.setPrefWidth(50);
                        lblSL.setAlignment(javafx.geometry.Pos.CENTER);
                        lblSL.setStyle("-fx-font-size: 12px; " + mauTien);

                        Label lblDG = new Label(fmt.format(Math.abs(d.donGia)) + "đ");
                        lblDG.setPrefWidth(120);
                        lblDG.setAlignment(javafx.geometry.Pos.CENTER_RIGHT);
                        lblDG.setStyle("-fx-font-size: 12px; " + mauTien);

                        Label lblTT = new Label((d.thanhTien < 0 ? "-" : "") + fmt.format(Math.abs(d.thanhTien)) + "đ");
                        lblTT.setPrefWidth(130);
                        lblTT.setAlignment(javafx.geometry.Pos.CENTER_RIGHT);
                        lblTT.setStyle("-fx-font-size: 12px; -fx-font-weight: bold; " + mauTien);

                        row.getChildren().addAll(lblDesc, lblSL, lblDG, lblTT);
                        invoiceLineItemsBox.getChildren().add(row);
                        alt = !alt;
                    }
                }

                // Tổng tiền
                if (lblInvTienPhong != null) lblInvTienPhong.setText(fmt.format(summary.tienPhong) + "đ");
                if (lblInvTienDV != null) lblInvTienDV.setText(fmt.format(summary.tienDichVu) + "đ");
                if (lblInvTienPhuThu != null) lblInvTienPhuThu.setText(fmt.format(summary.tienPhuThu) + "đ");
                if (lblInvTienKM != null) lblInvTienKM.setText("-" + fmt.format(summary.tienKhuyenMai) + "đ");
                if (lblInvTienCoc != null) lblInvTienCoc.setText("-" + fmt.format(summary.tienCoc) + "đ");
                if (lblInvTongCuoi != null) lblInvTongCuoi.setText(fmt.format(summary.tongPhaiThanhToan) + "đ");
                if (lblInvSoTienQR != null) lblInvSoTienQR.setText(fmt.format(summary.tongPhaiThanhToan) + "đ");
                this.currentPendingAmount = (long) summary.tongPhaiThanhToan;
                this.isCheckoutTransferPaid = summary.tongPhaiThanhToan <= 0;
                if (txtCheckoutCashReceived != null) {
                    txtCheckoutCashReceived.clear();
                }
                calculateCheckoutChange();

                // Hiển thị modal
                overlayCheckoutInvoice.setVisible(true);

                // Sinh QR PayOS nếu có tiền phải thu (không sinh nếu đã đủ cả cọc)
                if (summary.tongPhaiThanhToan > 0) {
                    generateCheckoutQR(b.maDatPhong, (long) summary.tongPhaiThanhToan);
                } else {
                    // Đã thanh toán đủ bằng tiền cọc
                    if (lblInvPaymentStatus != null) {
                        lblInvPaymentStatus.setText("✅ Đã thanh toán đủ qua tiền cọc!");
                        lblInvPaymentStatus.setStyle("-fx-text-fill: #10b981; -fx-font-weight: bold;");
                    }
                    if (lblInvStatus != null) {
                        lblInvStatus.setText("Đã thanh toán");
                        lblInvStatus.setStyle("-fx-background-color: #10b981; -fx-text-fill: white; -fx-padding: 4 12; -fx-background-radius: 20; -fx-font-size: 11px;");
                    }
                    if (btnFinalizeCheckout != null) {
                        btnFinalizeCheckout.setText("✓ Hoàn tất (Tiền cọc đủ)");
                        btnFinalizeCheckout.setStyle("-fx-background-color: #10b981; -fx-border-radius: 6px; -fx-padding: 10 25; -fx-text-fill: white; -fx-font-weight: bold;");
                        btnFinalizeCheckout.setDisable(false);
                    }
                }
            });
        }).start();
    }

    private void generateCheckoutQR(String maDatPhong, long amount) {
        new Thread(() -> {
            try {
                if (payOS == null) {
                    Platform.runLater(() -> {
                        if (lblInvPaymentStatus != null)
                            lblInvPaymentStatus.setText("⚠️ Không thể xác nhận chuyển khoản tự động. Vui lòng chuyển sang tiền mặt.");
                        if (btnFinalizeCheckout != null) btnFinalizeCheckout.setDisable(true);
                    });
                    return;
                }

                String desc = "TraPhong " + maDatPhong;
                if (desc.length() > 25) desc = desc.substring(0, 25);

                long orderCode = System.currentTimeMillis();
                PaymentLinkItem item = PaymentLinkItem.builder()
                        .name("Thanh toán trả phòng").quantity(1).price(amount).build();

                CreatePaymentLinkRequest req = CreatePaymentLinkRequest.builder()
                        .orderCode(orderCode).amount(amount).description(desc)
                        .items(List.of(item))
                        .cancelUrl("https://levitim.com/cancel")
                        .returnUrl("https://levitim.com/return").build();

                CreatePaymentLinkResponse resp = payOS.paymentRequests().create(req);
                String orderCodeStr = String.valueOf(orderCode);

                Platform.runLater(() -> {
                    try {
                        String emvco = resp.getQrCode();
                        String encoded = java.net.URLEncoder.encode(emvco, "UTF-8");
                        String qrUrl = "https://api.qrserver.com/v1/create-qr-code/?size=300x300&data=" + encoded;
                        if (checkoutQrImageView != null)
                            checkoutQrImageView.setImage(new javafx.scene.image.Image(qrUrl, true));
                        if (lblInvNganHang != null) {
                            String bName = resp.getBin();
                            if ("970422".equals(bName)) bName = "MB Bank (Ngân hàng Quân đội)";
                            lblInvNganHang.setText(bName);
                        }
                        if (lblInvSoTK != null) lblInvSoTK.setText(getTransferAccountNumber());
                        if (lblInvChuTK != null) lblInvChuTK.setText(getTransferAccountName());
                    } catch (Exception ex) {
                        System.err.println("Checkout QR error: " + ex.getMessage());
                    }
                    // Bắt đầu polling checkout
                    startCheckoutPolling(orderCodeStr);
                });

            } catch (Exception ex) {
                System.err.println("PayOS Checkout error: " + ex.getMessage());
                Platform.runLater(() -> {
                    if (lblInvPaymentStatus != null)
                        lblInvPaymentStatus.setText("⚠️ Lỗi PayOS, chưa thể xác nhận chuyển khoản. Vui lòng chuyển sang tiền mặt.");
                    if (btnFinalizeCheckout != null) btnFinalizeCheckout.setDisable(true);
                });
            }
        }).start();
    }

    private void startCheckoutPolling(String orderCodeStr) {
        if (checkoutPollingTimeline != null) {
            checkoutPollingTimeline.stop();
            checkoutPollingTimeline = null;
        }
        final int[] count = {0};
        checkoutPollingTimeline = new javafx.animation.Timeline(
            new javafx.animation.KeyFrame(javafx.util.Duration.seconds(4), e -> {
                count[0] += 4;
                if (lblInvPaymentStatus != null && lblInvPaymentStatus.getText().startsWith("⏳"))
                    lblInvPaymentStatus.setText("⏳ Đang dò thanh toán (" + count[0] + "s)...");
                checkCheckoutPayment(orderCodeStr);
            }));
        checkoutPollingTimeline.setCycleCount(javafx.animation.Animation.INDEFINITE);
        checkoutPollingTimeline.play();
    }

    private void checkCheckoutPayment(String orderCodeStr) {
        if (payOS == null || isCheckingCheckoutPayment) return;
        isCheckingCheckoutPayment = true;
        long orderCode = Long.parseLong(orderCodeStr);
        new Thread(() -> {
            try {
                PaymentLink link = payOS.paymentRequests().get(orderCode);
                PaymentLinkStatus status = link.getStatus();
                System.out.println("[Checkout Polling] " + orderCode + ": " + status.name());
                if (PaymentLinkStatus.PAID.equals(status)) {
                    if (checkoutPollingTimeline != null) {
                        checkoutPollingTimeline.stop();
                        checkoutPollingTimeline = null;
                    }
                    Platform.runLater(() -> {
                        isCheckoutTransferPaid = true;
                        if (lblInvPaymentStatus != null) {
                            lblInvPaymentStatus.setText("✅ Đã nhận tiền! Đang hoàn tất...");
                            lblInvPaymentStatus.setStyle("-fx-text-fill: #10b981; -fx-font-weight: bold;");
                        }
                        if (lblInvStatus != null) {
                            lblInvStatus.setText("Đã thanh toán");
                            lblInvStatus.setStyle("-fx-background-color: #10b981; -fx-text-fill: white; " +
                                    "-fx-padding: 4 12; -fx-background-radius: 20; -fx-font-size: 11px;");
                        }
                        if (btnFinalizeCheckout != null) {
                            btnFinalizeCheckout.setDisable(false);
                            btnFinalizeCheckout.setText("✓ Hoàn tất & Đóng");
                            btnFinalizeCheckout.setStyle("-fx-background-color: #10b981; -fx-border-radius: 6px; " +
                                    "-fx-padding: 10 25; -fx-text-fill: white; -fx-font-weight: bold;");
                        }
                        // Tự động hoàn tất khi thanh toán PayOS thành công
                        finalizeCheckoutDB("ChuyenKhoan");
                    });
                }
            } catch (Exception ex) {
                System.err.println("[Checkout Poll Error] " + ex.getMessage());
            } finally {
                isCheckingCheckoutPayment = false;
            }
        }).start();
    }

    private void finalizeCheckoutDB(String paymentMethod) {
        stopCheckoutPolling();
        if (currentCheckoutMaDatPhong == null) return;
        String maDatPhong = currentCheckoutMaDatPhong;
        new Thread(() -> {
            var currentUser = com.levitim.utils.SessionManager.getInstance().getCurrentUser();
            String maNV = currentUser != null ? currentUser.getMaNhanVien() : "NV001";
            var currentShift = chiTietCaLamDao.findCurrentShift(maNV);
            String maShift = currentShift != null ? currentShift.getMaChiTietCaLam() : "CTCL025";

            TongHopHoaDonDto summary = invoiceDAO.getInvoiceSummary(maDatPhong, currentCheckoutPromoCode);
            boolean ok = invoiceDAO.saveFinalInvoice(maDatPhong, paymentMethod, maShift, summary.tongPhaiThanhToan, currentCheckoutPromoCode);
            Platform.runLater(() -> {
                if (ok) {
                    // Xóa khỏi timeline UI
                    if (currentProcessingBlock != null) {
                        timelineArea.getChildren().remove(currentProcessingBlock);
                        currentProcessingBlock = null;
                    }
                    // Đóng modal
                    if (overlayCheckoutInvoice != null) overlayCheckoutInvoice.setVisible(false);
                    currentCheckoutMaDatPhong = null;
                    isCheckoutTransferPaid = false;
                    // Tự động chuyển sang màn hình Chứng từ
                    navigateToDocumentsTab();
                    loadDataFromDB(); // Reload lịch
                } else {
                    AlertUtils.showError("Lỗi", "Không thể lưu hóa đơn. Vui lòng kiểm tra database.");
                }
            });
        }).start();
    }

    @FXML
    public void cancelCheckoutInvoice(ActionEvent event) {
        stopCheckoutPolling();
        if (overlayCheckoutInvoice != null) overlayCheckoutInvoice.setVisible(false);
        currentCheckoutMaDatPhong = null;
        isCheckoutTransferPaid = false;
    }

    @FXML
    public void exportCheckoutPdf(ActionEvent event) {
        if (currentCheckoutMaDatPhong == null || currentCheckoutMaDatPhong.isBlank()) {
            AlertUtils.showError("Lỗi", "Không tìm thấy mã đặt phòng để xuất PDF.");
            return;
        }
        javafx.stage.FileChooser fc = new javafx.stage.FileChooser();
        fc.setTitle("Lưu Hóa Đơn PDF");
        fc.getExtensionFilters().add(new javafx.stage.FileChooser.ExtensionFilter("PDF Files", "*.pdf"));
        fc.setInitialFileName("HoaDon_TraPhong_" + (currentCheckoutMaDatPhong != null ? currentCheckoutMaDatPhong : "HoaDon") + ".pdf");
        java.io.File file = fc.showSaveDialog(overlayCheckoutInvoice.getScene().getWindow());
        if (file == null) return;

        new Thread(() -> {
            try {
                TongHopHoaDonDto summary = invoiceDAO.getInvoiceSummary(currentCheckoutMaDatPhong, currentCheckoutPromoCode);
                List<DichVuTheoPhongDto> servicesByRoom = invoiceDAO.getDichVuTheoPhong(currentCheckoutMaDatPhong);
                List<TienPhongTheoPhongDto> roomCharges = invoiceDAO.getTienPhongTheoPhong(currentCheckoutMaDatPhong);

                java.util.Map<String, List<DichVuTheoPhongDto>> grouped = new java.util.LinkedHashMap<>();
                for (DichVuTheoPhongDto item : servicesByRoom) {
                    grouped.computeIfAbsent(item.maPhong == null ? "Không rõ phòng" : item.maPhong,
                            k -> new ArrayList<>()).add(item);
                }
                java.util.List<String> roomOrder = new ArrayList<>();
                for (TienPhongTheoPhongDto rc : roomCharges) {
                    if (rc != null && rc.maPhong != null && !roomOrder.contains(rc.maPhong)) roomOrder.add(rc.maPhong);
                }
                for (String roomKey : grouped.keySet()) {
                    if (!roomOrder.contains(roomKey)) roomOrder.add(roomKey);
                }

                com.itextpdf.text.Document doc = new com.itextpdf.text.Document(
                        com.itextpdf.text.PageSize.A4, 36, 36, 36, 36);
                com.itextpdf.text.pdf.PdfWriter.getInstance(doc, new java.io.FileOutputStream(file));
                doc.open();

                com.itextpdf.text.Font titleFont;
                com.itextpdf.text.Font normalFont;
                com.itextpdf.text.Font boldFont;
                com.itextpdf.text.Font italicFont;
                try {
                    com.itextpdf.text.pdf.BaseFont base = com.itextpdf.text.pdf.BaseFont.createFont(
                            "C:/Windows/Fonts/times.ttf",
                            com.itextpdf.text.pdf.BaseFont.IDENTITY_H,
                            com.itextpdf.text.pdf.BaseFont.EMBEDDED
                    );
                    titleFont = new com.itextpdf.text.Font(base, 36, com.itextpdf.text.Font.BOLD, new com.itextpdf.text.BaseColor(0, 163, 224));
                    normalFont = new com.itextpdf.text.Font(base, 13, com.itextpdf.text.Font.NORMAL);
                    boldFont = new com.itextpdf.text.Font(base, 13, com.itextpdf.text.Font.BOLD);
                    italicFont = new com.itextpdf.text.Font(base, 13, com.itextpdf.text.Font.ITALIC);
                } catch (Exception e) {
                    titleFont = new com.itextpdf.text.Font(com.itextpdf.text.Font.FontFamily.HELVETICA, 36, com.itextpdf.text.Font.BOLD, new com.itextpdf.text.BaseColor(0, 163, 224));
                    normalFont = new com.itextpdf.text.Font(com.itextpdf.text.Font.FontFamily.HELVETICA, 13);
                    boldFont = new com.itextpdf.text.Font(com.itextpdf.text.Font.FontFamily.HELVETICA, 13, com.itextpdf.text.Font.BOLD);
                    italicFont = new com.itextpdf.text.Font(com.itextpdf.text.Font.FontFamily.HELVETICA, 13, com.itextpdf.text.Font.ITALIC);
                }
                java.text.DecimalFormat moneyFmt = new java.text.DecimalFormat("#,##0");
                java.time.format.DateTimeFormatter dtFmt = java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

                try (java.io.InputStream logoIs = getClass().getResourceAsStream("/images/logo.png")) {
                    if (logoIs != null) {
                        byte[] logoBytes = logoIs.readAllBytes();
                        com.itextpdf.text.Image logo = com.itextpdf.text.Image.getInstance(logoBytes);
                        logo.scaleToFit(45, 45);
                        logo.setAlignment(com.itextpdf.text.Image.LEFT);
                        doc.add(logo);
                    }
                }

                com.itextpdf.text.Paragraph pTitle = new com.itextpdf.text.Paragraph("LEVITIM HOTEL", titleFont);
                pTitle.setAlignment(com.itextpdf.text.Element.ALIGN_CENTER);
                pTitle.setSpacingAfter(8);
                doc.add(pTitle);

                com.itextpdf.text.Paragraph slogan = new com.itextpdf.text.Paragraph("Đẳng cấp –Thời thượng–Sang trọng", italicFont);
                slogan.setAlignment(com.itextpdf.text.Element.ALIGN_CENTER);
                slogan.setSpacingAfter(10);
                doc.add(slogan);

                com.itextpdf.text.Paragraph inv = new com.itextpdf.text.Paragraph("HÓA ĐƠN", new com.itextpdf.text.Font(boldFont.getBaseFont(), 20, com.itextpdf.text.Font.BOLD));
                inv.setAlignment(com.itextpdf.text.Element.ALIGN_CENTER);
                inv.setSpacingAfter(18);
                doc.add(inv);

                com.itextpdf.text.Paragraph info = new com.itextpdf.text.Paragraph();
                info.add(new com.itextpdf.text.Chunk("Mã phiếu đặt phòng: ", boldFont));
                info.add(new com.itextpdf.text.Chunk(currentCheckoutMaDatPhong, normalFont));
                info.add(com.itextpdf.text.Chunk.NEWLINE);
                info.add(new com.itextpdf.text.Chunk("Ngày in: " + LocalDate.now().format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy")), boldFont));
                info.setSpacingAfter(12);
                doc.add(info);

                doc.add(new com.itextpdf.text.Paragraph("PHẦN I - THÔNG TIN CHUNG", boldFont));
                com.itextpdf.text.pdf.PdfPTable general = new com.itextpdf.text.pdf.PdfPTable(2);
                general.setWidthPercentage(100);
                general.setSpacingAfter(14);
                general.getDefaultCell().setBorder(com.itextpdf.text.Rectangle.NO_BORDER);
                addPdfInfoCell(general, "Khách hàng: " + safeLabelText(lblInvTenKH), normalFont);
                addPdfInfoCell(general, "Số điện thoại: " + safeLabelText(lblInvSDT), normalFont);
                addPdfInfoCell(general, "Phòng: " + safeLabelText(lblInvPhong), normalFont);
                addPdfInfoCell(general, "Thời gian lưu trú: " + safeLabelText(lblInvThoiGian), normalFont);
                addPdfInfoCell(general, "Phương thức thanh toán: " + safeLabelText(lblInvStatus), normalFont);
                addPdfInfoCell(general, "Mã hóa đơn: " + safeLabelText(lblInvMaHD), normalFont);
                doc.add(general);

                doc.add(new com.itextpdf.text.Paragraph("PHẦN II - CHI TIẾT PHIẾU ĐẶT PHÒNG", boldFont));
                com.itextpdf.text.pdf.PdfPTable roomTable = new com.itextpdf.text.pdf.PdfPTable(new float[]{1.1f, 1.1f, 1.6f, 1.1f, 1.1f, 1.4f});
                roomTable.setWidthPercentage(100);
                addPdfHeader(roomTable, "Mã phòng", boldFont);
                addPdfHeader(roomTable, "Loại tính", boldFont);
                addPdfHeader(roomTable, "Thời gian sử dụng", boldFont);
                addPdfHeader(roomTable, "Đơn giá", boldFont);
                addPdfHeader(roomTable, "Thành tiền", boldFont);
                addPdfHeader(roomTable, "Trạng thái", boldFont);
                if (roomCharges.isEmpty()) {
                    addPdfBody(roomTable, "-", normalFont, com.itextpdf.text.Element.ALIGN_CENTER);
                    addPdfBody(roomTable, "-", normalFont, com.itextpdf.text.Element.ALIGN_CENTER);
                    addPdfBody(roomTable, "-", normalFont, com.itextpdf.text.Element.ALIGN_CENTER);
                    addPdfBody(roomTable, "-", normalFont, com.itextpdf.text.Element.ALIGN_RIGHT);
                    addPdfBody(roomTable, "-", normalFont, com.itextpdf.text.Element.ALIGN_RIGHT);
                    addPdfBody(roomTable, "Không có dữ liệu", normalFont, com.itextpdf.text.Element.ALIGN_LEFT);
                } else {
                    for (TienPhongTheoPhongDto rc : roomCharges) {
                        addPdfBody(roomTable, rc.maPhong, normalFont, com.itextpdf.text.Element.ALIGN_CENTER);
                        addPdfBody(roomTable, rc.loaiTinh, normalFont, com.itextpdf.text.Element.ALIGN_CENTER);
                        addPdfBody(roomTable, rc.thoiGianSuDungText, normalFont, com.itextpdf.text.Element.ALIGN_CENTER);
                        addPdfBody(roomTable, moneyFmt.format(rc.donGia), normalFont, com.itextpdf.text.Element.ALIGN_RIGHT);
                        addPdfBody(roomTable, moneyFmt.format(rc.thanhTien), normalFont, com.itextpdf.text.Element.ALIGN_RIGHT);
                        addPdfBody(roomTable, rc.trangThaiTinhTien, normalFont, com.itextpdf.text.Element.ALIGN_LEFT);
                    }
                }
                roomTable.setSpacingAfter(14);
                doc.add(roomTable);

                doc.add(new com.itextpdf.text.Paragraph("PHẦN III - CHI TIẾT DỊCH VỤ THEO PHÒNG", boldFont));
                if (roomOrder.isEmpty()) {
                    doc.add(new com.itextpdf.text.Paragraph("Không phát sinh dịch vụ.", normalFont));
                } else {
                    for (String room : roomOrder) {
                        com.itextpdf.text.Paragraph roomHeader = new com.itextpdf.text.Paragraph("MÃ PHÒNG: " + room, boldFont);
                        roomHeader.setSpacingBefore(6);
                        roomHeader.setSpacingAfter(4);
                        doc.add(roomHeader);

                        com.itextpdf.text.pdf.PdfPTable serviceTable = new com.itextpdf.text.pdf.PdfPTable(new float[]{3.2f, 0.8f, 1.2f, 1.2f, 1.6f});
                        serviceTable.setWidthPercentage(100);
                        addPdfHeader(serviceTable, "Dịch vụ", boldFont);
                        addPdfHeader(serviceTable, "SL", boldFont);
                        addPdfHeader(serviceTable, "Đơn giá", boldFont);
                        addPdfHeader(serviceTable, "Thành tiền", boldFont);
                        addPdfHeader(serviceTable, "Thời điểm", boldFont);

                        List<DichVuTheoPhongDto> rows = grouped.getOrDefault(room, new ArrayList<>());
                        if (rows.isEmpty()) {
                            addPdfBody(serviceTable, "Không phát sinh dịch vụ", normalFont, com.itextpdf.text.Element.ALIGN_LEFT);
                            addPdfBody(serviceTable, "-", normalFont, com.itextpdf.text.Element.ALIGN_CENTER);
                            addPdfBody(serviceTable, "-", normalFont, com.itextpdf.text.Element.ALIGN_RIGHT);
                            addPdfBody(serviceTable, "-", normalFont, com.itextpdf.text.Element.ALIGN_RIGHT);
                            addPdfBody(serviceTable, "-", normalFont, com.itextpdf.text.Element.ALIGN_CENTER);
                        } else {
                            for (DichVuTheoPhongDto svc : rows) {
                                addPdfBody(serviceTable, svc.tenDichVu == null ? "" : svc.tenDichVu, normalFont, com.itextpdf.text.Element.ALIGN_LEFT);
                                addPdfBody(serviceTable, String.valueOf(svc.soLuong), normalFont, com.itextpdf.text.Element.ALIGN_CENTER);
                                addPdfBody(serviceTable, moneyFmt.format(svc.donGia), normalFont, com.itextpdf.text.Element.ALIGN_RIGHT);
                                addPdfBody(serviceTable, moneyFmt.format(svc.thanhTien), normalFont, com.itextpdf.text.Element.ALIGN_RIGHT);
                                addPdfBody(serviceTable, svc.thoiDiemSuDung == null ? "" : svc.thoiDiemSuDung.format(dtFmt), normalFont, com.itextpdf.text.Element.ALIGN_CENTER);
                            }
                        }
                        serviceTable.setSpacingAfter(8);
                        doc.add(serviceTable);
                    }
                }

                doc.add(new com.itextpdf.text.Paragraph("PHẦN IV - TỔNG KẾT THANH TOÁN", boldFont));
                com.itextpdf.text.pdf.PdfPTable sum = new com.itextpdf.text.pdf.PdfPTable(new float[]{3.5f, 1.8f});
                sum.setWidthPercentage(100);
                addPdfHeader(sum, "Nội dung", boldFont);
                addPdfHeader(sum, "Thành tiền", boldFont);
                addPdfBody(sum, "Tổng dịch vụ tất cả phòng", normalFont, com.itextpdf.text.Element.ALIGN_LEFT);
                addPdfBody(sum, moneyFmt.format(summary.tienDichVu), normalFont, com.itextpdf.text.Element.ALIGN_RIGHT);
                addPdfBody(sum, "Tổng tiền phòng", normalFont, com.itextpdf.text.Element.ALIGN_LEFT);
                addPdfBody(sum, moneyFmt.format(summary.tienPhong), normalFont, com.itextpdf.text.Element.ALIGN_RIGHT);
                addPdfBody(sum, "Tiền cọc", normalFont, com.itextpdf.text.Element.ALIGN_LEFT);
                addPdfBody(sum, "-" + moneyFmt.format(summary.tienCoc), normalFont, com.itextpdf.text.Element.ALIGN_RIGHT);
                addPdfBody(sum, "Phụ thu", normalFont, com.itextpdf.text.Element.ALIGN_LEFT);
                addPdfBody(sum, moneyFmt.format(summary.tienPhuThu), normalFont, com.itextpdf.text.Element.ALIGN_RIGHT);
                addPdfBody(sum, "Khuyến mãi", normalFont, com.itextpdf.text.Element.ALIGN_LEFT);
                addPdfBody(sum, "-" + moneyFmt.format(summary.tienKhuyenMai), normalFont, com.itextpdf.text.Element.ALIGN_RIGHT);
                addPdfBody(sum, "TỔNG THANH TOÁN", boldFont, com.itextpdf.text.Element.ALIGN_LEFT);
                addPdfBody(sum, moneyFmt.format(summary.tongPhaiThanhToan) + " VNĐ", boldFont, com.itextpdf.text.Element.ALIGN_RIGHT);
                sum.setSpacingAfter(22);
                doc.add(sum);

                String sellerCode = "N/A";
                String sellerName = "N/A";
                var currentUser = com.levitim.utils.SessionManager.getInstance().getCurrentUser();
                if (currentUser != null) {
                    sellerCode = currentUser.getMaNhanVien();
                    var nv = nhanVienDAO.findById(sellerCode);
                    if (nv != null && nv.getHoTenNhanVien() != null) {
                        sellerName = nv.getHoTenNhanVien();
                    }
                }

                com.itextpdf.text.pdf.PdfPTable sign = new com.itextpdf.text.pdf.PdfPTable(2);
                sign.setWidthPercentage(100);
                sign.getDefaultCell().setBorder(com.itextpdf.text.Rectangle.NO_BORDER);
                addPdfSignCell(sign, "Người mua hàng\n\n(Ký, ghi rõ họ tên)", boldFont);
                addPdfSignCell(sign, "Ngày " + LocalDate.now().getDayOfMonth() + " tháng " + LocalDate.now().getMonthValue() + " năm " + LocalDate.now().getYear() +
                        "\nNgười bán hàng\n\n(Ký, ghi rõ họ tên)\n\nMã NV: " + sellerCode + "\n" + sellerName, boldFont);
                doc.add(sign);

                doc.close();

                Platform.runLater(() -> AlertUtils.showInfo("Xuất PDF",
                        "Hóa đơn đã được lưu tại:\n" + file.getAbsolutePath()));

            } catch (Exception ex) {
                ex.printStackTrace();
                Platform.runLater(() -> AlertUtils.showError("Lỗi", "Không xuất được PDF: " + ex.getMessage()));
            }
        }).start();
    }

    private void addPdfInfoCell(com.itextpdf.text.pdf.PdfPTable table, String text, com.itextpdf.text.Font font) {
        com.itextpdf.text.pdf.PdfPCell cell = new com.itextpdf.text.pdf.PdfPCell(new com.itextpdf.text.Phrase(text, font));
        cell.setBorder(com.itextpdf.text.Rectangle.NO_BORDER);
        cell.setPaddingBottom(6f);
        table.addCell(cell);
    }

    private void addPdfHeader(com.itextpdf.text.pdf.PdfPTable table, String text, com.itextpdf.text.Font font) {
        com.itextpdf.text.pdf.PdfPCell cell = new com.itextpdf.text.pdf.PdfPCell(new com.itextpdf.text.Phrase(text, font));
        cell.setBorder(com.itextpdf.text.Rectangle.BOTTOM);
        cell.setBorderWidthBottom(0.8f);
        cell.setPaddingTop(5f);
        cell.setPaddingBottom(5f);
        table.addCell(cell);
    }

    private void addPdfBody(com.itextpdf.text.pdf.PdfPTable table, String text, com.itextpdf.text.Font font, int align) {
        com.itextpdf.text.pdf.PdfPCell cell = new com.itextpdf.text.pdf.PdfPCell(new com.itextpdf.text.Phrase(text, font));
        cell.setBorder(com.itextpdf.text.Rectangle.BOTTOM);
        cell.setBorderWidthBottom(0.5f);
        cell.setPaddingTop(5f);
        cell.setPaddingBottom(5f);
        cell.setHorizontalAlignment(align);
        table.addCell(cell);
    }

    private void addPdfSignCell(com.itextpdf.text.pdf.PdfPTable table, String text, com.itextpdf.text.Font font) {
        com.itextpdf.text.pdf.PdfPCell cell = new com.itextpdf.text.pdf.PdfPCell(new com.itextpdf.text.Phrase(text, font));
        cell.setBorder(com.itextpdf.text.Rectangle.NO_BORDER);
        cell.setHorizontalAlignment(com.itextpdf.text.Element.ALIGN_CENTER);
        cell.setVerticalAlignment(com.itextpdf.text.Element.ALIGN_MIDDLE);
        cell.setPaddingTop(4f);
        table.addCell(cell);
    }

    @FXML
    public void exportCheckoutWord(ActionEvent event) {
        if (currentCheckoutMaDatPhong == null || currentCheckoutMaDatPhong.isBlank()) {
            AlertUtils.showError("Lỗi", "Không tìm thấy mã đặt phòng để xuất hóa đơn Word.");
            return;
        }

        javafx.stage.FileChooser fc = new javafx.stage.FileChooser();
        fc.setTitle("Lưu Hóa Đơn Word");
        fc.getExtensionFilters().add(new javafx.stage.FileChooser.ExtensionFilter("Word Document", "*.docx"));
        fc.setInitialFileName("HoaDon_TraPhong_" + currentCheckoutMaDatPhong + ".docx");
        java.io.File file = fc.showSaveDialog(overlayCheckoutInvoice.getScene().getWindow());
        if (file == null) return;

        new Thread(() -> {
            try {
                TongHopHoaDonDto summary = invoiceDAO.getInvoiceSummary(currentCheckoutMaDatPhong, currentCheckoutPromoCode);
                List<DichVuTheoPhongDto> servicesByRoom = invoiceDAO.getDichVuTheoPhong(currentCheckoutMaDatPhong);
                List<TienPhongTheoPhongDto> roomCharges = invoiceDAO.getTienPhongTheoPhong(currentCheckoutMaDatPhong);

                try (XWPFDocument doc = new XWPFDocument();
                     java.io.FileOutputStream fos = new java.io.FileOutputStream(file)) {
                    applyPageMargins(doc);

                    java.text.DecimalFormat moneyFmt = new java.text.DecimalFormat("#,##0");
                    DateTimeFormatter dtFmt = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
                    DateTimeFormatter dateFmt = DateTimeFormatter.ofPattern("dd/MM/yyyy");
                    String fontName = "Times New Roman";
                    String modernFont = "Be Vietnam Pro";

                    insertHotelLogo(doc);

                    XWPFParagraph topSpacing = doc.createParagraph();
                    topSpacing.setSpacingAfter(120);

                    XWPFParagraph title = doc.createParagraph();
                    title.setAlignment(ParagraphAlignment.CENTER);
                    XWPFRun titleRun = writeRun(title, "LEVITIM HOTEL", "Britannic Bold", 36, true);
                    titleRun.setColor("00A3E0");

                    XWPFParagraph slogan = doc.createParagraph();
                    slogan.setAlignment(ParagraphAlignment.CENTER);
                    XWPFRun sloganRun = writeRun(slogan, "Đẳng cấp –Thời thượng–Sang trọng", fontName, 13, false);
                    sloganRun.setItalic(true);

                    XWPFParagraph invoiceTitle = doc.createParagraph();
                    invoiceTitle.setAlignment(ParagraphAlignment.CENTER);
                    writeRun(invoiceTitle, "HÓA ĐƠN", fontName, 20, true);

                    XWPFParagraph subTitle = doc.createParagraph();
                    subTitle.setAlignment(ParagraphAlignment.LEFT);
                    subTitle.setSpacingBefore(450);
                    writeRun(subTitle, "Mã phiếu đặt phòng: ", fontName, 13, true);
                    XWPFRun maValueRun = writeRun(subTitle, currentCheckoutMaDatPhong, fontName, 13, false);
                    maValueRun.addBreak();
                    writeRun(subTitle, "Ngày in: " + LocalDate.now().format(dateFmt), fontName, 13, true);

                    XWPFParagraph part1 = doc.createParagraph();
                    part1.setSpacingBefore(220);
                    part1.setSpacingAfter(120);
                    writeRun(part1, "PHẦN I - THÔNG TIN CHUNG", fontName, 13, true);

                    XWPFTable infoTable = doc.createTable(4, 2);
                    styleTable(infoTable, 10000);
                    removeBorders(infoTable);
                    setCellText(infoTable.getRow(0).getCell(0), "Khách hàng", safeLabelText(lblInvTenKH), fontName);
                    setCellText(infoTable.getRow(0).getCell(1), "Số điện thoại", safeLabelText(lblInvSDT), fontName);
                    setCellText(infoTable.getRow(1).getCell(0), "Phòng", safeLabelText(lblInvPhong), fontName);
                    setCellText(infoTable.getRow(1).getCell(1), "Thời gian lưu trú", safeLabelText(lblInvThoiGian), fontName);
                    setCellText(infoTable.getRow(2).getCell(0), "Phương thức thanh toán", safeLabelText(lblInvStatus), fontName);
                    setCellText(infoTable.getRow(2).getCell(1), "Mã hóa đơn", safeLabelText(lblInvMaHD), fontName);
                    setCellText(infoTable.getRow(3).getCell(0), "Nhân viên", com.levitim.utils.SessionManager.getInstance().getCurrentUser() != null
                            ? com.levitim.utils.SessionManager.getInstance().getCurrentUser().getMaNhanVien() : "N/A", fontName);
                    setCellText(infoTable.getRow(3).getCell(1), "Ngày giờ thanh toán", LocalDateTime.now().format(dtFmt), fontName);

                    Map<String, List<DichVuTheoPhongDto>> grouped = new LinkedHashMap<>();
                    for (DichVuTheoPhongDto item : servicesByRoom) {
                        grouped.computeIfAbsent(item.maPhong == null ? "Không rõ phòng" : item.maPhong,
                                k -> new ArrayList<>()).add(item);
                    }
                    Map<String, TienPhongTheoPhongDto> roomChargeMap = new LinkedHashMap<>();
                    for (TienPhongTheoPhongDto rc : roomCharges) {
                        if (rc != null && rc.maPhong != null) {
                            roomChargeMap.put(rc.maPhong, rc);
                        }
                    }
                    List<String> roomOrder = new ArrayList<>(roomChargeMap.keySet());
                    for (String roomKey : grouped.keySet()) {
                        if (!roomOrder.contains(roomKey)) {
                            roomOrder.add(roomKey);
                        }
                    }

                    XWPFParagraph section2 = doc.createParagraph();
                    section2.setSpacingBefore(320);
                    section2.setSpacingAfter(120);
                    writeRun(section2, "PHẦN II - CHI TIẾT PHIẾU ĐẶT PHÒNG", fontName, 13, true);

                    XWPFTable bookingTable = doc.createTable(1, 6);
                    styleTable(bookingTable, 10000);
                    removeBorders(bookingTable);
                    setHeaderRow6(bookingTable.getRow(0), modernFont, "Mã phòng", "Loại tính", "Thời gian sử dụng", "Đơn giá", "Thành tiền", "Trạng thái");
                    setColumnWidth(bookingTable, 0, 1400);
                    setColumnWidth(bookingTable, 1, 1300);
                    setColumnWidth(bookingTable, 2, 2200);
                    setColumnWidth(bookingTable, 3, 1500);
                    setColumnWidth(bookingTable, 4, 1500);
                    setColumnWidth(bookingTable, 5, 2100);
                    if (roomCharges.isEmpty()) {
                        XWPFTableRow row = bookingTable.createRow();
                        setBodyCell(row.getCell(0), "-", modernFont, ParagraphAlignment.CENTER);
                        setBodyCell(row.getCell(1), "-", modernFont, ParagraphAlignment.CENTER);
                        setBodyCell(row.getCell(2), "-", modernFont, ParagraphAlignment.CENTER);
                        setBodyCell(row.getCell(3), "-", modernFont, ParagraphAlignment.RIGHT);
                        setBodyCell(row.getCell(4), "-", modernFont, ParagraphAlignment.RIGHT);
                        setBodyCell(row.getCell(5), "Không có dữ liệu", modernFont, ParagraphAlignment.LEFT);
                    } else {
                        for (TienPhongTheoPhongDto rc : roomCharges) {
                            XWPFTableRow row = bookingTable.createRow();
                            setBodyCell(row.getCell(0), rc.maPhong, modernFont, ParagraphAlignment.CENTER);
                            setBodyCell(row.getCell(1), rc.loaiTinh, modernFont, ParagraphAlignment.CENTER);
                            setBodyCell(row.getCell(2), rc.thoiGianSuDungText, modernFont, ParagraphAlignment.CENTER);
                            setBodyCell(row.getCell(3), moneyFmt.format(rc.donGia), modernFont, ParagraphAlignment.RIGHT);
                            setBodyCell(row.getCell(4), moneyFmt.format(rc.thanhTien), modernFont, ParagraphAlignment.RIGHT);
                            setBodyCell(row.getCell(5), rc.trangThaiTinhTien, modernFont, ParagraphAlignment.LEFT);
                        }
                    }
                    applyModernSummaryBorders(bookingTable);

                    XWPFParagraph section3 = doc.createParagraph();
                    section3.setSpacingBefore(300);
                    section3.setSpacingAfter(120);
                    writeRun(section3, "PHẦN III - CHI TIẾT DỊCH VỤ THEO PHÒNG", fontName, 13, true);

                    if (roomOrder.isEmpty()) {
                        XWPFParagraph empty = doc.createParagraph();
                        writeRun(empty, "Không phát sinh dịch vụ.", fontName, 11, false);
                    } else {
                        for (String roomKey : roomOrder) {
                            XWPFParagraph roomP = doc.createParagraph();
                            writeRun(roomP, "MÃ PHÒNG: " + roomKey, fontName, 12, true);

                            XWPFTable serviceTable = doc.createTable(1, 5);
                            styleTable(serviceTable, 10000);
                            removeBorders(serviceTable);
                            setHeaderRow(serviceTable.getRow(0), modernFont, "Dịch vụ", "SL", "Đơn giá", "Thành tiền", "Thời điểm");
                            setColumnWidth(serviceTable, 0, 4200);
                            setColumnWidth(serviceTable, 1, 900);
                            setColumnWidth(serviceTable, 2, 1700);
                            setColumnWidth(serviceTable, 3, 1700);
                            setColumnWidth(serviceTable, 4, 1500);

                            List<DichVuTheoPhongDto> roomServices = grouped.getOrDefault(roomKey, new ArrayList<>());
                            if (roomServices.isEmpty()) {
                                XWPFTableRow row = serviceTable.createRow();
                                setBodyCell(row.getCell(0), "Không phát sinh dịch vụ", modernFont, ParagraphAlignment.LEFT);
                                setBodyCell(row.getCell(1), "-", modernFont, ParagraphAlignment.CENTER);
                                setBodyCell(row.getCell(2), "-", modernFont, ParagraphAlignment.RIGHT);
                                setBodyCell(row.getCell(3), "-", modernFont, ParagraphAlignment.RIGHT);
                                setBodyCell(row.getCell(4), "-", modernFont, ParagraphAlignment.CENTER);
                            } else {
                                for (DichVuTheoPhongDto svc : roomServices) {
                                    XWPFTableRow row = serviceTable.createRow();
                                    setBodyCell(row.getCell(0), svc.tenDichVu == null ? "" : svc.tenDichVu, modernFont, ParagraphAlignment.LEFT);
                                    setBodyCell(row.getCell(1), String.valueOf(svc.soLuong), modernFont, ParagraphAlignment.CENTER);
                                    setBodyCell(row.getCell(2), moneyFmt.format(svc.donGia), modernFont, ParagraphAlignment.RIGHT);
                                    setBodyCell(row.getCell(3), moneyFmt.format(svc.thanhTien), modernFont, ParagraphAlignment.RIGHT);
                                    setBodyCell(row.getCell(4), svc.thoiDiemSuDung == null ? "" : svc.thoiDiemSuDung.format(dtFmt), modernFont, ParagraphAlignment.CENTER);
                                }
                            }
                            applyModernSummaryBorders(serviceTable);

                            XWPFParagraph roomBlockSpacing = doc.createParagraph();
                            roomBlockSpacing.setSpacingAfter(200);
                        }
                    }

                    String summaryFont = modernFont;
                    XWPFParagraph sumTitle = doc.createParagraph();
                    sumTitle.setSpacingBefore(340);
                    sumTitle.setSpacingAfter(120);
                    writeRun(sumTitle, "PHẦN IV - TỔNG KẾT THANH TOÁN", summaryFont, 13, true);

                    XWPFParagraph dateLine = doc.createParagraph();
                    dateLine.setAlignment(ParagraphAlignment.LEFT);
                    writeRun(dateLine, "Ngày " + LocalDate.now().getDayOfMonth() + " tháng " + LocalDate.now().getMonthValue()
                            + " năm " + LocalDate.now().getYear(), summaryFont, 13, false).setItalic(true);

                    XWPFTable sumTable = doc.createTable(7, 2);
                    styleTable(sumTable, 9200);
                    removeBorders(sumTable);
                    setSummaryRow(sumTable, 0, "Nội dung", "Thành tiền", summaryFont, true);
                    setSummaryRow(sumTable, 1, "Tổng dịch vụ tất cả phòng", moneyFmt.format(summary.tienDichVu), summaryFont, false);
                    setSummaryRow(sumTable, 2, "Tổng tiền phòng", moneyFmt.format(summary.tienPhong), summaryFont, false);
                    setSummaryRow(sumTable, 3, "Tiền cọc", "-" + moneyFmt.format(summary.tienCoc), summaryFont, false);
                    setSummaryRow(sumTable, 4, "Phụ thu", moneyFmt.format(summary.tienPhuThu), summaryFont, false);
                    setSummaryRow(sumTable, 5, "Khuyến mãi", "-" + moneyFmt.format(summary.tienKhuyenMai), summaryFont, false);
                    setSummaryRow(sumTable, 6, "TỔNG THANH TOÁN", moneyFmt.format(summary.tongPhaiThanhToan) + " VNĐ", summaryFont, true);
                    setColumnWidth(sumTable, 0, 5200);
                    setColumnWidth(sumTable, 1, 4000);
                    applyModernSummaryBorders(sumTable);

                    String sellerName = "N/A";
                    String sellerCode = "N/A";
                    var currentUser = com.levitim.utils.SessionManager.getInstance().getCurrentUser();
                    if (currentUser != null) {
                        sellerCode = currentUser.getMaNhanVien();
                        var nv = nhanVienDAO.findById(sellerCode);
                        if (nv != null && nv.getHoTenNhanVien() != null && !nv.getHoTenNhanVien().isBlank()) {
                            sellerName = nv.getHoTenNhanVien();
                        }
                    }

                    XWPFParagraph signSpacing = doc.createParagraph();
                    signSpacing.setSpacingBefore(420);
                    XWPFTable signTable = doc.createTable(2, 2);
                    styleTable(signTable, 10000);
                    removeBorders(signTable);
                    setCenteredCell(signTable.getRow(0).getCell(0), "Người mua hàng", fontName, 13, true);
                    setCenteredCell(signTable.getRow(0).getCell(1),
                            "Ngày " + LocalDate.now().getDayOfMonth() + " tháng " + LocalDate.now().getMonthValue()
                                    + " năm " + LocalDate.now().getYear() + "\nNgười bán hàng",
                            fontName, 13, true);
                    setCenteredCell(signTable.getRow(1).getCell(0), "(Ký, ghi rõ họ tên)", fontName, 13, false);
                    setCenteredCell(signTable.getRow(1).getCell(1),
                            "(Ký, ghi rõ họ tên)\n\nMã NV: " + sellerCode + "\n" + sellerName,
                            fontName, 13, false);

                    doc.write(fos);
                }

                Platform.runLater(() -> AlertUtils.showInfo("Xuất Word",
                        "Hóa đơn Word đã được lưu tại:\n" + file.getAbsolutePath()));
            } catch (Exception ex) {
                ex.printStackTrace();
                Platform.runLater(() -> AlertUtils.showError("Lỗi", "Không xuất được Word: " + ex.getMessage()));
            }
        }).start();
    }

    @FXML
    private void applyCheckoutPromoCode(ActionEvent event) {
        if (currentCheckoutMaDatPhong == null || currentCheckoutMaDatPhong.isBlank()) {
            AlertUtils.showError("Lỗi", "Chưa có phiếu trả phòng để áp dụng mã khuyến mãi.");
            return;
        }
        String code = txtCheckoutPromoCode == null ? "" : txtCheckoutPromoCode.getText().trim();
        currentCheckoutPromoCode = code.isBlank() ? null : code;

        try {
            TongHopHoaDonDto summary = invoiceDAO.getInvoiceSummary(currentCheckoutMaDatPhong, currentCheckoutPromoCode);
            java.text.DecimalFormat fmt = new java.text.DecimalFormat("#,###");
            if (lblInvTienPhong != null) lblInvTienPhong.setText(fmt.format(summary.tienPhong) + "đ");
            if (lblInvTienDV != null) lblInvTienDV.setText(fmt.format(summary.tienDichVu) + "đ");
            if (lblInvTienPhuThu != null) lblInvTienPhuThu.setText(fmt.format(summary.tienPhuThu) + "đ");
            if (lblInvTienKM != null) lblInvTienKM.setText("-" + fmt.format(summary.tienKhuyenMai) + "đ");
            if (lblInvTienCoc != null) lblInvTienCoc.setText("-" + fmt.format(summary.tienCoc) + "đ");
            if (lblInvTongCuoi != null) lblInvTongCuoi.setText(fmt.format(summary.tongPhaiThanhToan) + "đ");
            if (lblInvSoTienQR != null) lblInvSoTienQR.setText(fmt.format(summary.tongPhaiThanhToan) + "đ");
            currentPendingAmount = (long) summary.tongPhaiThanhToan;
            calculateCheckoutChange();

            if (summary.maKhuyenMai == null && currentCheckoutPromoCode != null) {
                AlertUtils.showError("Khuyến mãi", "Mã khuyến mãi không hợp lệ hoặc đã hết hạn.");
                currentCheckoutPromoCode = null;
            } else if (currentCheckoutPromoCode != null) {
                AlertUtils.showInfo("Khuyến mãi", "Đã áp dụng mã " + summary.maKhuyenMai + ".");
            }
        } catch (Exception ex) {
            AlertUtils.showError("Lỗi", "Không thể áp dụng khuyến mãi: " + ex.getMessage());
        }
    }

    private void setSummaryRow(XWPFTable table, int rowIndex, String label, String value, String fontName, boolean bold) {
        XWPFTableRow row = table.getRow(rowIndex);
        setBodyCell(row.getCell(0), label, fontName, ParagraphAlignment.LEFT, bold);
        setBodyCell(row.getCell(1), value, fontName, ParagraphAlignment.RIGHT, bold);
    }

    private String safeLabelText(Label label) {
        return label == null || label.getText() == null ? "" : label.getText();
    }

    private void insertHotelLogo(XWPFDocument doc) {
        try (java.io.InputStream is = getClass().getResourceAsStream("/images/logo.png")) {
            if (is == null) return;
            int pictureType = XWPFDocument.PICTURE_TYPE_PNG;
            String fileName = "logo.png";

            XWPFParagraph paragraph = doc.createParagraph();
            paragraph.setAlignment(ParagraphAlignment.LEFT);
            XWPFRun run = paragraph.createRun();
            run.addPicture(is, pictureType, fileName, Units.toEMU(55), Units.toEMU(55));
        } catch (Exception ignored) {
        }
    }

    private XWPFRun writeRun(XWPFParagraph paragraph, String text, String fontName, int size, boolean bold) {
        XWPFRun run = paragraph.createRun();
        run.setFontFamily(fontName);
        run.setFontSize(size);
        run.setBold(bold);
        run.setText(text);
        return run;
    }

    private void styleTable(XWPFTable table, int width) {
        table.setWidthType(TableWidthType.DXA);
        table.setWidth(width);
    }

    private void setHeaderRow(XWPFTableRow row, String fontName, String c1, String c2, String c3, String c4, String c5) {
        setBodyCell(row.getCell(0), c1, fontName, ParagraphAlignment.CENTER, true);
        setBodyCell(row.getCell(1), c2, fontName, ParagraphAlignment.CENTER, true);
        setBodyCell(row.getCell(2), c3, fontName, ParagraphAlignment.CENTER, true);
        setBodyCell(row.getCell(3), c4, fontName, ParagraphAlignment.CENTER, true);
        setBodyCell(row.getCell(4), c5, fontName, ParagraphAlignment.CENTER, true);
    }

    private void setHeaderRow6(XWPFTableRow row, String fontName, String c1, String c2, String c3, String c4, String c5, String c6) {
        setBodyCell(row.getCell(0), c1, fontName, ParagraphAlignment.CENTER, true);
        setBodyCell(row.getCell(1), c2, fontName, ParagraphAlignment.CENTER, true);
        setBodyCell(row.getCell(2), c3, fontName, ParagraphAlignment.CENTER, true);
        setBodyCell(row.getCell(3), c4, fontName, ParagraphAlignment.CENTER, true);
        setBodyCell(row.getCell(4), c5, fontName, ParagraphAlignment.CENTER, true);
        setBodyCell(row.getCell(5), c6, fontName, ParagraphAlignment.CENTER, true);
    }

    private void setCellText(org.apache.poi.xwpf.usermodel.XWPFTableCell cell, String label, String value, String fontName) {
        cell.removeParagraph(0);
        XWPFParagraph p = cell.addParagraph();
        p.setSpacingAfter(140);
        XWPFRun r1 = p.createRun();
        r1.setFontFamily(fontName);
        r1.setFontSize(13);
        r1.setBold(true);
        r1.setText(label + ": ");

        XWPFRun r2 = p.createRun();
        r2.setFontFamily(fontName);
        r2.setFontSize(13);
        r2.setText(value == null ? "" : value);
    }

    private void setBodyCell(org.apache.poi.xwpf.usermodel.XWPFTableCell cell, String value, String fontName,
                             ParagraphAlignment align) {
        setBodyCell(cell, value, fontName, align, false);
    }

    private void setBodyCell(org.apache.poi.xwpf.usermodel.XWPFTableCell cell, String value, String fontName,
                             ParagraphAlignment align, boolean bold) {
        cell.removeParagraph(0);
        XWPFParagraph p = cell.addParagraph();
        p.setAlignment(align);
        XWPFRun run = p.createRun();
        run.setFontFamily(fontName);
        run.setFontSize(13);
        run.setBold(bold);
        run.setText(value == null ? "" : value);
    }

    private void setCenteredCell(org.apache.poi.xwpf.usermodel.XWPFTableCell cell, String text, String fontName, int size, boolean bold) {
        cell.removeParagraph(0);
        XWPFParagraph p = cell.addParagraph();
        p.setAlignment(ParagraphAlignment.CENTER);
        p.setVerticalAlignment(TextAlignment.CENTER);
        String[] lines = text.split("\n");
        for (int i = 0; i < lines.length; i++) {
            XWPFRun run = p.createRun();
            run.setFontFamily(fontName);
            run.setFontSize(size);
            run.setBold(bold);
            run.setText(lines[i]);
            if (i < lines.length - 1) run.addBreak();
        }
    }

    private void removeBorders(XWPFTable table) {
        table.setTopBorder(XWPFTable.XWPFBorderType.NONE, 0, 0, "FFFFFF");
        table.setBottomBorder(XWPFTable.XWPFBorderType.NONE, 0, 0, "FFFFFF");
        table.setLeftBorder(XWPFTable.XWPFBorderType.NONE, 0, 0, "FFFFFF");
        table.setRightBorder(XWPFTable.XWPFBorderType.NONE, 0, 0, "FFFFFF");
        table.setInsideHBorder(XWPFTable.XWPFBorderType.NONE, 0, 0, "FFFFFF");
        table.setInsideVBorder(XWPFTable.XWPFBorderType.NONE, 0, 0, "FFFFFF");
    }

    private void applyModernSummaryBorders(XWPFTable table) {
        for (XWPFTableRow row : table.getRows()) {
            for (int i = 0; i < row.getTableCells().size(); i++) {
                org.apache.poi.xwpf.usermodel.XWPFTableCell cell = row.getCell(i);
                org.openxmlformats.schemas.wordprocessingml.x2006.main.CTTcPr tcPr = cell.getCTTc().getTcPr();
                if (tcPr == null) {
                    tcPr = cell.getCTTc().addNewTcPr();
                }
                CTTcBorders borders = tcPr.isSetTcBorders() ? tcPr.getTcBorders() : tcPr.addNewTcBorders();
                CTBorder bottom = borders.isSetBottom() ? borders.getBottom() : borders.addNewBottom();
                bottom.setVal(STBorder.SINGLE);
                bottom.setSz(java.math.BigInteger.valueOf(6));
                bottom.setColor("D0D0D0");
                if (borders.isSetLeft()) borders.getLeft().setVal(STBorder.NONE);
                if (borders.isSetRight()) borders.getRight().setVal(STBorder.NONE);
                if (borders.isSetTop()) borders.getTop().setVal(STBorder.NONE);
            }
        }
    }

    private void setColumnWidth(XWPFTable table, int col, int widthTwips) {
        for (XWPFTableRow row : table.getRows()) {
            org.openxmlformats.schemas.wordprocessingml.x2006.main.CTTcPr tcPr = row.getCell(col).getCTTc().getTcPr();
            if (tcPr == null) {
                tcPr = row.getCell(col).getCTTc().addNewTcPr();
            }
            CTTblWidth width = tcPr.isSetTcW() ? tcPr.getTcW() : tcPr.addNewTcW();
            width.setType(STTblWidth.DXA);
            width.setW(java.math.BigInteger.valueOf(widthTwips));
        }
    }

    private void applyPageMargins(XWPFDocument doc) {
        CTSectPr sectPr = doc.getDocument().getBody().isSetSectPr()
                ? doc.getDocument().getBody().getSectPr()
                : doc.getDocument().getBody().addNewSectPr();
        CTPageMar mar = sectPr.isSetPgMar() ? sectPr.getPgMar() : sectPr.addNewPgMar();
        mar.setLeft(java.math.BigInteger.valueOf(1440));
        mar.setRight(java.math.BigInteger.valueOf(1440));
        mar.setTop(java.math.BigInteger.valueOf(1200));
        mar.setBottom(java.math.BigInteger.valueOf(1200));
    }

    @FXML
    public void saveCheckoutQRImage(ActionEvent event) {
        if (checkoutQrImageView == null || checkoutQrImageView.getImage() == null) {
            AlertUtils.showError("Lỗi", "Không có mã QR để lưu.");
            return;
        }
        javafx.stage.FileChooser fc = new javafx.stage.FileChooser();
        fc.setTitle("Lưu Ảnh QR");
        fc.getExtensionFilters().add(new javafx.stage.FileChooser.ExtensionFilter("Image Files", "*.png"));
        fc.setInitialFileName("QR_TraPhong_" + (currentCheckoutMaDatPhong != null ? currentCheckoutMaDatPhong : "") + ".png");
        java.io.File file = fc.showSaveDialog(overlayCheckoutInvoice.getScene().getWindow());
        if (file == null) return;
        new Thread(() -> {
            try {
                java.awt.image.BufferedImage bufImg = javafx.embed.swing.SwingFXUtils.fromFXImage(checkoutQrImageView.getImage(), null);
                javax.imageio.ImageIO.write(bufImg, "png", file);
                Platform.runLater(() -> AlertUtils.showInfo("Lưu ảnh", "Mã QR đã được lưu tại:\n" + file.getAbsolutePath()));
            } catch (Exception ex) {
                Platform.runLater(() -> AlertUtils.showError("Lỗi", "Không thể lưu ảnh QR: " + ex.getMessage()));
            }
        }).start();
    }

    private void navigateToDocumentsTab() {
        try {
            javafx.scene.Scene scene = rootPane.getScene();
            Button btnDocument = (Button) scene.lookup("#btnDocument");
            if (btnDocument != null) btnDocument.fire();
        } catch (Exception e) {
            System.err.println("Không thể chuyển sang màn hình Chứng từ: " + e.getMessage());
        }
    }

    private static class RoomDetailContext {
        String maChiTietPDP;
        String nguoiDaiDien;
        String maPhong;
        double donGiaDat;
        LocalDateTime ngayNhanDuKien;
        LocalDateTime ngayTraDuKien;
        LocalDateTime ngayNhanThucTe;
        LocalDateTime ngayTraThucTe;
        String trangThaiCTPDP;
    }

    private void showExistingBookingDetail(LichDatPhongDto booking) {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Chi tiết phiếu đặt phòng");
        dialog.setHeaderText(null);
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        dialog.getDialogPane().setStyle("-fx-background-color: #f8fafc;");
        dialog.getDialogPane().setPrefWidth(980);
        dialog.getDialogPane().setPrefHeight(760);

        Button closeBtn = (Button) dialog.getDialogPane().lookupButton(ButtonType.CLOSE);
        if (closeBtn != null) {
            closeBtn.setText("Đóng");
            closeBtn.setStyle("-fx-background-color: white; -fx-border-color: #cbd5e1; -fx-border-radius: 8; -fx-background-radius: 8; -fx-padding: 8 16; -fx-text-fill: #334155;");
        }

        RoomDetailContext ctx = loadRoomDetailContext(booking.maDatPhong, booking.maPhong);

        VBox wrapper = new VBox(14);
        wrapper.setStyle("-fx-background-color: white; -fx-background-radius: 12; -fx-border-radius: 12; -fx-border-color: #e2e8f0; -fx-padding: 18;");

        VBox headerCard = new VBox(8);
        headerCard.setStyle("-fx-background-color: #eef2ff; -fx-background-radius: 10; -fx-padding: 12 14;");
        HBox headerTop = new HBox();
        headerTop.setAlignment(Pos.CENTER_LEFT);
        Label lblTitle = new Label("CHI TIẾT PHIẾU ĐẶT PHÒNG");
        lblTitle.setStyle("-fx-font-size: 20px; -fx-font-weight: 800; -fx-text-fill: #4338ca;");
        Region headerSpacer = new Region();
        HBox.setHgrow(headerSpacer, Priority.ALWAYS);
        String statusRaw = ctx == null ? null : ctx.trangThaiCTPDP;
        String statusText = switch (statusRaw == null ? "" : statusRaw) {
            case "ChoNhanPhong" -> "Chờ nhận phòng";
            case "DaNhanPhong", "DangLuuTru" -> "Đang ở";
            case "DaTraPhong" -> "Đã trả";
            case "DaHuy" -> "Đã hủy";
            case "VangMat" -> "Vắng mặt";
            default -> (statusRaw == null || statusRaw.isBlank()) ? "Không rõ" : statusRaw;
        };
        String statusStyle = switch (statusRaw == null ? "" : statusRaw) {
            case "ChoNhanPhong" -> "-fx-background-color: #fef3c7; -fx-text-fill: #b45309;";
            case "DaNhanPhong", "DangLuuTru" -> "-fx-background-color: #dcfce7; -fx-text-fill: #166534;";
            case "DaTraPhong" -> "-fx-background-color: #dbeafe; -fx-text-fill: #1d4ed8;";
            case "DaHuy", "VangMat" -> "-fx-background-color: #fee2e2; -fx-text-fill: #b91c1c;";
            default -> "-fx-background-color: #e2e8f0; -fx-text-fill: #334155;";
        };
        Label lblStatusBadge = new Label(statusText);
        lblStatusBadge.setStyle(statusStyle + " -fx-font-size: 12px; -fx-font-weight: 800; -fx-background-radius: 999; -fx-padding: 6 12;");
        headerTop.getChildren().addAll(lblTitle, headerSpacer, lblStatusBadge);
        Label lblSub = new Label("Mã phiếu: " + booking.maDatPhong + "  |  Người đại diện: " + (ctx == null ? booking.tenKhachHang : ctx.nguoiDaiDien));
        lblSub.setStyle("-fx-font-size: 13px; -fx-text-fill: #334155; -fx-font-weight: 700;");
        headerCard.getChildren().addAll(headerTop, lblSub);

        List<String[]> roomDetailRows = new ArrayList<>();
        if (ctx != null) {
            DateTimeFormatter dtf = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
            roomDetailRows.add(new String[]{
                    ctx.maChiTietPDP,
                    ctx.maPhong,
                    formatter.format(ctx.donGiaDat) + "đ",
                    ctx.ngayNhanDuKien == null ? "---" : ctx.ngayNhanDuKien.format(dtf),
                    ctx.ngayTraDuKien == null ? "---" : ctx.ngayTraDuKien.format(dtf),
                    ctx.ngayNhanThucTe == null ? "---" : ctx.ngayNhanThucTe.format(dtf),
                    ctx.ngayTraThucTe == null ? "---" : ctx.ngayTraThucTe.format(dtf)
            });
        }

        List<String[]> serviceRows = loadServiceUsageRowsByRoom(ctx == null ? null : ctx.maChiTietPDP);
        List<String[]> receiptRows = loadReceiptDetailRowsByRoom(ctx == null ? null : ctx.maChiTietPDP);
        List<String[]> roomChangeRows = loadRoomChangeDetailRowsByRoom(booking.maDatPhong, booking.maPhong, ctx == null ? null : ctx.maChiTietPDP);

        VBox detailSection = createDataSection(
                "PHẦN 1: CHI TIẾT PHIẾU ĐẶT PHÒNG",
                new String[]{"Mã chi tiết", "Phòng", "Đơn giá đặt", "Nhận dự kiến", "Trả dự kiến", "Nhận thực tế", "Trả thực tế"},
                new double[]{140, 90, 120, 160, 160, 150, 150},
                roomDetailRows
        );

        VBox serviceSection = createDataSection(
                "PHẦN 2: CHI TIẾT DỊCH VỤ PHÒNG ĐÃ DÙNG",
                new String[]{"Thời điểm", "Dịch vụ", "SL", "Đơn giá", "Thành tiền", "Ghi chú"},
                new double[]{170, 260, 70, 120, 120, 170},
                serviceRows
        );
        VBox receiptSection = createDataSection(
                "PHẦN 3: PHIẾU THU CỦA RIÊNG PHÒNG NÀY",
                new String[]{"Mã phiếu thu", "Ngày thu", "Số tiền", "PTTT", "Ghi chú"},
                new double[]{140, 140, 120, 120, 360},
                receiptRows
        );
        VBox roomChangeSection = createDataSection(
                "PHẦN 4: DANH SÁCH PHIẾU ĐỔI PHÒNG CỦA PHÒNG NÀY",
                new String[]{"Mã phiếu đổi", "Phòng cũ", "Phòng mới", "Chênh lệch", "Thời điểm", "PTTT"},
                new double[]{140, 110, 110, 120, 170, 120},
                roomChangeRows
        );

        wrapper.getChildren().addAll(headerCard, detailSection, serviceSection, receiptSection, roomChangeSection);
        ScrollPane scroll = new ScrollPane(wrapper);
        scroll.setFitToWidth(true);
        scroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setStyle("-fx-background-color: transparent; -fx-background: transparent;");
        dialog.getDialogPane().setContent(scroll);
        dialog.showAndWait();
    }

    private VBox createDataSection(String title, String[] headers, double[] widths, List<String[]> rows) {
        VBox section = new VBox(8);
        section.setStyle("-fx-background-color: #f8fafc; -fx-background-radius: 10; -fx-padding: 12; -fx-border-color: #e2e8f0; -fx-border-radius: 10;");

        Label lblTitle = new Label(title);
        lblTitle.setStyle("-fx-font-size: 12px; -fx-font-weight: 800; -fx-text-fill: #334155;");

        HBox headerRow = new HBox(8);
        headerRow.setStyle("-fx-background-color: #eef2ff; -fx-background-radius: 8; -fx-padding: 8 10;");
        for (int i = 0; i < headers.length; i++) {
            Label lbl = new Label(headers[i]);
            lbl.setStyle("-fx-font-size: 12px; -fx-font-weight: 700; -fx-text-fill: #4338ca;");
            lbl.setMaxWidth(Double.MAX_VALUE);
            HBox.setHgrow(lbl, Priority.ALWAYS);
            headerRow.getChildren().add(lbl);
        }

        VBox body = new VBox(4);
        if (rows == null || rows.isEmpty()) {
            Label empty = new Label("Không có dữ liệu.");
            empty.setStyle("-fx-font-size: 12px; -fx-text-fill: #94a3b8; -fx-padding: 4 2;");
            body.getChildren().add(empty);
        } else {
            for (String[] row : rows) {
                HBox r = new HBox(8);
                r.setStyle("-fx-background-color: white; -fx-background-radius: 8; -fx-padding: 8 10; -fx-border-color: #e2e8f0; -fx-border-radius: 8;");
                for (int i = 0; i < headers.length; i++) {
                    String value = (row != null && i < row.length && row[i] != null && !row[i].isBlank()) ? row[i] : "---";
                    Label lbl = new Label(value);
                    lbl.setStyle("-fx-font-size: 12px; -fx-text-fill: #1f2937;");
                    lbl.setWrapText(true);
                    lbl.setMaxWidth(Double.MAX_VALUE);
                    HBox.setHgrow(lbl, Priority.ALWAYS);
                    r.getChildren().add(lbl);
                }
                body.getChildren().add(r);
            }
        }

        section.getChildren().addAll(lblTitle, headerRow, body);
        return section;
    }

    private RoomDetailContext loadRoomDetailContext(String maDatPhong, String maPhong) {
        String sql = "SELECT TOP 1 CTPDP.maChiTietPhieuDatPhong, CTPDP.maPhong, CTPDP.donGiaDat, CTPDP.trangThaiCTPDP, " +
                "       CTPDP.thoiGianNhanPhongThucTe, CTPDP.thoiGianTraPhongThucTe, " +
                "       PDP.ngayDat, PDP.thoiGianNhanDuKien, PDP.thoiGianTraDuKien, " +
                "       COALESCE(KHDD.hoTenKH, KHCT.hoTenKH) AS nguoiDaiDien " +
                "FROM PhieuDatPhong PDP " +
                "JOIN ChiTietPhieuDatPhong CTPDP ON CTPDP.maPhieuDatPhong = PDP.maPhieuDatPhong " +
                "LEFT JOIN KhachHang KHDD ON KHDD.maKH = PDP.khachHangDaiDien " +
                "LEFT JOIN KhachHang KHCT ON KHCT.maKH = CTPDP.maKhachHang " +
                "WHERE PDP.maPhieuDatPhong = ? AND CTPDP.maPhong = ? " +
                "ORDER BY CASE WHEN CTPDP.trangThaiCTPDP IN (N'ChoNhanPhong', N'DangLuuTru', N'DaNhanPhong') THEN 0 ELSE 1 END, CTPDP.maChiTietPhieuDatPhong DESC";
        String fallbackSql = "SELECT TOP 1 CTPDP.maChiTietPhieuDatPhong, CTPDP.maPhong, CTPDP.donGiaDat, CTPDP.trangThaiCTPDP, " +
                "       CTPDP.thoiGianNhanPhongThucTe, CTPDP.thoiGianTraPhongThucTe, " +
                "       PDP.ngayDat, PDP.thoiGianNhanDuKien, PDP.thoiGianTraDuKien, " +
                "       COALESCE(KHDD.hoTenKH, KHCT.hoTenKH) AS nguoiDaiDien " +
                "FROM PhieuDatPhong PDP " +
                "JOIN ChiTietPhieuDatPhong CTPDP ON CTPDP.maPhieuDatPhong = PDP.maPhieuDatPhong " +
                "LEFT JOIN KhachHang KHDD ON KHDD.maKH = PDP.khachHangDaiDien " +
                "LEFT JOIN KhachHang KHCT ON KHCT.maKH = CTPDP.maKhachHang " +
                "WHERE PDP.maPhieuDatPhong = ? " +
                "ORDER BY CASE WHEN CTPDP.trangThaiCTPDP IN (N'ChoNhanPhong', N'DangLuuTru', N'DaNhanPhong') THEN 0 ELSE 1 END, CTPDP.maChiTietPhieuDatPhong DESC";
        try (java.sql.Connection conn = com.levitim.utils.DBConnection.getConnection();
             java.sql.PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, maDatPhong);
            ps.setString(2, maPhong);
            try (java.sql.ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapRoomDetailContext(rs);
            }
            try (java.sql.PreparedStatement ps2 = conn.prepareStatement(fallbackSql)) {
                ps2.setString(1, maDatPhong);
                try (java.sql.ResultSet rs2 = ps2.executeQuery()) {
                    if (rs2.next()) return mapRoomDetailContext(rs2);
                }
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    private RoomDetailContext mapRoomDetailContext(java.sql.ResultSet rs) throws java.sql.SQLException {
        RoomDetailContext ctx = new RoomDetailContext();
        ctx.maChiTietPDP = rs.getString("maChiTietPhieuDatPhong");
        ctx.nguoiDaiDien = rs.getString("nguoiDaiDien");
        ctx.maPhong = rs.getString("maPhong");
        ctx.donGiaDat = rs.getDouble("donGiaDat");
        ctx.trangThaiCTPDP = rs.getString("trangThaiCTPDP");
        java.sql.Timestamp tsNhanDK = rs.getTimestamp("thoiGianNhanDuKien");
        java.sql.Timestamp tsTraDK = rs.getTimestamp("thoiGianTraDuKien");
        java.sql.Timestamp tsNhanTT = rs.getTimestamp("thoiGianNhanPhongThucTe");
        java.sql.Timestamp tsTraTT = rs.getTimestamp("thoiGianTraPhongThucTe");
        ctx.ngayNhanDuKien = tsNhanDK == null ? null : tsNhanDK.toLocalDateTime();
        ctx.ngayTraDuKien = tsTraDK == null ? null : tsTraDK.toLocalDateTime();
        ctx.ngayNhanThucTe = tsNhanTT == null ? null : tsNhanTT.toLocalDateTime();
        ctx.ngayTraThucTe = tsTraTT == null ? null : tsTraTT.toLocalDateTime();
        return ctx;
    }

    private List<String[]> loadReceiptDetailRowsByRoom(String maChiTietPDP) {
        List<String[]> rows = new ArrayList<>();
        if (maChiTietPDP == null || maChiTietPDP.isBlank()) return rows;
        String sql = "SELECT PT.maPhieuThu, PT.ngayThanhToan, PT.soTienCoc, PT.phuongThucThanhToan, PT.ghiChu " +
                "FROM PhieuThu PT WHERE PT.maChiTietPDP = ? " +
                "ORDER BY PT.ngayThanhToan DESC, PT.maPhieuThu DESC";
        try (java.sql.Connection conn = com.levitim.utils.DBConnection.getConnection();
             java.sql.PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, maChiTietPDP);
            try (java.sql.ResultSet rs = ps.executeQuery()) {
                DateTimeFormatter tf = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
                while (rs.next()) {
                    java.sql.Timestamp ts = rs.getTimestamp("ngayThanhToan");
                    rows.add(new String[]{
                            rs.getString("maPhieuThu"),
                            ts == null ? "---" : ts.toLocalDateTime().format(tf),
                            formatter.format(rs.getDouble("soTienCoc")) + "đ",
                            rs.getString("phuongThucThanhToan"),
                            rs.getString("ghiChu")
                    });
                }
            }
        } catch (Exception ignored) {
        }
        return rows;
    }

    private List<String[]> loadRoomChangeDetailRowsByRoom(String maDatPhong, String maPhong, String maChiTietPDP) {
        List<String[]> rows = new ArrayList<>();
        String checkTableSql = "SELECT 1 FROM sys.objects WHERE object_id = OBJECT_ID(N'dbo.PhieuDoiPhong') AND type = 'U'";
        String sql = "SELECT maPhieuDoiPhong, phongCu, phongMoi, donGiaCu, donGiaMoi, thoiDiemTao, phuongThucThanhToan " +
                "FROM PhieuDoiPhong WHERE maPhieuDatPhong = ? AND (maChiTietPDP = ? OR phongCu = ? OR phongMoi = ?) " +
                "ORDER BY thoiDiemTao DESC, maPhieuDoiPhong DESC";
        try (java.sql.Connection conn = com.levitim.utils.DBConnection.getConnection();
             java.sql.PreparedStatement checkPs = conn.prepareStatement(checkTableSql)) {
            try (java.sql.ResultSet rsCheck = checkPs.executeQuery()) {
                if (!rsCheck.next()) return rows;
            }
            try (java.sql.PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, maDatPhong);
                ps.setString(2, maChiTietPDP == null ? "" : maChiTietPDP);
                ps.setString(3, maPhong == null ? "" : maPhong);
                ps.setString(4, maPhong == null ? "" : maPhong);
                try (java.sql.ResultSet rs = ps.executeQuery()) {
                    DateTimeFormatter tf = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
                    while (rs.next()) {
                        double cu = rs.getDouble("donGiaCu");
                        double moi = rs.getDouble("donGiaMoi");
                        rows.add(new String[]{
                                rs.getString("maPhieuDoiPhong"),
                                rs.getString("phongCu"),
                                rs.getString("phongMoi"),
                                ((moi - cu) >= 0 ? "+" : "") + formatter.format(moi - cu) + "đ",
                                rs.getTimestamp("thoiDiemTao") == null ? "---" : rs.getTimestamp("thoiDiemTao").toLocalDateTime().format(tf),
                                rs.getString("phuongThucThanhToan")
                        });
                    }
                }
            }
        } catch (Exception ignored) {
        }
        return rows;
    }

    private List<String[]> loadServiceUsageRowsByRoom(String maChiTietPDP) {
        List<String[]> rows = new ArrayList<>();
        if (maChiTietPDP == null || maChiTietPDP.isBlank()) return rows;
        String sql = "SELECT CTDV.thoiDiemSuDung, DV.tenDichVu, CTDV.soLuong, DV.donGia, (CTDV.soLuong * DV.donGia) AS thanhTien, CTDV.ghiChu " +
                "FROM ChiTietDichVu CTDV " +
                "JOIN DichVu DV ON DV.maDichVu = CTDV.maDichVu " +
                "WHERE CTDV.maChiTietPhieuDatPhong = ? " +
                "ORDER BY CTDV.thoiDiemSuDung DESC";
        try (java.sql.Connection conn = com.levitim.utils.DBConnection.getConnection();
             java.sql.PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, maChiTietPDP);
            try (java.sql.ResultSet rs = ps.executeQuery()) {
                DateTimeFormatter tf = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
                while (rs.next()) {
                    java.sql.Timestamp ts = rs.getTimestamp("thoiDiemSuDung");
                    rows.add(new String[]{
                            ts == null ? "---" : ts.toLocalDateTime().format(tf),
                            rs.getString("tenDichVu"),
                            String.valueOf(rs.getInt("soLuong")),
                            formatter.format(rs.getDouble("donGia")) + "đ",
                            formatter.format(rs.getDouble("thanhTien")) + "đ",
                            rs.getString("ghiChu")
                    });
                }
            }
        } catch (Exception ignored) {
        }
        return rows;
    }

    @FXML
    public void showNewBookingModal(ActionEvent event) {
        if (overlayNewBooking != null) {
            overlayNewBooking.setVisible(true);
            
            // Nếu không phải là đang khôi phục dữ liệu (selectedRooms đang trống) thì mới clear trắng
            if (selectedRooms.isEmpty()) {
                selectedKH = null;
                availableRoomsList.clear();
                if (fpAvailableRooms != null) fpAvailableRooms.getChildren().clear();
                if (lblSelectedCount != null) lblSelectedCount.setText("Đã chọn: 0 phòng");
                if (vboxPriceDetails != null) vboxPriceDetails.getChildren().clear();
                if (txtSearchPhone != null) txtSearchPhone.clear();
                paneCustomerResult.setVisible(false);
                lblSearchStatus.setText("Vui lòng nhập số điện thoại để tiếp tục");
                lblSearchStatus.setStyle("-fx-text-fill: #94a3b8; -fx-font-style: italic;");
                if (tabCustomerType != null) tabCustomerType.getSelectionModel().select(0);
            } else {
                // Nếu đang khôi phục, vẽ lại ngay các thẻ phòng đã tìm thấy trước đó
                renderAvailableRooms();
            }

            if (cbxLoaiThue != null && !cbxLoaiThue.getProperties().containsKey("listener_init")) {
                cbxLoaiThue.setOnAction(e -> applyCustomerModeUi());
                cbxLoaiThue.getProperties().put("listener_init", true);
            }
            if (tabCustomerType != null && !customerTabListenerInitialized) {
                tabCustomerType.getSelectionModel().selectedIndexProperty().addListener((obs, oldV, newV) -> applyCustomerModeUi());
                customerTabListenerInitialized = true;
            }
            initWalkinTimeListeners();
            applyCustomerModeUi();

            String newID = "PDP-" + System.currentTimeMillis();
            if (txtMaDatPhong != null)
                txtMaDatPhong.setText(newID);

            // Tự động điền ngày đặt phòng
            if (txtBookingDate != null)
                txtBookingDate.setText(LocalDate.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy")));

            LocalDateTime now = LocalDateTime.now();
            DateTimeFormatter dtFmt = BOOKING_DATE_TIME_FMT;

            LocalDateTime defaultCheckin = now.toLocalDate().atTime(14, 0);
            if (now.getHour() >= 14) {
                defaultCheckin = now.toLocalDate().plusDays(1).atTime(14, 0);
            }
            LocalDateTime defaultCheckout = defaultCheckin.toLocalDate().plusDays(1).atTime(12, 0);

            if (resolveCustomerMode() == CustomerBookingMode.WALKIN_CUSTOMER && !isOvernightSelected()) {
                defaultCheckin = now.withSecond(0).withNano(0);
                defaultCheckout = defaultCheckin.plusHours(2);
                if (dpWalkinDate != null) dpWalkinDate.setValue(defaultCheckin.toLocalDate());
                if (txtWalkinCheckinHour != null) txtWalkinCheckinHour.setText(defaultCheckin.format(DateTimeFormatter.ofPattern("HH:mm")));
                if (txtWalkinDurationHours != null) txtWalkinDurationHours.setText("2");
            }

            if (txtCheckinTime != null) txtCheckinTime.setText(defaultCheckin.format(dtFmt));
            if (txtCheckoutTime != null) txtCheckoutTime.setText(defaultCheckout.format(dtFmt));
            updateWalkinDateTimeInputs();

            txtCheckinTime.textProperty().addListener((obs, oldV, newV) -> calculateTemporaryPrice());
            txtCheckoutTime.textProperty().addListener((obs, oldV, newV) -> calculateTemporaryPrice());

            calculateTemporaryPrice();

            if (com.levitim.gui.khachhang.KhachHangController.lastAddedCustomer != null) {
                selectedKH = com.levitim.gui.khachhang.KhachHangController.lastAddedCustomer;
                txtSearchPhone.setText(selectedKH.getSoDienThoai());
                if (tabCustomerType != null) tabCustomerType.getSelectionModel().select(0);
                paneCustomerResult.setVisible(true);
                lblResName.setText(selectedKH.getHoTenKH());
                lblResCCCD.setText(selectedKH.getCccd());
                lblResNat.setText(selectedKH.getQuocTich());
                lblSearchStatus.setText("Đã nhận khách hàng mới thêm từ hệ thống!");
                lblSearchStatus.setStyle("-fx-text-fill: #10b981;");

                com.levitim.gui.khachhang.KhachHangController.lastAddedCustomer = null;
            }
        }
    }

    @FXML
    public void handleSearchAvailableRooms(ActionEvent event) {
        try {
            updateWalkinDateTimeInputs();
            LocalDateTime checkin = LocalDateTime.parse(txtCheckinTime.getText().trim(), BOOKING_DATE_TIME_FMT);
            LocalDateTime checkout = LocalDateTime.parse(txtCheckoutTime.getText().trim(), BOOKING_DATE_TIME_FMT);

            if (!checkout.isAfter(checkin)) {
                AlertUtils.showError("Lỗi", "Ngày trả phòng phải sau ngày nhận phòng!");
                return;
            }

            String maLoaiPhong = null;
            if (cbxLoaiPhongFilter != null && cbxLoaiPhongFilter.getValue() != null 
                && !cbxLoaiPhongFilter.getValue().equals("Tất cả loại phòng")) {
                
                String tenLoaiChosen = cbxLoaiPhongFilter.getValue();
                List<com.levitim.entity.LoaiPhong> allTypes = loaiPhongDAO.findAll();
                for (com.levitim.entity.LoaiPhong lp : allTypes) {
                    if (lp.getTenLoaiPhong().equals(tenLoaiChosen)) {
                        maLoaiPhong = lp.getMaLoaiPhong();
                        break;
                    }
                }
            }

            availableRoomsList = bookingDAO.getAvailableRooms(checkin, checkout, maLoaiPhong);
            selectedRooms.clear();
            renderAvailableRooms();
            calculateTemporaryPrice();

            if (availableRoomsList.isEmpty()) {
                AlertUtils.showInfo("Thông báo", "Không tìm thấy phòng trống trong khoảng thời gian đã chọn.");
            }
        } catch (Exception ex) {
            AlertUtils.showError("Lỗi", "Dữ liệu thời gian chưa hợp lệ. Vui lòng kiểm tra ngày/giờ nhận và trả phòng.");
        }
    }

    private void renderAvailableRooms() {
        if (fpAvailableRooms == null) return;
        fpAvailableRooms.getChildren().clear();

        String loaiThueKey = getLoaiThueKey();

        for (PhongDto room : availableRoomsList) {
            com.levitim.entity.BangGia gia = bangGiaDAO.findPrice(room.maLoaiPhong, loaiThueKey);
            String priceStr = (gia != null) ? formatter.format(gia.getDonGia()) + "đ" : "---";

            VBox card = new VBox(4);
            card.setStyle("-fx-background-color: white; -fx-border-color: #e2e8f0; -fx-border-radius: 8; -fx-background-radius: 8; -fx-padding: 10 14; -fx-cursor: hand; -fx-min-width: 130;");
            card.setAlignment(Pos.CENTER);

            Label lblName = new Label(room.tenPhong);
            lblName.setStyle("-fx-font-weight: bold; -fx-font-size: 13px; -fx-text-fill: #1e293b;");
            Label lblType = new Label(room.loaiPhong);
            lblType.setStyle("-fx-font-size: 11px; -fx-text-fill: #94a3b8;");
            Label lblPrice = new Label(priceStr);
            lblPrice.setStyle("-fx-font-size: 11px; -fx-text-fill: #5c7cfa; -fx-font-weight: bold;");

            card.getChildren().addAll(lblName, lblType, lblPrice);

            if (selectedRooms.contains(room)) {
                card.setStyle("-fx-background-color: #eff6ff; -fx-border-color: #5c7cfa; -fx-border-width: 2; -fx-border-radius: 8; -fx-background-radius: 8; -fx-padding: 10 14; -fx-cursor: hand; -fx-min-width: 130;");
            }

            card.setOnMouseClicked(e -> {
                if (selectedRooms.contains(room)) {
                    selectedRooms.remove(room);
                } else {
                    selectedRooms.add(room);
                }
                renderAvailableRooms();
                calculateTemporaryPrice();
            });

            fpAvailableRooms.getChildren().add(card);
        }

        if (lblSelectedCount != null) {
            lblSelectedCount.setText("Đã chọn: " + selectedRooms.size() + " phòng");
        }
    }

    @FXML
    public void handleSelectQuick10(ActionEvent event) {
        if (availableRoomsList.isEmpty()) {
            AlertUtils.showInfo("Thông báo", "Vui lòng tìm phòng trống trước!");
            return;
        }
        int count = 0;
        for (PhongDto room : availableRoomsList) {
            if (count >= 10) break;
            if (!selectedRooms.contains(room)) {
                selectedRooms.add(room);
                count++;
            }
        }
        renderAvailableRooms();
        calculateTemporaryPrice();
    }

    private String getLoaiThueKey() {
        if (cbxLoaiThue == null || cbxLoaiThue.getValue() == null) return "NghiDem";
        return switch (cbxLoaiThue.getValue()) {
            case "Nghỉ giờ" -> "NghiGio";
            case "Nghỉ ngày" -> "NghiNgay";
            default -> "NghiDem";
        };
    }

    private String getLoaiThueLabel() {
        if (cbxLoaiThue == null || cbxLoaiThue.getValue() == null) return "đêm";
        return switch (cbxLoaiThue.getValue()) {
            case "Nghỉ giờ" -> "giờ";
            case "Nghỉ ngày" -> "ngày";
            default -> "đêm";
        };
    }

    private void calculateTemporaryPrice() {
        try {
            if (selectedRooms.isEmpty()) {
                lblSummaryRoom.setText("--- chưa chọn phòng ---");
                lblSummaryRoomPrice.setText("0đ");
                lblSummaryTotal.setText("0đ");
                lblSummaryDeposit.setText("0đ");
                if (vboxPriceDetails != null) vboxPriceDetails.getChildren().clear();
                return;
            }

            updateWalkinDateTimeInputs();
            LocalDateTime chi = LocalDateTime.parse(txtCheckinTime.getText().trim(), BOOKING_DATE_TIME_FMT);
            LocalDateTime cho = LocalDateTime.parse(txtCheckoutTime.getText().trim(), BOOKING_DATE_TIME_FMT);

            String loaiThueKey = getLoaiThueKey();
            String loaiThueLabel = getLoaiThueLabel();

            // Tính số đơn vị thời gian
            long units;
            if ("NghiGio".equals(loaiThueKey)) {
                units = java.time.Duration.between(chi, cho).toHours();
                if (units < 1) units = 1;
            } else {
                units = ChronoUnit.DAYS.between(chi.toLocalDate(), cho.toLocalDate());
                if (units < 1) units = 1;
            }

            // Tính giá từng phòng
            if (vboxPriceDetails != null) vboxPriceDetails.getChildren().clear();
            double subTotal = 0;

            for (PhongDto room : selectedRooms) {
                com.levitim.entity.BangGia gia = bangGiaDAO.findPrice(room.maLoaiPhong, loaiThueKey);
                double unitPrice = (gia != null) ? gia.getDonGia() : 0;
                double roomTotal = unitPrice * units;
                subTotal += roomTotal;

                // Render dòng chi tiết
                if (vboxPriceDetails != null) {
                    javafx.scene.layout.HBox row = new javafx.scene.layout.HBox();
                    row.setAlignment(Pos.CENTER_LEFT);
                    Label lbl = new Label(room.tenPhong + " (" + room.loaiPhong + ") x " + units + " " + loaiThueLabel);
                    lbl.setStyle("-fx-text-fill: #64748b; -fx-font-size: 12px;");
                    javafx.scene.layout.Region spacer = new javafx.scene.layout.Region();
                    javafx.scene.layout.HBox.setHgrow(spacer, javafx.scene.layout.Priority.ALWAYS);
                    Label lblP = new Label(formatter.format(roomTotal) + "đ");
                    lblP.setStyle("-fx-text-fill: #334155; -fx-font-size: 12px;");
                    row.getChildren().addAll(lbl, spacer, lblP);
                    vboxPriceDetails.getChildren().add(row);
                }
            }

            double total = subTotal;

            lblSummaryRoom.setText(selectedRooms.size() + " phòng x " + units + " " + loaiThueLabel);
            lblSummaryRoomPrice.setText(formatter.format(subTotal) + "đ");
            lblSummaryTotal.setText(formatter.format(total) + "đ");
            lblSummaryDeposit.setText(formatter.format(total / 2) + "đ");
        } catch (Exception ex) {
            // parse lỗi thì khỏi tính
        }
    }

    @FXML
    public void closeNewBookingModal(ActionEvent event) {
        if (overlayNewBooking != null) {
            overlayNewBooking.setVisible(false);
        }
    }

    private void resetNewBookingDraft() {
        selectedKH = null;
        selectedRooms.clear();
        availableRoomsList.clear();
        pendingSelectedRooms.clear();
        pendingAvailableRooms.clear();
        isReturningFromCustomer = false;
    }

    @FXML
    public void handleCheckCustomer(ActionEvent event) {
        String keyword = txtSearchPhone.getText().trim();
        if (keyword.isEmpty()) {
            lblSearchStatus.setText("Vui lòng nhập SĐT hoặc CCCD!");
            lblSearchStatus.setStyle("-fx-text-fill: #ef4444;");
            return;
        }

        boolean isPhone = ValidationUtils.isVietnamPhone(keyword);
        boolean isCitizenId = ValidationUtils.isCitizenIdLike(keyword);
        if (!isPhone && !isCitizenId) {
            lblSearchStatus.setText("Dữ liệu không đúng định dạng SĐT/CCCD.");
            lblSearchStatus.setStyle("-fx-text-fill: #ef4444;");
            return;
        }

        var kh = isPhone ? khDAO.findByPhone(keyword) : khDAO.findByCitizenId(keyword);
        if (kh != null) {
            this.selectedKH = kh;
            paneCustomerResult.setVisible(true);
            
            // Ép màu đen và render dữ liệu khách hàng
            lblResName.setText(kh.getHoTenKH() != null ? kh.getHoTenKH().toUpperCase() : "N/A");
            lblResName.setStyle("-fx-text-fill: #1e293b; -fx-font-weight: bold;"); 
            lblResCCCD.setText(kh.getCccd() != null ? kh.getCccd() : "N/A");
            lblResCCCD.setStyle("-fx-text-fill: #1e293b; -fx-font-weight: bold;"); 
            lblResNat.setText(kh.getQuocTich() != null ? kh.getQuocTich() : "N/A");
            lblResNat.setStyle("-fx-text-fill: #1e293b; -fx-font-weight: bold;");

            lblSearchStatus.setText("Tìm thấy khách hàng!");
            lblSearchStatus.setStyle("-fx-text-fill: #10b981; -fx-font-weight: bold;");
        } else {
            this.selectedKH = null;
            paneCustomerResult.setVisible(false);
            lblSearchStatus.setText((isPhone ? "SĐT" : "CCCD") + " này chưa có trong hệ thống.");
            lblSearchStatus.setStyle("-fx-text-fill: #ef4444;");
            AlertUtils.showInfo("Thông báo",
                    "Khách hàng mới! Vui lòng ấn nút 'Quản lý KH' để thêm thông tin vào hệ thống.");
        }
    }

    @FXML
    public void goToCustomerModule(ActionEvent event) {
        // Lưu lại danh sách phòng đang chọn và kết quả tìm kiếm hiện tại
        pendingSelectedRooms.clear();
        pendingSelectedRooms.addAll(selectedRooms);
        
        pendingAvailableRooms.clear();
        pendingAvailableRooms.addAll(availableRoomsList);
        
        isReturningFromCustomer = true;

        // Đóng modal hiện tại
        closeNewBookingModal(null);
        // Giả lập click vào nút Khách hàng ở Sidebar
        try {
            javafx.scene.Scene scene = rootPane.getScene();
            Button btnCust = (Button) scene.lookup("#btnCustomer");
            if (btnCust != null) {
                btnCust.fire();
            }
        } catch (Exception e) {
            AlertUtils.showError("Lỗi", "Vui lòng bấm mục 'Khách hàng' ở menu bên trái.");
        }
    }

    @FXML
    public void confirmNewBooking(ActionEvent event) {
        CustomerBookingMode mode = resolveCustomerMode();
        if (selectedKH == null) {
            AlertUtils.showError("Lỗi", "Hãy kiểm tra khách hàng trước khi xác nhận!");
            return;
        }
        if (selectedRooms.isEmpty()) {
            AlertUtils.showError("Lỗi", "Hãy tìm và chọn ít nhất 1 phòng!");
            return;
        }

        try {
            TaoPhieuDatPhongRequestDto req = new TaoPhieuDatPhongRequestDto();
            req.maPhieuDatPhong = txtMaDatPhong.getText();

            // Danh sách phòng đã chọn
            for (PhongDto room : selectedRooms) {
                req.dsPhong.add(room.maPhong);
            }
            // Legacy fallback
            req.maPhong = selectedRooms.get(0).maPhong;

            req.maKH = selectedKH.getMaKH();
            req.loaiThue = getLoaiThueKey();

            updateWalkinDateTimeInputs();
            req.thoiGianNhan = LocalDateTime.parse(txtCheckinTime.getText().trim(), BOOKING_DATE_TIME_FMT);
            req.thoiGianTra = LocalDateTime.parse(txtCheckoutTime.getText().trim(), BOOKING_DATE_TIME_FMT);
            req.soNguoi = Integer.parseInt(txtAdults.getText()) + Integer.parseInt(txtChildren.getText());
            req.ghiChu = txtNote.getText();

            // Tính tổng giá cho tất cả phòng
            String loaiThueKey = getLoaiThueKey();
            long units;
            if ("NghiGio".equals(loaiThueKey)) {
                units = java.time.Duration.between(req.thoiGianNhan, req.thoiGianTra).toHours();
                if (units < 1) units = 1;
            } else {
                units = ChronoUnit.DAYS.between(req.thoiGianNhan.toLocalDate(), req.thoiGianTra.toLocalDate());
                if (units < 1) units = 1;
            }

            double subTotal = 0;
            for (PhongDto room : selectedRooms) {
                com.levitim.entity.BangGia gia = bangGiaDAO.findPrice(room.maLoaiPhong, loaiThueKey);
                double unitPrice = (gia != null) ? gia.getDonGia() : 0;
                subTotal += unitPrice * units;
            }
            req.donGiaDaChot = subTotal;

            if (mode == CustomerBookingMode.WALKIN_CUSTOMER) {
                req.tienCoc = 0;
                boolean saved = bookingDAO.createNewBooking(req);
                if (!saved) {
                    AlertUtils.showError("Lỗi", "Không thể lưu phiếu vãng lai.");
                    return;
                }
                for (PhongDto room : selectedRooms) {
                    bookingDAO.checkIn(req.maPhieuDatPhong, room.maPhong, req.maKH);
                }
                if (overlayNewBooking != null) {
                    overlayNewBooking.setVisible(false);
                }
                loadDataFromDB();
                AlertUtils.showInfo("Thành công", "Đã tạo phiếu vãng lai và check-in ngay cho khách.");
                return;
            }

            // Kích hoạt phiếu thu cọc QR (không tạo hóa đơn ở bước đặt cọc)
            if (overlayReceiptModal != null) {
                // Ẩn form đặt phòng cũ đi
                if (overlayNewBooking != null) {
                    overlayNewBooking.setVisible(false);
                }
                overlayReceiptModal.setVisible(true);
                showQRInvoice(req);
            }

        } catch (Exception ex) {
            AlertUtils.showError("Lỗi dữ liệu",
                    "Định dạng ngày hoặc số liệu không đúng. Vui lòng kiểm tra lại: dd/MM/yyyy HH:mm");
        }
    }

    private void showQRInvoice(TaoPhieuDatPhongRequestDto req) {
        String billCode = "PT-" + System.currentTimeMillis() % 100000;
        long amount = (long) (req.donGiaDaChot / 2); // 50% cọc
        req.tienCoc = amount;

        java.text.NumberFormat formatterStr = java.text.NumberFormat.getInstance(new java.util.Locale("vi", "VN"));
        DateTimeFormatter dfUI = DateTimeFormatter.ofPattern("dd/MM/yyyy");
        DateTimeFormatter dDayOnly = DateTimeFormatter.ofPattern("dd/MM");

        // Cập nhật thông tin trên UI Receipt
        // Chỉnh màu chữ TỐI để không bị chìm vào nền trắng
        String darkText = "-fx-text-fill: #1e293b; -fx-font-size: 14px; -fx-font-weight: bold;";

        if (lblReceiptPhieuThu != null) {
            lblReceiptPhieuThu.setText(billCode);
        }
        if (lblReceiptMaDP != null) {
            lblReceiptMaDP.setText(req.maPhieuDatPhong);
            lblReceiptMaDP.setStyle(darkText);
        }
        if (lblReceiptNhanVien != null) {
            com.levitim.entity.TaiKhoan u = com.levitim.utils.SessionManager.getInstance().getCurrentUser();
            String nvDisplay = "Lễ tân hệ thống";
            if (u != null) {
                com.levitim.entity.NhanVien nv = nhanVienDAO.findById(u.getMaNhanVien());
                if (nv != null) {
                    nvDisplay = nv.getHoTenNhanVien() + " (" + nv.getMaNhanVien() + ")";
                } else {
                    nvDisplay = u.getTenDangNhap() + " (" + u.getMaNhanVien() + ")";
                }
            }
            lblReceiptNhanVien.setText(nvDisplay);
            lblReceiptNhanVien.setStyle(darkText);
        }
        if (lblReceiptNgayTT != null) {
            lblReceiptNgayTT.setText(LocalDate.now().format(dfUI));
            lblReceiptNgayTT.setStyle(darkText);
        }

        if (selectedKH != null) {
            if (lblReceiptTenKH != null) {
                lblReceiptTenKH.setText(selectedKH.getHoTenKH());
                lblReceiptTenKH.setStyle(darkText);
            }
            if (lblReceiptCCCD != null) {
                lblReceiptCCCD.setText(selectedKH.getCccd() != null ? selectedKH.getCccd() : "Không");
                lblReceiptCCCD.setStyle(darkText);
            }
            if (lblReceiptSDT != null) {
                lblReceiptSDT.setText(selectedKH.getSoDienThoai());
                lblReceiptSDT.setStyle(darkText);
            }
            if (lblReceiptEmail != null) {
                lblReceiptEmail.setText("[Chưa cập nhật]");
                lblReceiptEmail.setStyle(darkText);
            }

            if (lblReceiptSignKH != null) {
                lblReceiptSignKH.setText(selectedKH.getHoTenKH());
                lblReceiptSignKH.setStyle(darkText);
            }
            if (lblReceiptSignKHTime != null) {
                lblReceiptSignKHTime.setText("Ngày: " + LocalDate.now().format(dfUI));
                lblReceiptSignKHTime.setStyle(darkText);
            }
        }

        long days = ChronoUnit.DAYS.between(req.thoiGianNhan.toLocalDate(), req.thoiGianTra.toLocalDate());
        if (days < 1)
            days = 1;

        if (lblReceiptPhong != null) {
            // Build room names from selected rooms
            StringBuilder roomNames = new StringBuilder();
            for (PhongDto r : selectedRooms) {
                if (roomNames.length() > 0) roomNames.append(", ");
                roomNames.append(r.tenPhong);
            }
            lblReceiptPhong.setText(roomNames.length() > 0 ? roomNames.toString() : "---");
            lblReceiptPhong.setStyle(darkText);
        }
        if (lblReceiptNgayNhan != null) {
            lblReceiptNgayNhan.setText(req.thoiGianNhan.format(dDayOnly));
            lblReceiptNgayNhan.setStyle(darkText);
        }
        if (lblReceiptNgayTra != null) {
            lblReceiptNgayTra.setText(req.thoiGianTra.format(dDayOnly));
            lblReceiptNgayTra.setStyle(darkText);
        }
        if (lblReceiptDem != null) {
            lblReceiptDem.setText(days + " đêm");
            lblReceiptDem.setStyle(darkText);
        }
        if (lblReceiptKhach != null)
            lblReceiptKhach.setText(req.soNguoi + " khách");

        String priceStr = formatterStr.format(req.donGiaDaChot) + "đ";
        String cocStr = formatterStr.format(amount) + "đ";
        if (lblReceiptTienPhongDesc != null)
            lblReceiptTienPhongDesc.setText("Tiền phòng x " + days + " đêm");
        if (lblReceiptTienPhong != null)
            lblReceiptTienPhong.setText(priceStr);
        if (lblReceiptTong != null)
            lblReceiptTong.setText(priceStr);
        if (lblReceiptCoc != null)
            lblReceiptCoc.setText(cocStr);
        if (lblReceiptConLai != null)
            lblReceiptConLai.setText(cocStr); // Mới cọc 50%

        if (lblReceiptSignNV != null) {
            com.levitim.entity.TaiKhoan u = com.levitim.utils.SessionManager.getInstance().getCurrentUser();
            String nvName = "Lễ tân hệ thống";
            if (u != null) {
                com.levitim.entity.NhanVien nv = nhanVienDAO.findById(u.getMaNhanVien());
                nvName = (nv != null) ? nv.getHoTenNhanVien() : u.getTenDangNhap();
            }
            lblReceiptSignNV.setText(nvName);
            lblReceiptSignNV.setStyle(darkText);
        }
        if (lblReceiptSignNVTime != null) {
            lblReceiptSignNVTime.setText("Ngày: " + LocalDate.now().format(dfUI));
            lblReceiptSignNVTime.setStyle(darkText);
        }

        // PayOS Setup
        long orderCode = System.currentTimeMillis();
        String description = "Coc " + req.maPhieuDatPhong;
        if (description.length() > 25)
            description = description.substring(0, 25);

        final String finalCocStr = cocStr;
        final String finalBillCode = billCode;
        final String finalDescription = description;

        // Chạy tạo link PayOS trong thread riêng để không block UI
        new Thread(() -> {
            try {
                if (payOS == null) {
                    Platform.runLater(() -> {
                        AlertUtils.showError("Lỗi", "PayOS chưa được cấu hình đúng.");
                        startPaymentPolling(finalBillCode, amount); // Fallback sang polling thủ công
                    });
                    return;
                }

                PaymentLinkItem item = PaymentLinkItem.builder()
                        .name("Tiền cọc phòng")
                        .quantity(1)
                        .price((long) amount)
                        .build();
                List<PaymentLinkItem> items = new ArrayList<>();
                items.add(item);

                CreatePaymentLinkRequest paymentData = CreatePaymentLinkRequest.builder()
                        .orderCode(orderCode)
                        .amount((long) amount)
                        .description(finalDescription)
                        .items(items)
                        .cancelUrl("https://levitim.com/cancel")
                        .returnUrl("https://levitim.com/return")
                        .build();

                CreatePaymentLinkResponse response = payOS.paymentRequests().create(paymentData);
                String qrCodeUrl = response.getQrCode();

                Platform.runLater(() -> {
                    if (qrImageView != null && response != null) {
                        try {
                            String emvcoPayload = response.getQrCode();
                            String encodedPayload = java.net.URLEncoder.encode(emvcoPayload, "UTF-8");
                            String dynamicQrImageUrl = "https://api.qrserver.com/v1/create-qr-code/?size=300x300&data=" + encodedPayload;
                            
                            qrImageView.setImage(new javafx.scene.image.Image(dynamicQrImageUrl, true));
                        } catch (Exception px) {
                            System.err.println("Không thể tạo link QR PayOS: " + px.getMessage());
                        }
                    }

                    if (lblReceiptNganHang != null) {
                        String bankName = response.getBin();
                        if ("970422".equals(bankName)) bankName = "MB Bank (Ngân hàng Quân đội)";
                        lblReceiptNganHang.setText(bankName);
                        lblReceiptNganHang.setStyle(darkText);
                    }
                    if (lblReceiptSoTaiKhoan != null) {
                        lblReceiptSoTaiKhoan.setText(getTransferAccountNumber());
                        lblReceiptSoTaiKhoan.setStyle(darkText);
                    }
                    if (lblReceiptChuTaiKhoan != null) {
                        lblReceiptChuTaiKhoan.setText(getTransferAccountName());
                        lblReceiptChuTaiKhoan.setStyle(darkText);
                    }
                    if (lblReceiptSoTien != null) {
                        lblReceiptSoTien.setText(finalCocStr);
                        lblReceiptSoTien.setStyle("-fx-text-fill: #ef4444; -fx-font-size: 18px; -fx-font-weight: bold;");
                    }

                    this.pendingBookingReq = req;
                    this.pendingAmount = amount;
                    this.currentBillCode = String.valueOf(orderCode);
                    this.currentPendingAmount = amount;
                    this.isDepositTransferPaid = false;

                    startPaymentPolling(String.valueOf(orderCode), amount);
                });
            } catch (Throwable e) {
                System.err.println("LỖI NGHIÊM TRỌNG KHI GỌI TẠO QR PAYOS: " + e.getMessage());
                e.printStackTrace();
                // FALLBACK: Nếu lỗi PayOS hoặc chưa cấu hình, dùng VietQR chuẩn (Thanh toán thủ
                // công)
                Platform.runLater(() -> {
                    String bankCode = com.levitim.utils.ConfigUtils.getProperty("qr.bank.code", "vietinbank");
                    String accNum = getTransferAccountNumber();
                    String accName = getTransferAccountName();

                    if (lblReceiptNganHang != null) {
                        lblReceiptNganHang.setText(bankCode.toUpperCase());
                        lblReceiptNganHang.setStyle(darkText);
                    }
                    if (lblReceiptSoTaiKhoan != null) {
                        lblReceiptSoTaiKhoan.setText(accNum);
                        lblReceiptSoTaiKhoan.setStyle(darkText);
                    }
                    if (lblReceiptChuTaiKhoan != null) {
                        lblReceiptChuTaiKhoan.setText(accName);
                        lblReceiptChuTaiKhoan.setStyle(darkText);
                    }
                    if (lblReceiptSoTien != null) {
                        lblReceiptSoTien.setText(finalCocStr);
                        lblReceiptSoTien.setStyle("-fx-text-fill: #ef4444; -fx-font-size: 18px; -fx-font-weight: bold;");
                    }

                    String encodedName = accName.replace(" ", "%20");
                    String fallbackQr = String.format(
                            "https://img.vietqr.io/image/%s-%s-compact2.png?amount=%d&addInfo=%s&accountName=%s",
                            bankCode, accNum, amount, finalBillCode, encodedName);

                    if (qrImageView != null)
                        qrImageView.setImage(new javafx.scene.image.Image(fallbackQr, true));

                    this.pendingBookingReq = req;
                    this.pendingAmount = amount;
                    this.isDepositTransferPaid = false;

                    // Chuyển sang chế độ xác nhận thủ công
                    if (lblPaymentStatus != null) {
                        lblPaymentStatus.setText("🔸 Chế độ xác nhận thủ công (Vietinbank)");
                        lblPaymentStatus
                                .setStyle("-fx-text-fill: #f59e0b; -fx-font-weight: bold; -fx-font-size: 13px;");
                    }
                    if (btnConfirmPayment != null) {
                        btnConfirmPayment.setDisable(true);
                        btnConfirmPayment.setText("Chờ chuyển khoản thành công");
                        btnConfirmPayment.setStyle(
                                "-fx-background-color: #f59e0b; -fx-background-radius: 6px; -fx-border-radius: 6px; -fx-padding: 10 30; -fx-text-fill: white; -fx-font-weight: bold; -fx-font-size: 14px; -fx-opacity: 1;");
                    }
                });
            }
        }).start();
    }

    private void startPaymentPolling(String orderCode, long expectedAmount) {
        // Dừng polling cũ nếu có
        stopPaymentPolling();

        // Reset UI nút
        if (btnConfirmPayment != null) {
            btnConfirmPayment.setVisible(true);
            btnConfirmPayment.setDisable(true);
            btnConfirmPayment.setStyle(
                    "-fx-background-color: #94a3b8; -fx-background-radius: 6px; -fx-border-radius: 6px; -fx-padding: 10 30; -fx-text-fill: white; -fx-font-weight: bold; -fx-font-size: 14px; -fx-opacity: 1;");
        }
        if (lblPaymentStatus != null) {
            lblPaymentStatus.setText("⏳ Đang dò tìm thanh toán từ ngân hàng (0s)...");
            lblPaymentStatus.setStyle("-fx-text-fill: #f59e0b; -fx-font-weight: bold; -fx-font-size: 13px;");
        }

        if (payOS == null) {
            if (lblPaymentStatus != null) {
                lblPaymentStatus.setText("⚠️ Chuyển khoản tự động chưa sẵn sàng. Vui lòng chọn thanh toán tiền mặt.");
                lblPaymentStatus.setStyle("-fx-text-fill: #f59e0b; -fx-font-weight: bold; -fx-font-size: 12px;");
            }
            if (btnConfirmPayment != null) {
                btnConfirmPayment.setDisable(true);
                btnConfirmPayment.setStyle(
                        "-fx-background-color: #94a3b8; -fx-background-radius: 6px; -fx-border-radius: 6px; -fx-padding: 10 30; -fx-text-fill: white; -fx-font-weight: bold; -fx-font-size: 14px; -fx-opacity: 1;");
                btnConfirmPayment.setText("Chờ chuyển khoản thành công");
            }
            return;
        }

        // Bắt đầu polling mỗi 4 giây qua PayOS API
        final int[] pollCount = { 0 };
        paymentPollingTimeline = new javafx.animation.Timeline(
                new javafx.animation.KeyFrame(
                        javafx.util.Duration.seconds(4),
                        e -> {
                            pollCount[0] += 4;
                            if (lblPaymentStatus != null && lblPaymentStatus.getText().startsWith("⏳")) {
                                lblPaymentStatus
                                        .setText("⏳ Đang dò tìm thanh toán từ ngân hàng (" + pollCount[0] + "s)...");
                            }
                            checkPaymentStatus(orderCode);
                        }));
        paymentPollingTimeline.setCycleCount(javafx.animation.Animation.INDEFINITE);
        paymentPollingTimeline.play();
    }

    private void checkPaymentStatus(String orderCodeStr) {
        if (payOS == null || isCheckingPayment)
            return;

        isCheckingPayment = true;
        long orderCode = Long.parseLong(orderCodeStr);

        new Thread(() -> {
            try {
                PaymentLink paymentLink = payOS.paymentRequests().get(orderCode);
                PaymentLinkStatus status = paymentLink.getStatus();
                System.out.println("[PayOS] Polling status cho Order " + orderCode + ": " + status.name());

                if (PaymentLinkStatus.PAID.equals(status)) {
                    stopPaymentPolling();
                    Platform.runLater(this::onPaymentDetected);
                } else if (PaymentLinkStatus.CANCELLED.equals(status) || PaymentLinkStatus.EXPIRED.equals(status)) {
                    stopPaymentPolling();
                    Platform.runLater(() -> {
                        if (lblPaymentStatus != null) {
                            lblPaymentStatus.setText("❌ Giao dịch đã bị hủy hoặc hết hạn.");
                            lblPaymentStatus
                                    .setStyle("-fx-text-fill: #e11d48; -fx-font-weight: bold; -fx-font-size: 13px;");
                        }
                    });
                }
            } catch (Exception ex) {
                System.err.println("[Polling Lỗi] " + ex.getMessage());
                ex.printStackTrace();
            } finally {
                isCheckingPayment = false;
            }
        }).start();
    }

    private void onPaymentDetected() {
        isDepositTransferPaid = true;
        if (lblPaymentStatus != null) {
            lblPaymentStatus.setText("✅ Đã nhận tiền thành công!");
            lblPaymentStatus.setStyle("-fx-text-fill: #10b981; -fx-font-weight: bold; -fx-font-size: 13px;");
        }
        if (lblWaitStatus != null) {
            lblWaitStatus.setText("Đã thanh toán");
            lblWaitStatus.setStyle("-fx-background-color: #10b981; -fx-text-fill: white; -fx-padding: 6 15; -fx-background-radius: 20; -fx-font-size: 12px;");
        }

        if (btnConfirmPayment != null) {
            btnConfirmPayment.setVisible(true); // Đảm bảo nút vẫn hiện
            btnConfirmPayment.setDisable(false); // Cho phép nhấn
            btnConfirmPayment.setText("Hoàn tất & Đóng"); // Đổi tên nút
            btnConfirmPayment.setStyle(
                    "-fx-background-color: #10b981; " +
                            "-fx-background-radius: 6px; " +
                            "-fx-border-radius: 6px; " +
                            "-fx-padding: 10 30; " +
                            "-fx-text-fill: white; " +
                            "-fx-font-weight: bold; " +
                            "-fx-font-size: 14px; " +
                            "-fx-opacity: 1;");
        }

        com.levitim.utils.AlertUtils.showInfo("Thanh toán thành công",
                "Hệ thống đã xác nhận giao dịch. Vui lòng nhấn 'Hoàn tất' để lưu phiếu.");
    }

    private void checkLastAddedCustomer() {
        try {
            KhachHang latest = khDAO.getLatestCustomer();
            if (latest != null) {
                // Nếu khách hàng mới được thêm (ID lớn nhất) và form đang trống hoặc khác ID
                // hiện tại
                if (selectedKH == null || !selectedKH.getMaKH().equals(latest.getMaKH())) {
                    Platform.runLater(() -> {
                        if (txtSearchPhone != null) {
                            txtSearchPhone.setText(latest.getSoDienThoai());
                            handleCheckCustomer(null);
                        }
                    });
                }
            }
        } catch (Exception e) {
            // Im lặng nếu có lỗi
        }
    }

    private void stopPaymentPolling() {
        if (javafx.application.Platform.isFxApplicationThread()) {
            if (paymentPollingTimeline != null) {
                paymentPollingTimeline.stop();
                paymentPollingTimeline = null;
            }
            isCheckingPayment = false;
        } else {
            javafx.application.Platform.runLater(() -> {
                if (paymentPollingTimeline != null) {
                    paymentPollingTimeline.stop();
                    paymentPollingTimeline = null;
                }
                isCheckingPayment = false;
            });
        }
    }

    @FXML
    public void processPayment(ActionEvent event) {
        if (pendingBookingReq == null) {
            if (overlayReceiptModal != null)
                overlayReceiptModal.setVisible(false);
            return;
        }

        if (paneDepositTransfer != null && paneDepositTransfer.isVisible() && !isDepositTransferPaid) {
            AlertUtils.showError("Cảnh báo", "Chưa xác nhận chuyển khoản thành công, không thể hoàn tất.");
            return;
        }
        if (paneDepositCash != null && paneDepositCash.isVisible()) {
            String receivedStr = txtDepositCashReceived != null
                    ? txtDepositCashReceived.getText().replaceAll("[^0-9]", "")
                    : "";
            long received = receivedStr.isBlank() ? 0 : Long.parseLong(receivedStr);
            if (received < pendingAmount) {
                AlertUtils.showError("Cảnh báo", "Số tiền khách đưa chưa đủ tiền cọc.");
                return;
            }
        }

        boolean ok = bookingDAO.createNewBooking(pendingBookingReq);
        if (ok) {
            loadDataFromDB(); // Cập nhật lại lịch Gantt
            resetNewBookingDraft(); // Làm mới form đặt phòng sau khi đã thu cọc thành công
            com.levitim.utils.AlertUtils.showInfo("Thành công", "Đã lưu phiếu đặt phòng vào hệ thống.");

            if (overlayReceiptModal != null)
                overlayReceiptModal.setVisible(false);
            if (overlayNewBooking != null)
                overlayNewBooking.setVisible(false);

            pendingBookingReq = null;
            pendingAmount = 0;
            currentBillCode = null;
            isDepositTransferPaid = false;
            stopPaymentPolling();
        } else {
            com.levitim.utils.AlertUtils.showError("Lỗi", "Không thể lưu dữ liệu vào Database.");
        }
    }

    @FXML
    public void cancelPayment(ActionEvent event) {
        if (pendingBookingReq == null) {
            // Đã trả tiền tự động xong (hoặc không có đơn) -> Thoát nhanh.
            stopPaymentPolling();
            if (overlayReceiptModal != null)
                overlayReceiptModal.setVisible(false);
            if (overlayNewBooking != null)
                overlayNewBooking.setVisible(false);
            return;
        }
        if (currentBillCode != null && payOS != null) {
            long orderCode = Long.parseLong(currentBillCode);
            new Thread(() -> {
                try {
                    payOS.paymentRequests().cancel(orderCode, "Nhan vien huy phieu");
                } catch (Exception e) {
                }
            }).start();
        }

        stopPaymentPolling();
        pendingBookingReq = null;
        pendingAmount = 0;
        currentBillCode = null;
        isDepositTransferPaid = false;

        if (overlayReceiptModal != null)
            overlayReceiptModal.setVisible(false);
        if (overlayNewBooking != null)
            overlayNewBooking.setVisible(false);
    }

    @FXML
    public void closeReceiptModal(ActionEvent event) {
        stopPaymentPolling();
        if (overlayReceiptModal != null) {
            overlayReceiptModal.setVisible(false);
        }
    }

    private void populateTodayActivities() {
        if (vboxCheckinToday == null || vboxCheckoutToday == null || bookingsList == null) return;
        
        vboxCheckinToday.getChildren().clear();
        vboxCheckoutToday.getChildren().clear();
        
        LocalDate today = LocalDate.now();
        java.time.format.DateTimeFormatter timeFmt = java.time.format.DateTimeFormatter.ofPattern("HH:mm");
        
        int inCount = 0;
        int outCount = 0;
        
        for (LichDatPhongDto b : bookingsList) {
            if (b.ngayNhan.equals(today)) {
                HBox row = createActivityRow(b.tenKhachHang != null ? b.tenKhachHang : "Khách", b.maPhong, "14:00", "#e0e7ff", "#4f46e5");
                vboxCheckinToday.getChildren().add(row);
                inCount++;
            }
            if (b.ngayTra.equals(today)) {
                HBox row = createActivityRow(b.tenKhachHang != null ? b.tenKhachHang : "Khách", b.maPhong, "12:00", "#ffedd5", "#ea580c");
                vboxCheckoutToday.getChildren().add(row);
                outCount++;
            }
        }
        
        if (inCount == 0) {
            Label noData = new Label("Không có khách đến");
            noData.setStyle("-fx-text-fill: #94a3b8; -fx-font-style: italic;");
            vboxCheckinToday.getChildren().add(noData);
        }
        if (outCount == 0) {
            Label noData = new Label("Không có khách đi");
            noData.setStyle("-fx-text-fill: #94a3b8; -fx-font-style: italic;");
            vboxCheckoutToday.getChildren().add(noData);
        }
    }

    private HBox createActivityRow(String initName, String room, String expectedTime, String bgCol, String textCol) {
        HBox row = new HBox(12);
        row.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        
        StackPane avatar = new StackPane();
        javafx.scene.shape.Circle c = new javafx.scene.shape.Circle(16, javafx.scene.paint.Color.web(bgCol));
        
        String shortName = "KH";
        String[] parts = initName.trim().split(" ");
        if (parts.length >= 2) {
            shortName = parts[0].substring(0,1).toUpperCase() + parts[parts.length-1].substring(0,1).toUpperCase();
        } else if (parts.length == 1 && parts[0].length() >= 2) {
            shortName = parts[0].substring(0,2).toUpperCase();
        } else if (parts.length == 1 && parts[0].length() == 1) {
            shortName = parts[0].toUpperCase();
        }
        
        Label lblAvatar = new Label(shortName);
        lblAvatar.setStyle("-fx-font-size: 11px; -fx-font-weight: bold; -fx-text-fill: " + textCol + ";");
        avatar.getChildren().addAll(c, lblAvatar);
        
        VBox info = new VBox(2);
        Label lblName = new Label(initName);
        lblName.setStyle("-fx-font-size: 12px; -fx-font-weight: bold; -fx-text-fill: #1e293b;");
        Label lblDesc = new Label("Phòng " + room);
        lblDesc.setStyle("-fx-font-size: 11px; -fx-text-fill: #94a3b8;");
        info.getChildren().addAll(lblName, lblDesc);
        HBox.setHgrow(info, Priority.ALWAYS);
        
        Label lblTime = new Label(expectedTime);
        lblTime.setStyle("-fx-font-size: 11px; -fx-text-fill: #3b82f6;");
        
        row.getChildren().addAll(avatar, info, lblTime);
        return row;
    }
    private void initPaymentLogic() {
        // Bắt đầu với Chuyển khoản -> QR
        if (paneDepositTransfer != null) setDepositMethodUI(true);
        if (paneDepositQR != null) setDepositTransferMode(true);
        if (paneCheckoutTransfer != null) setCheckoutMethodUI(true);
        if (paneCheckoutQR != null) setCheckoutTransferMode(true);
        // Tắt hẳn chế độ chuyển khoản thủ công để tránh xác nhận thiếu căn cứ.
        if (btnDepositModeManual != null) {
            btnDepositModeManual.setVisible(false);
            btnDepositModeManual.setManaged(false);
        }
        if (paneDepositManual != null) {
            paneDepositManual.setVisible(false);
            paneDepositManual.setManaged(false);
        }
        if (btnCheckoutModeManual != null) {
            btnCheckoutModeManual.setVisible(false);
            btnCheckoutModeManual.setManaged(false);
        }
        if (paneCheckoutManual != null) {
            paneCheckoutManual.setVisible(false);
            paneCheckoutManual.setManaged(false);
        }

        // Listeners for Deposit Cash
        if (txtDepositCashReceived != null) {
            txtDepositCashReceived.textProperty().addListener((obs, oldV, newV) -> {
                if (!newV.matches("\\d*")) {
                    txtDepositCashReceived.setText(newV.replaceAll("[^\\d]", ""));
                }
                updateDepositCashSuggestions();
                calculateDepositChange();
            });
        }
        if (txtDepositTransferNote != null) {
            txtDepositTransferNote.textProperty().addListener((obs, oldV, newV) -> {
                updateDepositConfirmButtonState();
            });
        }

        // Listeners for Checkout Cash
        if (txtCheckoutCashReceived != null) {
            txtCheckoutCashReceived.textProperty().addListener((obs, oldV, newV) -> {
                if (!newV.matches("\\d*")) {
                    txtCheckoutCashReceived.setText(newV.replaceAll("[^\\d]", ""));
                }
                updateCheckoutCashSuggestions();
                calculateCheckoutChange();
            });
        }
        if (txtCheckoutTransferNote != null) {
            txtCheckoutTransferNote.textProperty().addListener((obs, oldV, newV) -> {
                updateCheckoutFinalizeButtonState();
            });
        }
    }

    private void updateDepositConfirmButtonState() {
        if (btnConfirmPayment == null) return;

        if (paneDepositCash.isVisible()) {
            try {
                long received = Long.parseLong(txtDepositCashReceived.getText().isEmpty() ? "0" : txtDepositCashReceived.getText());
                boolean enabled = !(received < (long) pendingAmount || txtDepositCashReceived.getText().isEmpty());
                btnConfirmPayment.setDisable(!enabled);
                btnConfirmPayment.setText("✓ Xác nhận đã thanh toán");
                btnConfirmPayment.setStyle(enabled
                        ? "-fx-background-color: #10b981; -fx-background-radius: 6px; -fx-border-radius: 6px; -fx-padding: 10 30; -fx-text-fill: white; -fx-font-weight: bold; -fx-font-size: 14px; -fx-opacity: 1;"
                        : "-fx-background-color: #94a3b8; -fx-background-radius: 6px; -fx-border-radius: 6px; -fx-padding: 10 30; -fx-text-fill: white; -fx-font-weight: bold; -fx-font-size: 14px; -fx-opacity: 1;");
            } catch (Exception e) {
                btnConfirmPayment.setDisable(true);
            }
        } else if (paneDepositManual.isVisible()) {
            btnConfirmPayment.setDisable(txtDepositTransferNote.getText().trim().isEmpty());
        } else {
            // Chỉ bật khi đã polling nhận được trạng thái PAID.
            btnConfirmPayment.setDisable(!isDepositTransferPaid);
        }
    }

    private void updateCheckoutFinalizeButtonState() {
        if (paneCheckoutCash.isVisible()) {
            try {
                long received = Long.parseLong(txtCheckoutCashReceived.getText().isEmpty() ? "0" : txtCheckoutCashReceived.getText());
                btnFinalizeCheckout.setDisable(received < (long)currentPendingAmount || txtCheckoutCashReceived.getText().isEmpty());
            } catch (Exception e) { btnFinalizeCheckout.setDisable(true); }
        } else if (paneCheckoutManual.isVisible()) {
            btnFinalizeCheckout.setDisable(txtCheckoutTransferNote.getText().trim().isEmpty());
        } else {
            // QR Mode - polling controls it
        }
    }

    private void calculateDepositChange() {
        try {
            long received = Long.parseLong(txtDepositCashReceived.getText().isEmpty() ? "0" : txtDepositCashReceived.getText());
            long total = (long) pendingAmount;
            long change = received - total;
            java.text.DecimalFormat df = new java.text.DecimalFormat("#,###");
            if (change >= 0) {
                lblDepositChange.setText(df.format(change) + "đ");
                lblDepositChange.setStyle("-fx-font-size: 20px; -fx-font-weight: bold; -fx-text-fill: #10b981; -fx-padding: 10;");
            } else {
                lblDepositChange.setText("Chưa đủ");
                lblDepositChange.setStyle("-fx-font-size: 20px; -fx-font-weight: bold; -fx-text-fill: #ef4444; -fx-padding: 10;");
            }
            updateDepositConfirmButtonState();
        } catch (Exception e) {
            lblDepositChange.setText("Chưa đủ");
            lblDepositChange.setStyle("-fx-font-size: 20px; -fx-font-weight: bold; -fx-text-fill: #ef4444; -fx-padding: 10;");
        }
    }

    private void updateDepositCashSuggestions() {
        if (boxDepositCashSuggestions == null || txtDepositCashReceived == null) return;
        String raw = txtDepositCashReceived.getText() == null ? "" : txtDepositCashReceived.getText().trim();
        if (raw.isEmpty()) {
            boxDepositCashSuggestions.setVisible(false);
            boxDepositCashSuggestions.setManaged(false);
            return;
        }
        try {
            long base = Long.parseLong(raw);
            if (base <= 0 || raw.length() > 3) {
                boxDepositCashSuggestions.setVisible(false);
                boxDepositCashSuggestions.setManaged(false);
                return;
            }
            setDepositSuggestionButton(btnDepositSuggest1, base * 1_000L);
            setDepositSuggestionButton(btnDepositSuggest2, base * 10_000L);
            setDepositSuggestionButton(btnDepositSuggest3, base * 100_000L);
            boxDepositCashSuggestions.setVisible(true);
            boxDepositCashSuggestions.setManaged(true);
        } catch (NumberFormatException ex) {
            boxDepositCashSuggestions.setVisible(false);
            boxDepositCashSuggestions.setManaged(false);
        }
    }

    private void setDepositSuggestionButton(Button button, long amount) {
        if (button == null) return;
        java.text.DecimalFormat df = new java.text.DecimalFormat("#,###");
        button.setText(df.format(amount));
        button.setUserData(amount);
    }

    @FXML
    private void applyDepositCashSuggestion(ActionEvent event) {
        if (!(event.getSource() instanceof Button button) || txtDepositCashReceived == null) return;
        Object data = button.getUserData();
        if (data == null) return;
        txtDepositCashReceived.setText(String.valueOf(data));
        calculateDepositChange();
    }

    @FXML
    private void perfectDepositCash(ActionEvent event) {
        if (txtDepositCashReceived == null) return;
        txtDepositCashReceived.setText(String.valueOf((long) pendingAmount));
        calculateDepositChange();
    }

    private void calculateCheckoutChange() {
        try {
            long received = Long.parseLong(txtCheckoutCashReceived.getText().isEmpty() ? "0" : txtCheckoutCashReceived.getText());
            long total = (long) currentPendingAmount;
            long change = received - total;
            java.text.DecimalFormat df = new java.text.DecimalFormat("#,###");
            if (change >= 0) {
                lblCheckoutChange.setText(df.format(change) + "đ");
                lblCheckoutChange.setStyle("-fx-font-size: 20px; -fx-font-weight: bold; -fx-text-fill: #10b981; -fx-padding: 10;");
            } else {
                lblCheckoutChange.setText("Chưa đủ");
                lblCheckoutChange.setStyle("-fx-font-size: 20px; -fx-font-weight: bold; -fx-text-fill: #ef4444; -fx-padding: 10;");
            }
            updateCheckoutFinalizeButtonState();
        } catch (Exception e) {
            lblCheckoutChange.setText("Chưa đủ");
            lblCheckoutChange.setStyle("-fx-font-size: 20px; -fx-font-weight: bold; -fx-text-fill: #ef4444; -fx-padding: 10;");
        }
    }

    private void updateCheckoutCashSuggestions() {
        if (boxCheckoutCashSuggestions == null || txtCheckoutCashReceived == null) return;
        String raw = txtCheckoutCashReceived.getText() == null ? "" : txtCheckoutCashReceived.getText().trim();
        if (raw.isEmpty()) {
            boxCheckoutCashSuggestions.setVisible(false);
            boxCheckoutCashSuggestions.setManaged(false);
            return;
        }
        try {
            long base = Long.parseLong(raw);
            if (base <= 0 || raw.length() > 3) {
                boxCheckoutCashSuggestions.setVisible(false);
                boxCheckoutCashSuggestions.setManaged(false);
                return;
            }
            setCheckoutSuggestionButton(btnCheckoutSuggest1, base * 1_000L);
            setCheckoutSuggestionButton(btnCheckoutSuggest2, base * 10_000L);
            setCheckoutSuggestionButton(btnCheckoutSuggest3, base * 100_000L);
            boxCheckoutCashSuggestions.setVisible(true);
            boxCheckoutCashSuggestions.setManaged(true);
        } catch (NumberFormatException ex) {
            boxCheckoutCashSuggestions.setVisible(false);
            boxCheckoutCashSuggestions.setManaged(false);
        }
    }

    private void setCheckoutSuggestionButton(Button button, long amount) {
        if (button == null) return;
        java.text.DecimalFormat df = new java.text.DecimalFormat("#,###");
        button.setText(df.format(amount));
        button.setUserData(amount);
    }

    @FXML
    private void applyCheckoutCashSuggestion(ActionEvent event) {
        if (!(event.getSource() instanceof Button button) || txtCheckoutCashReceived == null) return;
        Object data = button.getUserData();
        if (data == null) return;
        txtCheckoutCashReceived.setText(String.valueOf(data));
        calculateCheckoutChange();
    }

    // --- PAYMENT METHOD SELECTION (DEPOSIT) ---
    @FXML private void selectDepositTransfer() {
        setDepositMethodUI(true);
    }
    @FXML private void selectDepositCash() {
        setDepositMethodUI(false);
    }
    private void setDepositMethodUI(boolean isTransfer) {
        paneDepositTransfer.setVisible(isTransfer);
        paneDepositCash.setVisible(!isTransfer);
        paneDepositTransfer.setManaged(isTransfer);
        paneDepositCash.setManaged(!isTransfer);
        
        btnPayTransferDeposit.setStyle(isTransfer ? "-fx-background-color: #5c7cfa; -fx-text-fill: white;" : "-fx-background-color: #f1f5f9; -fx-text-fill: #475569;");
        btnPayCashDeposit.setStyle(!isTransfer ? "-fx-background-color: #5c7cfa; -fx-text-fill: white;" : "-fx-background-color: #f1f5f9; -fx-text-fill: #475569;");
        
        if (isTransfer) {
            isDepositTransferPaid = false;
            if (btnConfirmPayment != null) {
                btnConfirmPayment.setDisable(true);
            }
        }
        updateDepositConfirmButtonState();
        if (!isTransfer) {
             updateDepositCashSuggestions();
             lblPaymentStatus.setText("💵 Thu tiền mặt từ khách hàng");
        } else {
             lblPaymentStatus.setText("⏳ Đang chờ khách hàng chuyển tiền...");
        }
    }

    @FXML private void selectDepositModeQR() {
        setDepositTransferMode(true);
    }
    @FXML private void selectDepositModeManual() {
        setDepositTransferMode(true);
    }
    private void setDepositTransferMode(boolean isQR) {
        if (!isQR) {
            isQR = true;
        }
        paneDepositQR.setVisible(isQR);
        paneDepositManual.setVisible(!isQR);
        paneDepositQR.setManaged(isQR);
        paneDepositManual.setManaged(!isQR);
        
        btnDepositModeQR.setStyle(isQR ? "-fx-background-color: #edf2ff; -fx-text-fill: #5c7cfa;" : "-fx-background-color: transparent; -fx-text-fill: #94a3b8;");
        btnDepositModeManual.setStyle(!isQR ? "-fx-background-color: #edf2ff; -fx-text-fill: #5c7cfa;" : "-fx-background-color: transparent; -fx-text-fill: #94a3b8;");
        updateDepositConfirmButtonState();
    }

    @FXML
    private void quickDepositCash(javafx.event.ActionEvent event) {
        Button btn = (Button) event.getSource();
        String val = btn.getUserData().toString();
        txtDepositCashReceived.setText(val);
        calculateDepositChange();
    }

    // --- PAYMENT METHOD SELECTION (CHECKOUT) ---
    @FXML private void selectCheckoutTransfer() {
        setCheckoutMethodUI(true);
    }
    @FXML private void selectCheckoutCash() {
        setCheckoutMethodUI(false);
    }
    private void setCheckoutMethodUI(boolean isTransfer) {
        if (!isTransfer) {
            // Người dùng đã chọn tiền mặt: dừng hẳn dò trạng thái QR để tránh log PENDING kéo dài.
            stopCheckoutPolling();
        }
        paneCheckoutTransfer.setVisible(isTransfer);
        paneCheckoutCash.setVisible(!isTransfer);
        paneCheckoutTransfer.setManaged(isTransfer);
        paneCheckoutCash.setManaged(!isTransfer);
        
        btnPayTransferCheckout.setStyle(isTransfer ? "-fx-background-color: #5c7cfa; -fx-text-fill: white;" : "-fx-background-color: #f1f5f9; -fx-text-fill: #475569;");
        btnPayCashCheckout.setStyle(!isTransfer ? "-fx-background-color: #5c7cfa; -fx-text-fill: white;" : "-fx-background-color: #f1f5f9; -fx-text-fill: #475569;");

        if (isTransfer && btnFinalizeCheckout != null && currentPendingAmount > 0) {
            btnFinalizeCheckout.setDisable(!isCheckoutTransferPaid);
        }
        updateCheckoutFinalizeButtonState();
        if (!isTransfer) {
            updateCheckoutCashSuggestions();
            lblInvPaymentStatus.setText("💵 Thu tiền mặt trả phòng");
        } else {
            lblInvPaymentStatus.setText("⏳ Đang chờ thanh toán trực tuyến...");
        }
    }

    private void stopCheckoutPolling() {
        if (checkoutPollingTimeline != null) {
            checkoutPollingTimeline.stop();
            checkoutPollingTimeline = null;
        }
        isCheckingCheckoutPayment = false;
    }

    @FXML private void selectCheckoutModeQR() {
        setCheckoutTransferMode(true);
    }
    @FXML private void selectCheckoutModeManual() {
        setCheckoutTransferMode(true);
    }
    private void setCheckoutTransferMode(boolean isQR) {
        if (!isQR) {
            isQR = true;
        }
        paneCheckoutQR.setVisible(isQR);
        paneCheckoutManual.setVisible(!isQR);
        paneCheckoutQR.setManaged(isQR);
        paneCheckoutManual.setManaged(!isQR);
        
        btnCheckoutModeQR.setStyle(isQR ? "-fx-background-color: #edf2ff; -fx-text-fill: #5c7cfa;" : "-fx-background-color: transparent; -fx-text-fill: #94a3b8;");
        btnCheckoutModeManual.setStyle(!isQR ? "-fx-background-color: #edf2ff; -fx-text-fill: #5c7cfa;" : "-fx-background-color: transparent; -fx-text-fill: #94a3b8;");
        updateCheckoutFinalizeButtonState();
    }

    @FXML private void perfectCheckoutCash() {
        if (currentPendingAmount > 0) {
            txtCheckoutCashReceived.setText(String.valueOf((long)currentPendingAmount));
            updateCheckoutCashSuggestions();
            calculateCheckoutChange();
        }
    }

    private void setupClock() {
        if (lblHeaderDate == null) return;
        javafx.animation.Timeline clock = new javafx.animation.Timeline(new javafx.animation.KeyFrame(javafx.util.Duration.ZERO, e -> {
            lblHeaderDate.setText("Hôm nay: " + java.time.LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss")));
        }), new javafx.animation.KeyFrame(javafx.util.Duration.seconds(1)));
        clock.setCycleCount(javafx.animation.Animation.INDEFINITE);
        clock.play();
    }
}

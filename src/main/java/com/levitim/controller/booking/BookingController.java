package com.levitim.controller.booking;

import com.levitim.config.TransferDisplayConfig;
import com.levitim.dto.booking.BookingStayEstimate;
import com.levitim.dto.booking.BookingStayEstimateLine;
import com.levitim.dto.booking.DamageSurchargeOrderLine;
import com.levitim.dto.booking.PendingDepositRowDto;
import com.levitim.dto.booking.ReservationGuestRoleAssignment;
import com.levitim.dto.booking.RoomTypeSummaryDto;
import com.levitim.dto.booking.ServiceOrderLine;
import com.levitim.dto.booking.ServiceUsageSummary;
import com.levitim.dto.invoice.CheckoutInvoiceChargeLine;
import com.levitim.dto.invoice.CheckoutInvoiceDraft;
import com.levitim.dto.invoice.CheckoutInvoiceRoomBreakdown;
import com.levitim.dto.invoice.CheckoutInvoiceRoomLine;
import com.levitim.dto.invoice.CheckoutPaymentRequest;
import com.levitim.entities.ExtraService;
import com.levitim.entities.Guest;
import com.levitim.entities.RoomAsset;
import com.levitim.entities.Staff;
import com.levitim.entities.UserAccount;
import com.levitim.services.ServiceException;
import com.levitim.services.impl.AdministrationService;
import com.levitim.services.impl.BookingService;
import com.levitim.services.impl.GuestService;
import com.levitim.services.interfaces.IBookingService;
import com.levitim.services.interfaces.IGuestService;
import com.levitim.controller.shell.MainShellController;
import com.levitim.utils.ModalUtils;
import com.levitim.utils.BookingGuestPickerContext;
import com.levitim.utils.BookingIds;
import com.levitim.utils.QrCodeUtil;
import com.levitim.utils.SessionManager;
import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.geometry.Bounds;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.DateCell;
import javafx.scene.control.Label;
import javafx.scene.control.MenuItem;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Dialog;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Spinner;
import javafx.scene.control.SpinnerValueFactory;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.image.ImageView;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.Parent;
import javafx.scene.layout.AnchorPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Line;
import javafx.stage.Window;
import javafx.util.Duration;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Objects;
import java.util.Optional;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;
import java.util.stream.Collectors;

/**
 * Booking / Gantt: layout constants and day-width logic aligned with {@code main_mau} legacy controller.
 */
public class BookingController {

    /** Trạng thái hiển thị trên lưới Walk-in (kết hợp Room + phiếu). */
    private enum WalkinCardMode {
        EMPTY,
        IN_STAY,
        INSPECTION,
        WALKIN_PAYMENT,
        DIRTY,
        CLEANING,
        MAINTENANCE,
        NO_SHOW
    }

    private record WalkinBoxContext(
            String roomId,
            String roomStatus,
            WalkinCardMode mode,
            PendingDepositRowDto walkInRow) {
    }

    private PendingDepositRowDto pendingBookingDetailRow;
    private PendingDepositRowDto pendingCheckinRow;
    private PendingDepositRowDto serviceOrderTargetRow;
    private CheckoutInvoiceDraft currentCheckoutDraft;
    private boolean checkoutBankTransfer;
    private boolean checkoutCashListenerAttached;
    private final List<ServiceOrderUiBinding> serviceOrderBindings = new ArrayList<>();

    private record ServiceOrderUiBinding(ExtraService service, Spinner<Integer> qtySpinner, Label lineTotalLabel) {
    }

    @FXML
    private StackPane rootPane;
    @FXML
    private StackPane bookingWorkspace;
    @FXML
    private ScrollPane pageBookingCreate;
    @FXML
    private ScrollPane pageReservationList;
    @FXML
    private ScrollPane pageTodayCheckin;
    @FXML
    private ScrollPane pageTodayCheckout;
    @FXML
    private ScrollPane pageWalkinRooms;
    @FXML
    private ScrollPane pageStayService;
    @FXML
    private ScrollPane pageStayChangeRoom;
    @FXML
    private ScrollPane pageStayExtension;
    @FXML
    private StackPane inlineBookingHost;
    @FXML
    private VBox boxReservationList;
    @FXML
    private FlowPane fpTodayCheckinRooms;
    @FXML
    private FlowPane fpTodayCheckoutRooms;
    @FXML
    private TextField txtCheckinTodaySearch;
    @FXML
    private ComboBox<String> cbCheckinTodayRoomType;
    @FXML
    private TextField txtCheckoutTodaySearch;
    @FXML
    private ComboBox<String> cbCheckoutTodayRoomType;
    @FXML
    private TextField txtWalkinRoomSearch;
    @FXML
    private ComboBox<String> cbWalkinRoomType;
    @FXML
    private TextField txtStaySearch;
    @FXML
    private ComboBox<String> cbStayRoomType;
    @FXML
    private ComboBox<String> cbStayBookingType;
    @FXML
    private FlowPane fpStayServiceRooms;
    @FXML
    private TextField txtStayChangeSearch;
    @FXML
    private ComboBox<String> cbStayChangeRoomType;
    @FXML
    private ComboBox<String> cbStayChangeBookingType;
    @FXML
    private VBox boxStayChangeRows;
    @FXML
    private TextField txtStayExtensionSearch;
    @FXML
    private ComboBox<String> cbStayExtensionRoomType;
    @FXML
    private VBox boxStayExtensionRows;
    @FXML
    private Label lblSummary;
    @FXML
    private VBox roomColumnBox;
    @FXML
    private HBox dateHeaderBox;
    @FXML
    private AnchorPane timelineArea;
    @FXML
    private TabPane tabBookingCustomers;
    @FXML
    private FlowPane fpWalkinBoxes;
    @FXML
    private VBox timelineContainer;
    @FXML
    private VBox ganttInlineLegendBox;
    @FXML
    private VBox ganttSidebarLegendBox;
    @FXML
    private ScrollPane ganttScrollPane;
    @FXML
    private HBox ganttContentRow;
    @FXML
    private StackPane overlayRoomTypeDetails;
    @FXML
    private Label lblDetailTypeName;
    @FXML
    private Label lblDetailCapacity;
    @FXML
    private Label lblPriceHourly;
    @FXML
    private Label lblPriceNightly;
    @FXML
    private Label lblPriceDaily;
    @FXML
    private FlowPane fpGanttActions;
    @FXML
    private Label lblWalkinSelection;
    @FXML
    private FlowPane fpWalkinActions;
    @FXML
    private TextField txtSearchBookingCode;
    @FXML
    private TextField txtFilterRoomNumber;
    @FXML
    private ComboBox<String> cbFilterGanttRoomType;
    @FXML
    private ComboBox<String> cbFilterGanttStatus;
    @FXML
    private TextField txtSearchRoomNumber;
    @FXML
    private ComboBox<String> cbRoomType;
    @FXML
    private ComboBox<String> cbStatus;
    @FXML
    private DatePicker datePickerSearch;
    @FXML
    private DatePicker datePickerEndSearch;
    @FXML
    private StackPane overlayNewBooking;
    @FXML
    private ScrollPane scrollNewBookingModal;
    @FXML
    private Label lblNewBookingTitle;
    @FXML
    private Label lblNewBookingSubtitle;
    @FXML
    private Button btnCloseNewBooking;
    @FXML
    private TabPane tabCustomerType;
    @FXML
    private Tab tabModalPreBooked;
    @FXML
    private Tab tabModalWalkin;
    @FXML
    private Label lblBookingHelp;
    @FXML
    private Label lblWalkinHelp;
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
    private DatePicker dpPrebookCheckinDate;
    @FXML
    private DatePicker dpPrebookCheckoutDate;
    @FXML
    private ComboBox<String> cbxLoaiThue;
    @FXML
    private ComboBox<String> cbxLoaiPhongFilter;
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
    private FlowPane fpAvailableRooms;
    @FXML
    private VBox boxSelectedRooms;
    @FXML
    private FlowPane fpSelectedRooms;
    @FXML
    private Label lblSelectedRoomsHint;
    @FXML
    private Label lblSelectedCount;
    @FXML
    private Button btnQuickSelectRooms;
    @FXML
    private TextField txtAdults;
    @FXML
    private TextField txtChildren;
    @FXML
    private TextField txtNote;
    @FXML
    private TextField txtSearchPhone;
    @FXML
    private VBox paneModalGuestSection;
    @FXML
    private VBox vboxModalGuestRows;
    @FXML
    private Label lblSearchStatus;
    @FXML
    private VBox vboxPriceDetails;
    @FXML
    private Label lblSummaryRoom;
    @FXML
    private Label lblSummaryRoomPrice;
    @FXML
    private Label lblSummaryTotal;
    @FXML
    private HBox summaryDepositRow;
    @FXML
    private Label lblSummaryDeposit;
    @FXML
    private StackPane overlayCheckout;
    @FXML
    private StackPane overlayReceiptModal;
    @FXML
    private StackPane overlayCheckoutInvoice;
    @FXML
    private StackPane overlayServiceOrder;
    @FXML
    private StackPane overlayRoomChange;
    @FXML
    private Label lblRoomChangeSubtitle;
    @FXML
    private Label lblRoomChangeContext;
    @FXML
    private ComboBox<String> cbRoomChangeRoomType;
    @FXML
    private ComboBox<String> cbRoomChangeNewRoom;
    @FXML
    private FlowPane fpRoomChangeRooms;
    @FXML
    private Label lblRoomChangeSelectedHint;
    @FXML
    private Label lblRoomChangeOldPrice;
    @FXML
    private Label lblRoomChangeNewPrice;
    @FXML
    private Label lblRoomChangeDelta;
    @FXML
    private GridPane boxRoomChangeDepositPreview;
    @FXML
    private Label lblRoomChangeOldDeposit;
    @FXML
    private Label lblRoomChangeNewDeposit;
    @FXML
    private Label lblRoomChangeDepositDelta;
    @FXML
    private Label lblRoomChangePayableHint;
    @FXML
    private Label lblRoomChangeValidation;
    @FXML
    private TextArea txtRoomChangeRemarks;
    @FXML
    private StackPane overlayStayExtension;
    @FXML
    private Label lblStayExtContext;
    @FXML
    private Label lblStayExtOldCheckout;
    @FXML
    private TextField txtStayExtHours;
    @FXML
    private TextField txtStayExtNewCheckout;
    @FXML
    private Label lblStayExtPreview;
    @FXML
    private TextArea txtStayExtRemarks;
    @FXML
    private Label lblSvcTitle;
    @FXML
    private Label lblSvcBookingRef;
    @FXML
    private Label lblSvcTotal;
    @FXML
    private VBox vboxServiceItems;
    @FXML
    private Button btnAddServiceFromBookingDetail;
    @FXML
    private ImageView qrImageView;
    @FXML
    private ImageView checkoutQrImageView;
    @FXML
    private Label lblCheckoutInvoiceSubtitle;
    @FXML
    private Label lblCheckoutInvoiceId;
    @FXML
    private Label lblCheckoutReservationId;
    @FXML
    private Label lblCheckoutStaff;
    @FXML
    private Label lblCheckoutIssueTime;
    @FXML
    private Label lblCheckoutGuest;
    @FXML
    private Label lblCheckoutGuestPhone;
    @FXML
    private Label lblCheckoutExpectedIn;
    @FXML
    private Label lblCheckoutExpectedOut;
    @FXML
    private VBox vboxCheckoutRoomRows;
    @FXML
    private VBox vboxCheckoutBreakdowns;
    @FXML
    private Label lblCheckoutTotalRoom;
    @FXML
    private Label lblCheckoutTotalService;
    @FXML
    private Label lblCheckoutTotalSurcharge;
    @FXML
    private Label lblCheckoutTotalDiscount;
    @FXML
    private Label lblCheckoutTotalDeposit;
    @FXML
    private Label lblCheckoutTotalRefund;
    @FXML
    private Label lblCheckoutGross;
    @FXML
    private Label lblCheckoutNetPayable;
    @FXML
    private Button btnCheckoutPayTransfer;
    @FXML
    private Button btnCheckoutPayCash;
    @FXML
    private VBox paneCheckoutTransfer;
    @FXML
    private VBox paneCheckoutCash;
    @FXML
    private TextField txtCheckoutCashReceived;
    @FXML
    private Label lblCheckoutCashChange;
    @FXML
    private Label lblCheckoutPaymentStatus;
    @FXML
    private Label lblCheckoutSignGuestName;
    @FXML
    private Label lblCheckoutSignGuestTime;
    @FXML
    private Label lblCheckoutSignStaffName;
    @FXML
    private Label lblCheckoutSignStaffTime;
    @FXML
    private Label lblCheckoutConfirmStatus;
    @FXML
    private Button btnCheckoutConfirmPayment;
    @FXML
    private Label lblCheckoutBank;
    @FXML
    private Label lblCheckoutAccount;
    @FXML
    private Label lblCheckoutAccountHolder;
    @FXML
    private TextField txtCheckoutTransferNote;
    @FXML
    private Label lblReceiptBannerCode;
    @FXML
    private Label lblReceiptBannerSub;
    @FXML
    private Label lblReceiptPhieuThu;
    @FXML
    private Label lblReceiptMaDP;
    @FXML
    private Label lblReceiptNhanVien;
    @FXML
    private Label lblReceiptNgayTT;
    @FXML
    private Label lblReceiptTenKH;
    @FXML
    private Label lblReceiptCCCD;
    @FXML
    private Label lblReceiptSDT;
    @FXML
    private Label lblReceiptEmail;
    @FXML
    private Label lblReceiptQuocTich;
    @FXML
    private Label lblReceiptStaffId;
    @FXML
    private Label lblReceiptDiaChi;
    @FXML
    private Label lblReceiptGuestId;
    @FXML
    private VBox vboxReceiptRoomRows;
    @FXML
    private Label lblReceiptNgayNhan;
    @FXML
    private Label lblReceiptNgayTra;
    @FXML
    private Label lblReceiptDem;
    @FXML
    private Label lblReceiptKhach;
    @FXML
    private Label lblReceiptTienPhongDesc;
    @FXML
    private Label lblReceiptTienPhong;
    @FXML
    private HBox boxReceiptTotalRow;
    @FXML
    private Label lblReceiptTong;
    @FXML
    private Label lblReceiptCocDesc;
    @FXML
    private Label lblReceiptCoc;
    @FXML
    private Label lblReceiptConLai;
    @FXML
    private Label lblReceiptNganHang;
    @FXML
    private Label lblReceiptSoTaiKhoan;
    @FXML
    private Label lblReceiptChuTaiKhoan;
    @FXML
    private VBox paneDepositTransfer;
    @FXML
    private VBox paneDepositCash;
    @FXML
    private HBox paneDepositQR;
    @FXML
    private VBox paneDepositManual;
    @FXML
    private TextField txtDepositTransferNote;
    @FXML
    private TextField txtDepositCashReceived;
    @FXML
    private Label lblDepositChange;
    @FXML
    private Label lblWaitStatus;
    @FXML
    private Label lblPaymentStatus;
    @FXML
    private Button btnConfirmPayment;
    @FXML
    private Label lblReceiptSignKH;
    @FXML
    private Label lblReceiptSignKHNameHint;
    @FXML
    private Label lblReceiptSignKHTime;
    @FXML
    private Label lblReceiptSignNV;
    @FXML
    private Label lblReceiptSignNVNameHint;
    @FXML
    private Label lblReceiptSignNVTime;
    @FXML
    private StackPane overlayBookingDetail;
    @FXML
    private Label lblBookingDetailOverlayTitle;
    @FXML
    private VBox boxBookingDetailRows;
    @FXML
    private StackPane overlayCheckinForm;
    @FXML
    private Label lblCheckinReservationId;
    @FXML
    private Label lblCheckinReservationDetailId;
    @FXML
    private TextField txtCheckinIdentity;
    @FXML
    private TextField txtCheckinGuestPhone;
    @FXML
    private VBox vboxCheckinGuestRows;
    @FXML
    private Label lblCheckinGuestStatus;
    @FXML
    private Label lblCheckinValidation;
    @FXML
    private Label lblDetailReservationDetailId;
    @FXML
    private Label lblDetailReservationId;
    @FXML
    private Label lblDetailRoom;
    @FXML
    private Label lblDetailBookingType;
    @FXML
    private Label lblDetailStatus;
    @FXML
    private Label lblDetailExpectedCheckIn;
    @FXML
    private Label lblDetailExpectedCheckOut;
    @FXML
    private Label lblDetailPrice;
    @FXML
    private Label lblDetailDeposit;

    private final IBookingService bookingService = new BookingService();
    private final IGuestService guestService = new GuestService();
    private final AdministrationService adminService = new AdministrationService();
    /** Khách đại diện (LEADER) sau khi lưu — dùng cho phiếu thu cọc / hiển thị. */
    private Guest modalSelectedGuest;
    private final List<ModalGuestRow> modalGuestRows = new ArrayList<>();
    private final List<Guest> checkinGuestRows = new ArrayList<>();
    private boolean suppressLeaderCascade;
    /** Khi true, lần mở modal kế tiếp chỉ hiện tab vãng lai (gọi từ lưới walk-in). */
    private boolean openNextBookingModalAsWalkInOnly;
    /** Full list from DB; UI list {@link #rows} is filtered by reservation id when set. */
    private final List<PendingDepositRowDto> loadedRowsCache = new ArrayList<>();
    private final ObservableList<PendingDepositRowDto> rows = FXCollections.observableArrayList();
    private final Map<String, String> roomTypeIdByRoomIdCache = new HashMap<>();
    private final Map<String, String> roomStatusByIdCache = new HashMap<>();
    private final Map<String, String> roomDisplayNameCache = new HashMap<>();
    private final List<RoomTypeSummaryDto> roomTypeSummaryUiCache = new ArrayList<>();
    private final PauseTransition rebuildDebounce = new PauseTransition(Duration.millis(90));
    private final NumberFormat vndFormat = NumberFormat.getNumberInstance(Locale.forLanguageTag("vi-VN"));
    private static final DateTimeFormatter DTF_DATETIME_UI = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final DateTimeFormatter DTF_DATE_UI = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter DTF_TIME_UI = DateTimeFormatter.ofPattern("HH:mm");
    /** Phòng đã chọn trong modal đặt phòng (mã phòng). */
    private final List<String> modalSelectedRoomIds = new ArrayList<>();
    private final List<RoomTypeSummaryDto> roomTypeSummariesCache = new ArrayList<>();
    private String draftReservationId;
    private boolean prebookDateSyncing;
    private boolean ganttDateSyncing;
    private boolean rentalTypeSyncing;

    private PendingDepositRowDto pendingRoomChangeRow;
    private String pendingRoomChangeTargetRoomId;
    private BigDecimal pendingRoomChangeTargetPrice = BigDecimal.ZERO;
    private BigDecimal pendingRoomChangeAmountToPay = BigDecimal.ZERO;
    private String pendingRoomChangeReceiptId;
    private final List<RoomChangeCandidate> roomChangeCandidates = new ArrayList<>();
    private PendingDepositRowDto pendingStayExtensionRow;
    private PendingDepositRowDto pendingStayGuestRow;
    private boolean stayExtensionSyncing;
    private boolean suppressBookingOverlayOnGuestReturn;
    private String currentBookingSection = "create";
    private boolean modalWalkinMode;

    private record PendingDepositSplit(String receiptId, String reservationDetailId, BigDecimal amount) {
    }

    private record RoomChangeCandidate(String roomId,
                                       String roomTypeId,
                                       String roomTypeName,
                                       String roomDisplay,
                                       BigDecimal nightlyPrice,
                                       BigDecimal depositAmount) {
    }

    private record CancellationRefundPreview(BigDecimal deposit,
                                             BigDecimal refundPercent,
                                             BigDecimal refundAmount,
                                             BigDecimal retentionAmount,
                                             long hoursBeforeCheckIn,
                                             String policyLabel) {
    }

    private final List<PendingDepositSplit> pendingDepositSplits = new ArrayList<>();
    private BigDecimal pendingDepositTotal = BigDecimal.ZERO;
    private String pendingDepositReservationId;
    private boolean depositPaymentBankTransfer = true;
    private boolean depositModeQr = true;
    private boolean depositBankTransferConfirmed;
    private boolean depositPaymentProcessing;

    /** Loại phòng trong bộ lọc Gantt (tab Đặt trước). */
    private final List<RoomTypeSummaryDto> ganttRoomTypeSummaries = new ArrayList<>();
    private static final List<String> RD_DETAIL_STATUSES = List.of(
            "Pending", "CheckedIn", "CheckingOut", "CheckedOut", "Cancelled", "NoShow");

    /** Timeline window: day columns shown in the Gantt (viewport-fit). */
    private static final int GANTT_DAYS_WITH_SIDEBAR = 7;
    private static final int MIN_GANTT_VISIBLE_ROWS = 12;
    private static final double ROW_HEIGHT = 60;
    private static final double ROOM_COL_WIDTH = 200;
    /** Viewport width from {@link ScrollPane#getViewportBounds()} already excludes the v-scrollbar; tiny inset only. */
    private static final double VIEWPORT_EDGE_INSET = 2;
    private static final int MIN_DAY_WIDTH = 60;

    private LocalDate ganttStartDate = LocalDate.now();
    private double dayColumnWidth = 95;
    private int ganttDaysVisible = GANTT_DAYS_WITH_SIDEBAR;
    private boolean shellSidebarCollapsed;
    /** Y-axis order from {@code Room} table; fallback to rooms seen in loaded rows. */
    private List<String> ganttRoomIds = new ArrayList<>();
    private HBox selectedGanttBlock;
    private VBox selectedWalkinBox;

    private static final String PROP_GANTT_ROW = "ganttRowIndex";

    private static final DateTimeFormatter WALKIN_DTF = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private static final List<String> WALKIN_STATE_STYLE_CLASSES = List.of(
            "walkin-state--pending",
            "walkin-state--inhouse",
            "walkin-state--checkingout",
            "walkin-state--checkedout",
            "walkin-state--noshow",
            "walkin-state--vacant",
            "walkin-state--dirty",
            "walkin-state--cleaning",
            "walkin-state--maintenance"
    );

    private static final double GANTT_BLOCK_TOP_DEFAULT = 8.0;
    /** Đẩy block xuống để chừa chỗ cho thanh nút trong cùng hàng (ROW_HEIGHT cố định). */
    private static final double GANTT_BLOCK_TOP_WHEN_BAR = 26.0;
    private static final double GANTT_BLOCK_H_DEFAULT = ROW_HEIGHT - 16;
    /** Block thấp hơn khi đang chọn để thanh nút + block không vượt quá chiều cao hàng. */
    private static final double GANTT_BLOCK_H_SELECTED = ROW_HEIGHT - 28;

    /** Menu Gantt (đặt trước) đang mở. */
    private ContextMenu ganttActionsPopup;

    /** Menu Walk-in đang mở — tránh chồng nhiều popup khi bấm liên tục. */
    private ContextMenu walkinActionsPopup;
    private boolean postShowRefreshBound;
    private boolean initialVisualSyncDone;
    private boolean rebuildingVisuals;
    private boolean rebuildQueued;
    private double lastTimelineContainerWidth = -1;
    private double lastRootPaneWidth = -1;
    private double lastGanttViewportWidth = -1;
    private long suppressAutoRebuildUntilMs;

    private void scheduleRebuildBookingLikeVisuals() {
        if (System.currentTimeMillis() < suppressAutoRebuildUntilMs) {
            return;
        }
        if (rebuildingVisuals) {
            rebuildQueued = true;
            return;
        }
        rebuildDebounce.stop();
        rebuildDebounce.setOnFinished(e -> rebuildBookingLikeVisuals());
        rebuildDebounce.playFromStart();
    }

    private void bindPostShowRefresh() {
        if (rootPane == null || postShowRefreshBound) {
            return;
        }
        postShowRefreshBound = true;
        rootPane.sceneProperty().addListener((obsScene, oldScene, newScene) -> {
            if (newScene == null) {
                return;
            }
            Runnable fire = () -> Platform.runLater(() -> {
                refreshFilteredRowsAndVisuals();
                PauseTransition late = new PauseTransition(Duration.millis(140));
                late.setOnFinished(e -> refreshFilteredRowsAndVisuals());
                late.play();
                triggerInitialVisualSyncBurst();
            });
            Window win = newScene.getWindow();
            if (win != null) {
                fire.run();
            } else {
                newScene.windowProperty().addListener((obsWin, oldWin, newWin) -> {
                    if (newWin != null) {
                        fire.run();
                    }
                });
            }
        });
    }

    /**
     * Shell vừa đổi layout (ẩn/hiện sidebar): đổi số ngày + rebuild ngay để Gantt ổn định một lần.
     */
    public void requestImmediateLayoutSyncFromShell(boolean sidebarCollapsed) {
        shellSidebarCollapsed = sidebarCollapsed;
        ganttDaysVisible = GANTT_DAYS_WITH_SIDEBAR;
        applyGanttLegendMode();
        suppressAutoRebuildUntilMs = System.currentTimeMillis() + 350;
        if (timelineContainer != null) {
            lastTimelineContainerWidth = timelineContainer.getWidth();
        }
        if (rootPane != null) {
            lastRootPaneWidth = rootPane.getWidth();
        }
        if (ganttScrollPane != null) {
            Bounds vb = ganttScrollPane.getViewportBounds();
            lastGanttViewportWidth = vb != null ? vb.getWidth() : -1;
        }
        rebuildDebounce.stop();
        Platform.runLater(this::rebuildBookingLikeVisuals);
        Platform.runLater(() -> Platform.runLater(this::rebuildBookingLikeVisuals));
    }

    private void applyGanttLegendMode() {
        boolean showSidebarLegend = shellSidebarCollapsed;
        if (ganttInlineLegendBox != null) {
            ganttInlineLegendBox.setVisible(!showSidebarLegend);
            ganttInlineLegendBox.setManaged(!showSidebarLegend);
        }
        if (ganttSidebarLegendBox != null) {
            ganttSidebarLegendBox.setVisible(showSidebarLegend);
            ganttSidebarLegendBox.setManaged(showSidebarLegend);
        }
    }

    private void triggerInitialVisualSyncBurst() {
        if (initialVisualSyncDone) {
            return;
        }
        initialVisualSyncDone = true;
        int[] delays = {80, 220, 420, 700};
        for (int ms : delays) {
            PauseTransition p = new PauseTransition(Duration.millis(ms));
            p.setOnFinished(e -> refreshFilteredRowsAndVisuals());
            p.play();
        }
    }

    @FXML
    public void initialize() {
        applyGanttLegendMode();
        vndFormat.setMaximumFractionDigits(0);
        vndFormat.setMinimumFractionDigits(0);
        if (tabBookingCustomers != null) {
            tabBookingCustomers.getSelectionModel().selectedIndexProperty().addListener((obs, prev, cur) -> {
                if (cur == null) {
                    return;
                }
                int idx = cur.intValue();
                if (idx == 1) {
                    clearGanttSelection();
                    dismissGanttPopup();
                    dismissWalkinPopup();
                    Platform.runLater(this::refreshFilteredRowsAndVisuals);
                } else {
                    dismissWalkinPopup();
                    dismissGanttPopup();
                    Platform.runLater(this::refreshFilteredRowsAndVisuals);
                }
            });
        }
        if (timelineContainer != null) {
            timelineContainer.widthProperty().addListener((obs, prev, cur) -> {
                double w = cur.doubleValue();
                if (w > 1 && Math.abs(w - lastTimelineContainerWidth) > 2.0) {
                    lastTimelineContainerWidth = w;
                    scheduleRebuildBookingLikeVisuals();
                }
            });
        }
        if (rootPane != null) {
            rootPane.widthProperty().addListener((obs, prev, cur) -> {
                double w = cur.doubleValue();
                if (w > 1 && Math.abs(w - lastRootPaneWidth) > 2.0) {
                    lastRootPaneWidth = w;
                    scheduleRebuildBookingLikeVisuals();
                }
            });
        }
        bindPostShowRefresh();
        if (ganttScrollPane != null) {
            ganttScrollPane.viewportBoundsProperty().addListener((obs, a, b) -> {
                double w = b.getWidth();
                if (w > 1 && Math.abs(w - lastGanttViewportWidth) > 2.0) {
                    lastGanttViewportWidth = w;
                    scheduleRebuildBookingLikeVisuals();
                }
            });
        }
        // Walk-in: menu theo click; FlowPane dự phòng ẩn. Gantt: thanh nút dưới lịch (chuột trái) theo main.md E + G.
        if (fpWalkinActions != null) {
            fpWalkinActions.setVisible(false);
            fpWalkinActions.setManaged(false);
        }
        if (overlayNewBooking != null) {
            overlayNewBooking.setVisible(false);
        }
        if (overlayCheckout != null) {
            overlayCheckout.setVisible(false);
        }
        if (overlayReceiptModal != null) {
            overlayReceiptModal.setVisible(false);
        }
        if (overlayCheckoutInvoice != null) {
            overlayCheckoutInvoice.setVisible(false);
        }
        if (overlayServiceOrder != null) {
            overlayServiceOrder.setVisible(false);
        }
        if (overlayCheckinForm != null) {
            overlayCheckinForm.setVisible(false);
            overlayCheckinForm.setManaged(false);
        }
        if (datePickerSearch != null) {
            datePickerSearch.setValue(ganttStartDate);
            datePickerSearch.valueProperty().addListener((obs, a, b) -> {
                if (ganttDateSyncing || b == null) {
                    return;
                }
                ganttDateSyncing = true;
                try {
                    ganttStartDate = b;
                    if (datePickerEndSearch != null) {
                        LocalDate end = datePickerEndSearch.getValue();
                        if (end == null || !end.isAfter(b)) {
                            datePickerEndSearch.setValue(b.plusDays(1));
                        }
                    }
                } finally {
                    ganttDateSyncing = false;
                }
                scheduleRebuildBookingLikeVisuals();
            });
        }
        if (datePickerEndSearch != null) {
            datePickerEndSearch.setValue(ganttStartDate.plusDays(1));
            datePickerEndSearch.valueProperty().addListener((obs, a, b) -> {
                if (ganttDateSyncing || b == null) {
                    return;
                }
                ganttDateSyncing = true;
                try {
                    LocalDate start = datePickerSearch != null && datePickerSearch.getValue() != null
                            ? datePickerSearch.getValue()
                            : ganttStartDate;
                    if (!b.isAfter(start)) {
                        datePickerEndSearch.setValue(start.plusDays(1));
                    }
                } finally {
                    ganttDateSyncing = false;
                }
                scheduleRebuildBookingLikeVisuals();
            });
        }
        if (cbxLoaiThue != null) {
            cbxLoaiThue.getSelectionModel().selectedIndexProperty().addListener((o, a, b) -> {
                handleRentalTypeSelectionChanged(a, b);
                refreshModalPriceSummary();
            });
        }
        setupPrebookDatePickers();
        if (txtCheckinTime != null) {
            txtCheckinTime.textProperty().addListener((o, a, b) -> {
                syncPrebookDatePickersFromText();
                refreshModalPriceSummary();
            });
        }
        if (txtCheckoutTime != null) {
            txtCheckoutTime.textProperty().addListener((o, a, b) -> {
                syncPrebookDatePickersFromText();
                refreshModalPriceSummary();
            });
        }
        if (tabCustomerType != null) {
            tabCustomerType.getSelectionModel().selectedIndexProperty().addListener((o, a, b) -> updateModalTabDependentUi());
        }
        if (dpWalkinDate != null) {
            dpWalkinDate.valueProperty().addListener((o, a, b) -> recalcWalkinCheckoutPreview());
        }
        if (txtWalkinCheckinHour != null) {
            txtWalkinCheckinHour.textProperty().addListener((o, a, b) -> {
                recalcWalkinCheckoutPreview();
                refreshModalPriceSummary();
            });
        }
        if (txtWalkinDurationHours != null) {
            txtWalkinDurationHours.textProperty().addListener((o, a, b) -> {
                recalcWalkinCheckoutPreview();
                refreshModalPriceSummary();
            });
        }
        if (txtStayExtHours != null) {
            txtStayExtHours.textProperty().addListener((o, a, b) -> handleStayExtensionHoursChanged());
        }
        if (txtStayExtNewCheckout != null) {
            txtStayExtNewCheckout.textProperty().addListener((o, a, b) -> handleStayExtensionCheckoutChanged());
        }
        populateRoomTypeFilterCombo();
        populateGanttFilterCombos();
        populateTodayCheckinFilterCombos();
        populateTodayCheckoutFilterCombos();
        populateWalkinRoomFilterCombos();
        populateStayManagementFilterCombos();
        updateModalTabDependentUi();
        if (txtDepositCashReceived != null) {
            txtDepositCashReceived.textProperty().addListener((o, a, b) -> {
                updateDepositCashChangeDisplay();
                updateDepositConfirmButtonState();
            });
        }
        if (txtDepositTransferNote != null) {
            txtDepositTransferNote.textProperty().addListener((o, a, b) -> updateDepositConfirmButtonState());
        }
        reloadData();
        showBookingSection("create");
        // Initial layout pass can happen before tab content gets stable bounds.
        // Force one extra refresh after first render so PreBooked tab shows full sections immediately.
        Platform.runLater(() -> Platform.runLater(this::refreshFilteredRowsAndVisuals));
        triggerInitialVisualSyncBurst();
    }

    public void showBookingSection(String section) {
        String target = section == null || section.isBlank() ? "create" : section.trim().toLowerCase(Locale.ROOT);
        currentBookingSection = target;
        setPageVisible(pageBookingCreate, "create".equals(target));
        setPageVisible(pageReservationList, "list".equals(target));
        setPageVisible(pageTodayCheckin, "checkin".equals(target));
        setPageVisible(pageTodayCheckout, "checkout".equals(target));
        setPageVisible(pageWalkinRooms, "walkin".equals(target));
        setPageVisible(pageStayService, "stay".equals(target));
        setPageVisible(pageStayChangeRoom, "staychange".equals(target));
        setPageVisible(pageStayExtension, "stayextend".equals(target));
        if ("create".equals(target)) {
            attachBookingFormInline();
            prepareNewBookingForm(false);
        } else {
            detachBookingFormFromInline();
            if (overlayNewBooking != null) {
                overlayNewBooking.setVisible(false);
                overlayNewBooking.setManaged(false);
            }
        }
        refreshFilteredRowsAndVisuals();
    }

    private void setPageVisible(Node page, boolean visible) {
        if (page != null) {
            page.setVisible(visible);
            page.setManaged(visible);
        }
    }

    private void attachBookingFormInline() {
        if (inlineBookingHost == null || scrollNewBookingModal == null) {
            return;
        }
        Parent parent = scrollNewBookingModal.getParent();
        if (parent instanceof VBox vbox) {
            vbox.getChildren().remove(scrollNewBookingModal);
        } else if (parent instanceof StackPane stack) {
            stack.getChildren().remove(scrollNewBookingModal);
        }
        scrollNewBookingModal.setMaxWidth(Double.MAX_VALUE);
        scrollNewBookingModal.setMaxHeight(Double.MAX_VALUE);
        inlineBookingHost.getChildren().setAll(scrollNewBookingModal);
    }

    private void detachBookingFormFromInline() {
        if (inlineBookingHost != null && scrollNewBookingModal != null) {
            inlineBookingHost.getChildren().remove(scrollNewBookingModal);
        }
    }

    private void attachBookingFormModal() {
        if (overlayNewBooking == null || scrollNewBookingModal == null) {
            return;
        }
        detachBookingFormFromInline();
        Parent parent = scrollNewBookingModal.getParent();
        if (parent instanceof VBox vbox) {
            vbox.getChildren().remove(scrollNewBookingModal);
        } else if (parent instanceof StackPane stack) {
            stack.getChildren().remove(scrollNewBookingModal);
        }
        VBox wrapper;
        if (overlayNewBooking.getChildren().isEmpty() || !(overlayNewBooking.getChildren().get(0) instanceof VBox existing)) {
            wrapper = new VBox();
            wrapper.setAlignment(Pos.CENTER);
            overlayNewBooking.getChildren().setAll(wrapper);
        } else {
            wrapper = existing;
        }
        scrollNewBookingModal.setMaxWidth(950);
        scrollNewBookingModal.setMaxHeight(750);
        wrapper.getChildren().setAll(scrollNewBookingModal);
    }

    @FXML
    public void handleApplyReservationFilter() {
        applyReservationFilterToUi();
    }

    @FXML
    public void handleApplyTodayCheckinFilter() {
        rebuildTodayCheckinRooms(loadedRowsCache);
    }

    @FXML
    public void handleApplyTodayCheckoutFilter() {
        rebuildTodayCheckoutRooms(loadedRowsCache);
    }

    @FXML
    public void handleApplyWalkinRoomFilter() {
        rebuildWalkinBoxes(rows);
    }

    @FXML
    public void handleApplyStayFilter() {
        rebuildStayServiceRooms(loadedRowsCache);
    }

    @FXML
    public void handleApplyStayChangeFilter() {
        rebuildStayChangeRows(loadedRowsCache);
    }

    @FXML
    public void handleApplyStayExtensionFilter() {
        rebuildStayExtensionRows(loadedRowsCache);
    }

    /**
     * Fit exactly visible day columns into the scroll viewport next to the room column (no horizontal scroll).
     */
    private void recomputeDayColumnWidth() {
        double viewportW = 0;
        if (ganttScrollPane != null) {
            Bounds vb = ganttScrollPane.getViewportBounds();
            if (vb.getWidth() > 0) {
                viewportW = vb.getWidth();
            }
        }
        if (viewportW <= 1 && timelineContainer != null) {
            viewportW = timelineContainer.getWidth() - 16;
        }
        if (viewportW <= 1 && rootPane != null) {
            viewportW = rootPane.getWidth() - 100;
        }
        if (viewportW <= ROOM_COL_WIDTH + VIEWPORT_EDGE_INSET) {
            dayColumnWidth = MIN_DAY_WIDTH;
            return;
        }
        double slack = Math.max(0, viewportW - ROOM_COL_WIDTH - VIEWPORT_EDGE_INSET);
        dayColumnWidth = slack / Math.max(1, ganttDaysVisible);
        if (dayColumnWidth < MIN_DAY_WIDTH) {
            dayColumnWidth = MIN_DAY_WIDTH;
        }
    }

    @FXML
    public void closeRoomTypeDetails() {
        if (overlayRoomTypeDetails != null) {
            overlayRoomTypeDetails.setVisible(false);
        }
    }

    private void performPreBookedCheckIn(PendingDepositRowDto row) {
        if (row == null) {
            return;
        }
        UserAccount user = SessionManager.getInstance().getCurrentUser();
        if (user == null || user.getStaffId() == null || user.getStaffId().isBlank()) {
            ModalUtils.showError("Thiếu phiên", "Không xác định được nhân viên đăng nhập.");
            return;
        }
        pendingCheckinRow = row;
        if (lblCheckinReservationId != null) {
            lblCheckinReservationId.setText(nz(row.getReservationId()));
        }
        if (lblCheckinReservationDetailId != null) {
            lblCheckinReservationDetailId.setText(nz(row.getReservationDetailId()));
        }
        if (txtCheckinIdentity != null) {
            txtCheckinIdentity.clear();
        }
        clearCheckinGuestRows();
        if (txtCheckinGuestPhone != null) {
            txtCheckinGuestPhone.clear();
        }
        setCheckinGuestStatus("", false);
        hideCheckinValidation();
        if (overlayCheckinForm != null) {
            overlayCheckinForm.setManaged(true);
            overlayCheckinForm.setVisible(true);
            overlayCheckinForm.toFront();
        }
        if (txtCheckinGuestPhone != null) {
            Platform.runLater(txtCheckinGuestPhone::requestFocus);
        }
    }

    @FXML
    public void closeCheckinModal() {
        pendingCheckinRow = null;
        if (txtCheckinIdentity != null) {
            txtCheckinIdentity.clear();
        }
        clearCheckinGuestRows();
        if (txtCheckinGuestPhone != null) {
            txtCheckinGuestPhone.clear();
        }
        setCheckinGuestStatus("", false);
        hideCheckinValidation();
        if (overlayCheckinForm != null) {
            overlayCheckinForm.setVisible(false);
            overlayCheckinForm.setManaged(false);
        }
    }

    @FXML
    public void confirmCheckinModal() {
        PendingDepositRowDto row = pendingCheckinRow;
        if (row == null) {
            closeCheckinModal();
            return;
        }
        if (checkinGuestRows.isEmpty()) {
            showCheckinValidation("Vui lòng thêm ít nhất một khách nhận phòng.");
            if (txtCheckinGuestPhone != null) {
                Platform.runLater(txtCheckinGuestPhone::requestFocus);
            }
            return;
        }
        Optional<Guest> invalidGuest = checkinGuestRows.stream()
                .filter(g -> g.getGuestId() == null || g.getGuestId().isBlank())
                .findFirst();
        if (invalidGuest.isPresent()) {
            showCheckinValidation("Khách nhận phòng phải được chọn từ hồ sơ khách hàng có mã hệ thống.");
            return;
        }
        hideCheckinValidation();
        UserAccount user = SessionManager.getInstance().getCurrentUser();
        if (user == null || user.getStaffId() == null || user.getStaffId().isBlank()) {
            ModalUtils.showError("Thiếu phiên", "Không xác định được nhân viên đăng nhập.");
            return;
        }
        try {
            bookingService.checkInPreBookedDetail(
                    row.getReservationDetailId(),
                    user.getStaffId());
            for (Guest guest : checkinGuestRows) {
                bookingService.addGuestToStayingDetail(
                        row.getReservationId(),
                        row.getReservationDetailId(),
                        guest.getGuestId(),
                        row.getBookingType());
            }
            closeCheckinModal();
            reloadData();
        } catch (ServiceException ex) {
            ModalUtils.showError("Nhận phòng", ex.getMessage());
        }
    }

    @FXML
    public void handleCheckinCustomer(ActionEvent event) {
        String keyword = txtCheckinGuestPhone != null ? txtCheckinGuestPhone.getText() : null;
        if (keyword == null || keyword.trim().isBlank()) {
            showCheckinValidation("Nhập SĐT hoặc CCCD để tra cứu khách.");
            return;
        }
        try {
            List<Guest> guests = guestService.searchGuests(keyword.trim(), 20);
            if (guests.isEmpty()) {
                setCheckinGuestStatus("Không tìm thấy khách khớp SĐT/CCCD.", true);
                return;
            }
            Guest best = guests.stream()
                    .filter(g -> keyword.trim().equalsIgnoreCase(nz(g.getPhone()))
                            || keyword.trim().equalsIgnoreCase(nz(g.getIdentityCard())))
                    .findFirst()
                    .orElse(guests.get(0));
            if (best.getGuestId() == null || best.getGuestId().isBlank()) {
                showCheckinValidation("Khách tìm được chưa có mã hệ thống.");
                return;
            }
            if (isCheckinGuestAlreadyAdded(best)) {
                setCheckinGuestStatus("Khách đã có trong danh sách nhận phòng.", true);
                return;
            }
            addCheckinGuest(best);
            hideCheckinValidation();
            setCheckinGuestStatus("Đã thêm khách: " + nz(best.getFullName()), true);
        } catch (ServiceException ex) {
            ModalUtils.showError("Tra cứu khách", ex.getMessage());
        }
    }

    @FXML
    public void goToCustomerModuleForCheckin(ActionEvent event) {
        MainShellController shell = MainShellController.getInstance();
        if (shell == null) {
            ModalUtils.showError("Điều hướng", "Không mở được màn hình khách hàng.");
            return;
        }
        BookingGuestPickerContext.beginPick(this::applyCheckinGuestsFromCustomerPicker);
        shell.showCustomerListFromBookingPicker();
    }

    private void applyCheckinGuestsFromCustomerPicker(List<Guest> guests) {
        if (guests == null || guests.isEmpty()) {
            return;
        }
        int added = 0;
        for (Guest guest : guests) {
            if (guest != null
                    && guest.getGuestId() != null
                    && !guest.getGuestId().isBlank()
                    && !isCheckinGuestAlreadyAdded(guest)) {
                addCheckinGuest(guest);
                added++;
            }
        }
        hideCheckinValidation();
        setCheckinGuestStatus(added > 0
                ? "Đã thêm " + added + " khách từ danh sách."
                : "Các khách đã chọn đều có trong danh sách nhận phòng.", true);
        if (overlayCheckinForm != null) {
            overlayCheckinForm.setManaged(true);
            overlayCheckinForm.setVisible(true);
            overlayCheckinForm.toFront();
        }
    }

    private void addCheckinGuest(Guest guest) {
        if (guest == null) {
            return;
        }
        checkinGuestRows.add(guest);
        renderCheckinGuestRows();
    }

    private boolean isCheckinGuestAlreadyAdded(Guest guest) {
        if (guest == null || guest.getGuestId() == null || guest.getGuestId().isBlank()) {
            return false;
        }
        return checkinGuestRows.stream().anyMatch(g -> guest.getGuestId().equals(g.getGuestId()));
    }

    private void clearCheckinGuestRows() {
        checkinGuestRows.clear();
        renderCheckinGuestRows();
    }

    private void renderCheckinGuestRows() {
        if (vboxCheckinGuestRows == null) {
            return;
        }
        vboxCheckinGuestRows.getChildren().clear();
        for (Guest guest : checkinGuestRows) {
            HBox row = new HBox(10);
            row.setAlignment(Pos.CENTER_LEFT);
            row.getStyleClass().add("booking-modal-guest-row");

            Label name = new Label(nz(guest.getFullName()).isBlank() ? "Khách hàng" : nz(guest.getFullName()));
            name.setMinWidth(150);
            name.setMaxWidth(Double.MAX_VALUE);
            HBox.setHgrow(name, Priority.ALWAYS);
            Label phone = new Label(nz(guest.getPhone()).isBlank() ? "—" : nz(guest.getPhone()));
            phone.setMinWidth(105);
            Label identity = new Label(nz(guest.getIdentityCard()).isBlank() ? "—" : nz(guest.getIdentityCard()));
            identity.setMinWidth(120);
            Button remove = new Button("Xóa");
            remove.getStyleClass().add("booking-danger-btn");
            remove.setOnAction(e -> {
                checkinGuestRows.remove(guest);
                renderCheckinGuestRows();
            });
            row.getChildren().addAll(name, phone, identity, remove);
            vboxCheckinGuestRows.getChildren().add(row);
        }
    }

    private void setCheckinGuestStatus(String message, boolean visible) {
        if (lblCheckinGuestStatus == null) {
            return;
        }
        lblCheckinGuestStatus.setText(nz(message));
        lblCheckinGuestStatus.setVisible(visible);
        lblCheckinGuestStatus.setManaged(visible);
    }

    private void showCheckinValidation(String message) {
        if (lblCheckinValidation == null) {
            return;
        }
        lblCheckinValidation.setText(nz(message));
        lblCheckinValidation.setVisible(true);
        lblCheckinValidation.setManaged(true);
    }

    private void hideCheckinValidation() {
        if (lblCheckinValidation == null) {
            return;
        }
        lblCheckinValidation.setVisible(false);
        lblCheckinValidation.setManaged(false);
    }

    private String currentStaffIdOrNull() {
        UserAccount u = SessionManager.getInstance().getCurrentUser();
        if (u == null || u.getStaffId() == null || u.getStaffId().isBlank()) {
            ModalUtils.showError("Thiếu phiên", "Không xác định được nhân viên đăng nhập.");
            return null;
        }
        return u.getStaffId().trim();
    }

    /** Phiên đăng nhập — không hiện dialog (dùng khi điền UI xem trước). */
    private String currentStaffIdForDisplayOrNull() {
        UserAccount u = SessionManager.getInstance().getCurrentUser();
        if (u == null || u.getStaffId() == null || u.getStaffId().isBlank()) {
            return null;
        }
        return u.getStaffId().trim();
    }

    private String resolveStaffDisplayName(String staffId, UserAccount u) {
        if (staffId != null && !staffId.isBlank()) {
            try {
                Staff s = adminService.findStaffById(staffId.trim());
                if (s != null && s.getFullName() != null && !s.getFullName().isBlank()) {
                    return s.getFullName().trim();
                }
            } catch (ServiceException ignored) {
                // hiển thị fallback username
            }
        }
        if (u != null && u.getUsername() != null && !u.getUsername().isBlank()) {
            return u.getUsername().trim();
        }
        return "—";
    }

    private void promptChangeRoom(PendingDepositRowDto row) {
        if (row == null) {
            return;
        }
        if (currentStaffIdOrNull() == null) {
            ModalUtils.showError("Thiếu phiên", "Không xác định được nhân viên đăng nhập.");
            return;
        }
        if (isShortHourlyWalkin(row)) {
            ModalUtils.showError("Đổi phòng", "Khách vãng lai thuê theo giờ dưới 6 tiếng không được đổi phòng.");
            return;
        }
        pendingRoomChangeRow = row;
        if (lblRoomChangeContext != null) {
            String currentRoomType = bookingService.findRoomTypeId(row.getRoomId())
                    .flatMap(typeId -> bookingService.getRoomTypeSummaries().stream()
                            .filter(t -> typeId.equals(t.getRoomTypeId()))
                            .map(RoomTypeSummaryDto::getTypeName)
                            .findFirst())
                    .orElse("—");
            lblRoomChangeContext.setText("""
                    Mã phiếu đặt: %s
                    Mã chi tiết: %s
                    Phòng hiện tại: %s
                    Loại phòng hiện tại: %s
                    Giá hiện tại: %sđ
                    """.formatted(
                    nz(row.getReservationId()),
                    nz(row.getReservationDetailId()),
                    displayRoomNameForId(row.getRoomId()),
                    currentRoomType,
                    vndFormat.format(row.getActualRentalPrice() != null ? row.getActualRentalPrice() : BigDecimal.ZERO)
            ).trim());
        }
        if (lblRoomChangeSubtitle != null) {
            lblRoomChangeSubtitle.setText("Chỉ đổi sang phòng trống, đơn giá cao hơn hoặc bằng hiện tại.");
        }
        boolean inStay = "CheckedIn".equalsIgnoreCase(nz(row.getStatusReservationDetail()));
        if (boxRoomChangeDepositPreview != null) {
            boxRoomChangeDepositPreview.setVisible(!inStay);
            boxRoomChangeDepositPreview.setManaged(!inStay);
        }
        if (txtRoomChangeRemarks != null) {
            txtRoomChangeRemarks.clear();
        }
        pendingRoomChangeTargetRoomId = null;
        pendingRoomChangeTargetPrice = BigDecimal.ZERO;
        pendingRoomChangeAmountToPay = BigDecimal.ZERO;
        pendingRoomChangeReceiptId = null;
        hideRoomChangeValidation();
        refreshRoomChangeCandidates(row);
        updateRoomChangePricePreview();
        if (overlayRoomChange != null) {
            overlayRoomChange.setManaged(true);
            overlayRoomChange.setVisible(true);
            overlayRoomChange.toFront();
        }
    }

    @FXML
    private void closeRoomChangeModal() {
        pendingRoomChangeRow = null;
        pendingRoomChangeTargetRoomId = null;
        pendingRoomChangeTargetPrice = BigDecimal.ZERO;
        pendingRoomChangeAmountToPay = BigDecimal.ZERO;
        pendingRoomChangeReceiptId = null;
        roomChangeCandidates.clear();
        if (fpRoomChangeRooms != null) {
            fpRoomChangeRooms.getChildren().clear();
        }
        if (lblRoomChangeSelectedHint != null) {
            lblRoomChangeSelectedHint.setText("Chưa chọn phòng mới");
        }
        hideRoomChangeValidation();
        if (overlayRoomChange != null) {
            overlayRoomChange.setVisible(false);
            overlayRoomChange.setManaged(false);
        }
    }

    @FXML
    private void confirmRoomChangeModal() {
        if (pendingRoomChangeRow == null) {
            return;
        }
        String staffId = currentStaffIdOrNull();
        if (staffId == null) {
            ModalUtils.showError("Thiếu phiên", "Không xác định được nhân viên đăng nhập.");
            return;
        }
        if (pendingRoomChangeTargetRoomId == null || pendingRoomChangeTargetRoomId.isBlank()) {
            showRoomChangeValidation("Vui lòng chọn phòng mới hợp lệ.");
            return;
        }
        String rem = txtRoomChangeRemarks != null ? txtRoomChangeRemarks.getText() : null;
        hideRoomChangeValidation();
        String statusRd = nz(pendingRoomChangeRow.getStatusReservationDetail());
        boolean isPendingBeforeCheckin = "Pending".equalsIgnoreCase(statusRd);
        if (!isPendingBeforeCheckin || pendingRoomChangeAmountToPay.compareTo(BigDecimal.ZERO) <= 0) {
            try {
                bookingService.changeRoomForDetail(
                        pendingRoomChangeRow.getReservationDetailId(),
                        pendingRoomChangeTargetRoomId,
                        staffId,
                        rem);
                if (isPendingBeforeCheckin) {
                    ModalUtils.showInfo("Thành công", "Đã đổi phòng (không phát sinh chênh lệch giá).");
                } else {
                    ModalUtils.showInfo("Thành công", "Đã đổi phòng và cập nhật giá thuê theo phòng mới.");
                }
                closeRoomChangeModal();
                reloadData();
            } catch (ServiceException ex) {
                ModalUtils.showError("Đổi phòng", ex.getMessage());
            }
            return;
        }
        String receiptId = BookingIds.prefixed("RCP");
        pendingRoomChangeReceiptId = receiptId;
        pendingDepositSplits.clear();
        pendingDepositSplits.add(new PendingDepositSplit(
                receiptId,
                pendingRoomChangeRow.getReservationDetailId(),
                pendingRoomChangeAmountToPay));
        pendingDepositTotal = pendingRoomChangeAmountToPay;
        pendingDepositReservationId = pendingRoomChangeRow.getReservationId();
        prepareRoomChangeReceiptUi(staffId);
        if (overlayRoomChange != null) {
            overlayRoomChange.setVisible(false);
            overlayRoomChange.setManaged(false);
        }
        if (overlayReceiptModal != null) {
            overlayReceiptModal.setVisible(true);
            overlayReceiptModal.toFront();
            overlayReceiptModal.applyCss();
            overlayReceiptModal.layout();
        }
    }

    private void refreshRoomChangeCandidates(PendingDepositRowDto row) {
        roomChangeCandidates.clear();
        if (cbRoomChangeRoomType == null || row == null) {
            return;
        }
        BigDecimal oldPrice = row.getActualRentalPrice() != null ? row.getActualRentalPrice() : BigDecimal.ZERO;
        String currentRoomTypeId = bookingService.findRoomTypeId(row.getRoomId()).orElse(null);
        List<String> roomIds = bookingService.getActiveRoomIdsOrdered();
        Map<String, String> statuses = bookingService.getRoomStatusesForIds(roomIds);
        Map<String, String> typeNameById = new HashMap<>();
        for (RoomTypeSummaryDto dto : bookingService.getRoomTypeSummaries()) {
            typeNameById.put(dto.getRoomTypeId(), dto.getTypeName());
        }
        for (String roomId : roomIds) {
            if (roomId == null || roomId.isBlank() || roomId.equalsIgnoreCase(row.getRoomId())) {
                continue;
            }
            if (!"Vacant".equalsIgnoreCase(statuses.getOrDefault(roomId, ""))) {
                continue;
            }
            String roomTypeId = bookingService.findRoomTypeId(roomId).orElse(null);
            if (roomTypeId == null || roomTypeId.isBlank()) {
                continue;
            }
            BookingStayEstimate est = bookingService.estimateStayForRooms(
                    List.of(roomId),
                    row.getExpectedCheckIn(),
                    row.getExpectedCheckOut(),
                    false,
                    true,
                    1
            );
            BigDecimal newPrice = !est.lines().isEmpty() && est.lines().get(0).unitPrice() != null
                    ? est.lines().get(0).unitPrice()
                    : BigDecimal.ZERO;
            BigDecimal newDeposit = est.depositRecommended() != null ? est.depositRecommended() : BigDecimal.ZERO;
            if (newPrice.compareTo(oldPrice) < 0) {
                continue;
            }
            String roomDisplay = bookingService.resolveRoomDisplayName(roomId);
            String typeDisplay = typeNameById.getOrDefault(roomTypeId, roomTypeId);
            String display = roomId + " - " + roomDisplay + " - " + typeDisplay + " - " + vndFormat.format(newPrice) + "đ";
            roomChangeCandidates.add(new RoomChangeCandidate(roomId, roomTypeId, typeDisplay, display, newPrice, newDeposit));
        }
        List<String> eligibleTypes = roomChangeCandidates.stream()
                .map(RoomChangeCandidate::roomTypeName)
                .distinct()
                .toList();
        cbRoomChangeRoomType.getItems().setAll(eligibleTypes);
        String currentTypeName = currentRoomTypeId != null ? typeNameById.get(currentRoomTypeId) : null;
        if (currentTypeName != null && eligibleTypes.contains(currentTypeName)) {
            cbRoomChangeRoomType.getSelectionModel().select(currentTypeName);
        } else if (!eligibleTypes.isEmpty()) {
            cbRoomChangeRoomType.getSelectionModel().selectFirst();
        } else {
            cbRoomChangeRoomType.getSelectionModel().clearSelection();
        }
        cbRoomChangeRoomType.setOnAction(e -> applyRoomChangeRoomFilter());
        if (cbRoomChangeNewRoom != null) {
            cbRoomChangeNewRoom.setOnAction(e -> updateRoomChangePricePreview());
        }
        applyRoomChangeRoomFilter();
    }

    private void applyRoomChangeRoomFilter() {
        if (cbRoomChangeRoomType == null) {
            return;
        }
        String selectedType = cbRoomChangeRoomType.getSelectionModel().getSelectedItem();
        List<RoomChangeCandidate> filtered = roomChangeCandidates.stream()
                .filter(c -> selectedType == null
                        || selectedType.equals(c.roomTypeName())
                        || selectedType.equals(c.roomTypeId()))
                .toList();
        if (cbRoomChangeNewRoom != null) {
            cbRoomChangeNewRoom.getItems().setAll(filtered.stream().map(RoomChangeCandidate::roomDisplay).toList());
            cbRoomChangeNewRoom.getSelectionModel().clearSelection();
        }
        renderRoomChangeCandidates(filtered);
        pendingRoomChangeTargetRoomId = null;
        pendingRoomChangeTargetPrice = BigDecimal.ZERO;
        pendingRoomChangeAmountToPay = BigDecimal.ZERO;
        updateRoomChangePricePreview();
    }

    private void renderRoomChangeCandidates(List<RoomChangeCandidate> candidates) {
        if (fpRoomChangeRooms == null) {
            return;
        }
        fpRoomChangeRooms.getChildren().clear();
        if (candidates == null || candidates.isEmpty()) {
            Label empty = new Label("Không có phòng trống phù hợp với bộ lọc.");
            empty.getStyleClass().add("selected-room-hint");
            fpRoomChangeRooms.getChildren().add(empty);
            if (lblRoomChangeSelectedHint != null) {
                lblRoomChangeSelectedHint.setText("Không có phòng phù hợp");
            }
            return;
        }
        if (lblRoomChangeSelectedHint != null) {
            lblRoomChangeSelectedHint.setText("Chưa chọn phòng mới");
        }
        for (RoomChangeCandidate c : candidates) {
            fpRoomChangeRooms.getChildren().add(buildRoomChangeCandidateCard(c));
        }
    }

    private Node buildRoomChangeCandidateCard(RoomChangeCandidate candidate) {
        VBox card = new VBox(5);
        card.getStyleClass().add("selected-room-chip");
        card.setMinWidth(170);
        card.setPrefWidth(190);
        card.setCursor(Cursor.HAND);
        Label room = new Label(displayRoomNameForId(candidate.roomId()));
        room.getStyleClass().add("selected-room-name");
        Label type = new Label(candidate.roomTypeName());
        type.getStyleClass().add("selected-room-type");
        Label price = new Label(vndFormat.format(candidate.nightlyPrice()) + "đ");
        price.getStyleClass().add("selected-room-hint");
        Label deposit = new Label("Cọc dự kiến: " + vndFormat.format(candidate.depositAmount()) + "đ");
        deposit.getStyleClass().add("selected-room-type");
        card.getChildren().addAll(room, type, price, deposit);
        card.setOnMouseClicked(e -> selectRoomChangeCandidate(candidate));
        if (candidate.roomId().equalsIgnoreCase(nz(pendingRoomChangeTargetRoomId))) {
            card.setStyle("-fx-border-color: #5b74ff; -fx-border-width: 2px;");
        }
        return card;
    }

    private void selectRoomChangeCandidate(RoomChangeCandidate candidate) {
        if (candidate == null) {
            return;
        }
        pendingRoomChangeTargetRoomId = candidate.roomId();
        pendingRoomChangeTargetPrice = candidate.nightlyPrice();
        if (cbRoomChangeNewRoom != null) {
            cbRoomChangeNewRoom.getSelectionModel().select(candidate.roomDisplay());
        }
        if (lblRoomChangeSelectedHint != null) {
            lblRoomChangeSelectedHint.setText("Đã chọn " + displayRoomNameForId(candidate.roomId()));
        }
        updateRoomChangePricePreview();
        String selectedType = cbRoomChangeRoomType != null ? cbRoomChangeRoomType.getSelectionModel().getSelectedItem() : null;
        List<RoomChangeCandidate> filtered = roomChangeCandidates.stream()
                .filter(c -> selectedType == null
                        || selectedType.equals(c.roomTypeName())
                        || selectedType.equals(c.roomTypeId()))
                .toList();
        renderRoomChangeCandidates(filtered);
        if (lblRoomChangeSelectedHint != null) {
            lblRoomChangeSelectedHint.setText("Đã chọn " + displayRoomNameForId(candidate.roomId()));
        }
    }

    private void updateRoomChangePricePreview() {
        BigDecimal oldPrice = pendingRoomChangeRow != null && pendingRoomChangeRow.getActualRentalPrice() != null
                ? pendingRoomChangeRow.getActualRentalPrice() : BigDecimal.ZERO;
        String selectedRoomId = pendingRoomChangeTargetRoomId;
        BigDecimal selectedPrice = pendingRoomChangeTargetPrice != null ? pendingRoomChangeTargetPrice : BigDecimal.ZERO;
        pendingRoomChangeTargetRoomId = selectedRoomId;
        pendingRoomChangeTargetPrice = selectedPrice;
        pendingRoomChangeAmountToPay = BigDecimal.ZERO;
        if (pendingRoomChangeTargetRoomId != null) {
            pendingRoomChangeAmountToPay = pendingRoomChangeTargetPrice.subtract(oldPrice);
            if (pendingRoomChangeAmountToPay.compareTo(BigDecimal.ZERO) < 0) {
                pendingRoomChangeAmountToPay = BigDecimal.ZERO;
            }
        }
        if (pendingRoomChangeTargetRoomId == null && cbRoomChangeNewRoom != null) {
            String display = cbRoomChangeNewRoom.getSelectionModel().getSelectedItem();
            if (display != null) {
                for (RoomChangeCandidate c : roomChangeCandidates) {
                    if (display.equals(c.roomDisplay())) {
                        pendingRoomChangeTargetRoomId = c.roomId();
                        pendingRoomChangeTargetPrice = c.nightlyPrice();
                        pendingRoomChangeAmountToPay = pendingRoomChangeTargetPrice.subtract(oldPrice);
                        if (pendingRoomChangeAmountToPay.compareTo(BigDecimal.ZERO) < 0) {
                            pendingRoomChangeAmountToPay = BigDecimal.ZERO;
                        }
                        break;
                    }
                }
            }
        }
        if (lblRoomChangeOldPrice != null) {
            lblRoomChangeOldPrice.setText(vndFormat.format(oldPrice) + "đ");
        }
        if (lblRoomChangeNewPrice != null) {
            lblRoomChangeNewPrice.setText(vndFormat.format(pendingRoomChangeTargetPrice) + "đ");
        }
        if (lblRoomChangeDelta != null) {
            lblRoomChangeDelta.setText(vndFormat.format(pendingRoomChangeAmountToPay) + "đ");
        }
        BigDecimal oldDeposit = pendingRoomChangeRow != null && pendingRoomChangeRow.getTotalDepositCollected() != null
                ? pendingRoomChangeRow.getTotalDepositCollected()
                : BigDecimal.ZERO;
        BigDecimal newDeposit = selectedRoomChangeDepositAmount();
        if (lblRoomChangePayableHint != null) {
            String statusRd = pendingRoomChangeRow != null ? nz(pendingRoomChangeRow.getStatusReservationDetail()) : "";
            boolean isPendingBeforeCheckin = "Pending".equalsIgnoreCase(statusRd);
            if (isPendingBeforeCheckin && pendingRoomChangeTargetRoomId != null) {
                pendingRoomChangeAmountToPay = newDeposit.subtract(oldDeposit);
                if (pendingRoomChangeAmountToPay.compareTo(BigDecimal.ZERO) < 0) {
                    pendingRoomChangeAmountToPay = BigDecimal.ZERO;
                }
                if (lblRoomChangeDelta != null) {
                    lblRoomChangeDelta.setText(vndFormat.format(pendingRoomChangeAmountToPay) + "đ");
                }
            }
            if (!isPendingBeforeCheckin && pendingRoomChangeAmountToPay.compareTo(BigDecimal.ZERO) > 0) {
                lblRoomChangePayableHint.setText("Khách đã nhận phòng: hệ thống lưu phiếu đổi phòng, cập nhật phòng mới và ghi nhận chênh lệch giá để hóa đơn sau này xử lý.");
            } else if (pendingRoomChangeAmountToPay.compareTo(BigDecimal.ZERO) > 0) {
                lblRoomChangePayableHint.setText("Trước check-in: thu thêm phần cọc chênh lệch "
                        + vndFormat.format(pendingRoomChangeAmountToPay)
                        + "đ (cọc cũ " + vndFormat.format(oldDeposit)
                        + "đ, cọc mới " + vndFormat.format(newDeposit) + "đ).");
            } else {
                lblRoomChangePayableHint.setText("Giá mới bằng giá cũ, xác nhận là hệ thống cập nhật đổi phòng ngay.");
            }
        }
        if (lblRoomChangeOldDeposit != null) {
            lblRoomChangeOldDeposit.setText(vndFormat.format(oldDeposit) + "đ");
        }
        if (lblRoomChangeNewDeposit != null) {
            lblRoomChangeNewDeposit.setText(vndFormat.format(newDeposit) + "đ");
        }
        if (lblRoomChangeDepositDelta != null) {
            lblRoomChangeDepositDelta.setText(vndFormat.format(pendingRoomChangeAmountToPay) + "đ");
        }
    }

    private BigDecimal selectedRoomChangeDepositAmount() {
        if (pendingRoomChangeTargetRoomId == null) {
            return BigDecimal.ZERO;
        }
        return roomChangeCandidates.stream()
                .filter(c -> pendingRoomChangeTargetRoomId.equalsIgnoreCase(c.roomId()))
                .map(RoomChangeCandidate::depositAmount)
                .findFirst()
                .orElse(BigDecimal.ZERO);
    }

    private void prepareRoomChangeReceiptUi(String staffId) {
        LocalDateTime now = LocalDateTime.now();
        String oldRoom = nz(pendingRoomChangeRow != null ? pendingRoomChangeRow.getRoomId() : "");
        String newRoom = nz(pendingRoomChangeTargetRoomId);
        BigDecimal oldPrice = pendingRoomChangeRow != null && pendingRoomChangeRow.getActualRentalPrice() != null
                ? pendingRoomChangeRow.getActualRentalPrice() : BigDecimal.ZERO;
        BigDecimal newPrice = pendingRoomChangeTargetPrice != null ? pendingRoomChangeTargetPrice : BigDecimal.ZERO;
        BigDecimal oldDeposit = pendingRoomChangeRow != null && pendingRoomChangeRow.getTotalDepositCollected() != null
                ? pendingRoomChangeRow.getTotalDepositCollected() : BigDecimal.ZERO;
        BigDecimal newDeposit = selectedRoomChangeDepositAmount();
        String staffLabel = resolveStaffDisplayName(staffId, SessionManager.getInstance().getCurrentUser());
        Guest rep = resolveRoomChangeRepresentativeGuest();
        String rowGuest = pendingRoomChangeRow != null ? nz(pendingRoomChangeRow.getRepresentativeGuestName()) : "";
        String rowPhone = pendingRoomChangeRow != null ? nz(pendingRoomChangeRow.getRepresentativeGuestPhone()) : "";
        LocalDateTime expectedIn = pendingRoomChangeRow != null ? pendingRoomChangeRow.getExpectedCheckIn() : null;
        LocalDateTime expectedOut = pendingRoomChangeRow != null ? pendingRoomChangeRow.getExpectedCheckOut() : null;
        String reservationId = pendingDepositReservationId != null && !pendingDepositReservationId.isBlank()
                ? pendingDepositReservationId
                : (pendingRoomChangeRow != null ? nz(pendingRoomChangeRow.getReservationId()) : "—");
        if (lblReceiptBannerCode != null) {
            lblReceiptBannerCode.setText("Phiếu thu đổi phòng");
        }
        if (lblReceiptBannerSub != null) {
            lblReceiptBannerSub.setText("Ngày lập: " + now.format(DTF_DATETIME_UI));
        }
        if (lblWaitStatus != null) {
            lblWaitStatus.setText("Chờ thanh toán bổ sung");
        }
        if (lblReceiptPhieuThu != null) {
            lblReceiptPhieuThu.setStyle("-fx-font-size: 14px;");
            lblReceiptPhieuThu.setText(pendingRoomChangeReceiptId != null ? pendingRoomChangeReceiptId : "—");
            applyReceiptValueStyle(lblReceiptPhieuThu);
        }
        if (lblReceiptMaDP != null) {
            lblReceiptMaDP.setText(reservationId);
            applyReceiptValueStyle(lblReceiptMaDP);
        }
        if (lblReceiptNhanVien != null) {
            lblReceiptNhanVien.setText(staffLabel);
            applyReceiptValueStyle(lblReceiptNhanVien);
        }
        if (lblReceiptNgayTT != null) {
            lblReceiptNgayTT.setText(now.format(DTF_DATETIME_UI));
            applyReceiptValueStyle(lblReceiptNgayTT);
        }
        if (lblReceiptTenKH != null) {
            lblReceiptTenKH.setText(rep != null && rep.getFullName() != null ? rep.getFullName() : (!rowGuest.isBlank() ? rowGuest : "—"));
            applyReceiptValueStyle(lblReceiptTenKH);
        }
        if (lblReceiptCCCD != null) {
            lblReceiptCCCD.setText(rep != null && rep.getIdentityCard() != null ? rep.getIdentityCard() : "—");
            applyReceiptValueStyle(lblReceiptCCCD);
        }
        if (lblReceiptSDT != null) {
            String phone = rep != null && rep.getPhone() != null ? rep.getPhone().trim() : rowPhone;
            lblReceiptSDT.setText(!phone.isBlank() ? phone : "—");
            applyReceiptValueStyle(lblReceiptSDT);
        }
        if (lblReceiptEmail != null) {
            String email = rep != null && rep.getEmail() != null ? rep.getEmail().trim() : "";
            lblReceiptEmail.setText(!email.isBlank() ? email : "—");
            applyReceiptValueStyle(lblReceiptEmail);
        }
        if (lblReceiptQuocTich != null) {
            String nat = rep != null ? nz(rep.getNationality()) : "";
            lblReceiptQuocTich.setText(!nat.isBlank() ? nat : "—");
            applyReceiptValueStyle(lblReceiptQuocTich);
        }
        if (lblReceiptDiaChi != null) {
            String addr = rep != null ? nz(rep.getGuestAddress()) : "";
            lblReceiptDiaChi.setText(!addr.isBlank() ? addr : "—");
            applyReceiptValueStyle(lblReceiptDiaChi);
        }
        if (lblReceiptGuestId != null) {
            String guestId = rep != null ? nz(rep.getGuestId()) : "";
            lblReceiptGuestId.setText(!guestId.isBlank() ? guestId : "—");
            applyReceiptValueStyle(lblReceiptGuestId);
        }
        if (lblReceiptStaffId != null) {
            lblReceiptStaffId.setText(staffId != null && !staffId.isBlank() ? staffId : "—");
            applyReceiptValueStyle(lblReceiptStaffId);
        }
        if (vboxReceiptRoomRows != null) {
            vboxReceiptRoomRows.getChildren().clear();
            vboxReceiptRoomRows.getChildren().add(receiptInfoLine("Mã chi tiết", pendingRoomChangeRow != null ? nz(pendingRoomChangeRow.getReservationDetailId()) : "—"));
            vboxReceiptRoomRows.getChildren().add(receiptInfoLine("Phòng cũ", displayRoomNameForId(oldRoom)));
            vboxReceiptRoomRows.getChildren().add(receiptInfoLine("Phòng mới", displayRoomNameForId(newRoom)));
            vboxReceiptRoomRows.getChildren().add(receiptInfoLine("Giá cũ", vndFormat.format(oldPrice) + "đ"));
            vboxReceiptRoomRows.getChildren().add(receiptInfoLine("Giá mới", vndFormat.format(newPrice) + "đ"));
            vboxReceiptRoomRows.getChildren().add(receiptInfoLine("Cọc cũ", vndFormat.format(oldDeposit) + "đ"));
            vboxReceiptRoomRows.getChildren().add(receiptInfoLine("Cọc mới", vndFormat.format(newDeposit) + "đ"));
            vboxReceiptRoomRows.getChildren().add(receiptInfoLine("Thu bổ sung", vndFormat.format(pendingRoomChangeAmountToPay) + "đ"));
            if (pendingRoomChangeReceiptId != null) {
                vboxReceiptRoomRows.getChildren().add(receiptInfoLine("Mã phiếu thu", pendingRoomChangeReceiptId));
            }
        }
        if (lblReceiptTienPhongDesc != null) {
            lblReceiptTienPhongDesc.setText("Khoản thu bổ sung cọc đổi phòng");
        }
        if (boxReceiptTotalRow != null) {
            boxReceiptTotalRow.setVisible(false);
            boxReceiptTotalRow.setManaged(false);
        }
        if (lblReceiptCocDesc != null) {
            lblReceiptCocDesc.setText("Tiền cọc bổ sung:");
        }
        if (lblReceiptTienPhong != null) {
            lblReceiptTienPhong.setText(vndFormat.format(pendingRoomChangeAmountToPay) + "đ");
            applyReceiptValueStyle(lblReceiptTienPhong);
        }
        if (lblReceiptTong != null) {
            lblReceiptTong.setText(vndFormat.format(pendingRoomChangeAmountToPay) + "đ");
            applyReceiptValueStyle(lblReceiptTong);
        }
        if (lblReceiptCoc != null) {
            lblReceiptCoc.setText(vndFormat.format(pendingRoomChangeAmountToPay) + "đ");
            applyReceiptValueStyle(lblReceiptCoc);
        }
        if (lblReceiptConLai != null) {
            lblReceiptConLai.setText("0đ");
            applyReceiptValueStyle(lblReceiptConLai);
        }
        if (lblReceiptNgayNhan != null) {
            lblReceiptNgayNhan.setText(expectedIn != null ? expectedIn.toLocalDate().format(DTF_DATE_UI) : "—");
            applyReceiptValueStyle(lblReceiptNgayNhan);
        }
        if (lblReceiptNgayTra != null) {
            lblReceiptNgayTra.setText(expectedOut != null ? expectedOut.toLocalDate().format(DTF_DATE_UI) : "—");
            applyReceiptValueStyle(lblReceiptNgayTra);
        }
        if (lblReceiptDem != null) {
            if (expectedIn != null && expectedOut != null) {
                long nights = Math.max(1, ChronoUnit.DAYS.between(expectedIn.toLocalDate(), expectedOut.toLocalDate()));
                lblReceiptDem.setText(nights + " đêm");
            } else {
                lblReceiptDem.setText("— đêm");
            }
            applyReceiptValueStyle(lblReceiptDem);
        }
        if (lblReceiptKhach != null) {
            lblReceiptKhach.setText(!rowGuest.isBlank() ? rowGuest : "—");
            applyReceiptValueStyle(lblReceiptKhach);
        }
        if (lblReceiptNganHang != null) {
            lblReceiptNganHang.setText(TransferDisplayConfig.bankDisplayName());
            applyReceiptValueStyle(lblReceiptNganHang);
        }
        if (lblReceiptSoTaiKhoan != null) {
            lblReceiptSoTaiKhoan.setText(TransferDisplayConfig.accountNumber());
            applyReceiptValueStyle(lblReceiptSoTaiKhoan);
        }
        if (lblReceiptChuTaiKhoan != null) {
            lblReceiptChuTaiKhoan.setText(TransferDisplayConfig.accountHolder());
            applyReceiptValueStyle(lblReceiptChuTaiKhoan);
        }
        if (lblReceiptSignKH != null) {
            String sign = rep != null && !nz(rep.getFullName()).isBlank()
                    ? rep.getFullName().trim()
                    : (!rowGuest.isBlank() ? rowGuest : "Khách hàng");
            lblReceiptSignKH.setText("Ký tên");
            if (lblReceiptSignKHNameHint != null) {
                lblReceiptSignKHNameHint.setText(sign);
            }
        }
        if (lblReceiptSignKHTime != null) {
            lblReceiptSignKHTime.setText("Ngày ký: " + now.format(DTF_DATETIME_UI));
        }
        if (lblReceiptSignNV != null) {
            lblReceiptSignNV.setText("Ký tên");
            if (lblReceiptSignNVNameHint != null) {
                lblReceiptSignNVNameHint.setText(staffLabel);
            }
        }
        if (lblReceiptSignNVTime != null) {
            lblReceiptSignNVTime.setText("Ngày ký: " + now.format(DTF_DATETIME_UI));
        }
        if (txtDepositTransferNote != null) {
            txtDepositTransferNote.setText("Đổi phòng " + oldRoom + " -> " + newRoom);
        }
        if (txtDepositCashReceived != null) {
            txtDepositCashReceived.clear();
        }
        if (lblPaymentStatus != null) {
            lblPaymentStatus.setText("Thu tiền chênh lệch đổi phòng trước khi xác nhận.");
            lblPaymentStatus.setStyle("-fx-text-fill: #f59e0b; -fx-font-weight: bold; -fx-font-size: 13px;");
        }
        if (btnConfirmPayment != null) {
            btnConfirmPayment.setText("✓ Xác nhận đã thanh toán");
        }
        depositPaymentBankTransfer = true;
        depositModeQr = true;
        depositBankTransferConfirmed = false;
        depositPaymentProcessing = false;
        applyDepositPaneVisibility();
        refreshDepositTransferQr();
        updateDepositCashChangeDisplay();
        updateDepositConfirmButtonState();
    }

    private Guest resolveRoomChangeRepresentativeGuest() {
        if (pendingRoomChangeRow == null) {
            return null;
        }
        String phone = nz(pendingRoomChangeRow.getRepresentativeGuestPhone());
        String name = nz(pendingRoomChangeRow.getRepresentativeGuestName());
        if (phone.isBlank() && name.isBlank()) {
            return null;
        }
        try {
            String keyword = !phone.isBlank() ? phone : name;
            return guestService.searchGuests(keyword, 10).stream()
                    .filter(g -> phone.isBlank() || phone.equals(nz(g.getPhone())))
                    .findFirst()
                    .orElseGet(() -> {
                        Guest fallback = new Guest();
                        fallback.setFullName(name);
                        fallback.setPhone(phone);
                        fallback.setNationality("Việt Nam");
                        return fallback;
                    });
        } catch (ServiceException ignored) {
            Guest fallback = new Guest();
            fallback.setFullName(name);
            fallback.setPhone(phone);
            fallback.setNationality("Việt Nam");
            return fallback;
        }
    }

    private HBox receiptInfoLine(String left, String right) {
        HBox row = new HBox(10);
        row.setAlignment(Pos.CENTER_LEFT);
        Label l = new Label(left);
        l.setStyle("-fx-text-fill: #64748b; -fx-font-size: 12px;");
        Label r = new Label(right);
        r.setStyle("-fx-text-fill: #1e293b; -fx-font-size: 13px; -fx-font-weight: 800;");
        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);
        row.getChildren().addAll(l, sp, r);
        return row;
    }

    private void showRoomChangeValidation(String msg) {
        if (lblRoomChangeValidation == null) {
            return;
        }
        lblRoomChangeValidation.setText(nz(msg));
        lblRoomChangeValidation.setVisible(true);
        lblRoomChangeValidation.setManaged(true);
    }

    private void hideRoomChangeValidation() {
        if (lblRoomChangeValidation == null) {
            return;
        }
        lblRoomChangeValidation.setVisible(false);
        lblRoomChangeValidation.setManaged(false);
    }

    private boolean isRoomChangePaymentFlow() {
        return pendingRoomChangeRow != null
                && "Pending".equalsIgnoreCase(nz(pendingRoomChangeRow.getStatusReservationDetail()))
                && pendingRoomChangeTargetRoomId != null
                && pendingRoomChangeAmountToPay != null
                && pendingRoomChangeAmountToPay.compareTo(BigDecimal.ZERO) > 0;
    }

    private String roomChangePaymentRemarks() {
        String oldRoom = nz(pendingRoomChangeRow != null ? pendingRoomChangeRow.getRoomId() : "");
        String newRoom = nz(pendingRoomChangeTargetRoomId);
        BigDecimal oldPrice = pendingRoomChangeRow != null && pendingRoomChangeRow.getActualRentalPrice() != null
                ? pendingRoomChangeRow.getActualRentalPrice() : BigDecimal.ZERO;
        BigDecimal newPrice = pendingRoomChangeTargetPrice != null ? pendingRoomChangeTargetPrice : BigDecimal.ZERO;
        BigDecimal oldDeposit = pendingRoomChangeRow != null && pendingRoomChangeRow.getTotalDepositCollected() != null
                ? pendingRoomChangeRow.getTotalDepositCollected()
                : BigDecimal.ZERO;
        BigDecimal newDeposit = selectedRoomChangeDepositAmount();
        return "Thu bổ sung cọc đổi phòng " + oldRoom + " -> " + newRoom
                + " | giá cũ: " + vndFormat.format(oldPrice)
                + " | giá mới: " + vndFormat.format(newPrice)
                + " | cọc cũ: " + vndFormat.format(oldDeposit)
                + " | cọc mới: " + vndFormat.format(newDeposit)
                + " | cần thu: " + vndFormat.format(pendingRoomChangeAmountToPay) + "đ";
    }

    private void clearRoomChangePaymentState() {
        pendingRoomChangeRow = null;
        pendingRoomChangeTargetRoomId = null;
        pendingRoomChangeTargetPrice = BigDecimal.ZERO;
        pendingRoomChangeAmountToPay = BigDecimal.ZERO;
        pendingRoomChangeReceiptId = null;
        roomChangeCandidates.clear();
    }

    private boolean isShortHourlyWalkin(PendingDepositRowDto row) {
        if (row == null || !"WalkIn".equalsIgnoreCase(nz(row.getBookingType())) || !Boolean.TRUE.equals(row.getRentalType())) {
            return false;
        }
        return totalStayHours(row) < 6;
    }

    private long totalStayHours(PendingDepositRowDto row) {
        if (row == null || row.getExpectedCheckIn() == null || row.getExpectedCheckOut() == null) {
            return 0;
        }
        return Math.max(0, ChronoUnit.HOURS.between(row.getExpectedCheckIn(), row.getExpectedCheckOut()));
    }

    private long totalStayMinutes(PendingDepositRowDto row, LocalDateTime checkout) {
        if (row == null || row.getExpectedCheckIn() == null || checkout == null) {
            return 0;
        }
        return Math.max(0, java.time.Duration.between(row.getExpectedCheckIn(), checkout).toMinutes());
    }

    private long parseStayExtensionHoursToMinutes(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("Nhập số giờ gia hạn.");
        }
        try {
            BigDecimal hours = new BigDecimal(raw.trim().replace(",", "."));
            if (hours.compareTo(BigDecimal.ZERO) <= 0) {
                throw new IllegalArgumentException("Số giờ gia hạn phải lớn hơn 0.");
            }
            return hours.multiply(BigDecimal.valueOf(60)).setScale(0, RoundingMode.HALF_UP).longValueExact();
        } catch (ArithmeticException | NumberFormatException ex) {
            throw new IllegalArgumentException("Số giờ gia hạn không hợp lệ.");
        }
    }

    private String formatHoursFromMinutes(long minutes) {
        BigDecimal hours = BigDecimal.valueOf(minutes)
                .divide(BigDecimal.valueOf(60), 2, RoundingMode.HALF_UP)
                .stripTrailingZeros();
        return hours.toPlainString();
    }

    private String formatDurationLabel(long minutes) {
        long safe = Math.max(0, minutes);
        long h = safe / 60;
        long m = safe % 60;
        return m == 0 ? h + " giờ" : h + " giờ " + m + " phút";
    }

    private LocalTime parseStayExtensionTime(String raw) {
        LocalTime parsed = parseFlexibleTime(raw, null);
        if (parsed == null) {
            throw new DateTimeParseException("Invalid stay extension time", raw == null ? "" : raw, 0);
        }
        return parsed;
    }

    private LocalDateTime stayExtensionCheckoutFromTime(LocalTime time) {
        if (pendingStayExtensionRow == null || pendingStayExtensionRow.getExpectedCheckOut() == null || time == null) {
            return null;
        }
        LocalDateTime oldOut = pendingStayExtensionRow.getExpectedCheckOut();
        LocalDateTime candidate = LocalDateTime.of(oldOut.toLocalDate(), time);
        if (!candidate.isAfter(oldOut)) {
            candidate = candidate.plusDays(1);
        }
        return candidate;
    }

    private LocalDateTime resolveStayExtensionCheckoutFromUi() {
        String raw = txtStayExtNewCheckout != null ? txtStayExtNewCheckout.getText() : null;
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("Nhập giờ trả mới.");
        }
        LocalDateTime checkout = stayExtensionCheckoutFromTime(parseStayExtensionTime(raw.trim()));
        LocalDateTime oldOut = pendingStayExtensionRow != null ? pendingStayExtensionRow.getExpectedCheckOut() : null;
        if (checkout == null || oldOut == null || !checkout.isAfter(oldOut)) {
            throw new IllegalArgumentException("Giờ trả mới phải sau giờ trả cũ.");
        }
        return checkout;
    }

    private void handleStayExtensionHoursChanged() {
        if (stayExtensionSyncing || pendingStayExtensionRow == null) {
            return;
        }
        try {
            LocalDateTime oldOut = pendingStayExtensionRow.getExpectedCheckOut();
            long minutes = parseStayExtensionHoursToMinutes(txtStayExtHours != null ? txtStayExtHours.getText() : null);
            if (oldOut != null && txtStayExtNewCheckout != null) {
                stayExtensionSyncing = true;
                txtStayExtNewCheckout.setText(oldOut.plusMinutes(minutes).toLocalTime().format(DTF_TIME_UI));
            }
        } catch (IllegalArgumentException ignored) {
            // Preview below will show the validation message.
        } finally {
            stayExtensionSyncing = false;
            refreshStayExtensionPreview();
        }
    }

    private void handleStayExtensionCheckoutChanged() {
        if (stayExtensionSyncing || pendingStayExtensionRow == null) {
            return;
        }
        try {
            LocalDateTime oldOut = pendingStayExtensionRow.getExpectedCheckOut();
            LocalDateTime newOut = resolveStayExtensionCheckoutFromUi();
            long minutes = oldOut != null ? java.time.Duration.between(oldOut, newOut).toMinutes() : 0;
            if (minutes > 0 && txtStayExtHours != null) {
                stayExtensionSyncing = true;
                txtStayExtHours.setText(formatHoursFromMinutes(minutes));
            }
        } catch (RuntimeException ignored) {
            // Preview below will show the validation message.
        } finally {
            stayExtensionSyncing = false;
            refreshStayExtensionPreview();
        }
    }

    private void refreshStayExtensionPreview() {
        if (lblStayExtPreview == null || pendingStayExtensionRow == null) {
            return;
        }
        try {
            LocalDateTime newOut = resolveStayExtensionCheckoutFromUi();
            long addedMinutes = java.time.Duration.between(pendingStayExtensionRow.getExpectedCheckOut(), newOut).toMinutes();
            long totalMinutes = totalStayMinutes(pendingStayExtensionRow, newOut);
            boolean convertsToNight = Boolean.TRUE.equals(pendingStayExtensionRow.getRentalType()) && totalMinutes > 8 * 60L;
            lblStayExtPreview.setStyle("-fx-background-color: #ecfdf5; -fx-background-radius: 12px; -fx-padding: 12 14; -fx-text-fill: #047857; -fx-font-size: 13px;");
            if (convertsToNight) {
                lblStayExtPreview.setText("Gia hạn " + formatDurationLabel(addedMinutes)
                        + " · Tổng thời gian " + formatDurationLabel(totalMinutes)
                        + ". Vượt 8 giờ nên hệ thống sẽ chuyển sang giá đêm, chốt giờ trả 12:00 ngày hôm sau và áp dụng phụ thu nhận sớm nếu có.");
            } else {
                lblStayExtPreview.setText("Gia hạn " + formatDurationLabel(addedMinutes)
                        + " · Tổng thời gian " + formatDurationLabel(totalMinutes)
                        + ". Hệ thống chỉ cập nhật giờ trả dự kiến, chưa chuyển sang giá đêm.");
            }
        } catch (RuntimeException ex) {
            lblStayExtPreview.setStyle("-fx-background-color: #fef2f2; -fx-background-radius: 12px; -fx-padding: 12 14; -fx-text-fill: #dc2626; -fx-font-size: 13px;");
            lblStayExtPreview.setText(ex.getMessage() != null ? ex.getMessage() : "Giờ trả mới không hợp lệ.");
        }
    }

    private void openStayExtensionModal(PendingDepositRowDto row) {
        if (row == null) {
            return;
        }
        if (!"WalkIn".equalsIgnoreCase(row.getBookingType())) {
            ModalUtils.showError("Gia hạn", "Chỉ áp dụng cho khách vãng lai.");
            return;
        }
        if (currentStaffIdOrNull() == null) {
            ModalUtils.showError("Thiếu phiên", "Không xác định được nhân viên đăng nhập.");
            return;
        }
        pendingStayExtensionRow = row;
        LocalDateTime co = row.getExpectedCheckOut();
        stayExtensionSyncing = true;
        try {
            if (lblStayExtContext != null) {
                lblStayExtContext.setText("Mã phiếu: " + nz(row.getReservationId())
                        + "\nMã chi tiết: " + nz(row.getReservationDetailId())
                        + "\nPhòng: " + displayRoomNameForId(row.getRoomId())
                        + "\nLoại thuê: " + (Boolean.TRUE.equals(row.getRentalType()) ? "Theo giờ" : "Theo đêm")
                        + "\nTổng thời gian hiện tại: " + formatDurationLabel(totalStayMinutes(row, co)));
            }
            if (lblStayExtOldCheckout != null) {
                lblStayExtOldCheckout.setText(co != null ? co.toLocalTime().format(DTF_TIME_UI) : "--:--");
            }
            if (txtStayExtHours != null) {
                txtStayExtHours.setText("1");
            }
            if (txtStayExtNewCheckout != null) {
                txtStayExtNewCheckout.setText(co != null ? co.plusHours(1).toLocalTime().format(DTF_TIME_UI) : "");
            }
            if (txtStayExtRemarks != null) {
                txtStayExtRemarks.clear();
            }
        } finally {
            stayExtensionSyncing = false;
        }
        refreshStayExtensionPreview();
        if (overlayStayExtension != null) {
            overlayStayExtension.setManaged(true);
            overlayStayExtension.setVisible(true);
            overlayStayExtension.toFront();
        }
    }

    @FXML
    private void closeStayExtensionModal() {
        pendingStayExtensionRow = null;
        if (overlayStayExtension != null) {
            overlayStayExtension.setVisible(false);
            overlayStayExtension.setManaged(false);
        }
    }

    @FXML
    private void confirmStayExtensionModal() {
        if (pendingStayExtensionRow == null) {
            return;
        }
        String staffId = currentStaffIdOrNull();
        if (staffId == null) {
            ModalUtils.showError("Thiếu phiên", "Không xác định được nhân viên đăng nhập.");
            return;
        }
        LocalDateTime newCo;
        try {
            newCo = resolveStayExtensionCheckoutFromUi();
        } catch (RuntimeException e) {
            ModalUtils.showError("Gia hạn", e.getMessage() != null ? e.getMessage() : "Giờ trả mới không hợp lệ. Vui lòng nhập HH:mm.");
            return;
        }
        String rem = txtStayExtRemarks != null ? txtStayExtRemarks.getText() : null;
        try {
            bookingService.extendWalkInStay(pendingStayExtensionRow.getReservationDetailId(), staffId, newCo, rem);
            ModalUtils.showInfo("Thành công", "Đã lưu phiếu gia hạn và cập nhật phiếu đặt phòng.");
            closeStayExtensionModal();
            reloadData();
        } catch (ServiceException ex) {
            ModalUtils.showError("Gia hạn", ex.getMessage());
        }
    }

    private void performCancelPending(PendingDepositRowDto row) {
        if (row == null) {
            return;
        }
        String staffId = currentStaffIdOrNull();
        if (staffId == null) {
            ModalUtils.showError("Hủy phòng", "Cần đăng nhập tài khoản nhân viên để hủy và ghi phiếu hoàn.");
            return;
        }
        CancellationRefundPreview preview = buildCancellationRefundPreview(row);
        if (!showCancellationRefundDialog(row, preview)) {
            return;
        }
        try {
            bookingService.cancelPendingDetail(row.getReservationDetailId(), staffId);
            ModalUtils.showInfo(
                    "Thành công",
                    "Đã xác nhận phiếu hoàn, hủy chi tiết đặt phòng và chuyển phòng về trống. Nếu có phần cọc giữ lại và toàn bộ phiếu đặt đã hủy, hệ thống lập hóa đơn doanh thu giữ cọc.");
            reloadData();
        } catch (ServiceException ex) {
            ModalUtils.showError("Hủy phòng", ex.getMessage());
        }
    }

    private void performCancelReservation(String reservationId) {
        if (reservationId == null || reservationId.isBlank()) {
            return;
        }
        List<PendingDepositRowDto> pendingLines = loadedRowsCache.stream()
                .filter(r -> reservationId.equalsIgnoreCase(nz(r.getReservationId())))
                .filter(r -> "Pending".equalsIgnoreCase(nz(r.getStatusReservationDetail())))
                .toList();
        if (pendingLines.isEmpty()) {
            ModalUtils.showError("Hủy đặt phòng", "Phiếu đặt phòng này không còn chi tiết nào ở trạng thái chờ nhận phòng.");
            return;
        }
        boolean ok = ModalUtils.showConfirmation(
                "Hủy đặt phòng",
                "Xác nhận hủy toàn bộ " + pendingLines.size() + " phòng còn chờ nhận của phiếu " + reservationId + "?");
        if (!ok) {
            return;
        }
        for (PendingDepositRowDto line : pendingLines) {
            CancellationRefundPreview preview = buildCancellationRefundPreview(line);
            if (!showCancellationRefundDialog(line, preview)) {
                return;
            }
        }
        String staffId = currentStaffIdOrNull();
        if (staffId == null) {
            return;
        }
        try {
            for (PendingDepositRowDto line : pendingLines) {
                bookingService.cancelPendingDetail(line.getReservationDetailId(), staffId);
            }
            ModalUtils.showInfo("Thành công", "Đã hủy toàn bộ các phòng còn chờ nhận của phiếu " + reservationId + ".");
            reloadData();
        } catch (ServiceException ex) {
            ModalUtils.showError("Hủy đặt phòng", ex.getMessage());
            reloadData();
        }
    }

    private CancellationRefundPreview buildCancellationRefundPreview(PendingDepositRowDto row) {
        BigDecimal deposit = row != null && row.getTotalDepositCollected() != null
                ? row.getTotalDepositCollected()
                : BigDecimal.ZERO;
        long hoursBefore = 0;
        if (row != null && row.getExpectedCheckIn() != null) {
            hoursBefore = ChronoUnit.HOURS.between(LocalDateTime.now(), row.getExpectedCheckIn());
        }
        long totalHours = row != null && row.getBookingDate() != null && row.getExpectedCheckIn() != null
                ? ChronoUnit.HOURS.between(row.getBookingDate(), row.getExpectedCheckIn())
                : 0;
        BigDecimal remainingPercent = totalHours > 0
                ? BigDecimal.valueOf(hoursBefore)
                        .multiply(new BigDecimal("100"))
                        .divide(BigDecimal.valueOf(totalHours), 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;
        BigDecimal percent;
        String label;
        if (remainingPercent.compareTo(new BigDecimal("70")) >= 0) {
            percent = new BigDecimal("100");
            label = "Còn ≥ 70% thời gian trước check-in: hoàn 100% tiền cọc";
        } else if (remainingPercent.compareTo(new BigDecimal("30")) >= 0) {
            percent = new BigDecimal("50");
            label = "Còn 30–70% thời gian trước check-in: mất 50% tiền cọc";
        } else {
            percent = BigDecimal.ZERO;
            label = "Còn < 30% thời gian trước check-in: mất 100% tiền cọc";
        }
        BigDecimal refund = deposit.multiply(percent)
                .divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);
        BigDecimal retention = deposit.subtract(refund).setScale(2, RoundingMode.HALF_UP);
        return new CancellationRefundPreview(deposit, percent, refund, retention, hoursBefore, label);
    }

    private boolean showCancellationRefundDialog(PendingDepositRowDto row, CancellationRefundPreview preview) {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Phiếu hoàn tiền");
        dialog.setHeaderText(null);
        ButtonType okType = new ButtonType("Xác nhận hoàn tiền", ButtonBar.ButtonData.OK_DONE);
        ButtonType cancelType = new ButtonType("Đóng", ButtonBar.ButtonData.CANCEL_CLOSE);
        dialog.getDialogPane().getButtonTypes().setAll(okType, cancelType);

        VBox content = new VBox(0);
        content.getStyleClass().add("refund-voucher-root");

        HBox header = new HBox(20);
        header.setAlignment(Pos.CENTER_LEFT);
        header.getStyleClass().add("refund-voucher-header");
        VBox brand = new VBox(4);
        Label brandName = new Label("LEVITIM HOTEL");
        brandName.getStyleClass().add("refund-voucher-brand");
        Label brandSub = new Label("HỆ THỐNG QUẢN LÝ KHÁCH SẠN");
        brandSub.getStyleClass().add("refund-voucher-muted");
        brand.getChildren().addAll(brandName, brandSub);
        Region headerSpacer = new Region();
        HBox.setHgrow(headerSpacer, Priority.ALWAYS);
        VBox titleBox = new VBox(8);
        titleBox.setAlignment(Pos.CENTER_RIGHT);
        Label title = new Label("Phiếu hoàn tiền");
        title.getStyleClass().add("refund-voucher-title");
        Label issuedAt = new Label("Ngày lập: " + LocalDateTime.now().format(DTF_DATETIME_UI));
        issuedAt.getStyleClass().add("refund-voucher-muted");
        Label badge = new Label(preview.policyLabel());
        badge.getStyleClass().add(preview.retentionAmount().compareTo(BigDecimal.ZERO) > 0
                ? "refund-voucher-badge-warning"
                : "refund-voucher-badge-ok");
        titleBox.getChildren().addAll(title, issuedAt, badge);
        header.getChildren().addAll(brand, headerSpacer, titleBox);

        VBox body = new VBox(24);
        body.getStyleClass().add("refund-voucher-body");

        HBox infoGrid = new HBox(44);
        infoGrid.getChildren().addAll(
                buildRefundInfoColumn("THÔNG TIN PHIẾU",
                        "Mã phiếu đặt phòng", nz(row.getReservationId()),
                        "Mã chi tiết đặt phòng", nz(row.getReservationDetailId()),
                        "Trạng thái xử lý", "Chờ xác nhận hoàn tiền"),
                buildRefundInfoColumn("THÔNG TIN KHÁCH HÀNG",
                        "Khách đại diện", nz(row.getRepresentativeGuestName()).isBlank() ? "Chưa có khách đại diện" : nz(row.getRepresentativeGuestName()),
                        "Số điện thoại", nz(row.getRepresentativeGuestPhone()).isBlank() ? "—" : nz(row.getRepresentativeGuestPhone()),
                        "Phòng", displayRoomNameForId(row.getRoomId()),
                        "Loại phòng", resolveRoomTypeNameForAvailableCard(row.getRoomId()))
        );

        VBox detailSection = new VBox(12);
        Label detailTitle = refundSectionTitle("CHI TIẾT ĐẶT PHÒNG");
        VBox table = new VBox(0);
        table.getStyleClass().add("refund-voucher-table");
        table.getChildren().addAll(
                refundTableRow(true, "PHÒNG", "LOẠI PHÒNG", "MÃ CHI TIẾT", "TIỀN CỌC"),
                refundTableRow(false,
                        displayRoomNameForId(row.getRoomId()),
                        resolveRoomTypeNameForAvailableCard(row.getRoomId()),
                        nz(row.getReservationDetailId()),
                        vndFormat.format(preview.deposit()) + "đ")
        );
        detailSection.getChildren().addAll(detailTitle, table);

        HBox stayLine = new HBox(20);
        stayLine.setAlignment(Pos.CENTER_LEFT);
        stayLine.getChildren().addAll(
                refundDateBox(row.getExpectedCheckIn(), "Nhận phòng"),
                new Label("→"),
                refundDateBox(row.getExpectedCheckOut(), "Trả phòng")
        );
        Region staySpacer = new Region();
        HBox.setHgrow(staySpacer, Priority.ALWAYS);
        VBox hoursBox = new VBox(6);
        hoursBox.setAlignment(Pos.CENTER_RIGHT);
        Label hoursCap = new Label("THỜI ĐIỂM HỦY");
        hoursCap.getStyleClass().add("refund-voucher-field-label");
        Label hours = new Label(preview.hoursBeforeCheckIn() + " giờ trước nhận phòng");
        hours.getStyleClass().add("refund-voucher-field-value");
        hoursBox.getChildren().addAll(hoursCap, hours);
        stayLine.getChildren().addAll(staySpacer, hoursBox);

        VBox totals = new VBox(0);
        totals.getStyleClass().add("refund-voucher-total-box");
        totals.getChildren().addAll(
                refundMoneyRow("Tiền cọc đã thu", preview.deposit(), "refund-total-normal"),
                refundMoneyRow("Số tiền hoàn cho khách (" + preview.refundPercent().stripTrailingZeros().toPlainString() + "%)", preview.refundAmount(), "refund-total-refund"),
                refundMoneyRow("Doanh thu giữ cọc", preview.retentionAmount(), "refund-total-retention")
        );

        VBox retentionInvoice = buildCancellationRetentionInvoiceSection(row, preview);

        Label warning = new Label(preview.retentionAmount().compareTo(BigDecimal.ZERO) > 0
                ? "Phiếu này có phần cọc chuyển thành doanh thu. Khi bấm Xác nhận hoàn tiền, hệ thống sẽ lưu phiếu hoàn, lưu hóa đơn doanh thu giữ cọc vào chứng từ, hủy chi tiết đặt phòng và chuyển phòng về trống."
                : "Chỉ sau khi bấm Xác nhận hoàn tiền, hệ thống mới lưu phiếu hoàn, hủy chi tiết đặt phòng và chuyển phòng về trống.");
        warning.setWrapText(true);
        warning.getStyleClass().add("refund-voucher-note");
        body.getChildren().addAll(infoGrid, detailSection, stayLine, totals);
        if (retentionInvoice != null) {
            body.getChildren().add(retentionInvoice);
        }
        body.getChildren().add(warning);
        content.getChildren().addAll(header, body);

        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scroll.setPrefViewportWidth(820);
        scroll.setPrefViewportHeight(620);
        scroll.setMaxHeight(660);
        scroll.getStyleClass().add("refund-voucher-scroll");

        dialog.getDialogPane().setContent(scroll);
        ModalUtils.applyStylesheet(dialog.getDialogPane());
        dialog.getDialogPane().getStyleClass().add("refund-voucher-dialog");
        dialog.getDialogPane().setMinWidth(820);
        dialog.getDialogPane().setPrefWidth(860);
        dialog.setOnShown(e -> {
            Node ok = dialog.getDialogPane().lookupButton(okType);
            if (ok != null) {
                ok.getStyleClass().add("primary-button");
            }
            Node cancel = dialog.getDialogPane().lookupButton(cancelType);
            if (cancel != null) {
                cancel.getStyleClass().add("cancel-button");
            }
        });
        Optional<ButtonType> result = dialog.showAndWait();
        return result.isPresent() && result.get() == okType;
    }

    private VBox buildCancellationRetentionInvoiceSection(PendingDepositRowDto row, CancellationRefundPreview preview) {
        if (preview == null || preview.retentionAmount().compareTo(BigDecimal.ZERO) <= 0) {
            return null;
        }
        VBox section = new VBox(14);
        section.getStyleClass().add("refund-retention-invoice");

        HBox head = new HBox(12);
        head.setAlignment(Pos.CENTER_LEFT);
        VBox text = new VBox(3);
        Label title = refundSectionTitle("HÓA ĐƠN DOANH THU GIỮ CỌC");
        Label subtitle = new Label("Hóa đơn được lập riêng cho phần tiền cọc không hoàn, không cần phương thức thanh toán.");
        subtitle.setWrapText(true);
        subtitle.getStyleClass().add("refund-voucher-muted");
        text.getChildren().addAll(title, subtitle);
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Label amount = new Label(vndFormat.format(preview.retentionAmount()) + "đ");
        amount.getStyleClass().add("refund-invoice-amount");
        head.getChildren().addAll(text, spacer, amount);

        HBox infoGrid = new HBox(44);
        infoGrid.getChildren().addAll(
                buildRefundInfoColumn("THÔNG TIN PHIẾU ĐẶT",
                        "Mã phiếu đặt phòng", nz(row.getReservationId()),
                        "Mã chi tiết đặt phòng", nz(row.getReservationDetailId()),
                        "Khách đại diện", nz(row.getRepresentativeGuestName()).isBlank() ? "—" : nz(row.getRepresentativeGuestName()),
                        "Số điện thoại", nz(row.getRepresentativeGuestPhone()).isBlank() ? "—" : nz(row.getRepresentativeGuestPhone())),
                buildRefundInfoColumn("THÔNG TIN HÓA ĐƠN",
                        "Lý do", "Hủy phòng, chuyển phần cọc không hoàn thành doanh thu",
                        "Thời điểm hủy", preview.hoursBeforeCheckIn() + " giờ trước nhận phòng",
                        "Phòng", displayRoomNameForId(row.getRoomId()),
                        "Loại phòng", resolveRoomTypeNameForAvailableCard(row.getRoomId()))
        );

        VBox total = new VBox(0);
        total.getStyleClass().add("refund-voucher-total-box");
        total.getChildren().add(refundMoneyRow("Số tiền ghi nhận doanh thu", preview.retentionAmount(), "refund-total-retention"));
        section.getChildren().addAll(head, infoGrid, total);
        return section;
    }

    private VBox buildRefundInfoColumn(String title, String... labelValuePairs) {
        VBox column = new VBox(16);
        column.setMinWidth(330);
        HBox.setHgrow(column, Priority.ALWAYS);
        column.getChildren().add(refundSectionTitle(title));
        for (int i = 0; i + 1 < labelValuePairs.length; i += 2) {
            VBox pair = new VBox(4);
            Label label = new Label(labelValuePairs[i]);
            label.getStyleClass().add("refund-voucher-field-label");
            Label value = new Label(labelValuePairs[i + 1]);
            value.setWrapText(true);
            value.getStyleClass().add("refund-voucher-field-value");
            pair.getChildren().addAll(label, value);
            column.getChildren().add(pair);
        }
        return column;
    }

    private Label refundSectionTitle(String text) {
        Label label = new Label(text);
        label.getStyleClass().add("refund-voucher-section-title");
        return label;
    }

    private HBox refundTableRow(boolean header, String room, String roomType, String detailId, String deposit) {
        HBox row = new HBox(16);
        row.getStyleClass().add(header ? "refund-voucher-table-header" : "refund-voucher-table-row");
        row.getChildren().addAll(
                refundTableCell(room, 1.1, header, Pos.CENTER_LEFT),
                refundTableCell(roomType, 1.35, header, Pos.CENTER_LEFT),
                refundTableCell(detailId, 1.15, header, Pos.CENTER_LEFT),
                refundTableCell(deposit, 1, header, Pos.CENTER_RIGHT)
        );
        return row;
    }

    private Label refundTableCell(String text, double widthFactor, boolean header, Pos alignment) {
        Label label = new Label(text != null ? text : "");
        label.setWrapText(true);
        label.setAlignment(alignment);
        label.setPrefWidth(170 * widthFactor);
        label.getStyleClass().add(header ? "refund-voucher-table-head-cell" : "refund-voucher-table-cell");
        return label;
    }

    private VBox refundDateBox(LocalDateTime value, String caption) {
        VBox box = new VBox(6);
        box.setAlignment(Pos.CENTER);
        box.getStyleClass().add("refund-date-card");
        Label date = new Label(value != null ? value.toLocalDate().format(DTF_DATE_UI) : "—");
        date.getStyleClass().add("refund-date-main");
        Label cap = new Label(caption);
        cap.getStyleClass().add("refund-date-caption");
        box.getChildren().addAll(date, cap);
        return box;
    }

    private HBox refundMoneyRow(String labelText, BigDecimal amount, String styleClass) {
        HBox row = new HBox(16);
        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().addAll("refund-money-row", styleClass);
        Label label = new Label(labelText);
        label.getStyleClass().add("refund-money-label");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Label value = new Label(vndFormat.format(amount != null ? amount : BigDecimal.ZERO) + "đ");
        value.getStyleClass().add("refund-money-value");
        row.getChildren().addAll(label, spacer, value);
        return row;
    }

    private String formatDateTime(LocalDateTime value) {
        return value != null ? value.format(DTF_DATETIME_UI) : "—";
    }

    private void performNoShow(PendingDepositRowDto row) {
        if (row == null) {
            return;
        }
        LocalDateTime eligibleAt = noShowEligibleAt(row);
        if (eligibleAt != null && LocalDateTime.now().isBefore(eligibleAt)) {
            ModalUtils.showError("Vắng mặt",
                    "Chưa đủ thời gian chuyển No-show. Chỉ đánh dấu vắng mặt sau "
                            + eligibleAt.format(DTF_DATETIME_UI)
                            + " nếu khách vẫn chưa nhận phòng.");
            return;
        }
        String staffId = currentStaffIdOrNull();
        if (staffId == null) {
            return;
        }
        try {
            bookingService.markNoShowPreBookedDetail(row.getReservationDetailId(), staffId);
            ModalUtils.showInfo("Thành công", "Đã đánh dấu vắng mặt và ghi nhận 100% tiền cọc của phòng này vào hóa đơn doanh thu.");
            reloadData();
        } catch (ServiceException ex) {
            ModalUtils.showError("Vắng mặt", ex.getMessage());
        }
    }

    private LocalDateTime noShowEligibleAt(PendingDepositRowDto row) {
        if (row == null || row.getExpectedCheckIn() == null) {
            return null;
        }
        return row.getExpectedCheckIn().toLocalDate().plusDays(1).atTime(12, 0);
    }

    private void performStartInspection(PendingDepositRowDto row) {
        if (row == null) {
            return;
        }
        String staffId = currentStaffIdOrNull();
        if (staffId == null) {
            ModalUtils.showError("Thiếu phiên", "Không xác định được nhân viên đăng nhập.");
            return;
        }
        try {
            bookingService.startRoomInspection(row.getReservationDetailId(), staffId);
            ModalUtils.showInfo("Thành công", "Đã chuyển sang kiểm tra phòng, ghi nhận thời điểm trả và phụ thu nếu có.");
            reloadData();
        } catch (ServiceException ex) {
            ModalUtils.showError("Kiểm tra phòng", ex.getMessage());
        }
    }

    private void performCompleteCheckout(PendingDepositRowDto row) {
        if (row == null) {
            return;
        }
        try {
            bookingService.completeCheckout(row.getReservationDetailId());
            reloadData();
            if (safePaymentReady(row.getReservationId())) {
                showCheckoutInvoice(row.getReservationId());
            } else {
                ModalUtils.showInfo("Thành công", "Đã trả phòng. Phiếu còn phòng chưa trả nên chưa thể lập hóa đơn thanh toán.");
            }
        } catch (ServiceException ex) {
            ModalUtils.showError("Trả phòng", ex.getMessage());
        }
    }

    private void showDamageSurchargeDialog(PendingDepositRowDto row) {
        if (row == null) {
            return;
        }
        String staffId = currentStaffIdOrNull();
        if (staffId == null) {
            return;
        }
        try {
            List<RoomAsset> assets = bookingService.listCompensatableRoomAssets(row.getRoomId());
            if (assets.isEmpty()) {
                ModalUtils.showInfo("Phụ thu tài sản", "Phòng " + displayRoomNameForRow(row) + " chưa có tài sản đang hoạt động với đơn giá đền bù.");
                return;
            }

            Dialog<List<DamageSurchargeOrderLine>> dialog = new Dialog<>();
            dialog.setTitle("Phụ thu tài sản");
            dialog.setHeaderText(null);

            ButtonType confirmType = new ButtonType("Ghi phụ thu", ButtonBar.ButtonData.OK_DONE);
            dialog.getDialogPane().getButtonTypes().addAll(confirmType, ButtonType.CANCEL);
            dialog.getDialogPane().setPrefWidth(820);
            dialog.getDialogPane().setPrefHeight(660);

            VBox root = new VBox(16);
            root.setStyle("-fx-background-color: #ffffff; -fx-padding: 18;");

            VBox info = new VBox(10);
            info.setStyle("-fx-background-color: #f8fafc; -fx-border-color: #e2e8f0; -fx-border-radius: 14; -fx-background-radius: 14; -fx-padding: 14 16;");
            Label title = new Label("THÔNG TIN CHI TIẾT PHIẾU ĐẶT PHÒNG");
            title.setStyle("-fx-text-fill: #526dff; -fx-font-size: 14px; -fx-font-weight: 900;");
            GridPane infoGrid = new GridPane();
            infoGrid.setHgap(18);
            infoGrid.setVgap(8);
            infoGrid.add(damageInfoCell("Mã chi tiết", nz(row.getReservationDetailId())), 0, 0);
            infoGrid.add(damageInfoCell("Phòng", displayRoomNameForRow(row)), 1, 0);
            infoGrid.add(damageInfoCell("Khách", nz(row.getRepresentativeGuestName())), 0, 1);
            infoGrid.add(damageInfoCell("Trạng thái", mapReservationStatusVi(row.getStatusReservationDetail())), 1, 1);
            infoGrid.add(damageInfoCell("Nhận", formatDateTimeOrDash(row.getExpectedCheckIn())), 0, 2);
            infoGrid.add(damageInfoCell("Trả", formatDateTimeOrDash(row.getExpectedCheckOut())), 1, 2);
            info.getChildren().addAll(title, infoGrid);

            HBox content = new HBox(14);
            content.setAlignment(Pos.TOP_LEFT);
            VBox assetList = new VBox(10);
            assetList.setPrefWidth(400);
            assetList.setMaxWidth(Double.MAX_VALUE);
            Label assetTitle = new Label("Tài sản của phòng");
            assetTitle.setStyle("-fx-text-fill: #0f172a; -fx-font-size: 13px; -fx-font-weight: 900;");
            VBox assetRows = new VBox(8);
            ScrollPane assetScroll = new ScrollPane(assetRows);
            assetScroll.setFitToWidth(true);
            assetScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
            assetScroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
            assetScroll.setPrefHeight(360);
            assetScroll.setStyle("-fx-background-color: transparent; -fx-border-color: transparent;");
            assetList.getChildren().addAll(assetTitle, assetScroll);

            VBox selectedPanel = new VBox(10);
            selectedPanel.setPrefWidth(340);
            selectedPanel.setMaxWidth(Double.MAX_VALUE);
            Label selectedTitle = new Label("Tài sản đã chọn");
            selectedTitle.setStyle("-fx-text-fill: #0f172a; -fx-font-size: 13px; -fx-font-weight: 900;");
            VBox selectedRows = new VBox(8);
            selectedRows.setStyle("-fx-background-color: #f8fafc; -fx-border-color: #e2e8f0; -fx-border-radius: 14; -fx-background-radius: 14; -fx-padding: 12;");
            Label totalLabel = new Label("Tổng phụ thu: 0đ");
            totalLabel.setStyle("-fx-text-fill: #ef4444; -fx-font-size: 15px; -fx-font-weight: 900;");
            selectedPanel.getChildren().addAll(selectedTitle, selectedRows, totalLabel);
            HBox.setHgrow(assetList, Priority.ALWAYS);
            HBox.setHgrow(selectedPanel, Priority.ALWAYS);
            content.getChildren().addAll(assetList, selectedPanel);

            Map<String, Integer> selected = new HashMap<>();
            for (RoomAsset asset : assets) {
                assetRows.getChildren().add(createDamageAssetOption(asset, selected, selectedRows, totalLabel, assets));
            }
            rebuildSelectedDamageAssets(selected, selectedRows, totalLabel, assets);

            root.getChildren().addAll(info, content);
            dialog.getDialogPane().setContent(root);
            dialog.setResultConverter(type -> {
                if (type != confirmType) {
                    return null;
                }
                return selected.entrySet().stream()
                        .filter(e -> e.getValue() != null && e.getValue() > 0)
                        .map(e -> new DamageSurchargeOrderLine(e.getKey(), e.getValue()))
                        .toList();
            });

            Optional<List<DamageSurchargeOrderLine>> raw = dialog.showAndWait();
            if (raw.isEmpty()) {
                return;
            }
            List<DamageSurchargeOrderLine> lines = raw.get();
            if (lines.isEmpty()) {
                ModalUtils.showError("Phụ thu tài sản", "Chưa chọn tài sản hư hại.");
                return;
            }
            bookingService.recordDamageSurcharge(
                    row.getReservationDetailId(),
                    staffId,
                    lines,
                    "Phụ thu tài sản phòng " + row.getRoomId());
            ModalUtils.showInfo("Phụ thu tài sản", "Đã ghi phụ thu tài sản hư hại cho chi tiết " + row.getReservationDetailId() + ".");
            reloadData();
        } catch (ServiceException | IllegalArgumentException ex) {
            ModalUtils.showError("Phụ thu tài sản", ex.getMessage());
        }
    }

    private Node damageInfoCell(String label, String value) {
        VBox box = new VBox(2);
        box.setMinWidth(260);
        Label l = new Label(label);
        l.setStyle("-fx-text-fill: #94a3b8; -fx-font-size: 11px; -fx-font-weight: 800;");
        Label v = new Label(value == null || value.isBlank() ? "—" : value);
        v.setWrapText(true);
        v.setStyle("-fx-text-fill: #0f172a; -fx-font-size: 13px; -fx-font-weight: 800;");
        box.getChildren().addAll(l, v);
        return box;
    }

    private Node createDamageAssetOption(RoomAsset asset,
                                         Map<String, Integer> selected,
                                         VBox selectedRows,
                                         Label totalLabel,
                                         List<RoomAsset> allAssets) {
        HBox row = new HBox(10);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setStyle("-fx-background-color: #ffffff; -fx-border-color: #e2e8f0; -fx-border-radius: 12; -fx-background-radius: 12; -fx-padding: 10 12;");
        VBox text = new VBox(3);
        Label name = new Label(nz(asset.getAssetName()));
        name.setWrapText(true);
        name.setStyle("-fx-text-fill: #0f172a; -fx-font-size: 13px; -fx-font-weight: 900;");
        BigDecimal unit = asset.getCompensationPrice() != null ? asset.getCompensationPrice() : BigDecimal.ZERO;
        Label meta = new Label(nz(asset.getAssetId()) + " • " + vndFormat.format(unit) + "đ");
        meta.setStyle("-fx-text-fill: #64748b; -fx-font-size: 11px; -fx-font-weight: 700;");
        text.getChildren().addAll(name, meta);
        HBox.setHgrow(text, Priority.ALWAYS);

        Spinner<Integer> qty = new Spinner<>(new SpinnerValueFactory.IntegerSpinnerValueFactory(0, 99, 0));
        qty.setEditable(true);
        qty.setPrefWidth(72);
        qty.valueProperty().addListener((obs, oldValue, newValue) -> {
            int n = newValue != null ? Math.max(0, newValue) : 0;
            if (n > 0) {
                selected.put(asset.getAssetId(), n);
            } else {
                selected.remove(asset.getAssetId());
            }
            rebuildSelectedDamageAssets(selected, selectedRows, totalLabel, allAssets);
        });
        row.getChildren().addAll(text, qty);
        return row;
    }

    private void rebuildSelectedDamageAssets(Map<String, Integer> selected,
                                             VBox selectedRows,
                                             Label totalLabel,
                                             List<RoomAsset> allAssets) {
        selectedRows.getChildren().clear();
        BigDecimal total = BigDecimal.ZERO;
        if (selected.isEmpty()) {
            Label empty = new Label("Chưa chọn tài sản.");
            empty.setStyle("-fx-text-fill: #94a3b8; -fx-font-size: 12px; -fx-font-weight: 700;");
            selectedRows.getChildren().add(empty);
        } else {
            for (RoomAsset asset : allAssets) {
                Integer qty = selected.get(asset.getAssetId());
                if (qty == null || qty <= 0) {
                    continue;
                }
                BigDecimal unit = asset.getCompensationPrice() != null ? asset.getCompensationPrice() : BigDecimal.ZERO;
                BigDecimal lineTotal = unit.multiply(BigDecimal.valueOf(qty));
                total = total.add(lineTotal);
                HBox row = new HBox(8);
                row.setAlignment(Pos.CENTER_LEFT);
                Label name = new Label(nz(asset.getAssetName()) + " x" + qty);
                name.setWrapText(true);
                name.setStyle("-fx-text-fill: #0f172a; -fx-font-size: 12px; -fx-font-weight: 800;");
                HBox.setHgrow(name, Priority.ALWAYS);
                Label amount = new Label(vndFormat.format(lineTotal) + "đ");
                amount.setStyle("-fx-text-fill: #0f172a; -fx-font-size: 12px; -fx-font-weight: 900;");
                row.getChildren().addAll(name, amount);
                selectedRows.getChildren().add(row);
            }
        }
        totalLabel.setText("Tổng phụ thu: " + vndFormat.format(total) + "đ");
    }

    private List<DamageSurchargeOrderLine> parseDamageSurchargeLines(String raw) {
        List<DamageSurchargeOrderLine> lines = new ArrayList<>();
        for (String part : raw.split("[\\r\\n,;]+")) {
            String token = part.trim();
            if (token.isBlank()) {
                continue;
            }
            String[] pieces = token.split("[:=xX]", 2);
            if (pieces.length != 2 || pieces[0].trim().isBlank()) {
                throw new IllegalArgumentException("Sai định dạng dòng: " + token + ". Dùng assetId=số lượng.");
            }
            int qty;
            try {
                qty = Integer.parseInt(pieces[1].trim());
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("Số lượng không hợp lệ ở dòng: " + token);
            }
            if (qty < 1) {
                throw new IllegalArgumentException("Số lượng phải >= 1 ở dòng: " + token);
            }
            lines.add(new DamageSurchargeOrderLine(pieces[0].trim(), qty));
        }
        if (lines.isEmpty()) {
            throw new IllegalArgumentException("Chưa nhập dòng phụ thu nào.");
        }
        return lines;
    }

    private void performIssueInvoice(PendingDepositRowDto row) {
        if (row == null) {
            return;
        }
        showCheckoutInvoice(row.getReservationId());
    }

    private void rebuildNewBookingModalCustomerTabs(boolean walkinOnly) {
        modalWalkinMode = walkinOnly;
        if (tabCustomerType == null || tabModalPreBooked == null || tabModalWalkin == null) {
            return;
        }
        // Không clear tabs để tránh UI bị mất text/tiêu đề khi chỉ còn 1 tab.
        if (tabCustomerType.getTabs().isEmpty()) {
            tabCustomerType.getTabs().addAll(tabModalPreBooked, tabModalWalkin);
        } else {
            if (!tabCustomerType.getTabs().contains(tabModalPreBooked)) {
                tabCustomerType.getTabs().add(tabModalPreBooked);
            }
            if (!tabCustomerType.getTabs().contains(tabModalWalkin)) {
                tabCustomerType.getTabs().add(tabModalWalkin);
            }
        }

        // Vẫn hiển thị cả 2 tab, nhưng khóa tab không dùng để logic isModalWalkinSelected ổn định.
        tabModalPreBooked.setDisable(walkinOnly);
        tabModalWalkin.setDisable(!walkinOnly);

        if (walkinOnly) {
            tabCustomerType.getSelectionModel().select(tabModalWalkin);
        } else {
            tabCustomerType.getSelectionModel().select(tabModalPreBooked);
        }
    }

    private boolean isModalWalkinSelected() {
        if (tabCustomerType == null || tabModalWalkin == null) {
            return modalWalkinMode;
        }
        Tab sel = tabCustomerType.getSelectionModel().getSelectedItem();
        return sel == tabModalWalkin || modalWalkinMode;
    }

    /** Cuộn tới khối kết quả tra cứu khách (nằm dưới chọn phòng trong ScrollPane). */
    private void scrollNewBookingModalToCustomerSection() {
        if (scrollNewBookingModal == null || paneModalGuestSection == null) {
            return;
        }
        Platform.runLater(() -> {
            Node content = scrollNewBookingModal.getContent();
            if (!(content instanceof Parent contentParent)) {
                return;
            }
            contentParent.applyCss();
            contentParent.layout();
            Bounds inScene = paneModalGuestSection.localToScene(paneModalGuestSection.getBoundsInLocal());
            Bounds inContent = contentParent.sceneToLocal(inScene);
            double yTop = inContent.getMinY();
            double contentH = contentParent.getBoundsInLocal().getHeight();
            double viewH = scrollNewBookingModal.getViewportBounds().getHeight();
            double maxScroll = contentH - viewH;
            if (maxScroll <= 1) {
                return;
            }
            double v = (yTop - 20) / maxScroll;
            scrollNewBookingModal.setVvalue(Math.max(0, Math.min(1, v)));
        });
    }

    private void setupPrebookDatePickers() {
        if (dpPrebookCheckinDate != null) {
            dpPrebookCheckinDate.setDayCellFactory(picker -> new DateCell() {
                @Override
                public void updateItem(LocalDate item, boolean empty) {
                    super.updateItem(item, empty);
                    setDisable(empty || item == null || item.isBefore(minPrebookCheckinDate()));
                }
            });
            dpPrebookCheckinDate.valueProperty().addListener((obs, oldValue, newValue) -> {
                if (prebookDateSyncing || newValue == null) {
                    return;
                }
                LocalDate normalized = newValue.isBefore(minPrebookCheckinDate()) ? minPrebookCheckinDate() : newValue;
                applyPrebookPickerDate(dpPrebookCheckinDate, txtCheckinTime, normalized, LocalTime.of(14, 0));
                LocalDate checkoutMin = normalized.plusDays(1);
                LocalDate currentCheckout = readDateFromText(txtCheckoutTime);
                if (currentCheckout == null || currentCheckout.isBefore(checkoutMin)) {
                    applyPrebookPickerDate(dpPrebookCheckoutDate, txtCheckoutTime, checkoutMin, LocalTime.of(12, 0));
                }
            });
        }
        if (dpPrebookCheckoutDate != null) {
            dpPrebookCheckoutDate.setDayCellFactory(picker -> new DateCell() {
                @Override
                public void updateItem(LocalDate item, boolean empty) {
                    super.updateItem(item, empty);
                    setDisable(empty || item == null || !item.isAfter(minPrebookCheckoutDate()));
                }
            });
            dpPrebookCheckoutDate.valueProperty().addListener((obs, oldValue, newValue) -> {
                if (prebookDateSyncing || newValue == null) {
                    return;
                }
                LocalDate min = minPrebookCheckoutDate().plusDays(1);
                LocalDate normalized = newValue.isBefore(min) ? min : newValue;
                applyPrebookPickerDate(dpPrebookCheckoutDate, txtCheckoutTime, normalized, LocalTime.of(12, 0));
            });
        }
    }

    private void applyPrebookPickerDate(DatePicker picker, TextField target, LocalDate date, LocalTime fallbackTime) {
        if (date == null || target == null) {
            return;
        }
        prebookDateSyncing = true;
        try {
            LocalTime time = readTimeFromText(target, fallbackTime);
            target.setText(LocalDateTime.of(date, time).format(DTF_DATETIME_UI));
            if (picker != null) {
                picker.setValue(date);
            }
        } finally {
            prebookDateSyncing = false;
        }
        refreshModalPriceSummary();
    }

    private void syncPrebookDatePickersFromText() {
        if (prebookDateSyncing) {
            return;
        }
        prebookDateSyncing = true;
        try {
            LocalDate checkin = readDateFromText(txtCheckinTime);
            LocalDate checkout = readDateFromText(txtCheckoutTime);
            if (dpPrebookCheckinDate != null && checkin != null) {
                dpPrebookCheckinDate.setValue(checkin);
            }
            if (dpPrebookCheckoutDate != null && checkout != null) {
                dpPrebookCheckoutDate.setValue(checkout);
            }
        } finally {
            prebookDateSyncing = false;
        }
    }

    private LocalDate readDateFromText(TextField field) {
        if (field == null || field.getText() == null || field.getText().isBlank()) {
            return null;
        }
        try {
            return LocalDateTime.parse(field.getText().trim(), DTF_DATETIME_UI).toLocalDate();
        } catch (RuntimeException ignored) {
            return null;
        }
    }

    private LocalTime readTimeFromText(TextField field, LocalTime fallback) {
        if (field == null || field.getText() == null || field.getText().isBlank()) {
            return fallback;
        }
        try {
            return LocalDateTime.parse(field.getText().trim(), DTF_DATETIME_UI).toLocalTime();
        } catch (RuntimeException ignored) {
            return fallback;
        }
    }

    private LocalDate minPrebookCheckinDate() {
        return LocalDate.now().plusDays(1);
    }

    private LocalDate minPrebookCheckoutDate() {
        LocalDate checkin = readDateFromText(txtCheckinTime);
        return checkin != null ? checkin : minPrebookCheckinDate();
    }

    /** Gọi từ menu Walk-in cũ (nếu có); mở modal mẫu main_mau, tab vãng lai, gợi ý phòng. */
    private void performWalkInBook(String roomId) {
        openNextBookingModalAsWalkInOnly = true;
        showNewBookingModal(null);
        updateModalTabDependentUi();
        handleSearchAvailableRooms(null);
        if (roomId != null && !roomId.isBlank()) {
            String rid = roomId.trim();
            if (!modalSelectedRoomIds.contains(rid)) {
                modalSelectedRoomIds.add(rid);
            }
            refreshAvailableRoomTilesHighlight();
            updateSelectedRoomCountLabel();
        }
    }

    @FXML
    public void showNewBookingModal(ActionEvent event) {
        if (overlayNewBooking == null) {
            return;
        }
        attachBookingFormModal();
        prepareNewBookingForm(false);
        overlayNewBooking.setManaged(true);
        overlayNewBooking.setVisible(true);
        overlayNewBooking.toFront();
    }

    private void prepareNewBookingForm(boolean forceWalkInOnly) {
        // Nếu user đang đứng ở tab "Khách vãng lai" ngoài main và bấm "+ Đặt phòng"
        // thì mặc định mở modal theo walk-in (đúng với UI đang xem).
        boolean openWalkIn = forceWalkInOnly || openNextBookingModalAsWalkInOnly || "walkin".equals(currentBookingSection);
        openNextBookingModalAsWalkInOnly = false;
        if (openWalkIn) {
            openNextBookingModalAsWalkInOnly = false;
            rebuildNewBookingModalCustomerTabs(true);
        } else {
            rebuildNewBookingModalCustomerTabs(false);
        }
        if (lblNewBookingTitle != null) {
            lblNewBookingTitle.setText(openWalkIn ? "PHIẾU NHẬN PHÒNG KHÁCH VÃNG LAI" : "ĐẶT PHÒNG MỚI");
        }
        if (lblNewBookingSubtitle != null) {
            lblNewBookingSubtitle.setText(openWalkIn
                    ? "Lập phiếu nhận phòng và ghi nhận đang ở cho các phòng đã chọn"
                    : "Hệ thống quản lý đặt phòng thông minh");
        }
        modalSelectedGuest = null;
        modalSelectedRoomIds.clear();
        updateSelectedRoomCountLabel();
        if (fpAvailableRooms != null) {
            fpAvailableRooms.getChildren().clear();
        }
        draftReservationId = BookingIds.prefixed("RSV");
        if (txtMaDatPhong != null) {
            txtMaDatPhong.setText(draftReservationId);
        }
        if (txtBookingDate != null) {
            txtBookingDate.setText(LocalDate.now().format(DTF_DATE_UI));
        }
        LocalDateTime defIn = minPrebookCheckinDate().atTime(14, 0);
        LocalDateTime defOut = minPrebookCheckinDate().plusDays(1).atTime(12, 0);
        if (txtCheckinTime != null) {
            txtCheckinTime.setText(defIn.format(DTF_DATETIME_UI));
        }
        if (txtCheckoutTime != null) {
            txtCheckoutTime.setText(defOut.format(DTF_DATETIME_UI));
        }
        if (dpPrebookCheckinDate != null) {
            dpPrebookCheckinDate.setValue(defIn.toLocalDate());
        }
        if (dpPrebookCheckoutDate != null) {
            dpPrebookCheckoutDate.setValue(defOut.toLocalDate());
        }
        if (dpWalkinDate != null) {
            dpWalkinDate.setValue(LocalDate.now());
        }
        if (txtWalkinCheckinHour != null) {
            txtWalkinCheckinHour.setText(LocalTime.now().truncatedTo(ChronoUnit.MINUTES).format(DateTimeFormatter.ofPattern("HH:mm")));
        }
        if (txtWalkinDurationHours != null) {
            txtWalkinDurationHours.setText(isWalkinHourlySelected() ? "2" : "12");
        }
        recalcWalkinCheckoutPreview();
        updateModalTabDependentUi();
        if (txtAdults != null) {
            txtAdults.setText("2");
        }
        if (txtChildren != null) {
            txtChildren.setText("0");
        }
        if (txtNote != null) {
            txtNote.clear();
        }
        if (txtSearchPhone != null) {
            txtSearchPhone.clear();
        }
        clearModalGuestRows();
        if (lblSearchStatus != null) {
            lblSearchStatus.setText("Tra cứu hoặc «Thêm mới KH» để thêm khách; chọn đúng một đại diện.");
        }
        refreshModalPriceSummary();
    }

    @FXML
    public void closeNewBookingModal() {
        if ("create".equals(currentBookingSection)) {
            prepareNewBookingForm(false);
            return;
        }
        if (overlayNewBooking != null) {
            overlayNewBooking.setVisible(false);
            overlayNewBooking.setManaged(false);
        }
    }

    @FXML
    public void confirmNewBooking(ActionEvent event) {
        String staffId = currentStaffIdOrNull();
        if (staffId == null) {
            return;
        }
        if (modalSelectedRoomIds.isEmpty()) {
            ModalUtils.showError("Thiếu dữ liệu", "Chọn ít nhất một phòng (Tìm phòng trống rồi bấm vào thẻ phòng).");
            return;
        }
        boolean walkinTab = isModalWalkinSelected();
        String bookingType = walkinTab ? "WalkIn" : "PreBooked";
        boolean hourlyWalkin = walkinTab && isWalkinHourlySelected();
        LocalDateTime in;
        LocalDateTime out;
        try {
            if (!walkinTab && (txtCheckinTime == null || txtCheckoutTime == null)) {
                ModalUtils.showError("Thiếu dữ liệu", "Nhập ngày giờ nhận / trả dự kiến.");
                return;
            }
            LocalDateTime[] win = resolveStayWindowFromModal(walkinTab);
            in = win[0];
            out = win[1];
        } catch (DateTimeParseException | IllegalArgumentException | NullPointerException ex) {
            ModalUtils.showError("Thời gian", "Ngày giờ nhận/trả không hợp lệ. Ngày nhận phải từ ngày mai trở đi, ngày trả phải sau ngày nhận (định dạng dd/MM/yyyy HH:mm).");
            return;
        }
        int adults = 2;
        try {
            if (txtAdults != null && !txtAdults.getText().isBlank()) {
                adults = Math.max(1, Integer.parseInt(txtAdults.getText().trim()));
            }
        } catch (NumberFormatException ignored) {
            adults = 2;
        }
        String remarks = txtNote != null ? txtNote.getText() : null;
        int children = parseModalChildrenCount();
        String guestErr = validateGuestRowsForBooking();
        if (guestErr != null) {
            ModalUtils.showError("Danh sách khách", guestErr);
            return;
        }
        try {
            String reservationIdToSave = resolveDraftReservationId();
            String rid = bookingService.createReservationMultiRoom(
                    reservationIdToSave,
                    staffId,
                    bookingType,
                    new ArrayList<>(modalSelectedRoomIds),
                    in,
                    out,
                    remarks,
                    adults,
                    hourlyWalkin);
            persistReservationGuestDetails(rid, bookingType);
            refreshLeaderGuestForReceipt();
            if ("PreBooked".equals(bookingType)) {
                BookingStayEstimate est = bookingService.estimateStayForRooms(
                        new ArrayList<>(modalSelectedRoomIds),
                        in,
                        out,
                        false,
                        true,
                        1);
                if (est.depositRecommended() == null || est.depositRecommended().compareTo(BigDecimal.ZERO) <= 0) {
                    ModalUtils.showInfo("Thành công", "Đã tạo phiếu đặt trước. Mã: " + rid);
                    closeNewBookingModal();
                    reloadData();
                    return;
                }
                try {
                    pendingDepositSplits.clear();
                    pendingDepositSplits.addAll(buildPendingDepositSplits(rid, est));
                } catch (ServiceException ex) {
                    ModalUtils.showError("Phiếu thu cọc", ex.getMessage());
                    closeNewBookingModal();
                    reloadData();
                    return;
                }
                pendingDepositTotal = est.depositRecommended();
                pendingDepositReservationId = rid;
                Guest repSnap = snapshotRepresentativeGuest();
                List<String> roomsSnap = new ArrayList<>(modalSelectedRoomIds);
                closeNewBookingModal();
                populateDepositReceiptUi(est, rid, in, out, adults, children, repSnap, roomsSnap);
                if (overlayReceiptModal != null) {
                    overlayReceiptModal.setVisible(true);
                    overlayReceiptModal.toFront();
                    overlayReceiptModal.applyCss();
                    overlayReceiptModal.layout();
                }
                Platform.runLater(this::reloadData);
            } else {
                // Walk-in không thu cọc/không thu trước tiền phòng; chỉ thanh toán lúc trả phòng.
                clearPendingDepositState();
                ModalUtils.showInfo("Thành công", "Đã tạo phiếu Walk-in. Mã: " + rid + ". Khách vãng lai sẽ thanh toán khi trả phòng.");
                closeNewBookingModal();
                reloadData();
            }
        } catch (ServiceException ex) {
            ModalUtils.showError("Tạo phiếu", ex.getMessage());
        }
    }

    private String resolveDraftReservationId() {
        String value = txtMaDatPhong != null ? txtMaDatPhong.getText() : draftReservationId;
        if (value == null || value.isBlank()) {
            value = BookingIds.prefixed("RSV");
        }
        draftReservationId = value.trim();
        if (txtMaDatPhong != null) {
            txtMaDatPhong.setText(draftReservationId);
        }
        return draftReservationId;
    }

    private int parseModalChildrenCount() {
        try {
            if (txtChildren != null && !txtChildren.getText().isBlank()) {
                return Math.max(0, Integer.parseInt(txtChildren.getText().trim()));
            }
        } catch (NumberFormatException ignored) {
        }
        return 0;
    }

    private List<PendingDepositSplit> buildPendingDepositSplits(String reservationId, BookingStayEstimate est) {
        if (est.lines().size() != modalSelectedRoomIds.size()) {
            throw new ServiceException("Lệch số phòng giữa ước tính và lựa chọn.");
        }
        List<PendingDepositRowDto> rows = bookingService.getPendingDepositRows().stream()
                .filter(r -> reservationId.equals(r.getReservationId()))
                .toList();
        Map<String, PendingDepositRowDto> byRoom = new HashMap<>();
        for (PendingDepositRowDto r : rows) {
            byRoom.put(r.getRoomId(), r);
        }
        int n = modalSelectedRoomIds.size();
        BigDecimal totalDep = est.depositRecommended();
        List<BigDecimal> amounts = new ArrayList<>();
        BigDecimal acc = BigDecimal.ZERO;
        for (int i = 0; i < n; i++) {
            if (i < n - 1) {
                BigDecimal half = est.lines().get(i).lineTotal().divide(BigDecimal.valueOf(2), 0, RoundingMode.DOWN);
                amounts.add(half);
                acc = acc.add(half);
            } else {
                amounts.add(totalDep.subtract(acc));
            }
        }
        List<PendingDepositSplit> splits = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            String roomId = modalSelectedRoomIds.get(i);
            PendingDepositRowDto row = byRoom.get(roomId);
            if (row == null) {
                throw new ServiceException("Không tìm thấy chi tiết phiếu cho phòng " + roomId + ".");
            }
            String receiptId = BookingIds.prefixed("DR");
            if (receiptId.length() > 20) {
                receiptId = receiptId.substring(0, 20);
            }
            splits.add(new PendingDepositSplit(receiptId, row.getReservationDetailId(), amounts.get(i)));
        }
        return splits;
    }

    private void populateDepositReceiptUi(BookingStayEstimate est,
                                          String reservationId,
                                          LocalDateTime in,
                                          LocalDateTime out,
                                          int adults,
                                          int children,
                                          Guest representativeSnap,
                                          List<String> roomIdsSnap) {
        LocalDateTime now = LocalDateTime.now();
        UserAccount u = SessionManager.getInstance().getCurrentUser();
        String staffId = currentStaffIdForDisplayOrNull();
        Staff staffRow = null;
        if (staffId != null && !staffId.isBlank()) {
            try {
                staffRow = adminService.findStaffById(staffId.trim());
            } catch (ServiceException ignored) {
            }
        }
        String staffLabel;
        if (staffRow != null && staffRow.getFullName() != null && !staffRow.getFullName().isBlank()) {
            staffLabel = staffRow.getFullName().trim();
        } else {
            staffLabel = resolveStaffDisplayName(null, u);
        }
        Guest rep = enrichGuestFromDatabase(representativeSnap);
        int roomCount = roomIdsSnap != null ? roomIdsSnap.size() : 0;

        if (lblReceiptBannerCode != null) {
            lblReceiptBannerCode.setText("Phiếu thu cọc");
        }
        if (lblReceiptBannerSub != null) {
            lblReceiptBannerSub.setText("Ngày lập: " + now.format(DTF_DATETIME_UI));
        }
        if (lblWaitStatus != null) {
            lblWaitStatus.setText("Chờ thanh toán cọc (50%)");
        }
        if (lblReceiptPhieuThu != null) {
            lblReceiptPhieuThu.setStyle("-fx-font-size: 14px;");
            lblReceiptPhieuThu.setText("— (phiếu thu tổng chỉ hiển thị trên GUI)");
            applyReceiptValueStyle(lblReceiptPhieuThu);
        }
        if (lblReceiptMaDP != null) {
            lblReceiptMaDP.setText(reservationId != null ? reservationId : "—");
            applyReceiptValueStyle(lblReceiptMaDP);
        }
        if (lblReceiptNhanVien != null) {
            lblReceiptNhanVien.setText(staffLabel);
            applyReceiptValueStyle(lblReceiptNhanVien);
        }
        if (lblReceiptNgayTT != null) {
            lblReceiptNgayTT.setText(now.format(DTF_DATETIME_UI));
            applyReceiptValueStyle(lblReceiptNgayTT);
        }
        if (lblReceiptTenKH != null) {
            lblReceiptTenKH.setText(rep != null && !nz(rep.getFullName()).isBlank() ? rep.getFullName().trim() : "—");
            applyReceiptValueStyle(lblReceiptTenKH);
        }
        if (lblReceiptCCCD != null) {
            lblReceiptCCCD.setText(rep != null && !nz(rep.getIdentityCard()).isBlank() ? rep.getIdentityCard().trim() : "—");
            applyReceiptValueStyle(lblReceiptCCCD);
        }
        if (lblReceiptSDT != null) {
            String phone = rep != null && rep.getPhone() != null ? rep.getPhone().trim() : "";
            if (phone.isBlank() && txtSearchPhone != null) {
                phone = txtSearchPhone.getText() != null ? txtSearchPhone.getText().trim() : "";
            }
            lblReceiptSDT.setText(!phone.isBlank() ? phone : "—");
            applyReceiptValueStyle(lblReceiptSDT);
        }
        if (lblReceiptEmail != null) {
            String email = rep != null && rep.getEmail() != null ? rep.getEmail().trim() : "";
            lblReceiptEmail.setText(!email.isBlank() ? email : "—");
            applyReceiptValueStyle(lblReceiptEmail);
        }
        if (lblReceiptQuocTich != null) {
            String nat = rep != null ? nz(rep.getNationality()) : "";
            lblReceiptQuocTich.setText(!nat.isBlank() ? nat : "—");
            applyReceiptValueStyle(lblReceiptQuocTich);
        }
        if (lblReceiptDiaChi != null) {
            String addr = rep != null ? nz(rep.getGuestAddress()) : "";
            lblReceiptDiaChi.setText(!addr.isBlank() ? addr : "—");
            applyReceiptValueStyle(lblReceiptDiaChi);
        }
        if (lblReceiptGuestId != null) {
            String gid = rep != null ? nz(rep.getGuestId()) : "";
            lblReceiptGuestId.setText(!gid.isBlank() ? gid : "—");
            applyReceiptValueStyle(lblReceiptGuestId);
        }
        if (lblReceiptStaffId != null) {
            lblReceiptStaffId.setText(staffId != null ? staffId : "—");
            applyReceiptValueStyle(lblReceiptStaffId);
        }
        populateReceiptRoomTable(est, roomIdsSnap);
        if (lblReceiptNgayNhan != null) {
            lblReceiptNgayNhan.setText(in.toLocalDate().format(DTF_DATE_UI));
            applyReceiptValueStyle(lblReceiptNgayNhan);
        }
        if (lblReceiptNgayTra != null) {
            lblReceiptNgayTra.setText(out.toLocalDate().format(DTF_DATE_UI));
            applyReceiptValueStyle(lblReceiptNgayTra);
        }
        if (lblReceiptDem != null) {
            lblReceiptDem.setText(est.unitCount() + " " + est.unitLabelVi());
            applyReceiptValueStyle(lblReceiptDem);
        }
        if (lblReceiptKhach != null) {
            lblReceiptKhach.setText(adults + " người lớn" + (children > 0 ? ", " + children + " trẻ em" : ""));
            applyReceiptValueStyle(lblReceiptKhach);
        }
        if (lblReceiptTienPhongDesc != null) {
            lblReceiptTienPhongDesc.setText(roomCount > 1
                    ? "Tiền phòng (" + roomCount + " phòng)"
                    : "Tiền phòng");
        }
        if (boxReceiptTotalRow != null) {
            boxReceiptTotalRow.setVisible(true);
            boxReceiptTotalRow.setManaged(true);
        }
        if (lblReceiptCocDesc != null) {
            lblReceiptCocDesc.setText("Tiền cọc thu (50% tổng): ");
        }
        if (lblReceiptTienPhong != null) {
            lblReceiptTienPhong.setText(vndFormat.format(est.subtotal()) + "đ");
            applyReceiptValueStyle(lblReceiptTienPhong);
        }
        if (lblReceiptTong != null) {
            lblReceiptTong.setText(vndFormat.format(est.subtotal()) + "đ");
            applyReceiptValueStyle(lblReceiptTong);
        }
        if (lblReceiptCoc != null) {
            lblReceiptCoc.setText(vndFormat.format(est.depositRecommended()) + "đ");
            applyReceiptValueStyle(lblReceiptCoc);
        }
        if (lblReceiptConLai != null) {
            BigDecimal rest = est.subtotal().subtract(est.depositRecommended());
            lblReceiptConLai.setText(vndFormat.format(rest) + "đ");
            applyReceiptValueStyle(lblReceiptConLai);
        }
        if (lblReceiptNganHang != null) {
            lblReceiptNganHang.setText(TransferDisplayConfig.bankDisplayName());
        }
        if (lblReceiptSoTaiKhoan != null) {
            lblReceiptSoTaiKhoan.setText(TransferDisplayConfig.accountNumber());
        }
        if (lblReceiptChuTaiKhoan != null) {
            lblReceiptChuTaiKhoan.setText(TransferDisplayConfig.accountHolder());
        }
        if (lblReceiptSignKH != null) {
            String sign = rep != null && !nz(rep.getFullName()).isBlank() ? rep.getFullName().trim() : "Khách hàng";
            lblReceiptSignKH.setText("Ký tên");
            if (lblReceiptSignKHNameHint != null) {
                lblReceiptSignKHNameHint.setText(sign);
            }
        }
        if (lblReceiptSignKHTime != null) {
            lblReceiptSignKHTime.setText("Ngày ký: " + now.format(DTF_DATETIME_UI));
        }
        if (lblReceiptSignNV != null) {
            lblReceiptSignNV.setText("Ký tên");
            if (lblReceiptSignNVNameHint != null) {
                lblReceiptSignNVNameHint.setText(staffLabel);
            }
        }
        if (lblReceiptSignNVTime != null) {
            lblReceiptSignNVTime.setText("Ngày ký: " + now.format(DTF_DATETIME_UI));
        }
        if (txtDepositTransferNote != null) {
            txtDepositTransferNote.clear();
        }
        if (txtDepositCashReceived != null) {
            txtDepositCashReceived.clear();
        }
        if (lblDepositChange != null) {
            lblDepositChange.setText(vndFormat.format(BigDecimal.ZERO) + "đ");
        }
        depositPaymentBankTransfer = true;
        depositModeQr = true;
        depositBankTransferConfirmed = false;
        depositPaymentProcessing = false;
        applyDepositPaneVisibility();
        refreshDepositTransferQr();
        if (lblPaymentStatus != null) {
            lblPaymentStatus.setText("Chuyển khoản — chờ PayOS xác nhận tiền vào.");
            lblPaymentStatus.setStyle("-fx-text-fill: #f59e0b; -fx-font-weight: bold; -fx-font-size: 13px;");
        }
        if (btnConfirmPayment != null) {
            btnConfirmPayment.setText("✓ Xác nhận đã thanh toán");
        }
        updateDepositConfirmButtonState();
    }

    private void applyDepositPaneVisibility() {
        if (paneDepositTransfer != null) {
            paneDepositTransfer.setVisible(depositPaymentBankTransfer);
            paneDepositTransfer.setManaged(depositPaymentBankTransfer);
        }
        if (paneDepositCash != null) {
            paneDepositCash.setVisible(!depositPaymentBankTransfer);
            paneDepositCash.setManaged(!depositPaymentBankTransfer);
        }
        if (paneDepositQR != null) {
            boolean q = depositPaymentBankTransfer && depositModeQr;
            paneDepositQR.setVisible(q);
            paneDepositQR.setManaged(q);
        }
        if (paneDepositManual != null) {
            boolean m = depositPaymentBankTransfer && !depositModeQr;
            paneDepositManual.setVisible(m);
            paneDepositManual.setManaged(m);
        }
    }

    private void refreshDepositTransferQr() {
        if (qrImageView == null) {
            return;
        }
        String payload = QrCodeUtil.buildVietQrPayload(
                TransferDisplayConfig.bankBin(),
                TransferDisplayConfig.accountNumber(),
                pendingDepositTotal,
                "COC " + nz(pendingDepositReservationId)
        );
        if (payload == null || payload.isBlank()) {
            payload = String.format(
                    "LeViTiM|COC|%s|%sVND",
                    nz(pendingDepositReservationId),
                    pendingDepositTotal != null ? pendingDepositTotal.toPlainString() : "0");
        }
        qrImageView.setImage(QrCodeUtil.toFxImage(payload, 110));
    }

    private void updateDepositCashChangeDisplay() {
        if (lblDepositChange == null || txtDepositCashReceived == null) {
            return;
        }
        BigDecimal rec = parseMoneyVnd(txtDepositCashReceived.getText());
        BigDecimal need = pendingDepositTotal != null ? pendingDepositTotal : BigDecimal.ZERO;
        BigDecimal ch = rec.subtract(need);
        lblDepositChange.setText(vndFormat.format(ch.max(BigDecimal.ZERO)) + "đ");
    }

    private void updateDepositConfirmButtonState() {
        if (btnConfirmPayment == null) {
            return;
        }
        boolean ok;
        if (depositPaymentBankTransfer) {
            if (depositModeQr) {
                ok = depositBankTransferConfirmed;
            } else {
                ok = txtDepositTransferNote != null && !txtDepositTransferNote.getText().isBlank();
            }
        } else {
            BigDecimal rec = parseMoneyVnd(txtDepositCashReceived != null ? txtDepositCashReceived.getText() : "");
            ok = pendingDepositTotal != null && rec.compareTo(pendingDepositTotal) >= 0;
        }
        ok = ok && !depositPaymentProcessing;
        btnConfirmPayment.setDisable(!ok);
        btnConfirmPayment.setStyle(ok
                ? "-fx-background-color: #16a34a; -fx-background-radius: 6px; -fx-border-radius: 6px; -fx-padding: 10 30; -fx-text-fill: white; -fx-font-weight: bold; -fx-font-size: 14px; -fx-opacity: 1;"
                : "-fx-background-color: #94a3b8; -fx-background-radius: 6px; -fx-border-radius: 6px; -fx-padding: 10 30; -fx-text-fill: white; -fx-font-weight: bold; -fx-font-size: 14px; -fx-opacity: 1;");
    }

    /**
     * Điểm móc cho luồng PayOS: chỉ khi gateway báo đã thanh toán thì mới mở nút xác nhận.
     */
    public void markDepositBankTransferConfirmed(String reservationId) {
        if (reservationId != null
                && pendingDepositReservationId != null
                && !reservationId.isBlank()
                && !pendingDepositReservationId.equalsIgnoreCase(reservationId.trim())) {
            return;
        }
        depositBankTransferConfirmed = true;
        if (lblPaymentStatus != null) {
            lblPaymentStatus.setText("✓ PayOS đã xác nhận tiền vào. Có thể xác nhận thanh toán.");
            lblPaymentStatus.setStyle("-fx-text-fill: #16a34a; -fx-font-weight: bold; -fx-font-size: 13px;");
        }
        updateDepositConfirmButtonState();
    }

    private static BigDecimal parseMoneyVnd(String raw) {
        if (raw == null || raw.isBlank()) {
            return BigDecimal.ZERO;
        }
        String s = raw.trim()
                .replace("đ", "")
                .replace("Đ", "")
                .replaceAll("\\s+", "");
        s = s.replaceFirst("[.,]0{1,2}$", "");
        s = s.replace(".", "").replace(",", "").trim();
        if (s.isEmpty()) {
            return BigDecimal.ZERO;
        }
        try {
            return new BigDecimal(s);
        } catch (NumberFormatException e) {
            return BigDecimal.ZERO;
        }
    }

    private static String toWholeVndInput(BigDecimal amount) {
        if (amount == null) {
            return "0";
        }
        return amount.setScale(0, RoundingMode.HALF_UP).toPlainString();
    }

    private void clearPendingDepositState() {
        pendingDepositSplits.clear();
        pendingDepositTotal = BigDecimal.ZERO;
        pendingDepositReservationId = null;
        depositBankTransferConfirmed = false;
        depositPaymentProcessing = false;
    }

    private LocalDateTime[] resolveStayWindowFromModal(boolean walkinTab) {
        if (walkinTab) {
            LocalDate d = dpWalkinDate != null && dpWalkinDate.getValue() != null
                    ? dpWalkinDate.getValue() : LocalDate.now();
            LocalTime tIn = parseFlexibleTime(txtWalkinCheckinHour != null ? txtWalkinCheckinHour.getText() : "14:00", LocalTime.of(14, 0));
            boolean hourly = isWalkinHourlySelected();
            LocalDateTime in = LocalDateTime.of(d, tIn);
            if (!hourly) {
                LocalDate outDate = tIn.isBefore(LocalTime.NOON) ? d : d.plusDays(1);
                LocalDateTime out = LocalDateTime.of(outDate, LocalTime.NOON);
                if (!out.isAfter(in)) {
                    out = LocalDateTime.of(d.plusDays(1), LocalTime.NOON);
                }
                return new LocalDateTime[] {in, out};
            }
            int hours = 12;
            try {
                if (txtWalkinDurationHours != null && !txtWalkinDurationHours.getText().isBlank()) {
                    hours = Integer.parseInt(txtWalkinDurationHours.getText().trim());
                }
            } catch (NumberFormatException ignored) {
                hours = 2;
            }
            if (hours < 2) {
                hours = 2;
                if (txtWalkinDurationHours != null) {
                    txtWalkinDurationHours.setText("2");
                }
            }
            return new LocalDateTime[] {in, in.plusHours(hours)};
        }
        LocalDateTime in = LocalDateTime.parse(txtCheckinTime.getText().trim(), DTF_DATETIME_UI);
        LocalDateTime out = LocalDateTime.parse(txtCheckoutTime.getText().trim(), DTF_DATETIME_UI);
        validatePrebookStayWindow(in, out);
        return new LocalDateTime[] {in, out};
    }

    private void validatePrebookStayWindow(LocalDateTime in, LocalDateTime out) {
        if (in == null || out == null) {
            throw new IllegalArgumentException("Missing prebook stay window.");
        }
        if (in.toLocalDate().isBefore(minPrebookCheckinDate())) {
            throw new IllegalArgumentException("Check-in date must be at least tomorrow.");
        }
        if (!out.toLocalDate().isAfter(in.toLocalDate())) {
            throw new IllegalArgumentException("Check-out date must be after check-in date.");
        }
        if (!out.isAfter(in)) {
            throw new IllegalArgumentException("Check-out time must be after check-in time.");
        }
    }

    private static LocalTime parseFlexibleTime(String raw, LocalTime fallback) {
        if (raw == null || raw.isBlank()) {
            return fallback;
        }
        String s = raw.trim();
        try {
            if (s.length() <= 5 && s.contains(":")) {
                String[] p = s.split(":");
                int h = Integer.parseInt(p[0].trim());
                int m = p.length > 1 ? Integer.parseInt(p[1].trim()) : 0;
                return LocalTime.of(h, m);
            }
            return LocalTime.parse(s);
        } catch (Exception e) {
            return fallback;
        }
    }

    private void updateModalTabDependentUi() {
        configureRentalTypeComboForModalTab();
        boolean walkin = isModalWalkinSelected();
        enforceSingleSelectionForWalkin();
        if (btnQuickSelectRooms != null) {
            btnQuickSelectRooms.setVisible(!walkin);
            btnQuickSelectRooms.setManaged(!walkin);
        }
        if (vboxWalkinTimeInputs != null) {
            vboxWalkinTimeInputs.setVisible(walkin);
            vboxWalkinTimeInputs.setManaged(walkin);
        }
        if (boxCheckinDateTime != null) {
            boxCheckinDateTime.setVisible(!walkin);
            boxCheckinDateTime.setManaged(!walkin);
        }
        if (boxCheckoutDateTime != null) {
            boxCheckoutDateTime.setVisible(!walkin);
            boxCheckoutDateTime.setManaged(!walkin);
        }
        if (btnCloseNewBooking != null) {
            boolean modalClose = walkin || !"create".equals(currentBookingSection);
            btnCloseNewBooking.setVisible(modalClose);
            btnCloseNewBooking.setManaged(modalClose);
        }
        if (summaryDepositRow != null) {
            summaryDepositRow.setVisible(!walkin);
            summaryDepositRow.setManaged(!walkin);
        }
        syncWalkinRentalTypeControls(null, cbxLoaiThue != null ? cbxLoaiThue.getSelectionModel().getSelectedIndex() : -1);
        recalcWalkinCheckoutPreview();
        refreshModalPriceSummary();
    }

    /**
     * Tab khách đặt trước: chỉ nghỉ đêm (ẩn thuê giờ). Tab vãng lai: giữ cả hai lựa chọn.
     */
    private void configureRentalTypeComboForModalTab() {
        if (cbxLoaiThue == null) {
            return;
        }
        boolean walkin = isModalWalkinSelected();
        int prev = cbxLoaiThue.getSelectionModel().getSelectedIndex();
        if (walkin) {
            rentalTypeSyncing = true;
            cbxLoaiThue.setDisable(false);
            cbxLoaiThue.getItems().setAll("Nghỉ đêm", "Thuê theo giờ");
            if (prev == 1) {
                cbxLoaiThue.getSelectionModel().select(1);
            } else {
                cbxLoaiThue.getSelectionModel().selectFirst();
            }
            rentalTypeSyncing = false;
        } else {
            rentalTypeSyncing = true;
            cbxLoaiThue.getItems().setAll("Nghỉ đêm");
            cbxLoaiThue.getSelectionModel().selectFirst();
            cbxLoaiThue.setDisable(true);
            rentalTypeSyncing = false;
        }
    }

    private void handleRentalTypeSelectionChanged(Number oldIndex, Number newIndex) {
        if (rentalTypeSyncing || !isModalWalkinSelected()) {
            return;
        }
        syncWalkinRentalTypeControls(oldIndex, newIndex);
        recalcWalkinCheckoutPreview();
    }

    private void syncWalkinRentalTypeControls(Number oldIndex, Number newIndex) {
        if (!isModalWalkinSelected() || txtWalkinDurationHours == null) {
            return;
        }
        int prev = oldIndex != null ? oldIndex.intValue() : -1;
        int next = newIndex != null ? newIndex.intValue() : cbxLoaiThue.getSelectionModel().getSelectedIndex();
        if (next == 1) {
            String cur = txtWalkinDurationHours.getText() != null ? txtWalkinDurationHours.getText().trim() : "";
            if (prev == 0 || cur.isBlank() || "12".equals(cur)) {
                txtWalkinDurationHours.setText("2");
            }
        } else if (next == 0 && prev == 1) {
            txtWalkinDurationHours.setText("12");
        }
    }

    private boolean isWalkinHourlySelected() {
        return cbxLoaiThue != null && cbxLoaiThue.getSelectionModel().getSelectedIndex() == 1;
    }

    private void recalcWalkinCheckoutPreview() {
        if (txtWalkinCheckoutDateTime == null) {
            return;
        }
        try {
            LocalDate d = dpWalkinDate != null && dpWalkinDate.getValue() != null
                    ? dpWalkinDate.getValue() : LocalDate.now();
            LocalTime tIn = parseFlexibleTime(txtWalkinCheckinHour != null ? txtWalkinCheckinHour.getText() : "14:00", LocalTime.of(14, 0));
            if (!isWalkinHourlySelected()) {
                LocalDate outDate = tIn.isBefore(LocalTime.NOON) ? d : d.plusDays(1);
                LocalDateTime out = LocalDateTime.of(outDate, LocalTime.NOON);
                LocalDateTime in = LocalDateTime.of(d, tIn);
                if (!out.isAfter(in)) {
                    out = LocalDateTime.of(d.plusDays(1), LocalTime.NOON);
                }
                txtWalkinCheckoutDateTime.setText(out.format(DTF_DATETIME_UI));
                refreshModalPriceSummary();
                return;
            }
            int hours = 12;
            try {
                if (txtWalkinDurationHours != null && !txtWalkinDurationHours.getText().isBlank()) {
                    hours = Integer.parseInt(txtWalkinDurationHours.getText().trim());
                }
            } catch (NumberFormatException ignored) {
                hours = 2;
            }
            if (hours < 2) {
                hours = 2;
                if (txtWalkinDurationHours != null) {
                    txtWalkinDurationHours.setText("2");
                }
            }
            LocalDateTime out = LocalDateTime.of(d, tIn).plusHours(hours);
            txtWalkinCheckoutDateTime.setText(out.format(DTF_DATETIME_UI));
        } catch (Exception e) {
            txtWalkinCheckoutDateTime.setText("—");
        }
        refreshModalPriceSummary();
    }

    private void populateGanttFilterCombos() {
        if (cbFilterGanttRoomType != null) {
            try {
                ganttRoomTypeSummaries.clear();
                if (roomTypeSummaryUiCache.isEmpty()) {
                    roomTypeSummaryUiCache.addAll(bookingService.getRoomTypeSummaries());
                }
                ganttRoomTypeSummaries.addAll(roomTypeSummaryUiCache);
                List<String> labels = new ArrayList<>();
                labels.add("Tất cả loại");
                for (RoomTypeSummaryDto dto : ganttRoomTypeSummaries) {
                    labels.add(dto.getTypeName());
                }
                cbFilterGanttRoomType.getItems().setAll(labels);
                cbFilterGanttRoomType.getSelectionModel().selectFirst();
            } catch (ServiceException ex) {
                cbFilterGanttRoomType.getItems().setAll("Tất cả loại");
                cbFilterGanttRoomType.getSelectionModel().selectFirst();
            }
            cbFilterGanttRoomType.getSelectionModel().selectedIndexProperty().addListener((o, a, b) ->
                    Platform.runLater(this::refreshFilteredRowsAndVisuals));
        }
        if (cbFilterGanttStatus != null) {
            List<String> stLabels = new ArrayList<>();
            stLabels.add("Tất cả trạng thái");
            for (String st : RD_DETAIL_STATUSES) {
                stLabels.add(rdStatusLabelVi(st));
            }
            cbFilterGanttStatus.getItems().setAll(stLabels);
            cbFilterGanttStatus.getSelectionModel().selectFirst();
            cbFilterGanttStatus.getSelectionModel().selectedIndexProperty().addListener((o, a, b) ->
                    Platform.runLater(this::refreshFilteredRowsAndVisuals));
        }
    }

    private static String rdStatusLabelVi(String raw) {
        if (raw == null || raw.isBlank()) {
            return "";
        }
        return switch (raw) {
            case "Pending" -> "Chờ nhận phòng";
            case "CheckedIn" -> "Đang lưu trú";
            case "CheckingOut" -> "Đang kiểm tra phòng";
            case "CheckedOut" -> "Đã trả phòng";
            case "Cancelled" -> "Đã hủy";
            case "NoShow" -> "Vắng mặt";
            default -> raw;
        };
    }

    private Optional<String> selectedGanttRoomTypeId() {
        if (cbFilterGanttRoomType == null || cbFilterGanttRoomType.getSelectionModel().getSelectedIndex() <= 0) {
            return Optional.empty();
        }
        int idx = cbFilterGanttRoomType.getSelectionModel().getSelectedIndex() - 1;
        if (idx >= 0 && idx < ganttRoomTypeSummaries.size()) {
            return Optional.of(ganttRoomTypeSummaries.get(idx).getRoomTypeId());
        }
        return Optional.empty();
    }

    private String selectedRdStatusFilterOrNull() {
        if (cbFilterGanttStatus == null) {
            return null;
        }
        int i = cbFilterGanttStatus.getSelectionModel().getSelectedIndex();
        if (i <= 0) {
            return null;
        }
        return RD_DETAIL_STATUSES.get(i - 1);
    }

    private List<PendingDepositRowDto> computeFilteredRows() {
        String resRaw = txtSearchBookingCode != null ? txtSearchBookingCode.getText() : "";
        List<PendingDepositRowDto> base = bookingService.filterRowsByReservationId(loadedRowsCache, resRaw);
        String roomQ = txtFilterRoomNumber != null ? txtFilterRoomNumber.getText().trim().toLowerCase(Locale.ROOT) : "";
        Optional<String> typeId = selectedGanttRoomTypeId();
        String stFilt = selectedRdStatusFilterOrNull();
        List<PendingDepositRowDto> out = new ArrayList<>();
        for (PendingDepositRowDto r : base) {
            if (!roomQ.isEmpty()) {
                String disp = displayRoomNameForRow(r).toLowerCase(Locale.ROOT);
                String rid = r.getRoomId() != null ? r.getRoomId().toLowerCase(Locale.ROOT) : "";
                if (!disp.contains(roomQ) && !rid.contains(roomQ)) {
                    continue;
                }
            }
            if (typeId.isPresent()) {
                String rt = roomTypeIdByRoomIdCache.get(r.getRoomId());
                if (rt == null || !typeId.get().equals(rt)) {
                    continue;
                }
            }
            if (stFilt != null) {
                String s = r.getStatusReservationDetail();
                boolean match = stFilt.equalsIgnoreCase(s);
                if (!match) {
                    continue;
                }
            }
            if (datePickerSearch != null && datePickerSearch.getValue() != null) {
                LocalDate from = datePickerSearch.getValue();
                LocalDate to = datePickerEndSearch != null && datePickerEndSearch.getValue() != null
                        ? datePickerEndSearch.getValue() : from;
                if (!to.isAfter(from)) {
                    to = from.plusDays(1);
                    if (datePickerEndSearch != null && !to.equals(datePickerEndSearch.getValue())) {
                        datePickerEndSearch.setValue(to);
                    }
                }
                if (!rowOverlapsDateRange(r, from, to)) {
                    continue;
                }
            }
            out.add(r);
        }
        return out;
    }

    private boolean rowOverlapsDateRange(PendingDepositRowDto row, LocalDate from, LocalDate to) {
        if (row == null || from == null || to == null) {
            return true;
        }
        if (row.getExpectedCheckIn() == null || row.getExpectedCheckOut() == null) {
            return true;
        }
        LocalDate ci = row.getExpectedCheckIn().toLocalDate();
        LocalDate co = row.getExpectedCheckOut().toLocalDate();
        return !ci.isAfter(to) && !co.isBefore(from);
    }

    private boolean ganttToolbarFiltersActive() {
        if (txtSearchBookingCode != null && !txtSearchBookingCode.getText().trim().isEmpty()) {
            return true;
        }
        if (txtFilterRoomNumber != null && !txtFilterRoomNumber.getText().trim().isEmpty()) {
            return true;
        }
        if (cbFilterGanttRoomType != null && cbFilterGanttRoomType.getSelectionModel().getSelectedIndex() > 0) {
            return true;
        }
        if (cbFilterGanttStatus != null && cbFilterGanttStatus.getSelectionModel().getSelectedIndex() > 0) {
            return true;
        }
        return false;
    }

    private void populateRoomTypeFilterCombo() {
        if (cbxLoaiPhongFilter == null) {
            return;
        }
        try {
            roomTypeSummariesCache.clear();
            if (roomTypeSummaryUiCache.isEmpty()) {
                roomTypeSummaryUiCache.addAll(bookingService.getRoomTypeSummaries());
            }
            roomTypeSummariesCache.addAll(roomTypeSummaryUiCache);
            List<String> labels = new ArrayList<>();
            labels.add("Tất cả loại");
            for (RoomTypeSummaryDto dto : roomTypeSummariesCache) {
                labels.add(dto.getTypeName());
            }
            cbxLoaiPhongFilter.getItems().setAll(labels);
            cbxLoaiPhongFilter.getSelectionModel().selectFirst();
        } catch (ServiceException ex) {
            cbxLoaiPhongFilter.getItems().setAll("Tất cả loại");
            cbxLoaiPhongFilter.getSelectionModel().selectFirst();
        }
    }

    private Optional<String> selectedRoomTypeFilterId() {
        if (cbxLoaiPhongFilter == null || cbxLoaiPhongFilter.getSelectionModel().getSelectedIndex() <= 0) {
            return Optional.empty();
        }
        int idx = cbxLoaiPhongFilter.getSelectionModel().getSelectedIndex() - 1;
        if (idx >= 0 && idx < roomTypeSummariesCache.size()) {
            return Optional.of(roomTypeSummariesCache.get(idx).getRoomTypeId());
        }
        return Optional.empty();
    }

    @FXML
    public void handleSearchAvailableRooms(ActionEvent event) {
        if (fpAvailableRooms == null) {
            return;
        }
        fpAvailableRooms.getChildren().clear();
        try {
            List<String> roomIds = bookingService.getActiveRoomIdsOrdered();
            Map<String, String> statuses = bookingService.getRoomStatusesForIds(roomIds);
            String qRoom = txtSearchRoomNumber != null ? txtSearchRoomNumber.getText().trim().toLowerCase() : "";
            Optional<String> typeFilter = selectedRoomTypeFilterId();
            LocalDateTime[] desiredWindow = resolveDesiredAvailableRoomWindow();
            for (String roomId : roomIds) {
                if (!"Vacant".equals(statuses.getOrDefault(roomId, ""))) {
                    continue;
                }
                if (desiredWindow != null && roomConflictsWithReservation(roomId, desiredWindow[0], desiredWindow[1])) {
                    continue;
                }
                if (!qRoom.isEmpty()) {
                    String disp = displayRoomNameForId(roomId).toLowerCase();
                    if (!roomId.toLowerCase().contains(qRoom) && !disp.contains(qRoom)) {
                        continue;
                    }
                }
                if (typeFilter.isPresent()) {
                    Optional<String> rt = bookingService.findRoomTypeId(roomId);
                    if (rt.isEmpty() || !typeFilter.get().equals(rt.get())) {
                        continue;
                    }
                }
                HBox card = buildSelectableRoomCard(roomId);
                fpAvailableRooms.getChildren().add(card);
            }
        } catch (ServiceException ex) {
            ModalUtils.showError("Phòng trống", ex.getMessage());
        }
        refreshAvailableRoomTilesHighlight();
        updateSelectedRoomCountLabel();
        refreshModalPriceSummary();
    }

    private LocalDateTime[] resolveDesiredAvailableRoomWindow() {
        try {
            return resolveStayWindowFromModal(isModalWalkinSelected());
        } catch (DateTimeParseException | IllegalArgumentException | NullPointerException ex) {
            return null;
        }
    }

    private boolean roomConflictsWithReservation(String roomId, LocalDateTime desiredStart, LocalDateTime desiredEnd) {
        if (roomId == null || desiredStart == null || desiredEnd == null || !desiredStart.isBefore(desiredEnd)) {
            return false;
        }
        for (PendingDepositRowDto row : loadedRowsCache) {
            if (row == null || !roomId.equals(row.getRoomId())) {
                continue;
            }
            if (!isBlockingReservationStatus(row.getStatusReservationDetail())) {
                continue;
            }
            LocalDateTime start = row.getExpectedCheckIn();
            LocalDateTime end = row.getExpectedCheckOut();
            if (start != null && end != null && start.isBefore(desiredEnd) && desiredStart.isBefore(end)) {
                return true;
            }
        }
        return false;
    }

    private static boolean isBlockingReservationStatus(String status) {
        if (status == null || status.isBlank()) {
            return false;
        }
        return switch (status.trim().toLowerCase(Locale.ROOT)) {
            case "cancelled", "checkedout", "noshow" -> false;
            default -> true;
        };
    }

    private HBox buildSelectableRoomCard(String roomId) {
        HBox card = new HBox(8);
        card.getProperties().put("roomId", roomId);
        card.setAlignment(Pos.CENTER_LEFT);
        card.getStyleClass().add("walkin-box-card");
        card.setCursor(Cursor.HAND);
        card.setStyle("-fx-padding: 10 14; -fx-background-radius: 8; -fx-border-color: #e2e8f0; -fx-border-radius: 8;");
        String name = displayRoomNameForId(roomId);
        Label lbl = new Label(name + "  •  " + resolveRoomTypeNameForAvailableCard(roomId));
        lbl.getStyleClass().add("booking-room-pick-label");
        card.getChildren().add(lbl);
        card.setOnMouseClicked(e -> {
            if (modalSelectedRoomIds.contains(roomId)) {
                modalSelectedRoomIds.remove(roomId);
            } else {
                modalSelectedRoomIds.add(roomId);
            }
            refreshAvailableRoomTilesHighlight();
            updateSelectedRoomCountLabel();
            refreshModalPriceSummary();
        });
        return card;
    }

    private String resolveRoomTypeNameForAvailableCard(String roomId) {
        try {
            Optional<String> rtId = bookingService.findRoomTypeId(roomId);
            if (rtId.isEmpty()) {
                return "Loại phòng";
            }
            String typeId = rtId.get();
            for (RoomTypeSummaryDto dto : roomTypeSummaryUiCache) {
                if (typeId.equals(dto.getRoomTypeId()) && dto.getTypeName() != null && !dto.getTypeName().isBlank()) {
                    return dto.getTypeName().trim();
                }
            }
            for (RoomTypeSummaryDto dto : roomTypeSummariesCache) {
                if (typeId.equals(dto.getRoomTypeId()) && dto.getTypeName() != null && !dto.getTypeName().isBlank()) {
                    return dto.getTypeName().trim();
                }
            }
            return typeId;
        } catch (ServiceException ex) {
            return "Loại phòng";
        }
    }

    private void refreshAvailableRoomTilesHighlight() {
        if (fpAvailableRooms == null) {
            return;
        }
        for (javafx.scene.Node n : fpAvailableRooms.getChildren()) {
            if (n instanceof HBox h) {
                Object id = h.getProperties().get("roomId");
                if (id instanceof String rid) {
                    boolean sel = modalSelectedRoomIds.contains(rid);
                    h.setStyle(sel
                            ? "-fx-padding: 10 14; -fx-background-radius: 8; -fx-border-color: #6366f1; -fx-border-width: 2; -fx-background-color: #eef2ff;"
                            : "-fx-padding: 10 14; -fx-background-radius: 8; -fx-border-color: #e2e8f0; -fx-border-radius: 8;");
                }
            }
        }
    }

    private void updateSelectedRoomCountLabel() {
        if (lblSelectedCount != null) {
            lblSelectedCount.setText("Đã chọn: " + modalSelectedRoomIds.size() + " phòng");
        }
        refreshSelectedRoomsPanel();
    }

    private void refreshSelectedRoomsPanel() {
        if (fpSelectedRooms == null) {
            return;
        }
        fpSelectedRooms.getChildren().clear();
        boolean empty = modalSelectedRoomIds.isEmpty();
        if (boxSelectedRooms != null) {
            boxSelectedRooms.setManaged(!empty);
            boxSelectedRooms.setVisible(!empty);
        }
        if (lblSelectedRoomsHint != null) {
            lblSelectedRoomsHint.setText(empty ? "Chưa chọn phòng" : modalSelectedRoomIds.size() + " phòng");
        }
        if (empty) {
            return;
        }
        for (String roomId : modalSelectedRoomIds) {
            fpSelectedRooms.getChildren().add(buildSelectedRoomChip(roomId));
        }
    }

    private void populateTodayCheckinFilterCombos() {
        if (cbCheckinTodayRoomType == null) {
            return;
        }
        try {
            if (roomTypeSummaryUiCache.isEmpty()) {
                roomTypeSummaryUiCache.addAll(bookingService.getRoomTypeSummaries());
            }
            List<String> labels = new ArrayList<>();
            labels.add("Tất cả loại");
            for (RoomTypeSummaryDto dto : roomTypeSummaryUiCache) {
                labels.add(dto.getTypeName());
            }
            cbCheckinTodayRoomType.getItems().setAll(labels);
            cbCheckinTodayRoomType.getSelectionModel().selectFirst();
            cbCheckinTodayRoomType.getSelectionModel().selectedIndexProperty().addListener((o, a, b) ->
                    Platform.runLater(() -> rebuildTodayCheckinRooms(loadedRowsCache)));
        } catch (ServiceException ex) {
            cbCheckinTodayRoomType.getItems().setAll("Tất cả loại");
            cbCheckinTodayRoomType.getSelectionModel().selectFirst();
        }
        if (txtCheckinTodaySearch != null) {
            txtCheckinTodaySearch.textProperty().addListener((o, a, b) ->
                    Platform.runLater(() -> rebuildTodayCheckinRooms(loadedRowsCache)));
        }
    }

    private Optional<String> selectedTodayCheckinRoomTypeId() {
        if (cbCheckinTodayRoomType == null || cbCheckinTodayRoomType.getSelectionModel().getSelectedIndex() <= 0) {
            return Optional.empty();
        }
        int idx = cbCheckinTodayRoomType.getSelectionModel().getSelectedIndex() - 1;
        if (idx >= 0 && idx < roomTypeSummaryUiCache.size()) {
            return Optional.of(roomTypeSummaryUiCache.get(idx).getRoomTypeId());
        }
        return Optional.empty();
    }

    private void populateTodayCheckoutFilterCombos() {
        if (cbCheckoutTodayRoomType == null) {
            return;
        }
        try {
            if (roomTypeSummaryUiCache.isEmpty()) {
                roomTypeSummaryUiCache.addAll(bookingService.getRoomTypeSummaries());
            }
            List<String> labels = new ArrayList<>();
            labels.add("Tất cả loại");
            for (RoomTypeSummaryDto dto : roomTypeSummaryUiCache) {
                labels.add(dto.getTypeName());
            }
            cbCheckoutTodayRoomType.getItems().setAll(labels);
            cbCheckoutTodayRoomType.getSelectionModel().selectFirst();
            cbCheckoutTodayRoomType.getSelectionModel().selectedIndexProperty().addListener((o, a, b) ->
                    Platform.runLater(() -> rebuildTodayCheckoutRooms(loadedRowsCache)));
        } catch (ServiceException ex) {
            cbCheckoutTodayRoomType.getItems().setAll("Tất cả loại");
            cbCheckoutTodayRoomType.getSelectionModel().selectFirst();
        }
        if (txtCheckoutTodaySearch != null) {
            txtCheckoutTodaySearch.textProperty().addListener((o, a, b) ->
                    Platform.runLater(() -> rebuildTodayCheckoutRooms(loadedRowsCache)));
        }
    }

    private Optional<String> selectedTodayCheckoutRoomTypeId() {
        if (cbCheckoutTodayRoomType == null || cbCheckoutTodayRoomType.getSelectionModel().getSelectedIndex() <= 0) {
            return Optional.empty();
        }
        int idx = cbCheckoutTodayRoomType.getSelectionModel().getSelectedIndex() - 1;
        if (idx >= 0 && idx < roomTypeSummaryUiCache.size()) {
            return Optional.of(roomTypeSummaryUiCache.get(idx).getRoomTypeId());
        }
        return Optional.empty();
    }

    private void populateWalkinRoomFilterCombos() {
        populateRoomTypeCombo(cbWalkinRoomType);
        if (txtWalkinRoomSearch != null) {
            txtWalkinRoomSearch.textProperty().addListener((o, a, b) ->
                    Platform.runLater(() -> rebuildWalkinBoxes(rows)));
        }
        if (cbWalkinRoomType != null) {
            cbWalkinRoomType.getSelectionModel().selectedIndexProperty().addListener((o, a, b) ->
                    Platform.runLater(() -> rebuildWalkinBoxes(rows)));
        }
    }

    private void populateStayManagementFilterCombos() {
        populateRoomTypeCombo(cbStayRoomType);
        populateRoomTypeCombo(cbStayChangeRoomType);
        populateRoomTypeCombo(cbStayExtensionRoomType);
        populateBookingTypeCombo(cbStayBookingType);
        populateBookingTypeCombo(cbStayChangeBookingType);
        addStayFilterListener(txtStaySearch, cbStayRoomType, cbStayBookingType, this::handleApplyStayFilter);
        addStayFilterListener(txtStayChangeSearch, cbStayChangeRoomType, cbStayChangeBookingType, this::handleApplyStayChangeFilter);
        addStayFilterListener(txtStayExtensionSearch, cbStayExtensionRoomType, null, this::handleApplyStayExtensionFilter);
    }

    private void populateRoomTypeCombo(ComboBox<String> combo) {
        if (combo == null) {
            return;
        }
        try {
            if (roomTypeSummaryUiCache.isEmpty()) {
                roomTypeSummaryUiCache.addAll(bookingService.getRoomTypeSummaries());
            }
            List<String> labels = new ArrayList<>();
            labels.add("Tất cả loại");
            for (RoomTypeSummaryDto dto : roomTypeSummaryUiCache) {
                labels.add(dto.getTypeName());
            }
            combo.getItems().setAll(labels);
            combo.getSelectionModel().selectFirst();
        } catch (ServiceException ex) {
            combo.getItems().setAll("Tất cả loại");
            combo.getSelectionModel().selectFirst();
        }
    }

    private void populateBookingTypeCombo(ComboBox<String> combo) {
        if (combo != null) {
            combo.getItems().setAll("Tất cả", "Đặt trước", "Vãng lai");
            combo.getSelectionModel().selectFirst();
        }
    }

    private void addStayFilterListener(TextField text, ComboBox<String> roomType, ComboBox<String> bookingType, Runnable refresh) {
        if (text != null) {
            text.textProperty().addListener((o, a, b) -> Platform.runLater(refresh));
        }
        if (roomType != null) {
            roomType.getSelectionModel().selectedIndexProperty().addListener((o, a, b) -> Platform.runLater(refresh));
        }
        if (bookingType != null) {
            bookingType.getSelectionModel().selectedIndexProperty().addListener((o, a, b) -> Platform.runLater(refresh));
        }
    }

    private Optional<String> selectedRoomTypeIdFromCombo(ComboBox<String> combo) {
        if (combo == null || combo.getSelectionModel().getSelectedIndex() <= 0) {
            return Optional.empty();
        }
        int idx = combo.getSelectionModel().getSelectedIndex() - 1;
        if (idx >= 0 && idx < roomTypeSummaryUiCache.size()) {
            return Optional.of(roomTypeSummaryUiCache.get(idx).getRoomTypeId());
        }
        return Optional.empty();
    }

    private HBox buildSelectedRoomChip(String roomId) {
        HBox chip = new HBox(8);
        chip.setAlignment(Pos.CENTER_LEFT);
        chip.getStyleClass().add("selected-room-chip");

        VBox textBox = new VBox(2);
        Label roomName = new Label(displayRoomNameForId(roomId));
        roomName.getStyleClass().add("selected-room-name");
        Label roomType = new Label(resolveRoomTypeNameForAvailableCard(roomId));
        roomType.getStyleClass().add("selected-room-type");
        textBox.getChildren().addAll(roomName, roomType);

        Button remove = new Button("x");
        remove.getStyleClass().add("selected-room-remove-btn");
        remove.setOnAction(e -> {
            modalSelectedRoomIds.remove(roomId);
            refreshAvailableRoomTilesHighlight();
            updateSelectedRoomCountLabel();
            refreshModalPriceSummary();
        });
        chip.getChildren().addAll(textBox, remove);
        return chip;
    }

    /** Cập nhật “Tóm tắt chi phí dự kiến” qua IBookingService.estimateStayForRooms (main.md B/J; implemented_plan §6). */
    private void refreshModalPriceSummary() {
        if (lblSummaryRoom == null) {
            return;
        }
        if (modalSelectedRoomIds.isEmpty()) {
            lblSummaryRoom.setText("--- chưa chọn phòng ---");
            if (lblSummaryRoomPrice != null) {
                lblSummaryRoomPrice.setText("—");
            }
            if (lblSummaryTotal != null) {
                lblSummaryTotal.setText("—");
            }
            if (lblSummaryDeposit != null) {
                lblSummaryDeposit.setText(isModalWalkinSelected() ? "Không cần trả trước" : "—");
            }
            if (vboxPriceDetails != null) {
                vboxPriceDetails.getChildren().clear();
            }
            return;
        }
        boolean walkin = isModalWalkinSelected();
        boolean hourlyUi = cbxLoaiThue != null && cbxLoaiThue.getSelectionModel().getSelectedIndex() == 1;
        boolean useHourly = walkin && hourlyUi;
        boolean depositRule = !walkin;
        int minUnits = walkin && hourlyUi ? 2 : 1;
        try {
            LocalDateTime[] win = resolveStayWindowFromModal(walkin);
            BookingStayEstimate est = bookingService.estimateStayForRooms(
                    new ArrayList<>(modalSelectedRoomIds),
                    win[0],
                    win[1],
                    useHourly,
                    depositRule,
                    minUnits);
            lblSummaryRoom.setText(modalSelectedRoomIds.size() + " phòng × " + est.unitCount() + " " + est.unitLabelVi());
            if (lblSummaryRoomPrice != null) {
                lblSummaryRoomPrice.setText(vndFormat.format(est.subtotal()) + "đ");
            }
            if (lblSummaryTotal != null) {
                lblSummaryTotal.setText(vndFormat.format(est.subtotal()) + "đ");
            }
            if (lblSummaryDeposit != null) {
                lblSummaryDeposit.setText(depositRule
                        ? vndFormat.format(est.depositRecommended()) + "đ"
                        : "Không cần trả trước");
            }
            if (vboxPriceDetails != null) {
                vboxPriceDetails.getChildren().clear();
                for (BookingStayEstimateLine line : est.lines()) {
                    HBox row = new HBox(8);
                    row.setAlignment(Pos.CENTER_LEFT);
                    Label l = new Label(line.roomDisplayName() + " (" + line.roomTypeName() + ") × " + line.units() + " " + line.unitLabelVi());
                    l.getStyleClass().add("sub-text");
                    Region sp = new Region();
                    HBox.setHgrow(sp, Priority.ALWAYS);
                    Label p = new Label(vndFormat.format(line.lineTotal()) + "đ");
                    p.setStyle("-fx-text-fill: #334155; -fx-font-size: 12px;");
                    row.getChildren().addAll(l, sp, p);
                    vboxPriceDetails.getChildren().add(row);
                }
            }
        } catch (DateTimeParseException | IllegalArgumentException | NullPointerException | ServiceException ex) {
            lblSummaryRoom.setText(modalSelectedRoomIds.size() + " phòng — kiểm tra ngày giờ nhận/trả");
            if (lblSummaryRoomPrice != null) {
                lblSummaryRoomPrice.setText("—");
            }
            if (lblSummaryTotal != null) {
                lblSummaryTotal.setText("—");
            }
            if (lblSummaryDeposit != null) {
                lblSummaryDeposit.setText(isModalWalkinSelected() ? "Không cần trả trước" : "—");
            }
            if (vboxPriceDetails != null) {
                vboxPriceDetails.getChildren().clear();
            }
        }
    }

    @FXML
    public void handleSelectQuick10(ActionEvent event) {
        handleSearchAvailableRooms(null);
        if (fpAvailableRooms == null) {
            return;
        }
        int n = Math.min(10, fpAvailableRooms.getChildren().size());
        for (int i = 0; i < n; i++) {
            javafx.scene.Node node = fpAvailableRooms.getChildren().get(i);
            if (node instanceof HBox h && h.getProperties().get("roomId") instanceof String rid) {
                if (!modalSelectedRoomIds.contains(rid)) {
                    modalSelectedRoomIds.add(rid);
                }
            }
        }
        refreshAvailableRoomTilesHighlight();
        updateSelectedRoomCountLabel();
        refreshModalPriceSummary();
    }

    private void enforceSingleSelectionForWalkin() {
        // Walk-in now supports receiving multiple rooms in one slip.
    }

    @FXML
    public void handleClearSelectedRooms(ActionEvent event) {
        modalSelectedRoomIds.clear();
        refreshAvailableRoomTilesHighlight();
        updateSelectedRoomCountLabel();
        refreshModalPriceSummary();
    }

    private void reloadData() {
        try {
            ganttRoomIds = new ArrayList<>(bookingService.getActiveRoomIdsOrdered());
            loadedRowsCache.clear();
            loadedRowsCache.addAll(bookingService.getPendingDepositRows());
            prefetchBookingCaches();
            refreshFilteredRowsAndVisuals();
        } catch (ServiceException ex) {
            rows.clear();
            loadedRowsCache.clear();
            ganttRoomIds.clear();
            if (lblSummary != null) {
                lblSummary.setText("Không tải được dữ liệu");
            }
            ModalUtils.showError("Lỗi tải dữ liệu", ex.getMessage());
        }
    }

    private void prefetchBookingCaches() {
        roomStatusByIdCache.clear();
        roomTypeIdByRoomIdCache.clear();
        roomDisplayNameCache.clear();
        roomTypeSummaryUiCache.clear();
        try {
            roomStatusByIdCache.putAll(bookingService.getRoomStatusesForIds(ganttRoomIds));
        } catch (ServiceException ignored) {
            // keep empty cache; UI will fallback
        }
        for (PendingDepositRowDto r : loadedRowsCache) {
            if (r.getRoomId() != null && r.getRoomName() != null && !r.getRoomName().isBlank()) {
                roomDisplayNameCache.put(r.getRoomId(), r.getRoomName().trim());
            }
        }
        for (String roomId : ganttRoomIds) {
            if (roomId == null || roomId.isBlank()) {
                continue;
            }
            try {
                roomTypeIdByRoomIdCache.put(roomId, bookingService.findRoomTypeId(roomId).orElse(null));
            } catch (ServiceException ignored) {
                // keep null -> filtered out when type filter selected
            }
            if (!roomDisplayNameCache.containsKey(roomId)) {
                try {
                    roomDisplayNameCache.put(roomId, bookingService.resolveRoomDisplayName(roomId));
                } catch (ServiceException ignored) {
                    roomDisplayNameCache.put(roomId, roomId);
                }
            }
        }
        try {
            roomTypeSummaryUiCache.addAll(bookingService.getRoomTypeSummaries());
        } catch (ServiceException ignored) {
            // card area may show empty; non-fatal
        }
    }

    private void refreshFilteredRowsAndVisuals() {
        List<PendingDepositRowDto> filtered = computeFilteredRows();
        rows.setAll(filtered);
        if (lblSummary != null) {
            lblSummary.setText("Đã tải " + loadedRowsCache.size() + " dòng từ DB — hiển thị " + filtered.size() + " dòng"
                    + (ganttToolbarFiltersActive() ? " (đang lọc)" : ""));
        }
        scheduleRebuildBookingLikeVisuals();
    }

    private void applyReservationFilterToUi() {
        refreshFilteredRowsAndVisuals();
    }

    private void rebuildBookingLikeVisuals() {
        if (rebuildingVisuals) {
            rebuildQueued = true;
            return;
        }
        rebuildingVisuals = true;
        try {
        recomputeDayColumnWidth();
        List<PendingDepositRowDto> preBookedRows = rows.stream()
                .filter(r -> "PreBooked".equalsIgnoreCase(r.getBookingType()))
                .toList();

        List<String> roomIds = new ArrayList<>(ganttRoomIds);
        if (roomIds.isEmpty()) {
            roomIds = preBookedRows.stream()
                    .map(PendingDepositRowDto::getRoomId)
                    .distinct()
                    .sorted(this::compareRoomIdAsc)
                    .toList();
        }

        if (roomColumnBox != null) {
            roomColumnBox.getChildren().clear();
            roomColumnBox.setMinWidth(ROOM_COL_WIDTH);
            roomColumnBox.setPrefWidth(ROOM_COL_WIDTH);
            roomColumnBox.setMaxWidth(ROOM_COL_WIDTH);
            for (String roomId : roomIds) {
                VBox roomCell = new VBox();
                roomCell.setAlignment(Pos.CENTER_LEFT);
                roomCell.setPrefHeight(ROW_HEIGHT);
                roomCell.setMinHeight(ROW_HEIGHT);
                roomCell.setPrefWidth(ROOM_COL_WIDTH);
                roomCell.setMinWidth(ROOM_COL_WIDTH);
                roomCell.setMaxWidth(ROOM_COL_WIDTH);
                roomCell.getStyleClass().add("room-column-cell");

                Label lblRoom = new Label(displayRoomNameForId(roomId));
                lblRoom.getStyleClass().add("room-name-lbl");
                roomCell.getChildren().add(lblRoom);
                roomColumnBox.getChildren().add(roomCell);
            }
        }

        double timelineWidth = ganttDaysVisible * dayColumnWidth;
        int roomCount = Math.max(MIN_GANTT_VISIBLE_ROWS, roomIds.size());
        double timelineHeight = roomCount * ROW_HEIGHT;

        if (ganttContentRow != null) {
            double contentW = ROOM_COL_WIDTH + timelineWidth;
            ganttContentRow.setMinWidth(contentW);
            ganttContentRow.setPrefWidth(contentW);
            ganttContentRow.setMaxWidth(contentW);
        }

        if (dateHeaderBox != null) {
            dateHeaderBox.getChildren().clear();
            dateHeaderBox.setMinWidth(timelineWidth);
            dateHeaderBox.setPrefWidth(timelineWidth);
            dateHeaderBox.setMaxWidth(timelineWidth);
            for (int i = 0; i < ganttDaysVisible; i++) {
                LocalDate d = ganttStartDate.plusDays(i);
                VBox headerCell = new VBox(2);
                headerCell.setAlignment(Pos.CENTER);
                headerCell.setPrefWidth(dayColumnWidth);
                headerCell.setMinWidth(dayColumnWidth);
                headerCell.setMaxWidth(dayColumnWidth);
                headerCell.getStyleClass().add("date-header-cell");

                Label lblDay = new Label(String.valueOf(d.getDayOfMonth()));
                lblDay.getStyleClass().add("gantt-day-lbl");

                Label lblDow = new Label("Thứ " + (d.getDayOfWeek().getValue() + 1));
                int dow = d.getDayOfWeek().getValue();
                if (dow == 7) {
                    lblDow.setText("Chủ Nhật");
                } else if (dow == 6) {
                    lblDow.setText("Thứ Bảy");
                }
                lblDow.getStyleClass().add("gantt-dow-lbl");
                headerCell.getChildren().addAll(lblDay, lblDow);
                dateHeaderBox.getChildren().add(headerCell);
            }
        }

        if (timelineArea != null) {
            timelineArea.getChildren().clear();
            timelineArea.setMinWidth(timelineWidth);
            timelineArea.setPrefWidth(timelineWidth);
            timelineArea.setMaxWidth(timelineWidth);
            timelineArea.setMinHeight(timelineHeight);
            timelineArea.setPrefHeight(timelineHeight);
            timelineArea.setMaxHeight(timelineHeight);

            for (int i = 0; i <= ganttDaysVisible; i++) {
                Line vLine = new Line(i * dayColumnWidth, 0, i * dayColumnWidth, timelineHeight);
                vLine.getStyleClass().add("timeline-grid-line");
                timelineArea.getChildren().add(vLine);
            }
            for (int i = 0; i <= roomCount; i++) {
                Line hLine = new Line(0, i * ROW_HEIGHT, timelineWidth, i * ROW_HEIGHT);
                hLine.getStyleClass().add("timeline-row-line");
                timelineArea.getChildren().add(hLine);
            }

            renderPreBookedBlocks(preBookedRows, roomIds);
        }

        rebuildReservationList(rows);
        rebuildTodayCheckinRooms(loadedRowsCache);
        rebuildTodayCheckoutRooms(loadedRowsCache);
        rebuildWalkinBoxes(rows);
        rebuildStayServiceRooms(loadedRowsCache);
        rebuildStayChangeRows(loadedRowsCache);
        rebuildStayExtensionRows(loadedRowsCache);
        } finally {
            rebuildingVisuals = false;
            if (rebuildQueued) {
                rebuildQueued = false;
                scheduleRebuildBookingLikeVisuals();
            }
        }
    }

    private void showRoomTypeDetails(RoomTypeSummaryDto type) {
        if (overlayRoomTypeDetails == null || lblDetailTypeName == null) {
            return;
        }
        lblDetailTypeName.setText(type.getTypeName().toUpperCase(Locale.ROOT));
        lblDetailCapacity.setText("Sức chứa tối đa: " + type.getMaxOccupancy() + " người");

        if (type.getHourlyPrice() != null) {
            lblPriceHourly.setText(vndFormat.format(type.getHourlyPrice()) + "đ");
        } else {
            lblPriceHourly.setText("—");
        }
        if (type.getNightlyPrice() != null) {
            lblPriceNightly.setText(vndFormat.format(type.getNightlyPrice()) + "đ");
        } else {
            lblPriceNightly.setText("—");
        }
        if (lblPriceDaily != null) {
            lblPriceDaily.setText("—");
        }

        overlayRoomTypeDetails.setVisible(true);
        overlayRoomTypeDetails.toFront();
    }

    private void rebuildReservationList(List<PendingDepositRowDto> visibleRows) {
        if (boxReservationList == null) {
            return;
        }
        boxReservationList.getChildren().clear();
        Map<String, List<PendingDepositRowDto>> grouped = visibleRows.stream()
                .filter(r -> "PreBooked".equalsIgnoreCase(nz(r.getBookingType())))
                .filter(r -> r.getReservationId() != null && !r.getReservationId().isBlank())
                .collect(Collectors.groupingBy(PendingDepositRowDto::getReservationId));
        if (grouped.isEmpty()) {
            boxReservationList.getChildren().add(emptyState("Không có phiếu đặt phòng phù hợp bộ lọc."));
            return;
        }
        grouped.entrySet().stream()
                .sorted(Map.Entry.comparingByKey(String.CASE_INSENSITIVE_ORDER))
                .forEach(entry -> boxReservationList.getChildren().add(createReservationListCard(entry.getKey(), entry.getValue())));
    }

    private Node createReservationListCard(String reservationId, List<PendingDepositRowDto> details) {
        VBox card = new VBox(10);
        card.setStyle("-fx-background-color: white; -fx-background-radius: 14; -fx-border-color: #e2e8f0; -fx-border-radius: 14; -fx-padding: 16; -fx-effect: dropshadow(three-pass-box, rgba(15,23,42,0.06), 12, 0, 0, 3);");
        PendingDepositRowDto first = details.stream().findFirst().orElse(null);
        HBox header = new HBox(10);
        header.setAlignment(Pos.CENTER_LEFT);
        Label code = new Label(nz(reservationId));
        code.setStyle("-fx-font-size: 16px; -fx-font-weight: 900; -fx-text-fill: #0f172a;");
        Label status = new Label(first != null ? mapReservationStatusVi(first.getStatusReservationDetail()) : "—");
        status.setStyle("-fx-background-color: #eef2ff; -fx-background-radius: 999; -fx-padding: 4 10; -fx-text-fill: #4338ca; -fx-font-weight: 800; -fx-font-size: 11px;");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        header.getChildren().addAll(code, status, spacer);

        FlowPane chips = new FlowPane(8, 8);
        for (PendingDepositRowDto row : details.stream().sorted(Comparator.comparing(PendingDepositRowDto::getRoomId, Comparator.nullsLast(String::compareToIgnoreCase))).toList()) {
            Label chip = new Label(displayRoomNameForRow(row) + " · " + mapReservationStatusVi(row.getStatusReservationDetail()));
            chip.setStyle("-fx-background-color: #f8fafc; -fx-border-color: #e2e8f0; -fx-border-radius: 999; -fx-background-radius: 999; -fx-padding: 5 10; -fx-text-fill: #334155; -fx-font-size: 12px; -fx-font-weight: 700;");
            chips.getChildren().add(chip);
        }

        Label meta = new Label("Khách: " + (first != null ? nz(first.getRepresentativeGuestName()) : "—")
                + "    Nhận: " + (first != null ? formatDateTimeOrDash(first.getExpectedCheckIn()) : "—")
                + "    Trả: " + (first != null ? formatDateTimeOrDash(first.getExpectedCheckOut()) : "—"));
        meta.setWrapText(true);
        meta.setStyle("-fx-text-fill: #64748b; -fx-font-size: 12px; -fx-font-weight: 600;");

        HBox actions = new HBox(8);
        actions.setAlignment(Pos.CENTER_RIGHT);
        Button detail = actionButton("Xem chi tiết", () -> showReservationDetailOverlay(reservationId), "booking-soft-btn");
        Button cancel = actionButton("Hủy đặt phòng", () -> performCancelReservation(reservationId), "booking-danger-btn");
        boolean canCancelWhole = details.stream().anyMatch(r -> "Pending".equalsIgnoreCase(nz(r.getStatusReservationDetail())));
        cancel.setDisable(!canCancelWhole);
        actions.getChildren().addAll(detail, cancel);
        card.getChildren().addAll(header, meta, chips, actions);
        return card;
    }

    private void rebuildTodayCheckinRooms(List<PendingDepositRowDto> visibleRows) {
        if (fpTodayCheckinRooms == null) {
            return;
        }
        fpTodayCheckinRooms.getChildren().clear();
        LocalDate today = LocalDate.now();
        String q = txtCheckinTodaySearch != null && txtCheckinTodaySearch.getText() != null
                ? txtCheckinTodaySearch.getText().trim().toLowerCase(Locale.ROOT) : "";
        String qDigits = digitsOnly(q);
        Optional<String> typeId = selectedTodayCheckinRoomTypeId();
        visibleRows.stream()
                .filter(r -> "PreBooked".equalsIgnoreCase(nz(r.getBookingType())))
                .filter(r -> "Pending".equalsIgnoreCase(nz(r.getStatusReservationDetail())))
                .filter(r -> r.getExpectedCheckIn() != null && today.equals(r.getExpectedCheckIn().toLocalDate()))
                .filter(r -> {
                    if (typeId.isEmpty()) {
                        return true;
                    }
                    String rt = roomTypeIdByRoomIdCache.get(r.getRoomId());
                    return typeId.get().equals(rt);
                })
                .filter(r -> {
                    if (q.isBlank()) {
                        return true;
                    }
                    String haystack = (nz(r.getReservationId()) + " "
                            + nz(r.getReservationDetailId()) + " "
                            + displayRoomNameForRow(r) + " "
                            + nz(r.getRoomId()) + " "
                            + nz(r.getRepresentativeGuestName())).toLowerCase(Locale.ROOT);
                    return haystack.contains(q)
                            || (!qDigits.isBlank() && digitsOnly(r.getRepresentativeGuestPhone()).contains(qDigits));
                })
                .sorted(Comparator.comparing(PendingDepositRowDto::getExpectedCheckIn, Comparator.nullsLast(Comparator.naturalOrder())))
                .forEach(r -> fpTodayCheckinRooms.getChildren().add(createTodayOperationCard(r, true)));
        if (fpTodayCheckinRooms.getChildren().isEmpty()) {
            fpTodayCheckinRooms.getChildren().add(emptyState("Hôm nay chưa có phòng đặt trước cần nhận."));
        }
    }

    private void rebuildTodayCheckoutRooms(List<PendingDepositRowDto> visibleRows) {
        if (fpTodayCheckoutRooms == null) {
            return;
        }
        fpTodayCheckoutRooms.getChildren().clear();
        LocalDate today = LocalDate.now();
        String q = txtCheckoutTodaySearch != null && txtCheckoutTodaySearch.getText() != null
                ? txtCheckoutTodaySearch.getText().trim().toLowerCase(Locale.ROOT) : "";
        String qDigits = digitsOnly(q);
        Optional<String> typeId = selectedTodayCheckoutRoomTypeId();
        visibleRows.stream()
                .filter(r -> {
                    boolean checkoutToday = r.getExpectedCheckOut() != null && today.equals(r.getExpectedCheckOut().toLocalDate())
                            && ("CheckedIn".equalsIgnoreCase(nz(r.getStatusReservationDetail())) || "CheckingOut".equalsIgnoreCase(nz(r.getStatusReservationDetail())));
                    boolean noShow = "NoShow".equalsIgnoreCase(nz(r.getStatusReservationDetail()))
                            || ("Pending".equalsIgnoreCase(nz(r.getStatusReservationDetail())) && noShowEligibleAt(r) != null && !LocalDateTime.now().isBefore(noShowEligibleAt(r)));
                    return checkoutToday || noShow;
                })
                .filter(r -> {
                    if (typeId.isEmpty()) {
                        return true;
                    }
                    String rt = roomTypeIdByRoomIdCache.get(r.getRoomId());
                    return typeId.get().equals(rt);
                })
                .filter(r -> {
                    if (q.isBlank()) {
                        return true;
                    }
                    String haystack = (nz(r.getReservationId()) + " "
                            + nz(r.getReservationDetailId()) + " "
                            + displayRoomNameForRow(r) + " "
                            + nz(r.getRoomId()) + " "
                            + nz(r.getRepresentativeGuestName())).toLowerCase(Locale.ROOT);
                    return haystack.contains(q)
                            || (!qDigits.isBlank() && digitsOnly(r.getRepresentativeGuestPhone()).contains(qDigits));
                })
                .sorted(Comparator.comparing(PendingDepositRowDto::getExpectedCheckOut, Comparator.nullsLast(Comparator.naturalOrder())))
                .forEach(r -> fpTodayCheckoutRooms.getChildren().add(createTodayOperationCard(r, false)));
        if (fpTodayCheckoutRooms.getChildren().isEmpty()) {
            fpTodayCheckoutRooms.getChildren().add(emptyState("Hôm nay chưa có phòng cần trả hoặc xử lý vắng mặt."));
        }
    }

    private Node createTodayOperationCard(PendingDepositRowDto row, boolean checkinMode) {
        VBox card = new VBox(9);
        card.setPrefWidth(250);
        card.getStyleClass().add("walkin-box-card");
        card.getStyleClass().add(checkinMode ? "walkin-state--pending" : ("NoShow".equalsIgnoreCase(nz(row.getStatusReservationDetail())) ? "walkin-state--noshow" : "walkin-state--checkingout"));
        Label room = new Label(displayRoomNameForRow(row));
        room.setStyle("-fx-font-size: 16px; -fx-font-weight: 900; -fx-text-fill: #0f172a;");
        Label guest = new Label("Khách: " + nz(row.getRepresentativeGuestName()));
        guest.setWrapText(true);
        guest.setStyle("-fx-font-size: 12px; -fx-text-fill: #334155; -fx-font-weight: 700;");
        Label time = new Label(checkinMode
                ? "Nhận dự kiến: " + formatDateTimeOrDash(row.getExpectedCheckIn())
                : "Trả dự kiến: " + formatDateTimeOrDash(row.getExpectedCheckOut()));
        time.setWrapText(true);
        time.setStyle("-fx-font-size: 12px; -fx-text-fill: #64748b;");
        Label slip = new Label("Mã CT: " + nz(row.getReservationDetailId()));
        slip.setStyle("-fx-font-size: 11px; -fx-text-fill: #64748b;");
        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);
        Node action;
        if (checkinMode) {
            action = actionButton("Nhận phòng", () -> performPreBookedCheckIn(row), "primary-btn");
        } else if ("NoShow".equalsIgnoreCase(nz(row.getStatusReservationDetail()))) {
            action = actionButton("Xuất hóa đơn", () -> performIssueInvoice(row), "booking-warn-btn");
        } else if ("Pending".equalsIgnoreCase(nz(row.getStatusReservationDetail())) && noShowEligibleAt(row) != null && !LocalDateTime.now().isBefore(noShowEligibleAt(row))) {
            action = actionButton("Vắng mặt", () -> performNoShow(row), "booking-warn-btn");
        } else if ("CheckingOut".equalsIgnoreCase(nz(row.getStatusReservationDetail()))) {
            HBox actions = new HBox(8);
            actions.setAlignment(Pos.CENTER_RIGHT);
            Button surcharge = actionButton("Phụ thu", () -> showDamageSurchargeDialog(row), "booking-neutral-btn");
            Button checkout = actionButton("Trả phòng", () -> performCompleteCheckout(row), "booking-danger-btn");
            checkout.setStyle("-fx-background-color: #ef4444; -fx-text-fill: white; -fx-border-color: #dc2626; -fx-border-radius: 8; -fx-background-radius: 8;");
            surcharge.setMaxWidth(Double.MAX_VALUE);
            checkout.setMaxWidth(Double.MAX_VALUE);
            HBox.setHgrow(surcharge, Priority.ALWAYS);
            HBox.setHgrow(checkout, Priority.ALWAYS);
            actions.getChildren().addAll(surcharge, checkout);
            action = actions;
        } else {
            action = actionButton("Kiểm tra phòng", () -> performStartInspection(row), "primary-btn");
        }
        if (action instanceof Button btn) {
            btn.setMaxWidth(Double.MAX_VALUE);
        }
        card.getChildren().addAll(room, guest, time, slip, spacer, action);
        return card;
    }

    private void rebuildStayServiceRooms(List<PendingDepositRowDto> source) {
        if (fpStayServiceRooms == null) {
            return;
        }
        fpStayServiceRooms.getChildren().clear();
        source.stream()
                .filter(this::isCheckedInRow)
                .filter(r -> matchesStayFilters(r, txtStaySearch, cbStayRoomType, cbStayBookingType))
                .sorted(Comparator.comparing(PendingDepositRowDto::getExpectedCheckOut, Comparator.nullsLast(Comparator.naturalOrder())))
                .forEach(r -> fpStayServiceRooms.getChildren().add(createStayServiceCard(r)));
        if (fpStayServiceRooms.getChildren().isEmpty()) {
            fpStayServiceRooms.getChildren().add(emptyState("Chưa có phòng đang lưu trú phù hợp bộ lọc."));
        }
    }

    private Node createStayServiceCard(PendingDepositRowDto row) {
        VBox card = new VBox(9);
        card.setPrefWidth(260);
        card.getStyleClass().add("walkin-box-card");
        card.getStyleClass().add("walkin-state--inhouse");
        Label room = new Label(displayRoomNameForRow(row));
        room.setStyle("-fx-font-size: 16px; -fx-font-weight: 900; -fx-text-fill: #0f172a;");
        Label guest = new Label("Khách: " + nz(row.getRepresentativeGuestName()));
        guest.setWrapText(true);
        guest.setStyle("-fx-font-size: 12px; -fx-text-fill: #334155; -fx-font-weight: 700;");
        Label meta = new Label((isWalkInRow(row) ? "Vãng lai" : "Đặt trước")
                + " · " + nz(row.getReservationDetailId())
                + "\nTrả dự kiến: " + formatDateTimeOrDash(row.getExpectedCheckOut()));
        meta.setWrapText(true);
        meta.setStyle("-fx-font-size: 12px; -fx-text-fill: #64748b;");
        Region sp = new Region();
        VBox.setVgrow(sp, Priority.ALWAYS);
        HBox actions = new HBox(8);
        actions.setAlignment(Pos.CENTER_RIGHT);
        Button detailBtn = actionButton("Chi tiết", () -> showBookingDetail(row), "booking-soft-btn");
        Button guestBtn = actionButton("Thêm khách", () -> openStayGuestDialog(row), "booking-neutral-btn");
        Button svcBtn = actionButton("Dịch vụ", () -> openServiceOrderModal(row), "primary-btn");
        for (Button b : List.of(detailBtn, guestBtn, svcBtn)) {
            b.setStyle("-fx-font-size: 11px; -fx-padding: 7 9;");
            b.setWrapText(true);
        }
        actions.getChildren().addAll(detailBtn, guestBtn, svcBtn);
        card.getChildren().addAll(room, guest, meta, sp, actions);
        return card;
    }

    private void rebuildStayChangeRows(List<PendingDepositRowDto> source) {
        rebuildStayActionRows(source, boxStayChangeRows, txtStayChangeSearch, cbStayChangeRoomType, cbStayChangeBookingType,
                "Không có chi tiết đang lưu trú phù hợp để đổi phòng.",
                "Đổi phòng", this::promptChangeRoom);
    }

    private void rebuildStayExtensionRows(List<PendingDepositRowDto> source) {
        if (boxStayExtensionRows == null) {
            return;
        }
        boxStayExtensionRows.getChildren().clear();
        source.stream()
                .filter(this::isCheckedInRow)
                .filter(this::isWalkInHourlyRow)
                .filter(r -> matchesStayFilters(r, txtStayExtensionSearch, cbStayExtensionRoomType, null))
                .sorted(Comparator.comparing(PendingDepositRowDto::getExpectedCheckOut, Comparator.nullsLast(Comparator.naturalOrder())))
                .forEach(r -> boxStayExtensionRows.getChildren().add(createStayActionRow(r, "Gia hạn", this::openStayExtensionModal)));
        if (boxStayExtensionRows.getChildren().isEmpty()) {
            boxStayExtensionRows.getChildren().add(emptyState("Không có khách vãng lai thuê theo giờ đang lưu trú phù hợp để gia hạn."));
        }
    }

    private void rebuildStayActionRows(List<PendingDepositRowDto> source,
                                       VBox target,
                                       TextField text,
                                       ComboBox<String> roomType,
                                       ComboBox<String> bookingType,
                                       String empty,
                                       String actionText,
                                       Consumer<PendingDepositRowDto> action) {
        if (target == null) {
            return;
        }
        target.getChildren().clear();
        source.stream()
                .filter(this::isCheckedInRow)
                .filter(r -> matchesStayFilters(r, text, roomType, bookingType))
                .sorted(Comparator.comparing(PendingDepositRowDto::getExpectedCheckOut, Comparator.nullsLast(Comparator.naturalOrder())))
                .forEach(r -> target.getChildren().add(createStayActionRow(r, actionText, action)));
        if (target.getChildren().isEmpty()) {
            target.getChildren().add(emptyState(empty));
        }
    }

    private Node createStayActionRow(PendingDepositRowDto row, String actionText, Consumer<PendingDepositRowDto> action) {
        HBox line = new HBox(12);
        line.setAlignment(Pos.CENTER_LEFT);
        line.getStyleClass().add("booking-detail-row-card");
        VBox info = new VBox(5);
        HBox.setHgrow(info, Priority.ALWAYS);
        Label top = new Label(displayRoomNameForRow(row) + " · " + nz(row.getReservationDetailId()));
        top.setStyle("-fx-font-size: 14px; -fx-font-weight: 800; -fx-text-fill: #0f172a;");
        Label meta = new Label((isWalkInRow(row) ? "Vãng lai" : "Đặt trước")
                + " · Khách: " + nz(row.getRepresentativeGuestName())
                + " · Trả: " + formatDateTimeOrDash(row.getExpectedCheckOut()));
        meta.setWrapText(true);
        meta.setStyle("-fx-font-size: 12px; -fx-text-fill: #64748b;");
        info.getChildren().addAll(top, meta);
        Button btn = actionButton(actionText, () -> action.accept(row), "primary-btn");
        line.getChildren().addAll(info, btn);
        return line;
    }

    private boolean matchesStayFilters(PendingDepositRowDto row, TextField text, ComboBox<String> roomType, ComboBox<String> bookingType) {
        Optional<String> rt = selectedRoomTypeIdFromCombo(roomType);
        if (rt.isPresent() && !rt.get().equals(roomTypeIdByRoomIdCache.get(row.getRoomId()))) {
            return false;
        }
        if (bookingType != null) {
            int idx = bookingType.getSelectionModel().getSelectedIndex();
            if (idx == 1 && !isPreBookedRow(row)) {
                return false;
            }
            if (idx == 2 && !isWalkInRow(row)) {
                return false;
            }
        }
        String q = text != null && text.getText() != null ? text.getText().trim().toLowerCase(Locale.ROOT) : "";
        if (q.isBlank()) {
            return true;
        }
        String qDigits = digitsOnly(q);
        String haystack = (nz(row.getReservationId()) + " "
                + nz(row.getReservationDetailId()) + " "
                + displayRoomNameForRow(row) + " "
                + nz(row.getRoomId()) + " "
                + nz(row.getRepresentativeGuestName())).toLowerCase(Locale.ROOT);
        return haystack.contains(q)
                || (!qDigits.isBlank() && digitsOnly(row.getRepresentativeGuestPhone()).contains(qDigits));
    }

    private boolean isCheckedInRow(PendingDepositRowDto row) {
        return row != null && "CheckedIn".equalsIgnoreCase(nz(row.getStatusReservationDetail()));
    }

    private boolean isWalkInRow(PendingDepositRowDto row) {
        return row != null && "WalkIn".equalsIgnoreCase(nz(row.getBookingType()));
    }

    private boolean isPreBookedRow(PendingDepositRowDto row) {
        return row != null && "PreBooked".equalsIgnoreCase(nz(row.getBookingType()));
    }

    private boolean isWalkInHourlyRow(PendingDepositRowDto row) {
        return isWalkInRow(row) && Boolean.TRUE.equals(row.getRentalType());
    }

    private void openStayGuestDialog(PendingDepositRowDto row) {
        if (row == null) {
            return;
        }
        Dialog<Guest> dialog = new Dialog<>();
        dialog.setTitle("Thêm khách lưu trú");
        dialog.setHeaderText(displayRoomNameForRow(row) + " · " + nz(row.getReservationDetailId()));
        ButtonType saveType = new ButtonType("Lưu khách", ButtonBar.ButtonData.OK_DONE);
        ButtonType pickType = new ButtonType("Chọn từ danh sách", ButtonBar.ButtonData.OTHER);
        dialog.getDialogPane().getButtonTypes().addAll(saveType, pickType, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(10));
        TextField name = new TextField();
        name.setPromptText("Họ và tên");
        TextField cccd = new TextField();
        cccd.setPromptText("CCCD / Passport");
        TextField phone = new TextField();
        phone.setPromptText("Số điện thoại");
        grid.add(new Label("Họ và tên *"), 0, 0);
        grid.add(name, 1, 0);
        grid.add(new Label("CCCD/Passport *"), 0, 1);
        grid.add(cccd, 1, 1);
        grid.add(new Label("SĐT *"), 0, 2);
        grid.add(phone, 1, 2);
        dialog.getDialogPane().setContent(grid);

        Node pickBtn = dialog.getDialogPane().lookupButton(pickType);
        pickBtn.addEventFilter(ActionEvent.ACTION, e -> {
            e.consume();
            dialog.close();
            openStayGuestPicker(row);
        });
        dialog.setResultConverter(bt -> {
            if (bt != saveType) {
                return null;
            }
            Guest g = new Guest();
            g.setFullName(name.getText() != null ? name.getText().trim() : "");
            g.setIdentityCard(cccd.getText() != null ? cccd.getText().trim() : "");
            g.setPhone(phone.getText() != null ? phone.getText().trim() : "");
            g.setNationality("Việt Nam");
            return g;
        });
        Optional<Guest> result = dialog.showAndWait();
        result.ifPresent(g -> saveAndAttachStayGuest(row, g, true));
    }

    private void openStayGuestPicker(PendingDepositRowDto row) {
        MainShellController shell = MainShellController.getInstance();
        if (shell == null) {
            return;
        }
        pendingStayGuestRow = row;
        suppressBookingOverlayOnGuestReturn = true;
        BookingGuestPickerContext.beginPick(guests -> {
            if (guests != null && !guests.isEmpty() && pendingStayGuestRow != null) {
                saveAndAttachStayGuest(pendingStayGuestRow, guests.get(0), false);
            }
            pendingStayGuestRow = null;
        });
        shell.showCustomerListFromBookingPicker();
    }

    private void saveAndAttachStayGuest(PendingDepositRowDto row, Guest guest, boolean createNew) {
        try {
            if (createNew) {
                guestService.saveGuest(guest, true);
            }
            bookingService.addGuestToStayingDetail(row.getReservationId(), row.getReservationDetailId(), guest.getGuestId(), row.getBookingType());
            ModalUtils.showInfo("Thêm khách lưu trú", "Đã thêm khách vào chi tiết " + row.getReservationDetailId() + ".");
            reloadData();
        } catch (ServiceException ex) {
            ModalUtils.showError("Thêm khách lưu trú", ex.getMessage());
        }
    }

    private Button actionButton(String text, Runnable action, String styleClass) {
        Button btn = new Button(text);
        btn.getStyleClass().add(styleClass);
        btn.setOnAction(e -> action.run());
        return btn;
    }

    private Label emptyState(String text) {
        Label empty = new Label(text);
        empty.setWrapText(true);
        empty.setStyle("-fx-text-fill: #94a3b8; -fx-font-size: 13px; -fx-padding: 14; -fx-background-color: white; -fx-background-radius: 12; -fx-border-color: #e2e8f0; -fx-border-radius: 12;");
        return empty;
    }

    private void rebuildWalkinBoxes(List<PendingDepositRowDto> visibleRows) {
        if (fpWalkinBoxes == null) {
            return;
        }
        // Avoid auto-closing user interactions when layout is rebuilding.
        fpWalkinBoxes.getChildren().clear();

        Map<String, String> roomStatuses = new HashMap<>(roomStatusByIdCache);

        List<String> sortedRooms = ganttRoomIds.stream()
                .filter(roomId -> roomId != null && !roomId.isBlank())
                .sorted(this::compareRoomIdAsc)
                .toList();
        LocalDateTime defaultWalkinStart = LocalDate.now().atStartOfDay();
        LocalDateTime defaultWalkinEnd = LocalDate.now().plusDays(1).atStartOfDay();
        String walkinQuery = txtWalkinRoomSearch != null && txtWalkinRoomSearch.getText() != null
                ? txtWalkinRoomSearch.getText().trim().toLowerCase(Locale.ROOT) : "";
        Optional<String> walkinType = selectedRoomTypeIdFromCombo(cbWalkinRoomType);

        for (String roomId : sortedRooms) {
            String st = roomStatuses.getOrDefault(roomId, "Vacant");
            if (!"Vacant".equalsIgnoreCase(st)) {
                continue;
            }
            if (!walkinQuery.isBlank()) {
                String roomName = displayRoomNameForId(roomId).toLowerCase(Locale.ROOT);
                if (!roomId.toLowerCase(Locale.ROOT).contains(walkinQuery) && !roomName.contains(walkinQuery)) {
                    continue;
                }
            }
            if (walkinType.isPresent() && !walkinType.get().equals(roomTypeIdByRoomIdCache.get(roomId))) {
                continue;
            }
            if (roomConflictsWithReservation(roomId, defaultWalkinStart, defaultWalkinEnd)) {
                continue;
            }
            addWalkinRoomCard(new WalkinBoxContext(roomId, st, WalkinCardMode.EMPTY, null));
        }

        if (fpWalkinBoxes.getChildren().isEmpty()) {
            Label empty = new Label("Hôm nay chưa có phòng trống phù hợp cho khách vãng lai.");
            empty.setStyle("-fx-text-fill: #94a3b8; -fx-font-size: 13px; -fx-padding: 8;");
            fpWalkinBoxes.getChildren().add(empty);
        }
    }

    private static int walkInRowPriority(PendingDepositRowDto r) {
        String s = r.getStatusReservationDetail();
        if (s == null) {
            return 0;
        }
        return switch (s) {
            case "CheckingOut" -> 50;
            case "CheckedIn" -> 40;
            case "Pending" -> 30;
            case "CheckedOut" -> 20;
            case "NoShow" -> 10;
            default -> 0;
        };
    }

    private PendingDepositRowDto pickPrimaryWalkInRow(List<PendingDepositRowDto> forRoom) {
        return forRoom.stream().max(Comparator.comparingInt(BookingController::walkInRowPriority)).orElse(null);
    }

    /**
     * Tab Walk-in chỉ phục vụ phòng trống / vận hành (Dirty…) và luồng Walk-in — ẩn phòng chỉ có khách đặt trước.
     */
    private static boolean shouldSkipWalkinTabRoom(String roomStatus, PendingDepositRowDto walkIn) {
        if (walkIn != null) {
            return false;
        }
        String rs = roomStatus != null ? roomStatus : "Vacant";
        if ("Maintenance".equalsIgnoreCase(rs) || "Cleaning".equalsIgnoreCase(rs) || "Dirty".equalsIgnoreCase(rs)) {
            return true;
        }
        if ("Vacant".equalsIgnoreCase(rs)) {
            return false;
        }
        return "Reserved".equalsIgnoreCase(rs) || "Occupied".equalsIgnoreCase(rs);
    }

    /**
     * Khi phòng đã Vacant mà DB vẫn còn dòng Walk-in CheckedOut (lịch sử), ô chỉ hiển thị trống — không gắn slip cũ.
     */
    private static PendingDepositRowDto walkInRowForDisplay(WalkinCardMode mode, String roomStatus, PendingDepositRowDto walkIn) {
        if (mode == WalkinCardMode.EMPTY
                && walkIn != null
                && "CheckedOut".equals(walkIn.getStatusReservationDetail())
                && "Vacant".equalsIgnoreCase(roomStatus != null ? roomStatus : "")) {
            return null;
        }
        return walkIn;
    }

    private WalkinCardMode resolveWalkinCardMode(String roomStatus, PendingDepositRowDto walkIn) {
        String rs = roomStatus != null ? roomStatus : "Vacant";
        if ("Maintenance".equalsIgnoreCase(rs)) {
            return WalkinCardMode.MAINTENANCE;
        }
        if ("Cleaning".equalsIgnoreCase(rs)) {
            return WalkinCardMode.CLEANING;
        }
        if ("Dirty".equalsIgnoreCase(rs)) {
            return WalkinCardMode.DIRTY;
        }
        if (walkIn != null && "CheckingOut".equals(walkIn.getStatusReservationDetail())) {
            return WalkinCardMode.INSPECTION;
        }
        if (walkIn != null && isActiveWalkInGuestStatus(walkIn.getStatusReservationDetail())) {
            return WalkinCardMode.IN_STAY;
        }
        if (walkIn != null && "CheckedOut".equals(walkIn.getStatusReservationDetail())) {
            if ("Vacant".equalsIgnoreCase(rs)) {
                return WalkinCardMode.EMPTY;
            }
            return WalkinCardMode.WALKIN_PAYMENT;
        }
        if (walkIn != null && "NoShow".equals(walkIn.getStatusReservationDetail())) {
            return WalkinCardMode.NO_SHOW;
        }
        return WalkinCardMode.EMPTY;
    }

    private static boolean isActiveWalkInGuestStatus(String statusRd) {
        if (statusRd == null) {
            return false;
        }
        return switch (statusRd) {
            case "Pending", "CheckedIn" -> true;
            default -> false;
        };
    }

    private void addWalkinRoomCard(WalkinBoxContext ctx) {
        VBox box = new VBox(8);
        box.setPrefWidth(238);
        box.getStyleClass().add("walkin-box-card");
        applyWalkinCardVisualStyle(box, ctx);
        box.setCursor(Cursor.HAND);
        box.setUserData(ctx);

        Label title = new Label(resolveWalkinCardTitle(ctx));
        title.setStyle("-fx-font-size: 15px; -fx-font-weight: 800; -fx-text-fill: #0f172a;");

        String slip = resolveWalkinCardSlip(ctx);
        Label slipLine = new Label(slip);
        slipLine.setStyle("-fx-font-size: 12px; -fx-text-fill: #475569;");
        slipLine.setVisible(!slip.isBlank());
        slipLine.setManaged(!slip.isBlank());

        Label subLine = new Label(resolveWalkinCardSubtitle(ctx));
        subLine.setStyle(resolveWalkinCardSubtitleStyle(ctx));

        Label guestLine = new Label(resolveCardGuestLine(ctx));
        guestLine.setStyle("-fx-font-size: 12px; -fx-text-fill: #334155; -fx-font-weight: 600;");

        Label customerTypeLine = new Label(resolveCardCustomerTypeLine(ctx));
        customerTypeLine.setStyle("-fx-font-size: 11px; -fx-text-fill: #64748b;");

        Label timeLine = new Label(ctx.walkInRow() != null && ctx.walkInRow().getExpectedCheckIn() != null && ctx.walkInRow().getExpectedCheckOut() != null
                ? "Nhận: " + WALKIN_DTF.format(ctx.walkInRow().getExpectedCheckIn())
                + "  |  Trả: " + WALKIN_DTF.format(ctx.walkInRow().getExpectedCheckOut())
                : "Nhận/Trả: —");
        timeLine.setStyle("-fx-font-size: 11px; -fx-text-fill: #64748b;");

        box.getChildren().addAll(title, slipLine, subLine, guestLine, customerTypeLine, timeLine);
        if (ctx.mode() == WalkinCardMode.EMPTY && "Vacant".equalsIgnoreCase(ctx.roomStatus())) {
            Button checkIn = actionButton("Nhận phòng", () -> performWalkInBook(ctx.roomId()), "primary-btn");
            checkIn.setMaxWidth(Double.MAX_VALUE);
            box.getChildren().add(checkIn);
        }
        wireWalkinPrimaryClick(box, e -> onWalkinCardClicked(box, e));
        fpWalkinBoxes.getChildren().add(box);
    }

    private String resolveCardGuestLine(WalkinBoxContext ctx) {
        PendingDepositRowDto row = ctx.walkInRow();
        if (row == null) {
            return "Khách: Phòng trống";
        }
        String rep = row.getRepresentativeGuestName();
        if (rep != null && !rep.isBlank()) {
            return "Khách: " + rep.trim();
        }
        return "Khách: Chưa có thông tin";
    }

    private String resolveCardCustomerTypeLine(WalkinBoxContext ctx) {
        PendingDepositRowDto row = ctx.walkInRow();
        if (row == null) {
            return "Loại khách: Vãng lai";
        }
        if ("PreBooked".equalsIgnoreCase(nz(row.getBookingType()))) {
            return "Loại khách: Đặt trước";
        }
        if ("WalkIn".equalsIgnoreCase(nz(row.getBookingType()))) {
            return "Loại khách: Vãng lai";
        }
        return "Loại khách: —";
    }

    private String resolveWalkinCardTitle(WalkinBoxContext ctx) {
        if (ctx.mode() == WalkinCardMode.EMPTY) {
            return walkinRoomTitleVacant(ctx.roomId());
        }
        if (ctx.walkInRow() != null) {
            return walkinRoomTitle(ctx.walkInRow());
        }
        return walkinRoomTitleVacant(ctx.roomId());
    }

    private String resolveWalkinCardSlip(WalkinBoxContext ctx) {
        return switch (ctx.mode()) {
            case IN_STAY, INSPECTION -> {
                PendingDepositRowDto r = ctx.walkInRow();
                yield r != null && showWalkinDetailSlipForRow(r) ? r.getReservationDetailId() : "";
            }
            case WALKIN_PAYMENT, NO_SHOW -> ctx.walkInRow() != null ? ctx.walkInRow().getReservationDetailId() : "";
            default -> "";
        };
    }

    private String resolveWalkinCardSubtitle(WalkinBoxContext ctx) {
        return switch (ctx.mode()) {
            case EMPTY -> "Phòng trống";
            case IN_STAY, INSPECTION, NO_SHOW -> ctx.walkInRow() != null
                    ? formatWalkinCheckoutSubtitle(ctx.walkInRow())
                    : "—";
            case WALKIN_PAYMENT -> "Chờ thanh toán";
            case DIRTY -> "Cần dọn dẹp";
            case CLEANING -> "Đang dọn dẹp";
            case MAINTENANCE -> "Đang bảo trì";
        };
    }

    private String resolveWalkinCardSubtitleStyle(WalkinBoxContext ctx) {
        String base = "-fx-font-size: 12px; -fx-font-weight: 600;";
        return switch (ctx.mode()) {
            case EMPTY -> base + "-fx-text-fill: #059669;";
            case DIRTY -> base + "-fx-text-fill: #b45309;";
            case CLEANING -> base + "-fx-text-fill: #d97706;";
            case MAINTENANCE -> base + "-fx-text-fill: #dc2626;";
            default -> base + "-fx-text-fill: #1d4ed8;";
        };
    }

    private void applyWalkinCardVisualStyle(VBox box, WalkinBoxContext ctx) {
        clearWalkinStateStyleClasses(box);
        if (box == null) {
            return;
        }
        switch (ctx.mode()) {
            case IN_STAY -> {
                PendingDepositRowDto r = ctx.walkInRow();
                if (r != null) {
                    applyWalkinStateStyleForDetail(box, r.getStatusReservationDetail());
                } else {
                    box.getStyleClass().add("walkin-state--inhouse");
                }
            }
            case EMPTY -> box.getStyleClass().add("walkin-state--vacant");
            case INSPECTION -> box.getStyleClass().add("walkin-state--checkingout");
            case WALKIN_PAYMENT -> box.getStyleClass().add("walkin-state--checkedout");
            case DIRTY -> box.getStyleClass().add("walkin-state--dirty");
            case CLEANING -> box.getStyleClass().add("walkin-state--cleaning");
            case MAINTENANCE -> box.getStyleClass().add("walkin-state--maintenance");
            case NO_SHOW -> box.getStyleClass().add("walkin-state--noshow");
        }
    }

    private void onWalkinCardClicked(VBox box, MouseEvent e) {
        if (e.getButton() != MouseButton.PRIMARY) {
            return;
        }
        Object ud = box.getUserData();
        if (!(ud instanceof WalkinBoxContext ctx)) {
            return;
        }
        e.consume();
        highlightWalkinBox(box, ctx);
        dismissWalkinPopup();
        walkinActionsPopup = new ContextMenu();
        walkinActionsPopup.setAutoHide(true);
        if (!walkinActionsPopup.getStyleClass().contains("walkin-action-popup")) {
            walkinActionsPopup.getStyleClass().add("walkin-action-popup");
        }
        fillWalkinContextMenu(walkinActionsPopup, ctx);
        if (walkinActionsPopup.getItems().isEmpty()) {
            walkinActionsPopup.hide();
            return;
        }
        walkinActionsPopup.show(box, e.getScreenX(), e.getScreenY());
    }

    private void dismissWalkinPopup() {
        if (walkinActionsPopup != null) {
            walkinActionsPopup.hide();
            walkinActionsPopup = null;
        }
    }

    private void dismissGanttPopup() {
        if (ganttActionsPopup != null) {
            ganttActionsPopup.hide();
            ganttActionsPopup = null;
        }
    }

    private void highlightWalkinBox(VBox box, WalkinBoxContext ctx) {
        if (selectedWalkinBox != null) {
            selectedWalkinBox.getStyleClass().remove("walkin-box-selected");
        }
        selectedWalkinBox = box;
        if (box != null) {
            box.getStyleClass().add("walkin-box-selected");
        }
        if (lblWalkinSelection != null) {
            lblWalkinSelection.setText(walkinSelectionSummary(ctx));
        }
        if (fpWalkinActions != null) {
            fpWalkinActions.getChildren().clear();
        }
    }

    private String walkinSelectionSummary(WalkinBoxContext ctx) {
        String name = resolveWalkinCardTitle(ctx);
        String tail = switch (ctx.mode()) {
            case EMPTY -> "Phòng trống — bấm ô để mở menu";
            case IN_STAY -> "Walk-in đang lưu trú";
            case INSPECTION -> "Đang kiểm tra phòng";
            case WALKIN_PAYMENT -> "Chờ thanh toán";
            case DIRTY -> "Dirty — cần dọn";
            case CLEANING -> "Đang dọn";
            case MAINTENANCE -> "Bảo trì";
            case NO_SHOW -> "Vắng mặt (Walk-in)";
        };
        return name + " • " + tail;
    }

    private void fillWalkinContextMenu(ContextMenu m, WalkinBoxContext ctx) {
        m.getItems().clear();
        if (ctx.walkInRow() != null && "PreBooked".equalsIgnoreCase(nz(ctx.walkInRow().getBookingType()))) {
            fillGanttContextMenu(m, ctx.walkInRow());
            return;
        }
        switch (ctx.mode()) {
            case EMPTY -> {
                // Khách vãng lai dùng nút nhận phòng trên ô/phía trên màn hình, không mở menu nhỏ khi bấm phòng trống.
            }
            case IN_STAY -> {
                PendingDepositRowDto row = ctx.walkInRow();
                if (row != null) {
                    m.getItems().add(menu("Thêm dịch vụ", () -> openServiceOrderModal(row)));
                    m.getItems().add(menu("Xem chi tiết", () -> showBookingDetail(row)));
                    if (!isShortHourlyWalkin(row)) {
                        m.getItems().add(menu("Đổi phòng", () -> promptChangeRoom(row)));
                    }
                    m.getItems().add(menu("Gia hạn lưu trú", () -> openStayExtensionModal(row)));
                    m.getItems().add(menu("Kiểm tra phòng", () -> performStartInspection(row)));
                }
            }
            case INSPECTION -> {
                PendingDepositRowDto row = ctx.walkInRow();
                if (row != null) {
                    m.getItems().add(menu("Trả phòng", () -> performCompleteCheckout(row)));
                    m.getItems().add(menu("Phụ thu", () -> showDamageSurchargeDialog(row)));
                }
            }
            case WALKIN_PAYMENT -> {
                PendingDepositRowDto row = ctx.walkInRow();
                if (row != null) {
                    m.getItems().add(menu("Xem chi tiết", () -> showBookingDetail(row)));
                    MenuItem pay = new MenuItem("Thanh toán");
                    boolean ready = safePaymentReady(row.getReservationId());
                    pay.setDisable(!ready);
                    pay.setOnAction(ev -> performIssueInvoice(row));
                    m.getItems().add(pay);
                }
            }
            case DIRTY -> m.getItems().add(menu("Dọn dẹp", () -> performStartRoomCleaning(ctx.roomId())));
            case CLEANING, MAINTENANCE -> m.getItems().add(menu("Phòng đã sẵn sàng", () -> performMarkRoomVacantReady(ctx.roomId())));
            case NO_SHOW -> {
                PendingDepositRowDto row = ctx.walkInRow();
                if (row != null) {
                    m.getItems().add(menu("Xem chi tiết", () -> showBookingDetail(row)));
                }
            }
        }
    }

    private void performStartRoomCleaning(String roomId) {
        try {
            bookingService.startRoomCleaning(roomId);
            ModalUtils.showInfo("Dọn dẹp", "Đã chuyển phòng sang trạng thái đang dọn (Cleaning).");
            reloadData();
        } catch (ServiceException ex) {
            ModalUtils.showError("Dọn dẹp", ex.getMessage());
        }
    }

    private void performMarkRoomVacantReady(String roomId) {
        try {
            bookingService.markRoomVacantReady(roomId);
            ModalUtils.showInfo("Phòng sẵn sàng", "Đã chuyển phòng về trống (Vacant).");
            reloadData();
        } catch (ServiceException ex) {
            ModalUtils.showError("Cập nhật phòng", ex.getMessage());
        }
    }

    private void clearWalkinStateStyleClasses(VBox box) {
        if (box == null) {
            return;
        }
        box.getStyleClass().removeAll(WALKIN_STATE_STYLE_CLASSES);
    }

    private void applyWalkinStateStyleForDetail(VBox box, String statusRd) {
        clearWalkinStateStyleClasses(box);
        if (box == null) {
            return;
        }
        String raw = statusRd != null ? statusRd : "";
        String cls = switch (raw) {
            case "Pending" -> "walkin-state--pending";
            case "CheckedIn" -> "walkin-state--inhouse";
            case "CheckingOut" -> "walkin-state--checkingout";
            case "CheckedOut" -> "walkin-state--checkedout";
            case "NoShow" -> "walkin-state--noshow";
            default -> "walkin-state--pending";
        };
        box.getStyleClass().add(cls);
    }

    private String walkinRoomTitle(PendingDepositRowDto row) {
        if (row == null) {
            return "";
        }
        String n = row.getRoomName();
        if (n != null && !n.isBlank()) {
            return n.trim();
        }
        try {
            return bookingService.resolveRoomDisplayName(row.getRoomId());
        } catch (ServiceException ex) {
            return row.getRoomId() != null ? row.getRoomId() : "";
        }
    }

    private String walkinRoomTitleVacant(String roomId) {
        try {
            return bookingService.resolveRoomDisplayName(roomId);
        } catch (ServiceException ex) {
            return roomId != null ? roomId : "";
        }
    }

    /** Tên hiển thị phòng (Room.roomName), fallback service — không dùng mã nếu có tên. */
    private String displayRoomNameForId(String roomId) {
        if (roomId == null || roomId.isBlank()) {
            return "";
        }
        String cached = roomDisplayNameCache.get(roomId.trim());
        if (cached != null && !cached.isBlank()) {
            return cached;
        }
        try {
            String resolved = bookingService.resolveRoomDisplayName(roomId.trim());
            roomDisplayNameCache.put(roomId.trim(), resolved);
            return resolved;
        } catch (ServiceException ex) {
            return roomId.trim();
        }
    }

    private String displayRoomNameForRow(PendingDepositRowDto row) {
        if (row == null) {
            return "";
        }
        String n = row.getRoomName();
        if (n != null && !n.isBlank()) {
            return n.trim();
        }
        return displayRoomNameForId(row.getRoomId());
    }

    private boolean showWalkinDetailSlipForRow(PendingDepositRowDto row) {
        String norm = normalizeReservationDetailStatus(row.getStatusReservationDetail());
        return "ChoNhanPhong".equals(norm)
                || "DangLuuTru".equals(norm)
                || "DangKiemTraPhong".equals(norm);
    }

    private String formatWalkinCheckoutSubtitle(PendingDepositRowDto row) {
        String norm = normalizeReservationDetailStatus(row.getStatusReservationDetail());
        if ("DaHuy".equals(norm)) {
            return "—";
        }
        if ("VangMat".equals(norm)) {
            if (row.getExpectedCheckOut() != null) {
                return "Vắng mặt • dự kiến trả " + WALKIN_DTF.format(row.getExpectedCheckOut());
            }
            return "Vắng mặt";
        }
        if ("DaTraPhong".equals(norm)) {
            if (row.getExpectedCheckOut() != null) {
                return "Đã trả • " + WALKIN_DTF.format(row.getExpectedCheckOut());
            }
            return "Đã trả phòng";
        }
        if (row.getExpectedCheckOut() != null) {
            return "Giờ trả (dự kiến): " + WALKIN_DTF.format(row.getExpectedCheckOut());
        }
        return "—";
    }

    private void wireWalkinPrimaryClick(VBox box, Consumer<MouseEvent> onClick) {
        box.addEventFilter(MouseEvent.MOUSE_CLICKED, e -> {
            if (e.getButton() == MouseButton.PRIMARY) {
                onClick.accept(e);
            }
        });
    }

    private boolean overlapsGanttWindow(PendingDepositRowDto row) {
        LocalDate winEnd = ganttStartDate.plusDays(ganttDaysVisible);
        if (row.getExpectedCheckIn() == null || row.getExpectedCheckOut() == null) {
            return true;
        }
        LocalDate ci = row.getExpectedCheckIn().toLocalDate();
        LocalDate co = row.getExpectedCheckOut().toLocalDate();
        return ci.isBefore(winEnd) && !co.isBefore(ganttStartDate);
    }

    private void renderPreBookedBlocks(List<PendingDepositRowDto> preBookedRows, List<String> roomOrder) {
        Map<String, Integer> roomToRow = new HashMap<>();
        for (int i = 0; i < roomOrder.size(); i++) {
            roomToRow.put(roomOrder.get(i), i);
        }

        for (PendingDepositRowDto row : preBookedRows) {
            if (!overlapsGanttWindow(row)) {
                continue;
            }
            Integer rIdx = roomToRow.get(row.getRoomId());
            if (rIdx == null) {
                continue;
            }
            int rawStart = dateOffset(ganttStartDate, row.getExpectedCheckIn());
            int rawEnd = dateOffset(ganttStartDate, row.getExpectedCheckOut());
            int endBar = Math.max(rawStart + 1, rawEnd);
            if (endBar <= 0 || rawStart >= ganttDaysVisible) {
                continue;
            }
            int startOffset = Math.max(0, rawStart);
            int endOffset = Math.min(ganttDaysVisible, endBar);

            double xPos = startOffset * dayColumnWidth;
            double endPos = endOffset * dayColumnWidth;
            double width = Math.max(40, endPos - xPos - 6);

            HBox block = new HBox();
            block.setAlignment(Pos.CENTER_LEFT);
            block.getStyleClass().add("booking-block");
            refreshBlockStyle(block, row.getStatusReservationDetail());
            block.setPrefWidth(width);
            block.setPrefHeight(GANTT_BLOCK_H_DEFAULT);
            block.setCursor(Cursor.HAND);

            if (width > 40) {
                Label lblText = new Label(displayGanttBlockText(row));
                lblText.getStyleClass().add("booking-text");
                block.getChildren().add(lblText);
            }

            AnchorPane.setLeftAnchor(block, xPos + 3);
            AnchorPane.setTopAnchor(block, rIdx * ROW_HEIGHT + GANTT_BLOCK_TOP_DEFAULT);
            block.getProperties().put(PROP_GANTT_ROW, rIdx);

            wireBlockInteraction(block, row);
            timelineArea.getChildren().add(block);
        }
    }

    private String displayGanttBlockText(PendingDepositRowDto row) {
        String detailId = row.getReservationDetailId();
        if (detailId != null && !detailId.isBlank()) {
            return detailId.trim();
        }
        return displayRoomNameForRow(row);
    }

    private String mapReservationStatusVi(String raw) {
        String st = nz(raw);
        return switch (st) {
            case "Pending" -> "Chờ nhận phòng";
            case "CheckedIn" -> "Đang lưu trú";
            case "CheckingOut" -> "Đang kiểm tra phòng";
            case "CheckedOut" -> "Đã trả phòng";
            case "Cancelled" -> "Đã hủy";
            case "NoShow" -> "Vắng mặt";
            default -> st.isBlank() ? "—" : st;
        };
    }

    private String mapBookingTypeVi(String raw) {
        String type = nz(raw);
        return switch (type) {
            case "PreBooked" -> "Khách đặt trước";
            case "WalkIn" -> "Khách vãng lai";
            default -> type.isBlank() ? "—" : type;
        };
    }


    private void setGanttBlockVerticalForSelection(HBox block, boolean selected) {
        if (block == null || timelineArea == null) {
            return;
        }
        Object rv = block.getProperties().get(PROP_GANTT_ROW);
        if (!(rv instanceof Integer rIdx) || rIdx < 0) {
            return;
        }
        double top = rIdx * ROW_HEIGHT + (selected ? GANTT_BLOCK_TOP_WHEN_BAR : GANTT_BLOCK_TOP_DEFAULT);
        AnchorPane.setTopAnchor(block, top);
        block.setPrefHeight(selected ? GANTT_BLOCK_H_SELECTED : GANTT_BLOCK_H_DEFAULT);
    }

    private void refreshBlockStyle(HBox block, String statusRd) {
        String normalized = normalizeReservationDetailStatus(statusRd);
        block.getStyleClass().removeAll(
                "status-dat-truoc",
                "status-dang-o",
                "status-dang-kiem-tra",
                "status-da-tra",
                "status-da-huy",
                "status-vang-mat"
        );
        switch (normalized) {
            case "ChoNhanPhong" -> block.getStyleClass().add("status-dat-truoc");
            case "DangLuuTru" -> block.getStyleClass().add("status-dang-o");
            case "DangKiemTraPhong" -> block.getStyleClass().add("status-dang-kiem-tra");
            case "DaTraPhong" -> block.getStyleClass().add("status-da-tra");
            case "DaHuy" -> block.getStyleClass().add("status-da-huy");
            case "VangMat" -> block.getStyleClass().add("status-vang-mat");
            default -> block.getStyleClass().add("status-dat-truoc");
        }
    }

    /**
     * Maps {@code ReservationDetail.statusRD} (final.sql) to Gantt style bucket (same labels as {@code main_mau}).
     */
    private String normalizeReservationDetailStatus(String raw) {
        if (raw == null || raw.isBlank()) {
            return "ChoNhanPhong";
        }
        return switch (raw) {
            case "Pending" -> "ChoNhanPhong";
            case "CheckedIn" -> "DangLuuTru";
            case "CheckingOut" -> "DangKiemTraPhong";
            case "CheckedOut" -> "DaTraPhong";
            case "Cancelled" -> "DaHuy";
            case "NoShow" -> "VangMat";
            default -> "ChoNhanPhong";
        };
    }

    private void wireBlockInteraction(HBox block, PendingDepositRowDto row) {
        block.setOnContextMenuRequested(e -> {
            e.consume();
            showGanttContextMenuAt(block, row, e.getScreenX(), e.getScreenY());
        });
        block.setOnMouseClicked(e -> {
            if (e.getButton() == MouseButton.PRIMARY) {
                e.consume();
                showGanttContextMenuAt(block, row, e.getScreenX(), e.getScreenY());
            }
        });
    }

    private void showGanttContextMenuAt(HBox block, PendingDepositRowDto row, double screenX, double screenY) {
        dismissGanttPopup();
        selectGanttBooking(block, row);
        ganttActionsPopup = new ContextMenu();
        ganttActionsPopup.setAutoHide(true);
        if (!ganttActionsPopup.getStyleClass().contains("gantt-action-popup")) {
            ganttActionsPopup.getStyleClass().add("gantt-action-popup");
        }
        fillGanttContextMenu(ganttActionsPopup, row);
        ganttActionsPopup.show(block, screenX, screenY);
    }

    private void fillGanttContextMenu(ContextMenu m, PendingDepositRowDto row) {
        m.getItems().clear();
        if (row == null) {
            return;
        }
        String norm = normalizeReservationDetailStatus(row.getStatusReservationDetail());
        switch (norm) {
            case "ChoNhanPhong" -> {
                m.getItems().add(menu("Nhận phòng", () -> performPreBookedCheckIn(row)));
                m.getItems().add(menu("Đổi phòng", () -> promptChangeRoom(row)));
                m.getItems().add(menu("Hủy phòng", () -> performCancelPending(row)));
                m.getItems().add(menu("Vắng mặt", () -> performNoShow(row)));
                m.getItems().add(menu("Xem chi tiết", () -> showBookingDetail(row)));
            }
            case "DangLuuTru" -> {
                m.getItems().add(menu("Thêm dịch vụ", () -> openServiceOrderModal(row)));
                if (!isShortHourlyWalkin(row)) {
                    m.getItems().add(menu("Đổi phòng", () -> promptChangeRoom(row)));
                }
                m.getItems().add(menu("Kiểm tra phòng", () -> performStartInspection(row)));
                m.getItems().add(menu("Xem chi tiết", () -> showBookingDetail(row)));
            }
            case "DangKiemTraPhong" -> {
                m.getItems().add(menu("Trả phòng", () -> performCompleteCheckout(row)));
                m.getItems().add(menu("Phụ thu", () -> showDamageSurchargeDialog(row)));
            }
            case "DaTraPhong" -> {
                m.getItems().add(menu("Xem chi tiết", () -> showBookingDetail(row)));
                MenuItem pay = new MenuItem("Thanh toán");
                boolean ready = safePaymentReady(row.getReservationId());
                pay.setDisable(!ready);
                if (!ready) {
                    pay.setStyle("-fx-opacity: 0.55;");
                }
                pay.setOnAction(ev -> performIssueInvoice(row));
                m.getItems().add(pay);
            }
            case "DaHuy", "VangMat" -> m.getItems().add(menu("Xem chi tiết", () -> showBookingDetail(row)));
            default -> m.getItems().add(menu("Xem chi tiết", () -> showBookingDetail(row)));
        }
    }

    private void clearGanttSelection() {
        dismissGanttPopup();
        if (selectedGanttBlock != null) {
            setGanttBlockVerticalForSelection(selectedGanttBlock, false);
            selectedGanttBlock.getStyleClass().remove("gantt-block-selected");
            selectedGanttBlock = null;
        }
        if (fpGanttActions != null) {
            fpGanttActions.getChildren().clear();
        }
    }

    private void clearWalkinSelection() {
        dismissWalkinPopup();
        if (selectedWalkinBox != null) {
            selectedWalkinBox.getStyleClass().remove("walkin-box-selected");
            selectedWalkinBox = null;
        }
        if (fpWalkinActions != null) {
            fpWalkinActions.getChildren().clear();
        }
        if (lblWalkinSelection != null) {
            lblWalkinSelection.setText("Chọn một ô phòng để mở menu thao tác.");
        }
    }

    private void selectGanttBooking(HBox block, PendingDepositRowDto row) {
        if (selectedGanttBlock != null) {
            setGanttBlockVerticalForSelection(selectedGanttBlock, false);
            selectedGanttBlock.getStyleClass().remove("gantt-block-selected");
        }
        selectedGanttBlock = block;
        if (block != null) {
            block.getStyleClass().add("gantt-block-selected");
            setGanttBlockVerticalForSelection(block, false);
        }
    }

    private boolean safePaymentReady(String reservationId) {
        try {
            return bookingService.isReservationReadyForPayment(reservationId);
        } catch (ServiceException ex) {
            return false;
        }
    }

    private MenuItem menu(String title, Runnable action) {
        MenuItem m = new MenuItem(title);
        m.setOnAction(e -> action.run());
        return m;
    }

    private void showBookingDetail(PendingDepositRowDto row) {
        if (row != null && row.getReservationId() != null && !row.getReservationId().isBlank()) {
            showReservationDetailOverlay(row.getReservationId());
            return;
        }
        if (overlayBookingDetail != null) {
            pendingBookingDetailRow = row;
            setDetailValue(lblDetailReservationDetailId, row.getReservationDetailId());
            setDetailValue(lblDetailReservationId, row.getReservationId());
            setDetailValue(lblDetailRoom, displayRoomNameForRow(row));
            setDetailValue(lblDetailBookingType, "WalkIn".equalsIgnoreCase(row.getBookingType()) ? "Khách vãng lai" : "Khách đặt trước");
            setDetailValue(lblDetailStatus, mapReservationStatusVi(row.getStatusReservationDetail()));
            setDetailValue(lblDetailExpectedCheckIn, formatDateTimeOrDash(row.getExpectedCheckIn()));
            setDetailValue(lblDetailExpectedCheckOut, formatDateTimeOrDash(row.getExpectedCheckOut()));
            setDetailValue(lblDetailPrice, formatMoneyOrDash(row.getActualRentalPrice()));
            setDetailValue(lblDetailDeposit, formatMoneyOrDash(row.getTotalDepositCollected()));
            boolean canAddSvc = "CheckedIn".equals(row.getStatusReservationDetail());
            if (btnAddServiceFromBookingDetail != null) {
                btnAddServiceFromBookingDetail.setVisible(canAddSvc);
                btnAddServiceFromBookingDetail.setManaged(canAddSvc);
            }
            overlayBookingDetail.setVisible(true);
            overlayBookingDetail.toFront();
            return;
        }
        String msg = """
                Mã chi tiết: %s
                Mã đặt: %s
                Phòng: %s
                Loại: %s
                Trạng thái: %s
                Nhận dự kiến: %s
                Trả dự kiến: %s
                Giá thuê: %s
                Cọc đã ghi nhận: %s
                """.formatted(
                nz(row.getReservationDetailId()),
                nz(row.getReservationId()),
                displayRoomNameForRow(row),
                "WalkIn".equalsIgnoreCase(row.getBookingType()) ? "Khách vãng lai" : "Khách đặt trước",
                mapReservationStatusVi(row.getStatusReservationDetail()),
                formatDateTimeOrDash(row.getExpectedCheckIn()),
                formatDateTimeOrDash(row.getExpectedCheckOut()),
                formatMoneyOrDash(row.getActualRentalPrice()),
                formatMoneyOrDash(row.getTotalDepositCollected())
        );
        ModalUtils.showInfo("Chi tiết đặt phòng", msg);
    }

    private void showReservationDetailOverlay(String reservationId) {
        if (overlayBookingDetail == null || reservationId == null || reservationId.isBlank()) {
            return;
        }
        List<PendingDepositRowDto> details = loadedRowsCache.stream()
                .filter(r -> reservationId.equalsIgnoreCase(nz(r.getReservationId())))
                .sorted(Comparator.comparing(PendingDepositRowDto::getRoomId, Comparator.nullsLast(String::compareToIgnoreCase)))
                .toList();
        if (details.isEmpty()) {
            ModalUtils.showError("Chi tiết đặt phòng", "Không tìm thấy chi tiết của phiếu " + reservationId + ".");
            return;
        }
        PendingDepositRowDto first = details.get(0);
        pendingBookingDetailRow = first;
        setDetailValue(lblDetailReservationDetailId, details.size() + " phòng");
        setDetailValue(lblDetailReservationId, reservationId);
        setDetailValue(lblDetailRoom, details.stream().map(this::displayRoomNameForRow).collect(Collectors.joining(", ")));
        setDetailValue(lblDetailBookingType, "WalkIn".equalsIgnoreCase(first.getBookingType()) ? "Khách vãng lai" : "Khách đặt trước");
        setDetailValue(lblDetailStatus, summarizeReservationStatuses(details));
        setDetailValue(lblDetailExpectedCheckIn, formatDateTimeOrDash(first.getExpectedCheckIn()));
        setDetailValue(lblDetailExpectedCheckOut, formatDateTimeOrDash(first.getExpectedCheckOut()));
        BigDecimal totalPrice = details.stream()
                .map(PendingDepositRowDto::getActualRentalPrice)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalDeposit = details.stream()
                .map(PendingDepositRowDto::getTotalDepositCollected)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        setDetailValue(lblDetailPrice, formatMoneyOrDash(totalPrice));
        setDetailValue(lblDetailDeposit, formatMoneyOrDash(totalDeposit));
        if (lblBookingDetailOverlayTitle != null) {
            lblBookingDetailOverlayTitle.setText("CHI TIẾT PHIẾU ĐẶT PHÒNG " + reservationId);
        }
        if (btnAddServiceFromBookingDetail != null) {
            btnAddServiceFromBookingDetail.setVisible(false);
            btnAddServiceFromBookingDetail.setManaged(false);
        }
        if (boxBookingDetailRows != null) {
            boxBookingDetailRows.getChildren().clear();
            for (PendingDepositRowDto detail : details) {
                boxBookingDetailRows.getChildren().add(createReservationDetailLine(detail));
            }
        }
        overlayBookingDetail.setVisible(true);
        overlayBookingDetail.toFront();
    }

    private String summarizeReservationStatuses(List<PendingDepositRowDto> details) {
        return details.stream()
                .map(r -> mapReservationStatusVi(r.getStatusReservationDetail()))
                .distinct()
                .collect(Collectors.joining(", "));
    }

    private Node createReservationDetailLine(PendingDepositRowDto row) {
        VBox line = new VBox(8);
        line.setStyle("-fx-background-color: #f8fafc; -fx-border-color: #e2e8f0; -fx-border-radius: 12; -fx-background-radius: 12; -fx-padding: 12 14;");
        HBox top = new HBox(10);
        top.setAlignment(Pos.CENTER_LEFT);
        Label room = new Label(displayRoomNameForRow(row));
        room.setStyle("-fx-font-size: 14px; -fx-font-weight: 900; -fx-text-fill: #0f172a;");
        Label status = new Label(mapReservationStatusVi(row.getStatusReservationDetail()));
        status.setStyle("-fx-background-color: #eef2ff; -fx-background-radius: 999; -fx-padding: 3 9; -fx-text-fill: #4338ca; -fx-font-weight: 800; -fx-font-size: 11px;");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        top.getChildren().addAll(room, status, spacer);

        Label meta = new Label("Mã chi tiết: " + nz(row.getReservationDetailId())
                + "    Nhận: " + formatDateTimeOrDash(row.getExpectedCheckIn())
                + "    Trả: " + formatDateTimeOrDash(row.getExpectedCheckOut())
                + "    Giá: " + formatMoneyOrDash(row.getActualRentalPrice())
                + "    Cọc: " + formatMoneyOrDash(row.getTotalDepositCollected()));
        meta.setWrapText(true);
        meta.setStyle("-fx-text-fill: #475569; -fx-font-size: 12px; -fx-font-weight: 600;");

        HBox actions = new HBox(8);
        actions.setAlignment(Pos.CENTER_RIGHT);
        if ("CheckedIn".equalsIgnoreCase(nz(row.getStatusReservationDetail()))) {
            Button svc = actionButton("Thêm dịch vụ", () -> {
                closeBookingDetailOverlay(null);
                openServiceOrderModal(row);
            }, "booking-soft-btn");
            actions.getChildren().add(svc);
        }
        Button change = actionButton("Đổi phòng", () -> {
            closeBookingDetailOverlay(null);
            promptChangeRoom(row);
        }, "booking-neutral-btn");
        Button cancel = actionButton("Hủy phòng", () -> {
            closeBookingDetailOverlay(null);
            performCancelPending(row);
        }, "booking-danger-btn");
        boolean canBeforeCheckin = "Pending".equalsIgnoreCase(nz(row.getStatusReservationDetail()));
        change.setDisable(!canBeforeCheckin);
        cancel.setDisable(!canBeforeCheckin);
        actions.getChildren().addAll(change, cancel);
        line.getChildren().addAll(top, meta, createServiceUsageList(row), actions);
        return line;
    }

    private Node createServiceUsageList(PendingDepositRowDto row) {
        VBox box = new VBox(6);
        box.setStyle("-fx-background-color: #ffffff; -fx-border-color: #e5e7eb; -fx-border-radius: 10; -fx-background-radius: 10; -fx-padding: 10 12;");

        Label title = new Label("Dịch vụ đã gọi");
        title.setStyle("-fx-text-fill: #526dff; -fx-font-size: 12px; -fx-font-weight: 900;");
        box.getChildren().add(title);

        List<ServiceUsageSummary> usages;
        try {
            usages = bookingService.listServiceUsagesForDetail(row.getReservationDetailId());
        } catch (ServiceException e) {
            Label err = new Label(e.getMessage());
            err.setWrapText(true);
            err.setStyle("-fx-text-fill: #ef4444; -fx-font-size: 11px; -fx-font-weight: 700;");
            box.getChildren().add(err);
            return box;
        }

        if (usages.isEmpty()) {
            Label empty = new Label("Chưa ghi nhận dịch vụ.");
            empty.setStyle("-fx-text-fill: #94a3b8; -fx-font-size: 11px; -fx-font-weight: 700;");
            box.getChildren().add(empty);
            return box;
        }

        for (ServiceUsageSummary usage : usages) {
            HBox item = new HBox(10);
            item.setAlignment(Pos.CENTER_LEFT);
            Label name = new Label(nz(usage.serviceName()) + " x" + usage.quantity());
            name.setWrapText(true);
            name.setStyle("-fx-text-fill: #0f172a; -fx-font-size: 12px; -fx-font-weight: 800;");
            HBox.setHgrow(name, Priority.ALWAYS);
            Label time = new Label(formatDateTimeOrDash(usage.usageTime()));
            time.setStyle("-fx-text-fill: #94a3b8; -fx-font-size: 11px; -fx-font-weight: 700;");
            Label amount = new Label(formatMoneyOrDash(usage.totalAmount()));
            amount.setStyle("-fx-text-fill: #0f172a; -fx-font-size: 12px; -fx-font-weight: 900;");
            item.getChildren().addAll(name, time, amount);
            box.getChildren().add(item);
        }
        return box;
    }

    @FXML
    public void closeBookingDetailOverlay(ActionEvent event) {
        pendingBookingDetailRow = null;
        if (boxBookingDetailRows != null) {
            boxBookingDetailRows.getChildren().clear();
        }
        if (btnAddServiceFromBookingDetail != null) {
            btnAddServiceFromBookingDetail.setVisible(false);
            btnAddServiceFromBookingDetail.setManaged(false);
        }
        if (overlayBookingDetail != null) {
            overlayBookingDetail.setVisible(false);
        }
    }

    @FXML
    public void handleAddServiceFromBookingDetail(ActionEvent event) {
        if (pendingBookingDetailRow == null) {
            return;
        }
        PendingDepositRowDto row = pendingBookingDetailRow;
        if (overlayBookingDetail != null) {
            overlayBookingDetail.setVisible(false);
        }
        openServiceOrderModal(row);
    }

    private void setDetailValue(Label target, String value) {
        if (target != null) {
            target.setText(value == null || value.isBlank() ? "—" : value.trim());
        }
    }

    private String formatDateTimeOrDash(LocalDateTime value) {
        return value == null ? "—" : value.format(DTF_DATETIME_UI);
    }

    private String formatMoneyOrDash(BigDecimal amount) {
        if (amount == null) {
            return "—";
        }
        return vndFormat.format(amount) + "đ";
    }

    private static String digitsOnly(String raw) {
        return raw == null ? "" : raw.replaceAll("\\D+", "");
    }

    private int dateOffset(LocalDate startDate, LocalDateTime dateTime) {
        if (dateTime == null) {
            return 0;
        }
        return (int) ChronoUnit.DAYS.between(startDate, dateTime.toLocalDate());
    }

    private int compareRoomIdAsc(String a, String b) {
        int an = trailingNumber(a);
        int bn = trailingNumber(b);
        if (an != bn) {
            return Integer.compare(an, bn);
        }
        return a.compareToIgnoreCase(b);
    }

    private int trailingNumber(String roomId) {
        if (roomId == null) {
            return Integer.MAX_VALUE;
        }
        String digits = roomId.replaceAll("\\D+", "");
        if (digits.isEmpty()) {
            return Integer.MAX_VALUE;
        }
        try {
            return Integer.parseInt(digits);
        } catch (NumberFormatException ex) {
            return Integer.MAX_VALUE;
        }
    }

    /* ========== Optional FXML: ReservationBoardView.fxml (same controller) — extra handlers ========== */

    @FXML
    public void handlePrevDate(ActionEvent event) {
        ganttStartDate = ganttStartDate.minusDays(ganttDaysVisible);
        if (datePickerSearch != null) {
            datePickerSearch.setValue(ganttStartDate);
        }
        rebuildBookingLikeVisuals();
    }

    @FXML
    public void handleNextDate(ActionEvent event) {
        ganttStartDate = ganttStartDate.plusDays(ganttDaysVisible);
        if (datePickerSearch != null) {
            datePickerSearch.setValue(ganttStartDate);
        }
        rebuildBookingLikeVisuals();
    }

    @FXML
    public void handleDateJump(ActionEvent event) {
        if (datePickerSearch != null && datePickerSearch.getValue() != null) {
            ganttStartDate = datePickerSearch.getValue();
            rebuildBookingLikeVisuals();
        }
    }

    @FXML
    public void closeCheckoutModal(ActionEvent event) {
        if (overlayCheckout != null) {
            overlayCheckout.setVisible(false);
        }
    }

    @FXML
    public void confirmCheckout(ActionEvent event) {
        ModalUtils.showInfo("Trả phòng", "Overlay checkout (main_mau) — nối tổng hợp tiền + Invoice theo implemented_plan / final.sql ở bước sau.");
        closeCheckoutModal(null);
    }

    @FXML
    public void handleCheckCustomer(ActionEvent event) {
        String keyword = txtSearchPhone != null ? txtSearchPhone.getText() : null;
        if (keyword == null || keyword.trim().isBlank()) {
            ModalUtils.showError("Tra cứu khách", "Nhập SĐT hoặc CCCD để tra cứu.");
            return;
        }
        try {
            List<Guest> guests = guestService.searchGuests(keyword.trim(), 20);
            if (guests.isEmpty()) {
                modalSelectedGuest = null;
                if (lblSearchStatus != null) {
                    lblSearchStatus.setText("Không tìm thấy khách khớp SĐT/CCCD.");
                }
                return;
            }
            Guest best = guests.stream()
                    .filter(g -> keyword.trim().equalsIgnoreCase(nz(g.getPhone()))
                            || keyword.trim().equalsIgnoreCase(nz(g.getIdentityCard())))
                    .findFirst()
                    .orElse(guests.get(0));
            if (best.getGuestId() == null || best.getGuestId().isBlank()) {
                ModalUtils.showError("Tra cứu khách", "Khách tìm được chưa có mã trong hệ thống — lưu hồ sơ khách trước khi thêm vào phiếu.");
                return;
            }
            if (isGuestAlreadyOnList(best)) {
                if (lblSearchStatus != null) {
                    lblSearchStatus.setText("Khách đã có trong danh sách trên phiếu.");
                }
                scrollNewBookingModalToCustomerSection();
                return;
            }
            addModalGuestRow(modalGuestRows.isEmpty(), best);
            ensureExactlyOneRepresentative();
            refreshLeaderGuestForReceipt();
            if (lblSearchStatus != null) {
                lblSearchStatus.setText("Đã thêm khách: " + nz(best.getFullName()));
            }
            scrollNewBookingModalToCustomerSection();
        } catch (ServiceException ex) {
            ModalUtils.showError("Tra cứu khách", ex.getMessage());
        }
    }

    private void clearModalGuestRows() {
        modalGuestRows.clear();
        if (vboxModalGuestRows != null) {
            vboxModalGuestRows.getChildren().clear();
        }
    }

    private void addModalGuestRow(boolean leader, Guest fromDb) {
        if (vboxModalGuestRows == null || fromDb == null) {
            return;
        }
        ModalGuestRow r = new ModalGuestRow(leader, fromDb);
        modalGuestRows.add(r);
        vboxModalGuestRows.getChildren().add(r.root);
    }

    private boolean isGuestAlreadyOnList(Guest g) {
        if (g == null || g.getGuestId() == null || g.getGuestId().isBlank()) {
            return false;
        }
        for (ModalGuestRow r : modalGuestRows) {
            if (g.getGuestId().equals(r.guestId)) {
                return true;
            }
        }
        return false;
    }

    private void ensureExactlyOneRepresentative() {
        if (modalGuestRows.isEmpty()) {
            return;
        }
        List<ModalGuestRow> leaders = modalGuestRows.stream().filter(r -> r.chkRep.isSelected()).toList();
        if (leaders.isEmpty()) {
            suppressLeaderCascade = true;
            try {
                modalGuestRows.get(0).chkRep.setSelected(true);
            } finally {
                suppressLeaderCascade = false;
            }
            return;
        }
        if (leaders.size() > 1) {
            suppressLeaderCascade = true;
            try {
                for (int i = 1; i < leaders.size(); i++) {
                    leaders.get(i).chkRep.setSelected(false);
                }
            } finally {
                suppressLeaderCascade = false;
            }
        }
    }

    private String validateGuestRowsForBooking() {
        if (vboxModalGuestRows == null || modalGuestRows.isEmpty()) {
            return "Thêm ít nhất một khách trên phiếu.";
        }
        long leaders = modalGuestRows.stream().filter(r -> r.chkRep.isSelected()).count();
        if (leaders != 1) {
            return "Chọn đúng một khách đại diện (ô «Đại diện»).";
        }
        for (ModalGuestRow r : modalGuestRows) {
            if (r.guestId == null || r.guestId.isBlank()) {
                return "Mỗi khách phải được chọn từ tra cứu hoặc module Khách hàng (có mã khách).";
            }
            if (r.tfName.getText() == null || r.tfName.getText().isBlank()) {
                return "Thiếu họ tên trên một dòng khách — kiểm tra dữ liệu khách hàng.";
            }
            if (r.tfCccd.getText() == null || r.tfCccd.getText().isBlank()) {
                return "Thiếu CCCD / hộ chiếu trên một dòng khách — cập nhật hồ sơ khách trước.";
            }
            if (r.tfPhone.getText() == null || r.tfPhone.getText().isBlank()) {
                return "Thiếu SĐT trên một dòng khách — cập nhật hồ sơ khách trước.";
            }
        }
        return null;
    }

    private String resolveGuestIdForRow(ModalGuestRow r) throws ServiceException {
        if (r.guestId != null && !r.guestId.isBlank()) {
            return r.guestId.trim();
        }
        throw new ServiceException("Khách trên phiếu phải có mã trong hệ thống — không tạo khách mới từ modal đặt phòng.");
    }

    private void persistReservationGuestDetails(String reservationId, String bookingType) throws ServiceException {
        List<ReservationGuestRoleAssignment> assigns = new ArrayList<>();
        for (ModalGuestRow r : modalGuestRows) {
            String gid = resolveGuestIdForRow(r);
            assigns.add(new ReservationGuestRoleAssignment(gid, r.chkRep.isSelected()));
        }
        bookingService.attachGuestsToReservation(reservationId, bookingType, assigns);
    }

    private void refreshLeaderGuestForReceipt() {
        modalGuestRows.stream().filter(r -> r.chkRep.isSelected()).findFirst().ifPresentOrElse(r -> {
            try {
                if (r.guestId != null && !r.guestId.isBlank()) {
                    modalSelectedGuest = guestService.findById(r.guestId).orElse(buildGuestFromRow(r));
                } else {
                    modalSelectedGuest = buildGuestFromRow(r);
                }
            } catch (ServiceException e) {
                modalSelectedGuest = buildGuestFromRow(r);
            }
        }, () -> modalSelectedGuest = null);
    }

    private Guest buildGuestFromRow(ModalGuestRow r) {
        Guest g = new Guest();
        g.setGuestId(r.guestId);
        g.setFullName(r.tfName.getText() != null ? r.tfName.getText().trim() : "");
        g.setIdentityCard(r.tfCccd.getText() != null ? r.tfCccd.getText().trim() : "");
        g.setPhone(r.tfPhone.getText() != null ? r.tfPhone.getText().trim() : "");
        g.setEmail(null);
        g.setNationality(r.tfNat.getText() != null && !r.tfNat.getText().isBlank() ? r.tfNat.getText().trim() : "Việt Nam");
        return g;
    }

    /** Bản sao khách đại diện để điền phiếu thu cọc sau khi đóng modal (không phụ thuộc state UI modal). */
    private Guest snapshotRepresentativeGuest() {
        Guest src = modalSelectedGuest;
        if (src == null) {
            return null;
        }
        Guest g = new Guest();
        g.setGuestId(src.getGuestId());
        g.setFullName(src.getFullName());
        g.setIdentityCard(src.getIdentityCard());
        g.setPhone(src.getPhone());
        g.setEmail(src.getEmail());
        g.setGuestAddress(src.getGuestAddress());
        g.setGender(src.getGender());
        g.setDateOfBirth(src.getDateOfBirth());
        g.setNationality(src.getNationality());
        return g;
    }

    private Guest enrichGuestFromDatabase(Guest snap) {
        if (snap == null) {
            return null;
        }
        String gid = snap.getGuestId();
        if (gid == null || gid.isBlank()) {
            return snap;
        }
        try {
            return guestService.findById(gid.trim()).orElse(snap);
        } catch (ServiceException ignored) {
            return snap;
        }
    }

    private static void applyReceiptValueStyle(Label lbl) {
        if (lbl == null) {
            return;
        }
        if (!lbl.getStyleClass().contains("deposit-receipt-value")) {
            lbl.getStyleClass().add("deposit-receipt-value");
        }
    }

    private void populateReceiptRoomTable(BookingStayEstimate est, List<String> roomIdsSnap) {
        if (vboxReceiptRoomRows == null) {
            return;
        }
        vboxReceiptRoomRows.getChildren().clear();
        HBox header = new HBox(10);
        header.setAlignment(Pos.CENTER_LEFT);
        header.setPadding(new Insets(0, 0, 6, 0));
        Label hRoom = new Label("PHÒNG");
        hRoom.setMinWidth(115);
        hRoom.setStyle("-fx-text-fill: #94a3b8; -fx-font-size: 11px;");
        Label hType = new Label("LOẠI PHÒNG");
        hType.setMinWidth(130);
        hType.setStyle("-fx-text-fill: #94a3b8; -fx-font-size: 11px;");
        Label hReceipt = new Label("MÃ PHIẾU THU");
        hReceipt.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(hReceipt, Priority.ALWAYS);
        hReceipt.setStyle("-fx-text-fill: #94a3b8; -fx-font-size: 11px;");
        Label hAmt = new Label("TIỀN CỌC THU");
        hAmt.setMinWidth(130);
        hAmt.setStyle("-fx-text-fill: #94a3b8; -fx-font-size: 11px;");
        header.getChildren().addAll(hRoom, hType, hReceipt, hAmt);
        vboxReceiptRoomRows.getChildren().add(header);
        for (int i = 0; i < pendingDepositSplits.size(); i++) {
            PendingDepositSplit split = pendingDepositSplits.get(i);
            HBox row = new HBox(10);
            row.setAlignment(Pos.CENTER_LEFT);
            row.setPadding(new Insets(2, 0, 2, 0));
            String roomId = roomIdsSnap != null && i < roomIdsSnap.size() ? roomIdsSnap.get(i) : "";
            BookingStayEstimateLine line = est != null && i < est.lines().size() ? est.lines().get(i) : null;
            Label room = new Label(line != null && line.roomDisplayName() != null && !line.roomDisplayName().isBlank()
                    ? line.roomDisplayName()
                    : displayRoomNameForId(roomId));
            room.setMinWidth(115);
            Label type = new Label(line != null && line.roomTypeName() != null && !line.roomTypeName().isBlank()
                    ? line.roomTypeName()
                    : resolveRoomTypeNameForAvailableCard(roomId));
            type.setMinWidth(130);
            Label receipt = new Label(split.receiptId());
            receipt.setMaxWidth(Double.MAX_VALUE);
            HBox.setHgrow(receipt, Priority.ALWAYS);
            Label amt = new Label(vndFormat.format(split.amount()) + "đ");
            amt.setMinWidth(130);
            amt.setAlignment(Pos.CENTER_RIGHT);
            applyReceiptValueStyle(room);
            applyReceiptValueStyle(type);
            applyReceiptValueStyle(receipt);
            applyReceiptValueStyle(amt);
            row.getChildren().addAll(room, type, receipt, amt);
            vboxReceiptRoomRows.getChildren().add(row);
        }
    }

    private final class ModalGuestRow {
        final CheckBox chkRep = new CheckBox("Đại diện");
        final TextField tfName = new TextField();
        final TextField tfCccd = new TextField();
        final TextField tfPhone = new TextField();
        final TextField tfNat = new TextField();
        final Button btnRemove = new Button("Xóa");
        final HBox root = new HBox(10);
        String guestId;

        ModalGuestRow(boolean leader, Guest fromDb) {
            root.getStyleClass().add("booking-modal-guest-row");
            root.setAlignment(Pos.CENTER_LEFT);
            chkRep.getStyleClass().add("booking-guest-rep-check");
            tfName.setPromptText("Họ và tên");
            tfCccd.setPromptText("CCCD / Passport");
            tfPhone.setPromptText("SĐT");
            tfNat.setPromptText("Quốc tịch");
            tfName.setPrefWidth(170);
            tfCccd.setPrefWidth(130);
            tfPhone.setPrefWidth(120);
            tfNat.setPrefWidth(110);
            tfName.getStyleClass().add("modern-input");
            tfCccd.getStyleClass().add("modern-input");
            tfPhone.getStyleClass().add("modern-input");
            tfNat.getStyleClass().add("modern-input");
            btnRemove.getStyleClass().add("booking-danger-btn");
            btnRemove.setMinWidth(56);
            HBox.setHgrow(tfName, Priority.ALWAYS);
            for (TextField tf : List.of(tfName, tfCccd, tfPhone, tfNat)) {
                tf.setEditable(false);
                tf.setFocusTraversable(false);
                tf.getStyleClass().add("booking-modal-guest-readonly");
            }

            guestId = fromDb.getGuestId();
            tfName.setText(nz(fromDb.getFullName()));
            tfCccd.setText(nz(fromDb.getIdentityCard()));
            tfPhone.setText(nz(fromDb.getPhone()));
            tfNat.setText(nz(fromDb.getNationality()).isEmpty() ? "Việt Nam" : fromDb.getNationality());
            chkRep.setSelected(leader);
            chkRep.selectedProperty().addListener((obs, was, now) -> {
                if (suppressLeaderCascade) {
                    return;
                }
                if (Boolean.TRUE.equals(now)) {
                    suppressLeaderCascade = true;
                    try {
                        for (ModalGuestRow o : modalGuestRows) {
                            if (o != this) {
                                o.chkRep.setSelected(false);
                            }
                        }
                    } finally {
                        suppressLeaderCascade = false;
                    }
                } else {
                    Platform.runLater(() -> {
                        if (suppressLeaderCascade) {
                            return;
                        }
                        if (modalGuestRows.stream().noneMatch(x -> x.chkRep.isSelected()) && !modalGuestRows.isEmpty()) {
                            suppressLeaderCascade = true;
                            try {
                                modalGuestRows.get(0).chkRep.setSelected(true);
                            } finally {
                                suppressLeaderCascade = false;
                            }
                        }
                    });
                }
            });
            btnRemove.setOnAction(e -> removeThisRow());
            root.getChildren().addAll(chkRep, tfName, tfCccd, tfPhone, tfNat, btnRemove);
        }

        void removeThisRow() {
            modalGuestRows.remove(this);
            vboxModalGuestRows.getChildren().remove(root);
            if (!modalGuestRows.isEmpty() && modalGuestRows.stream().noneMatch(x -> x.chkRep.isSelected())) {
                suppressLeaderCascade = true;
                try {
                    modalGuestRows.get(0).chkRep.setSelected(true);
                } finally {
                    suppressLeaderCascade = false;
                }
            }
        }
    }

    private static String nz(String v) {
        return v != null ? v : "";
    }

    @FXML
    public void goToCustomerModule(ActionEvent event) {
        MainShellController shell = MainShellController.getInstance();
        if (shell == null) {
            ModalUtils.showError("Điều hướng", "Không mở được màn hình khách hàng.");
            return;
        }
        BookingGuestPickerContext.beginPick(this::applyGuestsFromCustomerPicker);
        shell.showCustomerListFromBookingPicker();
    }

    private void applyGuestsFromCustomerPicker(List<Guest> guests) {
        if (guests == null || guests.isEmpty()) {
            return;
        }
        List<Guest> withId = guests.stream()
                .filter(g -> g.getGuestId() != null && !g.getGuestId().isBlank())
                .toList();
        if (withId.isEmpty()) {
            if (lblSearchStatus != null) {
                lblSearchStatus.setText("Các khách đã chọn thiếu mã hệ thống — không thể thêm vào phiếu.");
            }
            return;
        }
        Guest first = withId.get(0);
        if (txtSearchPhone != null) {
            txtSearchPhone.setText(nz(first.getPhone()));
        }
        int added = 0;
        for (Guest g : withId) {
            if (!isGuestAlreadyOnList(g)) {
                addModalGuestRow(false, g);
                added++;
            }
        }
        ensureExactlyOneRepresentative();
        refreshLeaderGuestForReceipt();
        if (lblSearchStatus != null) {
            lblSearchStatus.setText(added > 0
                    ? "Đã thêm " + added + " khách từ danh sách."
                    : "Các khách đã chọn đều có trên phiếu.");
        }
        scrollNewBookingModalToCustomerSection();
        if (withId.size() > 1 && txtNote != null) {
            String extra = withId.subList(1, withId.size()).stream()
                    .map(Guest::getFullName)
                    .filter(Objects::nonNull)
                    .map(String::trim)
                    .filter(s -> !s.isEmpty())
                    .collect(Collectors.joining(", "));
            if (!extra.isEmpty()) {
                String base = txtNote.getText() != null ? txtNote.getText().trim() : "";
                String add = "Thành viên kèm: " + extra;
                txtNote.setText(base.isEmpty() ? add : base + " | " + add);
            }
        }
        if (overlayNewBooking != null) {
            overlayNewBooking.setVisible(true);
            overlayNewBooking.toFront();
        }
    }

    /** Gọi từ shell sau khi quay lại từ màn khách hàng (đảm bảo form đặt vẫn hiện). */
    public void afterReturnFromGuestPicker() {
        if (suppressBookingOverlayOnGuestReturn) {
            suppressBookingOverlayOnGuestReturn = false;
            reloadData();
            return;
        }
        if (pendingCheckinRow != null && overlayCheckinForm != null) {
            overlayCheckinForm.setManaged(true);
            overlayCheckinForm.setVisible(true);
            overlayCheckinForm.toFront();
            return;
        }
        if ("create".equals(currentBookingSection)) {
            attachBookingFormInline();
            if (overlayNewBooking != null) {
                overlayNewBooking.setVisible(false);
                overlayNewBooking.setManaged(false);
                overlayNewBooking.toBack();
            }
        } else if (overlayNewBooking != null) {
            overlayNewBooking.setManaged(true);
            overlayNewBooking.setVisible(true);
            overlayNewBooking.toFront();
        }
    }

    @FXML
    public void selectDepositTransfer(ActionEvent event) {
        depositPaymentBankTransfer = true;
        depositBankTransferConfirmed = false;
        applyDepositPaneVisibility();
        refreshDepositTransferQr();
        if (lblPaymentStatus != null) {
            lblPaymentStatus.setText("Chuyển khoản — chờ PayOS xác nhận tiền vào.");
        }
        updateDepositConfirmButtonState();
    }

    @FXML
    public void selectDepositCash(ActionEvent event) {
        depositPaymentBankTransfer = false;
        depositBankTransferConfirmed = false;
        if (txtDepositCashReceived != null
                && (txtDepositCashReceived.getText() == null || txtDepositCashReceived.getText().isBlank())
                && pendingDepositTotal != null) {
            txtDepositCashReceived.setText(toWholeVndInput(pendingDepositTotal));
        }
        applyDepositPaneVisibility();
        if (lblPaymentStatus != null) {
            lblPaymentStatus.setText("Tiền mặt — nhập số khách đưa (≥ cọc).");
        }
        updateDepositCashChangeDisplay();
        updateDepositConfirmButtonState();
    }

    @FXML
    public void selectDepositModeQR(ActionEvent event) {
        depositModeQr = true;
        depositBankTransferConfirmed = false;
        applyDepositPaneVisibility();
        refreshDepositTransferQr();
        updateDepositConfirmButtonState();
    }

    @FXML
    public void selectDepositModeManual(ActionEvent event) {
        depositModeQr = false;
        applyDepositPaneVisibility();
        updateDepositConfirmButtonState();
    }

    @FXML
    public void perfectDepositCash(ActionEvent event) {
        if (txtDepositCashReceived != null && pendingDepositTotal != null) {
            txtDepositCashReceived.setText(toWholeVndInput(pendingDepositTotal));
        }
        updateDepositCashChangeDisplay();
        updateDepositConfirmButtonState();
    }

    @FXML
    public void quickDepositCash(ActionEvent event) {
        if (!(event.getSource() instanceof Button b) || b.getUserData() == null || txtDepositCashReceived == null) {
            return;
        }
        try {
            BigDecimal add = new BigDecimal(b.getUserData().toString());
            BigDecimal cur = parseMoneyVnd(txtDepositCashReceived.getText());
            txtDepositCashReceived.setText(toWholeVndInput(cur.add(add)));
        } catch (NumberFormatException ignored) {
        }
        updateDepositCashChangeDisplay();
        updateDepositConfirmButtonState();
    }

    @FXML
    public void applyDepositCashSuggestion(ActionEvent event) {
        if (!(event.getSource() instanceof Button b) || txtDepositCashReceived == null) {
            return;
        }
        txtDepositCashReceived.setText(toWholeVndInput(parseMoneyVnd(b.getText())));
        updateDepositCashChangeDisplay();
        updateDepositConfirmButtonState();
    }

    @FXML
    public void cancelPayment(ActionEvent event) {
        if (overlayReceiptModal != null) {
            overlayReceiptModal.setVisible(false);
        }
        depositPaymentProcessing = false;
        clearPendingDepositState();
        clearRoomChangePaymentState();
    }

    @FXML
    public void processPayment(ActionEvent event) {
        if (depositPaymentProcessing) {
            return;
        }
        String staffId = currentStaffIdOrNull();
        if (staffId == null) {
            return;
        }
        if (pendingDepositReservationId == null || pendingDepositSplits.isEmpty()) {
            ModalUtils.showError("Phiếu thu", "Không có phiếu cọc đang xử lý.");
            return;
        }
        if (!isRoomChangePaymentFlow() && !isPendingDepositReservationPreBooked()) {
            ModalUtils.showError("Phiếu thu", "Khách vãng lai (Walk-in) không thu cọc ở bước này. Thu tiền khi check-out.");
            return;
        }
        if (depositPaymentBankTransfer && !depositModeQr) {
            if (txtDepositTransferNote == null || txtDepositTransferNote.getText().isBlank()) {
                ModalUtils.showError("Phiếu thu", "Nhập mã giao dịch / ghi chú đối chiếu chuyển khoản.");
                return;
            }
        }
        if (depositPaymentBankTransfer && depositModeQr && !depositBankTransferConfirmed) {
            ModalUtils.showError("Phiếu thu", "Chưa nhận xác nhận tiền vào từ PayOS, không thể xác nhận thanh toán.");
            updateDepositConfirmButtonState();
            return;
        }
        if (!depositPaymentBankTransfer) {
            BigDecimal rec = parseMoneyVnd(txtDepositCashReceived != null ? txtDepositCashReceived.getText() : "");
            if (rec.compareTo(pendingDepositTotal) < 0) {
                ModalUtils.showError("Phiếu thu", "Số tiền khách đưa phải ≥ tiền cọc.");
                return;
            }
        }
        String remarks;
        if (depositPaymentBankTransfer) {
            remarks = depositModeQr
                    ? "CK (QR LeViTiM) " + pendingDepositReservationId
                    : "CK: " + txtDepositTransferNote.getText().trim();
        } else {
            remarks = "Tiền mặt thu cọc";
        }
        try {
            depositPaymentProcessing = true;
            updateDepositConfirmButtonState();
            String receiptRemarks = isRoomChangePaymentFlow() ? roomChangePaymentRemarks() : remarks;
            for (PendingDepositSplit s : pendingDepositSplits) {
                bookingService.collectDeposit(
                        s.receiptId(),
                        staffId,
                        s.reservationDetailId(),
                        s.amount(),
                        depositPaymentBankTransfer,
                        receiptRemarks);
            }
            if (isRoomChangePaymentFlow() && pendingRoomChangeRow != null && pendingRoomChangeTargetRoomId != null) {
                bookingService.changeRoomForDetail(
                        pendingRoomChangeRow.getReservationDetailId(),
                        pendingRoomChangeTargetRoomId,
                        staffId,
                        txtRoomChangeRemarks != null ? txtRoomChangeRemarks.getText() : "Đổi phòng sau thu chênh lệch");
            }
            if (lblWaitStatus != null) {
                lblWaitStatus.setText("Đã thanh toán cọc");
                lblWaitStatus.setStyle("-fx-background-color: #16a34a; -fx-text-fill: white; -fx-padding: 6 15; -fx-background-radius: 20; -fx-font-size: 12px;");
            }
            if (lblPaymentStatus != null) {
                lblPaymentStatus.setText("✓ Đã ghi nhận thanh toán cọc thành công.");
                lblPaymentStatus.setStyle("-fx-text-fill: #16a34a; -fx-font-weight: bold; -fx-font-size: 13px;");
            }
            if (btnConfirmPayment != null) {
                btnConfirmPayment.setDisable(true);
                btnConfirmPayment.setText("✓ Đã xác nhận thanh toán");
                btnConfirmPayment.setStyle("-fx-background-color: #16a34a; -fx-background-radius: 6px; -fx-border-radius: 6px; -fx-padding: 10 30; -fx-text-fill: white; -fx-font-weight: bold; -fx-font-size: 14px; -fx-opacity: 1;");
            }
            cancelPayment(null);
            reloadData();
        } catch (ServiceException ex) {
            depositPaymentProcessing = false;
            updateDepositConfirmButtonState();
            ModalUtils.showError("Thu cọc", ex.getMessage());
        }
    }

    private boolean isPendingDepositReservationPreBooked() {
        if (pendingDepositReservationId == null || pendingDepositReservationId.isBlank()) {
            return false;
        }
        String rid = pendingDepositReservationId.trim();
        return loadedRowsCache.stream()
                .anyMatch(r -> rid.equalsIgnoreCase(nz(r.getReservationId()))
                        && "PreBooked".equalsIgnoreCase(nz(r.getBookingType())));
    }

    private void showCheckoutInvoice(String reservationId) {
        String staffId = currentStaffIdOrNull();
        if (staffId == null) {
            return;
        }
        try {
            currentCheckoutDraft = bookingService.buildCheckoutInvoiceDraft(reservationId, staffId);
            checkoutBankTransfer = true;
            if (txtCheckoutTransferNote != null) {
                txtCheckoutTransferNote.clear();
            }
            renderCheckoutInvoiceDraft();
            if (overlayCheckoutInvoice != null) {
                overlayCheckoutInvoice.setManaged(true);
                overlayCheckoutInvoice.setVisible(true);
            }
        } catch (ServiceException ex) {
            ModalUtils.showError("Phiếu thanh toán", ex.getMessage());
        }
    }

    private void renderCheckoutInvoiceDraft() {
        if (currentCheckoutDraft == null) {
            return;
        }
        setText(lblCheckoutInvoiceSubtitle, "Phiếu " + nz(currentCheckoutDraft.reservationId()) + " • " + mapBookingTypeVi(currentCheckoutDraft.bookingType()));
        setText(lblCheckoutInvoiceId, nz(currentCheckoutDraft.invoiceId()));
        setText(lblCheckoutReservationId, nz(currentCheckoutDraft.reservationId()));
        setText(lblCheckoutStaff, nz(currentCheckoutDraft.staffId()) + " - " + nz(currentCheckoutDraft.staffName()));
        setText(lblCheckoutIssueTime, formatDateTime(currentCheckoutDraft.issueTime()));
        setText(lblCheckoutGuest, nz(currentCheckoutDraft.representativeGuestName()));
        setText(lblCheckoutGuestPhone, nz(currentCheckoutDraft.representativeGuestPhone()));
        setText(lblCheckoutExpectedIn, formatDateTime(currentCheckoutDraft.expectedCheckIn()));
        setText(lblCheckoutExpectedOut, formatDateTime(currentCheckoutDraft.expectedCheckOut()));
        String signDate = "Ngày ký: " + currentCheckoutDraft.issueTime().format(DateTimeFormatter.ofPattern("dd / MM / yyyy"));
        setText(lblCheckoutSignGuestName, nz(currentCheckoutDraft.representativeGuestName()));
        setText(lblCheckoutSignStaffName, nz(currentCheckoutDraft.staffName()));
        setText(lblCheckoutSignGuestTime, signDate);
        setText(lblCheckoutSignStaffTime, signDate);
        renderCheckoutRooms();
        renderCheckoutBreakdowns();
        var totals = currentCheckoutDraft.totals();
        setText(lblCheckoutTotalRoom, "Tiền phòng: " + formatMoneyOrDash(totals.totalRoom()));
        setText(lblCheckoutTotalService, "Dịch vụ: " + formatMoneyOrDash(totals.totalService()));
        setText(lblCheckoutTotalSurcharge, "Phụ thu: " + formatMoneyOrDash(totals.totalSurcharge()));
        setText(lblCheckoutTotalDiscount, "Giảm giá: " + formatMoneyOrDash(totals.totalDiscount()));
        setText(lblCheckoutTotalDeposit, "Cọc/phiếu thu: " + formatMoneyOrDash(totals.totalDeposit()));
        setText(lblCheckoutTotalRefund, "Hoàn tiền: " + formatMoneyOrDash(totals.totalRefunded()));
        setText(lblCheckoutGross, "Tổng trước cọc: " + formatMoneyOrDash(totals.grossAmount()));
        setText(lblCheckoutNetPayable, "Còn phải thu: " + formatMoneyOrDash(totals.netPayable()));
        if (txtCheckoutCashReceived != null) {
            txtCheckoutCashReceived.clear();
            if (!checkoutCashListenerAttached) {
                txtCheckoutCashReceived.textProperty().addListener((obs, oldValue, newValue) -> updateCheckoutPaymentUi());
                checkoutCashListenerAttached = true;
            }
        }
        updateCheckoutPaymentUi();
    }

    private void renderCheckoutRooms() {
        if (vboxCheckoutRoomRows == null) {
            return;
        }
        vboxCheckoutRoomRows.getChildren().clear();
        HBox header = checkoutRow("Phòng", "Loại phòng", "Đơn giá", "Số ngày/giờ", "Thành tiền", true);
        vboxCheckoutRoomRows.getChildren().add(header);
        for (CheckoutInvoiceRoomLine line : currentCheckoutDraft.rooms()) {
            vboxCheckoutRoomRows.getChildren().add(checkoutRow(
                    nz(line.roomName()) + " (" + nz(line.roomId()) + ")",
                    nz(line.roomType()),
                    formatMoneyOrDash(line.unitPrice()),
                    nz(line.durationText()),
                    formatMoneyOrDash(line.amount()),
                    false));
        }
    }

    private HBox checkoutRow(String a, String b, String c, String d, String e, boolean header) {
        HBox row = new HBox(10);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setStyle(header
                ? "-fx-background-color: #eff6ff; -fx-background-radius: 10; -fx-padding: 10 12;"
                : "-fx-background-color: #ffffff; -fx-border-color: #e2e8f0; -fx-border-radius: 10; -fx-background-radius: 10; -fx-padding: 10 12;");
        row.getChildren().addAll(checkoutCell(a, 1.4, header), checkoutCell(b, 1.0, header), checkoutCell(c, 1.0, header), checkoutCell(d, 1.0, header), checkoutCell(e, 1.0, header));
        return row;
    }

    private Label checkoutCell(String text, double grow, boolean header) {
        Label label = new Label(text == null || text.isBlank() ? "—" : text);
        label.setWrapText(true);
        label.setMaxWidth(Double.MAX_VALUE);
        label.setStyle("-fx-text-fill: " + (header ? "#1d4ed8" : "#0f172a") + "; -fx-font-size: 12px; -fx-font-weight: " + (header ? "900" : "700") + ";");
        HBox.setHgrow(label, Priority.ALWAYS);
        label.setMinWidth(120 * grow);
        return label;
    }

    private void renderCheckoutBreakdowns() {
        if (vboxCheckoutBreakdowns == null) {
            return;
        }
        vboxCheckoutBreakdowns.getChildren().clear();
        for (CheckoutInvoiceRoomBreakdown room : currentCheckoutDraft.roomBreakdowns()) {
            VBox card = new VBox(8);
            card.setStyle("-fx-background-color: #ffffff; -fx-border-color: #fed7aa; -fx-border-radius: 12; -fx-background-radius: 12; -fx-padding: 12;");
            Label title = new Label("Phòng " + nz(room.roomName()) + " (" + nz(room.roomId()) + ")");
            title.setStyle("-fx-text-fill: #9a3412; -fx-font-size: 14px; -fx-font-weight: 900;");
            card.getChildren().add(title);
            addChargeGroup(card, "Tiền phòng", room.roomCharges());
            addChargeGroup(card, "Dịch vụ", room.serviceCharges());
            addChargeGroup(card, "Phiếu thu / cọc", room.depositReceipts());
            addChargeGroup(card, "Phụ thu", room.surchargeCharges());
            addChargeGroup(card, "Điều chỉnh khác", room.adjustmentCharges());
            vboxCheckoutBreakdowns.getChildren().add(card);
        }
    }

    private void addChargeGroup(VBox card, String title, List<CheckoutInvoiceChargeLine> lines) {
        if (lines == null || lines.isEmpty()) {
            return;
        }
        Label label = new Label(title);
        label.setStyle("-fx-text-fill: #475569; -fx-font-size: 12px; -fx-font-weight: 900;");
        card.getChildren().add(label);
        for (CheckoutInvoiceChargeLine line : lines) {
            HBox row = new HBox(10);
            row.setAlignment(Pos.CENTER_LEFT);
            Label desc = new Label(nz(line.description()) + (line.note() != null && !line.note().isBlank() ? " — " + line.note() : ""));
            desc.setWrapText(true);
            desc.setStyle("-fx-text-fill: #334155; -fx-font-size: 12px; -fx-font-weight: 700;");
            HBox.setHgrow(desc, Priority.ALWAYS);
            Label amount = new Label(formatMoneyOrDash(line.amount()));
            amount.setStyle("-fx-text-fill: #0f172a; -fx-font-size: 12px; -fx-font-weight: 900;");
            row.getChildren().addAll(desc, amount);
            card.getChildren().add(row);
        }
    }

    private void applyCheckoutPaneVisibility() {
        if (paneCheckoutTransfer != null) {
            paneCheckoutTransfer.setVisible(checkoutBankTransfer);
            paneCheckoutTransfer.setManaged(checkoutBankTransfer);
        }
        if (paneCheckoutCash != null) {
            paneCheckoutCash.setVisible(!checkoutBankTransfer);
            paneCheckoutCash.setManaged(!checkoutBankTransfer);
        }
        String active = "-fx-background-color: #5c7cfa; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 8 20; -fx-background-radius: 6; -fx-cursor: hand;";
        String inactive = "-fx-background-color: #f1f5f9; -fx-text-fill: #475569; -fx-font-weight: bold; -fx-padding: 8 20; -fx-background-radius: 6; -fx-cursor: hand;";
        if (btnCheckoutPayTransfer != null) {
            btnCheckoutPayTransfer.setStyle(checkoutBankTransfer ? active : inactive);
        }
        if (btnCheckoutPayCash != null) {
            btnCheckoutPayCash.setStyle(checkoutBankTransfer ? inactive : active);
        }
    }

    private void updateCheckoutPaymentUi() {
        if (currentCheckoutDraft == null) {
            return;
        }
        applyCheckoutPaneVisibility();
        BigDecimal net = currentCheckoutDraft.totals().netPayable() != null ? currentCheckoutDraft.totals().netPayable() : BigDecimal.ZERO;
        BigDecimal received = txtCheckoutCashReceived != null ? parseMoneyVnd(txtCheckoutCashReceived.getText()) : BigDecimal.ZERO;
        boolean canConfirm = checkoutBankTransfer || received.compareTo(net) >= 0;
        setText(lblCheckoutCashChange, formatMoneyOrDash(checkoutBankTransfer ? BigDecimal.ZERO : received.subtract(net).max(BigDecimal.ZERO)));
        if (checkoutBankTransfer) {
            setText(lblCheckoutPaymentStatus, "Đang chọn: Chuyển khoản. Vui lòng kiểm tra giao dịch trước khi xác nhận.");
            setText(lblCheckoutConfirmStatus, "Sẵn sàng xác nhận chuyển khoản sau khi nhân viên đối chiếu tiền vào tài khoản.");
        } else if (canConfirm) {
            setText(lblCheckoutPaymentStatus, "Đang chọn: Tiền mặt. Số tiền khách đưa đã đủ để thanh toán.");
            setText(lblCheckoutConfirmStatus, "Sẵn sàng xác nhận thanh toán tiền mặt.");
        } else {
            setText(lblCheckoutPaymentStatus, "Đang chọn: Tiền mặt. Tiền khách đưa phải lớn hơn hoặc bằng số còn phải thu.");
            setText(lblCheckoutConfirmStatus, "Đang chờ khách đưa đủ tiền để xác nhận thanh toán.");
        }
        if (btnCheckoutConfirmPayment != null) {
            btnCheckoutConfirmPayment.setDisable(!canConfirm);
            btnCheckoutConfirmPayment.setStyle(canConfirm
                    ? "-fx-background-color: #16a34a; -fx-background-radius: 6; -fx-border-radius: 6; -fx-padding: 10 20; -fx-text-fill: white; -fx-font-weight: bold; -fx-opacity: 1;"
                    : "-fx-background-color: #cbd5e1; -fx-background-radius: 6; -fx-border-radius: 6; -fx-padding: 10 20; -fx-text-fill: #64748b; -fx-font-weight: bold; -fx-opacity: 1;");
        }
        setText(lblCheckoutBank, "Ngân hàng: " + TransferDisplayConfig.bankDisplayName());
        setText(lblCheckoutAccount, "Số tài khoản: " + TransferDisplayConfig.accountNumber());
        setText(lblCheckoutAccountHolder, "Chủ tài khoản: " + TransferDisplayConfig.accountHolder());
        refreshCheckoutTransferQr();
    }

    private void refreshCheckoutTransferQr() {
        if (checkoutQrImageView == null || currentCheckoutDraft == null) {
            return;
        }
        BigDecimal amount = currentCheckoutDraft.totals().netPayable() != null ? currentCheckoutDraft.totals().netPayable() : BigDecimal.ZERO;
        String content = "TT " + currentCheckoutDraft.reservationId() + " " + currentCheckoutDraft.invoiceId();
        String payload;
        try {
            payload = QrCodeUtil.buildVietQrPayload(TransferDisplayConfig.bankBin(), TransferDisplayConfig.accountNumber(), amount, content);
        } catch (IllegalArgumentException ex) {
            payload = "LeViTiM|HOADON|" + currentCheckoutDraft.reservationId() + "|" + amount.setScale(0, RoundingMode.HALF_UP) + "VND";
        }
        checkoutQrImageView.setImage(QrCodeUtil.toFxImage(payload, 260));
    }

    private void setText(Label label, String text) {
        if (label != null) {
            label.setText(text == null || text.isBlank() ? "—" : text);
        }
    }

    @FXML
    public void applyCheckoutPromoCode(ActionEvent event) {
        ModalUtils.showInfo("Khuyến mãi", "Hệ thống tự động áp dụng khuyến mãi đủ điều kiện khi lập hóa đơn; nhân viên không cần nhập mã.");
    }

    @FXML
    public void selectCheckoutTransfer(ActionEvent event) {
        checkoutBankTransfer = true;
        updateCheckoutPaymentUi();
    }

    @FXML
    public void selectCheckoutCash(ActionEvent event) {
        checkoutBankTransfer = false;
        if (txtCheckoutCashReceived != null
                && (txtCheckoutCashReceived.getText() == null || txtCheckoutCashReceived.getText().isBlank())
                && currentCheckoutDraft != null) {
            txtCheckoutCashReceived.setText(toWholeVndInput(currentCheckoutDraft.totals().netPayable()));
        }
        updateCheckoutPaymentUi();
    }

    @FXML
    public void selectCheckoutModeQR(ActionEvent event) {
        checkoutBankTransfer = true;
        updateCheckoutPaymentUi();
    }

    @FXML
    public void selectCheckoutModeManual(ActionEvent event) {
        checkoutBankTransfer = true;
        updateCheckoutPaymentUi();
    }

    @FXML
    public void perfectCheckoutCash(ActionEvent event) {
        if (currentCheckoutDraft != null && txtCheckoutCashReceived != null) {
            txtCheckoutCashReceived.setText(toWholeVndInput(currentCheckoutDraft.totals().netPayable()));
            updateCheckoutPaymentUi();
        }
    }

    @FXML
    public void applyCheckoutCashSuggestion(ActionEvent event) {
        if (txtCheckoutCashReceived == null || event == null || !(event.getSource() instanceof Button button)) {
            return;
        }
        Object data = button.getUserData();
        if (data == null) {
            return;
        }
        try {
            BigDecimal add = new BigDecimal(data.toString());
            BigDecimal current = parseMoneyVnd(txtCheckoutCashReceived.getText());
            txtCheckoutCashReceived.setText(toWholeVndInput(current.add(add)));
            updateCheckoutPaymentUi();
        } catch (NumberFormatException ignored) {
        }
    }

    @FXML
    public void saveCheckoutQRImage(ActionEvent event) {
        ModalUtils.showInfo("QR", "Xuất ảnh QR — stub.");
    }

    @FXML
    public void exportCheckoutPdf(ActionEvent event) {
        ModalUtils.showInfo("PDF", "Xuất PDF — stub.");
    }

    @FXML
    public void exportCheckoutWord(ActionEvent event) {
        ModalUtils.showInfo("Word", "Xuất Word — stub.");
    }

    @FXML
    public void cancelCheckoutInvoice(ActionEvent event) {
        if (overlayCheckoutInvoice != null) {
            overlayCheckoutInvoice.setVisible(false);
            overlayCheckoutInvoice.setManaged(false);
        }
    }

    @FXML
    public void finalizeCheckout(ActionEvent event) {
        if (currentCheckoutDraft == null) {
            ModalUtils.showError("Thanh toán", "Chưa có phiếu thanh toán để xác nhận.");
            return;
        }
        BigDecimal net = currentCheckoutDraft.totals().netPayable() != null ? currentCheckoutDraft.totals().netPayable() : BigDecimal.ZERO;
        BigDecimal received = txtCheckoutCashReceived != null ? parseMoneyVnd(txtCheckoutCashReceived.getText()) : BigDecimal.ZERO;
        if (!checkoutBankTransfer && received.compareTo(net) < 0) {
            ModalUtils.showError("Thanh toán tiền mặt", "Tiền khách đưa chưa đủ. Còn phải thu " + formatMoneyOrDash(net) + ".");
            return;
        }
        String staffId = currentStaffIdOrNull();
        if (staffId == null) {
            return;
        }
        try {
            String invoiceId = bookingService.confirmCheckoutInvoicePayment(new CheckoutPaymentRequest(
                    currentCheckoutDraft.reservationId(),
                    staffId,
                    checkoutBankTransfer,
                    received,
                    txtCheckoutTransferNote != null ? txtCheckoutTransferNote.getText() : null));
            cancelCheckoutInvoice(null);
            ModalUtils.showInfo("Thanh toán thành công", "Đã lập hóa đơn " + nz(invoiceId) + " và ghi nhận thanh toán.");
            reloadData();
        } catch (ServiceException ex) {
            ModalUtils.showError("Thanh toán", ex.getMessage());
        }
    }

    private void openServiceOrderModal(PendingDepositRowDto row) {
        if (row == null) {
            return;
        }
        if (overlayServiceOrder == null || vboxServiceItems == null) {
            ModalUtils.showWarning(
                    null,
                    "Dịch vụ",
                    "Thiếu overlay",
                    "Giao diện chưa có overlay «Gọi dịch vụ». Hãy dùng BookingView/ReservationBoardView đầy đủ.",
                    null
            );
            return;
        }
        serviceOrderTargetRow = row;
        serviceOrderBindings.clear();
        vboxServiceItems.getChildren().clear();
        if (lblSvcTitle != null) {
            lblSvcTitle.setText("GỌI DỊCH VỤ — " + displayRoomNameForRow(row));
        }
        if (lblSvcBookingRef != null) {
            lblSvcBookingRef.setText(
                    "Mã chi tiết: " + nz(row.getReservationDetailId()) + "  ·  Phiếu: " + nz(row.getReservationId())
            );
        }
        List<ExtraService> catalog;
        try {
            catalog = bookingService.listActiveExtraServices();
        } catch (ServiceException ex) {
            ModalUtils.showError(null, "Dịch vụ", "Không tải được", ex.getMessage(), null);
            serviceOrderTargetRow = null;
            return;
        }
        if (catalog.isEmpty()) {
            ModalUtils.showWarning(
                    null,
                    "Dịch vụ",
                    "Chưa có danh mục",
                    "Chưa có mục nào trong ExtraService (đang hoạt động, đơn giá > 0). Thêm dữ liệu vào CSDL để gọi món.",
                    null
            );
            serviceOrderTargetRow = null;
            return;
        }
        for (ExtraService svc : catalog) {
            HBox rowBox = new HBox(10);
            rowBox.setAlignment(Pos.CENTER_LEFT);
            rowBox.setStyle("-fx-padding: 8 10; -fx-background-color: #f8fafc; -fx-background-radius: 8;");
            Label nameCol = new Label(svc.getServiceName());
            nameCol.setMinWidth(160);
            nameCol.setPrefWidth(200);
            nameCol.setMaxWidth(220);
            nameCol.setWrapText(true);
            nameCol.setStyle("-fx-text-fill: #0f172a; -fx-font-weight: 700; -fx-font-size: 13px;");
            BigDecimal unitPrice = svc.getPrice() != null ? svc.getPrice() : BigDecimal.ZERO;
            Label unitCol = new Label(vndFormat.format(unitPrice) + "đ / đơn vị");
            unitCol.setStyle("-fx-text-fill: #334155; -fx-min-width: 120; -fx-font-size: 12px; -fx-font-weight: 700;");
            Spinner<Integer> sp = new Spinner<>(new SpinnerValueFactory.IntegerSpinnerValueFactory(0, 999, 0));
            sp.setEditable(true);
            sp.setPrefWidth(76);
            Label lineTot = new Label("0đ");
            lineTot.setStyle("-fx-text-fill: #0f172a; -fx-font-weight: bold; -fx-min-width: 96; -fx-alignment: CENTER_RIGHT;");
            Runnable updLine = () -> {
                int q = sp.getValue() != null ? sp.getValue() : 0;
                BigDecimal lt = unitPrice.multiply(BigDecimal.valueOf(q));
                lineTot.setText(vndFormat.format(lt) + "đ");
                refreshServiceOrderGrandTotal();
            };
            sp.valueProperty().addListener((o, a, b) -> updLine.run());
            serviceOrderBindings.add(new ServiceOrderUiBinding(svc, sp, lineTot));
            Label sl = new Label("SL:");
            sl.setStyle("-fx-text-fill: #64748b;");
            Region spacer = new Region();
            HBox.setHgrow(spacer, Priority.ALWAYS);
            rowBox.getChildren().addAll(nameCol, unitCol, spacer, sl, sp, lineTot);
            vboxServiceItems.getChildren().add(rowBox);
        }
        refreshServiceOrderGrandTotal();
        overlayServiceOrder.setVisible(true);
        overlayServiceOrder.toFront();
    }

    private void refreshServiceOrderGrandTotal() {
        if (lblSvcTotal == null) {
            return;
        }
        BigDecimal sum = BigDecimal.ZERO;
        for (ServiceOrderUiBinding b : serviceOrderBindings) {
            int q = b.qtySpinner().getValue() != null ? b.qtySpinner().getValue() : 0;
            BigDecimal p = b.service().getPrice() != null ? b.service().getPrice() : BigDecimal.ZERO;
            sum = sum.add(p.multiply(BigDecimal.valueOf(q)));
        }
        lblSvcTotal.setText(vndFormat.format(sum) + "đ");
    }

    @FXML
    public void closeServiceOrderModal(ActionEvent event) {
        if (overlayServiceOrder != null) {
            overlayServiceOrder.setVisible(false);
        }
        serviceOrderTargetRow = null;
        serviceOrderBindings.clear();
        if (vboxServiceItems != null) {
            vboxServiceItems.getChildren().clear();
        }
    }

    @FXML
    public void confirmServiceOrder(ActionEvent event) {
        if (serviceOrderTargetRow == null) {
            closeServiceOrderModal(null);
            return;
        }
        List<ServiceOrderLine> lines = new ArrayList<>();
        for (ServiceOrderUiBinding b : serviceOrderBindings) {
            int q = b.qtySpinner().getValue() != null ? b.qtySpinner().getValue() : 0;
            if (q >= 1) {
                lines.add(new ServiceOrderLine(b.service().getServiceId(), q));
            }
        }
        if (lines.isEmpty()) {
            ModalUtils.showWarning(
                    null,
                    "Dịch vụ",
                    "Chưa chọn dịch vụ",
                    "Hãy nhập số lượng lớn hơn 0 cho ít nhất một dịch vụ.",
                    null
            );
            return;
        }
        try {
            bookingService.recordExtraServicesForStayingDetail(serviceOrderTargetRow.getReservationDetailId(), lines);
            ModalUtils.showInfo(
                    null,
                    "Dịch vụ",
                    "Đã lưu",
                    "Đã ghi nhận " + lines.size() + " dòng vào bảng ServiceUsage.",
                    null
            );
            closeServiceOrderModal(null);
        } catch (ServiceException ex) {
            ModalUtils.showError(null, "Dịch vụ", "Không lưu được", ex.getMessage(), null);
        }
    }
}

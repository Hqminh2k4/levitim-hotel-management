package com.levitim.controller.booking;

import com.levitim.dto.booking.BookingStayEstimate;
import com.levitim.dto.booking.BookingStayEstimateLine;
import com.levitim.dto.booking.DamageSurchargeOrderLine;
import com.levitim.dto.booking.PendingDepositRowDto;
import com.levitim.dto.booking.ReservationGuestRoleAssignment;
import com.levitim.dto.booking.RoomTypeSummaryDto;
import com.levitim.dto.booking.ServiceOrderLine;
import com.levitim.dto.booking.ServiceUsageSummary;
import com.levitim.dto.invoice.CheckoutInvoiceDraft;
import com.levitim.dto.invoice.CheckoutPaymentRequest;
import com.levitim.entities.ExtraService;
import com.levitim.entities.Guest;
import com.levitim.entities.RoomAsset;
import com.levitim.entities.Staff;
import com.levitim.entities.UserAccount;
import com.levitim.services.ServiceException;
import com.levitim.services.impl.AdministrationService;
import com.levitim.services.impl.BookingService;
import com.levitim.services.impl.CheckoutInvoiceEmailService;
import com.levitim.services.impl.GuestService;
import com.levitim.services.impl.PosInvoicePrintService;
import com.levitim.services.impl.PayOsPaymentService;
import com.levitim.services.interfaces.IBookingService;
import com.levitim.services.interfaces.IGuestService;
import com.levitim.utils.ModalUtils;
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
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.Label;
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
import javafx.scene.Parent;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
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

public class BookingController {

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
    private TabPane tabBookingCustomers;
    @FXML
    private FlowPane fpWalkinBoxes;
    @FXML
    private Label lblWalkinSelection;
    @FXML
    private FlowPane fpWalkinActions;
    @FXML
    private TextField txtSearchBookingCode;
    @FXML
    private TextField txtFilterRoomNumber;
    @FXML
    private ComboBox<String> cbFilterReservationRoomType;
    @FXML
    private ComboBox<String> cbFilterReservationStatus;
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
    private Button btnConfirmNewBooking;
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
    private Label lblRoomChangeEffectiveFrom;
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
    private VBox vboxCheckinReservationGuests;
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
    private Label lblDetailRoomTotal;
    @FXML
    private Label lblDetailDeposit;

    private final IBookingService bookingService = new BookingService();
    private final IGuestService guestService = new GuestService();
    private final PosInvoicePrintService posInvoicePrintService = new PosInvoicePrintService();
    private final PayOsPaymentService payOsPaymentService = new PayOsPaymentService();
    private final CheckoutInvoiceEmailService checkoutInvoiceEmailService = new CheckoutInvoiceEmailService();
    private final BookingListSectionController bookingListSectionController = new BookingListSectionController(this);
    private final CheckinSectionController checkinSectionController = new CheckinSectionController(this);
    private final CheckoutSectionController checkoutSectionController = new CheckoutSectionController(this);
    private final WalkinSectionController walkinSectionController = new WalkinSectionController(this);
    private final BookingDataSectionController bookingDataSectionController = new BookingDataSectionController(this);
    private final TodayOperationCardController todayOperationCardController = new TodayOperationCardController(this);
    private final StayServiceSectionController stayServiceSectionController = new StayServiceSectionController(this);
    private final RoomChangeSectionController roomChangeSectionController = new RoomChangeSectionController(this);
    private final StayExtensionSectionController stayExtensionSectionController = new StayExtensionSectionController(this);
    private final CancellationSectionController cancellationSectionController = new CancellationSectionController(this);
    private final PrebookActionMenuSectionController prebookActionMenuSectionController = new PrebookActionMenuSectionController(this);
    private final BookingGuestSectionController bookingGuestSectionController = new BookingGuestSectionController(this);
    private final DepositReceiptSectionController depositReceiptSectionController = new DepositReceiptSectionController(this);
    private final BookingFormSectionController bookingFormSectionController = new BookingFormSectionController(this);
    private final BookingWorkspaceSectionController bookingWorkspaceSectionController = new BookingWorkspaceSectionController(this);
    private final BookingCreationSectionController bookingCreationSectionController = new BookingCreationSectionController(this);
    private final AdministrationService adminService = new AdministrationService();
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
    private boolean dateFilterSyncing;

    private PendingDepositRowDto pendingRoomChangeRow;
    private String pendingRoomChangeTargetRoomId;
    private BigDecimal pendingRoomChangeTargetPrice = BigDecimal.ZERO;
    private BigDecimal pendingRoomChangeAmountToPay = BigDecimal.ZERO;
    private BigDecimal pendingRoomChangeSelectedDeposit = BigDecimal.ZERO;
    private String pendingRoomChangeReceiptId;
    private boolean suppressBookingOverlayOnGuestReturn;
    private String currentBookingSection = "create";
    private boolean modalWalkinMode;
    private String singleWalkinRoomId;

    record PendingDepositSplit(String receiptId, String reservationDetailId, BigDecimal amount) {
    }

    record PendingReservationDraft(String reservationId,
                                   String staffId,
                                   String bookingType,
                                   List<String> roomIds,
                                   LocalDateTime expectedCheckIn,
                                   LocalDateTime expectedCheckOut,
                                   String remarks,
                                   Integer adultCount,
                                   boolean hourlyRental,
                                   List<ReservationGuestRoleAssignment> guests) {
    }

    private final List<PendingDepositSplit> pendingDepositSplits = new ArrayList<>();
    private BigDecimal pendingDepositTotal = BigDecimal.ZERO;
    private String pendingDepositReservationId;
    private boolean pendingDepositFromNewReservation;
    private PendingReservationDraft pendingReservationDraft;
    private boolean depositPaymentBankTransfer = true;
    private boolean depositModeQr = true;
    private boolean depositBankTransferConfirmed;
    private boolean depositPaymentProcessing;

    /** Y-axis order from {@code Room} table; fallback to rooms seen in loaded rows. */
    private List<String> reservationRoomIds = new ArrayList<>();

    private boolean postShowRefreshBound;
    private boolean initialVisualSyncDone;
    private boolean rebuildingVisuals;
    private boolean rebuildQueued;
    private double lastRootPaneWidth = -1;
    private long suppressAutoRebuildUntilMs;
    private long lastConfirmNewBookingNanos;

    private void debugBookingAction(String message) {
        System.out.println("[BookingActionDebug " + LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_TIME) + "] " + message);
    }

    void debugBookingActionFromSection(String message) {
        debugBookingAction(message);
    }

    private String describeMouseTarget(Object target) {
        if (!(target instanceof Node node)) {
            return String.valueOf(target);
        }
        StringBuilder sb = new StringBuilder();
        Node cur = node;
        int depth = 0;
        while (cur != null && depth < 5) {
            if (depth > 0) {
                sb.append(" <- ");
            }
            sb.append(cur.getClass().getSimpleName());
            if (cur.getId() != null && !cur.getId().isBlank()) {
                sb.append("#").append(cur.getId());
            }
            if (cur instanceof Button button) {
                sb.append("[text=").append(button.getText()).append("]");
            } else if (cur instanceof Label label) {
                sb.append("[text=").append(label.getText()).append("]");
            }
            cur = cur.getParent();
            depth++;
        }
        return sb.toString();
    }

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

    public void requestImmediateLayoutSyncFromShell(boolean sidebarCollapsed) {
        suppressAutoRebuildUntilMs = System.currentTimeMillis() + 350;
        if (rootPane != null) {
            lastRootPaneWidth = rootPane.getWidth();
        }
        rebuildDebounce.stop();
        Platform.runLater(this::rebuildBookingLikeVisuals);
        Platform.runLater(() -> Platform.runLater(this::rebuildBookingLikeVisuals));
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
        bookingWorkspaceSectionController.attach(
                pageBookingCreate,
                pageReservationList,
                pageTodayCheckin,
                pageTodayCheckout,
                pageWalkinRooms,
                pageStayService,
                pageStayChangeRoom,
                pageStayExtension,
                inlineBookingHost,
                overlayNewBooking,
                scrollNewBookingModal,
                overlayReceiptModal,
                overlayCheckoutInvoice,
                overlayServiceOrder,
                overlayBookingDetail,
                overlayCheckinForm,
                overlayStayExtension,
                overlayRoomChange);
        vndFormat.setMaximumFractionDigits(0);
        vndFormat.setMinimumFractionDigits(0);
        if (tabBookingCustomers != null) {
            tabBookingCustomers.getSelectionModel().selectedIndexProperty().addListener((obs, prev, cur) -> {
                if (cur == null) {
                    return;
                }
                int idx = cur.intValue();
                if (idx == 1) {
                    dismissWalkinPopup();
                    Platform.runLater(this::refreshFilteredRowsAndVisuals);
                } else {
                    dismissWalkinPopup();
                    Platform.runLater(this::refreshFilteredRowsAndVisuals);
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
            rootPane.addEventFilter(MouseEvent.MOUSE_PRESSED, event -> {
                if ("create".equalsIgnoreCase(currentBookingSection)) {
                    debugBookingAction("ROOT_MOUSE_PRESSED target=" + describeMouseTarget(event.getTarget())
                            + ", scene=(" + Math.round(event.getSceneX()) + "," + Math.round(event.getSceneY()) + ")"
                            + ", btnConfirmInjected=" + (btnConfirmNewBooking != null)
                            + ", btnConfirmVisible=" + (btnConfirmNewBooking != null && btnConfirmNewBooking.isVisible())
                            + ", btnConfirmDisabled=" + (btnConfirmNewBooking != null && btnConfirmNewBooking.isDisabled())
                            + ", overlayNewBookingVisible=" + (overlayNewBooking != null && overlayNewBooking.isVisible())
                            + ", overlayReceiptVisible=" + (overlayReceiptModal != null && overlayReceiptModal.isVisible()));
                }
            });
        }
        bindPostShowRefresh();
        // Walk-in: menu theo click; FlowPane dự phòng ẩn.
        if (fpWalkinActions != null) {
            fpWalkinActions.setVisible(false);
            fpWalkinActions.setManaged(false);
        }
        if (overlayNewBooking != null) {
            overlayNewBooking.setVisible(false);
        }
        if (overlayReceiptModal != null) {
            overlayReceiptModal.setVisible(false);
            overlayReceiptModal.setManaged(false);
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
            datePickerSearch.setValue(LocalDate.now());
            datePickerSearch.valueProperty().addListener((obs, a, b) -> {
                if (dateFilterSyncing || b == null) {
                    return;
                }
                dateFilterSyncing = true;
                try {
                    if (datePickerEndSearch != null) {
                        LocalDate end = datePickerEndSearch.getValue();
                        if (end == null || !end.isAfter(b)) {
                            datePickerEndSearch.setValue(b.plusDays(1));
                        }
                    }
                } finally {
                    dateFilterSyncing = false;
                }
                scheduleRebuildBookingLikeVisuals();
            });
        }
        if (datePickerEndSearch != null) {
            LocalDate defaultStart = datePickerSearch != null && datePickerSearch.getValue() != null
                    ? datePickerSearch.getValue()
                    : LocalDate.now();
            datePickerEndSearch.setValue(defaultStart.plusDays(1));
            datePickerEndSearch.valueProperty().addListener((obs, a, b) -> {
                if (dateFilterSyncing || b == null) {
                    return;
                }
                dateFilterSyncing = true;
                try {
                    LocalDate start = datePickerSearch != null && datePickerSearch.getValue() != null
                            ? datePickerSearch.getValue()
                            : LocalDate.now();
                    if (!b.isAfter(start)) {
                        datePickerEndSearch.setValue(start.plusDays(1));
                    }
                } finally {
                    dateFilterSyncing = false;
                }
                scheduleRebuildBookingLikeVisuals();
            });
        }
        bookingFormSectionController.attach(
                tabCustomerType,
                btnQuickSelectRooms,
                btnCloseNewBooking,
                vboxWalkinTimeInputs,
                boxCheckinDateTime,
                boxCheckoutDateTime,
                summaryDepositRow,
                dpPrebookCheckinDate,
                dpPrebookCheckoutDate,
                dpWalkinDate,
                txtCheckinTime,
                txtCheckoutTime,
                txtWalkinCheckinHour,
                txtWalkinDurationHours,
                txtWalkinCheckoutDateTime,
                cbxLoaiThue);
        bookingFormSectionController.attachRoomSelection(
                txtSearchRoomNumber,
                cbxLoaiPhongFilter,
                fpAvailableRooms,
                boxSelectedRooms,
                fpSelectedRooms,
                lblSelectedRoomsHint,
                lblSelectedCount,
                vboxPriceDetails,
                lblSummaryRoom,
                lblSummaryRoomPrice,
                lblSummaryTotal,
                lblSummaryDeposit,
                modalSelectedRoomIds,
                roomTypeSummariesCache);
        bookingFormSectionController.attachGuestCounts(txtChildren);
        bookingFormSectionController.attachNewBookingState(
                lblNewBookingTitle,
                lblNewBookingSubtitle,
                txtMaDatPhong,
                txtBookingDate,
                txtAdults,
                txtChildren,
                txtNote,
                txtSearchPhone,
                lblSearchStatus);
        bookingCreationSectionController.attach(txtAdults, txtNote);
        if (btnConfirmNewBooking != null) {
            debugBookingAction("btnConfirmNewBooking injected OK: visible=" + btnConfirmNewBooking.isVisible()
                    + ", disabled=" + btnConfirmNewBooking.isDisabled()
                    + ", parent=" + describeMouseTarget(btnConfirmNewBooking.getParent()));
            btnConfirmNewBooking.setOnAction(event -> {
                debugBookingAction("BTN_ON_ACTION fired from source=" + describeMouseTarget(event.getSource()));
                confirmNewBooking(event);
            });
            btnConfirmNewBooking.addEventFilter(MouseEvent.MOUSE_PRESSED, event ->
                    debugBookingAction("BTN_MOUSE_PRESSED target=" + describeMouseTarget(event.getTarget())
                            + ", disabled=" + btnConfirmNewBooking.isDisabled()
                            + ", mouseTransparent=" + btnConfirmNewBooking.isMouseTransparent()));
            btnConfirmNewBooking.addEventHandler(MouseEvent.MOUSE_CLICKED, event -> {
                if (!btnConfirmNewBooking.isDisabled()) {
                    debugBookingAction("BTN_MOUSE_CLICKED fallback calls confirmNewBooking");
                    confirmNewBooking(new ActionEvent(btnConfirmNewBooking, btnConfirmNewBooking));
                    event.consume();
                } else {
                    debugBookingAction("BTN_MOUSE_CLICKED ignored because button is disabled");
                }
            });
            btnConfirmNewBooking.setDisable(false);
            btnConfirmNewBooking.setMouseTransparent(false);
        } else {
            debugBookingAction("btnConfirmNewBooking injection FAILED: check fx:id in BookingView.fxml / loaded FXML.");
        }
        bookingDataSectionController.attachFilters(
                txtSearchBookingCode,
                txtFilterRoomNumber,
                cbFilterReservationRoomType,
                cbFilterReservationStatus,
                datePickerSearch,
                datePickerEndSearch);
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
        stayExtensionSectionController.attach(
                overlayStayExtension,
                lblStayExtContext,
                lblStayExtOldCheckout,
                txtStayExtHours,
                txtStayExtNewCheckout,
                lblStayExtPreview,
                txtStayExtRemarks);
        stayServiceSectionController.attach(
                overlayServiceOrder,
                lblSvcTitle,
                lblSvcBookingRef,
                lblSvcTotal,
                vboxServiceItems,
                btnAddServiceFromBookingDetail);
        stayServiceSectionController.attachStayRooms(
                txtStaySearch,
                cbStayRoomType,
                cbStayBookingType,
                fpStayServiceRooms);
        roomChangeSectionController.attachStayChange(
                txtStayChangeSearch,
                cbStayChangeRoomType,
                cbStayChangeBookingType,
                boxStayChangeRows);
        roomChangeSectionController.attachRoomChangeModal(
                overlayRoomChange,
                lblRoomChangeSubtitle,
                lblRoomChangeContext,
                cbRoomChangeRoomType,
                cbRoomChangeNewRoom,
                fpRoomChangeRooms,
                lblRoomChangeSelectedHint,
                lblRoomChangeOldPrice,
                lblRoomChangeNewPrice,
                lblRoomChangeDelta,
                boxRoomChangeDepositPreview,
                lblRoomChangeOldDeposit,
                lblRoomChangeNewDeposit,
                lblRoomChangeDepositDelta,
                lblRoomChangePayableHint,
                lblRoomChangeEffectiveFrom,
                lblRoomChangeValidation,
                txtRoomChangeRemarks);
        stayExtensionSectionController.attachStayExtensionRows(
                txtStayExtensionSearch,
                cbStayExtensionRoomType,
                boxStayExtensionRows);
        checkinSectionController.attach(
                overlayCheckinForm,
                lblCheckinReservationId,
                lblCheckinReservationDetailId,
                txtCheckinIdentity,
                txtCheckinGuestPhone,
                vboxCheckinGuestRows,
                vboxCheckinReservationGuests,
                lblCheckinGuestStatus,
                lblCheckinValidation);
        checkinSectionController.attachTodayCheckin(
                txtCheckinTodaySearch,
                cbCheckinTodayRoomType,
                fpTodayCheckinRooms);
        checkoutSectionController.attachTodayCheckout(
                txtCheckoutTodaySearch,
                cbCheckoutTodayRoomType,
                fpTodayCheckoutRooms);
        walkinSectionController.attachWalkinRooms(
                fpWalkinBoxes,
                lblWalkinSelection,
                fpWalkinActions,
                txtWalkinRoomSearch,
                cbWalkinRoomType);
        checkoutSectionController.attachCheckoutInvoice(
                overlayCheckoutInvoice,
                checkoutQrImageView,
                lblCheckoutInvoiceSubtitle,
                lblCheckoutInvoiceId,
                lblCheckoutReservationId,
                lblCheckoutStaff,
                lblCheckoutIssueTime,
                lblCheckoutGuest,
                lblCheckoutGuestPhone,
                lblCheckoutExpectedIn,
                lblCheckoutExpectedOut,
                vboxCheckoutRoomRows,
                vboxCheckoutBreakdowns,
                lblCheckoutTotalRoom,
                lblCheckoutTotalService,
                lblCheckoutTotalSurcharge,
                lblCheckoutTotalDiscount,
                lblCheckoutTotalDeposit,
                lblCheckoutTotalRefund,
                lblCheckoutGross,
                lblCheckoutNetPayable,
                btnCheckoutPayTransfer,
                btnCheckoutPayCash,
                paneCheckoutTransfer,
                paneCheckoutCash,
                txtCheckoutCashReceived,
                lblCheckoutCashChange,
                lblCheckoutPaymentStatus,
                lblCheckoutSignGuestName,
                lblCheckoutSignGuestTime,
                lblCheckoutSignStaffName,
                lblCheckoutSignStaffTime,
                lblCheckoutConfirmStatus,
                btnCheckoutConfirmPayment,
                lblCheckoutBank,
                lblCheckoutAccount,
                lblCheckoutAccountHolder,
                txtCheckoutTransferNote);
        bookingListSectionController.attachDetailOverlay(
                overlayBookingDetail,
                lblBookingDetailOverlayTitle,
                boxBookingDetailRows,
                btnAddServiceFromBookingDetail,
                lblDetailReservationDetailId,
                lblDetailReservationId,
                lblDetailRoom,
                lblDetailBookingType,
                lblDetailStatus,
                lblDetailExpectedCheckIn,
                lblDetailExpectedCheckOut,
                lblDetailPrice,
                lblDetailRoomTotal,
                lblDetailDeposit);
        bookingListSectionController.attachReservationList(boxReservationList);
        bookingGuestSectionController.attach(
                vboxModalGuestRows,
                lblSearchStatus,
                txtSearchPhone);
        depositReceiptSectionController.attach(
                lblReceiptBannerCode,
                lblReceiptBannerSub,
                lblWaitStatus,
                lblReceiptPhieuThu,
                lblReceiptMaDP,
                lblReceiptNhanVien,
                lblReceiptNgayTT,
                lblReceiptTenKH,
                lblReceiptCCCD,
                lblReceiptSDT,
                lblReceiptEmail,
                lblReceiptQuocTich,
                lblReceiptDiaChi,
                lblReceiptGuestId,
                lblReceiptStaffId,
                vboxReceiptRoomRows,
                lblReceiptNgayNhan,
                lblReceiptNgayTra,
                lblReceiptDem,
                lblReceiptKhach,
                lblReceiptTienPhongDesc,
                boxReceiptTotalRow,
                lblReceiptCocDesc,
                lblReceiptTienPhong,
                lblReceiptTong,
                lblReceiptCoc,
                lblReceiptConLai,
                lblReceiptNganHang,
                lblReceiptSoTaiKhoan,
                lblReceiptChuTaiKhoan,
                lblReceiptSignKH,
                lblReceiptSignKHNameHint,
                lblReceiptSignKHTime,
                lblReceiptSignNV,
                lblReceiptSignNVNameHint,
                lblReceiptSignNVTime,
                txtDepositTransferNote,
                txtDepositCashReceived,
                lblDepositChange,
                lblPaymentStatus,
                btnConfirmPayment,
                qrImageView,
                paneDepositTransfer,
                paneDepositCash,
                paneDepositQR,
                paneDepositManual);
        populateRoomTypeFilterCombo();
        populateReservationFilterCombos();
        populateTodayCheckinFilterCombos();
        populateTodayCheckoutFilterCombos();
        populateWalkinRoomFilterCombos();
        populateStayManagementFilterCombos();
        updateModalTabDependentUi();
        if (txtDepositCashReceived != null) {
            txtDepositCashReceived.textProperty().addListener((o, a, b) -> {
                depositReceiptSectionController.updateDepositCashChangeDisplay();
                depositReceiptSectionController.updateDepositConfirmButtonState();
            });
        }
        if (txtDepositTransferNote != null) {
            txtDepositTransferNote.textProperty().addListener((o, a, b) -> depositReceiptSectionController.updateDepositConfirmButtonState());
        }
        reloadData();
        showBookingSection("create");
        // Initial layout pass can happen before tab content gets stable bounds.
        // Force one extra refresh after first render so PreBooked tab shows full sections immediately.
        Platform.runLater(() -> Platform.runLater(this::refreshFilteredRowsAndVisuals));
        triggerInitialVisualSyncBurst();
    }

    public void showBookingSection(String section) {
        bookingWorkspaceSectionController.showBookingSection(section);
    }

    @FXML
    public void handleApplyReservationFilter() {
        bookingListSectionController.applyFilter(null);
    }

    @FXML
    public void handleRefreshReservationList() {
        bookingListSectionController.refresh(null);
    }

    @FXML
    public void handleApplyTodayCheckinFilter() {
        checkinSectionController.applyFilter(null);
    }

    @FXML
    public void handleApplyTodayCheckoutFilter() {
        checkoutSectionController.applyFilter(null);
    }

    @FXML
    public void handleApplyWalkinRoomFilter() {
        walkinSectionController.applyRoomFilter(null);
    }

    @FXML
    public void handleApplyStayFilter() {
        stayServiceSectionController.applyFilter(null);
    }

    @FXML
    public void handleApplyStayChangeFilter() {
        roomChangeSectionController.applyFilter(null);
    }

    @FXML
    public void handleApplyStayExtensionFilter() {
        stayExtensionSectionController.applyFilter(null);
    }

    void applyReservationFilterFromSection() {
        applyReservationFilterToUi();
    }

    void refreshReservationListFromSection() {
        reloadData();
    }

    void rebuildTodayCheckinFromSection() {
        rebuildTodayCheckinRooms(loadedRowsCache);
    }

    void rebuildTodayCheckoutFromSection() {
        rebuildTodayCheckoutRooms(loadedRowsCache);
    }

    void rebuildWalkinRoomsFromSection() {
        rebuildWalkinBoxes(rows);
    }

    List<String> reservationRoomIdsFromSection() {
        return List.copyOf(reservationRoomIds);
    }

    Map<String, String> roomStatusByIdCacheFromSection() {
        return Map.copyOf(roomStatusByIdCache);
    }

    int compareRoomIdAscFromSection(String a, String b) {
        return compareRoomIdAsc(a, b);
    }

    Optional<String> selectedRoomTypeIdFromComboFromSection(ComboBox<String> combo) {
        return selectedRoomTypeIdFromCombo(combo);
    }

    boolean roomConflictsWithReservationFromSection(String roomId, LocalDateTime desiredStart, LocalDateTime desiredEnd) {
        return roomConflictsWithReservation(roomId, desiredStart, desiredEnd);
    }

    void fillPrebookContextMenuFromSection(ContextMenu menu, PendingDepositRowDto row) {
        prebookActionMenuSectionController.fill(menu, row);
    }

    void showBookingDetailFromSection(PendingDepositRowDto row) {
        showBookingDetail(row);
    }

    void performStartInspectionFromSection(PendingDepositRowDto row) {
        performStartInspection(row);
    }

    void performCompleteCheckoutFromSection(PendingDepositRowDto row) {
        performCompleteCheckout(row);
    }

    void showDamageSurchargeDialogFromSection(PendingDepositRowDto row) {
        showDamageSurchargeDialog(row);
    }

    void performIssueInvoiceFromSection(PendingDepositRowDto row) {
        performIssueInvoice(row);
    }

    void performPreBookedCheckInFromSection(PendingDepositRowDto row) {
        performPreBookedCheckIn(row);
    }

    void performNoShowFromSection(PendingDepositRowDto row) {
        performNoShow(row);
    }

    LocalDateTime noShowEligibleAtFromSection(PendingDepositRowDto row) {
        return noShowEligibleAt(row);
    }

    String normalizeReservationDetailStatusFromSection(String raw) {
        return normalizeReservationDetailStatus(raw);
    }

    void rebuildStayServiceFromSection() {
        stayServiceSectionController.rebuildStayServiceRooms(loadedRowsCache);
    }

    void rebuildStayChangeFromSection() {
        roomChangeSectionController.rebuildStayChangeRows(loadedRowsCache);
    }

    void rebuildStayExtensionFromSection() {
        stayExtensionSectionController.rebuildStayExtensionRows(loadedRowsCache);
    }

    String currentStaffIdFromSection() {
        return currentStaffIdOrNull();
    }

    String displayRoomNameFromSection(String roomId) {
        return displayRoomNameForId(roomId);
    }

    int bookingGuestCountFromSection() {
        return bookingGuestSectionController.guestCount();
    }

    void extendWalkInStayFromSection(String reservationDetailId,
                                     String staffId,
                                     LocalDateTime newExpectedCheckout,
                                     String remarks) throws ServiceException {
        bookingService.extendWalkInStay(reservationDetailId, staffId, newExpectedCheckout, remarks);
    }

    void reloadDataFromSection() {
        reloadData();
    }

    void refreshFilteredRowsAndVisualsFromSection() {
        refreshFilteredRowsAndVisuals();
    }

    void setFilteredRowsFromSection(List<PendingDepositRowDto> filteredRows) {
        rows.setAll(filteredRows);
    }

    int loadedRowsCountFromSection() {
        return loadedRowsCache.size();
    }

    void scheduleRebuildBookingLikeVisualsFromSection() {
        scheduleRebuildBookingLikeVisuals();
    }

    List<PendingDepositRowDto> filterRowsByReservationIdFromSection(List<PendingDepositRowDto> source, String reservationIdQuery) {
        return bookingService.filterRowsByReservationId(source, reservationIdQuery);
    }

    List<PendingDepositRowDto> pendingDepositRowsFromSection() {
        return bookingService.getPendingDepositRows();
    }

    void setReservationRoomIdsFromSection(List<String> roomIds) {
        reservationRoomIds = new ArrayList<>(roomIds);
    }

    void replaceLoadedRowsFromSection(List<PendingDepositRowDto> rowsToLoad) {
        loadedRowsCache.clear();
        loadedRowsCache.addAll(rowsToLoad);
    }

    void clearRowsAndReservationRoomsAfterLoadFailureFromSection() {
        rows.clear();
        loadedRowsCache.clear();
        reservationRoomIds.clear();
    }

    void setSummaryTextFromSection(String text) {
        if (lblSummary != null) {
            lblSummary.setText(text);
        }
    }

    void clearBookingCachesFromSection() {
        roomStatusByIdCache.clear();
        roomTypeIdByRoomIdCache.clear();
        roomDisplayNameCache.clear();
        roomTypeSummaryUiCache.clear();
    }

    void putRoomStatusesFromSection(Map<String, String> statuses) {
        roomStatusByIdCache.putAll(statuses);
    }

    void cacheRoomDisplayNameFromSection(String roomId, String roomName) {
        roomDisplayNameCache.put(roomId, roomName);
    }

    boolean hasRoomDisplayNameFromSection(String roomId) {
        return roomDisplayNameCache.containsKey(roomId);
    }

    void cacheRoomTypeIdFromSection(String roomId, String roomTypeId) {
        roomTypeIdByRoomIdCache.put(roomId, roomTypeId);
    }

    List<RoomTypeSummaryDto> roomTypeSummariesDirectFromSection() throws ServiceException {
        return bookingService.getRoomTypeSummaries();
    }

    void addRoomTypeSummariesToUiCacheFromSection(List<RoomTypeSummaryDto> summaries) {
        roomTypeSummaryUiCache.addAll(summaries);
    }

    String displayRoomNameForRowFromSection(PendingDepositRowDto row) {
        return displayRoomNameForRow(row);
    }

    List<ExtraService> listActiveExtraServicesFromSection() throws ServiceException {
        return bookingService.listActiveExtraServices();
    }

    void recordExtraServicesForStayingDetailFromSection(String reservationDetailId,
                                                        List<ServiceOrderLine> lines) throws ServiceException {
        bookingService.recordExtraServicesForStayingDetail(reservationDetailId, lines);
    }

    List<Guest> searchGuestsFromSection(String keyword, int limit) throws ServiceException {
        return guestService.searchGuests(keyword, limit);
    }

    Optional<Guest> findGuestByIdFromSection(String guestId) throws ServiceException {
        return guestService.findById(guestId);
    }

    void scrollNewBookingModalToCustomerSectionFromSection() {
        scrollNewBookingModalToCustomerSection();
    }

    void appendSelectedGuestNoteFromSection(String note) {
        if (note == null || note.isBlank() || txtNote == null) {
            return;
        }
        String base = txtNote.getText() != null ? txtNote.getText().trim() : "";
        txtNote.setText(base.isEmpty() ? note : base + " | " + note);
    }

    void restoreNewBookingOverlayFromSection() {
        if (overlayNewBooking != null) {
            overlayNewBooking.setVisible(true);
            overlayNewBooking.toFront();
        }
    }

    void ensureGuestsAvailableForCheckInFromSection(List<String> guestIds,
                                                    String reservationDetailId) throws ServiceException {
        bookingService.ensureGuestsAvailableForCheckIn(guestIds, reservationDetailId);
    }

    boolean guestBelongsToReservationFromSection(String reservationId, String guestId) throws ServiceException {
        return bookingService.guestBelongsToReservation(reservationId, guestId);
    }

    void attachGuestToReservationIfAbsentFromSection(String reservationId, String guestId, String bookingType) throws ServiceException {
        bookingService.attachGuestToReservationIfAbsent(reservationId, guestId, bookingType);
    }

    List<Guest> listGuestsForReservationFromSection(String reservationId) throws ServiceException {
        return bookingService.listGuestsForReservation(reservationId);
    }

    void checkInPreBookedDetailFromSection(String reservationDetailId, String staffId) throws ServiceException {
        bookingService.checkInPreBookedDetail(reservationDetailId, staffId);
    }

    void addGuestToStayingDetailFromSection(String reservationId,
                                            String reservationDetailId,
                                            String guestId,
                                            String bookingType) throws ServiceException {
        bookingService.addGuestToStayingDetail(reservationId, reservationDetailId, guestId, bookingType);
    }

    void saveGuestFromSection(Guest guest, boolean allowCreate) throws ServiceException {
        guestService.saveGuest(guest, allowCreate);
    }

    Window ownerWindowFromSection() {
        return rootPane != null && rootPane.getScene() != null ? rootPane.getScene().getWindow() : null;
    }

    void setSuppressBookingOverlayOnGuestReturnFromSection(boolean value) {
        suppressBookingOverlayOnGuestReturn = value;
    }

    boolean consumeSuppressBookingOverlayOnGuestReturnFromSection() {
        if (!suppressBookingOverlayOnGuestReturn) {
            return false;
        }
        suppressBookingOverlayOnGuestReturn = false;
        return true;
    }

    boolean hasPendingCheckinFromSection() {
        return checkinSectionController.hasPendingCheckin();
    }

    void restoreCheckinOverlayFromSection() {
        checkinSectionController.restoreOverlay();
    }

    List<PendingDepositRowDto> loadedRowsForSection() {
        return List.copyOf(loadedRowsCache);
    }

    String mapReservationStatusViFromSection(String raw) {
        return mapReservationStatusVi(raw);
    }

    String formatDateTimeOrDashFromSection(LocalDateTime value) {
        return formatDateTimeOrDash(value);
    }

    String formatMoneyOrDashFromSection(BigDecimal amount) {
        return formatMoneyOrDash(amount);
    }

    Button actionButtonFromSection(String text, Runnable action, String styleClass) {
        return actionButton(text, action, styleClass);
    }

    List<ServiceUsageSummary> listServiceUsagesForDetailFromSection(String reservationDetailId) throws ServiceException {
        return bookingService.listServiceUsagesForDetail(reservationDetailId);
    }

    List<Guest> listGuestsForDetailFromSection(String reservationDetailId) throws ServiceException {
        return bookingService.listGuestsForDetail(reservationDetailId);
    }

    void openServiceOrderFromSection(PendingDepositRowDto row) {
        openServiceOrderModal(row);
    }

    void promptChangeRoomFromSection(PendingDepositRowDto row) {
        roomChangeSectionController.open(row);
    }

    void openStayExtensionFromSection(PendingDepositRowDto row) {
        openStayExtensionModal(row);
    }

    void performCancelPendingFromSection(PendingDepositRowDto row) {
        performCancelPending(row);
    }

    void performCancelReservationFromSection(String reservationId) {
        performCancelReservation(reservationId);
    }

    void cancelPendingDetailFromSection(String reservationDetailId, String staffId) throws ServiceException {
        bookingService.cancelPendingDetail(reservationDetailId, staffId);
    }

    String resolveRoomTypeNameForAvailableCardFromSection(String roomId) {
        return resolveRoomTypeNameForAvailableCard(roomId);
    }

    String currentStaffIdForDisplayFromSection() {
        return currentStaffIdForDisplayOrNull();
    }

    Staff findStaffByIdFromSection(String staffId) throws ServiceException {
        return adminService.findStaffById(staffId);
    }

    String resolveStaffDisplayNameFromSection(String staffId, UserAccount user) {
        return resolveStaffDisplayName(staffId, user);
    }

    Guest enrichGuestFromDatabaseFromSection(Guest guest) {
        return enrichGuestFromDatabase(guest);
    }

    String searchPhoneTextFromSection() {
        return txtSearchPhone != null && txtSearchPhone.getText() != null ? txtSearchPhone.getText().trim() : "";
    }

    String formatDateTimeForSection(LocalDateTime value) {
        return formatDateTime(value);
    }

    void markNoShowPreBookedDetailFromSection(String reservationDetailId, String staffId) throws ServiceException {
        bookingService.markNoShowPreBookedDetail(reservationDetailId, staffId);
    }

    void startRoomInspectionFromSection(String reservationDetailId, String staffId) throws ServiceException {
        bookingService.startRoomInspection(reservationDetailId, staffId);
    }

    void completeCheckoutFromSection(String reservationDetailId) throws ServiceException {
        bookingService.completeCheckout(reservationDetailId);
    }

    boolean safePaymentReadyFromSection(String reservationId) {
        return safePaymentReady(reservationId);
    }

    void showCheckoutInvoiceFromSection(String reservationId) {
        showCheckoutInvoice(reservationId);
    }

    CheckoutInvoiceDraft buildCheckoutInvoiceDraftFromSection(String reservationId, String staffId) throws ServiceException {
        return bookingService.buildCheckoutInvoiceDraft(reservationId, staffId);
    }

    String mapBookingTypeViFromSection(String raw) {
        return mapBookingTypeVi(raw);
    }

    BigDecimal parseMoneyVndFromSection(String raw) {
        return parseMoneyVnd(raw);
    }

    String toWholeVndInputFromSection(BigDecimal amount) {
        return toWholeVndInput(amount);
    }

    boolean isDepositPaymentBankTransferFromSection() {
        return depositPaymentBankTransfer;
    }

    void setDepositPaymentBankTransferFromSection(boolean value) {
        depositPaymentBankTransfer = value;
    }

    boolean isDepositModeQrFromSection() {
        return depositModeQr;
    }

    void setDepositModeQrFromSection(boolean value) {
        depositModeQr = value;
    }

    boolean isDepositBankTransferConfirmedFromSection() {
        return depositBankTransferConfirmed;
    }

    void setDepositBankTransferConfirmedFromSection(boolean value) {
        depositBankTransferConfirmed = value;
    }

    boolean isDepositPaymentProcessingFromSection() {
        return depositPaymentProcessing;
    }

    void setDepositPaymentProcessingFromSection(boolean value) {
        depositPaymentProcessing = value;
    }

    BigDecimal pendingDepositTotalFromSection() {
        return pendingDepositTotal;
    }

    String pendingDepositReservationIdFromSection() {
        return pendingDepositReservationId;
    }

    List<PendingDepositSplit> pendingDepositSplitsFromSection() {
        return List.copyOf(pendingDepositSplits);
    }

    boolean hasPendingReservationDraftFromSection() {
        return pendingReservationDraft != null;
    }

    boolean isPendingDepositReservationPreBookedFromSection() {
        return isPendingDepositReservationPreBooked();
    }

    void setPendingDepositFromNewReservationFromSection(boolean value) {
        pendingDepositFromNewReservation = value;
    }

    void hideDepositReceiptOverlayFromSection() {
        if (overlayReceiptModal != null) {
            overlayReceiptModal.setVisible(false);
            overlayReceiptModal.setManaged(false);
        }
    }

    void clearPendingDepositStateFromSection() {
        clearPendingDepositState();
    }

    void clearRoomChangePaymentStateFromSection() {
        clearRoomChangePaymentState();
    }

    boolean isRoomChangePaymentFlowFromSection() {
        return isRoomChangePaymentFlow();
    }

    String roomChangePaymentRemarksFromSection() {
        return roomChangePaymentRemarks();
    }

    void ensureCanCollectDepositFromSection(String staffId) throws ServiceException {
        bookingService.ensureCanCollectDeposit(staffId);
    }

    void persistPendingReservationDraftBeforeDepositFromSection() {
        bookingCreationSectionController.persistPendingReservationDraftBeforeDeposit();
    }

    void collectDepositFromSection(String receiptId,
                                   String staffId,
                                   String reservationDetailId,
                                   BigDecimal amount,
                                   boolean bankTransfer,
                                   String remarks) throws ServiceException {
        bookingService.collectDeposit(receiptId, staffId, reservationDetailId, amount, bankTransfer, remarks);
    }

    void applyRoomChangeAfterDepositFromSection(String staffId) throws ServiceException {
        PendingDepositRowDto row = roomChangeSectionController.pendingPaymentRow();
        String targetRoomId = roomChangeSectionController.pendingTargetRoomId();
        if (row != null && targetRoomId != null) {
            bookingService.changeRoomForDetail(
                    row.getReservationDetailId(),
                    targetRoomId,
                    staffId,
                    roomChangeSectionController.remarks() != null ? roomChangeSectionController.remarks() : "Đổi phòng sau thu chênh lệch",
                    roomChangeSectionController.effectiveFromOrNow());
        }
    }

    PayOsPaymentService.PaymentSession createCheckoutPayOsSessionFromSection(String description,
                                                                             BigDecimal amount,
                                                                             String content) throws ServiceException {
        return payOsPaymentService.createPayment(description, amount, content);
    }

    void cancelCheckoutPayOsSessionFromSection(PayOsPaymentService.PaymentSession session, String reason) throws ServiceException {
        payOsPaymentService.cancelPayment(session, reason);
    }

    String printCheckoutPosFromSection(CheckoutInvoiceDraft draft, boolean bankTransfer) throws ServiceException {
        return posInvoicePrintService.printPaidInvoice(draft, bankTransfer);
    }

    String printCheckoutEstimateFromSection(CheckoutInvoiceDraft draft) throws ServiceException {
        return posInvoicePrintService.printEstimate(draft);
    }

    String confirmCheckoutInvoicePaymentFromSection(CheckoutPaymentRequest request) throws ServiceException {
        return bookingService.confirmCheckoutInvoicePayment(request);
    }

    void emailCheckoutInvoicePdfFromSection(String invoiceId, String recipientEmail) throws ServiceException {
        checkoutInvoiceEmailService.sendInvoicePdf(invoiceId, recipientEmail);
    }

    String representativeEmailForReservationFromSection(String reservationId) throws ServiceException {
        return bookingService.findRepresentativeEmailForReservation(reservationId).orElse("");
    }

    void completePendingCheckoutRowsBeforePaymentFromSection(String reservationId) {
        checkoutSectionController.completePendingCheckoutRowsBeforePayment(reservationId);
    }

    boolean isReservationReadyForPaymentFromSection(String reservationId) {
        return bookingService.isReservationReadyForPayment(reservationId);
    }

    List<RoomAsset> listCompensatableRoomAssetsFromSection(String roomId) throws ServiceException {
        return bookingService.listCompensatableRoomAssets(roomId);
    }

    void recordDamageSurchargeFromSection(String reservationDetailId,
                                          String staffId,
                                          List<DamageSurchargeOrderLine> lines,
                                          String remarks) throws ServiceException {
        bookingService.recordDamageSurcharge(reservationDetailId, staffId, lines, remarks);
    }

    int damageQuantityAlreadyChargedFromSection(String reservationDetailId, String assetId) throws ServiceException {
        return bookingService.damageQuantityAlreadyCharged(reservationDetailId, assetId);
    }

    void startRoomCleaningFromSection(String roomId) throws ServiceException {
        bookingService.startRoomCleaning(roomId);
    }

    void markRoomVacantReadyFromSection(String roomId) throws ServiceException {
        bookingService.markRoomVacantReady(roomId);
    }

    List<RoomTypeSummaryDto> roomTypeSummariesForSection() throws ServiceException {
        if (roomTypeSummaryUiCache.isEmpty()) {
            roomTypeSummaryUiCache.addAll(bookingService.getRoomTypeSummaries());
        }
        return List.copyOf(roomTypeSummaryUiCache);
    }

    List<RoomTypeSummaryDto> roomTypeSummaryUiCacheFromSection() {
        return List.copyOf(roomTypeSummaryUiCache);
    }

    String roomTypeIdForRoomFromSection(String roomId) {
        return roomTypeIdByRoomIdCache.get(roomId);
    }

    Node createTodayOperationCardFromSection(PendingDepositRowDto row, boolean checkinMode) {
        return createTodayOperationCard(row, checkinMode);
    }

    Node createStayServiceCardFromSection(PendingDepositRowDto row) {
        return createStayServiceCard(row);
    }

    Node createStayActionRowFromSection(PendingDepositRowDto row,
                                        String actionText,
                                        Consumer<PendingDepositRowDto> action) {
        return createStayActionRow(row, actionText, action);
    }

    Label emptyStateFromSection(String text) {
        return emptyState(text);
    }

    String digitsOnlyFromSection(String raw) {
        return digitsOnly(raw);
    }

    boolean isCheckedInRowFromSection(PendingDepositRowDto row) {
        return isCheckedInRow(row);
    }

    boolean isWalkInRowFromSection(PendingDepositRowDto row) {
        return isWalkInRow(row);
    }

    boolean isPreBookedRowFromSection(PendingDepositRowDto row) {
        return isPreBookedRow(row);
    }

    boolean isWalkInHourlyRowFromSection(PendingDepositRowDto row) {
        return isWalkInHourlyRow(row);
    }

    boolean isShortHourlyWalkinFromSection(PendingDepositRowDto row) {
        return isShortHourlyWalkin(row);
    }

    Optional<String> findRoomTypeIdFromSection(String roomId) {
        return bookingService.findRoomTypeId(roomId);
    }

    List<String> activeRoomIdsOrderedFromSection() {
        return bookingService.getActiveRoomIdsOrdered();
    }

    Map<String, String> roomStatusesForIdsFromSection(List<String> roomIds) {
        return bookingService.getRoomStatusesForIds(roomIds);
    }

    BookingStayEstimate estimateStayForRoomsFromSection(List<String> roomIds,
                                                        LocalDateTime checkIn,
                                                        LocalDateTime checkOut,
                                                        boolean hourly,
                                                        boolean preBooked,
                                                        int adultCount) {
        return bookingService.estimateStayForRooms(roomIds, checkIn, checkOut, hourly, preBooked, adultCount);
    }

    String resolveRoomDisplayNameFromSection(String roomId) {
        return bookingService.resolveRoomDisplayName(roomId);
    }

    void changeRoomForDetailFromSection(String reservationDetailId,
                                        String newRoomId,
                                        String staffId,
                                        String remarks,
                                        LocalDateTime effectiveFrom) throws ServiceException {
        bookingService.changeRoomForDetail(reservationDetailId, newRoomId, staffId, remarks, effectiveFrom);
    }

    void prepareRoomChangeDepositPaymentFromSection(PendingDepositRowDto row,
                                                   String targetRoomId,
                                                   BigDecimal targetPrice,
                                                   BigDecimal amountToPay,
                                                   BigDecimal newDeposit,
                                                   String receiptId) {
        pendingRoomChangeRow = row;
        pendingRoomChangeTargetRoomId = targetRoomId;
        pendingRoomChangeTargetPrice = targetPrice != null ? targetPrice : BigDecimal.ZERO;
        pendingRoomChangeAmountToPay = amountToPay != null ? amountToPay : BigDecimal.ZERO;
        pendingRoomChangeReceiptId = receiptId;
        pendingRoomChangeSelectedDeposit = newDeposit != null ? newDeposit : BigDecimal.ZERO;
        pendingDepositSplits.clear();
        pendingDepositSplits.add(new PendingDepositSplit(
                receiptId,
                row.getReservationDetailId(),
                pendingRoomChangeAmountToPay));
        pendingDepositTotal = pendingRoomChangeAmountToPay;
        pendingDepositReservationId = row.getReservationId();
        pendingDepositFromNewReservation = false;
        prepareRoomChangeReceiptUi(currentStaffIdOrNull());
    }

    void showDepositReceiptOverlayFromSection() {
        debugBookingAction("showDepositReceiptOverlayFromSection ENTRY overlayInjected=" + (overlayReceiptModal != null)
                + ", rootInjected=" + (rootPane != null)
                + ", overlayParent=" + (overlayReceiptModal != null ? describeMouseTarget(overlayReceiptModal.getParent()) : "null"));
        if (overlayReceiptModal != null) {
            if (rootPane != null && overlayReceiptModal.getParent() != rootPane) {
                if (overlayReceiptModal.getParent() instanceof StackPane oldParent) {
                    oldParent.getChildren().remove(overlayReceiptModal);
                }
                rootPane.getChildren().add(overlayReceiptModal);
            }
            overlayReceiptModal.setDisable(false);
            overlayReceiptModal.setMouseTransparent(false);
            overlayReceiptModal.setPickOnBounds(true);
            overlayReceiptModal.setOpacity(1);
            overlayReceiptModal.setMaxWidth(Double.MAX_VALUE);
            overlayReceiptModal.setMaxHeight(Double.MAX_VALUE);
            overlayReceiptModal.setManaged(true);
            overlayReceiptModal.setVisible(true);
            overlayReceiptModal.applyCss();
            overlayReceiptModal.layout();
            overlayReceiptModal.toFront();
            if (rootPane != null) {
                rootPane.applyCss();
                rootPane.layout();
            }
            debugBookingAction("showDepositReceiptOverlayFromSection VISIBLE_NOW visible=" + overlayReceiptModal.isVisible()
                    + ", managed=" + overlayReceiptModal.isManaged()
                    + ", disabled=" + overlayReceiptModal.isDisabled()
                    + ", mouseTransparent=" + overlayReceiptModal.isMouseTransparent());
            Platform.runLater(() -> {
                overlayReceiptModal.setDisable(false);
                overlayReceiptModal.setMouseTransparent(false);
                overlayReceiptModal.setManaged(true);
                overlayReceiptModal.setVisible(true);
                overlayReceiptModal.toFront();
                overlayReceiptModal.requestFocus();
                debugBookingAction("showDepositReceiptOverlayFromSection RUN_LATER visible=" + overlayReceiptModal.isVisible()
                        + ", managed=" + overlayReceiptModal.isManaged()
                        + ", disabled=" + overlayReceiptModal.isDisabled()
                        + ", mouseTransparent=" + overlayReceiptModal.isMouseTransparent());
            });
        } else {
            debugBookingAction("showDepositReceiptOverlayFromSection RETURN overlayReceiptModal is null");
        }
    }

    void setOpenNextBookingModalAsWalkInOnlyFromSection(boolean value) {
        openNextBookingModalAsWalkInOnly = value;
    }

    boolean isOpenNextBookingModalAsWalkInOnlyFromSection() {
        return openNextBookingModalAsWalkInOnly;
    }

    void clearBookingGuestsFromSection() {
        bookingGuestSectionController.clear();
    }

    void rebuildNewBookingModalCustomerTabsFromSection(boolean walkinOnly) {
        rebuildNewBookingModalCustomerTabs(walkinOnly);
    }

    void setDraftReservationIdFromSection(String reservationId) {
        draftReservationId = reservationId;
    }

    void setSingleWalkinRoomIdFromSection(String roomId) {
        singleWalkinRoomId = roomId;
    }

    void updateModalTabDependentUiFromSection() {
        updateModalTabDependentUi();
    }

    boolean isModalWalkinSelectedFromSection() {
        return isModalWalkinSelected();
    }

    String currentBookingSectionFromSection() {
        return currentBookingSection;
    }

    void setCurrentBookingSectionFromSection(String currentBookingSection) {
        this.currentBookingSection = currentBookingSection;
    }

    String singleWalkinRoomIdFromSection() {
        return singleWalkinRoomId;
    }

    LocalDate walkinFormDateOrTodayFromSection() {
        return walkinFormDateOrToday();
    }

    boolean hasPendingPrebookForRoomOnDateFromSection(String roomId, LocalDate date) {
        return hasPendingPrebookForRoomOnDate(roomId, date);
    }

    void enforceSingleSelectionForWalkinFromSection() {
        enforceSingleSelectionForWalkin();
    }

    void refreshModalPriceSummaryFromSection() {
        refreshModalPriceSummary();
    }

    void prepareNewBookingFormFromSection(boolean forceWalkInOnly) {
        prepareNewBookingForm(forceWalkInOnly);
    }

    List<String> modalSelectedRoomIdsFromSection() {
        return List.copyOf(modalSelectedRoomIds);
    }

    boolean isWalkinHourlySelectedFromSection() {
        return isWalkinHourlySelected();
    }

    boolean hasPrebookDateTimeInputsFromSection() {
        return txtCheckinTime != null && txtCheckoutTime != null;
    }

    LocalDateTime[] resolveStayWindowFromModalFromSection(boolean walkinTab) {
        return resolveStayWindowFromModal(walkinTab);
    }

    int parseModalChildrenCountFromSection() {
        return parseModalChildrenCount();
    }

    String validateGuestRowsForBookingFromSection() {
        return bookingGuestSectionController.validateGuestRowsForBooking();
    }

    String validateSelectedRoomGuestCapacityFromSection() {
        return validateSelectedRoomGuestCapacity();
    }

    String resolveDraftReservationIdFromSection() {
        return resolveDraftReservationId();
    }

    void refreshLeaderGuestForReceiptFromSection() {
        bookingGuestSectionController.refreshLeaderGuestForReceipt();
    }

    List<ReservationGuestRoleAssignment> snapshotReservationGuestAssignmentsFromSection() {
        return bookingGuestSectionController.snapshotReservationGuestAssignments();
    }

    Guest snapshotRepresentativeGuestFromSection() {
        return bookingGuestSectionController.snapshotRepresentativeGuest();
    }

    String createReservationMultiRoomFromSection(String reservationId,
                                                String staffId,
                                                String bookingType,
                                                List<String> roomIds,
                                                LocalDateTime expectedCheckIn,
                                                LocalDateTime expectedCheckOut,
                                                String remarks,
                                                Integer adultCount,
                                                boolean hourlyRental) {
        return bookingService.createReservationMultiRoom(
                reservationId,
                staffId,
                bookingType,
                roomIds,
                expectedCheckIn,
                expectedCheckOut,
                remarks,
                adultCount,
                hourlyRental);
    }

    void persistReservationGuestDetailsFromSection(String reservationId, String bookingType) throws ServiceException {
        persistReservationGuestDetails(reservationId, bookingType);
    }

    void attachGuestsToReservationFromSection(String reservationId,
                                             String bookingType,
                                             List<ReservationGuestRoleAssignment> guests) throws ServiceException {
        bookingService.attachGuestsToReservation(reservationId, bookingType, guests);
    }

    PendingReservationDraft pendingReservationDraftFromSection() {
        return pendingReservationDraft;
    }

    PendingDepositSplit pendingDepositSplitAtFromSection(int index) {
        return pendingDepositSplits.get(index);
    }

    void replacePendingDepositSplitsAfterDraftPersistFromSection(List<PendingDepositSplit> actualSplits,
                                                                 String reservationId) {
        pendingDepositSplits.clear();
        pendingDepositSplits.addAll(actualSplits);
        pendingDepositReservationId = reservationId;
        pendingReservationDraft = null;
    }

    void preparePendingDepositForNewReservationFromSection(String reservationId,
                                                          String staffId,
                                                          String bookingType,
                                                          List<String> roomsSnap,
                                                          LocalDateTime checkIn,
                                                          LocalDateTime checkOut,
                                                          String remarks,
                                                          Integer adults,
                                                          boolean hourlyWalkin,
                                                          BookingStayEstimate est,
                                                          List<ReservationGuestRoleAssignment> guests) {
        pendingDepositSplits.clear();
        pendingDepositSplits.addAll(buildPendingDepositSplitsForDraft(roomsSnap, est));
        pendingDepositTotal = est.depositRecommended();
        pendingDepositReservationId = reservationId;
        pendingDepositFromNewReservation = true;
        pendingReservationDraft = new PendingReservationDraft(
                reservationId,
                staffId,
                bookingType,
                List.copyOf(roomsSnap),
                checkIn,
                checkOut,
                remarks,
                adults,
                hourlyWalkin,
                guests);
    }

    void populateDepositReceiptUiFromSection(BookingStayEstimate est,
                                             String reservationId,
                                             LocalDateTime in,
                                             LocalDateTime out,
                                             int adults,
                                             int children,
                                             Guest representativeSnap,
                                             List<String> roomIdsSnap) {
        populateDepositReceiptUi(est, reservationId, in, out, adults, children, representativeSnap, roomIdsSnap);
    }

    void ensureGuestsAvailableForNewStayFromSection(List<String> guestIds) throws ServiceException {
        bookingService.ensureGuestsAvailableForNewStay(guestIds);
    }

    private void performPreBookedCheckIn(PendingDepositRowDto row) {
        checkinSectionController.open(row);
    }

    @FXML
    public void closeCheckinModal() {
        checkinSectionController.close();
    }

    @FXML
    public void confirmCheckinModal() {
        checkinSectionController.confirm();
    }

    @FXML
    public void handleCheckinCustomer(ActionEvent event) {
        checkinSectionController.handleCustomerLookup(event);
    }

    @FXML
    public void goToCustomerModuleForCheckin(ActionEvent event) {
        checkinSectionController.goToCustomerModule(event);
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
        roomChangeSectionController.open(row);
    }

    @FXML
    private void closeRoomChangeModal() {
        roomChangeSectionController.close();
    }

    @FXML
    private void confirmRoomChangeModal() {
        roomChangeSectionController.confirm();
    }

    private BigDecimal selectedRoomChangeDepositAmount() {
        if (pendingRoomChangeTargetRoomId == null) {
            return BigDecimal.ZERO;
        }
        return pendingRoomChangeSelectedDeposit != null ? pendingRoomChangeSelectedDeposit : BigDecimal.ZERO;
    }

    private void prepareRoomChangeReceiptUi(String staffId) {
        String reservationId = pendingDepositReservationId != null && !pendingDepositReservationId.isBlank()
                ? pendingDepositReservationId
                : (pendingRoomChangeRow != null ? nz(pendingRoomChangeRow.getReservationId()) : "—");
        depositReceiptSectionController.populateRoomChangeReceiptUi(
                pendingRoomChangeRow,
                pendingRoomChangeTargetRoomId,
                pendingRoomChangeTargetPrice,
                pendingRoomChangeAmountToPay,
                selectedRoomChangeDepositAmount(),
                pendingRoomChangeReceiptId,
                reservationId,
                staffId);
    }

    private boolean isRoomChangePaymentFlow() {
        return roomChangeSectionController.isPaymentFlow();
    }

    private String roomChangePaymentRemarks() {
        return roomChangeSectionController.paymentRemarks();
    }

    private void clearRoomChangePaymentState() {
        pendingRoomChangeRow = null;
        pendingRoomChangeTargetRoomId = null;
        pendingRoomChangeTargetPrice = BigDecimal.ZERO;
        pendingRoomChangeAmountToPay = BigDecimal.ZERO;
        pendingRoomChangeSelectedDeposit = BigDecimal.ZERO;
        pendingRoomChangeReceiptId = null;
        roomChangeSectionController.clearPaymentState();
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

    private void openStayExtensionModal(PendingDepositRowDto row) {
        stayExtensionSectionController.open(row);
    }

    @FXML
    public void closeStayExtensionModal() {
        stayExtensionSectionController.close();
    }

    @FXML
    public void confirmStayExtensionModal() {
        stayExtensionSectionController.confirm();
    }

    private void performCancelPending(PendingDepositRowDto row) {
        cancellationSectionController.cancelPending(row);
    }

    private void performCancelReservation(String reservationId) {
        cancellationSectionController.cancelReservation(reservationId);
    }

    private String formatDateTime(LocalDateTime value) {
        return value != null ? value.format(DTF_DATETIME_UI) : "—";
    }

    private void performNoShow(PendingDepositRowDto row) {
        checkoutSectionController.markNoShow(row);
    }

    private LocalDateTime noShowEligibleAt(PendingDepositRowDto row) {
        return checkoutSectionController.noShowEligibleAt(row);
    }

    private void performStartInspection(PendingDepositRowDto row) {
        checkoutSectionController.startInspection(row);
    }

    private void performCompleteCheckout(PendingDepositRowDto row) {
        checkoutSectionController.completeCheckout(row);
    }

    private void showDamageSurchargeDialog(PendingDepositRowDto row) {
        checkoutSectionController.showDamageSurchargeDialog(row);
    }

    private void performIssueInvoice(PendingDepositRowDto row) {
        checkoutSectionController.issueInvoice(row);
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
        bookingFormSectionController.setupPrebookDatePickers();
    }

    private void syncPrebookDatePickersFromText() {
        bookingFormSectionController.syncPrebookDatePickersFromText();
    }

    private LocalDate minPrebookCheckinDate() {
        return bookingFormSectionController.minPrebookCheckinDate();
    }

    /** Gọi từ menu Walk-in cũ (nếu có); mở modal mẫu main_mau, tab vãng lai, gợi ý phòng. */
    private void performWalkInBook(String roomId) {
        walkinSectionController.performWalkInBook(roomId);
    }

    @FXML
    public void showNewBookingModal(ActionEvent event) {
        bookingWorkspaceSectionController.showNewBookingModal(event);
    }

    private void prepareNewBookingForm(boolean forceWalkInOnly) {
        bookingFormSectionController.prepareNewBookingForm(forceWalkInOnly);
    }

    @FXML
    public void closeNewBookingModal() {
        bookingWorkspaceSectionController.closeNewBookingModal();
    }

    @FXML
    public void confirmNewBooking(ActionEvent event) {
        debugBookingAction("confirmNewBooking ENTRY source=" + (event != null ? describeMouseTarget(event.getSource()) : "null")
                + ", currentSection=" + currentBookingSection
                + ", selectedRooms=" + modalSelectedRoomIds
                + ", modalWalkinMode=" + modalWalkinMode
                + ", overlayReceiptInjected=" + (overlayReceiptModal != null));
        long now = System.nanoTime();
        if (now - lastConfirmNewBookingNanos < 250_000_000L) {
            debugBookingAction("confirmNewBooking RETURN duplicate debounce");
            return;
        }
        lastConfirmNewBookingNanos = now;
        bookingCreationSectionController.confirmNewBooking(event);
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
        return bookingFormSectionController.parseModalChildrenCount();
    }

    private List<PendingDepositSplit> buildPendingDepositSplitsForDraft(List<String> roomIds, BookingStayEstimate est) {
        return depositReceiptSectionController.buildPendingDepositSplitsForDraft(roomIds, est);
    }

    private void populateDepositReceiptUi(BookingStayEstimate est,
                                          String reservationId,
                                          LocalDateTime in,
                                          LocalDateTime out,
                                          int adults,
                                          int children,
                                          Guest representativeSnap,
                                          List<String> roomIdsSnap) {
        depositReceiptSectionController.populateDepositReceiptUi(
                est,
                reservationId,
                in,
                out,
                adults,
                children,
                representativeSnap,
                roomIdsSnap,
                List.copyOf(pendingDepositSplits));
        depositPaymentBankTransfer = true;
        depositModeQr = true;
        depositBankTransferConfirmed = false;
        depositPaymentProcessing = false;
        depositReceiptSectionController.applyDepositPaneVisibility();
        depositReceiptSectionController.refreshDepositTransferQr();
        depositReceiptSectionController.updateDepositConfirmButtonState();
    }

    /**
     * Điểm móc cho luồng PayOS: chỉ khi gateway báo đã thanh toán thì mới mở nút xác nhận.
     */
    public void markDepositBankTransferConfirmed(String reservationId) {
        depositReceiptSectionController.markDepositBankTransferConfirmed(reservationId);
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
        pendingDepositFromNewReservation = false;
        pendingReservationDraft = null;
        singleWalkinRoomId = null;
        depositBankTransferConfirmed = false;
        depositPaymentProcessing = false;
    }

    private LocalDateTime[] resolveStayWindowFromModal(boolean walkinTab) {
        return bookingFormSectionController.resolveStayWindowFromModal(walkinTab);
    }

    private void updateModalTabDependentUi() {
        bookingFormSectionController.updateModalTabDependentUi();
    }

    private void handleRentalTypeSelectionChanged(Number oldIndex, Number newIndex) {
        bookingFormSectionController.handleRentalTypeSelectionChanged(oldIndex, newIndex);
    }

    private boolean isWalkinHourlySelected() {
        return bookingFormSectionController.isWalkinHourlySelected();
    }

    private void recalcWalkinCheckoutPreview() {
        bookingFormSectionController.recalcWalkinCheckoutPreview();
    }

    private void populateReservationFilterCombos() {
        bookingDataSectionController.populateReservationFilterCombos();
    }

    private Optional<String> selectedReservationRoomTypeId() {
        return bookingDataSectionController.selectedReservationRoomTypeId();
    }

    private String selectedRdStatusFilterOrNull() {
        return bookingDataSectionController.selectedRdStatusFilterOrNull();
    }

    private List<PendingDepositRowDto> computeFilteredRows() {
        return bookingDataSectionController.computeFilteredRows();
    }

    private boolean rowOverlapsDateRange(PendingDepositRowDto row, LocalDate from, LocalDate to) {
        return bookingDataSectionController.rowOverlapsDateRange(row, from, to);
    }

    private boolean reservationToolbarFiltersActive() {
        return bookingDataSectionController.reservationToolbarFiltersActive();
    }

    private void populateRoomTypeFilterCombo() {
        bookingFormSectionController.populateRoomTypeFilterCombo();
    }

    private Optional<String> selectedRoomTypeFilterId() {
        return bookingFormSectionController.selectedRoomTypeFilterId();
    }

    @FXML
    public void handleSearchAvailableRooms(ActionEvent event) {
        bookingFormSectionController.handleSearchAvailableRooms(event);
    }

    private LocalDateTime[] resolveDesiredAvailableRoomWindow() {
        return bookingFormSectionController.resolveDesiredAvailableRoomWindow();
    }

    private boolean roomConflictsWithReservation(String roomId, LocalDateTime desiredStart, LocalDateTime desiredEnd) {
        return bookingFormSectionController.roomConflictsWithReservation(roomId, desiredStart, desiredEnd);
    }

    private LocalDate walkinFormDateOrToday() {
        return bookingFormSectionController.walkinFormDateOrToday();
    }

    private boolean hasPendingPrebookForRoomOnDate(String roomId, LocalDate date) {
        return bookingFormSectionController.hasPendingPrebookForRoomOnDate(roomId, date);
    }

    private static boolean isBlockingReservationStatus(String status) {
        return BookingFormSectionController.isBlockingReservationStatus(status);
    }

    private HBox buildSelectableRoomCard(String roomId) {
        return bookingFormSectionController.buildSelectableRoomCard(roomId);
    }

    private String resolveRoomTypeNameForAvailableCard(String roomId) {
        return bookingFormSectionController.resolveRoomTypeNameForAvailableCard(roomId);
    }

    private void refreshAvailableRoomTilesHighlight() {
        bookingFormSectionController.refreshAvailableRoomTilesHighlight();
    }

    private void updateSelectedRoomCountLabel() {
        bookingFormSectionController.updateSelectedRoomCountLabel();
    }

    private void refreshSelectedRoomsPanel() {
        bookingFormSectionController.refreshSelectedRoomsPanel();
    }

    private void populateTodayCheckinFilterCombos() {
        checkinSectionController.populateTodayCheckinFilterCombos();
    }

    private void populateTodayCheckoutFilterCombos() {
        checkoutSectionController.populateTodayCheckoutFilterCombos();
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
        stayServiceSectionController.populateStayServiceFilterCombos();
        roomChangeSectionController.populateStayChangeFilterCombos();
        stayExtensionSectionController.populateStayExtensionFilterCombos();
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
        return bookingFormSectionController.buildSelectedRoomChip(roomId);
    }

    /** Cập nhật “Tóm tắt chi phí dự kiến” qua IBookingService.estimateStayForRooms (main.md B/J; implemented_plan §6). */
    private void refreshModalPriceSummary() {
        bookingFormSectionController.refreshModalPriceSummary();
    }

    @FXML
    public void handleSelectQuick10(ActionEvent event) {
        bookingFormSectionController.handleSelectQuick10(event);
    }

    private void enforceSingleSelectionForWalkin() {
        bookingFormSectionController.enforceSingleSelectionForWalkin();
    }

    @FXML
    public void handleClearSelectedRooms(ActionEvent event) {
        bookingFormSectionController.handleClearSelectedRooms(event);
    }

    private void reloadData() {
        bookingDataSectionController.reloadData();
    }

    private void prefetchBookingCaches() {
        bookingDataSectionController.prefetchBookingCaches();
    }

    private void refreshFilteredRowsAndVisuals() {
        bookingDataSectionController.refreshFilteredRowsAndVisuals();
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
            rebuildReservationList(rows);
            rebuildTodayCheckinRooms(loadedRowsCache);
            rebuildTodayCheckoutRooms(loadedRowsCache);
            rebuildWalkinBoxes(rows);
            stayServiceSectionController.rebuildStayServiceRooms(loadedRowsCache);
            roomChangeSectionController.rebuildStayChangeRows(loadedRowsCache);
            stayExtensionSectionController.rebuildStayExtensionRows(loadedRowsCache);
        } finally {
            rebuildingVisuals = false;
            if (rebuildQueued) {
                rebuildQueued = false;
                scheduleRebuildBookingLikeVisuals();
            }
        }
    }

    private void rebuildReservationList(List<PendingDepositRowDto> visibleRows) {
        bookingListSectionController.rebuildReservationList(visibleRows);
    }

    private Node createReservationListCard(String reservationId, List<PendingDepositRowDto> details) {
        return bookingListSectionController.createReservationListCard(reservationId, details);
    }

    private String summarizeReservationStatusForCard(List<PendingDepositRowDto> details) {
        return bookingListSectionController.summarizeReservationStatusForCard(details);
    }

    private void rebuildTodayCheckinRooms(List<PendingDepositRowDto> visibleRows) {
        checkinSectionController.rebuildTodayCheckinRooms(visibleRows);
    }

    private void rebuildTodayCheckoutRooms(List<PendingDepositRowDto> visibleRows) {
        checkoutSectionController.rebuildTodayCheckoutRooms(visibleRows);
    }

    private Node createTodayOperationCard(PendingDepositRowDto row, boolean checkinMode) {
        return todayOperationCardController.createTodayOperationCard(row, checkinMode);
    }

    private Node createStayServiceCard(PendingDepositRowDto row) {
        return stayServiceSectionController.createStayServiceCard(row);
    }

    private Node createStayActionRow(PendingDepositRowDto row, String actionText, Consumer<PendingDepositRowDto> action) {
        return stayServiceSectionController.createStayActionRow(row, actionText, action);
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
        stayServiceSectionController.openStayGuestDialog(row);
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
        walkinSectionController.rebuildWalkinBoxes(visibleRows);
    }

    private void dismissWalkinPopup() {
        walkinSectionController.dismissWalkinPopup();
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

    private void clearWalkinSelection() {
        walkinSectionController.clearWalkinSelection();
    }

    private boolean safePaymentReady(String reservationId) {
        try {
            return bookingService.isReservationReadyForPayment(reservationId);
        } catch (ServiceException ex) {
            return false;
        }
    }

    private void showBookingDetail(PendingDepositRowDto row) {
        bookingListSectionController.showBookingDetail(row);
    }

    private void showReservationDetailOverlay(String reservationId) {
        bookingListSectionController.showReservationDetailOverlay(reservationId);
    }

    @FXML
    public void closeBookingDetailOverlay(ActionEvent event) {
        bookingListSectionController.closeDetailOverlay(event);
    }

    @FXML
    public void handleAddServiceFromBookingDetail(ActionEvent event) {
        bookingListSectionController.addServiceFromDetail(event);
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

    @FXML
    public void handleDateJump(ActionEvent event) {
        refreshFilteredRowsAndVisuals();
    }

    @FXML
    public void handleCheckCustomer(ActionEvent event) {
        bookingGuestSectionController.handleCheckCustomer(event);
    }

    private String validateSelectedRoomGuestCapacity() {
        return bookingFormSectionController.validateSelectedRoomGuestCapacity();
    }

    private int maxOccupancyForRoom(String roomId) {
        return bookingFormSectionController.maxOccupancyForRoom(roomId);
    }

    private void persistReservationGuestDetails(String reservationId, String bookingType) throws ServiceException {
        bookingService.attachGuestsToReservation(reservationId, bookingType, bookingGuestSectionController.snapshotReservationGuestAssignments());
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

    private static String nz(String v) {
        return v != null ? v : "";
    }

    @FXML
    public void goToCustomerModule(ActionEvent event) {
        bookingGuestSectionController.goToCustomerModule(event);
    }

    /** Gọi từ shell sau khi quay lại từ màn khách hàng (đảm bảo form đặt vẫn hiện). */
    public void afterReturnFromGuestPicker() {
        bookingWorkspaceSectionController.afterReturnFromGuestPicker();
    }

    @FXML
    public void selectDepositTransfer(ActionEvent event) {
        depositReceiptSectionController.selectDepositTransfer(event);
    }

    @FXML
    public void selectDepositCash(ActionEvent event) {
        depositReceiptSectionController.selectDepositCash(event);
    }

    @FXML
    public void selectDepositModeQR(ActionEvent event) {
        depositReceiptSectionController.selectDepositModeQR(event);
    }

    @FXML
    public void selectDepositModeManual(ActionEvent event) {
        depositReceiptSectionController.selectDepositModeManual(event);
    }

    @FXML
    public void perfectDepositCash(ActionEvent event) {
        depositReceiptSectionController.perfectCashReceived(event);
    }

    @FXML
    public void quickDepositCash(ActionEvent event) {
        depositReceiptSectionController.applyCashSuggestion(event);
    }

    @FXML
    public void applyDepositCashSuggestion(ActionEvent event) {
        depositReceiptSectionController.applyCashButtonTextSuggestion(event);
    }

    @FXML
    public void cancelPayment(ActionEvent event) {
        depositReceiptSectionController.cancelPayment(event);
    }

    @FXML
    public void processPayment(ActionEvent event) {
        depositReceiptSectionController.processPayment(event);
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

    private void persistPendingReservationDraftBeforeDeposit() {
        bookingCreationSectionController.persistPendingReservationDraftBeforeDeposit();
    }

    private void showCheckoutInvoice(String reservationId) {
        checkoutSectionController.showCheckoutInvoice(reservationId);
    }

    @FXML
    public void selectCheckoutTransfer(ActionEvent event) {
        checkoutSectionController.selectCheckoutTransfer(event);
    }

    @FXML
    public void selectCheckoutCash(ActionEvent event) {
        checkoutSectionController.selectCheckoutCash(event);
    }

    @FXML
    public void selectCheckoutModeQR(ActionEvent event) {
        checkoutSectionController.selectCheckoutModeQR(event);
    }

    @FXML
    public void selectCheckoutModeManual(ActionEvent event) {
        checkoutSectionController.selectCheckoutModeManual(event);
    }

    @FXML
    public void perfectCheckoutCash(ActionEvent event) {
        checkoutSectionController.perfectCheckoutCash(event);
    }

    @FXML
    public void applyCheckoutCashSuggestion(ActionEvent event) {
        checkoutSectionController.applyCheckoutCashSuggestion(event);
    }

    @FXML
    public void exportCheckoutPdf(ActionEvent event) {
        ModalUtils.showInfo("PDF", "Xuất PDF — stub.");
    }

    @FXML
    public void printCheckoutPos(ActionEvent event) {
        checkoutSectionController.printCheckoutPos(event);
    }

    @FXML
    public void cancelCheckoutInvoice(ActionEvent event) {
        checkoutSectionController.cancelCheckoutInvoice(event);
    }

    public void markCheckoutBankTransferConfirmed(String reservationId) {
        checkoutSectionController.markCheckoutBankTransferConfirmed(reservationId);
    }

    @FXML
    public void finalizeCheckout(ActionEvent event) {
        checkoutSectionController.finalizeCheckout(event);
    }

    private void openServiceOrderModal(PendingDepositRowDto row) {
        stayServiceSectionController.open(row);
    }

    @FXML
    public void closeServiceOrderModal(ActionEvent event) {
        stayServiceSectionController.close(event);
    }

    @FXML
    public void confirmServiceOrder(ActionEvent event) {
        stayServiceSectionController.confirm(event);
    }
}

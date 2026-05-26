package com.levitim.controller.booking;

import javafx.geometry.Pos;
import javafx.event.ActionEvent;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.util.Locale;

final class BookingWorkspaceSectionController {

    private final BookingController owner;

    private ScrollPane pageBookingCreate;
    private ScrollPane pageReservationList;
    private ScrollPane pageTodayCheckin;
    private ScrollPane pageTodayCheckout;
    private ScrollPane pageWalkinRooms;
    private ScrollPane pageStayService;
    private ScrollPane pageStayChangeRoom;
    private ScrollPane pageStayExtension;
    private StackPane inlineBookingHost;
    private StackPane overlayNewBooking;
    private ScrollPane scrollNewBookingModal;
    private StackPane overlayReceiptModal;
    private StackPane overlayCheckoutInvoice;
    private StackPane overlayServiceOrder;
    private StackPane overlayBookingDetail;
    private StackPane overlayCheckinForm;
    private StackPane overlayStayExtension;
    private StackPane overlayRoomChange;

    BookingWorkspaceSectionController(BookingController owner) {
        this.owner = owner;
    }

    void attach(ScrollPane pageBookingCreate,
                ScrollPane pageReservationList,
                ScrollPane pageTodayCheckin,
                ScrollPane pageTodayCheckout,
                ScrollPane pageWalkinRooms,
                ScrollPane pageStayService,
                ScrollPane pageStayChangeRoom,
                ScrollPane pageStayExtension,
                StackPane inlineBookingHost,
                StackPane overlayNewBooking,
                ScrollPane scrollNewBookingModal,
                StackPane overlayReceiptModal,
                StackPane overlayCheckoutInvoice,
                StackPane overlayServiceOrder,
                StackPane overlayBookingDetail,
                StackPane overlayCheckinForm,
                StackPane overlayStayExtension,
                StackPane overlayRoomChange) {
        this.pageBookingCreate = pageBookingCreate;
        this.pageReservationList = pageReservationList;
        this.pageTodayCheckin = pageTodayCheckin;
        this.pageTodayCheckout = pageTodayCheckout;
        this.pageWalkinRooms = pageWalkinRooms;
        this.pageStayService = pageStayService;
        this.pageStayChangeRoom = pageStayChangeRoom;
        this.pageStayExtension = pageStayExtension;
        this.inlineBookingHost = inlineBookingHost;
        this.overlayNewBooking = overlayNewBooking;
        this.scrollNewBookingModal = scrollNewBookingModal;
        this.overlayReceiptModal = overlayReceiptModal;
        this.overlayCheckoutInvoice = overlayCheckoutInvoice;
        this.overlayServiceOrder = overlayServiceOrder;
        this.overlayBookingDetail = overlayBookingDetail;
        this.overlayCheckinForm = overlayCheckinForm;
        this.overlayStayExtension = overlayStayExtension;
        this.overlayRoomChange = overlayRoomChange;
    }

    void showBookingSection(String section) {
        String target = section == null || section.isBlank() ? "create" : section.trim().toLowerCase(Locale.ROOT);
        if (!target.equals(owner.currentBookingSectionFromSection())) {
            closeTransientPanelsForSectionSwitch();
        }
        owner.setCurrentBookingSectionFromSection(target);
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
            owner.prepareNewBookingFormFromSection(false);
            if (overlayNewBooking != null) {
                overlayNewBooking.setVisible(false);
                overlayNewBooking.setManaged(false);
                overlayNewBooking.setMouseTransparent(true);
                overlayNewBooking.toBack();
            }
        } else {
            detachBookingFormFromInline();
            if (overlayNewBooking != null) {
                overlayNewBooking.setVisible(false);
                overlayNewBooking.setManaged(false);
                overlayNewBooking.setMouseTransparent(true);
            }
        }
        owner.refreshFilteredRowsAndVisualsFromSection();
    }

    void closeTransientPanelsForSectionSwitch() {
        if (overlayReceiptModal != null && overlayReceiptModal.isVisible()) {
            owner.cancelPayment(null);
        }
        if (overlayCheckoutInvoice != null && overlayCheckoutInvoice.isVisible()) {
            owner.cancelCheckoutInvoice(null);
        }
        if (overlayServiceOrder != null && overlayServiceOrder.isVisible()) {
            owner.closeServiceOrderModal(null);
        }
        if (overlayBookingDetail != null && overlayBookingDetail.isVisible()) {
            owner.closeBookingDetailOverlay(null);
        }
        if (overlayCheckinForm != null && overlayCheckinForm.isVisible()) {
            owner.closeCheckinModal();
        }
        if (overlayStayExtension != null && overlayStayExtension.isVisible()) {
            owner.closeStayExtensionModal();
        }
        if (overlayRoomChange != null && overlayRoomChange.isVisible()) {
            owner.clearRoomChangePaymentStateFromSection();
            overlayRoomChange.setVisible(false);
            overlayRoomChange.setManaged(false);
        }
        if (overlayNewBooking != null && overlayNewBooking.isVisible() && !"create".equals(owner.currentBookingSectionFromSection())) {
            overlayNewBooking.setVisible(false);
            overlayNewBooking.setManaged(false);
        }
    }

    private void setPageVisible(Node page, boolean visible) {
        if (page != null) {
            page.setVisible(visible);
            page.setManaged(visible);
        }
    }

    void attachBookingFormInline() {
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
        scrollNewBookingModal.setVbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scrollNewBookingModal.setPannable(false);
        inlineBookingHost.getChildren().setAll(scrollNewBookingModal);
    }

    void detachBookingFormFromInline() {
        if (inlineBookingHost != null && scrollNewBookingModal != null) {
            inlineBookingHost.getChildren().remove(scrollNewBookingModal);
        }
    }

    void attachBookingFormModal() {
        if (overlayNewBooking == null || scrollNewBookingModal == null) {
            return;
        }
        overlayNewBooking.setMouseTransparent(false);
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
        scrollNewBookingModal.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scrollNewBookingModal.setPannable(true);
        wrapper.getChildren().setAll(scrollNewBookingModal);
    }

    void showNewBookingModal(ActionEvent event) {
        if (overlayNewBooking == null) {
            return;
        }
        if (event != null) {
            owner.setSingleWalkinRoomIdFromSection(null);
        }
        attachBookingFormModal();
        owner.prepareNewBookingFormFromSection(false);
        overlayNewBooking.setMouseTransparent(false);
        overlayNewBooking.setManaged(true);
        overlayNewBooking.setVisible(true);
        overlayNewBooking.toFront();
    }

    void closeNewBookingModal() {
        if ("create".equals(owner.currentBookingSectionFromSection())) {
            owner.prepareNewBookingFormFromSection(false);
            if (overlayNewBooking != null) {
                overlayNewBooking.setVisible(false);
                overlayNewBooking.setManaged(false);
                overlayNewBooking.setMouseTransparent(true);
                overlayNewBooking.toBack();
            }
            return;
        }
        if (overlayNewBooking != null) {
            overlayNewBooking.setVisible(false);
            overlayNewBooking.setManaged(false);
            overlayNewBooking.setMouseTransparent(true);
        }
    }

    void afterReturnFromGuestPicker() {
        if (owner.consumeSuppressBookingOverlayOnGuestReturnFromSection()) {
            owner.reloadDataFromSection();
            return;
        }
        if (owner.hasPendingCheckinFromSection()) {
            owner.restoreCheckinOverlayFromSection();
            return;
        }
        if ("create".equals(owner.currentBookingSectionFromSection())) {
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
}

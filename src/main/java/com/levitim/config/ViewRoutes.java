package com.levitim.config;

import java.util.List;

/**
 * Central FXML classpath locations. Align new screens here instead of scattering path literals.
 */
public final class ViewRoutes {

    private ViewRoutes() {
    }

    public static final String LOGIN = "/fxml/auth/LoginView.fxml";
    public static final String LOGIN_LOADING = "/fxml/auth/LoginLoadingView.fxml";
    public static final String MAIN_SHELL = "/fxml/shell/MainShellView.fxml";
    public static final String DASHBOARD_HOME = "/fxml/dashboard/DashboardHomeView.fxml";
    public static final String RECEPTION_DASHBOARD = "/fxml/reception/ReceptionistDashboardView.fxml";
    public static final String RECEPTION_SCHEDULE = "/fxml/reception/ReceptionistScheduleView.fxml";
    public static final String RECEPTION_ROOM = "/fxml/reception/ReceptionistRoomView.fxml";
    public static final String BOOKING_HUB = "/fxml/booking/BookingView.fxml";
    public static final String ROOM_LIST = "/fxml/room/RoomListView.fxml";
    public static final String CUSTOMER_LIST = "/fxml/customer/CustomerListView.fxml";
    public static final String INVOICE_LIST = "/fxml/invoice/InvoiceListView.fxml";
    public static final String DOCUMENT_HUB = "/fxml/document/DocumentOverviewView.fxml";
    public static final String CHATBOT = "/fxml/chatbot/ChatbotView.fxml";
    public static final String STAFF_LIST = "/fxml/admin/StaffListView.fxml";
    public static final String ACCOUNT_LIST = "/fxml/admin/AccountListView.fxml";
    public static final String SERVICE_CATALOG = "/fxml/admin/ServiceCatalogView.fxml";
    public static final String PROMO_CATALOG = "/fxml/admin/PromoCatalogView.fxml";
    public static final String SURCHARGE_HUB = "/fxml/admin/SurchargeHubView.fxml";
    public static final String SHIFT_CATALOG = "/fxml/admin/ShiftCatalogView.fxml";
    public static final String STATISTICS_DASHBOARD = "/fxml/admin/StatisticsDashboardView.fxml";

    /**
     * Views to warm-cache after successful login (before main shell is shown).
     */
    public static List<String> preloadAfterLogin() {
        return List.of(
                MAIN_SHELL,
                DASHBOARD_HOME,
                RECEPTION_DASHBOARD,
                RECEPTION_SCHEDULE,
                RECEPTION_ROOM,
                BOOKING_HUB,
                ROOM_LIST,
                CUSTOMER_LIST,
                INVOICE_LIST,
                DOCUMENT_HUB,
                STAFF_LIST,
                ACCOUNT_LIST,
                SERVICE_CATALOG,
                PROMO_CATALOG,
                SURCHARGE_HUB,
                SHIFT_CATALOG,
                STATISTICS_DASHBOARD
        );
    }
}

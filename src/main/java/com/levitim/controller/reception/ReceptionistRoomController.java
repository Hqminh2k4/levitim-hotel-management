package com.levitim.controller.reception;

import com.levitim.dto.reception.ReceptionRoomCard;
import com.levitim.services.ServiceException;
import com.levitim.services.impl.ReceptionistService;
import com.levitim.services.impl.RoomService;
import com.levitim.services.interfaces.IRoomService;
import com.levitim.utils.ModalUtils;
import javafx.collections.FXCollections;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.PopupControl;
import javafx.scene.control.TextField;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.PopupWindow;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;

public class ReceptionistRoomController {

    private static final String ALL = "Tất cả";
    private static final String[] EDITABLE_STATUS_CODES = {"Vacant", "Dirty", "Cleaning", "Maintenance"};
    private final ReceptionistService service = new ReceptionistService();
    private final IRoomService roomService = new RoomService();
    private final NumberFormat vnd = NumberFormat.getNumberInstance(Locale.forLanguageTag("vi-VN"));
    private final List<ReceptionRoomCard> allRooms = new ArrayList<>();

    @FXML private TextField txtKeyword;
    @FXML private DatePicker dpFrom;
    @FXML private DatePicker dpTo;
    @FXML private ComboBox<String> cbStatus;
    @FXML private ComboBox<String> cbType;
    @FXML private HBox boxLegend;
    @FXML private FlowPane flowRooms;

    @FXML
    public void initialize() {
        vnd.setMaximumFractionDigits(0);
        dpFrom.setValue(LocalDate.now());
        dpTo.setValue(LocalDate.now());
        cbStatus.getItems().setAll(ALL, "Trống", "Giữ chỗ", "Đang ở", "Bẩn/chờ dọn", "Đang dọn", "Bảo trì");
        cbStatus.setValue(ALL);
        configureAutoFilter();
        renderLegend();
        reload();
    }

    @FXML
    public void handleReload(ActionEvent event) {
        txtKeyword.clear();
        cbStatus.setValue(ALL);
        cbType.setValue(ALL);
        reload();
    }

    private void reload() {
        try {
            allRooms.clear();
            allRooms.addAll(service.listRoomCards());
            Set<String> types = new LinkedHashSet<>();
            types.add(ALL);
            for (ReceptionRoomCard room : allRooms) {
                types.add(room.roomTypeName());
            }
            cbType.getItems().setAll(types);
            cbType.setValue(ALL);
            renderRooms();
        } catch (RuntimeException ex) {
            ModalUtils.showError("Phòng", ex.getMessage());
        }
    }

    private void configureAutoFilter() {
        txtKeyword.textProperty().addListener((obs, old, value) -> renderRooms());
        dpFrom.valueProperty().addListener((obs, old, value) -> renderRooms());
        dpTo.valueProperty().addListener((obs, old, value) -> renderRooms());
        cbStatus.valueProperty().addListener((obs, old, value) -> renderRooms());
        cbType.valueProperty().addListener((obs, old, value) -> renderRooms());
    }

    private void renderRooms() {
        flowRooms.getChildren().clear();
        String keyword = txtKeyword.getText() == null ? "" : txtKeyword.getText().trim().toLowerCase(Locale.ROOT);
        String status = cbStatus.getValue();
        String type = cbType.getValue();
        for (ReceptionRoomCard room : allRooms) {
            if (!keyword.isBlank()
                    && !contains(room.roomId(), keyword)
                    && !contains(room.roomName(), keyword)) {
                continue;
            }
            if (status != null && !ALL.equals(status) && !status.equals(labelStatus(room.statusRoom()))) {
                continue;
            }
            if (type != null && !ALL.equals(type) && !type.equals(room.roomTypeName())) {
                continue;
            }
            flowRooms.getChildren().add(roomCard(room));
        }
    }

    private VBox roomCard(ReceptionRoomCard room) {
        VBox card = new VBox(8);
        card.getStyleClass().addAll("room-type-card", "room-card");
        card.setPrefWidth(245);
        String color = colorHex(labelStatus(room.statusRoom()));
        card.setStyle("-fx-border-color: " + color + "; -fx-border-width: 2;");

        Label roomName = new Label((room.roomName() == null ? room.roomId() : room.roomName()) + " (" + room.roomId() + ")");
        roomName.getStyleClass().add("room-type-name");
        Label type = new Label(room.roomTypeName());
        type.getStyleClass().add("sub-text");
        Label status = new Label(labelStatus(room.statusRoom()));
        status.getStyleClass().add("room-type-stats-pill");
        status.setStyle("-fx-background-color: " + color + "22; -fx-text-fill: " + color + ";");
        Label price = new Label("Giờ: " + formatVnd(room.hourlyPrice()) + "  |  Đêm: " + formatVnd(room.nightlyPrice()));
        price.getStyleClass().add("sub-text");
        Label active = new Label(room.active() ? "Đang kinh doanh" : "Ngưng kinh doanh");
        active.getStyleClass().add("sub-text");
        active.setStyle(room.active() ? "-fx-text-fill: #16a34a;" : "-fx-text-fill: #ef4444;");

        card.getChildren().addAll(roomName, type, status, price, active);
        if (canUpdateStatus(room.statusRoom())) {
            card.setOnMouseClicked(event -> showStatusPopup(room, card));
            card.setStyle(card.getStyle() + " -fx-cursor: hand;");
        }
        return card;
    }

    private void showStatusPopup(ReceptionRoomCard room, VBox ownerCard) {
        PopupControl popup = new PopupControl();
        popup.setAutoHide(true);
        popup.setAutoFix(true);
        popup.setHideOnEscape(true);
        popup.setAnchorLocation(PopupWindow.AnchorLocation.CONTENT_TOP_LEFT);

        String displayName = room.roomName() == null ? room.roomId() : room.roomName();
        Label title = new Label("Cập nhật trạng thái");
        title.getStyleClass().add("room-status-popup-title");
        Label close = new Label("×");
        close.getStyleClass().add("room-status-popup-close");
        close.setOnMouseClicked(event -> popup.hide());
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox header = new HBox(10, title, spacer, close);
        header.setAlignment(Pos.CENTER_LEFT);

        Label roomLabel = new Label(displayName + " (" + room.roomId() + ")");
        roomLabel.getStyleClass().add("room-status-popup-room");
        Label currentStatus = new Label("Hiện tại: " + labelStatus(room.statusRoom()));
        currentStatus.getStyleClass().add("room-status-current");

        ComboBox<String> cbNewStatus = new ComboBox<>(FXCollections.observableArrayList(editableStatusLabels()));
        cbNewStatus.getSelectionModel().select(labelStatus(room.statusRoom()));
        cbNewStatus.setMaxWidth(Double.MAX_VALUE);
        cbNewStatus.getStyleClass().add("room-status-combo");
        GridPane.setHgrow(cbNewStatus, Priority.ALWAYS);

        Label newStatusLabel = new Label("Trạng thái mới");
        newStatusLabel.getStyleClass().add("room-status-form-label");
        GridPane grid = new GridPane();
        grid.getStyleClass().add("room-status-form-grid");
        grid.setHgap(14);
        grid.setVgap(8);
        grid.add(newStatusLabel, 0, 0);
        grid.add(cbNewStatus, 1, 0);

        Button cancelButton = new Button("Hủy");
        cancelButton.getStyleClass().add("room-status-popup-cancel");
        cancelButton.setOnAction(event -> popup.hide());
        Button saveButton = new Button("Lưu thay đổi");
        saveButton.getStyleClass().add("room-status-popup-save");
        saveButton.setDefaultButton(true);
        saveButton.setOnAction(event -> {
            if (updateRoomStatus(room, codeFromLabel(cbNewStatus.getValue()))) {
                popup.hide();
            }
        });
        HBox actions = new HBox(10, cancelButton, saveButton);
        actions.setAlignment(Pos.CENTER_RIGHT);

        VBox content = new VBox(14, header, roomLabel, currentStatus, grid, actions);
        content.getStyleClass().add("room-status-popup");
        content.setPadding(new Insets(18));
        content.setPrefWidth(390);
        var url = getClass().getResource("/css/app.css");
        if (url != null) {
            content.getStylesheets().add(url.toExternalForm());
        }
        popup.getScene().setRoot(content);
        AtomicReference<Boolean> shown = new AtomicReference<>(false);
        popup.setOnShown(event -> {
            if (shown.getAndSet(true)) return;
            double x = ownerCard.localToScreen(ownerCard.getBoundsInLocal()).getMinX() + 12;
            double y = ownerCard.localToScreen(ownerCard.getBoundsInLocal()).getMaxY() - 8;
            popup.setAnchorX(x);
            popup.setAnchorY(y);
            cbNewStatus.requestFocus();
        });
        popup.show(ownerCard, ownerCard.localToScreen(ownerCard.getBoundsInLocal()).getMinX() + 12,
                ownerCard.localToScreen(ownerCard.getBoundsInLocal()).getMaxY() - 8);
    }

    private boolean updateRoomStatus(ReceptionRoomCard room, String newStatus) {
        if (newStatus == null || newStatus.equalsIgnoreCase(room.statusRoom())) {
            return true;
        }
        try {
            roomService.updateRoomStatus(room.roomId(), newStatus);
            reload();
            ModalUtils.showInfo("Phòng", "Đã cập nhật trạng thái phòng.");
            return true;
        } catch (ServiceException ex) {
            ModalUtils.showError("Phòng", ex.getMessage());
            return false;
        }
    }

    private void renderLegend() {
        boxLegend.getChildren().clear();
        for (String status : List.of("Trống", "Giữ chỗ", "Đang ở", "Bẩn/chờ dọn", "Đang dọn", "Bảo trì")) {
            boxLegend.getChildren().add(legendItem(status, colorHex(status)));
        }
    }

    private HBox legendItem(String text, String color) {
        HBox item = new HBox(6);
        item.setAlignment(Pos.CENTER_LEFT);
        Region dot = new Region();
        dot.setPrefSize(12, 12);
        dot.setStyle("-fx-background-color: " + color + "; -fx-background-radius: 999;");
        Label label = new Label(text);
        label.getStyleClass().add("sub-text");
        item.getChildren().addAll(dot, label);
        return item;
    }

    private static boolean contains(String value, String keyword) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(keyword);
    }

    private static boolean canUpdateStatus(String status) {
        return !"Reserved".equalsIgnoreCase(status) && !"Occupied".equalsIgnoreCase(status);
    }

    private static List<String> editableStatusLabels() {
        List<String> labels = new ArrayList<>();
        for (String code : EDITABLE_STATUS_CODES) {
            labels.add(labelStatus(code));
        }
        return labels;
    }

    private String formatVnd(BigDecimal value) {
        return vnd.format(value == null ? BigDecimal.ZERO : value) + "đ";
    }

    private static String labelStatus(String code) {
        if (code == null) {
            return "--";
        }
        return switch (code) {
            case "Vacant" -> "Trống";
            case "Reserved" -> "Giữ chỗ";
            case "Occupied" -> "Đang ở";
            case "Dirty" -> "Bẩn/chờ dọn";
            case "Cleaning" -> "Đang dọn";
            case "Maintenance" -> "Bảo trì";
            default -> code;
        };
    }

    private static String codeFromLabel(String label) {
        if (label == null) {
            return null;
        }
        return switch (label) {
            case "Trống" -> "Vacant";
            case "Bẩn/chờ dọn" -> "Dirty";
            case "Đang dọn" -> "Cleaning";
            case "Bảo trì" -> "Maintenance";
            default -> label;
        };
    }

    private static String colorHex(String label) {
        return switch (label) {
            case "Trống" -> "#22c55e";
            case "Giữ chỗ" -> "#3b82f6";
            case "Đang ở" -> "#f97316";
            case "Bẩn/chờ dọn" -> "#ef4444";
            case "Đang dọn" -> "#eab308";
            case "Bảo trì" -> "#8b5cf6";
            default -> "#64748b";
        };
    }
}

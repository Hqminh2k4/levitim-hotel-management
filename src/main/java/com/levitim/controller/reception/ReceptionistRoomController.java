package com.levitim.controller.reception;

import com.levitim.dto.reception.ReceptionRoomCard;
import com.levitim.services.ServiceException;
import com.levitim.services.impl.ReceptionistService;
import com.levitim.services.impl.RoomService;
import com.levitim.services.interfaces.IRoomService;
import com.levitim.utils.ModalUtils;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class ReceptionistRoomController {

    private static final String ALL = "Tất cả";
    private final ReceptionistService service = new ReceptionistService();
    private final IRoomService roomService = new RoomService();
    private final NumberFormat vnd = NumberFormat.getNumberInstance(Locale.forLanguageTag("vi-VN"));
    private final List<ReceptionRoomCard> allRooms = new ArrayList<>();
    private final Set<String> selectedRoomIds = new HashSet<>();

    @FXML private TextField txtKeyword;
    @FXML private DatePicker dpFrom;
    @FXML private DatePicker dpTo;
    @FXML private ComboBox<String> cbStatus;
    @FXML private ComboBox<String> cbType;
    @FXML private HBox boxLegend;
    @FXML private FlowPane flowRooms;
    @FXML private Label lblSelectedRooms;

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
        selectedRoomIds.clear();
        reload();
    }

    @FXML
    public void handleStartCleaningSelected(ActionEvent event) {
        runHousekeepingForSelection(true);
    }

    @FXML
    public void handleMarkReadySelected(ActionEvent event) {
        runHousekeepingForSelection(false);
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
        refreshSelectedRoomsLabel();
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
        if (selectedRoomIds.contains(room.roomId())) {
            card.getStyleClass().add("room-card-selected");
        }
        card.setOnMouseClicked(event -> toggleRoomSelection(room.roomId()));
        card.setStyle(card.getStyle() + " -fx-cursor: hand;");
        return card;
    }

    private void toggleRoomSelection(String roomId) {
        if (roomId == null || roomId.isBlank()) {
            return;
        }
        if (!selectedRoomIds.remove(roomId)) {
            selectedRoomIds.add(roomId);
        }
        renderRooms();
    }

    private void runHousekeepingForSelection(boolean startCleaning) {
        List<ReceptionRoomCard> selected = allRooms.stream()
                .filter(room -> selectedRoomIds.contains(room.roomId()))
                .toList();
        if (selected.isEmpty()) {
            ModalUtils.showError("Dọn phòng", "Chọn ít nhất một phòng.");
            return;
        }
        int success = 0;
        List<String> errors = new ArrayList<>();
        for (ReceptionRoomCard room : selected) {
            try {
                if (startCleaning) {
                    roomService.startRoomCleaning(room.roomId());
                } else {
                    roomService.markRoomReady(room.roomId());
                }
                success++;
                selectedRoomIds.remove(room.roomId());
            } catch (ServiceException ex) {
                errors.add(displayRoom(room) + ": " + ex.getMessage());
            }
        }
        reload();
        if (errors.isEmpty()) {
            ModalUtils.showInfo("Dọn phòng", "Đã cập nhật " + success + " phòng.");
            return;
        }
        String detail = String.join("\n", errors.subList(0, Math.min(errors.size(), 5)));
        if (errors.size() > 5) {
            detail += "\n...";
        }
        ModalUtils.showWarning(
                null,
                "Dọn phòng",
                "Đã cập nhật " + success + " phòng, " + errors.size() + " phòng không hợp lệ.",
                detail,
                null
        );
    }

    private void refreshSelectedRoomsLabel() {
        if (lblSelectedRooms != null) {
            lblSelectedRooms.setText("Đã chọn: " + selectedRoomIds.size());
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

    private String formatVnd(BigDecimal value) {
        return vnd.format(value == null ? BigDecimal.ZERO : value) + "đ";
    }

    private static String displayRoom(ReceptionRoomCard room) {
        if (room == null) {
            return "Phòng";
        }
        return room.roomName() != null && !room.roomName().isBlank() ? room.roomName() : room.roomId();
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

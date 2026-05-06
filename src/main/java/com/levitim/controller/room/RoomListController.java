package com.levitim.controller.room;

import com.levitim.dao.interfaces.IRoomTypeDAO;
import com.levitim.entities.Room;
import com.levitim.services.ServiceException;
import com.levitim.services.impl.RoomService;
import com.levitim.services.interfaces.IRoomService;
import com.levitim.utils.ModalUtils;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.Tab;
import javafx.scene.control.TextField;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class RoomListController {

    private static final String ALL = "Tất cả";
    private static final String[] STATUS_CODES = {
            "Vacant", "Reserved", "Occupied", "Dirty", "Cleaning", "Maintenance"
    };
    private static final String[] ROOM_TYPE_COLORS = {
            "#4f7cf7", "#22c55e", "#f59e0b", "#8b5cf6", "#06b6d4", "#ef4444"
    };

    private final IRoomService roomService = new RoomService();

    @FXML
    private Tab tabRooms;
    @FXML
    private Tab tabRoomTypes;
    @FXML
    private TextField txtSearchRoom;
    @FXML
    private ComboBox<String> cbFilterStatus;
    @FXML
    private ComboBox<String> cbFilterType;
    @FXML
    private FlowPane fpRoomCards;
    @FXML
    private HBox boxStatusLegend;
    @FXML
    private FlowPane fpRoomTypeCards;
    @FXML
    private VBox overlayRoomForm;
    @FXML
    private Label lblRoomFormTitle;
    @FXML
    private Label lblRoomFormRoomId;
    @FXML
    private TextField txtRoomFormName;
    @FXML
    private ComboBox<String> cbRoomFormType;
    @FXML
    private ComboBox<String> cbRoomFormStatus;
    @FXML
    private CheckBox chkRoomFormActive;
    @FXML
    private VBox overlayRoomTypeForm;
    @FXML
    private Label lblRoomTypeFormId;
    @FXML
    private TextField txtRoomTypeFormName;
    @FXML
    private TextField txtRoomTypeFormMaxOccupancy;
    @FXML
    private CheckBox chkRoomTypeFormActive;

    private final Map<String, String> typeIdToLabel = new LinkedHashMap<>();
    private final List<IRoomTypeDAO.RoomTypeRow> allTypes = new ArrayList<>();
    private final List<Room> fullRooms = new ArrayList<>();
    private Room selectedRoom;
    private IRoomTypeDAO.RoomTypeRow selectedType;

    @FXML
    public void initialize() {
        if (overlayRoomForm != null) {
            overlayRoomForm.managedProperty().bind(overlayRoomForm.visibleProperty());
            overlayRoomForm.setVisible(false);
        }
        if (overlayRoomTypeForm != null) {
            overlayRoomTypeForm.managedProperty().bind(overlayRoomTypeForm.visibleProperty());
            overlayRoomTypeForm.setVisible(false);
        }
        initFilters();
        reloadAll();
    }

    private void initFilters() {
        if (cbFilterStatus != null) {
            cbFilterStatus.getItems().setAll(ALL);
            for (String c : STATUS_CODES) {
                cbFilterStatus.getItems().add(labelStatus(c));
            }
            cbFilterStatus.getSelectionModel().selectFirst();
        }
        if (cbFilterType != null) {
            cbFilterType.getItems().setAll(ALL);
            cbFilterType.getSelectionModel().selectFirst();
        }
        if (cbRoomFormStatus != null) {
            cbRoomFormStatus.getItems().clear();
            for (String c : STATUS_CODES) {
                cbRoomFormStatus.getItems().add(labelStatus(c));
            }
        }
    }

    @FXML
    public void handleReload(ActionEvent event) {
        if (txtSearchRoom != null) {
            txtSearchRoom.clear();
        }
        if (cbFilterStatus != null) {
            cbFilterStatus.getSelectionModel().selectFirst();
        }
        if (cbFilterType != null) {
            cbFilterType.getSelectionModel().selectFirst();
        }
        reloadAll();
    }

    @FXML
    public void handleApplyRoomFilter(ActionEvent event) {
        renderRoomCards();
    }

    private void reloadAll() {
        try {
            allTypes.clear();
            allTypes.addAll(roomService.listAllRoomTypes());
            typeIdToLabel.clear();
            for (IRoomTypeDAO.RoomTypeRow t : allTypes) {
                typeIdToLabel.put(t.roomTypeId(), t.typeName());
            }
            if (cbFilterType != null) {
                String cur = cbFilterType.getValue();
                cbFilterType.getItems().setAll(ALL);
                for (IRoomTypeDAO.RoomTypeRow t : allTypes) {
                    cbFilterType.getItems().add(t.roomTypeId() + " — " + t.typeName());
                }
                if (cur != null && cbFilterType.getItems().contains(cur)) {
                    cbFilterType.getSelectionModel().select(cur);
                } else {
                    cbFilterType.getSelectionModel().selectFirst();
                }
            }
            if (cbRoomFormType != null) {
                cbRoomFormType.getItems().clear();
                for (IRoomTypeDAO.RoomTypeRow t : allTypes) {
                    cbRoomFormType.getItems().add(t.roomTypeId() + " — " + t.typeName());
                }
            }
            fullRooms.clear();
            fullRooms.addAll(roomService.listAllRoomsOrdered());
            renderRoomCards();
            renderRoomTypeCards();
            renderLegend();
        } catch (ServiceException ex) {
            ModalUtils.showError("Quản lý phòng", ex.getMessage());
        }
    }

    private void renderRoomCards() {
        if (fpRoomCards == null) {
            return;
        }
        fpRoomCards.getChildren().clear();
        String kw = txtSearchRoom != null ? txtSearchRoom.getText() : "";
        String statusFilter = selectedStatusCode();
        String typeFilter = selectedTypeId();
        List<Room> rows = roomService.filterRooms(fullRooms, kw, statusFilter, typeFilter);
        for (Room room : rows) {
            fpRoomCards.getChildren().add(buildRoomCard(room));
        }
    }

    private VBox buildRoomCard(Room room) {
        VBox card = new VBox(8);
        card.getStyleClass().addAll("room-type-card", "room-card");
        card.setPrefWidth(250);

        Label roomNo = new Label(room.getRoomName() != null ? room.getRoomName() : room.getRoomId());
        roomNo.getStyleClass().add("room-type-name");

        Label type = new Label(typeIdToLabel.getOrDefault(room.getRoomTypeId(), room.getRoomTypeId()));
        type.getStyleClass().add("sub-text");

        Label status = new Label(labelStatus(room.getStatusRoom()));
        status.getStyleClass().add("room-type-stats-pill");
        status.setStyle(statusColorStyle(room.getStatusRoom()));

        Label active = new Label(Boolean.TRUE.equals(room.getIsActive()) ? "Đang kinh doanh" : "Ngưng kinh doanh");
        active.getStyleClass().add("sub-text");
        active.setStyle(Boolean.TRUE.equals(room.getIsActive()) ? "-fx-text-fill: #16a34a;" : "-fx-text-fill: #ef4444;");

        card.getChildren().addAll(roomNo, type, status, active);
        card.setOnMouseClicked(e -> openRoomEditPopup(room));
        return card;
    }

    private void renderRoomTypeCards() {
        if (fpRoomTypeCards == null) {
            return;
        }
        fpRoomTypeCards.getChildren().clear();
        int idx = 0;
        for (IRoomTypeDAO.RoomTypeRow t : allTypes) {
            VBox card = new VBox(8);
            card.getStyleClass().addAll("room-type-card", "room-card");
            card.setPrefWidth(280);
            String color = ROOM_TYPE_COLORS[idx % ROOM_TYPE_COLORS.length];

            Label id = new Label(t.roomTypeId());
            id.getStyleClass().add("sub-text");
            id.setStyle("-fx-text-fill: " + color + "; -fx-font-weight: 700;");
            Label name = new Label(t.typeName());
            name.getStyleClass().add("room-type-name");
            Label cap = new Label("Sức chứa tối đa: " + t.maxOccupancy() + " khách");
            cap.getStyleClass().add("sub-text");
            Label active = new Label(Boolean.TRUE.equals(t.isActive()) ? "Đang kinh doanh" : "Ngưng kinh doanh");
            active.getStyleClass().add("sub-text");
            active.setStyle(Boolean.TRUE.equals(t.isActive()) ? "-fx-text-fill: #16a34a;" : "-fx-text-fill: #ef4444;");
            Region bar = new Region();
            bar.setPrefHeight(4);
            bar.setStyle("-fx-background-color: " + color + "; -fx-background-radius: 999;");
            card.getChildren().addAll(id, name, cap, active, bar);
            card.setOnMouseClicked(e -> openRoomTypeEditPopup(t));
            fpRoomTypeCards.getChildren().add(card);
            idx++;
        }
    }

    private void renderLegend() {
        if (boxStatusLegend == null) {
            return;
        }
        boxStatusLegend.getChildren().clear();
        for (String code : STATUS_CODES) {
            boxStatusLegend.getChildren().add(buildLegendItem(labelStatus(code), colorHex(code)));
        }
        boxStatusLegend.getChildren().add(buildLegendItem("Đang kinh doanh", "#16a34a"));
        boxStatusLegend.getChildren().add(buildLegendItem("Ngưng kinh doanh", "#ef4444"));
    }

    private HBox buildLegendItem(String text, String colorHex) {
        HBox item = new HBox(6);
        item.setAlignment(Pos.CENTER_LEFT);
        Region dot = new Region();
        dot.setPrefSize(12, 12);
        dot.setStyle("-fx-background-color: " + colorHex + "; -fx-background-radius: 999;");
        Label lbl = new Label(text);
        lbl.getStyleClass().add("sub-text");
        item.getChildren().addAll(dot, lbl);
        return item;
    }

    private void openRoomEditPopup(Room room) {
        selectedRoom = room;
        if (overlayRoomForm == null || room == null) {
            return;
        }
        lblRoomFormTitle.setText("Sửa phòng");
        lblRoomFormRoomId.setText(room.getRoomId());
        txtRoomFormName.setText(room.getRoomName());
        if (cbRoomFormType != null) {
            selectComboByTypeId(room.getRoomTypeId());
        }
        if (cbRoomFormStatus != null) {
            cbRoomFormStatus.setValue(labelStatus(room.getStatusRoom()));
        }
        chkRoomFormActive.setSelected(room.getIsActive() == null || Boolean.TRUE.equals(room.getIsActive()));
        overlayRoomForm.setVisible(true);
        overlayRoomForm.toFront();
    }

    @FXML
    public void handleCloseRoomPopup(ActionEvent event) {
        if (overlayRoomForm != null) {
            overlayRoomForm.setVisible(false);
        }
    }

    @FXML
    public void handleSaveRoomPopup(ActionEvent event) {
        if (selectedRoom == null) {
            return;
        }
        try {
            Room r = new Room();
            r.setRoomId(selectedRoom.getRoomId());
            r.setRoomName(txtRoomFormName.getText());
            r.setRoomTypeId(selectedTypeIdFromForm(cbRoomFormType));
            r.setStatusRoom(codeFromLabel(cbRoomFormStatus.getValue()));
            r.setIsActive(chkRoomFormActive.isSelected());
            roomService.saveRoom(r, false);
            overlayRoomForm.setVisible(false);
            reloadAll();
        } catch (ServiceException ex) {
            ModalUtils.showError("Phòng", ex.getMessage());
        }
    }

    private void openRoomTypeEditPopup(IRoomTypeDAO.RoomTypeRow type) {
        selectedType = type;
        if (overlayRoomTypeForm == null || type == null) {
            return;
        }
        lblRoomTypeFormId.setText(type.roomTypeId());
        txtRoomTypeFormName.setText(type.typeName());
        txtRoomTypeFormMaxOccupancy.setText(String.valueOf(type.maxOccupancy()));
        chkRoomTypeFormActive.setSelected(type.isActive() == null || Boolean.TRUE.equals(type.isActive()));
        overlayRoomTypeForm.setVisible(true);
        overlayRoomTypeForm.toFront();
    }

    @FXML
    public void handleCloseRoomTypePopup(ActionEvent event) {
        if (overlayRoomTypeForm != null) {
            overlayRoomTypeForm.setVisible(false);
        }
    }

    @FXML
    public void handleSaveRoomTypePopup(ActionEvent event) {
        if (selectedType == null) {
            return;
        }
        try {
            int max = Integer.parseInt(txtRoomTypeFormMaxOccupancy.getText().trim());
            roomService.saveRoomType(
                    selectedType.roomTypeId(),
                    txtRoomTypeFormName.getText(),
                    max,
                    chkRoomTypeFormActive.isSelected()
            );
            overlayRoomTypeForm.setVisible(false);
            reloadAll();
        } catch (NumberFormatException ex) {
            ModalUtils.showError("Loại phòng", "Sức chứa tối đa phải là số nguyên.");
        } catch (ServiceException ex) {
            ModalUtils.showError("Loại phòng", ex.getMessage());
        }
    }

    private String selectedStatusCode() {
        if (cbFilterStatus == null) {
            return null;
        }
        String st = cbFilterStatus.getValue();
        return (st == null || ALL.equals(st)) ? null : codeFromLabel(st);
    }

    private String selectedTypeId() {
        if (cbFilterType == null) {
            return null;
        }
        String v = cbFilterType.getValue();
        if (v == null || ALL.equals(v)) {
            return null;
        }
        int sep = v.indexOf(" — ");
        return sep > 0 ? v.substring(0, sep).trim() : v.trim();
    }

    private static String labelStatus(String code) {
        if (code == null) {
            return "—";
        }
        return switch (code) {
            case "Vacant" -> "Trống";
            case "Reserved" -> "Giữ chỗ";
            case "Occupied" -> "Đang ở";
            case "Dirty" -> "Bẩn/Chờ dọn";
            case "Cleaning" -> "Đang dọn";
            case "Maintenance" -> "Bảo trì";
            default -> code;
        };
    }

    private static String codeFromLabel(String label) {
        if (label == null) {
            return null;
        }
        for (String c : STATUS_CODES) {
            if (labelStatus(c).equals(label) || c.equals(label)) {
                return c;
            }
        }
        return label;
    }

    private String selectedTypeIdFromForm(ComboBox<String> cb) {
        if (cb == null || cb.getValue() == null) {
            return null;
        }
        String v = cb.getValue();
        int sep = v.indexOf(" — ");
        return sep > 0 ? v.substring(0, sep).trim() : v.trim();
    }

    private void selectComboByTypeId(String typeId) {
        if (typeId == null || cbRoomFormType == null) {
            return;
        }
        for (String item : cbRoomFormType.getItems()) {
            if (item != null && item.startsWith(typeId + " —")) {
                cbRoomFormType.setValue(item);
                return;
            }
        }
    }

    private String statusColorStyle(String code) {
        return "-fx-background-color: " + colorHex(code) + "22; -fx-text-fill: " + colorHex(code) + ";";
    }

    private static String colorHex(String code) {
        return switch (code) {
            case "Vacant" -> "#22c55e";
            case "Reserved" -> "#3b82f6";
            case "Occupied" -> "#f97316";
            case "Dirty" -> "#ef4444";
            case "Cleaning" -> "#eab308";
            case "Maintenance" -> "#8b5cf6";
            default -> "#64748b";
        };
    }
}

package com.levitim.controller.room;

import com.levitim.dao.interfaces.IRoomTypeDAO;
import com.levitim.entities.Room;
import com.levitim.entities.RoomRate;
import com.levitim.services.ServiceException;
import com.levitim.services.impl.RoomService;
import com.levitim.services.interfaces.IRoomService;
import com.levitim.utils.ModalUtils;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class RoomListController {

    private static final String ALL = "Tất cả";
    private static final String[] STATUS_CODES = {"Vacant", "Cleaning", "Maintenance"};
    private static final String[] ALL_STATUS_CODES = {"Vacant", "Reserved", "Occupied", "Dirty", "Cleaning", "Maintenance"};

    private final IRoomService roomService = new RoomService();

    @FXML private TextField txtSearchRoom;
    @FXML private ComboBox<String> cbFilterStatus;
    @FXML private ComboBox<String> cbFilterType;
    @FXML private TableView<Room> tableRooms;
    @FXML private TableColumn<Room, String> colRoomId;
    @FXML private TableColumn<Room, String> colRoomName;
    @FXML private TableColumn<Room, String> colRoomTypeId;
    @FXML private TableColumn<Room, String> colRoomStatus;
    @FXML private TableColumn<Room, String> colRoomActive;

    @FXML private TableView<IRoomTypeDAO.RoomTypeRow> tableRoomTypes;
    @FXML private TableColumn<IRoomTypeDAO.RoomTypeRow, String> colTypeId;
    @FXML private TableColumn<IRoomTypeDAO.RoomTypeRow, String> colTypeName;
    @FXML private TableColumn<IRoomTypeDAO.RoomTypeRow, Number> colTypeMax;
    @FXML private TableColumn<IRoomTypeDAO.RoomTypeRow, String> colTypeActive;

    @FXML private TableView<RoomRate> tableRates;
    @FXML private TableColumn<RoomRate, String> colRateId;
    @FXML private TableColumn<RoomRate, String> colRateTypeId;
    @FXML private TableColumn<RoomRate, String> colRateRentalType;
    @FXML private TableColumn<RoomRate, BigDecimal> colRatePrice;
    @FXML private TableColumn<RoomRate, LocalDateTime> colRateFrom;
    @FXML private TableColumn<RoomRate, LocalDateTime> colRateTo;

    private final Map<String, String> typeIdToLabel = new LinkedHashMap<>();
    private final List<IRoomTypeDAO.RoomTypeRow> allTypes = new ArrayList<>();
    private final List<Room> fullRooms = new ArrayList<>();
    private final List<RoomRate> fullRates = new ArrayList<>();

    @FXML
    public void initialize() {
        setupRoomTable();
        setupRoomTypeTable();
        setupRateTable();
        initFilters();
        reloadAll();
    }

    private void setupRoomTable() {
        colRoomId.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getRoomId()));
        colRoomName.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getRoomName()));
        colRoomTypeId.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getRoomTypeId()));
        colRoomStatus.setCellValueFactory(c -> new SimpleStringProperty(labelStatus(c.getValue().getStatusRoom())));
        colRoomActive.setCellValueFactory(c -> new SimpleStringProperty(Boolean.TRUE.equals(c.getValue().getIsActive()) ? "Đang kinh doanh" : "Ngừng kinh doanh"));
        tableRooms.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
    }

    private void setupRoomTypeTable() {
        colTypeId.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().roomTypeId()));
        colTypeName.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().typeName()));
        colTypeMax.setCellValueFactory(c -> new SimpleIntegerProperty(c.getValue().maxOccupancy()));
        colTypeActive.setCellValueFactory(c -> new SimpleStringProperty(Boolean.TRUE.equals(c.getValue().isActive()) ? "Đang kinh doanh" : "Ngừng kinh doanh"));
        tableRoomTypes.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
    }

    private void setupRateTable() {
        colRateId.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getRateId()));
        colRateTypeId.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getRoomTypeId()));
        colRateRentalType.setCellValueFactory(c -> new SimpleStringProperty(Boolean.TRUE.equals(c.getValue().getRentalType()) ? "Theo giờ" : "Theo đêm"));
        colRatePrice.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getBasePrice()));
        colRateFrom.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getValidFrom()));
        colRateTo.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getValidTo()));
        tableRates.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
    }

    private void initFilters() {
        cbFilterStatus.getItems().setAll(ALL);
        for (String code : ALL_STATUS_CODES) cbFilterStatus.getItems().add(labelStatus(code));
        cbFilterStatus.getSelectionModel().selectFirst();
        cbFilterType.getItems().setAll(ALL);
        cbFilterType.getSelectionModel().selectFirst();
    }

    @FXML
    public void handleReload(ActionEvent event) {
        txtSearchRoom.clear();
        cbFilterStatus.getSelectionModel().selectFirst();
        cbFilterType.getSelectionModel().selectFirst();
        reloadAll();
    }

    @FXML
    public void handleApplyRoomFilter(ActionEvent event) {
        renderRooms();
    }

    private void reloadAll() {
        try {
            allTypes.clear();
            allTypes.addAll(roomService.listAllRoomTypes());
            typeIdToLabel.clear();
            cbFilterType.getItems().setAll(ALL);
            for (IRoomTypeDAO.RoomTypeRow type : allTypes) {
                typeIdToLabel.put(type.roomTypeId(), type.typeName());
                cbFilterType.getItems().add(type.roomTypeId() + " — " + type.typeName());
            }
            fullRooms.clear();
            fullRooms.addAll(roomService.listAllRoomsOrdered());
            fullRates.clear();
            fullRates.addAll(roomService.listRoomRates());
            renderRooms();
            tableRoomTypes.setItems(FXCollections.observableArrayList(allTypes));
            tableRates.setItems(FXCollections.observableArrayList(fullRates));
        } catch (ServiceException ex) {
            ModalUtils.showError("Quản lý phòng", ex.getMessage());
        }
    }

    private void renderRooms() {
        String keyword = txtSearchRoom.getText();
        tableRooms.setItems(FXCollections.observableArrayList(roomService.filterRooms(fullRooms, keyword, selectedStatusCode(), selectedTypeId())));
    }

    @FXML
    public void handleEditRoom(ActionEvent event) {
        Room room = tableRooms.getSelectionModel().getSelectedItem();
        if (room == null) {
            ModalUtils.showError("Phòng", "Chọn một phòng.");
            return;
        }
        showRoomDialog(room).ifPresent(updated -> {
            try {
                roomService.saveRoom(updated, false);
                reloadAll();
            } catch (ServiceException ex) {
                ModalUtils.showError("Phòng", ex.getMessage());
            }
        });
    }

    @FXML
    public void handleToggleRoomActive(ActionEvent event) {
        Room room = tableRooms.getSelectionModel().getSelectedItem();
        if (room == null) {
            ModalUtils.showError("Phòng", "Chọn một phòng.");
            return;
        }
        if (isReservedOrOccupied(room.getStatusRoom())) {
            ModalUtils.showError("Phòng", "Phòng đang Giữ chỗ hoặc Đang ở không được sửa kinh doanh/trạng thái.");
            return;
        }
        Room updated = copyRoom(room);
        updated.setIsActive(!Boolean.TRUE.equals(room.getIsActive()));
        try {
            roomService.saveRoom(updated, false);
            reloadAll();
        } catch (ServiceException ex) {
            ModalUtils.showError("Phòng", ex.getMessage());
        }
    }

    @FXML
    public void handleEditRoomType(ActionEvent event) {
        IRoomTypeDAO.RoomTypeRow type = tableRoomTypes.getSelectionModel().getSelectedItem();
        if (type == null) {
            ModalUtils.showError("Loại phòng", "Chọn một loại phòng.");
            return;
        }
        showRoomTypeDialog(type).ifPresent(updated -> saveRoomType(updated, false));
    }

    @FXML
    public void handleToggleRoomTypeActive(ActionEvent event) {
        IRoomTypeDAO.RoomTypeRow type = tableRoomTypes.getSelectionModel().getSelectedItem();
        if (type == null) {
            ModalUtils.showError("Loại phòng", "Chọn một loại phòng.");
            return;
        }
        if (hasReservedOrOccupiedRoom(type.roomTypeId())) {
            ModalUtils.showError("Loại phòng", "Còn phòng cùng loại đang Giữ chỗ hoặc Đang ở nên không thể đổi kinh doanh.");
            return;
        }
        IRoomTypeDAO.RoomTypeRow updated = new IRoomTypeDAO.RoomTypeRow(type.roomTypeId(), type.typeName(), type.maxOccupancy(), !Boolean.TRUE.equals(type.isActive()));
        saveRoomType(updated, true);
    }

    @FXML
    public void handleNewRate(ActionEvent event) {
        showRateDialog(null).ifPresent(rate -> saveRate(rate, true));
    }

    @FXML
    public void handleEditRate(ActionEvent event) {
        RoomRate rate = tableRates.getSelectionModel().getSelectedItem();
        if (rate == null) {
            ModalUtils.showError("Bảng giá phòng", "Chọn một dòng bảng giá.");
            return;
        }
        showRateDialog(rate).ifPresent(updated -> saveRate(updated, false));
    }

    @FXML
    public void handleToggleRateActive(ActionEvent event) {
        RoomRate rate = tableRates.getSelectionModel().getSelectedItem();
        if (rate == null) {
            ModalUtils.showError("Bảng giá phòng", "Chọn một dòng bảng giá.");
            return;
        }
        RoomRate updated = copyRate(rate);
        boolean active = rate.getValidTo() == null || !rate.getValidTo().isBefore(LocalDateTime.now());
        updated.setValidTo(active ? LocalDateTime.now().minusMinutes(1) : LocalDateTime.now().plusDays(30).with(LocalTime.of(23, 59)));
        saveRate(updated, false);
    }

    private Optional<Room> showRoomDialog(Room room) {
        Dialog<Room> dialog = new Dialog<>();
        if (tableRooms.getScene() != null) dialog.initOwner(tableRooms.getScene().getWindow());
        dialog.setTitle("Sửa phòng");
        dialog.setHeaderText("Cập nhật phòng " + room.getRoomId());
        ButtonType saveType = new ButtonType("Lưu", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().setAll(saveType, new ButtonType("Hủy", ButtonBar.ButtonData.CANCEL_CLOSE));
        TextField txtName = new TextField(room.getRoomName());
        ComboBox<String> cbType = new ComboBox<>(FXCollections.observableArrayList(typeItems()));
        cbType.getSelectionModel().select(typeItem(room.getRoomTypeId()));
        ComboBox<String> cbStatus = new ComboBox<>(FXCollections.observableArrayList(statusLabelsForEdit(room.getStatusRoom())));
        cbStatus.getSelectionModel().select(labelStatus(room.getStatusRoom()));
        boolean locked = isReservedOrOccupied(room.getStatusRoom());
        cbStatus.setDisable(locked);
        GridPane grid = formGrid();
        grid.add(new Label("Tên phòng"), 0, 0); grid.add(txtName, 1, 0);
        grid.add(new Label("Loại phòng"), 0, 1); grid.add(cbType, 1, 1);
        grid.add(new Label("Trạng thái"), 0, 2); grid.add(cbStatus, 1, 2);
        dialog.getDialogPane().setContent(grid);
        ModalUtils.applyStylesheet(dialog.getDialogPane());
        dialog.getDialogPane().setMinWidth(460);
        dialog.setResultConverter(btn -> {
            if (btn != saveType) return null;
            Room updated = copyRoom(room);
            updated.setRoomName(txtName.getText());
            updated.setRoomTypeId(idFromCombo(cbType.getValue()));
            if (!locked) updated.setStatusRoom(codeFromLabel(cbStatus.getValue()));
            return updated;
        });
        return dialog.showAndWait();
    }

    private Optional<IRoomTypeDAO.RoomTypeRow> showRoomTypeDialog(IRoomTypeDAO.RoomTypeRow type) {
        Dialog<IRoomTypeDAO.RoomTypeRow> dialog = new Dialog<>();
        if (tableRoomTypes.getScene() != null) dialog.initOwner(tableRoomTypes.getScene().getWindow());
        dialog.setTitle("Sửa loại phòng");
        dialog.setHeaderText("Cập nhật loại phòng " + type.roomTypeId());
        ButtonType saveType = new ButtonType("Lưu", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().setAll(saveType, new ButtonType("Hủy", ButtonBar.ButtonData.CANCEL_CLOSE));
        TextField txtName = new TextField(type.typeName());
        TextField txtMax = new TextField(String.valueOf(type.maxOccupancy()));
        GridPane grid = formGrid();
        grid.add(new Label("Tên loại phòng"), 0, 0); grid.add(txtName, 1, 0);
        grid.add(new Label("Sức chứa tối đa"), 0, 1); grid.add(txtMax, 1, 1);
        dialog.getDialogPane().setContent(grid);
        ModalUtils.applyStylesheet(dialog.getDialogPane());
        dialog.setResultConverter(btn -> btn == saveType
                ? new IRoomTypeDAO.RoomTypeRow(type.roomTypeId(), txtName.getText(), Integer.parseInt(txtMax.getText().trim()), type.isActive())
                : null);
        return dialog.showAndWait();
    }

    private Optional<RoomRate> showRateDialog(RoomRate existing) {
        Dialog<RoomRate> dialog = new Dialog<>();
        if (tableRates.getScene() != null) dialog.initOwner(tableRates.getScene().getWindow());
        boolean creating = existing == null;
        dialog.setTitle(creating ? "Thêm bảng giá" : "Sửa bảng giá");
        dialog.setHeaderText(creating ? "Tạo bảng giá phòng" : "Cập nhật bảng giá " + existing.getRateId());
        ButtonType saveType = new ButtonType("Lưu", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().setAll(saveType, new ButtonType("Hủy", ButtonBar.ButtonData.CANCEL_CLOSE));
        ComboBox<String> cbType = new ComboBox<>(FXCollections.observableArrayList(typeItems()));
        cbType.getSelectionModel().select(existing == null ? 0 : typeItems().indexOf(typeItem(existing.getRoomTypeId())));
        ComboBox<String> cbRental = new ComboBox<>(FXCollections.observableArrayList("Theo đêm", "Theo giờ"));
        cbRental.getSelectionModel().select(existing != null && Boolean.TRUE.equals(existing.getRentalType()) ? "Theo giờ" : "Theo đêm");
        TextField txtPrice = new TextField(existing == null || existing.getBasePrice() == null ? "0" : existing.getBasePrice().toPlainString());
        DatePicker dpFrom = new DatePicker(existing == null || existing.getValidFrom() == null ? LocalDate.now() : existing.getValidFrom().toLocalDate());
        DatePicker dpTo = new DatePicker(existing == null || existing.getValidTo() == null ? null : existing.getValidTo().toLocalDate());
        GridPane grid = formGrid();
        grid.add(new Label("Loại phòng"), 0, 0); grid.add(cbType, 1, 0);
        grid.add(new Label("Hình thức thuê"), 0, 1); grid.add(cbRental, 1, 1);
        grid.add(new Label("Đơn giá"), 0, 2); grid.add(txtPrice, 1, 2);
        grid.add(new Label("Hiệu lực từ"), 0, 3); grid.add(dpFrom, 1, 3);
        grid.add(new Label("Hiệu lực đến"), 0, 4); grid.add(dpTo, 1, 4);
        dialog.getDialogPane().setContent(grid);
        ModalUtils.applyStylesheet(dialog.getDialogPane());
        dialog.getDialogPane().setMinWidth(460);
        dialog.setResultConverter(btn -> {
            if (btn != saveType) return null;
            RoomRate rate = existing == null ? new RoomRate() : copyRate(existing);
            rate.setRoomTypeId(idFromCombo(cbType.getValue()));
            rate.setRentalType("Theo giờ".equals(cbRental.getValue()));
            rate.setBasePrice(parseMoney(txtPrice.getText()));
            rate.setValidFrom(dpFrom.getValue() == null ? null : dpFrom.getValue().atStartOfDay());
            rate.setValidTo(dpTo.getValue() == null ? null : dpTo.getValue().atTime(23, 59, 59));
            return rate;
        });
        return dialog.showAndWait();
    }

    private void saveRoomType(IRoomTypeDAO.RoomTypeRow type, boolean syncRoomsWhenInactive) {
        try {
            roomService.saveRoomType(type.roomTypeId(), type.typeName(), type.maxOccupancy(), Boolean.TRUE.equals(type.isActive()));
            if (syncRoomsWhenInactive && Boolean.FALSE.equals(type.isActive())) {
                for (Room room : fullRooms) {
                    if (type.roomTypeId().equals(room.getRoomTypeId()) && !isReservedOrOccupied(room.getStatusRoom())) {
                        Room updated = copyRoom(room);
                        updated.setIsActive(false);
                        roomService.saveRoom(updated, false);
                    }
                }
            }
            reloadAll();
        } catch (ServiceException ex) {
            ModalUtils.showError("Loại phòng", ex.getMessage());
        }
    }

    private void saveRate(RoomRate rate, boolean isNew) {
        try {
            roomService.saveRoomRate(rate, isNew);
            reloadAll();
        } catch (ServiceException ex) {
            ModalUtils.showError("Bảng giá phòng", ex.getMessage());
        }
    }

    private GridPane formGrid() {
        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(12);
        return grid;
    }

    private boolean hasReservedOrOccupiedRoom(String roomTypeId) {
        return fullRooms.stream().anyMatch(r -> roomTypeId.equals(r.getRoomTypeId()) && isReservedOrOccupied(r.getStatusRoom()));
    }

    private static boolean isReservedOrOccupied(String status) {
        return "Reserved".equalsIgnoreCase(status) || "Occupied".equalsIgnoreCase(status);
    }

    private List<String> typeItems() {
        return allTypes.stream().map(t -> t.roomTypeId() + " — " + t.typeName()).toList();
    }

    private String typeItem(String roomTypeId) {
        return roomTypeId + " — " + typeIdToLabel.getOrDefault(roomTypeId, roomTypeId);
    }

    private String selectedStatusCode() {
        String value = cbFilterStatus.getValue();
        return value == null || ALL.equals(value) ? null : codeFromLabel(value);
    }

    private String selectedTypeId() {
        String value = cbFilterType.getValue();
        return value == null || ALL.equals(value) ? null : idFromCombo(value);
    }

    private static String idFromCombo(String value) {
        if (value == null) return null;
        int sep = value.indexOf(" — ");
        return sep > 0 ? value.substring(0, sep).trim() : value.trim();
    }

    private static String labelStatus(String code) {
        if (code == null) return "—";
        return switch (code) {
            case "Vacant" -> "Trống";
            case "Reserved" -> "Giữ chỗ";
            case "Occupied" -> "Đang ở";
            case "Dirty", "Cleaning" -> "Chờ dọn";
            case "Maintenance" -> "Bảo trì";
            default -> code;
        };
    }

    private static String codeFromLabel(String label) {
        if (label == null) return null;
        return switch (label) {
            case "Trống" -> "Vacant";
            case "Chờ dọn" -> "Cleaning";
            case "Bảo trì" -> "Maintenance";
            default -> label;
        };
    }

    private List<String> statusLabelsForEdit(String currentStatus) {
        List<String> labels = new ArrayList<>();
        if (isReservedOrOccupied(currentStatus)) {
            labels.add(labelStatus(currentStatus));
            return labels;
        }
        for (String code : STATUS_CODES) labels.add(labelStatus(code));
        return labels.stream().distinct().toList();
    }

    private BigDecimal parseMoney(String value) {
        String raw = value == null ? "0" : value.trim().replace(".", "").replace(",", "");
        return new BigDecimal(raw.isBlank() ? "0" : raw);
    }

    private Room copyRoom(Room source) {
        Room room = new Room();
        room.setRoomId(source.getRoomId());
        room.setRoomName(source.getRoomName());
        room.setRoomTypeId(source.getRoomTypeId());
        room.setStatusRoom(source.getStatusRoom());
        room.setIsActive(source.getIsActive());
        return room;
    }

    private RoomRate copyRate(RoomRate source) {
        RoomRate rate = new RoomRate();
        rate.setRateId(source.getRateId());
        rate.setRoomTypeId(source.getRoomTypeId());
        rate.setRentalType(source.getRentalType());
        rate.setBasePrice(source.getBasePrice());
        rate.setValidFrom(source.getValidFrom());
        rate.setValidTo(source.getValidTo());
        return rate;
    }
}

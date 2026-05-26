package com.levitim.controller.room;

import com.levitim.controller.shell.MainShellController;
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
import javafx.scene.Node;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.SelectionMode;
import javafx.scene.control.Spinner;
import javafx.scene.control.SpinnerValueFactory;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.TextFormatter;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.geometry.Pos;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class RoomListController {

    private static final String ALL = "Tất cả";
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final String[] ALL_STATUS_CODES = {"Vacant", "Reserved", "Occupied", "Dirty", "Cleaning", "Maintenance"};

    private final IRoomService roomService = new RoomService();

    @FXML private TextField txtSearchRoom;
    @FXML private ComboBox<String> cbFilterStatus;
    @FXML private ComboBox<String> cbFilterType;

    @FXML private TextField txtSearchRoomType;
    @FXML private ComboBox<String> cbFilterRoomTypeActive;

    @FXML private ComboBox<String> cbFilterRateType;
    @FXML private ComboBox<String> cbFilterRateRentalType;
    @FXML private ComboBox<String> cbFilterRateActive;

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
    @FXML private TableColumn<RoomRate, String> colRateFrom;
    @FXML private TableColumn<RoomRate, String> colRateTo;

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
        tableRooms.getSelectionModel().setSelectionMode(SelectionMode.MULTIPLE);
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
        colRateFrom.setCellValueFactory(c -> new SimpleStringProperty(formatDateTime(c.getValue().getValidFrom())));
        colRateTo.setCellValueFactory(c -> new SimpleStringProperty(formatDateTime(c.getValue().getValidTo())));
        tableRates.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
    }

    private void initFilters() {
        cbFilterStatus.getItems().setAll(ALL);
        for (String code : ALL_STATUS_CODES) cbFilterStatus.getItems().add(labelStatus(code));
        cbFilterStatus.getSelectionModel().selectFirst();
        cbFilterType.getItems().setAll(ALL);
        cbFilterType.getSelectionModel().selectFirst();

        cbFilterRoomTypeActive.getItems().setAll(ALL, "Đang kinh doanh", "Ngừng kinh doanh");
        cbFilterRoomTypeActive.getSelectionModel().selectFirst();

        cbFilterRateRentalType.getItems().setAll(ALL, "Theo giờ", "Theo đêm");
        cbFilterRateRentalType.getSelectionModel().selectFirst();

        cbFilterRateActive.getItems().setAll(ALL, "Còn hiệu lực", "Hết hiệu lực");
        cbFilterRateActive.getSelectionModel().selectFirst();

        cbFilterRateType.getItems().setAll(ALL);
        cbFilterRateType.getSelectionModel().selectFirst();
    }

    @FXML
    public void handleReload(ActionEvent event) {
        txtSearchRoom.clear();
        cbFilterStatus.getSelectionModel().selectFirst();
        cbFilterType.getSelectionModel().selectFirst();

        if (txtSearchRoomType != null) txtSearchRoomType.clear();
        if (cbFilterRoomTypeActive != null) cbFilterRoomTypeActive.getSelectionModel().selectFirst();

        if (cbFilterRateType != null) cbFilterRateType.getSelectionModel().selectFirst();
        if (cbFilterRateRentalType != null) cbFilterRateRentalType.getSelectionModel().selectFirst();
        if (cbFilterRateActive != null) cbFilterRateActive.getSelectionModel().selectFirst();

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
            cbFilterRateType.getItems().setAll(ALL);
            for (IRoomTypeDAO.RoomTypeRow type : allTypes) {
                typeIdToLabel.put(type.roomTypeId(), type.typeName());
                String item = type.roomTypeId() + " — " + type.typeName();
                cbFilterType.getItems().add(item);
                cbFilterRateType.getItems().add(item);
            }

            fullRooms.clear();
            fullRooms.addAll(roomService.listAllRoomsOrdered());
            fullRates.clear();
            fullRates.addAll(roomService.listRoomRates());

            renderRooms();
            renderRoomTypes();
            renderRates();
        } catch (ServiceException ex) {
            ModalUtils.showError("Quản lý phòng", ex.getMessage());
        }
    }

    private void renderRooms() {
        String keyword = txtSearchRoom.getText();
        tableRooms.setItems(FXCollections.observableArrayList(roomService.filterRooms(fullRooms, keyword, selectedStatusCode(), selectedTypeId())));
    }

    @FXML
    public void handleApplyRoomTypeFilter(ActionEvent event) {
        renderRoomTypes();
    }

    private void renderRoomTypes() {
        if (txtSearchRoomType == null || cbFilterRoomTypeActive == null) {
            tableRoomTypes.setItems(FXCollections.observableArrayList(allTypes));
            return;
        }
        String keyword = txtSearchRoomType.getText();
        String activeFilter = cbFilterRoomTypeActive.getValue();
        List<IRoomTypeDAO.RoomTypeRow> filtered = allTypes.stream()
                .filter(t -> {
                    if (keyword == null || keyword.isBlank()) return true;
                    String q = keyword.trim().toLowerCase();
                    return (t.roomTypeId() != null && t.roomTypeId().toLowerCase().contains(q))
                            || (t.typeName() != null && t.typeName().toLowerCase().contains(q));
                })
                .filter(t -> {
                    if (activeFilter == null || ALL.equals(activeFilter)) return true;
                    boolean active = "Đang kinh doanh".equals(activeFilter);
                    return Boolean.valueOf(active).equals(t.isActive());
                })
                .toList();
        tableRoomTypes.setItems(FXCollections.observableArrayList(filtered));
    }

    @FXML
    public void handleApplyRateFilter(ActionEvent event) {
        renderRates();
    }

    private void renderRates() {
        if (cbFilterRateType == null || cbFilterRateRentalType == null || cbFilterRateActive == null) {
            tableRates.setItems(FXCollections.observableArrayList(fullRates));
            return;
        }
        String selectedTypeCombo = cbFilterRateType.getValue();
        String roomTypeId = (selectedTypeCombo == null || ALL.equals(selectedTypeCombo)) ? null : idFromCombo(selectedTypeCombo);

        String rentalTypeStr = cbFilterRateRentalType.getValue();
        Boolean isHourly = null;
        if ("Theo giờ".equals(rentalTypeStr)) isHourly = true;
        else if ("Theo đêm".equals(rentalTypeStr)) isHourly = false;

        String activeStr = cbFilterRateActive.getValue();
        LocalDateTime now = LocalDateTime.now();

        final Boolean hourlyFilter = isHourly;
        List<RoomRate> filtered = fullRates.stream()
                .filter(r -> roomTypeId == null || roomTypeId.equals(r.getRoomTypeId()))
                .filter(r -> hourlyFilter == null || hourlyFilter.equals(r.getRentalType()))
                .filter(r -> {
                    if (activeStr == null || ALL.equals(activeStr)) return true;
                    boolean isValidNow = r.getValidFrom() != null && !r.getValidFrom().isAfter(now)
                            && (r.getValidTo() == null || !r.getValidTo().isBefore(now));
                    return "Còn hiệu lực".equals(activeStr) ? isValidNow : !isValidNow;
                })
                .toList();
        tableRates.setItems(FXCollections.observableArrayList(filtered));
    }

    @FXML
    public void handleNewRoom(ActionEvent event) {
        Room room = new Room();
        room.setIsActive(true);
        room.setStatusRoom("Vacant");
        showRoomDialog(room, true).ifPresent(newRoom -> {
            try {
                roomService.saveRoom(newRoom, true);
                reloadAll();
                notifyDashboardChanged();
                ModalUtils.showInfo("Phòng", "Đã thêm phòng mới.");
            } catch (ServiceException ex) {
                ModalUtils.showError("Phòng", ex.getMessage());
            }
        });
    }

    @FXML
    public void handleEditRoom(ActionEvent event) {
        Room room = tableRooms.getSelectionModel().getSelectedItem();
        if (room == null) {
            ModalUtils.showError("Phòng", "Chọn một phòng.");
            return;
        }
        showRoomDialog(room, false).ifPresent(updated -> {
            try {
                roomService.saveRoom(updated, false);
                reloadAll();
                notifyDashboardChanged();
                ModalUtils.showInfo("Phòng", "Đã cập nhật phòng.");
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
        boolean nextActive = !Boolean.TRUE.equals(room.getIsActive());

        if (nextActive) {
            // Reactivating a room - must choose a valid active Room Type
            List<IRoomTypeDAO.RoomTypeRow> activeTypes;
            try {
                activeTypes = roomService.listRoomTypes();
            } catch (ServiceException ex) {
                ModalUtils.showError("Phòng", "Không tải được danh sách loại phòng hoạt động: " + ex.getMessage());
                return;
            }
            if (activeTypes.isEmpty()) {
                ModalUtils.showError("Phòng", "Không có loại phòng nào đang kinh doanh. Hãy mở hoạt động loại phòng trước.");
                return;
            }

            Dialog<String> typeDialog = new Dialog<>();
            if (tableRooms.getScene() != null) typeDialog.initOwner(tableRooms.getScene().getWindow());
            typeDialog.setTitle("Mở lại phòng");
            typeDialog.setHeaderText("Chọn loại phòng hoạt động cho phòng " + room.getRoomId());
            ButtonType okButton = new ButtonType("Xác nhận", ButtonBar.ButtonData.OK_DONE);
            ButtonType cancelButton = new ButtonType("Hủy", ButtonBar.ButtonData.CANCEL_CLOSE);
            typeDialog.getDialogPane().getButtonTypes().setAll(okButton, cancelButton);

            ComboBox<String> cbActiveTypes = new ComboBox<>();
            List<String> items = activeTypes.stream().map(t -> t.roomTypeId() + " — " + t.typeName()).toList();
            cbActiveTypes.getItems().setAll(items);

            Optional<String> currentActiveItem = items.stream().filter(i -> i.startsWith(room.getRoomTypeId() + " — ")).findFirst();
            if (currentActiveItem.isPresent()) {
                cbActiveTypes.getSelectionModel().select(currentActiveItem.get());
            } else {
                cbActiveTypes.getSelectionModel().selectFirst();
            }
            cbActiveTypes.setMaxWidth(Double.MAX_VALUE);

            GridPane grid = formGrid();
            grid.add(fieldLabel("Loại phòng hoạt động"), 0, 0);
            grid.add(cbActiveTypes, 1, 0);
            typeDialog.getDialogPane().setContent(grid);
            ModalUtils.applyStylesheet(typeDialog.getDialogPane());
            typeDialog.getDialogPane().getStyleClass().add("app-alert-prompt");
            typeDialog.getDialogPane().setMinWidth(480);
            typeDialog.initStyle(javafx.stage.StageStyle.TRANSPARENT);
            typeDialog.setOnShown(e -> {
                if (typeDialog.getDialogPane().getScene() != null) {
                    typeDialog.getDialogPane().getScene().setFill(javafx.scene.paint.Color.TRANSPARENT);
                }
                for (ButtonType t : typeDialog.getDialogPane().getButtonTypes()) {
                    if (t.getButtonData() == ButtonBar.ButtonData.CANCEL_CLOSE) {
                        var n = typeDialog.getDialogPane().lookupButton(t);
                        if (n instanceof javafx.scene.control.Button b && !b.getStyleClass().contains("cancel-button")) {
                            b.getStyleClass().add("cancel-button");
                        }
                    }
                }
            });

            typeDialog.setResultConverter(btn -> btn == okButton ? cbActiveTypes.getValue() : null);
            Optional<String> result = typeDialog.showAndWait();
            if (result.isEmpty()) {
                return;
            }

            String selectedTypeId = idFromCombo(result.get());
            updated.setRoomTypeId(selectedTypeId);
        }

        updated.setIsActive(nextActive);
        try {
            roomService.saveRoom(updated, false);
            reloadAll();
            notifyDashboardChanged();
            ModalUtils.showInfo("Phòng", nextActive ? "Đã mở kinh doanh phòng." : "Đã ngừng kinh doanh phòng.");
        } catch (ServiceException ex) {
            ModalUtils.showError("Phòng", ex.getMessage());
        }
    }

    @FXML
    public void handleStartCleaningSelected(ActionEvent event) {
        List<Room> selected = selectedRooms();
        if (selected.isEmpty()) {
            ModalUtils.showError("Dọn phòng", "Chọn ít nhất một phòng cần dọn.");
            return;
        }
        int success = 0;
        List<String> errors = new ArrayList<>();
        for (Room room : selected) {
            try {
                roomService.startRoomCleaning(room.getRoomId());
                success++;
            } catch (ServiceException ex) {
                errors.add(displayRoom(room) + ": " + ex.getMessage());
            }
        }
        afterBatchRoomStatus("Dọn phòng", success, errors);
    }

    @FXML
    public void handleMarkReadySelected(ActionEvent event) {
        List<Room> selected = selectedRooms();
        if (selected.isEmpty()) {
            ModalUtils.showError("Dọn phòng", "Chọn ít nhất một phòng đang dọn.");
            return;
        }
        int success = 0;
        List<String> errors = new ArrayList<>();
        for (Room room : selected) {
            try {
                roomService.markRoomReady(room.getRoomId());
                success++;
            } catch (ServiceException ex) {
                errors.add(displayRoom(room) + ": " + ex.getMessage());
            }
        }
        afterBatchRoomStatus("Dọn phòng", success, errors);
    }

    @FXML
    public void handleNewRoomType(ActionEvent event) {
        IRoomTypeDAO.RoomTypeRow type = new IRoomTypeDAO.RoomTypeRow("", "", 1, true);
        showRoomTypeDialog(type, true).ifPresent(newType -> saveRoomType(newType, false));
    }

    @FXML
    public void handleEditRoomType(ActionEvent event) {
        IRoomTypeDAO.RoomTypeRow type = tableRoomTypes.getSelectionModel().getSelectedItem();
        if (type == null) {
            ModalUtils.showError("Loại phòng", "Chọn một loại phòng.");
            return;
        }
        showRoomTypeDialog(type, false).ifPresent(updated -> saveRoomType(updated, false));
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
        try {
            roomService.saveRoomType(updated.roomTypeId(), updated.typeName(), updated.maxOccupancy(), Boolean.TRUE.equals(updated.isActive()));
            if (Boolean.FALSE.equals(updated.isActive())) {
                for (Room room : fullRooms) {
                    if (updated.roomTypeId().equals(room.getRoomTypeId()) && !isReservedOrOccupied(room.getStatusRoom())) {
                        Room updatedRoom = copyRoom(room);
                        updatedRoom.setIsActive(false);
                        roomService.saveRoom(updatedRoom, false);
                    }
                }
            }
            reloadAll();
            notifyDashboardChanged();
            ModalUtils.showInfo("Loại phòng", Boolean.TRUE.equals(updated.isActive())
                    ? "Đã mở kinh doanh loại phòng."
                    : "Đã ngừng kinh doanh loại phòng.");
        } catch (ServiceException ex) {
            ModalUtils.showError("Loại phòng", ex.getMessage());
        }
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

    private Optional<Room> showRoomDialog(Room room, boolean isNew) {
        Dialog<Room> dialog = new Dialog<>();
        if (tableRooms.getScene() != null) dialog.initOwner(tableRooms.getScene().getWindow());
        dialog.setTitle(isNew ? "Thêm phòng" : "Sửa phòng");
        dialog.setHeaderText(isNew ? "Tạo phòng mới" : "Cập nhật phòng " + room.getRoomId());
        ButtonType saveType = new ButtonType("Lưu", ButtonBar.ButtonData.OK_DONE);
        ButtonType cancelType = new ButtonType("Hủy", ButtonBar.ButtonData.CANCEL_CLOSE);
        dialog.getDialogPane().getButtonTypes().setAll(saveType, cancelType);

        TextField txtId = new TextField(room.getRoomId() != null ? room.getRoomId() : "");
        txtId.setMaxWidth(Double.MAX_VALUE);
        txtId.setEditable(false);
        txtId.setPromptText("Tự động tạo khi lưu");

        TextField txtName = new TextField(roomNumberFromRoomName(room.getRoomName()));
        txtName.setPromptText("VD: 001");
        txtName.setMaxWidth(Double.MAX_VALUE);
        txtName.setTextFormatter(new TextFormatter<>(change ->
                change.getControlNewText().matches("\\d{0,4}") ? change : null));
        Label fixedRoomPrefix = new Label("Phòng");
        fixedRoomPrefix.setStyle("-fx-font-weight: 700; -fx-text-fill: #334155;");
        HBox roomNameBox = new HBox(8, fixedRoomPrefix, txtName);
        roomNameBox.setAlignment(Pos.CENTER_LEFT);
        roomNameBox.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(txtName, Priority.ALWAYS);
        Label roomNameError = validationLabel();
        VBox roomNameField = new VBox(4, roomNameBox, roomNameError);

        List<String> selectableTypes;
        if (isNew) {
            selectableTypes = allTypes.stream()
                    .filter(t -> Boolean.TRUE.equals(t.isActive()))
                    .map(t -> t.roomTypeId() + " — " + t.typeName())
                    .toList();
        } else {
            selectableTypes = typeItems();
        }

        ComboBox<String> cbType = new ComboBox<>(FXCollections.observableArrayList(selectableTypes));
        if (room.getRoomTypeId() != null) {
            cbType.getSelectionModel().select(typeItem(room.getRoomTypeId()));
        } else {
            cbType.getSelectionModel().selectFirst();
        }
        cbType.setMaxWidth(Double.MAX_VALUE);

        ComboBox<String> cbStatus = new ComboBox<>(FXCollections.observableArrayList(statusLabelsForEdit(room.getStatusRoom(), isNew)));
        cbStatus.getSelectionModel().select(labelStatus(room.getStatusRoom()));
        cbStatus.setMaxWidth(Double.MAX_VALUE);
        cbStatus.setDisable(!isNew);

        GridPane grid = formGrid();
        grid.add(fieldLabel("Mã phòng"), 0, 0); grid.add(txtId, 1, 0);
        grid.add(fieldLabel("Số phòng"), 0, 1); grid.add(roomNameField, 1, 1);
        grid.add(fieldLabel("Loại phòng"), 0, 2); grid.add(cbType, 1, 2);
        grid.add(fieldLabel("Trạng thái"), 0, 3); grid.add(cbStatus, 1, 3);
        dialog.getDialogPane().setContent(grid);
        ModalUtils.applyStylesheet(dialog.getDialogPane());
        dialog.getDialogPane().getStyleClass().add("app-alert-prompt");
        dialog.getDialogPane().setMinWidth(480);
        dialog.initStyle(javafx.stage.StageStyle.TRANSPARENT);
        dialog.setOnShown(e -> {
            if (dialog.getDialogPane().getScene() != null) {
                dialog.getDialogPane().getScene().setFill(javafx.scene.paint.Color.TRANSPARENT);
            }
            for (ButtonType t : dialog.getDialogPane().getButtonTypes()) {
                if (t.getButtonData() == ButtonBar.ButtonData.CANCEL_CLOSE) {
                    var n = dialog.getDialogPane().lookupButton(t);
                    if (n instanceof javafx.scene.control.Button b && !b.getStyleClass().contains("cancel-button")) {
                        b.getStyleClass().add("cancel-button");
                    }
                }
            }
        });
        Node saveButton = dialog.getDialogPane().lookupButton(saveType);
        if (saveButton != null) {
            saveButton.addEventFilter(ActionEvent.ACTION, e -> {
                String roomNumber = txtName.getText() == null ? "" : txtName.getText().trim();
                if (!roomNumber.matches("\\d{1,4}")) {
                    e.consume();
                    roomNameError.setText("Số phòng chỉ được nhập 1-4 chữ số.");
                    return;
                }
                if (Integer.parseInt(roomNumber) <= 0) {
                    e.consume();
                    roomNameError.setText("Số phòng phải lớn hơn 0.");
                    return;
                }
                roomNameError.setText("");
            });
        }

        dialog.setResultConverter(btn -> {
            if (btn != saveType) return null;
            Room updated = copyRoom(room);
            if (isNew) {
                updated.setRoomId(txtId.getText().trim());
            }
            updated.setRoomName("Phòng " + txtName.getText().trim());
            updated.setRoomTypeId(idFromCombo(cbType.getValue()));
            if (isNew) {
                updated.setStatusRoom(codeFromLabel(cbStatus.getValue()));
            }
            return updated;
        });
        return dialog.showAndWait();
    }

    private Optional<IRoomTypeDAO.RoomTypeRow> showRoomTypeDialog(IRoomTypeDAO.RoomTypeRow type, boolean isNew) {
        Dialog<IRoomTypeDAO.RoomTypeRow> dialog = new Dialog<>();
        if (tableRoomTypes.getScene() != null) dialog.initOwner(tableRoomTypes.getScene().getWindow());
        dialog.setTitle(isNew ? "Thêm loại phòng" : "Sửa loại phòng");
        dialog.setHeaderText(isNew ? "Tạo loại phòng mới" : "Cập nhật loại phòng " + type.roomTypeId());
        ButtonType saveType = new ButtonType("Lưu", ButtonBar.ButtonData.OK_DONE);
        ButtonType cancelType = new ButtonType("Hủy", ButtonBar.ButtonData.CANCEL_CLOSE);
        dialog.getDialogPane().getButtonTypes().setAll(saveType, cancelType);

        TextField txtId = new TextField(type.roomTypeId() != null ? type.roomTypeId() : "");
        txtId.setMaxWidth(Double.MAX_VALUE);
        txtId.setEditable(false);
        txtId.setPromptText("Tự động tạo khi lưu");

        TextField txtName = new TextField(type.typeName() != null ? type.typeName() : "");
        txtName.setMaxWidth(Double.MAX_VALUE);
        Spinner<Integer> spMax = new Spinner<>();
        spMax.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(1, 20, Math.max(1, type.maxOccupancy())));
        spMax.setEditable(true);
        spMax.setMaxWidth(Double.MAX_VALUE);
        spMax.getEditor().setTextFormatter(new TextFormatter<>(change ->
                change.getControlNewText().matches("\\d{0,2}") ? change : null));
        Label nameError = validationLabel();

        GridPane grid = formGrid();
        grid.add(fieldLabel("Mã loại phòng"), 0, 0); grid.add(txtId, 1, 0);
        grid.add(fieldLabel("Tên loại phòng"), 0, 1); grid.add(new VBox(4, txtName, nameError), 1, 1);
        grid.add(fieldLabel("Sức chứa tối đa"), 0, 2); grid.add(spMax, 1, 2);
        dialog.getDialogPane().setContent(grid);
        ModalUtils.applyStylesheet(dialog.getDialogPane());
        dialog.getDialogPane().getStyleClass().add("app-alert-prompt");
        dialog.getDialogPane().setMinWidth(480);
        dialog.initStyle(javafx.stage.StageStyle.TRANSPARENT);
        dialog.setOnShown(e -> {
            if (dialog.getDialogPane().getScene() != null) {
                dialog.getDialogPane().getScene().setFill(javafx.scene.paint.Color.TRANSPARENT);
            }
            for (ButtonType t : dialog.getDialogPane().getButtonTypes()) {
                if (t.getButtonData() == ButtonBar.ButtonData.CANCEL_CLOSE) {
                    var n = dialog.getDialogPane().lookupButton(t);
                    if (n instanceof javafx.scene.control.Button b && !b.getStyleClass().contains("cancel-button")) {
                        b.getStyleClass().add("cancel-button");
                    }
                }
            }
        });

        Node saveButton = dialog.getDialogPane().lookupButton(saveType);
        if (saveButton != null) {
            saveButton.addEventFilter(ActionEvent.ACTION, e -> {
                nameError.setText("");
                boolean invalid = false;
                if (txtName.getText() == null || txtName.getText().trim().isBlank()) {
                    nameError.setText("Nhập tên loại phòng.");
                    invalid = true;
                }
                commitSpinnerEditor(spMax);
                if (invalid) {
                    e.consume();
                    return;
                }
                try {
                    IRoomTypeDAO.RoomTypeRow updated = new IRoomTypeDAO.RoomTypeRow(
                            txtId.getText().trim(),
                            txtName.getText().trim(),
                            spMax.getValue(),
                            type.isActive());
                    roomService.saveRoomType(updated.roomTypeId(), updated.typeName(), updated.maxOccupancy(), Boolean.TRUE.equals(updated.isActive()));
                    reloadAll();
                    notifyDashboardChanged();
                    ModalUtils.showInfo("Loại phòng", creatingMessage(isNew));
                    e.consume();
                    dialog.close();
                } catch (ServiceException ex) {
                    e.consume();
                    ModalUtils.showError("Loại phòng", ex.getMessage());
                }
            });
        }

        dialog.setResultConverter(btn -> null);
        return dialog.showAndWait();
    }

    private Optional<RoomRate> showRateDialog(RoomRate existing) {
        Dialog<RoomRate> dialog = new Dialog<>();
        if (tableRates.getScene() != null) dialog.initOwner(tableRates.getScene().getWindow());
        boolean creating = existing == null;
        dialog.setTitle(creating ? "Thêm bảng giá" : "Sửa bảng giá");
        dialog.setHeaderText(creating ? "Tạo bảng giá phòng" : "Cập nhật bảng giá " + existing.getRateId());
        ButtonType saveType = new ButtonType("Lưu", ButtonBar.ButtonData.OK_DONE);
        ButtonType cancelType = new ButtonType("Hủy", ButtonBar.ButtonData.CANCEL_CLOSE);
        dialog.getDialogPane().getButtonTypes().setAll(saveType, cancelType);

        ComboBox<String> cbType = new ComboBox<>(FXCollections.observableArrayList(typeItems()));
        cbType.getSelectionModel().select(existing == null ? 0 : typeItems().indexOf(typeItem(existing.getRoomTypeId())));
        cbType.setMaxWidth(Double.MAX_VALUE);
        ComboBox<String> cbRental = new ComboBox<>(FXCollections.observableArrayList("Theo đêm", "Theo giờ"));
        cbRental.getSelectionModel().select(existing != null && Boolean.TRUE.equals(existing.getRentalType()) ? "Theo giờ" : "Theo đêm");
        cbRental.setMaxWidth(Double.MAX_VALUE);
        TextField txtPrice = new TextField(existing == null || existing.getBasePrice() == null ? "0" : existing.getBasePrice().toPlainString());
        txtPrice.setMaxWidth(Double.MAX_VALUE);
        txtPrice.setTextFormatter(new TextFormatter<>(change ->
                change.getControlNewText().matches("[0-9.,]{0,15}") ? change : null));
        DatePicker dpFrom = new DatePicker(existing == null || existing.getValidFrom() == null ? LocalDate.now() : existing.getValidFrom().toLocalDate());
        dpFrom.setMaxWidth(Double.MAX_VALUE);
        DatePicker dpTo = new DatePicker(existing == null || existing.getValidTo() == null ? null : existing.getValidTo().toLocalDate());
        dpTo.setMaxWidth(Double.MAX_VALUE);
        Label priceError = validationLabel();
        Label dateError = validationLabel();

        GridPane grid = formGrid();
        grid.add(fieldLabel("Loại phòng"), 0, 0); grid.add(cbType, 1, 0);
        grid.add(fieldLabel("Hình thức thuê"), 0, 1); grid.add(cbRental, 1, 1);
        grid.add(fieldLabel("Đơn giá"), 0, 2); grid.add(new VBox(4, txtPrice, priceError), 1, 2);
        grid.add(fieldLabel("Hiệu lực từ"), 0, 3); grid.add(dpFrom, 1, 3);
        grid.add(fieldLabel("Hiệu lực đến"), 0, 4); grid.add(new VBox(4, dpTo, dateError), 1, 4);
        dialog.getDialogPane().setContent(grid);
        ModalUtils.applyStylesheet(dialog.getDialogPane());
        dialog.getDialogPane().getStyleClass().add("app-alert-prompt");
        dialog.getDialogPane().setMinWidth(480);
        dialog.initStyle(javafx.stage.StageStyle.TRANSPARENT);
        dialog.setOnShown(e -> {
            if (dialog.getDialogPane().getScene() != null) {
                dialog.getDialogPane().getScene().setFill(javafx.scene.paint.Color.TRANSPARENT);
            }
            for (ButtonType t : dialog.getDialogPane().getButtonTypes()) {
                if (t.getButtonData() == ButtonBar.ButtonData.CANCEL_CLOSE) {
                    var n = dialog.getDialogPane().lookupButton(t);
                    if (n instanceof javafx.scene.control.Button b && !b.getStyleClass().contains("cancel-button")) {
                        b.getStyleClass().add("cancel-button");
                    }
                }
            }
        });

        Node rateSaveButton = dialog.getDialogPane().lookupButton(saveType);
        if (rateSaveButton != null) {
            rateSaveButton.addEventFilter(ActionEvent.ACTION, e -> {
                priceError.setText("");
                dateError.setText("");
                boolean invalid = false;
                try {
                    if (parseMoney(txtPrice.getText()).signum() <= 0) {
                        priceError.setText("Đơn giá phải lớn hơn 0.");
                        invalid = true;
                    }
                } catch (RuntimeException ex) {
                    priceError.setText("Đơn giá không hợp lệ.");
                    invalid = true;
                }
                if (dpFrom.getValue() == null) {
                    dateError.setText("Chọn ngày hiệu lực từ.");
                    invalid = true;
                } else if (dpTo.getValue() != null && !dpTo.getValue().isAfter(dpFrom.getValue())) {
                    dateError.setText("Ngày hiệu lực đến phải sau ngày hiệu lực từ.");
                    invalid = true;
                }
                if (invalid) {
                    e.consume();
                    return;
                }
                try {
                    RoomRate rate = existing == null ? new RoomRate() : copyRate(existing);
                    rate.setRoomTypeId(idFromCombo(cbType.getValue()));
                    rate.setRentalType("Theo giờ".equals(cbRental.getValue()));
                    rate.setBasePrice(parseMoney(txtPrice.getText()));
                    rate.setValidFrom(dpFrom.getValue() == null ? null : dpFrom.getValue().atStartOfDay());
                    rate.setValidTo(dpTo.getValue() == null ? null : dpTo.getValue().atTime(23, 59, 59));
                    roomService.saveRoomRate(rate, creating);
                    reloadAll();
                    notifyDashboardChanged();
                    ModalUtils.showInfo("Bảng giá phòng", creating ? "Đã thêm bảng giá phòng." : "Đã cập nhật bảng giá phòng.");
                    e.consume();
                    dialog.close();
                } catch (ServiceException ex) {
                    e.consume();
                    ModalUtils.showError("Bảng giá phòng", ex.getMessage());
                }
            });
        }

        dialog.setResultConverter(btn -> null);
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
            notifyDashboardChanged();
            ModalUtils.showInfo("Loại phòng", "Đã lưu loại phòng.");
        } catch (ServiceException ex) {
            ModalUtils.showError("Loại phòng", ex.getMessage());
        }
    }

    private void saveRate(RoomRate rate, boolean isNew) {
        try {
            roomService.saveRoomRate(rate, isNew);
            reloadAll();
            notifyDashboardChanged();
            ModalUtils.showInfo("Bảng giá phòng", isNew ? "Đã thêm bảng giá phòng." : "Đã cập nhật bảng giá phòng.");
        } catch (ServiceException ex) {
            ModalUtils.showError("Bảng giá phòng", ex.getMessage());
        }
    }

    private void notifyDashboardChanged() {
        MainShellController shell = MainShellController.getInstance();
        if (shell != null) {
            shell.refreshDashboardHome();
        }
    }

    private List<Room> selectedRooms() {
        return new ArrayList<>(tableRooms.getSelectionModel().getSelectedItems());
    }

    private void afterBatchRoomStatus(String title, int success, List<String> errors) {
        reloadAll();
        notifyDashboardChanged();
        if (errors.isEmpty()) {
            ModalUtils.showInfo(title, "Đã cập nhật " + success + " phòng.");
            return;
        }
        String detail = String.join("\n", errors.subList(0, Math.min(errors.size(), 5)));
        if (errors.size() > 5) {
            detail += "\n...";
        }
        ModalUtils.showWarning(null, title, "Đã cập nhật " + success + " phòng, " + errors.size() + " phòng không hợp lệ.", detail, null);
    }

    private String creatingMessage(boolean creating) {
        return creating ? "Đã thêm loại phòng." : "Đã cập nhật loại phòng.";
    }

    private GridPane formGrid() {
        GridPane grid = new GridPane();
        grid.setHgap(14);
        grid.setVgap(14);
        grid.getStyleClass().add("guest-form-grid");
        grid.setStyle("-fx-padding: 20; -fx-background-color: white;");

        javafx.scene.layout.ColumnConstraints col1 = new javafx.scene.layout.ColumnConstraints();
        col1.setMinWidth(150);
        col1.setPrefWidth(150);
        javafx.scene.layout.ColumnConstraints col2 = new javafx.scene.layout.ColumnConstraints();
        col2.setHgrow(javafx.scene.layout.Priority.ALWAYS);
        grid.getColumnConstraints().addAll(col1, col2);
        return grid;
    }

    private Label fieldLabel(String text) {
        Label label = new Label(text);
        label.setStyle("-fx-font-weight: 700; -fx-text-fill: #334155; -fx-min-width: 150;");
        return label;
    }

    private Label validationLabel() {
        Label label = new Label();
        label.setStyle("-fx-text-fill: #dc2626; -fx-font-size: 12px; -fx-font-weight: 700;");
        label.setWrapText(true);
        return label;
    }

    private void commitSpinnerEditor(Spinner<Integer> spinner) {
        String raw = spinner.getEditor().getText();
        int min = ((SpinnerValueFactory.IntegerSpinnerValueFactory) spinner.getValueFactory()).getMin();
        int max = ((SpinnerValueFactory.IntegerSpinnerValueFactory) spinner.getValueFactory()).getMax();
        int value;
        try {
            value = raw == null || raw.isBlank() ? min : Integer.parseInt(raw.trim());
        } catch (NumberFormatException ex) {
            value = min;
        }
        value = Math.max(min, Math.min(max, value));
        spinner.getValueFactory().setValue(value);
        spinner.getEditor().setText(String.valueOf(value));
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
            case "Dirty" -> "Bẩn/chờ dọn";
            case "Cleaning" -> "Đang dọn";
            case "Maintenance" -> "Bảo trì";
            default -> code;
        };
    }

    private static String codeFromLabel(String label) {
        if (label == null) return null;
        return switch (label) {
            case "Trống" -> "Vacant";
            case "Bẩn/chờ dọn" -> "Dirty";
            case "Đang dọn" -> "Cleaning";
            case "Bảo trì" -> "Maintenance";
            default -> label;
        };
    }

    private List<String> statusLabelsForEdit(String currentStatus, boolean isNew) {
        List<String> labels = new ArrayList<>();
        if (isNew) {
            labels.add(labelStatus("Vacant"));
        } else {
            labels.add(labelStatus(currentStatus));
        }
        return labels;
    }

    private static String displayRoom(Room room) {
        if (room == null) {
            return "Phòng";
        }
        return room.getRoomName() != null && !room.getRoomName().isBlank()
                ? room.getRoomName()
                : room.getRoomId();
    }

    private BigDecimal parseMoney(String value) {
        String raw = value == null ? "0" : value.trim().replace(".", "").replace(",", "");
        return new BigDecimal(raw.isBlank() ? "0" : raw);
    }

    private static String formatDateTime(LocalDateTime value) {
        return value == null ? "" : value.format(DATE_TIME);
    }

    private static String roomNumberFromRoomName(String roomName) {
        if (roomName == null || roomName.isBlank()) {
            return "";
        }
        String value = roomName.trim();
        if (value.regionMatches(true, 0, "Phòng", 0, "Phòng".length())) {
            value = value.substring("Phòng".length()).trim();
        }
        return value.replaceAll("\\D+", "");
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

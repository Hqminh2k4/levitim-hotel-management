package com.levitim.controller.admin;

import com.levitim.dao.interfaces.IRoomTypeDAO;
import com.levitim.entities.Room;
import com.levitim.entities.RoomAsset;
import com.levitim.entities.SurchargePolicy;
import com.levitim.services.ServiceException;
import com.levitim.services.impl.AdministrationService;
import com.levitim.utils.AdminUiGuard;
import com.levitim.utils.ModalUtils;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.TextFormatter;
import javafx.scene.layout.HBox;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.geometry.Pos;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

public class SurchargeHubController {

    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final NumberFormat MONEY = NumberFormat.getNumberInstance(java.util.Locale.forLanguageTag("vi-VN"));

    @FXML
    private StackPane rootStack;
    @FXML
    private TableView<SurchargePolicy> tblPolicy;
    @FXML
    private TableColumn<SurchargePolicy, String> colPolId;
    @FXML
    private TableColumn<SurchargePolicy, String> colPolRt;
    @FXML
    private TableColumn<SurchargePolicy, String> colPolType;
    @FXML
    private TableColumn<SurchargePolicy, String> colPolTimeFrom;
    @FXML
    private TableColumn<SurchargePolicy, String> colPolTimeTo;
    @FXML
    private TableColumn<SurchargePolicy, Number> colPolMinSafe;
    @FXML
    private TableColumn<SurchargePolicy, BigDecimal> colPolPct;
    @FXML
    private TableColumn<SurchargePolicy, String> colPolValidFrom;
    @FXML
    private TableColumn<SurchargePolicy, String> colPolValidTo;
    @FXML
    private Button btnPolNew;
    @FXML
    private Button btnPolEdit;
    @FXML
    private Button btnPolToggle;

    @FXML
    private TableView<RoomAsset> tblAsset;
    @FXML
    private TableColumn<RoomAsset, String> colAstId;
    @FXML
    private TableColumn<RoomAsset, String> colAstName;
    @FXML
    private TableColumn<RoomAsset, String> colAstDesc;
    @FXML
    private TableColumn<RoomAsset, BigDecimal> colAstPrice;
    @FXML
    private TableColumn<RoomAsset, String> colAstRoom;
    @FXML
    private TableColumn<RoomAsset, Number> colAstRoomCount;
    @FXML
    private TableColumn<RoomAsset, Number> colAstTotalAmount;
    @FXML
    private TableColumn<RoomAsset, String> colAstCond;
    @FXML
    private TableColumn<RoomAsset, String> colAstActive;
    @FXML
    private TableColumn<RoomAsset, Void> colAstAction;
    @FXML
    private Button btnAstNew;
    @FXML
    private Button btnAstEdit;
    @FXML
    private Button btnAstToggle;

    private final AdministrationService admin = new AdministrationService();

    @FXML
    public void initialize() {
        colPolId.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getPolicyId()));
        colPolRt.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getRoomTypeId()));
        colPolType.setCellValueFactory(c -> new SimpleStringProperty(toSurchargeTypeVi(c.getValue().getSurchargeType())));
        colPolTimeFrom.setCellValueFactory(c -> new SimpleStringProperty(formatTime(c.getValue().getTimeFrom())));
        colPolTimeTo.setCellValueFactory(c -> new SimpleStringProperty(formatTime(c.getValue().getTimeTo())));
        colPolMinSafe.setCellValueFactory(c -> new SimpleIntegerProperty(c.getValue().getMinSafeTime() == null ? 0 : c.getValue().getMinSafeTime()));
        colPolPct.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getPenaltyPercent()));
        colPolValidFrom.setCellValueFactory(c -> new SimpleStringProperty(formatDateTime(c.getValue().getValidFrom())));
        colPolValidTo.setCellValueFactory(c -> new SimpleStringProperty(formatDateTime(c.getValue().getValidTo())));
        tblPolicy.setColumnResizePolicy(TableView.UNCONSTRAINED_RESIZE_POLICY);

        colAstId.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getAssetId()));
        colAstName.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getAssetName()));
        colAstDesc.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getDescriptionText()));
        colAstPrice.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getCompensationPrice()));
        if (colAstRoom != null) {
            colAstRoom.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getRoomId()));
        }
        colAstRoomCount.setCellValueFactory(c -> new SimpleIntegerProperty(c.getValue().getRoomCount() == null ? 0 : c.getValue().getRoomCount()));
        colAstTotalAmount.setCellValueFactory(c -> new SimpleIntegerProperty(c.getValue().getAmount() == null ? 0 : c.getValue().getAmount()));
        colAstCond.setCellValueFactory(c -> new SimpleStringProperty(toConditionVi(c.getValue().getConditionStatus())));
        colAstActive.setCellValueFactory(c -> new SimpleStringProperty(Boolean.TRUE.equals(c.getValue().getIsActive()) ? "Đang sử dụng" : "Ngừng sử dụng"));
        configureAssetActionColumn();
        tblAsset.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

        applyRights();
        refreshPolicies();
        refreshAssets();
    }

    private void applyRights() {
        boolean editable = AdminUiGuard.isAdmin();
        btnPolNew.setDisable(!editable);
        btnPolEdit.setDisable(!editable);
        btnPolToggle.setDisable(!editable);
        btnAstNew.setDisable(!editable);
        btnAstEdit.setDisable(!editable);
        btnAstToggle.setDisable(!editable);
    }

    @FXML
    public void refreshPolicies() {
        try {
            tblPolicy.setItems(FXCollections.observableArrayList(admin.listSurchargePolicies()));
            if (!tblPolicy.getItems().isEmpty() && tblPolicy.getSelectionModel().getSelectedItem() == null) {
                tblPolicy.getSelectionModel().selectFirst();
            }
        } catch (ServiceException ex) {
            ModalUtils.showError("Phụ thu thời gian", ex.getMessage());
        }
    }

    @FXML
    public void refreshAssets() {
        try {
            tblAsset.setItems(FXCollections.observableArrayList(admin.listRoomAssets()));
            if (!tblAsset.getItems().isEmpty() && tblAsset.getSelectionModel().getSelectedItem() == null) {
                tblAsset.getSelectionModel().selectFirst();
            }
        } catch (ServiceException ex) {
            ModalUtils.showError("Tài sản phòng", ex.getMessage());
        }
    }

    @FXML
    private void onPolicyNew() {
        if (!AdminUiGuard.isAdmin()) {
            return;
        }
        showPolicyDialog(null).ifPresent(policy -> savePolicy(policy, true));
    }

    @FXML
    private void onPolicyEdit() {
        if (!AdminUiGuard.isAdmin()) {
            return;
        }
        SurchargePolicy selected = tblPolicy.getSelectionModel().getSelectedItem();
        if (selected == null) {
            ModalUtils.showError("Phụ thu", "Chọn một chính sách.");
            return;
        }
        showPolicyDialog(selected).ifPresent(policy -> savePolicy(policy, false));
    }

    @FXML
    private void onPolicyToggle() {
        if (!AdminUiGuard.isAdmin()) {
            return;
        }
        SurchargePolicy selected = tblPolicy.getSelectionModel().getSelectedItem();
        if (selected == null) {
            ModalUtils.showError("Phụ thu", "Chọn một chính sách.");
            return;
        }
        SurchargePolicy updated = copyPolicy(selected);
        boolean active = selected.getValidTo() == null || !selected.getValidTo().isBefore(LocalDateTime.now());
        if (active) {
            if (!ModalUtils.showConfirmation("Phụ thu", "Ngưng hiệu lực chính sách " + selected.getPolicyId() + "?")) {
                return;
            }
            updated.setValidTo(LocalDateTime.now().minusMinutes(1));
        } else {
            if (!ModalUtils.showConfirmation("Phụ thu", "Mở lại chính sách " + selected.getPolicyId() + " thêm 30 ngày?")) {
                return;
            }
            updated.setValidTo(LocalDateTime.now().plusDays(30).with(LocalTime.of(23, 59)));
        }
        savePolicy(updated, false);
    }

    @FXML
    private void onAssetNew() {
        if (!AdminUiGuard.isAdmin()) {
            return;
        }
        showAssetDialog(null).ifPresent(asset -> saveAsset(asset, true));
    }

    @FXML
    private void onAssetEdit() {
        if (!AdminUiGuard.isAdmin()) {
            return;
        }
        RoomAsset selected = tblAsset.getSelectionModel().getSelectedItem();
        if (selected == null) {
            ModalUtils.showError("Tài sản", "Chọn một tài sản.");
            return;
        }
        showAssetDialog(selected).ifPresent(asset -> saveAsset(asset, false));
    }

    @FXML
    private void onAssetToggle() {
        if (!AdminUiGuard.isAdmin()) {
            return;
        }
        RoomAsset selected = tblAsset.getSelectionModel().getSelectedItem();
        if (selected == null) {
            ModalUtils.showError("Tài sản", "Chọn một tài sản.");
            return;
        }
        RoomAsset updated = copyAsset(selected);
        Map<String, Integer> currentAssignments = new LinkedHashMap<>();
        try {
            for (RoomAsset detail : admin.listRoomAssetDetails(selected.getAssetId())) {
                if (detail.getRoomId() != null && detail.getAmount() != null && detail.getAmount() > 0) {
                    currentAssignments.put(detail.getRoomId(), detail.getAmount());
                }
            }
        } catch (ServiceException ex) {
            ModalUtils.showError("Tài sản", ex.getMessage());
            return;
        }
        updated.setRoomAssignments(currentAssignments);
        boolean nextActive = !Boolean.TRUE.equals(selected.getIsActive());
        String action = nextActive ? "mở" : "khóa";
        if (!ModalUtils.showConfirmation("Tài sản", "Bạn muốn " + action + " tài sản " + selected.getAssetName() + "?")) {
            return;
        }
        updated.setIsActive(nextActive);
        saveAsset(updated, false);
    }

    private void savePolicy(SurchargePolicy policy, boolean isNew) {
        try {
            admin.saveSurchargePolicy(policy, isNew);
            refreshPolicies();
            ModalUtils.showInfo("Phụ thu thời gian", isNew ? "Đã thêm chính sách phụ thu." : "Đã cập nhật chính sách phụ thu.");
        } catch (ServiceException ex) {
            ModalUtils.showError("Phụ thu", ex.getMessage());
        }
    }

    private void saveAsset(RoomAsset asset, boolean isNew) {
        try {
            admin.saveRoomAsset(asset, isNew);
            refreshAssets();
            ModalUtils.showInfo("Tài sản", isNew ? "Đã thêm tài sản phụ thu." : "Đã cập nhật tài sản phụ thu.");
        } catch (ServiceException ex) {
            ModalUtils.showError("Tài sản", ex.getMessage());
        }
    }

    private void configureAssetActionColumn() {
        colAstAction.setCellFactory(col -> new TableCell<>() {
            private final Button btn = new Button("Chi tiết");

            {
                btn.getStyleClass().add("guest-toolbar-btn-indigo");
                btn.setStyle("-fx-padding: 6 12;");
                btn.setOnAction(e -> {
                    RoomAsset asset = getTableView().getItems().get(getIndex());
                    showAssetRoomDetails(asset);
                });
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : btn);
            }
        });
    }

    private void showAssetRoomDetails(RoomAsset asset) {
        if (asset == null) {
            return;
        }
        List<RoomAsset> details;
        try {
            details = admin.listRoomAssetDetails(asset.getAssetId());
        } catch (ServiceException ex) {
            ModalUtils.showError("Tài sản phòng", ex.getMessage());
            return;
        }
        StackPane overlay = new StackPane();
        overlay.setStyle("-fx-background-color: rgba(15, 23, 42, 0.42);");
        overlay.setAlignment(Pos.CENTER);
        overlay.setPickOnBounds(true);

        VBox card = new VBox(14);
        card.setMaxWidth(760);
        card.setMaxHeight(560);
        card.setStyle("""
                -fx-background-color: #ffffff;
                -fx-background-radius: 16;
                -fx-border-color: #c7d2fe;
                -fx-border-radius: 16;
                -fx-padding: 20;
                -fx-effect: dropshadow(gaussian, rgba(15, 23, 42, 0.22), 24, 0.18, 0, 10);
                """);

        Label title = new Label("Chi tiết tài sản theo phòng");
        title.setStyle("-fx-font-size: 20px; -fx-font-weight: 900; -fx-text-fill: #312e81;");
        Label subtitle = new Label(asset.getAssetId() + " • " + safe(asset.getAssetName()) + " • " + MONEY.format(asset.getCompensationPrice()) + "đ");
        subtitle.setStyle("-fx-font-size: 12px; -fx-font-weight: 800; -fx-text-fill: #64748b;");

        Button close = new Button("Đóng");
        close.getStyleClass().add("guest-toolbar-btn-slate");
        close.setStyle("-fx-padding: 8 16;");
        close.setOnAction(e -> rootStack.getChildren().remove(overlay));

        HBox header = new HBox(12, new VBox(2, title, subtitle), new Region(), close);
        header.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(header.getChildren().get(1), Priority.ALWAYS);

        HBox summary = new HBox(10,
                summaryChip("Số phòng", String.valueOf(asset.getRoomCount() == null ? details.size() : asset.getRoomCount())),
                summaryChip("Tổng số lượng", String.valueOf(asset.getAmount() == null ? details.stream().mapToInt(a -> a.getAmount() == null ? 0 : a.getAmount()).sum() : asset.getAmount())),
                summaryChip("Tình trạng", toConditionVi(asset.getConditionStatus()))
        );
        summary.setAlignment(Pos.CENTER_LEFT);

        TableView<RoomAsset> table = new TableView<>(FXCollections.observableArrayList(details));
        table.getStyleClass().add("guest-master-table");
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        table.setMinHeight(260);
        table.setPrefHeight(360);

        TableColumn<RoomAsset, String> roomId = new TableColumn<>("Mã phòng");
        roomId.setCellValueFactory(c -> new SimpleStringProperty(safe(c.getValue().getRoomId())));
        roomId.setPrefWidth(130);
        TableColumn<RoomAsset, String> roomName = new TableColumn<>("Tên phòng");
        roomName.setCellValueFactory(c -> new SimpleStringProperty(safe(c.getValue().getRoomName())));
        roomName.setPrefWidth(260);
        TableColumn<RoomAsset, Number> amount = new TableColumn<>("Số lượng");
        amount.setCellValueFactory(c -> new SimpleIntegerProperty(c.getValue().getAmount() == null ? 0 : c.getValue().getAmount()));
        amount.setPrefWidth(120);
        table.getColumns().setAll(roomId, roomName, amount);

        if (details.isEmpty()) {
            table.setPlaceholder(new Label("Tài sản này chưa được khai báo cho phòng nào."));
        }

        card.getChildren().addAll(header, summary, table);
        VBox.setVgrow(table, Priority.ALWAYS);
        overlay.getChildren().add(card);
        rootStack.getChildren().add(overlay);
    }

    private Label summaryChip(String label, String value) {
        Label chip = new Label(label + ": " + value);
        chip.setStyle("""
                -fx-background-color: #eef2ff;
                -fx-background-radius: 999;
                -fx-padding: 7 12;
                -fx-text-fill: #3730a3;
                -fx-font-weight: 900;
                -fx-font-size: 12px;
                """);
        return chip;
    }

    private Optional<SurchargePolicy> showPolicyDialog(SurchargePolicy existing) {
        Dialog<SurchargePolicy> dialog = new Dialog<>();
        if (tblPolicy != null && tblPolicy.getScene() != null) {
            dialog.initOwner(tblPolicy.getScene().getWindow());
        }
        boolean creating = existing == null;
        dialog.setTitle(creating ? "Thêm phụ thu thời gian" : "Sửa phụ thu thời gian");
        dialog.setHeaderText(creating ? "Tạo chính sách phụ thu" : "Cập nhật chính sách " + existing.getPolicyId());
        ButtonType saveType = new ButtonType("Lưu", ButtonBar.ButtonData.OK_DONE);
        ButtonType cancelType = new ButtonType("Hủy", ButtonBar.ButtonData.CANCEL_CLOSE);
        dialog.getDialogPane().getButtonTypes().setAll(saveType, cancelType);

        TextField txtId = new TextField(existing == null ? "" : existing.getPolicyId());
        txtId.setEditable(false);
        txtId.setPromptText("Tự động tạo khi lưu");
        ComboBox<IRoomTypeDAO.RoomTypeRow> cbRoomType = new ComboBox<>(FXCollections.observableArrayList(loadRoomTypes()));
        configureRoomTypeCombo(cbRoomType);
        selectRoomType(cbRoomType, existing == null ? null : existing.getRoomTypeId());
        ComboBox<String> cbType = new ComboBox<>(FXCollections.observableArrayList("Vào sớm", "Trả trễ theo đêm", "Trả trễ theo giờ"));
        cbType.getSelectionModel().select(toSurchargeTypeVi(existing == null ? null : existing.getSurchargeType()));
        LocalTime fromTime = existing == null || existing.getTimeFrom() == null ? LocalTime.of(0, 0) : existing.getTimeFrom();
        LocalTime toTime = existing == null || existing.getTimeTo() == null ? LocalTime.of(0, 0) : existing.getTimeTo();
        TextField txtFromHour = boundedTimeField(fromTime.getHour());
        TextField txtFromMinute = boundedTimeField(fromTime.getMinute());
        TextField txtToHour = boundedTimeField(toTime.getHour());
        TextField txtToMinute = boundedTimeField(toTime.getMinute());
        HBox fromBox = new HBox(8, txtFromHour, new Label("giờ"), txtFromMinute, new Label("phút"));
        fromBox.setAlignment(Pos.CENTER_LEFT);
        HBox toBox = new HBox(8, txtToHour, new Label("giờ"), txtToMinute, new Label("phút"));
        toBox.setAlignment(Pos.CENTER_LEFT);
        Label lblFromTime = fieldLabel("Giờ bắt đầu");
        Label lblToTime = fieldLabel("Giờ kết thúc");
        TextField txtMinSafe = new TextField(existing == null || existing.getMinSafeTime() == null ? "" : existing.getMinSafeTime().toString());
        txtMinSafe.setTextFormatter(new TextFormatter<>(change ->
                change.getControlNewText().matches("\\d{0,4}") ? change : null));
        TextField txtPenalty = new TextField(existing == null || existing.getPenaltyPercent() == null ? "50" : existing.getPenaltyPercent().toPlainString());
        txtPenalty.setTextFormatter(new TextFormatter<>(change ->
                change.getControlNewText().matches("[0-9.,]{0,6}") ? change : null));
        DatePicker dpFrom = new DatePicker(existing == null || existing.getValidFrom() == null ? LocalDate.now() : existing.getValidFrom().toLocalDate());
        DatePicker dpTo = new DatePicker(existing == null || existing.getValidTo() == null ? null : existing.getValidTo().toLocalDate());
        Label timeError = validationLabel();
        Label minSafeError = validationLabel();
        Label penaltyError = validationLabel();
        Label dateError = validationLabel();
        Runnable syncMinSafe = () -> {
            boolean early = "Vào sớm".equals(cbType.getSelectionModel().getSelectedItem());
            boolean late = cbType.getSelectionModel().getSelectedItem() != null
                    && cbType.getSelectionModel().getSelectedItem().startsWith("Trả trễ");
            lblFromTime.setVisible(!late);
            lblFromTime.setManaged(!late);
            fromBox.setVisible(!late);
            fromBox.setManaged(!late);
            lblToTime.setVisible(!late);
            lblToTime.setManaged(!late);
            toBox.setVisible(!late);
            toBox.setManaged(!late);
            timeError.setVisible(!late);
            timeError.setManaged(!late);
            txtMinSafe.setDisable(early);
            if (early) {
                txtMinSafe.setText("");
                minSafeError.setText("");
            }
        };
        cbType.valueProperty().addListener((obs, old, value) -> syncMinSafe.run());
        syncMinSafe.run();

        txtId.setMaxWidth(Double.MAX_VALUE);
        cbRoomType.setMaxWidth(Double.MAX_VALUE);
        cbType.setMaxWidth(Double.MAX_VALUE);
        txtMinSafe.setMaxWidth(Double.MAX_VALUE);
        txtPenalty.setMaxWidth(Double.MAX_VALUE);
        dpFrom.setMaxWidth(Double.MAX_VALUE);
        dpTo.setMaxWidth(Double.MAX_VALUE);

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

        grid.add(fieldLabel("Mã chính sách"), 0, 0);
        grid.add(txtId, 1, 0);
        grid.add(fieldLabel("Loại phòng"), 0, 1);
        grid.add(cbRoomType, 1, 1);
        grid.add(fieldLabel("Loại phụ thu"), 0, 2);
        grid.add(cbType, 1, 2);
        grid.add(lblFromTime, 0, 3);
        grid.add(fromBox, 1, 3);
        grid.add(lblToTime, 0, 4);
        grid.add(new VBox(4, toBox, timeError), 1, 4);
        grid.add(fieldLabel("Thời gian miễn phí (phút)"), 0, 5);
        grid.add(new VBox(4, txtMinSafe, minSafeError), 1, 5);
        grid.add(fieldLabel("Tỷ lệ phụ thu (%)"), 0, 6);
        grid.add(new VBox(4, txtPenalty, penaltyError), 1, 6);
        grid.add(fieldLabel("Ngày bắt đầu"), 0, 7);
        grid.add(dpFrom, 1, 7);
        grid.add(fieldLabel("Ngày kết thúc"), 0, 8);
        grid.add(new VBox(4, dpTo, dateError), 1, 8);
        dialog.getDialogPane().setContent(grid);
        ModalUtils.applyStylesheet(dialog.getDialogPane());
        dialog.getDialogPane().getStyleClass().add("app-alert-prompt");
        dialog.getDialogPane().setMinWidth(520);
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

        var saveButton = dialog.getDialogPane().lookupButton(saveType);
        if (saveButton != null) {
            saveButton.addEventFilter(javafx.event.ActionEvent.ACTION, e -> {
                timeError.setText("");
                minSafeError.setText("");
                penaltyError.setText("");
                dateError.setText("");
                boolean invalid = false;
                boolean late = cbType.getSelectionModel().getSelectedItem() != null
                        && cbType.getSelectionModel().getSelectedItem().startsWith("Trả trễ");
                if (!late && (!validTimePart(txtFromHour, 23) || !validTimePart(txtToHour, 23)
                        || !validTimePart(txtFromMinute, 59) || !validTimePart(txtToMinute, 59))) {
                    timeError.setText("Giờ phải từ 0-23, phút phải từ 0-59.");
                    invalid = true;
                }
                boolean early = "Vào sớm".equals(cbType.getSelectionModel().getSelectedItem());
                if (!early && (txtMinSafe.getText() == null || txtMinSafe.getText().isBlank())) {
                    minSafeError.setText("Nhập thời gian miễn phí.");
                    invalid = true;
                }
                try {
                    BigDecimal pct = parseBd(txtPenalty.getText(), "tỷ lệ phụ thu");
                    if (pct.signum() <= 0 || pct.compareTo(BigDecimal.valueOf(100)) > 0) {
                        penaltyError.setText("Tỷ lệ phụ thu phải trong khoảng 0-100%.");
                        invalid = true;
                    }
                } catch (ServiceException ex) {
                    penaltyError.setText("Tỷ lệ phụ thu không hợp lệ.");
                    invalid = true;
                }
                if (dpFrom.getValue() == null) {
                    dateError.setText("Chọn ngày bắt đầu.");
                    invalid = true;
                } else if (dpTo.getValue() != null && !dpTo.getValue().isAfter(dpFrom.getValue())) {
                    dateError.setText("Ngày kết thúc phải sau ngày bắt đầu.");
                    invalid = true;
                }
                if (invalid) {
                    e.consume();
                    return;
                }
                try {
                    SurchargePolicy policy = existing == null ? new SurchargePolicy() : copyPolicy(existing);
                    IRoomTypeDAO.RoomTypeRow roomType = cbRoomType.getSelectionModel().getSelectedItem();
                    policy.setRoomTypeId(roomType == null ? "" : roomType.roomTypeId());
                    policy.setSurchargeType(toSurchargeTypeCode(cbType.getSelectionModel().getSelectedItem()));
                    boolean latePolicy = cbType.getSelectionModel().getSelectedItem() != null
                            && cbType.getSelectionModel().getSelectedItem().startsWith("Trả trễ");
                    policy.setTimeFrom(latePolicy ? null : LocalTime.of(Integer.parseInt(txtFromHour.getText()), Integer.parseInt(txtFromMinute.getText())));
                    policy.setTimeTo(latePolicy ? null : LocalTime.of(Integer.parseInt(txtToHour.getText()), Integer.parseInt(txtToMinute.getText())));
                    policy.setMinSafeTime(txtMinSafe.isDisable() ? null : parseIntOpt(txtMinSafe.getText()));
                    policy.setPenaltyPercent(parseBd(txtPenalty.getText(), "penaltyPercent"));
                    policy.setValidFrom(dpFrom.getValue() == null ? null : dpFrom.getValue().atStartOfDay());
                    policy.setValidTo(dpTo.getValue() == null ? null : LocalDateTime.of(dpTo.getValue(), LocalTime.of(23, 59, 59)));
                    admin.saveSurchargePolicy(policy, creating);
                    refreshPolicies();
                    ModalUtils.showInfo("Phụ thu thời gian", creating ? "Đã thêm chính sách phụ thu." : "Đã cập nhật chính sách phụ thu.");
                    e.consume();
                    dialog.close();
                } catch (ServiceException ex) {
                    e.consume();
                    ModalUtils.showError("Phụ thu thời gian", ex.getMessage());
                }
            });
        }

        dialog.setResultConverter(btn -> null);
        return dialog.showAndWait();
    }

    private Optional<RoomAsset> showAssetDialog(RoomAsset existing) {
        Dialog<RoomAsset> dialog = new Dialog<>();
        if (tblAsset != null && tblAsset.getScene() != null) {
            dialog.initOwner(tblAsset.getScene().getWindow());
        }
        boolean creating = existing == null;
        dialog.setTitle(creating ? "Thêm tài sản" : "Sửa tài sản");
        dialog.setHeaderText(creating ? "Tạo tài sản phụ thu" : "Cập nhật tài sản " + existing.getAssetId());
        ButtonType saveType = new ButtonType("Lưu", ButtonBar.ButtonData.OK_DONE);
        ButtonType cancelType = new ButtonType("Hủy", ButtonBar.ButtonData.CANCEL_CLOSE);
        dialog.getDialogPane().getButtonTypes().setAll(saveType, cancelType);

        TextField txtId = new TextField(existing == null ? "" : existing.getAssetId());
        txtId.setEditable(false);
        txtId.setPromptText("Tự động tạo khi lưu");
        TextField txtName = new TextField(existing == null ? "" : existing.getAssetName());
        TextArea txtDesc = new TextArea(existing == null ? "" : existing.getDescriptionText());
        txtDesc.setPrefRowCount(3);
        TextField txtPrice = new TextField(existing == null || existing.getCompensationPrice() == null ? "0" : existing.getCompensationPrice().toPlainString());
        ComboBox<String> cbCondition = new ComboBox<>(FXCollections.observableArrayList("Tốt", "Hư hỏng", "Thất lạc"));
        cbCondition.getSelectionModel().select(toConditionVi(existing == null ? null : existing.getConditionStatus()));
        Map<String, Integer> existingAmounts = new LinkedHashMap<>();
        if (existing != null && existing.getAssetId() != null) {
            try {
                for (RoomAsset detail : admin.listRoomAssetDetails(existing.getAssetId())) {
                    if (detail.getRoomId() != null && detail.getAmount() != null) {
                        existingAmounts.put(detail.getRoomId(), detail.getAmount());
                    }
                }
            } catch (ServiceException ex) {
                ModalUtils.showError("Tài sản phòng", ex.getMessage());
            }
        }
        VBox roomRows = new VBox(8);
        roomRows.setStyle("-fx-padding: 8 0 0 0;");
        List<Room> rooms = admin.listAllRooms();
        Map<String, CheckBox> roomChecks = new LinkedHashMap<>();
        Map<String, TextField> roomAmountFields = new LinkedHashMap<>();
        for (Room room : rooms) {
            String roomId = room.getRoomId();
            if (roomId == null || roomId.isBlank()) {
                continue;
            }
            CheckBox check = new CheckBox(roomId + " - " + safe(room.getRoomName()));
            check.setSelected(existingAmounts.containsKey(roomId));
            TextField amount = new TextField(String.valueOf(existingAmounts.getOrDefault(roomId, 1)));
            amount.setPrefWidth(80);
            amount.setTextFormatter(new TextFormatter<>(change ->
                    change.getControlNewText().matches("\\d{0,4}") ? change : null));
            amount.setDisable(!check.isSelected());
            check.selectedProperty().addListener((obs, old, selected) -> amount.setDisable(!selected));
            roomChecks.put(roomId, check);
            roomAmountFields.put(roomId, amount);
            HBox row = new HBox(10, check, new Label("SL"), amount);
            row.setAlignment(Pos.CENTER_LEFT);
            roomRows.getChildren().add(row);
        }
        ScrollPane roomScroll = new ScrollPane(roomRows);
        roomScroll.setFitToWidth(true);
        roomScroll.setPrefViewportHeight(170);
        roomScroll.setStyle("-fx-background-color: transparent;");

        txtId.setMaxWidth(Double.MAX_VALUE);
        txtName.setMaxWidth(Double.MAX_VALUE);
        txtDesc.setMaxWidth(Double.MAX_VALUE);
        txtPrice.setMaxWidth(Double.MAX_VALUE);
        cbCondition.setMaxWidth(Double.MAX_VALUE);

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

        grid.add(fieldLabel("Mã tài sản"), 0, 0);
        grid.add(txtId, 1, 0);
        grid.add(fieldLabel("Tên tài sản"), 0, 1);
        grid.add(txtName, 1, 1);
        grid.add(fieldLabel("Mô tả"), 0, 2);
        grid.add(txtDesc, 1, 2);
        grid.add(fieldLabel("Giá bồi thường"), 0, 3);
        grid.add(txtPrice, 1, 3);
        grid.add(fieldLabel("Tình trạng"), 0, 4);
        grid.add(cbCondition, 1, 4);
        grid.add(fieldLabel("Phòng áp dụng"), 0, 5);
        grid.add(roomScroll, 1, 5);
        dialog.getDialogPane().setContent(grid);
        ModalUtils.applyStylesheet(dialog.getDialogPane());
        dialog.getDialogPane().getStyleClass().add("app-alert-prompt");
        dialog.getDialogPane().setMinWidth(520);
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
        var saveButton = dialog.getDialogPane().lookupButton(saveType);
        if (saveButton != null) {
            saveButton.addEventFilter(javafx.event.ActionEvent.ACTION, e -> {
                if (text(txtName).isBlank()) {
                    e.consume();
                    ModalUtils.showError("Tài sản", "Nhập tên tài sản.");
                    return;
                }
                try {
                    if (parseBd(txtPrice.getText(), "compensationPrice").signum() <= 0) {
                        e.consume();
                        ModalUtils.showError("Tài sản", "Giá bồi thường phải lớn hơn 0.");
                        return;
                    }
                } catch (ServiceException ex) {
                    e.consume();
                    ModalUtils.showError("Tài sản", "Giá bồi thường không hợp lệ.");
                    return;
                }
                Map<String, Integer> selectedRooms = collectRoomAssignments(roomChecks, roomAmountFields);
                if (selectedRooms.isEmpty()) {
                    e.consume();
                    ModalUtils.showError("Tài sản", "Chọn ít nhất một phòng áp dụng tài sản và nhập số lượng.");
                    return;
                }
                try {
                    RoomAsset asset = existing == null ? new RoomAsset() : copyAsset(existing);
                    asset.setAssetName(text(txtName));
                    asset.setDescriptionText(blankToNull(txtDesc.getText()));
                    asset.setCompensationPrice(parseBd(txtPrice.getText(), "compensationPrice"));
                    asset.setConditionStatus(toConditionCode(cbCondition.getSelectionModel().getSelectedItem()));
                    asset.setRoomAssignments(selectedRooms);
                    if (creating) {
                        asset.setIsActive(true);
                    }
                    admin.saveRoomAsset(asset, creating);
                    refreshAssets();
                    ModalUtils.showInfo("Tài sản", creating ? "Đã thêm tài sản phụ thu." : "Đã cập nhật tài sản phụ thu.");
                    e.consume();
                    dialog.close();
                } catch (ServiceException ex) {
                    e.consume();
                    ModalUtils.showError("Tài sản", ex.getMessage());
                }
            });
        }

        dialog.setResultConverter(btn -> null);
        return dialog.showAndWait();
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

    private TextField boundedTimeField(int value) {
        TextField field = new TextField(String.format("%02d", Math.max(0, value)));
        field.setPrefWidth(62);
        field.setTextFormatter(new TextFormatter<>(change ->
                change.getControlNewText().matches("\\d{0,2}") ? change : null));
        return field;
    }

    private boolean validTimePart(TextField field, int max) {
        if (field.getText() == null || field.getText().isBlank()) {
            return false;
        }
        try {
            int value = Integer.parseInt(field.getText().trim());
            if (value < 0 || value > max) {
                return false;
            }
            field.setText(String.format("%02d", value));
            return true;
        } catch (NumberFormatException ex) {
            return false;
        }
    }

    private String toSurchargeTypeVi(String code) {
        return switch (code == null ? "" : code) {
            case "LateCheckOutByNight" -> "Trả trễ theo đêm";
            case "LateCheckOutByHour" -> "Trả trễ theo giờ";
            default -> "Vào sớm";
        };
    }

    private String toSurchargeTypeCode(String label) {
        return switch (label == null ? "" : label) {
            case "Trả trễ theo đêm" -> "LateCheckOutByNight";
            case "Trả trễ theo giờ" -> "LateCheckOutByHour";
            default -> "EarlyCheckIn";
        };
    }

    private String toConditionVi(String code) {
        return switch (code == null ? "" : code) {
            case "Damaged" -> "Hư hỏng";
            case "Lost" -> "Thất lạc";
            default -> "Tốt";
        };
    }

    private String toConditionCode(String label) {
        return switch (label == null ? "" : label) {
            case "Hư hỏng" -> "Damaged";
            case "Thất lạc" -> "Lost";
            default -> "Good";
        };
    }

    private List<IRoomTypeDAO.RoomTypeRow> loadRoomTypes() {
        return admin.listRoomTypesOrdered();
    }

    private void configureRoomTypeCombo(ComboBox<IRoomTypeDAO.RoomTypeRow> combo) {
        combo.setMaxWidth(Double.MAX_VALUE);
        combo.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(IRoomTypeDAO.RoomTypeRow item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : item.typeName() + " (" + item.roomTypeId() + ")");
            }
        });
        combo.setButtonCell(new ListCell<>() {
            @Override
            protected void updateItem(IRoomTypeDAO.RoomTypeRow item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : item.typeName() + " (" + item.roomTypeId() + ")");
            }
        });
    }

    private void selectRoomType(ComboBox<IRoomTypeDAO.RoomTypeRow> combo, String roomTypeId) {
        if (combo.getItems().isEmpty()) {
            return;
        }
        if (roomTypeId != null) {
            for (IRoomTypeDAO.RoomTypeRow row : combo.getItems()) {
                if (roomTypeId.equals(row.roomTypeId())) {
                    combo.getSelectionModel().select(row);
                    return;
                }
            }
        }
        combo.getSelectionModel().selectFirst();
    }

    private SurchargePolicy copyPolicy(SurchargePolicy source) {
        SurchargePolicy policy = new SurchargePolicy();
        policy.setPolicyId(source.getPolicyId());
        policy.setRoomTypeId(source.getRoomTypeId());
        policy.setSurchargeType(source.getSurchargeType());
        policy.setTimeFrom(source.getTimeFrom());
        policy.setTimeTo(source.getTimeTo());
        policy.setMinSafeTime(source.getMinSafeTime());
        policy.setPenaltyPercent(source.getPenaltyPercent());
        policy.setValidFrom(source.getValidFrom());
        policy.setValidTo(source.getValidTo());
        return policy;
    }

    private RoomAsset copyAsset(RoomAsset source) {
        RoomAsset asset = new RoomAsset();
        asset.setAssetId(source.getAssetId());
        asset.setAssetName(source.getAssetName());
        asset.setDescriptionText(source.getDescriptionText());
        asset.setCompensationPrice(source.getCompensationPrice());
        asset.setConditionStatus(source.getConditionStatus());
        asset.setIsActive(source.getIsActive());
        asset.setRoomAssignments(source.getRoomAssignments());
        return asset;
    }

    private Map<String, Integer> collectRoomAssignments(Map<String, CheckBox> roomChecks,
                                                        Map<String, TextField> roomAmountFields) {
        Map<String, Integer> assignments = new LinkedHashMap<>();
        roomChecks.forEach((roomId, check) -> {
            if (check == null || !check.isSelected()) {
                return;
            }
            TextField amountField = roomAmountFields.get(roomId);
            String raw = amountField == null ? "" : amountField.getText();
            if (raw == null || raw.isBlank()) {
                return;
            }
            try {
                int amount = Integer.parseInt(raw.trim());
                if (amount > 0) {
                    assignments.put(roomId, amount);
                }
            } catch (NumberFormatException ignored) {
                // Invalid quantities are rejected by the dialog validation before saving.
            }
        });
        return assignments;
    }

    private static String fmtTime(LocalTime time) {
        return time == null ? "" : time.format(DateTimeFormatter.ofPattern("HH:mm"));
    }

    private static String formatTime(LocalTime time) {
        return fmtTime(time);
    }

    private static String formatDateTime(LocalDateTime value) {
        return value == null ? "" : value.format(DATE_TIME);
    }

    private static LocalTime parseTimeOpt(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String s = raw.trim();
        try {
            return s.length() == 5 && s.charAt(2) == ':'
                    ? LocalTime.parse(s + ":00", DateTimeFormatter.ofPattern("HH:mm:ss"))
                    : LocalTime.parse(s);
        } catch (DateTimeParseException e) {
            throw new ServiceException("Giờ không hợp lệ: " + raw);
        }
    }

    private static Integer parseIntOpt(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException e) {
            throw new ServiceException("Số phút không hợp lệ: " + raw);
        }
    }

    private BigDecimal parseBd(String raw, String label) {
        if (raw == null || raw.isBlank()) {
            throw new ServiceException("Thiếu " + label + ".");
        }
        String s = raw.trim().replace(".", "").replace(",", ".").replace(" ", "");
        try {
            return new BigDecimal(s);
        } catch (NumberFormatException e) {
            throw new ServiceException(label + " không hợp lệ.");
        }
    }

    private String text(TextField field) {
        return field.getText() == null ? "" : field.getText().trim();
    }

    private String safe(String value) {
        return value == null || value.isBlank() ? "—" : value.trim();
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    public void refresh() {
        refreshPolicies();
        refreshAssets();
    }
}

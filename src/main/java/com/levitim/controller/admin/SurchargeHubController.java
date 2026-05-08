package com.levitim.controller.admin;

import com.levitim.dao.interfaces.IRoomTypeDAO;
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
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Optional;

public class SurchargeHubController {

    @FXML
    private TableView<SurchargePolicy> tblPolicy;
    @FXML
    private TableColumn<SurchargePolicy, String> colPolId;
    @FXML
    private TableColumn<SurchargePolicy, String> colPolRt;
    @FXML
    private TableColumn<SurchargePolicy, String> colPolType;
    @FXML
    private TableColumn<SurchargePolicy, LocalTime> colPolTimeFrom;
    @FXML
    private TableColumn<SurchargePolicy, LocalTime> colPolTimeTo;
    @FXML
    private TableColumn<SurchargePolicy, Number> colPolMinSafe;
    @FXML
    private TableColumn<SurchargePolicy, BigDecimal> colPolPct;
    @FXML
    private TableColumn<SurchargePolicy, LocalDateTime> colPolValidFrom;
    @FXML
    private TableColumn<SurchargePolicy, LocalDateTime> colPolValidTo;
    @FXML
    private Button btnPolNew;
    @FXML
    private Button btnPolEdit;
    @FXML
    private Button btnPolToggle;
    @FXML
    private Label lblPolHint;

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
    private TableColumn<RoomAsset, String> colAstCond;
    @FXML
    private TableColumn<RoomAsset, String> colAstActive;
    @FXML
    private Button btnAstNew;
    @FXML
    private Button btnAstEdit;
    @FXML
    private Button btnAstToggle;
    @FXML
    private Label lblAstHint;

    private final AdministrationService admin = new AdministrationService();

    @FXML
    public void initialize() {
        colPolId.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getPolicyId()));
        colPolRt.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getRoomTypeId()));
        colPolType.setCellValueFactory(c -> new SimpleStringProperty(toSurchargeTypeVi(c.getValue().getSurchargeType())));
        colPolTimeFrom.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getTimeFrom()));
        colPolTimeTo.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getTimeTo()));
        colPolMinSafe.setCellValueFactory(c -> new SimpleIntegerProperty(c.getValue().getMinSafeTime() == null ? 0 : c.getValue().getMinSafeTime()));
        colPolPct.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getPenaltyPercent()));
        colPolValidFrom.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getValidFrom()));
        colPolValidTo.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getValidTo()));
        tblPolicy.setColumnResizePolicy(TableView.UNCONSTRAINED_RESIZE_POLICY);

        colAstId.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getAssetId()));
        colAstName.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getAssetName()));
        colAstDesc.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getDescriptionText()));
        colAstPrice.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getCompensationPrice()));
        colAstRoom.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getRoomId()));
        colAstCond.setCellValueFactory(c -> new SimpleStringProperty(toConditionVi(c.getValue().getConditionStatus())));
        colAstActive.setCellValueFactory(c -> new SimpleStringProperty(Boolean.TRUE.equals(c.getValue().getIsActive()) ? "Đang sử dụng" : "Ngừng sử dụng"));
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
        lblPolHint.setText(editable ? "Khóa/Mở chính sách phụ thu bằng validTo." : "Chỉ xem chính sách phụ thu.");
        lblAstHint.setText(editable ? "Khóa/Mở tài sản bằng isActive." : "Chỉ xem tài sản phụ thu.");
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
        } catch (ServiceException ex) {
            ModalUtils.showError("Phụ thu", ex.getMessage());
        }
    }

    private void saveAsset(RoomAsset asset, boolean isNew) {
        try {
            admin.saveRoomAsset(asset, isNew);
            refreshAssets();
        } catch (ServiceException ex) {
            ModalUtils.showError("Tài sản", ex.getMessage());
        }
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
        ComboBox<IRoomTypeDAO.RoomTypeRow> cbRoomType = new ComboBox<>(FXCollections.observableArrayList(loadRoomTypes()));
        configureRoomTypeCombo(cbRoomType);
        selectRoomType(cbRoomType, existing == null ? null : existing.getRoomTypeId());
        ComboBox<String> cbType = new ComboBox<>(FXCollections.observableArrayList("Vào sớm", "Trả trễ theo đêm", "Trả trễ theo giờ"));
        cbType.getSelectionModel().select(toSurchargeTypeVi(existing == null ? null : existing.getSurchargeType()));
        TextField txtFrom = new TextField(fmtTime(existing == null ? null : existing.getTimeFrom()));
        TextField txtTo = new TextField(fmtTime(existing == null ? null : existing.getTimeTo()));
        TextField txtMinSafe = new TextField(existing == null || existing.getMinSafeTime() == null ? "" : existing.getMinSafeTime().toString());
        TextField txtPenalty = new TextField(existing == null || existing.getPenaltyPercent() == null ? "50" : existing.getPenaltyPercent().toPlainString());
        DatePicker dpFrom = new DatePicker(existing == null || existing.getValidFrom() == null ? LocalDate.now() : existing.getValidFrom().toLocalDate());
        DatePicker dpTo = new DatePicker(existing == null || existing.getValidTo() == null ? null : existing.getValidTo().toLocalDate());

        GridPane grid = new GridPane();
        grid.setHgap(14);
        grid.setVgap(14);
        grid.setStyle("-fx-padding: 18; -fx-background-color: white;");
        grid.add(fieldLabel("Mã chính sách"), 0, 0);
        grid.add(txtId, 1, 0);
        grid.add(fieldLabel("Loại phòng"), 0, 1);
        grid.add(cbRoomType, 1, 1);
        grid.add(fieldLabel("Loại phụ thu"), 0, 2);
        grid.add(cbType, 1, 2);
        grid.add(fieldLabel("Giờ bắt đầu"), 0, 3);
        grid.add(txtFrom, 1, 3);
        grid.add(fieldLabel("Giờ kết thúc"), 0, 4);
        grid.add(txtTo, 1, 4);
        grid.add(fieldLabel("Thời gian miễn phí (phút)"), 0, 5);
        grid.add(txtMinSafe, 1, 5);
        grid.add(fieldLabel("Tỷ lệ phụ thu (%)"), 0, 6);
        grid.add(txtPenalty, 1, 6);
        grid.add(fieldLabel("Ngày bắt đầu"), 0, 7);
        grid.add(dpFrom, 1, 7);
        grid.add(fieldLabel("Ngày kết thúc"), 0, 8);
        grid.add(dpTo, 1, 8);
        dialog.getDialogPane().setContent(grid);
        ModalUtils.applyStylesheet(dialog.getDialogPane());
        dialog.getDialogPane().setMinWidth(520);

        dialog.setResultConverter(btn -> {
            if (btn != saveType) {
                return null;
            }
            SurchargePolicy policy = existing == null ? new SurchargePolicy() : copyPolicy(existing);
            IRoomTypeDAO.RoomTypeRow roomType = cbRoomType.getSelectionModel().getSelectedItem();
            policy.setRoomTypeId(roomType == null ? "" : roomType.roomTypeId());
            policy.setSurchargeType(toSurchargeTypeCode(cbType.getSelectionModel().getSelectedItem()));
            policy.setTimeFrom(parseTimeOpt(txtFrom.getText()));
            policy.setTimeTo(parseTimeOpt(txtTo.getText()));
            policy.setMinSafeTime(parseIntOpt(txtMinSafe.getText()));
            policy.setPenaltyPercent(parseBd(txtPenalty.getText(), "penaltyPercent"));
            policy.setValidFrom(dpFrom.getValue() == null ? null : dpFrom.getValue().atStartOfDay());
            policy.setValidTo(dpTo.getValue() == null ? null : LocalDateTime.of(dpTo.getValue(), LocalTime.of(23, 59, 59)));
            return policy;
        });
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
        TextField txtName = new TextField(existing == null ? "" : existing.getAssetName());
        TextArea txtDesc = new TextArea(existing == null ? "" : existing.getDescriptionText());
        txtDesc.setPrefRowCount(3);
        TextField txtPrice = new TextField(existing == null || existing.getCompensationPrice() == null ? "0" : existing.getCompensationPrice().toPlainString());
        TextField txtRoom = new TextField(existing == null ? "" : existing.getRoomId());
        ComboBox<String> cbCondition = new ComboBox<>(FXCollections.observableArrayList("Tốt", "Hư hỏng", "Thất lạc"));
        cbCondition.getSelectionModel().select(toConditionVi(existing == null ? null : existing.getConditionStatus()));

        GridPane grid = new GridPane();
        grid.setHgap(14);
        grid.setVgap(14);
        grid.setStyle("-fx-padding: 18; -fx-background-color: white;");
        grid.add(fieldLabel("Mã tài sản"), 0, 0);
        grid.add(txtId, 1, 0);
        grid.add(fieldLabel("Tên tài sản"), 0, 1);
        grid.add(txtName, 1, 1);
        grid.add(fieldLabel("Mô tả"), 0, 2);
        grid.add(txtDesc, 1, 2);
        grid.add(fieldLabel("Giá bồi thường"), 0, 3);
        grid.add(txtPrice, 1, 3);
        grid.add(fieldLabel("Mã phòng"), 0, 4);
        grid.add(txtRoom, 1, 4);
        grid.add(fieldLabel("Tình trạng"), 0, 5);
        grid.add(cbCondition, 1, 5);
        dialog.getDialogPane().setContent(grid);
        ModalUtils.applyStylesheet(dialog.getDialogPane());
        dialog.getDialogPane().setMinWidth(520);

        dialog.setResultConverter(btn -> {
            if (btn != saveType) {
                return null;
            }
            RoomAsset asset = existing == null ? new RoomAsset() : copyAsset(existing);
            asset.setAssetName(text(txtName));
            asset.setDescriptionText(blankToNull(txtDesc.getText()));
            asset.setCompensationPrice(parseBd(txtPrice.getText(), "compensationPrice"));
            asset.setRoomId(blankToNull(txtRoom.getText()));
            asset.setConditionStatus(toConditionCode(cbCondition.getSelectionModel().getSelectedItem()));
            if (creating) {
                asset.setIsActive(true);
            }
            return asset;
        });
        return dialog.showAndWait();
    }

    private Label fieldLabel(String text) {
        Label label = new Label(text);
        label.setStyle("-fx-font-weight: 700; -fx-text-fill: #334155; -fx-min-width: 150;");
        return label;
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
        asset.setRoomId(source.getRoomId());
        asset.setConditionStatus(source.getConditionStatus());
        asset.setIsActive(source.getIsActive());
        return asset;
    }

    private static String fmtTime(LocalTime time) {
        return time == null ? "" : time.format(DateTimeFormatter.ofPattern("HH:mm"));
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

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    public void refresh() {
        refreshPolicies();
        refreshAssets();
    }
}

package com.levitim.controller.admin;

import com.levitim.dao.interfaces.IRoomTypeDAO;
import com.levitim.entities.RoomAsset;
import com.levitim.entities.SurchargePolicy;
import com.levitim.services.ServiceException;
import com.levitim.services.impl.AdministrationService;
import com.levitim.utils.AdminUiGuard;
import com.levitim.utils.ModalUtils;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.ListCell;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;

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
    private TableColumn<SurchargePolicy, BigDecimal> colPolPct;
    @FXML
    private Button btnPolNew;
    @FXML
    private Button btnPolDel;
    @FXML
    private Button btnPolSave;
    @FXML
    private TextField txtPolId;
    @FXML
    private ComboBox<IRoomTypeDAO.RoomTypeRow> cbRoomType;
    @FXML
    private ComboBox<String> cbSurchargeType;
    @FXML
    private TextField txtTimeFrom;
    @FXML
    private TextField txtTimeTo;
    @FXML
    private TextField txtMinSafe;
    @FXML
    private TextField txtPenaltyPct;
    @FXML
    private DatePicker dpValidFrom;
    @FXML
    private DatePicker dpValidTo;
    @FXML
    private Label lblPolHint;

    @FXML
    private TableView<RoomAsset> tblAsset;
    @FXML
    private TableColumn<RoomAsset, String> colAstId;
    @FXML
    private TableColumn<RoomAsset, String> colAstName;
    @FXML
    private TableColumn<RoomAsset, BigDecimal> colAstPrice;
    @FXML
    private TableColumn<RoomAsset, String> colAstCond;
    @FXML
    private TableColumn<RoomAsset, Boolean> colAstActive;
    @FXML
    private Button btnAstNew;
    @FXML
    private Button btnAstDel;
    @FXML
    private Button btnAstSave;
    @FXML
    private TextField txtAstId;
    @FXML
    private TextField txtAstName;
    @FXML
    private TextArea txtAstDesc;
    @FXML
    private TextField txtAstPrice;
    @FXML
    private TextField txtAstRoom;
    @FXML
    private ComboBox<String> cbAstCondition;
    @FXML
    private CheckBox chkAstActive;
    @FXML
    private Label lblAstHint;

    private final AdministrationService admin = new AdministrationService();

    private boolean policyCreatingNew;
    private boolean assetCreatingNew;

    @FXML
    public void initialize() {
        colPolId.setCellValueFactory(new PropertyValueFactory<>("policyId"));
        colPolRt.setCellValueFactory(new PropertyValueFactory<>("roomTypeId"));
        colPolType.setCellValueFactory(new PropertyValueFactory<>("surchargeType"));
        colPolPct.setCellValueFactory(new PropertyValueFactory<>("penaltyPercent"));
        tblPolicy.getSelectionModel().selectedItemProperty().addListener((o, a, b) -> {
            if (b != null) {
                loadPolicy(b, false);
            }
        });

        colAstId.setCellValueFactory(new PropertyValueFactory<>("assetId"));
        colAstName.setCellValueFactory(new PropertyValueFactory<>("assetName"));
        colAstPrice.setCellValueFactory(new PropertyValueFactory<>("compensationPrice"));
        colAstCond.setCellValueFactory(new PropertyValueFactory<>("conditionStatus"));
        colAstActive.setCellValueFactory(new PropertyValueFactory<>("isActive"));
        tblAsset.getSelectionModel().selectedItemProperty().addListener((o, a, b) -> {
            if (b != null) {
                loadAsset(b, false);
            }
        });

        cbSurchargeType.setItems(FXCollections.observableArrayList(
                "EarlyCheckIn",
                "LateCheckOutByNight",
                "LateCheckOutByHour"));
        cbAstCondition.setItems(FXCollections.observableArrayList("Good", "Damaged", "Lost"));

        try {
            List<IRoomTypeDAO.RoomTypeRow> rt = admin.listRoomTypesOrdered();
            cbRoomType.setItems(FXCollections.observableArrayList(rt));
        } catch (Exception ex) {
            lblPolHint.setText("Không tải loại phòng: " + ex.getMessage());
        }
        cbRoomType.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(IRoomTypeDAO.RoomTypeRow item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : item.typeName() + " (" + item.roomTypeId() + ")");
            }
        });
        cbRoomType.setButtonCell(new ListCell<>() {
            @Override
            protected void updateItem(IRoomTypeDAO.RoomTypeRow item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : item.typeName() + " (" + item.roomTypeId() + ")");
            }
        });

        applyRights();
        refreshPolicies();
        refreshAssets();
    }

    private void applyRights() {
        boolean ed = AdminUiGuard.isAdmin();
        btnPolNew.setDisable(!ed);
        btnPolDel.setDisable(!ed);
        btnPolSave.setDisable(!ed);
        btnAstNew.setDisable(!ed);
        btnAstDel.setDisable(!ed);
        btnAstSave.setDisable(!ed);
        String msg = ed ? "" : "Chỉ xem — cần quyền quản trị để sửa.";
        lblPolHint.setText(msg);
        lblAstHint.setText(msg);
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
        policyCreatingNew = true;
        tblPolicy.getSelectionModel().clearSelection();
        txtPolId.clear();
        txtPolId.setEditable(true);
        if (cbRoomType.getItems() != null && !cbRoomType.getItems().isEmpty()) {
            cbRoomType.getSelectionModel().selectFirst();
        }
        cbSurchargeType.getSelectionModel().selectFirst();
        txtTimeFrom.clear();
        txtTimeTo.clear();
        txtMinSafe.clear();
        txtPenaltyPct.setText("50");
        LocalDate t = LocalDate.now();
        dpValidFrom.setValue(t);
        dpValidTo.setValue(null);
    }

    private void loadPolicy(SurchargePolicy p, boolean isNew) {
        policyCreatingNew = isNew;
        txtPolId.setText(p.getPolicyId());
        txtPolId.setEditable(isNew);
        if (p.getRoomTypeId() != null && cbRoomType.getItems() != null) {
            for (IRoomTypeDAO.RoomTypeRow r : cbRoomType.getItems()) {
                if (r.roomTypeId().equals(p.getRoomTypeId())) {
                    cbRoomType.getSelectionModel().select(r);
                    break;
                }
            }
        }
        cbSurchargeType.getSelectionModel().select(p.getSurchargeType());
        txtTimeFrom.setText(fmtTime(p.getTimeFrom()));
        txtTimeTo.setText(fmtTime(p.getTimeTo()));
        txtMinSafe.setText(p.getMinSafeTime() != null ? p.getMinSafeTime().toString() : "");
        txtPenaltyPct.setText(p.getPenaltyPercent() != null ? p.getPenaltyPercent().toPlainString() : "");
        if (p.getValidFrom() != null) {
            dpValidFrom.setValue(p.getValidFrom().toLocalDate());
        }
        if (p.getValidTo() != null) {
            dpValidTo.setValue(p.getValidTo().toLocalDate());
        } else {
            dpValidTo.setValue(null);
        }
    }

    @FXML
    private void onPolicySave() {
        try {
            SurchargePolicy p = new SurchargePolicy();
            p.setPolicyId(txtPolId.getText() != null ? txtPolId.getText().trim() : "");
            IRoomTypeDAO.RoomTypeRow rt = cbRoomType.getSelectionModel().getSelectedItem();
            p.setRoomTypeId(rt != null ? rt.roomTypeId() : "");
            p.setSurchargeType(cbSurchargeType.getSelectionModel().getSelectedItem());
            p.setTimeFrom(parseTimeOpt(txtTimeFrom.getText()));
            p.setTimeTo(parseTimeOpt(txtTimeTo.getText()));
            p.setMinSafeTime(parseIntOpt(txtMinSafe.getText()));
            p.setPenaltyPercent(parseBd(txtPenaltyPct.getText(), "Phần trăm phạt"));
            LocalDate vf = dpValidFrom.getValue();
            if (vf == null) {
                throw new ServiceException("Chọn ngày hiệu lực từ.");
            }
            p.setValidFrom(vf.atStartOfDay());
            LocalDate vt = dpValidTo.getValue();
            p.setValidTo(vt != null ? LocalDateTime.of(vt, LocalTime.of(23, 59, 59)) : null);
            admin.saveSurchargePolicy(p, policyCreatingNew || p.getPolicyId().isBlank());
            refreshPolicies();
            tblPolicy.getItems().stream()
                    .filter(x -> p.getPolicyId().equals(x.getPolicyId()))
                    .findFirst()
                    .ifPresent(x -> tblPolicy.getSelectionModel().select(x));
        } catch (ServiceException ex) {
            ModalUtils.showError("Lưu chính sách", ex.getMessage());
        }
    }

    @FXML
    private void onPolicyDelete() {
        SurchargePolicy sel = tblPolicy.getSelectionModel().getSelectedItem();
        if (sel == null) {
            return;
        }
        if (!ModalUtils.showConfirmation("Xóa chính sách", "Xóa mã " + sel.getPolicyId() + "?")) {
            return;
        }
        try {
            admin.deleteSurchargePolicy(sel.getPolicyId());
            refreshPolicies();
        } catch (ServiceException ex) {
            ModalUtils.showError("Xóa", ex.getMessage());
        }
    }

    @FXML
    private void onAssetNew() {
        assetCreatingNew = true;
        tblAsset.getSelectionModel().clearSelection();
        txtAstId.clear();
        txtAstId.setEditable(true);
        txtAstName.clear();
        txtAstDesc.clear();
        txtAstPrice.clear();
        txtAstRoom.clear();
        cbAstCondition.getSelectionModel().selectFirst();
        if (chkAstActive != null) {
            chkAstActive.setSelected(true);
        }
    }

    private void loadAsset(RoomAsset a, boolean isNew) {
        assetCreatingNew = isNew;
        txtAstId.setText(a.getAssetId());
        txtAstId.setEditable(isNew);
        txtAstName.setText(a.getAssetName());
        txtAstDesc.setText(a.getDescriptionText());
        txtAstPrice.setText(a.getCompensationPrice() != null ? a.getCompensationPrice().toPlainString() : "");
        txtAstRoom.setText(a.getRoomId());
        cbAstCondition.getSelectionModel().select(a.getConditionStatus());
        if (chkAstActive != null) {
            chkAstActive.setSelected(!Boolean.FALSE.equals(a.getIsActive()));
        }
    }

    @FXML
    private void onAssetSave() {
        try {
            RoomAsset a = new RoomAsset();
            a.setAssetId(txtAstId.getText() != null ? txtAstId.getText().trim() : "");
            a.setAssetName(txtAstName.getText() != null ? txtAstName.getText().trim() : "");
            String d = txtAstDesc.getText();
            a.setDescriptionText(d != null && !d.isBlank() ? d.trim() : null);
            a.setCompensationPrice(parseBd(txtAstPrice.getText(), "Đơn giá đền bù"));
            String rm = txtAstRoom.getText();
            a.setRoomId(rm != null && !rm.isBlank() ? rm.trim() : null);
            a.setConditionStatus(cbAstCondition.getSelectionModel().getSelectedItem());
            a.setIsActive(chkAstActive == null || chkAstActive.isSelected());
            admin.saveRoomAsset(a, assetCreatingNew || a.getAssetId().isBlank());
            refreshAssets();
            tblAsset.getItems().stream()
                    .filter(x -> a.getAssetId().equals(x.getAssetId()))
                    .findFirst()
                    .ifPresent(x -> tblAsset.getSelectionModel().select(x));
        } catch (ServiceException ex) {
            ModalUtils.showError("Lưu tài sản", ex.getMessage());
        }
    }

    @FXML
    private void onAssetDelete() {
        RoomAsset sel = tblAsset.getSelectionModel().getSelectedItem();
        if (sel == null) {
            return;
        }
        if (!ModalUtils.showConfirmation("Xóa tài sản", "Xóa mã " + sel.getAssetId() + "?")) {
            return;
        }
        try {
            admin.deleteRoomAsset(sel.getAssetId());
            refreshAssets();
        } catch (ServiceException ex) {
            ModalUtils.showError("Xóa", ex.getMessage());
        }
    }

    private static String fmtTime(LocalTime t) {
        return t != null ? t.format(DateTimeFormatter.ofPattern("HH:mm")) : "";
    }

    private static LocalTime parseTimeOpt(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String s = raw.trim();
        try {
            if (s.length() == 5 && s.charAt(2) == ':') {
                return LocalTime.parse(s + ":00", DateTimeFormatter.ofPattern("HH:mm:ss"));
            }
            return LocalTime.parse(s);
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

    public void refresh() {
        refreshPolicies();
        refreshAssets();
    }
}

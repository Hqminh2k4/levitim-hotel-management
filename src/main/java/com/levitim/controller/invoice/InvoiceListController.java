package com.levitim.controller.invoice;

import com.levitim.dto.invoice.InvoiceSummaryDto;
import javafx.scene.Node;
import com.levitim.entities.InvoiceDetail;
import com.levitim.services.ServiceException;
import com.levitim.services.impl.InvoiceCatalogService;
import com.levitim.services.interfaces.IInvoiceCatalogService;
import com.levitim.utils.ModalUtils;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Separator;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

public class InvoiceListController {

    private static final DateTimeFormatter DTF = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final int LIMIT = 200;
    private final IInvoiceCatalogService invoiceCatalogService = new InvoiceCatalogService();
    private final NumberFormat vnd = NumberFormat.getNumberInstance(Locale.forLanguageTag("vi-VN"));

    @FXML
    private TextField txtKeyword;
    @FXML
    private DatePicker dpFrom;
    @FXML
    private DatePicker dpTo;
    @FXML
    private TableView<InvoiceSummaryDto> tableInvoices;
    @FXML
    private TableColumn<InvoiceSummaryDto, String> colInvId;
    @FXML
    private TableColumn<InvoiceSummaryDto, String> colResId;
    @FXML
    private TableColumn<InvoiceSummaryDto, String> colIssue;
    @FXML
    private TableColumn<InvoiceSummaryDto, String> colPay;
    @FXML
    private TableColumn<InvoiceSummaryDto, String> colNet;
    @FXML
    private TableColumn<InvoiceSummaryDto, String> colMethod;

    private final ObservableList<InvoiceSummaryDto> data = FXCollections.observableArrayList();

    @FXML
    public void initialize() {
        vnd.setMaximumFractionDigits(0);
        vnd.setMinimumFractionDigits(0);
        colInvId.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().invoiceId()));
        colResId.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().reservationId()));
        colIssue.setCellValueFactory(c -> {
            var t = c.getValue().issueDate();
            return new ReadOnlyObjectWrapper<>(t == null ? "—" : DTF.format(t));
        });
        colPay.setCellValueFactory(c -> {
            var t = c.getValue().paymentDate();
            return new ReadOnlyObjectWrapper<>(t == null ? "—" : DTF.format(t));
        });
        colNet.setCellValueFactory(c -> {
            BigDecimal n = c.getValue().netPayableAmount();
            return new ReadOnlyObjectWrapper<>(vnd.format(n != null ? n : BigDecimal.ZERO) + "đ");
        });
        colMethod.setCellValueFactory(c ->
                new ReadOnlyObjectWrapper<>(c.getValue().bankTransfer() ? "CK" : "Tiền mặt"));
        tableInvoices.setItems(data);
        tableInvoices.setRowFactory(tv -> {
            TableRow<InvoiceSummaryDto> row = new TableRow<>();
            row.setOnMouseClicked(ev -> {
                if (ev.getButton() == MouseButton.PRIMARY && ev.getClickCount() == 2 && !row.isEmpty()) {
                    showLines(row.getItem());
                }
            });
            return row;
        });
        loadRecent();
    }

    @FXML
    public void handleSearch(ActionEvent event) {
        String kw = txtKeyword != null ? txtKeyword.getText() : "";
        LocalDate from = dpFrom != null ? dpFrom.getValue() : null;
        LocalDate to = dpTo != null ? dpTo.getValue() : null;
        try {
            data.setAll(invoiceCatalogService.searchInvoices(kw, from, to, LIMIT));
        } catch (ServiceException ex) {
            data.clear();
            ModalUtils.showError("Hóa đơn", ex.getMessage());
        }
    }

    @FXML
    public void handleRecent(ActionEvent event) {
        if (txtKeyword != null) {
            txtKeyword.clear();
        }
        if (dpFrom != null) {
            dpFrom.setValue(null);
        }
        if (dpTo != null) {
            dpTo.setValue(null);
        }
        loadRecent();
    }

    private void loadRecent() {
        try {
            data.setAll(invoiceCatalogService.listRecentInvoices(LIMIT));
        } catch (ServiceException ex) {
            data.clear();
            ModalUtils.showError("Hóa đơn", ex.getMessage());
        }
    }

    private void showLines(InvoiceSummaryDto inv) {
        if (inv == null) {
            return;
        }
        try {
            List<InvoiceDetail> lines = invoiceCatalogService.listLines(inv.invoiceId());
            showInvoiceDetailDialog(inv, lines);
        } catch (ServiceException ex) {
            ModalUtils.showError("Chi tiết", ex.getMessage());
        }
    }

    private void showInvoiceDetailDialog(InvoiceSummaryDto inv, List<InvoiceDetail> lines) {
        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle("Chi tiết hóa đơn " + inv.invoiceId());
        ButtonType closeType = new ButtonType("Đóng", ButtonBar.ButtonData.CANCEL_CLOSE);
        dialog.getDialogPane().getButtonTypes().add(closeType);
        ModalUtils.applyStylesheet(dialog.getDialogPane());
        dialog.getDialogPane().getStyleClass().add("app-alert-prompt");
        dialog.getDialogPane().setPrefWidth(1040);
        dialog.getDialogPane().setPrefHeight(760);
        dialog.initStyle(javafx.stage.StageStyle.TRANSPARENT);
        dialog.setOnShown(e -> {
            if (dialog.getDialogPane().getScene() != null) {
                dialog.getDialogPane().getScene().setFill(javafx.scene.paint.Color.TRANSPARENT);
            }
            Node cancel = dialog.getDialogPane().lookupButton(closeType);
            if (cancel instanceof javafx.scene.control.Button b && !b.getStyleClass().contains("cancel-button")) {
                b.getStyleClass().add("cancel-button");
            }
        });

        VBox root = new VBox(16);
        root.setPadding(new Insets(20));
        root.setStyle("-fx-background-color: #ffffff;");

        HBox header = new HBox(14);
        header.setAlignment(Pos.CENTER_LEFT);
        VBox titleBox = new VBox(4);
        Label title = new Label("PHIẾU THANH TOÁN HÓA ĐƠN");
        title.setStyle("-fx-text-fill: #4f46e5; -fx-font-size: 24px; -fx-font-weight: 900;");
        Label subtitle = new Label("Chi tiết hóa đơn đã thanh toán, dữ liệu lấy từ Invoice và InvoiceDetail");
        subtitle.setStyle("-fx-text-fill: #64748b; -fx-font-size: 13px; -fx-font-weight: 700;");
        titleBox.getChildren().addAll(title, subtitle);
        header.getChildren().add(titleBox);
        root.getChildren().add(header);

        GridPane general = new GridPane();
        general.setHgap(16);
        general.setVgap(10);
        general.setStyle("-fx-background-color: #f8fafc; -fx-border-color: #e2e8f0; -fx-border-radius: 16; -fx-background-radius: 16; -fx-padding: 16;");
        general.add(infoBlock("Mã hóa đơn", inv.invoiceId()), 0, 0);
        general.add(infoBlock("Mã phiếu đặt", inv.reservationId()), 1, 0);
        general.add(infoBlock("Ngày lập", inv.issueDate() == null ? "—" : DTF.format(inv.issueDate())), 2, 0);
        general.add(infoBlock("Ngày thanh toán", inv.paymentDate() == null ? "—" : DTF.format(inv.paymentDate())), 3, 0);
        general.add(infoBlock("Phương thức", inv.bankTransfer() ? "Chuyển khoản" : "Tiền mặt"), 0, 1);
        general.add(infoBlock("Tổng phải thu", money(inv.netPayableAmount())), 1, 1);
        root.getChildren().add(section("1. THÔNG TIN CHUNG", general, "#4f46e5"));

        VBox roomBox = new VBox(8);
        roomBox.getChildren().add(invoiceLineHeader());
        lines.stream()
                .filter(d -> isRoomLine(d.getLineType()))
                .forEach(d -> roomBox.getChildren().add(invoiceLineRow(d)));
        addEmptyIfNeeded(roomBox, "Không có dòng tiền phòng.");
        root.getChildren().add(section("2. DANH SÁCH PHÒNG / TIỀN PHÒNG", roomBox, "#2563eb"));

        VBox breakdown = new VBox(12);
        lines.stream()
                .collect(java.util.stream.Collectors.groupingBy(d -> d.getReservationDetailId() == null ? "Không gắn phòng" : d.getReservationDetailId(), java.util.LinkedHashMap::new, java.util.stream.Collectors.toList()))
                .forEach((detailId, grouped) -> breakdown.getChildren().add(detailGroup(detailId, grouped)));
        addEmptyIfNeeded(breakdown, "Không có chi tiết phát sinh.");
        root.getChildren().add(section("3. CHI TIẾT PHÁT SINH THEO TỪNG PHÒNG", breakdown, "#c2410c"));

        BigDecimal totalRoom = sum(lines, "RoomCharge");
        BigDecimal totalService = sum(lines, "ServiceCharge");
        BigDecimal totalSurcharge = lines.stream()
                .filter(d -> d.getLineType() != null && (d.getLineType().contains("Surcharge") || d.getLineType().contains("Damage") || d.getLineType().contains("RoomChange")))
                .map(d -> d.getTotalAmount() != null ? d.getTotalAmount() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        GridPane totals = new GridPane();
        totals.setHgap(16);
        totals.setVgap(10);
        totals.setStyle("-fx-background-color: #ecfdf5; -fx-border-color: #bbf7d0; -fx-border-radius: 16; -fx-background-radius: 16; -fx-padding: 16;");
        totals.add(infoBlock("Tổng tiền phòng", money(totalRoom)), 0, 0);
        totals.add(infoBlock("Tổng dịch vụ", money(totalService)), 1, 0);
        totals.add(infoBlock("Tổng phụ thu", money(totalSurcharge)), 2, 0);
        totals.add(infoBlock("Tổng phải thanh toán", money(inv.netPayableAmount())), 3, 0);
        root.getChildren().add(section("4. TỔNG HỢP THANH TOÁN", totals, "#0f766e"));

        VBox payment = new VBox(8,
                new Label("Phương thức: " + (inv.bankTransfer() ? "Chuyển khoản" : "Tiền mặt")),
                new Label("Số tiền ghi nhận: " + money(inv.netPayableAmount())),
                new Separator(),
                new Label("5. THANH TOÁN: thông tin QR được hiển thị ở phiếu thanh toán lúc xác nhận."),
                new Label("6. KÝ TÊN: Người lập phiếu / Khách hàng đại diện / Thu ngân."));
        payment.setStyle("-fx-background-color: #f8fafc; -fx-border-color: #e2e8f0; -fx-border-radius: 16; -fx-background-radius: 16; -fx-padding: 16; -fx-font-weight: 800; -fx-text-fill: #334155;");
        root.getChildren().add(section("5-6. PHƯƠNG THỨC THANH TOÁN VÀ KÝ TÊN", payment, "#475569"));

        ScrollPane scroll = new ScrollPane(root);
        scroll.setFitToWidth(true);
        scroll.setStyle("-fx-background: transparent; -fx-background-color: transparent;");
        dialog.getDialogPane().setContent(scroll);
        dialog.showAndWait();
    }

    private VBox section(String title, javafx.scene.Node content, String color) {
        VBox box = new VBox(10);
        Label label = new Label(title);
        label.setStyle("-fx-text-fill: " + color + "; -fx-font-size: 14px; -fx-font-weight: 900;");
        box.getChildren().addAll(label, content);
        return box;
    }

    private VBox infoBlock(String labelText, String valueText) {
        VBox box = new VBox(4);
        Label label = new Label(labelText);
        label.setStyle("-fx-text-fill: #64748b; -fx-font-size: 11px; -fx-font-weight: 900;");
        Label value = new Label(valueText == null || valueText.isBlank() ? "—" : valueText);
        value.setWrapText(true);
        value.setStyle("-fx-text-fill: #0f172a; -fx-font-size: 13px; -fx-font-weight: 900;");
        box.getChildren().addAll(label, value);
        return box;
    }

    private HBox invoiceLineHeader() {
        return invoiceLine("Hạng mục", "Mô tả", "SL", "Đơn giá", "Thành tiền", true);
    }

    private HBox invoiceLineRow(InvoiceDetail d) {
        return invoiceLine(
                nz(d.getLineType()),
                invoiceDescription(d),
                proratedRoomLine(d) ? "1" : quantityText(d),
                money(proratedRoomLine(d) ? d.getTotalAmount() : d.getUnitPrice()),
                money(d.getTotalAmount()),
                false);
    }

    private HBox invoiceLine(String type, String desc, String qty, String unit, String total, boolean header) {
        HBox row = new HBox(10);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setStyle(header ? "-fx-background-color: #eff6ff; -fx-background-radius: 10; -fx-padding: 10 12;" : "-fx-background-color: #ffffff; -fx-border-color: #e2e8f0; -fx-border-radius: 10; -fx-background-radius: 10; -fx-padding: 10 12;");
        row.getChildren().addAll(cell(type, 1.0, header), cell(desc, 2.2, header), cell(qty, 0.5, header), cell(unit, 0.9, header), cell(total, 0.9, header));
        return row;
    }

    private Label cell(String text, double grow, boolean header) {
        Label label = new Label(text == null || text.isBlank() ? "—" : text);
        label.setWrapText(true);
        label.setMinWidth(95 * grow);
        label.setMaxWidth(Double.MAX_VALUE);
        label.setStyle("-fx-text-fill: " + (header ? "#1d4ed8" : "#0f172a") + "; -fx-font-size: 12px; -fx-font-weight: " + (header ? "900" : "700") + ";");
        HBox.setHgrow(label, Priority.ALWAYS);
        return label;
    }

    private VBox detailGroup(String detailId, List<InvoiceDetail> grouped) {
        VBox box = new VBox(8);
        box.setStyle("-fx-background-color: #fff7ed; -fx-border-color: #fed7aa; -fx-border-radius: 12; -fx-background-radius: 12; -fx-padding: 12;");
        Label title = new Label("Phòng / chi tiết: " + detailId);
        title.setStyle("-fx-text-fill: #9a3412; -fx-font-size: 13px; -fx-font-weight: 900;");
        box.getChildren().add(title);
        grouped.forEach(d -> box.getChildren().add(invoiceLineRow(d)));
        return box;
    }

    private void addEmptyIfNeeded(VBox box, String text) {
        if (box.getChildren().isEmpty() || (box.getChildren().size() == 1 && box.getChildren().get(0) instanceof HBox)) {
            Label empty = new Label(text);
            empty.setStyle("-fx-text-fill: #94a3b8; -fx-font-weight: 800;");
            box.getChildren().add(empty);
        }
    }

    private BigDecimal sum(List<InvoiceDetail> lines, String type) {
        return lines.stream()
                .filter(d -> type.equalsIgnoreCase(d.getLineType()))
                .map(d -> d.getTotalAmount() != null ? d.getTotalAmount() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private boolean isRoomLine(String type) {
        return type != null && ("RoomCharge".equalsIgnoreCase(type) || "RoomChangeCharge".equalsIgnoreCase(type));
    }

    private String invoiceDescription(InvoiceDetail d) {
        String text = nz(d == null ? null : d.getDescriptionText());
        if (proratedRoomLine(d) && !text.contains(" đêm") && !text.contains(" giờ")) {
            text += " (" + quantityText(d) + " " + proratedUnitLabel(d) + ")";
        }
        if (d != null && "RoomCharge".equalsIgnoreCase(d.getLineType())
                && d.getRemarks() != null && d.getRemarks().trim().startsWith("Đổi phòng ")) {
            text += "\n" + d.getRemarks().trim();
        }
        if (d != null && (d.getChargeStartTime() != null || d.getChargeEndTime() != null)) {
            text += "\n" + fmtDt(d.getChargeStartTime()) + " - " + fmtDt(d.getChargeEndTime());
        }
        return text;
    }

    private boolean proratedRoomLine(InvoiceDetail d) {
        if (d == null || !"RoomCharge".equalsIgnoreCase(d.getLineType())) {
            return false;
        }
        String unit = nz(d.getUnitOfMeasure());
        String desc = nz(d.getDescriptionText()).toLowerCase(Locale.ROOT);
        String remarks = nz(d.getRemarks()).toLowerCase(Locale.ROOT);
        return "Stage".equalsIgnoreCase(unit)
                || desc.contains("giai đoạn")
                || remarks.contains("tỷ lệ thời gian");
    }

    private String quantityText(InvoiceDetail d) {
        return d == null || d.getQuantity() == null ? "—" : d.getQuantity().stripTrailingZeros().toPlainString();
    }

    private String proratedUnitLabel(InvoiceDetail d) {
        String unit = nz(d == null ? null : d.getUnitOfMeasure()).toLowerCase(Locale.ROOT);
        return unit.contains("hour") || unit.contains("giờ") ? "giờ" : "đêm";
    }

    private String fmtDt(LocalDateTime value) {
        return value == null ? "—" : DTF.format(value);
    }

    private String money(BigDecimal amount) {
        return vnd.format(amount != null ? amount : BigDecimal.ZERO) + "đ";
    }

    private String nz(String value) {
        return value == null || value.isBlank() ? "—" : value;
    }
}

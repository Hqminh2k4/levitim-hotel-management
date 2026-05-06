package com.levitim.controller.invoice;

import com.levitim.dto.invoice.InvoiceSummaryDto;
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
import javafx.scene.control.DatePicker;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.input.MouseButton;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDate;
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
            StringBuilder sb = new StringBuilder();
            for (InvoiceDetail d : lines) {
                sb.append("• ")
                        .append(d.getDescriptionText())
                        .append(" | ")
                        .append(d.getLineType())
                        .append(" | SL ")
                        .append(d.getQuantity())
                        .append(" | ")
                        .append(vnd.format(d.getTotalAmount()))
                        .append("đ\n");
            }
            if (sb.isEmpty()) {
                sb.append("(Không có dòng InvoiceDetail)");
            }
            ModalUtils.showInfo("Chi tiết hóa đơn " + inv.invoiceId(), sb.toString());
        } catch (ServiceException ex) {
            ModalUtils.showError("Chi tiết", ex.getMessage());
        }
    }
}

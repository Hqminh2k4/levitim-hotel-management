# Hướng xử lý tiền cọc, doanh thu và kết ca

## 1. Mục tiêu

Cần tách rõ:

- Tiền cọc khách đặt trước.
- Tiền thanh toán hóa đơn khi checkout.
- Doanh thu hóa đơn.
- Hoàn tiền cọc.
- Dòng tiền chi.
- Tiền mặt trong két theo từng ca.
- Dòng tiền chuyển khoản theo từng ca.

Nguyên tắc lớn: phần mềm phải phản ánh đúng thực tế tiền đi vào/đi ra. Thu bằng kênh nào thì hoàn bằng kênh đó để không lệch két tiền mặt hoặc tài khoản ngân hàng.

## 2. Nguyên tắc chốt

### 2.1. Tiền cọc

Tiền cọc là tiền khách trả trước để giữ phòng.

Tiền cọc:

- Không phải doanh thu tại thời điểm nhận cọc.
- Phải ghi nhận nhân viên nào nhận.
- Phải ghi nhận ca nào nhận.
- Phải tính vào dòng tiền của ca.
- Nếu thu tiền mặt thì két tiền mặt của ca tăng.
- Nếu thu chuyển khoản thì dòng tiền chuyển khoản của ca tăng.
- Được trừ vào số tiền khách còn phải trả khi checkout.

### 2.2. Hoàn tiền cọc

Hoàn tiền phải cùng phương thức với lúc thu cọc.

```text
Thu cọc tiền mặt     -> hoàn cọc tiền mặt
Thu cọc chuyển khoản -> hoàn cọc chuyển khoản
```

Không cho:

```text
Thu tiền mặt -> hoàn chuyển khoản
Thu chuyển khoản -> hoàn tiền mặt
```

Lý do: nếu đổi kênh hoàn tiền, báo cáo sẽ lệch thực tế. Ví dụ thu tiền mặt làm két tăng, nhưng hoàn chuyển khoản làm ngân hàng giảm; khi kiểm quỹ sẽ thấy két còn tiền nhưng ngân hàng giảm, không khớp dòng tiền thật.

### 2.3. Hóa đơn checkout

Khi checkout, hóa đơn phải ghi nhận đủ tổng giá trị doanh thu.

```text
grossInvoiceAmount =
    totalRoomCharge
  + totalServiceCharge
  + totalSurcharge
  - totalDiscount
```

Tiền khách còn phải trả:

```text
netPayableAmount =
    grossInvoiceAmount
  - totalDepositCollected
  + totalRefunded
```

Trong đó:

- `grossInvoiceAmount` là doanh thu hóa đơn.
- `netPayableAmount` là tiền thực thu mới tại checkout.
- `totalDepositCollected` là tổng cọc đã thu.
- `totalRefunded` là tổng cọc đã hoàn.

Ví dụ:

```text
Tổng hóa đơn: 2.000.000
Đã cọc: 500.000
Đã hoàn cọc: 0
Khách trả thêm checkout: 1.500.000
```

```text
Doanh thu hóa đơn = 2.000.000
Tiền thực thu checkout = 1.500.000
```

### 2.4. Phiếu chi

Phiếu chi là dòng tiền chi riêng, không trừ vào doanh thu ca.

Nếu phiếu chi luôn là chuyển khoản:

- Không ảnh hưởng két tiền mặt.
- Không trừ vào doanh thu hóa đơn.
- Chỉ hiển thị trong dòng tiền chi chuyển khoản.

## 3. Cập nhật cấu trúc bảng

Phần này viết theo hướng sửa trực tiếp trong câu lệnh tạo bảng, không dùng `ALTER TABLE`.

### 3.1. Bảng `DepositReceipt`

Thêm thẳng cột `shiftRecordId` vào bảng `DepositReceipt`.

```sql
CREATE TABLE DepositReceipt (
    receiptId VARCHAR(20) PRIMARY KEY,
    staffId VARCHAR(20) NOT NULL,
    shiftRecordId VARCHAR(20) NOT NULL,
    reservationDetailId VARCHAR(20) NOT NULL,
    depositAmount DECIMAL(18, 2) NOT NULL,
    paymentTime DATETIME NOT NULL,
    paymentMethod BIT NOT NULL,
    remarks NVARCHAR(255) NULL,

    CONSTRAINT FK_DepositReceipt_Staff
        FOREIGN KEY (staffId) REFERENCES Staff(staffId),

    CONSTRAINT FK_DepositReceipt_ShiftRecord
        FOREIGN KEY (shiftRecordId) REFERENCES ShiftRecord(shiftRecordId),

    CONSTRAINT FK_DepositReceipt_ReservationDetail
        FOREIGN KEY (reservationDetailId) REFERENCES ReservationDetail(reservationDetailId)
);
```

### 3.2. Bảng `RefundReceipt`

Thêm thẳng cột `shiftRecordId` vào bảng `RefundReceipt`.

```sql
CREATE TABLE RefundReceipt (
    refundId VARCHAR(20) PRIMARY KEY,
    staffId VARCHAR(20) NOT NULL,
    shiftRecordId VARCHAR(20) NOT NULL,
    receiptId VARCHAR(20) NOT NULL,
    refundAmount DECIMAL(18, 2) NOT NULL,
    refundDate DATETIME NOT NULL,
    refundMethod BIT NOT NULL,
    remarks NVARCHAR(255) NULL,

    CONSTRAINT FK_RefundReceipt_Staff
        FOREIGN KEY (staffId) REFERENCES Staff(staffId),

    CONSTRAINT FK_RefundReceipt_ShiftRecord
        FOREIGN KEY (shiftRecordId) REFERENCES ShiftRecord(shiftRecordId),

    CONSTRAINT FK_RefundReceipt_DepositReceipt
        FOREIGN KEY (receiptId) REFERENCES DepositReceipt(receiptId)
);
```

Ghi chú:

- `refundMethod` phải lấy theo `DepositReceipt.paymentMethod` của phiếu cọc gốc.
- Nếu phiếu cọc gốc là tiền mặt thì phiếu hoàn là tiền mặt.
- Nếu phiếu cọc gốc là chuyển khoản thì phiếu hoàn là chuyển khoản.
- Không tạo constraint ép hoàn tiền chỉ chuyển khoản.

### 3.3. Bảng `Invoice`

`Invoice.shiftRecordId` là ca thực hiện checkout/thanh toán hóa đơn, không phải ca nhận cọc.

Các cột liên quan cần có:

```sql
CREATE TABLE Invoice (
    invoiceId VARCHAR(20) PRIMARY KEY,
    shiftRecordId VARCHAR(20) NOT NULL,
    totalRoomCharge DECIMAL(18, 2) NOT NULL,
    totalServiceCharge DECIMAL(18, 2) NOT NULL,
    totalSurcharge DECIMAL(18, 2) NOT NULL,
    totalDiscount DECIMAL(18, 2) NOT NULL,
    totalDepositCollected DECIMAL(18, 2) NOT NULL,
    totalRefunded DECIMAL(18, 2) NOT NULL,
    netPayableAmount DECIMAL(18, 2) NOT NULL,
    paymentMethod BIT NOT NULL,

    CONSTRAINT FK_Invoice_ShiftRecord
        FOREIGN KEY (shiftRecordId) REFERENCES ShiftRecord(shiftRecordId)
);
```

Khi sửa `final.sql`, giữ nguyên các cột/FK khác đang cần cho hóa đơn.

## 4. Luồng thu cọc

Khi nhân viên thu cọc:

1. Tìm ca đang mở của nhân viên hiện tại.
2. Tạo `DepositReceipt`.
3. Lưu `staffId`.
4. Lưu `shiftRecordId`.
5. Lưu `paymentMethod`.
6. Không cộng vào doanh thu.

```sql
INSERT INTO DepositReceipt (
    receiptId,
    staffId,
    shiftRecordId,
    reservationDetailId,
    depositAmount,
    paymentTime,
    paymentMethod,
    remarks
) VALUES (
    @receiptId,
    @staffId,
    @shiftRecordId,
    @reservationDetailId,
    @depositAmount,
    @paymentTime,
    @paymentMethod,
    @remarks
);
```

Nếu thu cọc bằng PayOS:

```text
PayOS PAID -> hệ thống tự động xác nhận thu cọc
```

Không cho nhân viên tự bấm "Đã nhận chuyển khoản" đối với giao dịch PayOS.

## 5. Luồng hoàn tiền

Khi hủy phòng và cần hoàn tiền:

1. Lấy phiếu cọc gốc `DepositReceipt`.
2. Xác định `refundMethod = DepositReceipt.paymentMethod`.
3. Tìm ca đang mở của nhân viên xử lý.
4. Tạo `RefundReceipt`.
5. Lưu `staffId`.
6. Lưu `shiftRecordId`.
7. Lưu `refundMethod` đúng theo phương thức thu cọc.

```sql
INSERT INTO RefundReceipt (
    refundId,
    staffId,
    shiftRecordId,
    receiptId,
    refundAmount,
    refundDate,
    refundMethod,
    remarks
) VALUES (
    @refundId,
    @staffId,
    @shiftRecordId,
    @receiptId,
    @refundAmount,
    @refundDate,
    @refundMethodFromDepositReceipt,
    @remarks
);
```

Tác động:

```text
Công nợ/cọc ròng giảm
Nếu hoàn tiền mặt thì két tiền mặt giảm
Nếu hoàn chuyển khoản thì dòng tiền chuyển khoản ròng giảm
Doanh thu không đổi
```

## 6. Không hoàn khác phương thức thu cọc

Để tránh lệch số liệu thực tế khi báo cáo, app không cho hoàn tiền khác phương thức đã thu.

Ví dụ 1: thu cọc tiền mặt, hoàn tiền mặt.

```text
Ca A:
- Thu cọc tiền mặt 500.000
- DepositReceipt.paymentMethod = tiền mặt
- Két tiền mặt ca A tăng 500.000

Ca B:
- Hoàn cọc tiền mặt 500.000
- RefundReceipt.refundMethod = tiền mặt
- RefundReceipt.receiptId trỏ về phiếu cọc ca A
- Két tiền mặt ca B giảm 500.000
```

Ví dụ 2: thu cọc chuyển khoản, hoàn chuyển khoản.

```text
Ca A:
- Thu cọc chuyển khoản 500.000
- DepositReceipt.paymentMethod = chuyển khoản
- Dòng tiền chuyển khoản ca A tăng 500.000

Ca B:
- Hoàn cọc chuyển khoản 500.000
- RefundReceipt.refundMethod = chuyển khoản
- RefundReceipt.receiptId trỏ về phiếu cọc ca A
- Dòng tiền chuyển khoản ca B giảm 500.000
```

Không làm:

```text
Không thu cọc tiền mặt rồi hoàn chuyển khoản
Không thu cọc chuyển khoản rồi hoàn tiền mặt
Không cập nhật DepositReceipt.paymentMethod khi hoàn
Không xóa DepositReceipt cũ
Không coi hoàn tiền là doanh thu âm
```

## 7. Luồng checkout/thanh toán hóa đơn

Khi checkout:

1. Tìm ca đang mở của nhân viên thanh toán.
2. Tính tổng giá trị hóa đơn.
3. Lấy tổng tiền cọc đã thu.
4. Lấy tổng tiền cọc đã hoàn.
5. Tính tiền khách còn phải trả.
6. Lưu hóa đơn với `shiftRecordId` của ca checkout.

```text
grossInvoiceAmount =
    totalRoomCharge
  + totalServiceCharge
  + totalSurcharge
  - totalDiscount
```

```text
netPayableAmount =
    grossInvoiceAmount
  - totalDepositCollected
  + totalRefunded
```

## 8. Báo cáo ca

### 8.1. Doanh thu ca(tiền chưa khấu trừ tiền công nợ)

```text
Doanh thu ca =
SUM(totalRoomCharge + totalServiceCharge + totalSurcharge - totalDiscount)
WHERE Invoice.shiftRecordId = ca
```

Không lấy `netPayableAmount` làm doanh thu.

### 8.2. Tiền thực thu hóa đơn (tiền đã khấu trừ tiền công nợ)

```text
Tiền mặt thực thu hóa đơn =
SUM(netPayableAmount WHERE paymentMethod = cash)

Chuyển khoản thực thu hóa đơn =
SUM(netPayableAmount WHERE paymentMethod = transfer)
```

### 8.3. Tiền cọc thu trong ca

```text
Cọc tiền mặt trong ca =
SUM(DepositReceipt.depositAmount WHERE shiftRecordId = ca AND paymentMethod = cash)

Cọc chuyển khoản trong ca =
SUM(DepositReceipt.depositAmount WHERE shiftRecordId = ca AND paymentMethod = transfer)
```

### 8.4. Hoàn tiền trong ca

```text
Hoàn tiền mặt trong ca =
SUM(RefundReceipt.refundAmount WHERE shiftRecordId = ca AND refundMethod = cash)

Hoàn tiền chuyển khoản trong ca =
SUM(RefundReceipt.refundAmount WHERE shiftRecordId = ca AND refundMethod = transfer)
```

### 8.5. Phiếu chi trong ca

```text
Phiếu chi chuyển khoản trong ca =
SUM(ExpenseVoucher.amount WHERE shiftRecordId = ca)
```

## 9. Két tiền mặt

```text
Két tiền mặt dự kiến =
    tiền định mức đầu ca
  + tiền mặt thực thu hóa đơn trong ca
  + tiền mặt thu cọc trong ca
  - tiền mặt hoàn cọc trong ca
```

Ví dụ:

```text
Tiền định mức đầu ca: 1.000.000
Thu cọc tiền mặt: 500.000
Thu hóa đơn tiền mặt: 1.500.000
Hoàn cọc tiền mặt: 200.000

Két tiền mặt dự kiến = 2.800.000
```

## 10. Dòng tiền chuyển khoản

```text
Thu chuyển khoản =
    tiền chuyển khoản thực thu hóa đơn
  + tiền cọc chuyển khoản
```

```text
Chi chuyển khoản =
    hoàn tiền chuyển khoản
  + phiếu chi chuyển khoản
```

```text
Dòng tiền chuyển khoản ròng =
    Thu chuyển khoản
  - Chi chuyển khoản
```

## 11. Công nợ/cọc ròng

```text
Cọc ròng trong ca =
    tổng tiền cọc thu trong ca
  - tổng tiền hoàn cọc trong ca
```

Có thể tách:

```text
Cọc tiền mặt
Cọc chuyển khoản
Hoàn cọc tiền mặt
Hoàn cọc chuyển khoản
Cọc ròng
```

## 12. UI đề xuất

### 12.1. Tổng quan nhân viên đang trực

Nên hiển thị:

```text
Doanh thu hóa đơn
Tiền thực thu hóa đơn
Cọc tiền mặt
Cọc chuyển khoản
Hoàn cọc tiền mặt
Hoàn cọc chuyển khoản
Dòng tiền chuyển khoản ròng
Két tiền mặt dự kiến hiện tại
```

### 12.2. Khi bấm bàn giao ca

Nên hiển thị:

```text
Thông tin ca
Doanh thu hóa đơn
Tiền thực thu hóa đơn
Cọc thu trong ca
Hoàn cọc trong ca
Dòng tiền chuyển khoản ròng
Két tiền mặt dự kiến
Két tiền mặt thực tế
Chênh lệch két
Ghi chú bàn giao
```

Sau khi xác nhận bàn giao:

```text
Lưu két tiền mặt thực tế
Lưu chênh lệch két
Lưu ghi chú bàn giao
Đóng ca hiện tại
Không cho sửa phiếu thu/phiếu hoàn/hóa đơn đã thuộc ca đã đóng nếu không có quyền quản lý
```

## 13. Service/DAO cần sửa

### 13.1. DepositReceipt

- Thêm `shiftRecordId`.
- Khi insert deposit, lấy ca đang mở của nhân viên và gán `shiftRecordId`.
- Tất cả insert/select mapper phải có `shiftRecordId`.

### 13.2. RefundReceipt

- Thêm `shiftRecordId`.
- Khi insert refund, lấy ca đang mở của nhân viên và gán `shiftRecordId`.
- `refundMethod = DepositReceipt.paymentMethod`.
- Tất cả insert/select mapper phải có `shiftRecordId`.

### 13.3. Invoice

- Đảm bảo `Invoice.shiftRecordId` là ca checkout.
- Báo cáo doanh thu lấy gross hóa đơn.
- Báo cáo thực thu lấy `netPayableAmount`.

## 14. Tránh lỗi tính trùng

Sai:

```text
Ca nhận cọc: cộng 500.000 vào doanh thu
Ca checkout: cộng 2.000.000 vào doanh thu
Tổng doanh thu = 2.500.000
```

Đúng:

```text
Ca nhận cọc: doanh thu = 0, cọc = 500.000
Ca checkout: doanh thu = 2.000.000, thực thu = 1.500.000
Tổng doanh thu = 2.000.000
```

Sai:

```text
Thu cọc tiền mặt nhưng hoàn chuyển khoản
```

Đúng:

```text
Thu cọc tiền mặt thì hoàn tiền mặt
Thu cọc chuyển khoản thì hoàn chuyển khoản
```

## 15. Thứ tự triển khai đề xuất

1. Cập nhật `final.sql`:

   - Thêm `shiftRecordId` vào `DepositReceipt`.
   - Thêm `shiftRecordId` vào `RefundReceipt`.
   - Không thêm constraint ép hoàn tiền chỉ chuyển khoản.
2. Cập nhật entity/DTO/DAO:

   - `DepositReceipt`.
   - `RefundReceipt`.
   - Query báo cáo ca.
3. Cập nhật service thu cọc:

   - Lưu `shiftRecordId`.
   - Lưu đúng `paymentMethod`.
4. Cập nhật service hoàn tiền:

   - Lấy phiếu cọc gốc.
   - Gán `refundMethod = paymentMethod` của phiếu cọc gốc.
   - Lưu `shiftRecordId`.
5. Cập nhật service checkout:

   - Tính đúng `grossInvoiceAmount`.
   - Tính đúng `netPayableAmount`.
6. Cập nhật báo cáo ca:

   - Tách doanh thu, thực thu, cọc, hoàn, chuyển khoản, két tiền mặt.
7. Thêm test:

   - Thu cọc tiền mặt tăng két.
   - Hoàn cọc tiền mặt giảm két.
   - Thu cọc chuyển khoản tăng dòng tiền chuyển khoản.
   - Hoàn cọc chuyển khoản giảm dòng tiền chuyển khoản.
   - Checkout có cọc trước: doanh thu = gross, thực thu = net.

## 16. Kết luận

Hướng làm chốt:

```text
DepositReceipt.shiftRecordId -> biết ca nhận cọc
RefundReceipt.shiftRecordId -> biết ca hoàn tiền
RefundReceipt.refundMethod = DepositReceipt.paymentMethod
Invoice.shiftRecordId -> biết ca checkout
Doanh thu -> tính theo gross hóa đơn
Tiền thực thu -> tính theo netPayable
Cọc -> công nợ/dòng tiền riêng
Két tiền mặt -> cộng tiền mặt thu, trừ tiền mặt hoàn
Dòng tiền chuyển khoản -> cộng chuyển khoản thu, trừ chuyển khoản hoàn/phiếu chi
```

## 17. Các yêu cầu bổ sung từ `ThingsNeedToFix.md`

Các điểm dưới đây là phần đã đối chiếu với tài liệu `ThingsNeedToFix.md`. Những mục đã có ở phần trên thì chỉ ghi rõ lại để tránh hiểu sai khi triển khai.

### 17.1. Nút bàn giao ca phải có xác nhận

Khi nhân viên bấm `Bàn giao ca`, app chỉ mở màn hình kiểm tra số liệu, chưa được đóng ca ngay.

Luồng đúng:

```text
Bấm Bàn giao ca
-> hiển thị form đối soát
-> nhân viên kiểm tra số liệu
-> bấm Xác nhận thông tin
-> gửi OTP cho ca sau
-> ca sau nhập OTP đúng
-> hệ thống mới đóng ca
```

Nếu nhân viên bấm `Đóng` trên form bàn giao:

```text
Chỉ đóng form
Không đóng ca
Không ghi actualCloseTime
Không chuyển trạng thái bàn giao
```

### 17.2. Công nợ/cọc còn hiệu lực phải được chuyển tiếp cho ca sau

Công nợ/cọc không kết thúc theo ca. Nếu ca A thu cọc nhưng khách chưa checkout/hủy, thì phần cọc còn hiệu lực phải tiếp tục hiển thị cho ca sau.

Khái niệm cần dùng:

```text
Cọc đã thu = tổng DepositReceipt
Cọc đã hoàn = tổng RefundReceipt
Cọc còn hiệu lực = cọc đã thu - cọc đã hoàn
```

Khi bàn giao ca:

```text
Ca A hiển thị:
- Cọc thu trong ca A
- Hoàn cọc trong ca A
- Cọc ròng phát sinh trong ca A
- Cọc còn hiệu lực cần bàn giao cho ca sau
```

Ca B nhận ca phải thấy:

```text
Cọc còn hiệu lực từ các ca trước
```

Phần này không phải doanh thu. Đây là khoản khách sạn đang giữ của khách và sẽ được trừ khi checkout hoặc hoàn khi hủy.

### 17.3. Hoàn tiền phải trừ công nợ tương ứng

Khi tạo `RefundReceipt`, hệ thống phải trừ công nợ/cọc tương ứng.

```text
Cọc còn hiệu lực =
    tổng cọc đã thu
  - tổng cọc đã hoàn
```

Ví dụ:

```text
Thu cọc: 1.500.000
Hoàn cọc: 500.000
Cọc còn hiệu lực: 1.000.000
```

Khi checkout:

```text
netPayableAmount =
    grossInvoiceAmount
  - 1.000.000
```

### 17.4. Xác nhận đặt phòng/chuyển cọc phải hiện thông báo thành công

Sau khi xác nhận thu cọc thành công, app phải hiển thị form/panel thông báo rõ ràng.

Áp dụng cho:

```text
Thu cọc tiền mặt thành công
PayOS báo PAID và hệ thống ghi nhận cọc thành công
Thu thêm cọc do đổi phòng/nâng phòng thành công
```

Nội dung nên hiển thị:

```text
Thanh toán thành công
Đã ghi nhận thanh toán cọc [số tiền] bằng [tiền mặt/chuyển khoản].
```

Không chỉ đổi label trong form, vì nhân viên dễ không biết hệ thống đã ghi nhận xong.

### 17.5. Giờ nhận phòng dự kiến khi đã qua giờ tiêu chuẩn

Khi tạo đặt phòng theo đêm, nếu hôm nay đã qua giờ nhận phòng tiêu chuẩn thì field `giờ nhận phòng dự kiến` phải mặc định sang ngày tiếp theo.

Ví dụ:

```text
Giờ nhận phòng tiêu chuẩn theo đêm: 14:00
Hiện tại: 16:30 ngày 23/05
Ngày nhận dự kiến mặc định: 24/05 14:00
```

Nếu hiện tại chưa qua giờ nhận phòng tiêu chuẩn:

```text
Hiện tại: 10:00 ngày 23/05
Ngày nhận dự kiến mặc định: 23/05 14:00
```

Mục tiêu: tránh tạo phiếu đặt trước với thời gian nhận phòng đã nằm trong quá khứ.

### 17.6. `staffId` và `shiftRecordId` trong phiếu thu/phiếu hoàn

Không nên xóa hoàn toàn `staffId`.

Nên lưu cả hai:

```text
staffId       -> biết nhân viên thao tác
shiftRecordId -> biết ca chịu trách nhiệm tiền
```

Khi báo cáo ca, ưu tiên gom theo:

```text
shiftRecordId
```

Khi truy trách nhiệm thao tác, dùng:

```text
staffId
```

Vì vậy yêu cầu "sửa staffId thành shiftRecordId" nên hiểu là:

```text
Bổ sung shiftRecordId và dùng shiftRecordId làm khóa báo cáo ca.
Không bỏ staffId nếu vẫn cần biết ai thao tác.
```

### 17.7. Công thức hóa đơn tổng hợp

Công thức đã chốt:

```text
Tổng thanh toán còn phải thu =
    tiền phòng
  + tiền dịch vụ
  + tiền phụ thu
  - tiền khuyến mãi
  - (tiền cọc - tiền hoàn)
```

Tương đương:

```text
netPayableAmount =
    grossInvoiceAmount
  - totalDepositCollected
  + totalRefunded
```

Trong đó:

```text
grossInvoiceAmount =
    tiền phòng
  + tiền dịch vụ
  + tiền phụ thu
  - tiền khuyến mãi
```

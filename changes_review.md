# Review thay đổi theo `fix.md`

Ngày review: 07/05/2026

## 1. Tóm tắt thay đổi đã thực hiện

Đợt chỉnh sửa này tập trung vào các mục ưu tiên trong `fix.md`:

1. Giảm vi phạm kiến trúc Controller -> Service -> DAO.
2. Thay placeholder phụ thu tài sản bằng flow ghi dữ liệu thật.
3. Bổ sung xử lý NoShow có lập hóa đơn giữ 100% cọc khi đủ điều kiện.
4. Bổ sung các service API nhỏ để controller không còn tự gọi DAO.

Các thay đổi đã được compile toàn bộ `src/main/java` bằng `javac` và pass.

## 2. File đã chỉnh

### 2.1 Service quản trị

File:

- `src/main/java/com/levitim/services/impl/AdministrationService.java`

Thay đổi:

- Thêm `IRoomTypeDAO` vào service để màn cấu hình phụ thu lấy danh sách loại phòng qua service.
- Thêm `findStaffById(String staffId)` để các controller/auth/shell lấy thông tin nhân viên mà không gọi `StaffDAO` trực tiếp.
- Thêm `listAccountStaffIds()` để `AccountListController` lọc nhân viên chưa có tài khoản mà không gọi `UserAccountDAO`.
- Thêm `listRoomTypesOrdered()` để `SurchargeHubController` không gọi `RoomTypeDAO` trực tiếp.

Đánh giá:

- Đúng hướng theo mục 3.1 của `fix.md`.
- Service này hiện hơi rộng trách nhiệm, nhưng phù hợp với cấu trúc project hiện tại vì các màn admin đã dùng chung `AdministrationService`.

### 2.2 Guest service

File:

- `src/main/java/com/levitim/services/interfaces/IGuestService.java`
- `src/main/java/com/levitim/services/impl/GuestService.java`

Thay đổi:

- Thêm `reservationExists(String reservationId)`.
- `CustomerListController` dùng method này thay vì gọi `ReservationDAO.findById(...)`.

Đánh giá:

- Loại bỏ direct DAO call khỏi controller.
- Logic kiểm tra mã phiếu đặt phòng vẫn nằm trong service và reuse được cho các flow import/gửi mẫu Excel.

### 2.3 Booking service

File:

- `src/main/java/com/levitim/services/interfaces/IBookingService.java`
- `src/main/java/com/levitim/services/impl/BookingService.java`

Thay đổi phụ thu tài sản:

- Thêm `listCompensatableRoomAssets()`.
- Thêm `recordDamageSurcharge(...)`.
- Khi ghi phụ thu, service:
  - kiểm tra `reservationDetailId`, `staffId`, danh sách dòng;
  - chỉ cho ghi khi chi tiết đang `CheckedIn` hoặc `CheckingOut`;
  - đọc `RoomAsset` để lấy đơn giá snapshot;
  - tạo `SurchargeRecord`;
  - tạo nhiều dòng `DamageSurchargeDetail`.

Thay đổi NoShow:

- Giữ method cũ `markNoShowPreBookedDetail(String reservationDetailId)` để không phá code cũ.
- Thêm overload `markNoShowPreBookedDetail(String reservationDetailId, String staffId)`.
- Khi chi tiết đặt trước đang `Pending` được đánh dấu `NoShow`:
  - cập nhật `ReservationDetail.statusRD = NoShow`;
  - trả phòng về `Vacant`;
  - nếu toàn bộ chi tiết trong phiếu đều `NoShow` hoặc `Cancelled`, cập nhật `Reservation.statusReservation = NoShow`;
  - nếu có `staffId`, tạo hóa đơn giữ 100% cọc qua `issueNoShowDepositInvoiceIfNeeded(...)`.

Đánh giá:

- Phụ thu tài sản đã đi qua service và ghi đúng các bảng có sẵn.
- NoShow đã bỏ thông báo “chưa triển khai” và có hóa đơn snapshot giữ cọc.
- Hóa đơn NoShow hiện chỉ lập khi toàn bộ phiếu đã ở trạng thái kết thúc kiểu `NoShow`/`Cancelled`, tránh lập hóa đơn quá sớm khi còn phòng khác chưa xử lý.

### 2.4 Booking controller

File:

- `src/main/java/com/levitim/controller/booking/BookingController.java`

Thay đổi:

- Bỏ `StaffDAO` trực tiếp, dùng `AdministrationService.findStaffById(...)`.
- `performNoShow(...)` truyền `staffId` vào service để có thể lập hóa đơn NoShow.
- Thay `showDamageSurchargePlaceholder()` bằng `showDamageSurchargeDialog(...)`.
- Menu “Phụ thu” ở Walk-in/Gantt gọi dialog mới.
- Dialog hiện danh mục tài sản bồi thường và cho nhập nhiều dòng theo mẫu:

```text
AS001=2
AS002=1
```

Đánh giá:

- Flow phụ thu tài sản đã có UI nhập liệu thật, dù còn đơn giản.
- Dữ liệu nhập được parse thành `DamageSurchargeOrderLine` và chuyển xuống service.

### 2.5 Các controller khác

File:

- `src/main/java/com/levitim/controller/admin/AccountListController.java`
- `src/main/java/com/levitim/controller/admin/SurchargeHubController.java`
- `src/main/java/com/levitim/controller/customer/CustomerListController.java`
- `src/main/java/com/levitim/controller/auth/LoginController.java`
- `src/main/java/com/levitim/controller/auth/LoginLoadingController.java`
- `src/main/java/com/levitim/controller/shell/MainShellController.java`

Thay đổi:

- Bỏ các field DAO trực tiếp được nêu trong `fix.md`.
- Chuyển lookup nhân viên, tài khoản, loại phòng, phiếu đặt phòng qua service tương ứng.

Đánh giá:

- Rà bằng `Select-String` trong `src/main/java/com/levitim/controller`: không còn mẫu `new *DAO` hoặc `DAO(...)` trong controller.

## 3. Kiểm tra đã chạy

### 3.1 Maven

Không chạy được:

```text
mvn : The term 'mvn' is not recognized ...
```

Máy hiện không có `mvn` trong `PATH` và project không có Maven wrapper (`mvnw`).

### 3.2 Javac toàn project

Đã compile toàn bộ `src/main/java` bằng `javac` với classpath từ:

- `target/classes`
- các `.jar` trong `%USERPROFILE%\.m2\repository`

Kết quả:

```text
1 warning
Note: ... DocumentOverviewController.java uses unchecked or unsafe operations.
```

Không có lỗi compile.

Warning còn lại không phát sinh từ thay đổi đợt này.

## 4. Những điểm đã giải quyết so với `fix.md`

### 4.1 Controller gọi DAO trực tiếp

Đã xử lý các controller được liệt kê:

- `BookingController`: bỏ `StaffDAO`.
- `SurchargeHubController`: bỏ `RoomTypeDAO`.
- `MainShellController`: bỏ `StaffDAO`.
- `CustomerListController`: bỏ `ReservationDAO`.
- `LoginController`: bỏ `StaffDAO`.
- `LoginLoadingController`: bỏ `StaffDAO`.
- `AccountListController`: bỏ `StaffDAO`, `UserAccountDAO`.

### 4.2 Phụ thu hư hại tài sản

Đã thay placeholder bằng flow ghi dữ liệu:

- UI nhập nhiều tài sản + số lượng.
- Service validate trạng thái chi tiết đặt phòng.
- Lưu `SurchargeRecord`.
- Lưu `DamageSurchargeDetail`.
- Đơn giá lấy snapshot từ `RoomAsset.compensationPrice`.

### 4.3 NoShow + hóa đơn giữ cọc

Đã bổ sung:

- NoShow nhận `staffId`.
- Khi toàn bộ phiếu đã NoShow/Cancelled thì lập hóa đơn giữ 100% cọc.
- Có dòng `InvoiceDetail` mô tả giữ cọc NoShow theo từng phòng.

## 5. Rủi ro / điểm cần xem tiếp

### 5.1 NoShow chưa có scheduler tự động lúc 12:00 hôm sau

`fix.md` yêu cầu tác vụ tự động chuyển NoShow hàng loạt sau 12:00 hôm sau.

Đợt này mới xử lý khi người dùng bấm thao tác NoShow từ UI. Chưa có scheduler/background job.

Đề xuất bước tiếp:

- Thêm service method batch, ví dụ `markOverduePendingPreBookedAsNoShow(...)`.
- Gọi từ scheduler khi app khởi động hoặc theo timer.
- Cần quyết định staff/shift dùng để lập hóa đơn tự động.

### 5.2 NoShow cập nhật trạng thái trước khi lập hóa đơn

Luồng hiện tại:

1. Cập nhật `ReservationDetail = NoShow`.
2. Cập nhật phòng về `Vacant`.
3. Nếu toàn bộ phiếu đã kết thúc, lập hóa đơn NoShow.

Nếu bước lập hóa đơn lỗi vì không có ca làm mở, trạng thái NoShow vẫn đã được cập nhật.

Đề xuất:

- Nếu nghiệp vụ bắt buộc “NoShow và invoice phải atomic”, cần gom các DAO call trong một transaction.
- Hiện kiến trúc DAO đang tự mở connection từng method nên chưa hỗ trợ transaction xuyên DAO.

### 5.3 Phụ thu tài sản chưa được cộng vào hóa đơn checkout

Đã ghi được `SurchargeRecord` và `DamageSurchargeDetail`, nhưng luồng `issueInvoiceAndPay(...)` vẫn là snapshot tối thiểu và chưa cộng phụ thu tài sản vào `Invoice.totalSurcharge`.

Đây là phần còn lại của mục 3.3 / 2.4 trong `fix.md`.

Đề xuất:

- Thêm DAO query tổng phụ thu theo `reservationId`.
- Khi lập hóa đơn checkout, cộng:
  - phụ thu thời gian;
  - phụ thu tài sản;
  - dịch vụ;
  - cọc/hoàn/giảm giá.

### 5.4 UI phụ thu tài sản còn dạng nhập text

Dialog hiện dùng `TextInputDialog`, nhập theo mẫu `assetId=số lượng`.

Ưu điểm:

- Nhẹ, ít đụng FXML.
- Hoạt động được ngay với nhiều dòng.

Hạn chế:

- Dễ nhập sai mã tài sản.
- Chưa có spinner/số lượng theo từng dòng.
- Chưa có preview tổng tiền.

Đề xuất:

- Làm overlay/form riêng có bảng tài sản, spinner số lượng, tổng tiền realtime.

### 5.5 Chưa xử lý phụ thu trả trễ walk-in theo công thức mục O

Đợt này chưa hoàn thiện công thức:

```text
(n // 60 + 1) * giá giờ
```

với ngưỡng 15 phút snapshot.

Đây vẫn là item còn mở trong `fix.md`.

## 6. Kết luận review

Thay đổi hiện tại đã cải thiện rõ 3 điểm:

- controller không còn gọi DAO trực tiếp ở các màn bị audit;
- phụ thu tài sản không còn placeholder, đã có persist thật;
- NoShow đã có cơ chế lập hóa đơn giữ 100% cọc khi thao tác thủ công.

Tuy nhiên, để đạt đầy đủ toàn bộ `fix.md`, các phần còn cần làm tiếp là:

1. Scheduler NoShow tự động.
2. Transaction cho các nghiệp vụ nhiều bước như NoShow + invoice.
3. Tổng hợp hóa đơn checkout đầy đủ phụ thu/dịch vụ/cọc/hoàn/giảm giá.
4. UI phụ thu tài sản dạng form chuẩn thay vì nhập text.
5. Phụ thu trả trễ walk-in theo đúng công thức mục O.

# LeViTiM Hotel - Bản đồ nghiệp vụ source

Tài liệu này mô tả lại vai trò của toàn bộ `src` theo source hiện tại và schema `docs/final.sql`.

## 1. Mục tiêu hệ thống

Ứng dụng là hệ thống quản lý khách sạn bằng JavaFX + SQL Server. Source xử lý các nhóm nghiệp vụ:

- Đăng nhập, quên mật khẩu, phân quyền `USER` / `ADMIN`.
- Quản lý phòng, loại phòng, bảng giá, trạng thái phòng.
- Đặt phòng trước, khách vãng lai, nhận phòng, checkout sớm, checkout cuối.
- Thu cọc, hoàn cọc, hủy phòng, no-show, đổi phòng, gia hạn lưu trú.
- Gọi dịch vụ, phụ thu thời gian, phụ thu hư hại tài sản.
- Thanh toán hóa đơn cuối theo phiếu đặt phòng.
- Dashboard, thống kê doanh thu, tra cứu chứng từ, xuất hóa đơn PDF.
- Lễ tân mở ca, đóng ca, bàn giao ca, xem lịch ca.
- Quản trị nhân viên, tài khoản, dịch vụ, khuyến mãi, ca làm, phụ thu.

## 2. Schema, enum và cấu trúc model

Nguồn bảng chính nằm trong `docs/final.sql`. Source hiện có đủ bộ entity/DAO/interface/DTO theo các bảng nghiệp vụ chính:

| Bảng/entity | DAO | DTO | Vai trò |
|---|---|---|---|
| `RoomType` | `RoomTypeDAO` | `RoomTypeDTO` | Loại phòng, sức chứa, trạng thái kinh doanh. |
| `Room` | `RoomDAO` | `RoomDTO` | Phòng, tên phòng, loại phòng, trạng thái phòng. |
| `RoomRate` | `RoomRateDAO` | `RoomRateDTO` | Giá phòng theo loại, loại thuê, thời gian hiệu lực. |
| `ExtraService` | `ExtraServiceDAO` | `ExtraServiceDTO` | Dịch vụ bán thêm, giá, tồn kho. |
| `Promotion` | `PromotionDAO` | `PromotionDTO` | Khuyến mãi tự động theo ngưỡng tiền. |
| `Staff` | `StaffDAO` | `StaffDTO` | Nhân viên, chức vụ, hợp đồng. |
| `UserAccount` | `UserAccountDAO` | `UserAccountDTO` | Tài khoản đăng nhập, role. |
| `Guest` | `GuestDAO` | `GuestDTO` | Hồ sơ khách, CCCD, email, điện thoại. |
| `SurchargePolicy` | `SurchargePolicyDAO` | `SurchargePolicyDTO` | Chính sách phụ thu sớm/muộn. |
| `RoomAsset` | `RoomAssetDAO` | `RoomAssetDTO` | Tài sản trong phòng, giá đền bù. |
| `Shift` | `ShiftDAO` | `ShiftDTO` | Danh mục ca làm. |
| `CashFloatConfig` | `CashFloatConfigDAO` | `CashFloatConfigDTO` | Tiền định mức đầu ca. |
| `ShiftRecord` | `ShiftRecordDAO` | `ShiftRecordDTO` | Ca làm thực tế, bàn giao, doanh thu ca. |
| `Reservation` | `ReservationDAO` | `ReservationDTO` | Phiếu đặt phòng tổng. |
| `ReservationDetail` | `ReservationDetailDAO` | `ReservationDetailDTO` | Mỗi phòng trong phiếu đặt. |
| `GuestDetail` | `GuestDetailDAO` | `GuestDetailDTO` | Khách gắn với phiếu/phòng, leader/member. |
| `SurchargeRecord` | `SurchargeRecordDAO` | `SurchargeRecordDTO` | Phiếu phụ thu tổng. |
| `TimeSurchargeDetail` | `TimeSurchargeDetailDAO` | `TimeSurchargeDetailDTO` | Chi tiết phụ thu thời gian. |
| `DamageSurchargeDetail` | `DamageSurchargeDetailDAO` | `DamageSurchargeDetailDTO` | Chi tiết phụ thu tài sản. |
| `StayExtension` | `StayExtensionDAO` | `StayExtensionDTO` | Phiếu gia hạn lưu trú. |
| `DepositReceipt` | `DepositReceiptDAO` | `DepositReceiptDTO` | Phiếu thu cọc. |
| `RoomChangeRecord` | `RoomChangeRecordDAO` | `RoomChangeRecordDTO` | Phiếu đổi phòng. |
| `ExpenseVoucher` | `ExpenseVoucherDAO` | `ExpenseVoucherDTO` | Phiếu chi. |
| `ServiceUsage` | `ServiceUsageDAO` | `ServiceUsageDTO` | Dịch vụ đã gọi theo phòng. |
| `RefundReceipt` | `RefundReceiptDAO` | `RefundReceiptDTO` | Phiếu hoàn tiền. |
| `Invoice` | `InvoiceDAO` | `InvoiceDTO` | Hóa đơn tổng. |
| `InvoiceDetail` | `InvoiceDetailDAO` | `InvoiceDetailDTO` | Dòng chi tiết hóa đơn. |

`BusinessEnums.java` gom enum/rule dùng chung từ `CHECK` trong SQL:

- Trạng thái phòng: `Vacant`, `Reserved`, `Occupied`, `Dirty`, `Cleaning`, `Maintenance`.
- Trạng thái chi tiết đặt phòng: `Pending`, `CheckedIn`, `CheckingOut`, `CheckedOut`, `Cancelled`, `NoShow`.
- Trạng thái phiếu đặt: `Pending`, `Cancelled`, `CheckedIn`, `CheckedOut`, `NoShow`.
- Loại booking: `PreBooked`, `WalkIn`.
- Role khách: `LEADER`, `MEMBER`.
- Loại dòng hóa đơn: `RoomCharge`, `ServiceCharge`, `TimeSurcharge`, `DamageCharge`, `Deposit`, `Refund`, `RoomChangeCharge`.
- Đơn vị: `Hour`, `Night`, `Item`.
- Rule đặt trước: phải tạo trước giờ nhận ít nhất 2 giờ.
- Rule nhận phòng sớm: được check-in trước giờ dự kiến tối đa 2 giờ.

## 3. App, config, utils

- `AppLauncher`: entry point chạy JavaFX.
- `MainApp`: load scene chính, đổi root view.
- `DatabaseConnection`: tạo kết nối JDBC SQL Server.
- `EnvReader`: đọc cấu hình `.env`.
- `TransferDisplayConfig`: thông tin ngân hàng/QR khi thu cọc, thanh toán.
- `ViewRoutes`: khai báo đường dẫn FXML.
- `AdminUiGuard`: ẩn/chặn UI theo quyền.
- `BookingIds`: sinh mã chứng từ theo prefix.
- `SessionManager`: giữ tài khoản/staff đang đăng nhập.
- `PasswordUtils`: hash/verify mật khẩu.
- `ModalUtils`: dialog cảnh báo/xác nhận.
- `QrCodeUtil`: tạo ảnh QR chuyển khoản.
- `JdbcFriendlyMessages`: đổi lỗi JDBC thành thông báo dễ hiểu.
- `EmailUtils`, `GuestReplyInboxFetcher`: gửi/đọc email phục vụ OTP, import khách, bàn giao ca.
- `GuestExcelTemplateUtil`, `GuestImportInstructionDocxUtil`, `ExcelCellGuards`: tạo/đọc/validate file Excel khách.

## 4. FXML và controller

### Auth

- `LoginView.fxml` + `LoginController`: nhập user/password, gọi `AuthService`, lưu `SessionManager`, chuyển shell.
- `LoginLoadingView.fxml` + `LoginLoadingController`: màn hình loading sau login.
- `ForgotPasswordView.fxml` + `ForgotPasswordController`: gửi OTP email, xác nhận OTP, đổi mật khẩu.

### Shell

- `MainShellView.fxml` + `MainShellController`: layout chính, điều hướng dashboard/booking/phòng/khách/hóa đơn/chứng từ/lễ tân/admin. Role `USER` chỉ thấy nghiệp vụ lễ tân; role `ADMIN` thấy thêm quản trị.

### Booking

- `BookingView.fxml` + `BookingController`: màn hình booking tổng hợp.
- Các vùng chính:
  - Tạo phiếu đặt phòng/khách vãng lai.
  - Danh sách phiếu đặt dạng timeline/Gantt.
  - Nhận phòng hôm nay.
  - Trả phòng/checkout sớm: hiển thị tất cả phòng đang ở (`CheckedIn`, `CheckingOut`) và no-show đủ điều kiện, không còn chờ đúng ngày trả dự kiến.
  - Khách vãng lai/phòng trống.
  - Dịch vụ phòng đang ở.
  - Đổi phòng.
  - Gia hạn lưu trú.
  - Thu cọc, hóa đơn checkout, phụ thu tài sản.
- Controller chỉ điều phối UI, validate input cơ bản, gọi `BookingService`, render card/modal.

### Reception

- `ReceptionistDashboardView.fxml` + `ReceptionistDashboardController`: tổng quan ca lễ tân, mở/đóng ca, bàn giao OTP, danh sách check-in/check-out. Khi xem ca trước chỉ hiện mã ca, nhân viên, ghi chú.
- `ReceptionistRoomView.fxml` + `ReceptionistRoomController`: card phòng cho lễ tân, trạng thái phòng, thao tác nhanh.
- `ReceptionistScheduleView.fxml` + `ReceptionistScheduleController`: xem lịch ca theo ngày/khoảng ngày.

### Room, Customer, Invoice, Document, Dashboard

- `RoomListView.fxml` + `RoomListController`: CRUD phòng, loại phòng, bảng giá, bật/tắt hoạt động.
- `CustomerListView.fxml` + `CustomerListController`: CRUD khách, import/export Excel, đọc email phản hồi.
- `InvoiceListView.fxml` + `InvoiceListController`: tra cứu hóa đơn, xem dòng hóa đơn, xuất PDF.
- `DocumentOverviewView.fxml` + `DocumentOverviewController`: tra cứu phiếu đặt, phiếu thu cọc, phiếu đổi phòng, phiếu gia hạn, phiếu hoàn.
- `DashboardHomeView.fxml` + `DashboardHomeController`: KPI phòng/doanh thu/khách/hóa đơn, biểu đồ tháng, check-in/out.

### Admin

- `AccountListView.fxml` + `AccountListController`: tạo/tìm tài khoản, role.
- `StaffListView.fxml` + `StaffListController`: quản lý nhân viên.
- `ServiceCatalogView.fxml` + `ServiceCatalogController`: dịch vụ, tồn kho.
- `PromoCatalogView.fxml` + `PromoCatalogController`: khuyến mãi.
- `ShiftCatalogView.fxml` + `ShiftCatalogController`: ca làm, phân ca, tiền định mức.
- `SurchargeHubView.fxml` + `SurchargeHubController`: chính sách phụ thu, tài sản phòng.
- `StatisticsDashboardView.fxml` + `StatisticsDashboardController`: thống kê doanh thu theo ngày, nhân viên, ca, dịch vụ, loại phòng.

## 5. Service layer và logic xử lý

### `AuthService`

- Đăng nhập bằng username/password.
- Verify mật khẩu qua `PasswordUtils`.
- Sinh/lưu OTP reset mật khẩu theo email.
- Đổi mật khẩu sau khi OTP hợp lệ.

### `BookingService`

Đây là core nghiệp vụ đặt phòng.

Luồng tạo phiếu:

1. UI chọn phòng, khách, giờ nhận/trả, loại phiếu.
2. `estimateStayForRooms` đọc `Room`, `RoomRate`, tính tiền phòng.
3. `PreBooked` bắt buộc `expectedCheckIn >= now + 2 giờ`.
4. `WalkIn` chỉ được tạo 1 phòng/phiếu, vào luôn trạng thái `CheckedIn`.
5. Ghi `Reservation`, mỗi phòng ghi 1 `ReservationDetail`.
6. `PreBooked`: phòng -> `Reserved`, detail -> `Pending`.
7. `WalkIn`: phòng -> `Occupied`, detail -> `CheckedIn`, set `actualCheckInTime`.
8. Ghi `GuestDetail`; đặt trước phải có đúng 1 `LEADER`, còn lại `MEMBER`; walk-in để role null.

Luồng thu cọc:

1. UI dựng các dòng cọc dự kiến theo từng `ReservationDetail`.
2. `replaceDepositReceiptDrafts` lưu draft nếu cần.
3. Khi xác nhận, `collectDeposit` ghi `DepositReceipt`.
4. Thu cọc có thể là tiền mặt hoặc chuyển khoản/QR.

Luồng nhận phòng đặt trước:

1. Chỉ nhận phòng khi detail đang `Pending`.
2. Cho phép nhận sớm tối đa 2 giờ trước `expectedCheckIn`.
3. Nếu nhận sớm rơi vào policy `EarlyCheckIn`, ghi `SurchargeRecord` + `TimeSurchargeDetail`.
4. Detail -> `CheckedIn`, phòng -> `Occupied`.

Luồng checkout sớm/từng phòng:

1. GUI checkout hiển thị toàn bộ phòng đang ở (`CheckedIn`) và phòng đang kiểm tra (`CheckingOut`), không lọc theo ngày trả dự kiến.
2. Bấm `Kiểm tra phòng`: `startRoomInspection`.
3. Service kiểm tra detail phải là `CheckedIn`.
4. Set `actualCheckOutTime = now`, detail -> `CheckingOut`.
5. Nếu checkout muộn hơn dự kiến, tự ghi phụ thu muộn theo policy.
6. Bấm `Trả phòng`: `completeCheckout`.
7. Service yêu cầu detail đang `CheckingOut`.
8. Detail -> `CheckedOut`, phòng -> `Dirty`.
9. Phiếu tổng chưa thanh toán ngay nếu còn phòng khác chưa trả.

Luồng thanh toán cuối:

1. Chỉ lập hóa đơn cuối khi cùng phiếu có ít nhất 1 detail `CheckedOut`.
2. Tất cả detail còn lại phải ở trạng thái terminal: `CheckedOut`, `Cancelled`, `NoShow`.
3. Không cho lập trùng hóa đơn cho cùng `reservationId`.
4. Phải có ca đang mở cho nhân viên lập hóa đơn.
5. `buildCheckoutInvoiceDraft` gom:
   - Tiền phòng các detail đã trả.
   - Dịch vụ (`ServiceUsage`).
   - Phụ thu thời gian/tài sản.
   - Chênh lệch đổi phòng.
   - Cọc đã thu.
   - Tiền đã hoàn.
   - Khuyến mãi tự động.
6. `confirmCheckoutInvoicePayment` gọi `issueInvoiceAndPay`.
7. Ghi `Invoice`, `InvoiceDetail`, cập nhật trạng thái phiếu khi phù hợp.

Luồng hủy/no-show:

- Hủy detail `Pending` của đặt trước: tính hoàn cọc theo thời gian còn lại trước check-in, ghi `RefundReceipt`, detail -> `Cancelled`, phòng về `Vacant` nếu phù hợp.
- Nếu toàn bộ detail bị hủy, phiếu -> `Cancelled`; nếu có phần giữ cọc thì lập hóa đơn giữ cọc.
- No-show chỉ áp dụng đặt trước còn `Pending`, sau mốc đủ điều kiện; ghi hóa đơn giữ 100% cọc.

Luồng đổi phòng:

- `changeRoomForDetail` đổi phòng cho detail phù hợp.
- Ghi `RoomChangeRecord`.
- Phòng cũ/phòng mới cập nhật trạng thái.
- Nếu phòng mới đắt hơn, phát sinh dòng `RoomChangeCharge` khi thanh toán.

Luồng gia hạn:

- `extendWalkInStay` ghi `StayExtension`.
- Cập nhật `Reservation.expectedCheckOut`.
- Cập nhật giá/loại thuê detail theo thời gian mới.

Luồng dịch vụ/phụ thu tài sản:

- `recordExtraServicesForStayingDetail`: chỉ ghi dịch vụ cho detail đang lưu trú.
- `recordDamageSurcharge`: ghi `SurchargeRecord` + `DamageSurchargeDetail` theo tài sản, số lượng, giá đền bù.

### `ReceptionistService`

- Tự mở/đánh dấu ca khi lễ tân đăng nhập.
- Tìm ca hiện tại, ca trước đã đóng, ca kế tiếp.
- Chuẩn bị đóng ca: tổng tiền mặt/chuyển khoản/chi, ghi chú bàn giao.
- Gửi OTP bàn giao cho ca kế tiếp.
- Xác nhận OTP bàn giao, khóa ca.
- Cập nhật ghi chú ca.
- Lấy lịch ca nhân viên.
- Lấy card phòng lễ tân, count phòng theo trạng thái, danh sách check-in/check-out.

### `AdministrationService`

- Quản lý nhân viên, tài khoản, dịch vụ, khuyến mãi, loại phòng.
- Quản lý ca làm, phân ca thực tế, tiền định mức.
- Quản lý chính sách phụ thu, tài sản phòng.
- Dùng cho các màn admin, gom nhiều DAO để controller không xử lý SQL.

### `RoomService`

- Danh sách phòng đang hoạt động/toàn bộ phòng.
- Lọc phòng theo keyword, trạng thái, loại phòng.
- Lưu phòng, bật/tắt hoạt động, cập nhật trạng thái.
- Lưu loại phòng, lưu bảng giá.

### `GuestService`

- Tìm/lưu/xóa khách.
- Kiểm tra phiếu đặt tồn tại.
- Import khách từ Excel: upsert theo CCCD, gắn `GuestDetail` vào phiếu.
- Đếm khách cho dashboard.

### `InvoiceCatalogService` và `InvoicePdfExportService`

- Liệt kê/tra cứu hóa đơn.
- Lấy dòng chi tiết hóa đơn.
- Tra cứu theo ngày lập hoặc ngày thanh toán.
- Xuất hóa đơn PDF tiếng Việt.

### `DashboardService`, `StatisticsService`, `DocumentLookupService`

- `DashboardService`: KPI tổng, doanh thu tháng, top dịch vụ, tỉ trọng loại phòng, check-in/out.
- `StatisticsService`: thống kê theo ngày, nhân viên, ca, dịch vụ, loại phòng.
- `DocumentLookupService`: tra cứu chứng từ nghiệp vụ từ các DAO.

## 6. DAO layer

DAO chịu trách nhiệm SQL/JDBC, không chứa logic UI.

- Mỗi entity có 1 interface `I*DAO` và 1 implementation `*DAO`.
- `ReservationDAO`: CRUD phiếu đặt, cập nhật trạng thái, tra cứu chứng từ.
- `ReservationDetailDAO`: CRUD chi tiết phòng, check-in/out, dashboard check-in/out.
- `DepositReceiptDAO`: dòng thu cọc, danh sách booking row cho booking UI, kiểm tra điều kiện thanh toán cuối.
- `InvoiceDAO`, `InvoiceDetailDAO`: hóa đơn tổng và chi tiết.
- `ShiftRecordDAO`: mở/đóng ca, doanh thu ca, bàn giao.
- `RoomDAO`, `RoomRateDAO`, `RoomTypeDAO`: phòng, giá, loại phòng.
- DAO phụ trợ: `ServiceUsageDAO`, `SurchargeRecordDAO`, `RoomChangeRecordDAO`, `StayExtensionDAO`, `RefundReceiptDAO`, `GuestDAO`, `GuestDetailDAO`.

Nguyên tắc hiện tại: DTO có thể chứa inner record phục vụ màn hình, nhưng file DTO vẫn đặt theo đúng entity/bảng, không tạo DTO dư kiểu `booking.*` hoặc `invoice.*` tách ngoài.

## 7. DTO layer

DTO file theo entity. Các DTO rỗng hiện dùng để giữ đúng quy ước 1 bảng -> 1 DTO; DTO có record phục vụ màn hình gồm:

- `ReservationDTO`: `BookingStayEstimate`, `BookingStayEstimateLine`, `ReservationGuestRoleAssignment`, `DocumentReservationLookupRow`.
- `DepositReceiptDTO`: `DepositDraftLine`, `DepositReceiptSlice`, `PendingDepositRowDto`, `DocumentDepositReceiptRow`.
- `InvoiceDTO`: snapshot dashboard, dòng checkout invoice, totals, invoice summary, thống kê.
- `RoomTypeDTO`: `RoomTypeSummaryDto`.
- `RoomDTO`: `ReceptionRoomCard`.
- `ServiceUsageDTO`: dòng gọi dịch vụ, summary dịch vụ.
- `ShiftRecordDTO`: snapshot bàn giao ca, lịch ca.
- `GuestDTO`: kết quả import Excel, mail phản hồi.
- `RoomChangeRecordDTO`, `StayExtensionDTO`, `RefundReceiptDTO`: dòng tra cứu chứng từ.
- `DamageSurchargeDetailDTO`: dòng phụ thu tài sản.

## 8. Trạng thái chính

### Phòng

- `Vacant`: trống, có thể đặt/nhận khách.
- `Reserved`: đã giữ cho đặt trước.
- `Occupied`: đang có khách.
- `Dirty`: khách đã trả, cần dọn.
- `Cleaning`: đang dọn.
- `Maintenance`: bảo trì.

### Chi tiết đặt phòng

- `Pending`: đã đặt, chưa nhận.
- `CheckedIn`: đang ở.
- `CheckingOut`: đã bắt đầu kiểm tra phòng.
- `CheckedOut`: đã trả phòng xong.
- `Cancelled`: đã hủy.
- `NoShow`: khách không đến.

### Phiếu đặt phòng

- `Pending`: còn chờ nhận/trả.
- `CheckedIn`: đã có khách nhận phòng.
- `CheckedOut`: đã hoàn tất.
- `Cancelled`: đã hủy.
- `NoShow`: vắng mặt.

## 9. Luồng dữ liệu tổng quát

1. FXML hiển thị giao diện.
2. Controller nhận sự kiện, lấy input, gọi service.
3. Service validate nghiệp vụ, phối hợp nhiều DAO.
4. DAO đọc/ghi SQL Server qua `DatabaseConnection`.
5. Entity phản ánh bảng SQL.
6. DTO đưa dữ liệu tổng hợp về UI.
7. Controller refresh list/card/modal.

## 10. Kiểm thử hiện có

- `ReservationSchemaContractTest`: kiểm tra contract schema liên quan reservation.
- `BookingServiceTest`: kiểm tra các luồng chính của `BookingService`.

Sau các chỉnh sửa gần nhất, `mvn -q -DskipTests compile` và `mvn -q test` đều chạy thành công.

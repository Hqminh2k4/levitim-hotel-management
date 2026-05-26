# Scope rà soát `src` so với `first.md`

Ngày rà soát: 2026-05-08

## 1. Kết luận tổng quan

Source trong `src` đã triển khai khá rộng một hệ thống quản lý khách sạn JavaFX, không chỉ backend mà có cả UI/FXML, controller, service, DAO, entity và DTO. Các luồng nghiệp vụ chính trong `first.md` phần lớn đã có: đặt trước, vãng lai, đặt nhiều phòng, cọc, nhận phòng, no-show, đổi phòng, kiểm/trả phòng, dịch vụ, phụ thu, hóa đơn, khách hàng/import Excel, chứng từ.

Tuy nhiên có một số điểm khác hoặc thiếu so với `first.md`:

- `first.md` ghi phạm vi “chỉ backend - không bao gồm UI”, nhưng `src` hiện có cả UI JavaFX/FXML.
- Một số trạng thái trong code dùng tiếng Anh (`Pending`, `CheckedIn`, `CheckingOut`, `CheckedOut`, `Cancelled`, `NoShow`) thay vì tên tiếng Việt trong `first.md` (`ChoNhanPhong`, `DangLuuTru`, `DangKiemTra`, `DaTraPhong`, `DaHuy`, `VangMat`).
- Đổi phòng trước khi nhận phòng có ghi nhận chênh lệch, nhưng code không tạo phiếu thu cọc mới ngay cho phần chênh lệch như `first.md` yêu cầu.
- Hóa đơn checkout hiện chưa thấy áp dụng giảm giá/khuyến mãi vào công thức thanh toán dù có module khuyến mãi.
- Hóa đơn checkout hiện trừ tổng cọc, nhưng không trừ tổng tiền hoàn trong công thức final invoice như `first.md` ghi.
- Phụ thu trả phòng trễ cho thuê theo giờ theo công thức “trễ > 15 phút tính thêm giờ” chưa thấy được triển khai rõ ràng.
- Quy định “nếu khách muốn ở thêm sau pre-booking thì bắt buộc trả phòng hiện tại rồi tạo booking vãng lai mới” chưa thấy có service/workflow riêng.
- Import khách đoàn đã có Excel, chưa thấy CSV rõ ràng.
- `first.md` yêu cầu mỗi phiếu Walk-in chỉ 1 phòng; code có hàm tạo booking dùng chung nhiều phòng, cần kiểm tra UI/validation có chặn Walk-in nhiều phòng chưa.

## 2. Những gì `src` đã làm được

### 2.1 Kiến trúc và màn hình

Đã có cấu trúc nhiều lớp:

- App/config/router: `src/main/java/com/levitim/app`, `src/main/java/com/levitim/config`.
- Controller: `src/main/java/com/levitim/controller`.
- Service: `src/main/java/com/levitim/services`.
- DAO: `src/main/java/com/levitim/dao`.
- Entity: `src/main/java/com/levitim/entities`.
- DTO: `src/main/java/com/levitim/dto`.
- FXML/CSS/images: `src/main/resources`.

Các màn hình đã có gồm đăng nhập, dashboard, lễ tân, đặt phòng, phòng, khách hàng, hóa đơn, chứng từ, quản trị nhân viên/tài khoản/dịch vụ/khuyến mãi/phụ thu/ca/thống kê.

### 2.2 Đăng nhập, tài khoản, quên mật khẩu

Đã có:

- Đăng nhập username/password.
- Hash/kiểm tra mật khẩu.
- Kiểm tra tài khoản active.
- Role `USER`/`ADMIN`.
- Quên mật khẩu bằng OTP email.
- Đổi mật khẩu.
- Quản trị tài khoản nhân viên.

File tiêu biểu:

- `src/main/java/com/levitim/services/AuthService.java`
- `src/main/java/com/levitim/controller/auth/LoginController.java`
- `src/main/java/com/levitim/controller/auth/ForgotPasswordController.java`
- `src/main/java/com/levitim/dao/impl/UserAccountDAO.java`
- `src/main/java/com/levitim/entities/UserAccount.java`

### 2.3 Đặt phòng đặt trước và vãng lai

Đã có:

- Hỗ trợ 2 loại booking: `PreBooked` và `WalkIn`.
- Tạo đặt trước.
- Tạo vãng lai.
- Đặt nhiều phòng trong một phiếu.
- Ước tính tiền phòng.
- Đặt trước áp dụng cọc 50%.
- Đặt trước theo đêm.
- Vãng lai có thể thuê theo giờ/theo đêm.
- Thuê giờ tối thiểu 2 giờ theo comment/interface và logic tính tiền.
- Gán khách vào đặt phòng.
- Phân vai khách đại diện/thành viên cho đặt trước.

File tiêu biểu:

- `src/main/java/com/levitim/services/interfaces/IBookingService.java`
- `src/main/java/com/levitim/services/impl/BookingService.java`
- `src/main/java/com/levitim/controller/booking/BookingController.java`
- `src/main/java/com/levitim/entities/Reservation.java`
- `src/main/java/com/levitim/entities/ReservationDetail.java`
- `src/main/java/com/levitim/dto/booking/BookingStayEstimate.java`
- `src/main/java/com/levitim/dto/booking/ReservationGuestRoleAssignment.java`

### 2.4 Cọc, phiếu thu cọc, hoàn cọc

Đã có:

- Thu cọc theo `ReservationDetail`.
- Lưu draft phiếu cọc.
- Danh sách các dòng pending cần thu cọc.
- Hoàn cọc khi hủy đặt trước.
- Phiếu hoàn tiền.
- Chứng từ phiếu thu cọc/hoàn tiền.

File tiêu biểu:

- `src/main/java/com/levitim/dao/impl/DepositReceiptDAO.java`
- `src/main/java/com/levitim/dao/impl/DepositReceiptDraftDAO.java`
- `src/main/java/com/levitim/dao/impl/RefundReceiptDAO.java`
- `src/main/java/com/levitim/entities/DepositReceipt.java`
- `src/main/java/com/levitim/entities/RefundReceipt.java`
- `src/main/java/com/levitim/dto/booking/PendingDepositRowDto.java`
- `src/main/java/com/levitim/dto/booking/DepositReceiptSlice.java`

### 2.5 Hủy phòng đặt trước

Đã có:

- Chỉ hủy khi chi tiết còn trạng thái `Pending`.
- Chỉ áp dụng cho `PreBooked`.
- Hủy từng phòng/chi tiết đặt phòng.
- Cập nhật `ReservationDetail` sang `Cancelled`.
- Nếu tất cả chi tiết đã hủy thì cập nhật `Reservation` sang `Cancelled`.
- Tính tiền hoàn theo chính sách hiện tại.
- Tạo `RefundReceipt` cho từng phiếu cọc.
- Phần cọc giữ lại được ghi nhận doanh thu bằng hóa đơn giữ cọc.

Khác với `first.md`:

- `first.md` dùng trạng thái `ChoNhanPhong`/`DaHuy`; code dùng `Pending`/`Cancelled`.
- Quy định hoàn cọc trong code là:
  - còn ≥ 70% thời gian trước check-in: hoàn 100%;
  - còn 30–70%: hoàn 50%;
  - còn < 30%: hoàn 0%.
- Bạn đã nói “ngoài việc quy định hủy phòng khác chút”, nên điểm này có thể xem là khác có chủ đích.

File/đoạn tiêu biểu:

- `src/main/java/com/levitim/services/impl/BookingService.java:769`
- `src/main/java/com/levitim/services/impl/BookingService.java:1648`
- `src/main/java/com/levitim/services/impl/BookingService.java:1676`

### 2.6 No-show

Đã có:

- Chỉ áp dụng cho `PreBooked`.
- Chỉ áp dụng khi chi tiết đang `Pending`.
- Chỉ cho chuyển no-show sau 12:00 trưa ngày hôm sau của ngày check-in dự kiến.
- Cập nhật chi tiết sang `NoShow`.
- Trả phòng về `Vacant`.
- Nếu tất cả chi tiết là `NoShow` hoặc `Cancelled`, cập nhật phiếu sang `NoShow`.
- Có lập hóa đơn giữ 100% cọc cho các dòng no-show khi có `staffId`.

Khác/điểm cần lưu ý:

- `first.md` yêu cầu “Tất cả ChiTietPhieuDatPhong → VangMat”. Code hiện đánh dấu no-show theo từng detail; phiếu chỉ thành `NoShow` khi tất cả detail đã `NoShow` hoặc `Cancelled`.
- Nếu gọi overload không truyền `staffId`, code không lập hóa đơn no-show ngay.

File/đoạn tiêu biểu:

- `src/main/java/com/levitim/services/impl/BookingService.java:846`
- `src/main/java/com/levitim/services/impl/BookingService.java:1771`

### 2.7 Đổi phòng trước và trong khi lưu trú

Đã có:

- Đổi phòng khi detail đang `Pending` hoặc `CheckedIn`.
- Chỉ đổi sang phòng đang `Vacant`.
- Chỉ đổi ngang giá hoặc cao hơn.
- Ghi `RoomChangeRecord` với phòng cũ, phòng mới, giá cũ, giá mới.
- Cập nhật phòng và giá snapshot trong `ReservationDetail`.
- Cập nhật trạng thái phòng cũ/phòng mới.
- Khi checkout, nếu đổi phòng trong lúc lưu trú và giá mới cao hơn, có dòng `RoomChangeCharge` đưa vào hóa đơn.

Khác/thiếu so với `first.md`:

- Đổi phòng trước khi nhận phòng nếu có chênh lệch giá: `first.md` yêu cầu tạo phiếu thu mới thu phần chênh lệch cọc mới - cọc cũ. Code hiện chỉ ghi `RoomChangeRecord` và cập nhật giá; không thấy tạo phiếu thu/phiếu cọc mới ngay.
- Đổi phòng trước khi nhận phòng nếu có chênh lệch: code có thể đưa chênh lệch vào hóa đơn sau này qua `loadRoomChangeChargeLines`, nhưng query chỉ lấy record khi `actualCheckInTime IS NULL OR record.createdAt >= actualCheckInTime`. Vì trước check-in `actualCheckInTime` là null nên có thể lên hóa đơn, nhưng không đúng yêu cầu “tạo phiếu thu mới” tại thời điểm đổi phòng trước check-in.
- Đổi phòng trong lưu trú: `first.md` nói “tạo thêm dòng giá mới, khi xuất hóa đơn có 2 dòng: giá cũ + giá mới”. Code hiện lưu một `RoomChangeCharge` là phần chênh lệch, không tách thành 2 dòng giá phòng cũ + mới đúng như mô tả.

File/đoạn tiêu biểu:

- `src/main/java/com/levitim/services/impl/BookingService.java:880`
- `src/main/java/com/levitim/services/impl/BookingService.java:1876`
- `src/main/java/com/levitim/entities/RoomChangeRecord.java`

### 2.8 Đặt trước nhiều phòng/đoàn và import khách

Đã có:

- Một `Reservation` có nhiều `ReservationDetail`.
- Có khách đại diện/thành viên.
- Check-in từng phòng có thể gán khách.
- Import khách từ Excel.
- Upsert khách theo giấy tờ.
- Gắn khách vào `GuestDetail` của reservation.

Khác/thiếu so với `first.md`:

- `first.md` yêu cầu CSV/XLSX. Code có DTO và service import Excel/XLSX.

File tiêu biểu:

- `src/main/java/com/levitim/services/impl/GuestService.java`
- `src/main/java/com/levitim/dto/customer/GuestExcelImportOutcome.java`
- `src/main/java/com/levitim/entities/Guest.java`
- `src/main/java/com/levitim/entities/GuestDetail.java`

### 2.9 Kiểm phòng, trả phòng, phụ thu

Đã có:

- Bắt đầu kiểm phòng: cập nhật trạng thái sang `CheckingOut` và ghi thời gian checkout thực tế.
- Hoàn tất trả phòng: cập nhật `CheckedOut` và chuyển phòng sang `Dirty`.
- Ghi nhận phụ thu hư hỏng tài sản.
- Ghi nhận phụ thu thời gian, gồm early check-in.
- Phụ thu được đưa vào dòng tính tiền checkout/hóa đơn.
- Có danh mục tài sản phòng và chính sách phụ thu.

Khác/thiếu so với `first.md`:

- `first.md` dùng trạng thái `DangKiemTra`/`DaTraPhong`; code dùng `CheckingOut`/`CheckedOut`.
- `first.md` ghi “sau khi xác nhận phụ thu thì trạng thái → DaTraPhong”. Code có `completeCheckout` riêng; ghi phụ thu không tự chuyển trạng thái trả phòng.
- Snapshot phụ thu hư hỏng có lưu unitPrice/quantity tại thời điểm ghi. Phụ thu thời gian có lưu start/end/percentage, nhưng khi tính hóa đơn lại nhân `penaltyPercentage` với `ReservationDetail.actualRentalPrice`; nếu giá actualRentalPrice bị thay đổi sau đó thì chưa hoàn toàn đúng tinh thần “chỉ dùng dữ liệu snapshot”.

File/đoạn tiêu biểu:

- `src/main/java/com/levitim/services/impl/BookingService.java:751`
- `src/main/java/com/levitim/services/impl/BookingService.java:1408`
- `src/main/java/com/levitim/services/impl/BookingService.java:1955`
- `src/main/java/com/levitim/entities/SurchargeRecord.java`
- `src/main/java/com/levitim/entities/DamageSurchargeDetail.java`
- `src/main/java/com/levitim/entities/TimeSurchargeDetail.java`

### 2.10 Hóa đơn đặt trước và vãng lai

Đã có:

- Điều kiện lập hóa đơn tổng: tất cả detail phải `CheckedOut`.
- Có overload lập hóa đơn khi trả phòng cuối cùng.
- Không tạo trùng hóa đơn cho cùng reservation.
- Hóa đơn gồm tiền phòng, dịch vụ, phụ thu, cọc.
- Dòng hóa đơn gồm room charge, service charge, room change charge, damage surcharge, time surcharge.
- Thanh toán tiền mặt/chuyển khoản qua boolean `bankTransfer`.
- Walk-in không có cọc/hoàn tiền theo luồng nghiệp vụ chính.

Khác/thiếu so với `first.md`:

- Công thức trong code: `net = totalRoom + totalService + totalSurcharge - deposit`, nếu âm thì về 0.
- `first.md` yêu cầu: `phòng + dịch vụ + phụ thu - cọc - hoàn - giảm giá`.
- Code chưa thấy trừ `totalRefund` trong hóa đơn checkout tổng.
- Code chưa thấy áp dụng giảm giá/khuyến mãi dù entity/DAO/controller khuyến mãi đã có.
- Dòng tiền đổi phòng trong code là dòng chênh lệch, không phải “2 dòng giá cũ + giá mới”.

File/đoạn tiêu biểu:

- `src/main/java/com/levitim/services/impl/BookingService.java:1223`
- `src/main/java/com/levitim/services/impl/BookingService.java:1868`
- `src/main/java/com/levitim/dao/impl/InvoiceDAO.java`
- `src/main/java/com/levitim/dao/impl/InvoiceDetailDAO.java`
- `src/main/java/com/levitim/entities/Invoice.java`
- `src/main/java/com/levitim/entities/InvoiceDetail.java`

### 2.11 Phụ thu vào sớm

Đã có:

- Khi check-in sớm, code tìm chính sách `EarlyCheckIn`.
- Tạo `SurchargeRecord` và `TimeSurchargeDetail` snapshot gồm thời gian dự kiến/thực tế và phần trăm phụ thu.
- Chưa tính tiền ngay; được đưa vào hóa đơn sau qua dòng phụ thu thời gian.

Khác/điểm cần lưu ý:

- Về cơ bản khớp `first.md`.
- Tuy nhiên cách tính tiền sau đó vẫn dựa trên `actualRentalPrice`, nên snapshot tiền tuyệt đối chưa rõ.

File/đoạn tiêu biểu:

- `src/main/java/com/levitim/services/impl/BookingService.java:686`
- `src/main/java/com/levitim/services/impl/BookingService.java:1955`

### 2.12 Trả phòng trễ và chuyển vãng lai

Đã có một phần:

- Có phụ thu thời gian.
- Có gia hạn Walk-in.
- Có tạo Walk-in mới.

Thiếu/khác so với `first.md`:

- Chưa thấy workflow rõ ràng cho case pre-booking muốn ở thêm: bắt buộc trả phòng hiện tại trước, sau đó tạo booking mới dạng vãng lai.
- Chưa thấy service/controller chuyên biệt để “chuyển vãng lai” từ pre-booking sau checkout.

### 2.13 Gia hạn Walk-in

Đã có:

- Chỉ cho gia hạn `WalkIn`.
- Chỉ cho gia hạn khi đang lưu trú.
- Lưu thời gian trả cũ, thời gian trả mới.
- Nếu thuê giờ và tổng thời gian > 8 giờ thì chuyển sang giá đêm.
- Lưu giá cũ/giá mới vào `StayExtension`.
- Cập nhật `Reservation.expectedCheckOut`.
- Cập nhật giá và rental type trong `ReservationDetail`.

Khác/điểm cần lưu ý:

- Khá khớp mục N trong `first.md`.
- Cách chuẩn hóa giờ trả khi chuyển sang đêm là về 12:00 trưa ngày phù hợp, đây là chi tiết triển khai thêm.

File/đoạn tiêu biểu:

- `src/main/java/com/levitim/services/impl/BookingService.java:1536`
- `src/main/java/com/levitim/entities/StayExtension.java`

### 2.14 Phụ thu thời gian Walk-in thuê giờ

Thiếu/khác so với `first.md`:

- `first.md` yêu cầu nếu thuê giờ trả trễ > 15 phút thì tính thêm giờ theo công thức:
  - `tiền = (n // 60 + 1) * giá giờ`
  - `n = giờ trả thực tế - giờ dự kiến + 15 phút`
- Trong code hiện thấy phụ thu thời gian theo phần trăm chính sách (`penaltyPercentage * actualRentalPrice`) hơn là công thức theo số giờ trễ và giá giờ.
- Chưa thấy rõ logic “Walk-in thuê giờ không áp dụng phụ thu vào sớm”; cần kiểm tra thêm controller/UI, nhưng trong service chưa thấy một rule nổi bật cho case này.

File/đoạn tiêu biểu:

- `src/main/java/com/levitim/services/impl/BookingService.java:1955`

### 2.15 Dịch vụ bổ sung

Đã có:

- Danh mục dịch vụ active.
- CRUD dịch vụ trong admin.
- Ghi nhận sử dụng dịch vụ cho phòng/detail đang lưu trú.
- Tổng hợp dịch vụ vào hóa đơn.
- Thống kê doanh thu/top dịch vụ.

File tiêu biểu:

- `src/main/java/com/levitim/dao/impl/ExtraServiceDAO.java`
- `src/main/java/com/levitim/dao/impl/ServiceUsageDAO.java`
- `src/main/java/com/levitim/entities/ExtraService.java`
- `src/main/java/com/levitim/entities/ServiceUsage.java`
- `src/main/java/com/levitim/controller/admin/ServiceCatalogController.java`

### 2.16 Khách hàng

Đã có:

- CRUD/tìm kiếm khách hàng.
- Validate CCCD/hộ chiếu, số điện thoại, email.
- Import Excel.
- Gửi/nhận thông tin khách qua mail ở mức DTO/service hỗ trợ.

File tiêu biểu:

- `src/main/java/com/levitim/services/impl/GuestService.java`
- `src/main/java/com/levitim/controller/customer/CustomerListController.java`
- `src/main/java/com/levitim/dao/impl/GuestDAO.java`
- `src/main/java/com/levitim/dao/impl/GuestDetailDAO.java`

### 2.17 Phòng, loại phòng, giá phòng

Đã có:

- Danh sách phòng.
- Trạng thái phòng: `Vacant`, `Reserved`, `Occupied`, `Dirty`, `Cleaning`, `Maintenance`.
- Loại phòng, sức chứa.
- Giá phòng theo loại/kiểu thuê.
- Đếm/tóm tắt phòng theo loại/trạng thái.
- Luồng dọn phòng/bảo trì.

File tiêu biểu:

- `src/main/java/com/levitim/services/impl/RoomService.java`
- `src/main/java/com/levitim/controller/room/RoomListController.java`
- `src/main/java/com/levitim/entities/Room.java`
- `src/main/java/com/levitim/entities/RoomType.java`
- `src/main/java/com/levitim/entities/RoomRate.java`

### 2.18 Nhân viên, tài khoản, ca làm, bàn giao ca

Đã có nhiều hơn `first.md`:

- CRUD nhân viên.
- CRUD tài khoản.
- Danh mục ca làm.
- Mở ca/kết ca.
- Bàn giao ca bằng OTP.
- Tính tiền mặt/chuyển khoản/chi ra khi kết ca.
- Lịch làm việc lễ tân.

File tiêu biểu:

- `src/main/java/com/levitim/services/impl/ReceptionistService.java`
- `src/main/java/com/levitim/services/impl/AdministrationService.java`
- `src/main/java/com/levitim/controller/reception/ReceptionistDashboardController.java`
- `src/main/java/com/levitim/controller/admin/StaffListController.java`
- `src/main/java/com/levitim/controller/admin/ShiftCatalogController.java`
- `src/main/java/com/levitim/entities/Staff.java`
- `src/main/java/com/levitim/entities/Shift.java`
- `src/main/java/com/levitim/entities/ShiftRecord.java`

### 2.19 Dashboard, thống kê, chứng từ, khuyến mãi

Đã có nhiều hơn `first.md`:

- Dashboard tổng quan phòng/doanh thu/hóa đơn/khách/check-in/top dịch vụ.
- Thống kê doanh thu theo ngày, nhân viên, ca, dịch vụ, loại phòng.
- Module chứng từ tra cứu phiếu đặt phòng, thu cọc, đổi phòng, gia hạn, hoàn tiền.
- CRUD khuyến mãi.

Điểm thiếu/liên quan:

- Khuyến mãi có module quản trị nhưng chưa thấy tích hợp vào công thức hóa đơn checkout.

File tiêu biểu:

- `src/main/java/com/levitim/services/impl/DashboardService.java`
- `src/main/java/com/levitim/services/impl/StatisticsService.java`
- `src/main/java/com/levitim/services/impl/DocumentLookupService.java`
- `src/main/java/com/levitim/controller/admin/PromoCatalogController.java`
- `src/main/java/com/levitim/entities/Promotion.java`

## 3. Bảng đối chiếu nhanh với `first.md`

| Mục trong `first.md`                                                 | Trạng thái trong `src` | Ghi chú khác/thiếu                                                                                 |
| ----------------------------------------------------------------------- | -------------------------- | ----------------------------------------------------------------------------------------------------- |
| A. 2 loại đặt phòng                                                 | Có                        | `PreBooked`, `WalkIn`                                                                             |
| B. Đặt trước cọc 50%, thuê đêm, nhiều phòng                   | Có                        | Khá khớp                                                                                            |
| B1. Hủy từng phòng/toàn bộ, hoàn cọc, giữ cọc xuất hóa đơn | Có                        | Quy định % hoàn khác; trạng thái dùng tiếng Anh                                               |
| B2. No-show sau 12:00 hôm sau, giữ 100% cọc                          | Có                        | Đánh dấu theo từng detail; hóa đơn cần staffId                                                |
| B3. Đổi phòng trước nhận phòng, thu thêm chênh lệch cọc      | Một phần                 | Thiếu tạo phiếu thu mới ngay cho chênh lệch                                                     |
| C. Đổi phòng khi lưu trú, hóa đơn có giá cũ + giá mới      | Một phần                 | Code ghi dòng chênh lệch `RoomChangeCharge`, không tách 2 dòng giá                           |
| D. Đoàn nhiều phòng, đại diện, import CSV/XLSX                   | Gần đủ                  | Có Excel/XLSX; chưa thấy CSV rõ                                                                   |
| E. Kiểm phòng/trả phòng/phụ thu snapshot                           | Có một phần             | Snapshot phụ thu tiền tuyệt đối chưa hoàn toàn rõ; ghi phụ thu không tự complete checkout |
| F. Hóa đơn Pre-booking                                               | Có một phần             | Thiếu giảm giá, thiếu trừ hoàn tiền trong công thức final invoice                            |
| G. Phụ thu vào sớm Pre-booking                                       | Có                        | Snapshot phần trăm/thời gian; tiền tính sau                                                      |
| H. Trả phòng trễ + chuyển vãng lai                                 | Thiếu workflow rõ        | Chưa thấy luồng bắt buộc checkout rồi tạo Walk-in mới                                         |
| J. Walk-in 1 phòng, giờ/đêm, min 2 giờ, nhận ngay, không cọc    | Có một phần             | Có giờ/đêm/min 2/nhận ngay/không cọc; cần xác nhận chặn Walk-in nhiều phòng              |
| K. Đổi phòng Walk-in                                                 | Có một phần             | Có đổi phòng khi `CheckedIn`; chênh lệch vào hóa đơn                                      |
| L. Walk-in trả phòng/phụ thu giống E                                | Có một phần             | Phụ thu giờ trễ theo công thức riêng chưa rõ                                                  |
| M. Hóa đơn Walk-in không cọc/hoàn/phiếu thu                      | Có                        | Theo luồng hiện tại Walk-in không có cọc                                                        |
| N. Gia hạn Walk-in                                                     | Có                        | Khá khớp, có chuyển sang giá đêm nếu > 8 giờ                                                 |
| O. Phụ thu thời gian Walk-in                                          | Thiếu một phần          | Chưa thấy công thức trễ > 15 phút tính thêm giờ                                              |
| P. Walk-in thuê giờ không phụ thu vào sớm                         | Chưa rõ                  | Chưa thấy rule rõ trong service                                                                    |
| State machine                                                           | Có tương đương       | Tên trạng thái khác tiếng Việt                                                                  |

## 4. Danh sách việc nên bổ sung nếu muốn khớp `first.md`

1. Chuẩn hóa mapping trạng thái trong tài liệu/code:

   - `ChoNhanPhong` ↔ `Pending`
   - `DangLuuTru` ↔ `CheckedIn`
   - `DangKiemTra` ↔ `CheckingOut`
   - `DaTraPhong` ↔ `CheckedOut`
   - `DaHuy` ↔ `Cancelled`
   - `VangMat` ↔ `NoShow`
2. Bổ sung hoặc xác nhận validation Walk-in chỉ được 1 phòng/phiếu.
3. Đổi phòng trước khi nhận phòng:

   - Nếu giá mới cao hơn, tạo phiếu thu/phiếu cọc mới cho phần chênh lệch cọc.
   - Snapshot giá cũ/giá mới đã có, nhưng cần thêm chứng từ thu theo yêu cầu.
4. Đổi phòng khi lưu trú:

   - Nếu muốn đúng `first.md`, hóa đơn nên thể hiện 2 dòng giá cũ + giá mới, thay vì chỉ dòng chênh lệch.
5. Hóa đơn checkout:

   - Tích hợp giảm giá/khuyến mãi vào công thức.
   - Tính và trừ tổng tiền hoàn nếu có liên quan đến final invoice.
   - Thể hiện rõ tổng tiền phòng, dịch vụ, phụ thu, cọc, hoàn, giảm giá.
6. Phụ thu snapshot:

   - Với phụ thu thời gian, nên snapshot cả `baseAmount` hoặc `calculatedAmount`, không chỉ phần trăm, để khi tính hóa đơn không phụ thuộc giá hiện tại nếu giá thay đổi.
7. Walk-in trả trễ thuê giờ:

   - Bổ sung công thức trễ > 15 phút tính thêm giờ theo `first.md`.
8. Walk-in thuê giờ không phụ thu vào sớm:

   - Bổ sung rule rõ ràng trong service hoặc validation.
9. Trả phòng trễ + chuyển vãng lai:

   - Bổ sung workflow/service rõ: checkout booking hiện tại trước, sau đó tạo booking Walk-in mới.
10. Import khách đoàn:

- Nếu yêu cầu vẫn là CSV/XLSX, bổ sung CSV hoặc ghi rõ chỉ hỗ trợ XLSX.

## 5. Nhận xét cuối

Nếu bỏ qua khác biệt về quy định hủy phòng như bạn nói, `src` đã đi rất sát ý tưởng ban đầu trong `first.md`. Các thiếu sót đáng chú ý nhất không nằm ở phần “có module hay chưa”, mà nằm ở chi tiết nghiệp vụ khi tính tiền/chứng từ: phiếu thu chênh lệch đổi phòng trước check-in, cách thể hiện dòng đổi phòng trong hóa đơn, giảm giá/hoàn tiền trong công thức hóa đơn, và phụ thu thời gian Walk-in thuê giờ.

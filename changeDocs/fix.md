# Audit nghiệp vụ Booking/Walk-in theo `docs/final.sql`

## Phạm vi kiểm tra
- Đối chiếu `docs/final.sql` với code trong `src/main/java` + FXML liên quan booking/admin.
- Kiểm tra theo 3 nhóm:
  - **Đã làm đúng**
  - **Chưa làm / thiếu**
  - **Đang làm sai / lệch yêu cầu**

---

## 1) ĐÃ LÀM ĐÚNG

### 1.1 Luồng chính đặt phòng
- Có 2 loại booking `PreBooked` và `WalkIn`, tạo phiếu qua service:
  - `src/main/java/com/levitim/services/impl/BookingService.java` (`createPreBookedReservation`, `createWalkInReservation`, `createReservationMultiRoom`).
- Luồng trạng thái cơ bản đã có:
  - `Pending -> CheckedIn -> CheckingOut -> CheckedOut`
  - xử lý trong `BookingService` + hiển thị trong `BookingController`.

### 1.2 Cọc đặt trước (50%) và không cọc cho vãng lai
- Đặt trước có flow thu cọc qua `DepositReceipt`:
  - `src/main/java/com/levitim/controller/booking/BookingController.java` (`confirmNewBooking`, `processPayment`).
  - `src/main/java/com/levitim/dao/impl/DepositReceiptDAO.java`.
- Walk-in không đi qua flow thu cọc:
  - `confirmNewBooking` nhánh `WalkIn` không tạo phiếu thu cọc.

### 1.3 Đổi phòng / gia hạn / check-out có nền tảng nghiệp vụ
- Đổi phòng có ghi nhận `RoomChangeRecord`:
  - `src/main/java/com/levitim/dao/impl/RoomChangeRecordDAO.java`
  - `src/main/java/com/levitim/services/impl/BookingService.java` (`changeRoomForDetail`).
- Gia hạn có lưu `StayExtension`:
  - `src/main/java/com/levitim/dao/impl/StayExtensionDAO.java`
  - `BookingService.extendWalkInStay`.
- Check phòng và trả phòng có update trạng thái + thời điểm:
  - `BookingService.startRoomInspection`, `completeCheckout`.

### 1.4 Cập nhật mới theo yêu cầu gần nhất trong chat
- Đã bỏ `InHouse`, đồng bộ về `CheckedIn`.
- `RoomAsset` đã có `isActive` ở:
  - entity `RoomAsset`
  - DAO `RoomAssetDAO`
  - màn admin tài sản `SurchargeHubController` + `SurchargeHubView.fxml`.

---

## 2) CHƯA LÀM / THIẾU

### 2.1 Phụ thu hư hại tài sản trong luồng booking
- Nút “Phụ thu” hiện chưa có form thật, đang placeholder:
  - `src/main/java/com/levitim/controller/booking/BookingController.java` (`showDamageSurchargePlaceholder`).
- Thiếu flow nhập nhiều tài sản + số lượng + lưu đầy đủ theo yêu cầu E2.

### 2.2 Phụ thu trả trễ (đặc biệt walk-in theo giờ mục O)
- Chưa thấy triển khai đầy đủ công thức:
  - `(n//60 + 1) * (giá giờ)` với ngưỡng 15 phút snapshot.
- Mới thấy khung cấu hình + một phần xử lý, chưa hoàn chỉnh end-to-end theo mô tả O.

### 2.3 No-show tự động + hóa đơn 100% cọc
- Chưa có job/tác vụ tự động chờ tới 12:00 hôm sau để chuyển `NoShow` hàng loạt + xuất hóa đơn 100% cọc.
- Trong controller còn text báo “chưa triển khai” cho phần hóa đơn no-show.

### 2.4 Thanh toán checkout đầy đủ (UI/logic tổng hợp)
- Một số handler checkout còn trống/chưa hoàn thiện (chọn mode, QR/manual, finalize/export).
- Chưa đạt mức “hoàn chỉnh” theo scope G + M.

### 2.5 Audit full mapping Entity/DAO theo tất cả bảng dùng trong phạm vi
- Có các bảng có entity nhưng chưa có DAO riêng (ví dụ tách riêng chi tiết phụ thu thời gian/tài sản).
- Nếu bám cứng rule “mỗi table một DAO”, hiện chưa đạt hoàn toàn.

---

## 3) ĐANG LÀM SAI / LỆCH YÊU CẦU

### 3.1 Vi phạm kiến trúc Controller -> Service -> DAO
- Nhiều controller gọi DAO trực tiếp (không qua service), vi phạm constraint #2:
  - `BookingController` dùng `StaffDAO`
  - `SurchargeHubController` dùng `RoomTypeDAO`
  - `MainShellController` dùng `StaffDAO`
  - `CustomerListController` dùng `ReservationDAO`
  - `LoginController` / `LoginLoadingController` dùng `StaffDAO`
  - `AccountListController` dùng `StaffDAO`, `UserAccountDAO`

### 3.2 Room-change có nguy cơ thu chênh lệch/cọc chưa nhất quán
- Có dấu hiệu lệch giữa:
  - số tiền chênh lệch UI thu ngay,
  - và phần service còn xử lý deposit theo delta ở nhánh pending pre-book.
- Cần chốt lại đúng 1 quy tắc theo mô tả B3b để tránh ghi nhận tiền trùng.

### 3.3 Tổng tiền hóa đơn chưa đủ chi tiết theo scope G
- Luồng xuất hóa đơn hiện chưa đảm bảo đầy đủ tất cả nhóm dòng tiền:
  - đổi phòng
  - phụ thu snapshot thời gian/tài sản
  - tổng hợp giảm giá/hoàn/cọc theo công thức đầy đủ yêu cầu.

### 3.4 Rule “DAO bám table” chưa tuân thủ chặt
- Có DAO kiểu tổng hợp/lookup không 1-1 table (ví dụ `DocumentLookupDAO`).
- Nếu áp dụng constraint #1 theo nghĩa nghiêm ngặt thì đây là lệch chuẩn cần refactor.

---

## 4) DAO / ENTITY / DTO đối chiếu nhanh với `final.sql`

### 4.1 Vấn đề nổi bật
- `DepositReceiptDraftDAO` dùng bảng `DepositReceiptDraft` (có trong phần migration cuối `final.sql`), nhưng chưa có entity tương ứng.
- Một số bảng chi tiết (`TimeSurchargeDetail`, `DamageSurchargeDetail`) đang thao tác qua `SurchargeRecordDAO` thay vì DAO riêng theo table.

### 4.2 Naming
- Nhiều tên đã theo tiếng Anh.
- Vẫn còn một số ký hiệu kiểu SQL abbreviation (ví dụ `statusRD`) lan sang tầng Java; chưa “English clean” theo yêu cầu refactor naming.

---

## 5) Kết luận tổng quan

- **Core flow đã chạy được**: tạo đặt trước/vãng lai, check-in/out cơ bản, đổi phòng/gia hạn có nền.
- **Chưa đạt mức “đúng hết tất cả nghiệp vụ”** theo spec bạn gửi.
- Các điểm cần ưu tiên sửa ngay:
  1. Dẹp controller gọi DAO trực tiếp (đưa qua service).
  2. Hoàn thiện phụ thu tài sản + phụ thu trả trễ snapshot end-to-end.
  3. Hoàn thiện no-show auto + hóa đơn 100% cọc.
  4. Chuẩn hóa room-change payment logic để không trùng/khuyết thu.
  5. Siết lại chuẩn DAO/table + naming theo `final.sql`.

---

## 6) Đề xuất bước tiếp theo (implementation order)

1. **Architecture hardening**: tách toàn bộ direct DAO calls khỏi controller.
2. **Surcharge module completion**: form + persist + invoice integration.
3. **No-show automation**: scheduler + batch status + invoice.
4. **Invoice aggregation rewrite**: đúng công thức mục G/M.
5. **DAO/entity cleanup**: chuẩn hóa theo rule 1-table-1-DAO (nếu bạn muốn áp dụng tuyệt đối).


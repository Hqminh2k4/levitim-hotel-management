# LeViTim Architecture

Tài liệu này mô tả kiến trúc thực tế của mã nguồn hiện tại trong `src/main/java` và `src/main/resources`.

## 1) Kiến trúc lớp

Ứng dụng dùng mô hình layered:

- **GUI layer**: `com.levitim.gui.*` (JavaFX controllers)
- **Service layer**: `com.levitim.service.*`
- **DAO layer**:
  - interface: `com.levitim.dao.*`
  - implementation JDBC: `com.levitim.dao.impl.*`
- **Model layer**:
  - entities: `com.levitim.entity.*`
  - DTO: `com.levitim.dto.*`
- **Cross-cutting**:
  - config: `com.levitim.config.*`
  - utils: `com.levitim.utils.*`
  - mapper: `com.levitim.mapper.*`
  - exception: `com.levitim.exception.*`

Entry point:

- `com.levitim.app.AppLauncher`
- JavaFX app: `com.levitim.app.MainApp`

## 2) Cấu trúc package thực tế

```text
com.levitim
├── app
├── config
├── dao
├── dao.impl
├── dto
├── entity
├── exception
├── gui
├── mapper
├── service
└── utils
```

Resources:

```text
src/main/resources
├── fxml
├── css
├── images
├── help
├── application.example
└── application.properties
```

## 3) Điều hướng và preload UI

- `MainApp` quản lý stage và route FXML.
- `DangNhapLoadingController` preload các FXML chính trước khi vào dashboard.
- `ManHinhChinhController` cache view + controller (`viewCache`, `controllerCache`) để chuyển tab nhanh.
- `notifyViewActivated()` gọi hook `onViewActivated` cho booking view khi kích hoạt lại.

## 4) Nghiệp vụ trọng tâm: booking / receipt / room-change

### 4.1 PhieuDatPhong + ChiTietPhieuDatPhong

- Một `PhieuDatPhong` có nhiều `ChiTietPhieuDatPhong`.
- Mỗi `ChiTietPhieuDatPhong` đại diện cho một phòng cụ thể, có:
  - `donGiaDat`
  - `trangThaiCTPDP`
  - thời gian nhận/trả thực tế (nếu có)

### 4.2 PhieuThu

- `PhieuThu` gắn với `maChiTietPDP`.
- Tổng tiền cọc của booking được tính bằng tổng `PhieuThu.soTienCoc` trên toàn bộ `ChiTietPDP` của booking (`HoaDonDaoImpl.getInvoiceSummary`).
- Với khách vãng lai có thể không có tiền cọc, nên `ChiTietPDP` có thể không có `PhieuThu`.

### 4.3 Tạo booking nhiều phòng

Trong `QuanLyDatPhongDaoImpl.createNewBooking`:

- Tạo `PhieuDatPhong` và toàn bộ `ChiTietPDP`.
- Nếu có cọc (`req.tienCoc > 0`):
  - phân bổ cọc cho các `ChiTietPDP`,
  - tạo phiếu thu theo từng chi tiết.
- Nếu không cọc: không tạo phiếu thu.

### 4.4 Đổi phòng

Trong `QuanLyDatPhongDaoImpl.changeRoom`:

- Cập nhật `ChiTietPDP` sang phòng mới + đơn giá mới.
- Cập nhật trạng thái phòng cũ/phòng mới.
- Ghi lịch sử vào `PhieuDoiPhong`.
- Cọc:
  - nếu chi tiết đó đã có phiếu thu thì cập nhật phiếu thu cũ theo cọc mới `50% * đơn giá phòng mới`,
  - nếu không có phiếu thu thì không tạo mới.

## 5) Checkout / Invoice summary

`HoaDonDaoImpl.getInvoiceSummary` tổng hợp:

- tiền phòng (`ChiTietPDP`)
- tiền dịch vụ (`ChiTietDichVu`)
- phụ thu/khuyến mãi
- tiền cọc = tổng `PhieuThu` thuộc booking
- còn lại phải thanh toán

## 6) Chứng từ và popup chi tiết booking

Popup chi tiết từ Gantt (trong `PhieuDatPhongController`) hiện:

1. Chi tiết phiếu đặt phòng (đúng phòng đang click)
2. Dịch vụ của phòng đó (nếu có)
3. Phiếu thu của phòng đó (nếu có)
4. Phiếu đổi phòng của phòng đó (nếu có)

Badge trạng thái phòng hiển thị ở header popup theo `trangThaiCTPDP`.

## 7) Cấu hình

File cấu hình:

- mẫu: `src/main/resources/application.example`
- local: `src/main/resources/application.properties`

Các nhóm key chính:

- DB (`db.*`)
- SMTP (`mail.*`)
- QR (`qr.*`)
- Transfer display constants (`payment.transfer.account.*`)
- PayOS (`payos.*`)

`ConfigUtils` đọc `application.properties` bằng UTF-8 để hiển thị tiếng Việt đúng dấu.

## 8) Lưu ý maintain

- `SQLQuery.sql` là nguồn sự thật schema.
- Khi đổi schema phải cập nhật đồng thời:
  - entity
  - dao/dao.impl
  - dto/service/controller liên quan.
- Các luồng nhiều bước phải chạy trong transaction (đã áp dụng ở các DAO trọng tâm như booking, đổi phòng, checkout).

# LeViTim Hotel Management

Ứng dụng desktop quản lý khách sạn viết bằng JavaFX, dùng SQL Server làm database, Maven làm build tool.

## 1) Phạm vi nghiệp vụ chính

- Đăng nhập/xác thực tài khoản.
- Quản lý đặt phòng, check-in/check-out, hủy/no-show.
- Quản lý phòng, khách hàng, tài khoản, ca làm.
- Quản lý chứng từ: hóa đơn, phiếu thu, phiếu hoàn, phiếu chi, phiếu đổi phòng.
- Thanh toán tiền mặt/chuyển khoản (PayOS + VietQR fallback).

## 2) Công nghệ

- Java 21 (runtime trong IDE), JavaFX 17
- Maven
- Microsoft SQL Server + JDBC
- JavaMail
- BCrypt
- PayOS
- iText PDF

## 3) Yêu cầu môi trường

- JDK 17+ (khuyến nghị JDK 21 để đồng bộ với runtime hiện tại)
- Maven 3.8+
- SQL Server đang chạy

## 4) Cài đặt nhanh

### Bước 1: tạo database

Chạy file `SQLQuery.sql` trên SQL Server để tạo schema và dữ liệu mẫu.

### Bước 2: tạo file cấu hình local

```powershell
Copy-Item src\main\resources\application.example src\main\resources\application.properties
```

Sau đó điền các key trong `src/main/resources/application.properties`:

- DB: `db.url`, `db.username`, `db.password`
- SMTP: `mail.username`, `mail.password`
- QR: `qr.bank.code`, `qr.account.number`, `qr.account.name`
- Payment display constants: `payment.transfer.account.number`, `payment.transfer.account.name`
- PayOS: `payos.client.id`, `payos.api.key`, `payos.checksum.key`

## 5) Chạy ứng dụng

Điểm vào chương trình:

- `com.levitim.app.AppLauncher`

Chạy bằng Maven:

```powershell
mvn javafx:run
```

Hoặc chạy trực tiếp main class trong IDE.

## 6) Cấu trúc mã nguồn hiện tại

```text
src/main/java/com/levitim/
├── app/               # AppLauncher, MainApp
├── config/            # AppDependencies, ViewRoutes, PricingConfig
├── dao/               # DAO interfaces
├── dao/impl/          # JDBC DAO implementations
├── dto/               # DTO cho booking, invoice, chứng từ, thống kê...
├── entity/            # Entity map theo SQL schema
├── exception/         # BusinessException
├── gui/               # JavaFX controllers theo module
├── mapper/            # Mapper hỗ trợ
├── service/           # Service nghiệp vụ
└── utils/             # DBConnection, ConfigUtils, Session, Alert, Validation...
```

```text
src/main/resources/
├── application.example
├── application.properties
├── css/
├── fxml/
├── help/
└── images/
```

## 7) Ghi chú nghiệp vụ đã chuẩn hóa trong code

- `PhieuThu` gắn với `maChiTietPDP` (theo từng chi tiết phòng), không gắn trực tiếp vào booking.
- Tổng tiền cọc của booking được tính bằng tổng các `PhieuThu` thuộc các `ChiTietPhieuDatPhong` của booking.
- Với khách vãng lai có thể không có tiền cọc, tức có thể không có `PhieuThu`.
- Luồng đổi phòng:
  - cập nhật phòng + đơn giá mới ở `ChiTietPhieuDatPhong`,
  - cập nhật trạng thái phòng cũ/mới,
  - ghi lịch sử vào `PhieuDoiPhong`,
  - phiếu thu của chi tiết đó (nếu có) được cập nhật theo cọc mới 50% đơn giá mới.

## 8) Các file quan trọng

- `SQLQuery.sql`: schema và seed data chuẩn.
- `docs/levitim_architecture.md`: mô tả kiến trúc triển khai hiện tại.
- `src/main/resources/application.example`: mẫu cấu hình môi trường.

## 9) Lưu ý khi commit/push

Không đưa các file/thư mục sau lên remote:

- `target/`
- `.idea/`, `.vscode/`
- `src/main/resources/application.properties` (chứa thông tin nhạy cảm)

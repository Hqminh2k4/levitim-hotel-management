# LeViTim Hotel Management

Ứng dụng desktop quản lý khách sạn viết bằng JavaFX, sử dụng Microsoft SQL Server làm cơ sở dữ liệu và Maven để quản lý build.

## 1. Mục tiêu dự án

Hệ thống hỗ trợ các nghiệp vụ chính trong khách sạn:

- đăng nhập và xác thực tài khoản
- quản lý khách hàng
- quản lý phòng và trạng thái phòng
- lập phiếu đặt phòng
- tính tiền và thanh toán
- quản lý ca làm
- theo dõi dữ liệu tổng quan

## 2. Công nghệ sử dụng

- Java 17
- JavaFX 17
- Maven
- Microsoft SQL Server
- JDBC SQL Server Driver
- JavaMail
- BCrypt
- PayOS
- iText PDF

## 3. Yêu cầu môi trường

Trước khi chạy project, cần chuẩn bị:

- JDK 17
- Maven 3.8 trở lên
- SQL Server đang hoạt động
- Công cụ chạy script SQL, ví dụ SQL Server Management Studio

## 4. Cài đặt và cấu hình

### Bước 1: tạo cơ sở dữ liệu

Chạy file `SQLQuery.sql` trong SQL Server. File này sẽ tạo database `QuanLyKhachSan` cùng các bảng và ràng buộc cần thiết.

### Bước 2: tạo file cấu hình local

Project đọc cấu hình từ file `src/main/resources/application.properties`. File này đang được đưa vào `.gitignore` để tránh lộ thông tin nhạy cảm.

Tạo file cấu hình bằng cách sao chép từ file mẫu:

```powershell
Copy-Item src\main\resources\application.example src\main\resources\application.properties
```

Sau đó chỉnh các giá trị trong `src/main/resources/application.properties`:

- `db.url`
- `db.username`
- `db.password`
- `mail.username`
- `mail.password`
- `qr.bank.code`
- `qr.account.number`
- `qr.account.name`
- `payos.client.id`
- `payos.api.key`
- `payos.checksum.key`

Ví dụ cấu hình kết nối SQL Server:

```properties
db.url=jdbc:sqlserver://localhost:1433;databaseName=QuanLyKhachSan;encrypt=true;trustServerCertificate=true
db.username=sa
db.password=your_password
```

## 5. Cách chạy ứng dụng

Chạy bằng Maven:

```powershell
mvn javafx:run
```

Điểm khởi động của ứng dụng là:

- `com.levitim.app.AppLauncher`

## 6. Cấu trúc thư mục `src`

```text
src/
└── main/
    ├── java/
    │   └── com/levitim/
    │       ├── app/
    │       ├── application/service/
    │       ├── common/util/
    │       ├── domain/
    │       │   ├── dao/
    │       │   ├── dto/
    │       │   ├── entity/
    │       │   └── exception/
    │       ├── infrastructure/persistence/
    │       │   └── dao/
    │       └── presentation/controller/
    │           ├── dangnhap/
    │           ├── khachhang/
    │           ├── manhinhchinh/
    │           ├── phieudatphong/
    │           ├── quanlyphong/
    │           ├── taikhoan/
    │           └── tongquan/
    └── resources/
        ├── application.example
        ├── application.properties
        ├── css/
        ├── images/
        └── views/
```

## 7. Ý nghĩa các nhóm thư mục chính

- `app`: nơi khởi chạy JavaFX application
- `application/service`: nơi đặt logic nghiệp vụ
- `common/util`: các tiện ích dùng chung như cấu hình, email, mật khẩu, session
- `domain/entity`: mô hình dữ liệu nghiệp vụ
- `domain/dao`: interface truy cập dữ liệu
- `domain/dto`: đối tượng trung gian cho từng màn hình hoặc báo cáo
- `domain/exception`: ngoại lệ nghiệp vụ
- `infrastructure/persistence`: kết nối database và các DAO triển khai bằng JDBC
- `presentation/controller`: controller cho các màn hình JavaFX
- `resources/views`: file FXML
- `resources/css`: stylesheet giao diện
- `resources/images`: ảnh dùng trong giao diện

## 8. Các màn hình hiện có

Dựa trên thư mục `resources/views`, project hiện có các màn hình:

- đăng nhập
- màn hình chính
- tổng quan
- quản lý phòng
- phiếu đặt phòng
- khách hàng
- tài khoản

## 9. Lưu ý khi đưa lên Git

Các file và thư mục sau không nên đẩy lên repository:

- `target/`
- `.idea/`
- `.vscode/`
- `src/main/resources/application.properties`

Lý do:

- `target/` là thư mục build sinh tự động
- `.idea/` và `.vscode/` là cấu hình IDE theo máy cá nhân
- `application.properties` có thể chứa thông tin kết nối database, email và khóa thanh toán

## 10. Tài liệu liên quan

- `docs/levitim_architecture.md`: mô tả kiến trúc và cấu trúc mã nguồn
- `SQLQuery.sql`: script khởi tạo cơ sở dữ liệu

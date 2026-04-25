# THUYẾT MINH THIẾT KẾ VÀ KIẾN TRÚC PHẦN MỀM: QUẢN LÝ KHÁCH SẠN LEVITIM

Dưới đây là tài liệu phân tích, thiết kế kiến trúc, cơ sở dữ liệu, giao diện và nền tảng mã nguồn cho ứng dụng Desktop "Quản lý khách sạn LeViTim" dựa trên đặc tả hệ thống và cấu trúc dữ liệu SQL Server.

---

## 1. Tóm tắt nghiệp vụ từ PDF
Hệ thống là giải pháp phần mềm Desktop (JavaFX + SQL Server) dành riêng cho khách sạn LeViTim hoạt động trên nền tảng Windows 10/11 mạng nội bộ, nhằm số hóa toàn bộ quy trình vận hành và sổ sách thủ công. 
Cốt lõi nghiệp vụ xoay quanh hai vai trò:
*   **Lễ tân**: Chịu trách nhiệm vận hành theo ca (check-in, check-out, đặt phòng, ghi nhận dịch vụ phát sinh hằng ngày, thu dọn tiền cọc/hoàn tiền theo đúng quy tắc, bàn giao ca chốt quỹ). Lễ tân không có quyền thay đổi các dữ liệu hoặc hóa đơn đã chốt nếu không có sự phê duyệt.
*   **Quản lý**: Có đầy đủ toàn quyền của Lễ tân, cộng thêm quyền quản trị tài khoản, nhân viên, tạo ca làm, tra cứu và in báo cáo tổng, và **phê duyệt các thay đổi** (điều chỉnh hóa đơn, hoàn tiền đặc biệt sau quyết toán).

Mọi thao tác bắt buộc tuân thủ tính nhanh nhẹn (phản hồi ≤ 2s), giao diện tiếng Việt thân thiện, hiển thị minh bạch lịch sử và các khoản phụ thu phòng tự động chuẩn 100%.

## 2. Mapping bảng SQL ↔ Entity (POJO)
`SQLQuery.sql` là nguồn dữ liệu chuẩn duy nhất (single source of truth) cho mô hình dữ liệu. PDF chỉ dùng cho luồng nghiệp vụ/use case, không dùng để chốt class diagram hay tên bảng/cột.

Các POJO được ánh xạ tỷ lệ 1-1 với cấu trúc DB trong `SQLQuery.sql`, với quy ước sử dụng chuẩn truyền thống (không dùng `record`), gồm đầy đủ private field, constructor, getter/setter.
1.  `NhanVien` ↔ Bảng `NhanVien`
2.  `KhachHang` ↔ Bảng `KhachHang`
3.  `LoaiPhong` ↔ Bảng `LoaiPhong`
4.  `BangGia` ↔ Bảng `BangGia`
5.  `PhuThu` ↔ Bảng `PhuThu`
6.  `Phong` ↔ Bảng `Phong`
7.  `DichVu` ↔ Bảng `DichVu`
8.  `KhuyenMai` ↔ Bảng `KhuyenMai`
9.  `PhieuDatPhong` ↔ Bảng `PhieuDatPhong`
10. `HoaDon` ↔ Bảng `HoaDon`
11. `PhieuThu` ↔ Bảng `PhieuThu`
12. `ChiTietPhieuDatPhong` ↔ Bảng `ChiTietPhieuDatPhong` (Khóa chính kép)
13. `ChiTietDichVu` ↔ Bảng `ChiTietDichVu` (Khóa chính kép)
14. `ChiTietHoaDon` ↔ Bảng `ChiTietHoaDon`
15. `TaiKhoan` ↔ Bảng `TaiKhoan`
16. `CaLam` ↔ Bảng `CaLam`
17. `ChiTietCaLam` ↔ Bảng `ChiTietCaLam` (Bàn giao ca)
18. `CauHinhTienDinhMucCa` ↔ Bảng `CauHinhTienDinhMucCa`
19. `PhieuChi` ↔ Bảng `PhieuChi`
20. `PhieuHoanTien` ↔ Bảng `PhieuHoanTien`

## 3. Cấu trúc cây thư mục đề xuất và 4. Chức năng từng folder
```text
LeViTimHotel/
├── database/ (Chứa script tạo DB, script seed data và lịch sử backup)
├── docs/ (Chứa tài liệu setup, flow hệ thống và RAG logic)
├── src/main/java/com/levitim/
│   ├── app/ (Chứa MainApp chạy JavaFX)
│   ├── config/ (Chứa cấu hình Database, Map Router màn hình, App rules)
│   ├── entity/ (Các POJO Entities ánh xạ từ CSDL)
│   ├── dto/ (Data Transfer Objects: Request, Response dữ liệu giữa form và db)
│   ├── dao/
│   │   ├── interface/ (Định nghĩa hợp đồng CRUD và lọc dữ liệu)
│   │   └── impl/ (Hiện thực hóa DAO giao tiếp bằng JDBC)
│   ├── service/ (Xử lý nghiệp vụ lõi: tính tiền phạt, cọc, check-in, check-out)
│   ├── gui/ (Các JavaFX Controller phân chia theo domain: login, dashboard, booking...)
│   ├── utils/ (Công cụ dùng chung: Validations, Encryption, JDBC Utils, Alert Dialog)
│   ├── exception/ (Các custom exception như BusinessException xử lý lỗi nghiệp vụ)
│   └── mapper/ (Chuyển đổi ResultSet sang Entity nhanh hơn)
└── src/main/resources/
    ├── fxml/ (Chứa toàn bộ layout UI được thiết kế bằng Scene Builder)
    ├── css/ (Chứa design system, color palette và stylesheet chung)
    ├── application.properties (Lưu config DB và môi trường)
    └── help/ (Thư mục chứa knowledge base cho Help module và Chatbot RAG nội bộ)
```

### 3.1 Mapping kiến trúc với code hiện tại (đã chuẩn hóa theo SQL mới)

Codebase hiện tại đang chạy theo layered package cũ, nhưng đã được chuẩn hóa để bám schema mới trong `SQLQuery.sql`:

- `com.levitim.entity` tương ứng với `entity/` (POJO 1-1 theo bảng SQL).
- `com.levitim.dto` tương ứng với `dto/`.
- `com.levitim.dao` tương ứng với `dao/interface/`.
- `com.levitim.dao.impl` tương ứng với `dao/impl/`.
- `com.levitim.service` tương ứng với `service/`.
- `com.levitim.gui` tương ứng với `gui/`.
- `com.levitim.utils.*` tương ứng với `utils/`.
- `com.levitim.exception` tương ứng với `exception/`.

> Quy tắc áp dụng từ bản này: **`SQLQuery.sql` là nguồn sự thật duy nhất**; mọi tên cột/tên bảng trong Entity, DAO SQL phải khớp tuyệt đối.

### 3.2 Các thay đổi bắt buộc đã đồng bộ theo SQLQuery mới

Các điểm khác biệt lớn đã được cập nhật vào mã nguồn:

1. `PhieuDatPhong.khachHang` -> `khachHangDaiDien`.
2. `ChiTietPhieuDatPhong` bổ sung `maKhachHang`, `trangThaiCTPDP`, `thoiGianNhanPhongThucTe`, `thoiGianTraPhongThucTe`.
3. `PhieuThu.maPhieuDatPhong` -> `maChiTietPDP`.
4. `HoaDon.phieuDatPhong` -> `maPhieuDatPhong`, `HoaDon.khuyenMai` -> `maKhuyenMai`, và bổ sung `maChiTietPDP`.
5. `PhieuChi` bổ sung `maNhanVien`.
6. `PhieuHoanTien` bổ sung `maNhanVien`.
7. `ChiTietHoaDon.hoaDon` -> `maHoaDon`.
8. Trạng thái booking chuẩn hóa theo schema:
   - `PhieuDatPhong`: `ChoNhanPhong`, `DaHuy`, `HoanTatNhanPhong`, `HoanTatTraPhong`
   - `ChiTietPhieuDatPhong`: `ChoNhanPhong`, `DaNhanPhong`, `DangLuuTru`, `DaTraPhong`, `DaHuy`, `VangMat`

### 3.2.1 Thành phần kiến trúc đã bổ sung để maintain dài hạn

Các thành phần nền đã được thêm để giảm coupling và dễ mở rộng:

- `com.levitim.mapper`
  - `KhachHangMapper`
  - `PhieuDatPhongMapper`
  - Mục tiêu: tách mapping `ResultSet -> Entity`, tránh copy/paste ở DAO.
- `com.levitim.common.util.ValidationUtils`
  - Chuẩn hóa kiểm tra dữ liệu đầu vào (SĐT, CCCD/Passport, blank check).
  - Đã áp dụng vào flow đặt phòng mới (khách đặt phòng + khách vãng lai).
- `com.levitim.config.ViewRoutes`
  - Quản lý tập trung FXML route constants, tránh hardcode rải rác.
  - Đã tích hợp vào `MainApp` cho màn đăng nhập.

### 3.3 Chuẩn maintain và mở rộng (bắt buộc)

- Khi thêm/chỉnh cột SQL:
  1) cập nhật Entity,
  2) cập nhật mapper/DAO SQL,
  3) cập nhật DTO/service/controller liên quan,
  4) cập nhật tài liệu này.
- Tuyệt đối không viết string SQL hardcode sai tên cột cũ (ví dụ `khachHang`, `phieuDatPhong`, `hoaDon`).
- Mọi câu `INSERT` nên liệt kê rõ tên cột thay vì `INSERT INTO ... VALUES (...)`.
- Các thao tác nghiệp vụ nhiều bước (đặt phòng, check-in, check-out, lập hóa đơn) phải chạy transaction và rollback đầy đủ.
- Khuyến nghị tạo lớp `mapper` riêng cho mỗi entity để tách mapping `ResultSet -> Entity`, tránh duplicate logic ở DAO.

## 5. Ma trận phân quyền
| Module/Chức năng | Quyền Lễ Tân | Quyền Quản Lý |
| :--- | :--- | :--- |
| **Dashboard** | Xem chỉ số ca hiện tại, phòng đang on-site | Xem toàn cầu, doanh thu all-time |
| **Đặt phòng / In / Out**| Toàn quyền vận hành (Tạo, Checkin, Checkout) | Toàn quyền (bao gồm duyệt xóa/hủy ngoại lệ)|
| **Hóa đơn** | Tạo hóa đơn, thu tiền, xem lại | Tra cứu, In, **Phê duyệt sửa đổi hó hóa đơn** |
| **Ca làm / Giao ca** | Mở ca, Kê khai tiền, Chốt ca, Bàn giao ca | Tra cứu tất cả phiếu bàn giao, Setup ca làm |
| **Tài khoản / Nhân viên**| Chỉ cập nhật thông tin cá nhân/đổi MK của mình | Thêm/Xóa/Sửa/Khóa/Reset password mọi NV|
| **Dịch vụ / Phòng / KM**| Xem, Tạo dịch vụ phát sinh ở phòng khách | Toàn quyền thêm, sửa giá, điều chỉnh KM |
| **Thống kê tổng hợp** | Báo cáo theo ca, theo ngày | Không giới hạn khoảng thời gian, xem chi nhánh |

## 6. Danh sách tất cả màn hình & 7. Phân bổ màn hình theo Role

**Màn hình dùng chung (Cả Lễ Tân & Quản lý đều dùng):**
1. Đăng nhập (`LoginController`)
2. Quên mật khẩu đa bước (`ForgotPassController`)
3. Dashboard (`DashboardController`) - *(Dữ liệu hiển thị biến đổi theo Role)*
4. Sơ đồ Phòng (`RoomController`)
5. Danh sách/Form Đặt phòng (`BookingController`)
6. Check-in (`CheckInController`)
7. Check-out & Lập Hóa đơn (`CheckOutController`, `InvoiceController`)
8. Khách hàng (`CustomerController`)
9. Trợ giúp (`HelpController`) & Chatbot nội bộ (`ChatbotController`)

**Màn hình chỉ Lễ Tân:**
11. Bàn giao / Chốt ca trực (`ReceptionShiftController`, `ShiftHandoverController`)

**Màn hình chỉ Quản Lý:**
12. Quản trị Tài khoản (`AccountController`)
13. Quản trị Nhân viên (`EmployeeController`)
14. Quản lý Setup Ca làm (`ShiftDefinitionController`)
15. Quản lý Khuyến mãi (`PromotionController`)
16. Thống kê & Báo cáo Tổng (`StatisticsController`)
17. Phê duyệt điều chỉnh (Duyệt sửa/xóa hóa đơn, duyệt hoàn tiền).

## 8. Kiến trúc ứng dụng (DAO – Service – GUI – Utils)
Áp dụng **Layered Architecture (3-Tiers)** vững chắc:
1. **Presentation Layer (GUI + FXML)**: Nhận Input người dùng từ FXML. Controller KHÔNG ĐƯỢC chứa `java.sql` hay logic tính tiền. Chỉ chứa việc show Alert, format Table.
2. **Business Layer (Service)**: Gánh logic cực kỳ phức tạp (Ví dụ: `CheckOutService` sẽ: 1. Tính toán phụ thu trả trễ dựa trên giờ -> 2. Load đơn giá dịch vụ đã dùng -> 3. Áp dụng Khuyến mãi -> 4. Gọi Dao insert Hóa Đơn -> 5. Trả kết quả về GUI).
3. **Data Access Layer (DAO)**: Implement các interface. Cung cấp thuần túy `findAll()`, `save()`, `update()`. Quản lý Transaction Manual (Rollback nếu insert CT PhieuDatPhong lỗi).

## 9. Thiết kế giao diện tham chiếu
*   **Layout chính**: `BorderPane`. `Left` là Sidebar Menu (Trạng thái icon highlight). `Top` là Header (Tên NV, Avatar, Global Search, Đồng hồ, Nút Mở ca/Chốt ca nhanh). `Center` là nội dung chính, sử dụng `StackPane` để chuyển View không bị lặp.
*   **Bảng màu**: Chuẩn doanh nghiệp. Xanh dương Navy làm màu Primary chủ đạo (Tin cậy). Bảng màu trạng thái cụ thể: Đỏ (Bảo trì/Quá hạn), Vàng/Cam (Phòng chờ nhận/Chưa dọn), Xanh lá (Phòng trống, thanh toán xong).
*   **Phòng (Room View)**: Dạng lưới các `Card`. Mỗi Card hiển thị Số phòng, Loại phòng, Trạng thái (màu nền), và nếu có lưu trú hiển thị tên KH & thời gian dự kiến OUT.
*   **Dashboard**: Tích hợp các Chart JavaFX (LineChart cho doanh thu, PieChart cho tỷ lệ trống).

## 10. Code mẫu Entity (POJO truyền thống)

```java
package com.levitim.entity;
import java.util.Date;

public class KhachHang {
    private String maKH;
    private String hoTenKH;
    private String cccd;
    private String soDienThoai;
    private String diaChi;
    private Boolean gioiTinh;
    private Date ngaySinh;
    private String quocTich;

    public KhachHang() {}

    public KhachHang(String maKH, String hoTenKH, String cccd, String soDienThoai) {
        this.maKH = maKH;
        this.hoTenKH = hoTenKH;
        this.cccd = cccd;
        this.soDienThoai = soDienThoai;
    }
    // Getters and Setters...
    public String getMaKH() { return maKH; }
    public void setMaKH(String maKH) { this.maKH = maKH; }
    
    @Override
    public String toString() {
        return "KhachHang{maKH='" + maKH + "', hoTenKH='" + hoTenKH + "'}";
    }
}
```

## 11. Code mẫu DBConnection

```java
package com.levitim.utils;

import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

public class DBConnection {
    private static Properties prop = new Properties();

    static {
        try (InputStream input = DBConnection.class.getClassLoader().getResourceAsStream("application.properties")) {
            if (input == null) throw new RuntimeException("Sorry, unable to find application.properties");
            prop.load(input);
            Class.forName("com.microsoft.sqlserver.jdbc.SQLServerDriver");
        } catch (Exception ex) {
            ex.printStackTrace();
        }
    }

    public static Connection getConnection() throws SQLException, BusinessException {
        try {
            return DriverManager.getConnection(
                prop.getProperty("db.url"),
                prop.getProperty("db.username"),
                prop.getProperty("db.password")
            );
        } catch (SQLException e) {
            throw new BusinessException("Lỗi kết nối Cơ sở dữ liệu: " + e.getMessage());
        }
    }
}
```

## 12. Code mẫu DAO

```java
package com.levitim.dao.impl;

import com.levitim.dao.interface.KhachHangDAO;
import com.levitim.entity.KhachHang;
import com.levitim.utils.DBConnection;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class KhachHangDAOImpl implements KhachHangDAO {
    @Override
    public List<KhachHang> findAll() {
        List<KhachHang> list = new ArrayList<>();
        String sql = "SELECT * FROM KhachHang";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                KhachHang kh = new KhachHang();
                kh.setMaKH(rs.getString("maKH"));
                kh.setHoTenKH(rs.getString("hoTenKH"));
                kh.setCccd(rs.getString("cccd"));
                kh.setSoDienThoai(rs.getString("soDienThoai"));
                list.add(kh);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }
    // Implement save(), update()...
}
```

## 13. Code mẫu Service (Nghiệp vụ cốt lõi)

```java
package com.levitim.service;

import com.levitim.exception.BusinessException;
import java.time.LocalDateTime;
import java.time.Duration;

public class CheckOutService {

    // Quy tắc 8.5: Phụ thu late check-out
    public double calculateLateCheckOutFee(LocalDateTime thoiGianTraDuKien, LocalDateTime thoiGianThucTe, double donGiaGoc) throws BusinessException {
        if (thoiGianThucTe.isBefore(thoiGianTraDuKien) || thoiGianThucTe.isEqual(thoiGianTraDuKien)) {
            return 0; // Không trễ
        }
        
        int hour = thoiGianThucTe.getHour();
        // So sánh múi giờ trả phòng từ 12-15h, 15-18h... (Cần quy chuẩn theo ngày Out)
        // Đây là code minh họa so sánh giờ.
        if (hour >= 12 && hour < 15) {
            return donGiaGoc * 0.3; // 30%
        } else if (hour >= 15 && hour < 18) {
            return donGiaGoc * 0.5; // 50%
        } else if (hour >= 18) {
            return donGiaGoc; // 100%
        }
        return 0;
    }
    
    // Hàm tổng Checkout dùng Transaction DAO
    public void processCheckOut(String maPhieuDat, String maNhanVienLap, String hinhThucThanhToan) {
        // 1. Tự động lấy tất cả ChiTietDichVu chưa thanh toán.
        // 2. Tính tiền phòng nội trú + Late/Early Checkout
        // 3. Trừ đi tiền cọc.
        // 4. Lưu HoaDon và cập nhật Trạng thái Phong sang 'PhongDangDon'
    }
}
```

## 14. Code mẫu Controller và FXML

**LoginController.java**
```java
package com.levitim.gui.login;

import javafx.fxml.FXML;
import javafx.scene.control.*;
import com.levitim.service.AuthService;
import com.levitim.utils.AlertUtils;
import com.levitim.utils.SessionManager;

public class LoginController {
    @FXML private TextField txtUsername;
    @FXML private PasswordField txtPassword;
    @FXML private Button btnLogin;

    private AuthService authService = new AuthService();

    @FXML
    public void handleLogin() {
        String username = txtUsername.getText();
        String password = txtPassword.getText();
        
        try {
            var taiKhoan = authService.authenticate(username, password);
            SessionManager.setCurrentUser(taiKhoan);
            // Navigate to Dashboard
        } catch (Exception ex) {
            AlertUtils.showError("Lỗi Đăng Nhập", ex.getMessage());
        }
    }
}
```

**login.fxml (Ví dụ trích xuất)**
```xml
<VBox spacing="15" alignment="CENTER" stylesheets="@../css/login.css" xmlns:fx="http://javafx.com/fxml/1" fx:controller="com.levitim.gui.login.LoginController">
    <Label text="HỆ THỐNG QUẢN LÝ KHÁCH SẠN LEVITIM" styleClass="title-label"/>
    <TextField fx:id="txtUsername" promptText="Tên đăng nhập" styleClass="input-field"/>
    <PasswordField fx:id="txtPassword" promptText="Mật khẩu" styleClass="input-field"/>
    <Button fx:id="btnLogin" text="ĐĂNG NHẬP" onAction="#handleLogin" styleClass="primary-btn"/>
</VBox>
```

## 15. CSS Giao diện (app.css)
```css
/* Màu thương hiệu & doanh nghiệp */
.root {
    -fx-font-family: "Segoe UI", sans-serif;
    -fx-background-color: #F4F6F9;
}
.sidebar {
    -fx-background-color: #1A2238; /* Xanh đen */
}
.primary-btn {
    -fx-background-color: #2F80ED;
    -fx-text-fill: white;
    -fx-font-weight: bold;
    -fx-border-radius: 5px;
    -fx-background-radius: 5px;
    -fx-cursor: hand;
}
.primary-btn:hover {
    -fx-background-color: #1F6BD8;
}
.room-card-trong {
    -fx-background-color: #27AE60; /* Xanh lá */
    -fx-text-fill: white;
}
.room-card-dangsudung {
    -fx-background-color: #E2B93B; /* Vàng */
}
```

## 16. Thiết kế Chatbot RAG nội bộ
Thay vì để Bot gọi API LLM trả lời tự do, kiến trúc RAG tích hợp như sau:
*   **Knowledge Base**: Là các file `.md` trong thư mục `resources/help/` (Hỗ trợ nghiệp vụ).
*   **Data Base Hook**: Một Service trung gian nhận từ khóa.
    *   *Nếu User hỏi: "Quy trình check in?"* -> Tương thích RAG -> Load markdown, dùng regex hoặc Java text processing hiện câu trả lời.
    *   *Nếu User hỏi: "Cho tôi biết các phòng trống"* -> Hệ thống phân loại intent (Ý định) là truy vấn DB -> Gọi `PhongService.getPhongTrong()`, parser dữ liệu thành dòng chat trả lên Chat UI của JavaFX.

## 17. Hướng dẫn cài đặt (`installation-guide.md`)
1.  **Môi trường**: Cài đặt JDK 17+ và SQL Server 2019+.
2.  **Database Setup**: Chạy Management Studio, mở file `SQLQuery.sql`, thực thi (F5) toàn bộ. Thêm script bảng `seed-data.sql` nếu có.
3.  **Config**: Sửa file `src/main/resources/application.properties` để khớp mật khẩu `sa` của SQL Server.
4.  **IDE Setup**: Mở IntelliJ IDEA / Eclipse. Chọn "Open as Maven Project". Đợi IDE tải file `pom.xml`. Cài JavaFX SDK trong module setting (Nếu không dùng Maven plugin module path).
5.  **Chạy ứng dụng**: Run main file `MainApp.java`.

## 18. Hướng dẫn đóng gói (`packaging-guide.md`)
Sử dụng **Maven Shade Plugin** hoặc **Maven Assembly** để đóng gói toàn bộ thư viện và resource thành Fat Jar:
1. Thêm plugin vào `pom.xml`.
2. Chỉnh `manifest` trỏ vào class wrapper tĩnh (Ví dụ: `AppLauncher.java` calls `MainApp.main`) để tránh lỗi classloader JavaFX cổ điển trên Java 11+.
3. Mở Terminal tại gốc project, gõ:
   `mvn clean install` hoặc `mvn clean package`
4. Lấy file `.jar` tại thư mục `/target/LeViTimHotel-1.0-jar-with-dependencies.jar`.
5. Run Command cho người dùng: 
   `java -jar LeViTimHotel-1.0-jar-with-dependencies.jar`

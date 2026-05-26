# KẾ HOẠCH TỐI ƯU HIỆU NĂNG & CẢI TIẾN TÍNH NĂNG CHECK-IN

> Ngày tạo: 2026-05-19
> Project: LeViTiM Hotel Management (JavaFX + SQL Server)
> Tổng file Java: 168 | File lớn nhất: BookingController.java (7339 dòng)

---

## PHẦN A: TỐI ƯU HIỆU NĂNG APP

### Tổng quan vấn đề

App bị lag/freeze trên một số máy (đặc biệt máy RAM ≤ 8GB) do 4 nguyên nhân chính:

1. **Không có Connection Pool** — mỗi query tạo connection mới (200-500ms/lần)
2. **N+1 Query** trong `prefetchBookingCaches()` — 50 phòng × 2 queries = 100 queries thừa
3. **DB queries chạy trên UI thread** — block giao diện khi DB chậm
4. **Preload 17 views + 5 data tasks tuần tự** — login mất 15-20 giây

---

### Fix 1: Thêm HikariCP Connection Pool

**Mức độ ưu tiên: 🔴 CAO NHẤT**
**Thời gian ước tính: ~10 phút**
**File ảnh hưởng: 2 file (pom.xml + DatabaseConnection.java)**
**Rủi ro: THẤP — 0 file DAO nào bị thay đổi**

#### 1.1. Thêm dependency vào `pom.xml`

```xml
<!-- HikariCP Connection Pool -->
<dependency>
    <groupId>com.zaxxer</groupId>
    <artifactId>HikariCP</artifactId>
    <version>5.1.0</version>
</dependency>
```

#### 1.2. Sửa `DatabaseConnection.java`

**TRƯỚC:**
```java
public class DatabaseConnection {
    private static final String DB_URL  = EnvReader.get("db.url", "");
    private static final String DB_USER = EnvReader.get("db.username", "");
    private static final String DB_PASS = EnvReader.get("db.password", "");

    public static Connection getConnection() throws SQLException {
        if (DB_URL == null || DB_URL.isBlank() || DB_USER == null || DB_USER.isBlank()) {
            throw new SQLException("Missing DB config: db.url or db.username in .env");
        }
        return DriverManager.getConnection(DB_URL, DB_USER, DB_PASS);
    }
}
```

**SAU:**
```java
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

public class DatabaseConnection {
    private static final String DB_URL  = EnvReader.get("db.url", "");
    private static final String DB_USER = EnvReader.get("db.username", "");
    private static final String DB_PASS = EnvReader.get("db.password", "");

    private static final HikariDataSource dataSource;

    static {
        if (DB_URL == null || DB_URL.isBlank() || DB_USER == null || DB_USER.isBlank()) {
            throw new RuntimeException("Missing DB config: db.url or db.username in .env");
        }
        HikariConfig config = new HikariConfig();
        config.setJdbcUrl(DB_URL);
        config.setUsername(DB_USER);
        config.setPassword(DB_PASS);

        // Pool tuning cho app desktop (1 user)
        int cores = Runtime.getRuntime().availableProcessors();
        config.setMinimumIdle(Math.max(2, Math.min(cores - 1, 5)));
        config.setMaximumPoolSize(Math.max(5, Math.min(cores + 1, 15)));

        config.setConnectionTimeout(5000);     // đợi tối đa 5s (thay vì 15s mặc định)
        config.setIdleTimeout(300000);          // connection rảnh 5 phút → đóng
        config.setMaxLifetime(600000);          // connection sống tối đa 10 phút
        config.setLeakDetectionThreshold(30000); // cảnh báo nếu connection dùng > 30s

        // SQL Server specific
        config.addDataSourceProperty("sendStringParametersAsUnicode", "false");

        dataSource = new HikariDataSource(config);
    }

    public static Connection getConnection() throws SQLException {
        return dataSource.getConnection();
    }

    /** Gọi khi app tắt để đóng pool sạch sẽ */
    public static void closePool() {
        if (dataSource != null && !dataSource.isClosed()) {
            dataSource.close();
        }
    }
}
```

#### Kết quả mong đợi

| Metric | Trước | Sau |
|--------|-------|-----|
| Thời gian mỗi getConnection() | 200-500ms | 1-5ms |
| Tổng thời gian I/O cho 100 queries | 20-50s | 0.1-0.5s |
| Máy 8GB RAM bị freeze | Thường xuyên | Hiếm khi |

---

### Fix 2: Sửa N+1 Query trong `prefetchBookingCaches()`

**Mức độ ưu tiên: 🔴 CAO**
**Thời gian ước tính: ~15 phút**
**File ảnh hưởng: 3 file**
**Rủi ro: THẤP**

#### 2.1. Vấn đề hiện tại

`BookingController.java` dòng 4629-4644:

```java
// ❌ N+1: 50 phòng × 2 queries = 100 queries riêng lẻ
for (String roomId : ganttRoomIds) {
    bookingService.findRoomTypeId(roomId);          // 1 query/phòng
    bookingService.resolveRoomDisplayName(roomId);   // 1 query/phòng
}
```

#### 2.2. Giải pháp: Thêm batch query methods

**File `IRoomDAO.java` — thêm method mới:**
```java
Map<String, String> findRoomTypeIdsByRoomIds(List<String> roomIds) throws SQLException;
Map<String, String> findRoomDisplayNamesByRoomIds(List<String> roomIds) throws SQLException;
```

**File `RoomDAO.java` — implement:**
```java
@Override
public Map<String, String> findRoomTypeIdsByRoomIds(List<String> roomIds) throws SQLException {
    if (roomIds == null || roomIds.isEmpty()) return Map.of();
    String placeholders = String.join(",", Collections.nCopies(roomIds.size(), "?"));
    String sql = "SELECT roomId, roomTypeId FROM Room WHERE roomId IN (" + placeholders + ")";
    Map<String, String> result = new HashMap<>();
    try (Connection conn = DatabaseConnection.getConnection();
         PreparedStatement ps = conn.prepareStatement(sql)) {
        for (int i = 0; i < roomIds.size(); i++) {
            ps.setString(i + 1, roomIds.get(i));
        }
        try (ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                result.put(rs.getString("roomId"), rs.getString("roomTypeId"));
            }
        }
    }
    return result;
}

@Override
public Map<String, String> findRoomDisplayNamesByRoomIds(List<String> roomIds) throws SQLException {
    if (roomIds == null || roomIds.isEmpty()) return Map.of();
    String placeholders = String.join(",", Collections.nCopies(roomIds.size(), "?"));
    String sql = "SELECT roomId, roomName FROM Room WHERE roomId IN (" + placeholders + ")";
    Map<String, String> result = new HashMap<>();
    try (Connection conn = DatabaseConnection.getConnection();
         PreparedStatement ps = conn.prepareStatement(sql)) {
        for (int i = 0; i < roomIds.size(); i++) {
            ps.setString(i + 1, roomIds.get(i));
        }
        try (ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                result.put(rs.getString("roomId"), rs.getString("roomName"));
            }
        }
    }
    return result;
}
```

**File `BookingController.java` — sửa `prefetchBookingCaches()`:**
```java
// ✅ Batch: 2 queries thay vì 100
try {
    roomTypeIdByRoomIdCache.putAll(bookingService.findRoomTypeIdsByRoomIds(ganttRoomIds));
} catch (ServiceException ignored) {}

try {
    Map<String, String> names = bookingService.findRoomDisplayNamesByRoomIds(ganttRoomIds);
    for (var entry : names.entrySet()) {
        if (!roomDisplayNameCache.containsKey(entry.getKey())) {
            roomDisplayNameCache.put(entry.getKey(), entry.getValue());
        }
    }
} catch (ServiceException ignored) {}
```

#### Kết quả mong đợi

| Metric | Trước | Sau |
|--------|-------|-----|
| Số queries trong prefetch | ~100 | 2 |
| Thời gian prefetch (với pool) | ~0.5s | ~0.01s |

---

### Fix 3: Chuyển DB queries sang background thread

**Mức độ ưu tiên: 🟡 TRUNG BÌNH**
**Thời gian ước tính: ~30 phút**
**File ảnh hưởng: BookingController.java (và một số controller khác)**
**Rủi ro: TRUNG BÌNH — cần test kỹ UI threading**

#### 3.1. Vấn đề

`reloadData()` gọi 24 lần trong BookingController, mỗi lần = 3+ DB queries **chạy trên JavaFX UI thread** → block giao diện.

#### 3.2. Giải pháp: Wrap `reloadData()` bằng `CompletableFuture`

```java
private void reloadData() {
    CompletableFuture.runAsync(() -> {
        try {
            List<String> roomIds = new ArrayList<>(bookingService.getActiveRoomIdsOrdered());
            List<PendingDepositRowDto> rows = new ArrayList<>(bookingService.getPendingDepositRows());

            Platform.runLater(() -> {
                ganttRoomIds = roomIds;
                loadedRowsCache.clear();
                loadedRowsCache.addAll(rows);
                prefetchBookingCaches();
                refreshFilteredRowsAndVisuals();
            });
        } catch (ServiceException ex) {
            Platform.runLater(() -> {
                rows.clear();
                loadedRowsCache.clear();
                ganttRoomIds.clear();
                if (lblSummary != null) {
                    lblSummary.setText("Không tải được dữ liệu");
                }
                ModalUtils.showError("Lỗi tải dữ liệu", ex.getMessage());
            });
        }
    });
}
```

> **Lưu ý:** Cần thêm loading indicator để user biết đang tải dữ liệu.

---

### Fix 4: Preload song song (parallel) khi đăng nhập

**Mức độ ưu tiên: 🟡 TRUNG BÌNH**
**Thời gian ước tính: ~10 phút**
**File ảnh hưởng: LoginLoadingController.java**
**Rủi ro: THẤP**

#### 4.1. Vấn đề

```java
// ❌ Tuần tự — 17 views + 5 tasks = ~20 giây trên máy yếu
for (String route : preloadRoutes) {
    MainApp.preloadView(route);
}
for (Runnable task : preloadDataTasks) {
    task.run();
}
```

#### 4.2. Giải pháp: Dùng ExecutorService với auto-detect CPU

```java
// ✅ Song song — tự detect số nhân CPU
int cores = Runtime.getRuntime().availableProcessors();
int threads = Math.max(1, Math.min(cores - 1, 4)); // giữ 1 core cho UI, tối đa 4 worker

ExecutorService pool = Executors.newFixedThreadPool(threads);
List<Future<?>> futures = new ArrayList<>();

for (String route : preloadRoutes) {
    futures.add(pool.submit(() -> {
        try {
            MainApp.preloadView(route);
        } catch (Exception ignored) {}
        completedSteps.incrementAndGet();
    }));
}
for (Runnable task : preloadDataTasks) {
    futures.add(pool.submit(() -> {
        try {
            task.run();
        } catch (Exception ignored) {}
        completedSteps.incrementAndGet();
    }));
}

pool.shutdown();
```

> **Lưu ý quan trọng:** `FXMLLoader.load()` có thể cần chạy trên FX Application Thread cho một số component.
> Cần kiểm tra kỹ — nếu gặp lỗi, chỉ song song hóa **data tasks** (5 tasks), giữ views preload tuần tự.

#### Kết quả mong đợi

| Metric | Trước | Sau |
|--------|-------|-----|
| Thời gian login loading (máy i5) | ~15-20s | ~4-6s |
| Thời gian login loading (máy i3) | ~25-40s | ~8-12s |

---

### Fix 5: Cleanup view cache khi logout

**Mức độ ưu tiên: 🟢 THẤP**
**Thời gian ước tính: ~5 phút**
**File ảnh hưởng: MainShellController.java**
**Rủi ro: THẤP**

#### Vấn đề

```java
// viewCache và controllerCache không bao giờ được giải phóng
private final Map<String, Parent> viewCache = new HashMap<>();
private final Map<String, Object> controllerCache = new HashMap<>();
```

#### Giải pháp: Clear cache khi logout

Trong method logout (dòng 331-340):

```java
itemLogout.setOnAction(e -> {
    boolean confirm = ModalUtils.showConfirmation("Xác nhận", "Đăng xuất khỏi hệ thống?");
    if (confirm) {
        // ✅ Clear cache trước khi logout
        viewCache.clear();
        controllerCache.clear();

        SessionManager.getInstance().logout();
        try {
            MainApp.setRoot(ViewRoutes.LOGIN, "LeViTiM Hotel — Sign in", 1050, 700);
        } catch (Exception ex) {
            ex.printStackTrace();
        }
    }
});
```

---

### Tổng kết Fix hiệu năng

| # | Fix | File sửa | Thời gian | Hiệu quả |
|---|-----|----------|-----------|-----------|
| 1 | HikariCP | 2 | 10 phút | ⭐⭐⭐⭐⭐ (giải quyết 70% lag) |
| 2 | Fix N+1 query | 3 | 15 phút | ⭐⭐⭐⭐ (giảm 98 queries thừa) |
| 3 | Async DB queries | 1-5 | 30 phút | ⭐⭐⭐ (hết freeze UI) |
| 4 | Preload song song | 1 | 10 phút | ⭐⭐⭐ (login nhanh 3-4x) |
| 5 | Clear view cache | 1 | 5 phút | ⭐⭐ (tiết kiệm RAM) |

**Thứ tự fix khuyến nghị:** 1 → 2 → 3 → 4 → 5

---

## PHẦN B: CẢI TIẾN TÍNH NĂNG CHECK-IN — VALIDATE CCCD

### Tổng quan vấn đề hiện tại

Qua khảo sát code, phát hiện **2 lỗ hổng nghiệp vụ** trong luồng check-in:

#### Lỗ hổng 1: CCCD KHÔNG được validate khi check-in

- `BookingService.checkInPreBookedDetailByIdentity()` **CÓ SẴN** logic kiểm tra CCCD (dòng 697-706)
- Nhưng `BookingController.confirmCheckinModal()` gọi `checkInPreBookedDetail(id, staffId)` → delegate với `identityCard = null`
- → Block kiểm tra CCCD **KHÔNG BAO GIỜ chạy**

#### Lỗ hổng 2: Không kiểm tra khách thuộc phiếu đặt phòng

- `confirmCheckinModal()` cho phép thêm **BẤT KỲ khách nào** có trong hệ thống
- Không kiểm tra: "Khách này có nằm trong danh sách khách của phiếu đặt phòng không?"
- → Người lạ có thể check-in vào phòng người khác đã đặt

### Mô hình quan hệ dữ liệu hiện tại

```
Reservation (Phiếu đặt phòng)
    │
    ├── 1:N ──── ReservationDetail (Chi tiết — mỗi phòng 1 record)
    │                 │
    │                 │
    └── N:N ──── GuestDetail (Bảng liên kết khách — phiếu — phòng)
                      │
                      └──── Guest (Khách hàng, có trường identityCard = CCCD)
```

### Yêu cầu mới

1. **Khi check-in (nhận phòng):** Chỉ cho phép khách có CCCD **đã được gắn với cùng mã phiếu đặt phòng** (Reservation) mới được check-in
2. **Nếu CCCD không thuộc phiếu đặt phòng hoặc không có:** Từ chối check-in
3. **Cho phép nhập nhiều CCCD** cùng lúc để check-in tất cả khách trong phòng

---

### Kế hoạch thực hiện

#### Bước 1: Sửa `confirmCheckinModal()` trong `BookingController.java`

**Hiện tại (dòng ~1208):**
```java
// ❌ Không truyền CCCD → bypass validation
bookingService.checkInPreBookedDetail(reservationDetailId, staffId);
```

**Sau khi sửa:**
```java
// ✅ Thu thập tất cả CCCD từ danh sách khách check-in
List<String> identityCards = new ArrayList<>();
for (Guest guest : checkinGuestRows) {
    String cccd = guest.getIdentityCard();
    if (cccd == null || cccd.isBlank()) {
        ModalUtils.showError("Lỗi check-in",
            "Khách \"" + guest.getFullName() + "\" chưa có CCCD. Không thể nhận phòng.");
        return;
    }
    identityCards.add(cccd.trim());
}

if (identityCards.isEmpty()) {
    ModalUtils.showError("Lỗi check-in", "Vui lòng nhập ít nhất 1 CCCD để nhận phòng.");
    return;
}

// Gọi service với danh sách CCCD
bookingService.checkInPreBookedDetailWithIdentities(
    reservationDetailId, staffId, identityCards
);
```

#### Bước 2: Thêm method mới trong `BookingService.java`

```java
/**
 * Check-in phòng đặt trước — validate TẤT CẢ CCCD phải thuộc phiếu đặt phòng.
 *
 * @param reservationDetailId mã chi tiết phiếu (phòng cụ thể)
 * @param staffId             mã nhân viên thao tác
 * @param identityCards       danh sách CCCD của khách check-in
 * @throws ServiceException   nếu bất kỳ CCCD nào không thuộc phiếu
 */
public void checkInPreBookedDetailWithIdentities(
        String reservationDetailId,
        String staffId,
        List<String> identityCards) throws ServiceException {

    // 1. Tìm ReservationDetail → lấy reservationId
    ReservationDetail detail = findReservationDetailOrThrow(reservationDetailId);
    String reservationId = detail.getReservationId();

    // 2. Validate TỪNG CCCD phải thuộc phiếu đặt phòng
    for (String cccd : identityCards) {
        boolean belongsToReservation =
            guestDetailDAO.existsGuestIdentityInReservation(reservationId, cccd);

        if (!belongsToReservation) {
            throw new ServiceException(
                "CCCD \"" + cccd + "\" không thuộc phiếu đặt phòng " + reservationId
                + ". Không thể nhận phòng."
            );
        }
    }

    // 3. Check-in (dùng logic hiện có)
    checkInPreBookedDetailByIdentity(reservationDetailId, staffId, identityCards.get(0));

    // 4. Gắn tất cả khách vào phòng
    for (String cccd : identityCards) {
        guestDetailDAO.assignDetailForGuestIdentity(reservationId, cccd, reservationDetailId);
    }
}
```

#### Bước 3: Sửa UI form check-in — hỗ trợ nhập nhiều CCCD

**Hiện tại:** Form chỉ có 1 ô nhập `txtCheckinGuestPhone` (tìm theo SĐT/CCCD), thêm khách từng người.

**Cải tiến:**

```
┌─────────────────────────────────────────────────────┐
│          NHẬN PHÒNG — Phiếu: RES001-D01             │
│                                                      │
│  Phòng: P101 (Deluxe)                               │
│                                                      │
│  ┌──── Nhập CCCD khách hàng ─────────────────────┐  │
│  │  CCCD 1: [____________] [Kiểm tra] ✅ Nguyễn A │  │
│  │  CCCD 2: [____________] [Kiểm tra] ✅ Trần B   │  │
│  │  CCCD 3: [____________] [Kiểm tra] ❌ Không    │  │
│  │                         thuộc phiếu             │  │
│  │  [+ Thêm CCCD]                                  │  │
│  └──────────────────────────────────────────────────┘  │
│                                                      │
│  Trạng thái: 2/3 CCCD hợp lệ                        │
│                                                      │
│  [Hủy]                    [Xác nhận nhận phòng]      │
│                                                      │
└─────────────────────────────────────────────────────┘
```

**Logic UI:**

1. Hiển thị danh sách ô nhập CCCD (mặc định 1 ô, bấm "Thêm CCCD" để thêm ô)
2. Khi nhập CCCD → bấm "Kiểm tra" hoặc nhấn Enter:
   - Gọi `guestDetailDAO.existsGuestIdentityInReservation(reservationId, cccd)`
   - ✅ Thuộc phiếu → hiển thị tên khách, đánh dấu xanh
   - ❌ Không thuộc → hiển thị "Không thuộc phiếu", đánh dấu đỏ
3. Nút "Xác nhận" chỉ **enable** khi TẤT CẢ CCCD đều hợp lệ (✅)
4. Khi xác nhận → gọi `bookingService.checkInPreBookedDetailWithIdentities(...)`

#### Bước 4: Kiểm tra/bổ sung DAO

**File `GuestDetailDAO.java` — kiểm tra method đã có:**

```java
// ✅ Đã có sẵn (cần verify)
boolean existsGuestIdentityInReservation(String reservationId, String identityCard)

// ✅ Đã có sẵn (cần verify)
void assignDetailForGuestIdentity(String reservationId, String identityCard, String detailId)
```

**Nếu chưa có, thêm:**

```java
/**
 * Kiểm tra CCCD có thuộc phiếu đặt phòng không
 * (qua bảng GuestDetail JOIN Guest)
 */
public boolean existsGuestIdentityInReservation(
        String reservationId, String identityCard) throws SQLException {
    String sql = """
        SELECT 1 FROM GuestDetail gd
        INNER JOIN Guest g ON g.guestId = gd.guestId
        WHERE gd.reservationId = ?
          AND g.identityCard = ?
        """;
    try (Connection conn = DatabaseConnection.getConnection();
         PreparedStatement ps = conn.prepareStatement(sql)) {
        ps.setString(1, reservationId);
        ps.setString(2, identityCard.trim());
        try (ResultSet rs = ps.executeQuery()) {
            return rs.next();
        }
    }
}
```

---

### Tổng kết cải tiến Check-in

| # | Việc cần làm | File | Thời gian |
|---|-------------|------|-----------|
| 1 | Sửa `confirmCheckinModal()` — truyền CCCD list | BookingController.java | 20 phút |
| 2 | Thêm `checkInPreBookedDetailWithIdentities()` | BookingService.java | 15 phút |
| 3 | Sửa UI form check-in — nhiều ô CCCD | BookingController.java + FXML | 40 phút |
| 4 | Verify/thêm DAO methods | GuestDetailDAO.java | 10 phút |
| 5 | Test toàn bộ luồng check-in | — | 30 phút |

**Tổng thời gian ước tính: ~2 giờ**

---

## PHẦN C: THỨ TỰ THỰC HIỆN TỔNG THỂ

```
Giai đoạn 1 (Ưu tiên cao — 25 phút):
  ├── Fix 1: HikariCP Connection Pool       (10 phút)
  └── Fix 2: Sửa N+1 Query                  (15 phút)
      → Test: App không còn lag khi mở Booking

Giai đoạn 2 (Ưu tiên trung bình — 45 phút):
  ├── Fix 3: Async DB queries               (30 phút)
  ├── Fix 4: Preload song song              (10 phút)
  └── Fix 5: Clear view cache               (5 phút)
      → Test: Login nhanh, navigate mượt

Giai đoạn 3 (Tính năng mới — 2 giờ):
  ├── Sửa logic check-in validate CCCD      (45 phút)
  ├── Sửa UI form check-in nhiều CCCD       (40 phút)
  └── Test toàn bộ luồng check-in           (30 phút)
      → Test: Chỉ CCCD thuộc phiếu mới check-in được
```

**Tổng thời gian toàn bộ: ~3 giờ 10 phút**

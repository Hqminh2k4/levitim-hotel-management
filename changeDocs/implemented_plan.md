# Implemented Plan — LeViTiM (`src/` migration)

**Nguồn sự thật (bắt buộc tuân thủ):** `main.md` (phạm vi & luồng nghiệp vụ), `docs/final.sql` (schema DB), `main_mau/` (GUI/logic mẫu), `src/` (code mới).  
**Lưu ý quan trọng:** Trong repo **không có** file `N5*.pdf`. `main.md` còn tham chiếu “theo pdf” cho % hoàn, mốc giờ chi tiết; các giá trị đó **chưa có trong repo** → được liệt kê ở **Mục 8 — Câu hỏi bắt buộc**, **không tự điền**.

**Stack:** Java 17, JavaFX 17, JDBC SQL Server, JUnit 5 (đã có trong `pom.xml`).  
**Không có HTTP API** trong `src` hiện tại; “endpoint” dưới đây = **điểm vào Controller** (FXML handlers / public method gọi từ UI).

---

## 0) Executive Summary

### 0.1 Thứ tự triển khai ưu tiên (nghiệp vụ + kỹ thuật)

1. **Chuẩn hóa tầng DAO & Service theo interface + thư mục chuẩn** (theo “Quy ước CHỐT” ở mục 0.3) trên các bảng **đã dùng** cho màn Booking hiện tại — mục tiêu: không phá `BookingView` / `BookingController`, nhưng mở đường cho nghiệp vụ mới.
2. **Đặt trước — đọc dữ liệu Gantt + lọc theo `reservationId`** (`main.md` mục F): slice nhỏ, chủ yếu đọc + filter UI, ít ghi DB → rủi ro thấp, kiểm nhanh.
3. **Thu cọc (`DepositReceipt`)**: refactor sang service/dao interface, chuẩn hóa validate theo `main.md` mục B (*50% chỉ áp dụng khi `main.md` nêu rõ hoặc bạn xác nhận*).
4. **Các nghiệp vụ có giao dịch & thay đổi trạng thái**: hủy (B1), no-show (B2), đổi phòng (B3/C/K), check-in/out (D/E/L), phụ thu snapshot (E/H/O/P), hóa đơn & thanh toán (G/M) — **mỗi phase = 1 use case nhỏ**, luôn kèm test tối thiểu.
5. **Walk-in (J–P)**: làm sau khi Pre-booking ổn định; tách logic theo `Reservation.bookingType = WalkIn`.

### 0.2 Nguyên tắc giữ GUI

- Giữ **FXML và flow GUI** đang chạy trong `src` (và tham chiếu `main_mau`) càng nhiều càng tốt.
- Ưu tiên đổi **BookingController → gọi Service interface** thay vì nhét SQL/DAO trực tiếp.
- DTO: chỉ thêm field khi UI cần; ưu tiên backward compatible trước, breaking changes làm theo kế hoạch migration.

### 0.3 Quy ước thư mục & đặt tên (CHỐT — áp dụng toàn bộ `src/`)

> Quy ước này dùng “style giống TS”: có thư mục `interfaces/` và `impl/` (Java không cho package tên `implements`).  
> **Không dùng** `Jdbc*` prefix, **không dùng** `*Impl` suffix.

#### 0.3.1 Service
- **Thư mục**
  - `src/main/java/com/levitim/services/interfaces/` : chứa **service interface**
  - `src/main/java/com/levitim/services/impl/` : chứa **service implementation**  
    *(Trong Java **không** đặt package tên `implements` — đó là từ khóa; dùng `impl`.)*
- **Đặt tên**
  - Interface: `I<Domain>Service.java` (VD: `IBookingService.java`, `IAuthService.java`)
  - Implementation: `<Domain>Service.java` (VD: `BookingService.java`, `AuthService.java`)
- **Ràng buộc**
  - **KHÔNG dùng** hậu tố `*Impl`
  - Controller **chỉ phụ thuộc interface** (VD: `IBookingService`)
  - Service implementation **implements** interface tương ứng

#### 0.3.2 DAO
- **Thư mục**
  - `src/main/java/com/levitim/dao/interfaces/` : chứa **DAO interface**
  - `src/main/java/com/levitim/dao/impl/` : chứa **DAO implementation** *(cùng lý do: không dùng package tên `implements`.)*
- **Đặt tên**
  - Interface: `I<TableName>DAO.java` (VD: `IRoomRateDAO.java`)
  - Implementation: `<TableName>DAO.java` (VD: `RoomRateDAO.java`)
- **Ràng buộc**
  - **KHÔNG dùng** tiền tố `Jdbc*` (VD: `JdbcRoomRateDAO` là **SAI** theo quy ước CHỐT)
  - Mỗi DAO **bắt buộc map 1–1** với đúng một bảng trong `final.sql`
  - **Cấm** tạo DAO tổng hợp/thống kê nếu DB không có bảng tương ứng (thống kê/tổng hợp làm ở Service, gọi nhiều DAO hợp lệ)

#### 0.3.3 Exception
- Có thể đặt tại `services/exceptions/` hoặc đặt chung trong `services/` (tùy bạn muốn gọn hay tách).
- Không đưa dữ liệu nhạy cảm vào exception message/DTO.

#### 0.3.4 “Guardrails” kiểm tra naming
- Nếu trong code/plan xuất hiện:
  - class bắt đầu bằng `Jdbc` → **SAI**, phải đổi về `<TableName>DAO`
  - class kết thúc bằng `Impl` → **SAI**, phải đổi về `<Domain>Service`
- Interface bắt buộc có prefix `I` và nằm trong `interfaces/`.
- Implementation nằm trong `impl/` và implements interface tương ứng.

---

## 1) DB Truth (`docs/final.sql`)

### 1.1 Danh sách bảng (CREATE TABLE)

| Table | PK | FK chính (rút gọn) |
|-------|----|---------------------|
| `RoomType` | `roomTypeId` | — |
| `Room` | `roomId` | `roomTypeId` → `RoomType` |
| `RoomRate` | `rateId` | `roomTypeId` → `RoomType` |
| `ExtraService` | `serviceId` | — |
| `Promotion` | `promoCode` | — |
| `Staff` | `staffId` | — |
| `UserAccount` | `username` (theo file SQL; kiểm tra đúng cột PK khi implement) | `staffId` → `Staff` |
| `Guest` | `guestId` | — |
| `SurchargePolicy` | `policyId` | `roomTypeId` → `RoomType` |
| `RoomAsset` | `assetId` | `roomId` → `Room` (nullable) |
| `Shift` | `shiftId` | — |
| `CashFloatConfig` | `configId` | — |
| `ShiftRecord` | `recordId` | `shiftId`, `staffId`, `floatConfigId` |
| `Reservation` | `reservationId` | `staffId` → `Staff` |
| `ReservationDetail` | `detailId` | `reservationId` → `Reservation`, `roomId` → `Room` |
| `GuestDetail` | `guestDetailId` | `reservationId`, `detailId?`, `guestId` |
| `SurchargeRecord` | `surchargeId` | `reservationDetailId`, `createdByStaffId` |
| `TimeSurchargeDetail` | `detailId` | `surchargeId`, `policyId` |
| `DamageSurchargeDetail` | `detailId` | `surchargeId`, `assetId` |
| `StayExtension` | `extensionId` | `reservationDetailId`, `createdByStaffId` |
| `DepositReceipt` | `receiptId` | `staffId`, `reservationDetailId` |
| `RoomChangeRecord` | `recordId` | `reservationDetailId`, `oldRoomId`, `newRoomId`, `staffId` |
| `ExpenseVoucher` | `voucherId` | `shiftRecordId` |
| `ServiceUsage` | `usageId` | `reservationDetailId`, `serviceId` |
| `RefundReceipt` | `refundId` | `staffId`, **`receiptId` → `DepositReceipt`** |
| `Invoice` | `invoiceId` | `shiftRecordId`, **`reservationId` UNIQUE** |
| `InvoiceDetail` | `lineItemId` | `invoiceId`, `reservationDetailId` |

### 1.2 Cột / ràng buộc liên quan trực tiếp `main.md`

- **`Reservation`:** `bookingType` ∈ `PreBooked` | `WalkIn`; `statusReservation` ∈ `Pending` | `Cancelled` | `CheckedIn` | `CheckedOut` (CHECK trong SQL).
- **`ReservationDetail`:** `statusRD` ∈ `Pending` | `CheckedIn` | `InHouse` | `CheckingOut` | `CheckedOut` | `Cancelled` | `NoShow`; `actualCheckInTime`, `actualCheckOutTime`; `actualRentalPrice`, `rentalType` (0 đêm / 1 giờ).
- **`DepositReceipt`:** `depositAmount`, `paymentMethod` BIT (0 Cash / 1 Bank) — **không có cột “pending/success”** trong schema đã trích.
- **`Invoice`:** bắt buộc `shiftRecordId`; tổng tiền snapshot; `paymentMethod` BIT; `paymentDate` NULL được phép.
- **Phụ thu / snapshot:** `SurchargeRecord`, `TimeSurchargeDetail`, `DamageSurchargeDetail`; cấu hình `SurchargePolicy` (`surchargeType`, `penaltyPercent`, `minSafeTime`, …).
- **Khách / import:** `Guest` (`fullName`, `identityCard`, `phone`, `guestAddress`, `gender`, `dateOfBirth`, `nationality`); `GuestDetail` liên kết đoàn/phòng.

### 1.3 Mapping: Table → Entity → DAO interface/implementation (chuẩn CHỐT)

- **DAO interface**: `com.levitim.dao.interfaces.I<TableName>DAO`
- **DAO implementation**: `com.levitim.dao.impl.<TableName>DAO`
- **Không dùng** `Jdbc*` prefix

Ví dụ mapping tối thiểu (ưu tiên module booking):
- `RoomType` → `IRoomTypeDAO` + `RoomTypeDAO`
- `Room` → `IRoomDAO` + `RoomDAO`
- `RoomRate` → `IRoomRateDAO` + `RoomRateDAO`
- `Reservation` → `IReservationDAO` + `ReservationDAO`
- `ReservationDetail` → `IReservationDetailDAO` + `ReservationDetailDAO`
- `DepositReceipt` → `IDepositReceiptDAO` + `DepositReceiptDAO`

---

## 2) Inventory code hiện tại

### 2.1 `main_mau` — Views (FXML)

| File | Màn / chức năng (theo tên file & cấu trúc) |
|------|--------------------------------------------|
| `dang_nhap.fxml` / `dang_nhap_loading.fxml` | Đăng nhập |
| `man_hinh_chinh.fxml` | Shell / điều hướng |
| `phieu_dat_phong.fxml` | Đặt phòng / Gantt-style (controller `PhieuDatPhongController`) |
| `khach_hang.fxml` | Khách hàng |
| `hoa_don.fxml` | Hóa đơn |
| `phieu_thu.fxml`, `phieu_hoan.fxml`, `phieu_chi.fxml` | Phiếu thu / hoàn / chi |
| `chung_tu.fxml`, `chung_tu_dat_phong.fxml`, `chung_tu_doi_phong.fxml` | Chứng từ |
| `quan_ly_phong.fxml`, `tai_khoan.fxml`, `tong_quan.fxml`, `thong_ke.fxml` | Phòng, tài khoản, tổng quan, thống kê |

**Luồng UI:** Desktop JavaFX; điều hướng qua `ManHinhChinhController` / `ViewRoutes` (mẫu). **Không có REST controller**.

### 2.2 `main_mau` — Service / DAO (rút gọn)

- **Services:** `XacThucService`, `CaLamService`, `ChungTuThuChiService`, `DatPhongDichVuService`, `RoomPricingService`, `TinhPhiKhachSanService`, `ThongKeService`, …
- **DAO:** legacy tiếng Việt: `PhieuDatPhongDao`, `ChiTietPhieuDatPhongDao`, `PhieuThuDao`, `PhieuHoanTienDao`, `HoaDonDao`, …
- **`ThongKeDao` / `TongQuanDao`:** truy vấn tổng hợp — **không tạo DAO kiểu này trong `src` mới** nếu DB không có bảng; tổng hợp làm ở Service gọi nhiều DAO hợp lệ.

### 2.3 `src` — hiện trạng (rút gọn)

| Layer | Files / ghi chú |
|-------|------------------|
| **Controllers** | `LoginController`, `ForgotPasswordController`, `LoginLoadingController`, `MainShellController`, `BookingController` |
| **Services** | `AuthService`, `BookingService` (**class cụ thể**, chưa interface) |
| **DAO** | `DepositReceiptDAO`, `RoomDAO`, `RoomRateDAO`, `RoomTypeDAO`, `StaffDAO`, `UserAccountDAO` (**class cụ thể**, không interface) |
| **DTO** | `PendingDepositRowDto`, `RoomTypeSummaryDto` |
| **Entities** | Có đủ entity cho hầu hết bảng `final.sql` (đã generate/copy) — **không đồng nghĩa đã có DAO tương ứng** |
| **Views** | `fxml/auth/*`, `fxml/shell/*`, `fxml/booking/BookingView.fxml`, … |
| **Scheduler/job** | **Chưa có** xử lý no-show tự động trong `src` |

---

## 3) Gap analysis (đối chiếu `main.md` ↔ `final.sql` ↔ code)

| Hạng mục | `main.md` | `final.sql` / code | Ghi chú |
|----------|-----------|-------------------|---------|
| Trạng thái UI vs DB | ChoNhanPhong, DangLuuTru, … | `statusRD`: `Pending`, `CheckedIn`, `InHouse`, … | `BookingController` cần map trạng thái UI → literal DB; DB write dùng đúng enum string trong SQL. |
| No-show header | B2: “Phiếu → Vắng mặt” | `Reservation.statusReservation` **không** có `NoShow` | Mâu thuẫn cần quyết định: chỉ set `ReservationDetail.NoShow` hay thay đổi cách map header. → mục 8. |
| Hủy & % hoàn | B1 “theo pdf” | repo không có pdf | Thiếu rule %/mốc thời gian → mục 8. |
| Thanh toán CK pending | G có pending | schema chưa thấy cột status | Cần xác nhận cách xử lý pending (DB hay ngoài DB) → mục 8. |
| Hóa đơn | G/M | `Invoice` cần `shiftRecordId` | Cần rule lấy ca hiện tại (`ShiftRecord`) → mục 8. |
| Naming DAO/Service | plan cũ có `Jdbc*`, `*Impl` | bạn chốt có thư mục & không dùng `Jdbc/*Impl` | File này đã cập nhật “Quy ước CHỐT” và sẽ sửa toàn bộ phase theo đó. |

---

## 4) Contract-first (UI → DTO → “endpoint” Controller)

**JavaFX:** “endpoint” = handler trong `BookingController` (và controller các màn sau).

| Screen (`src`) | Dữ liệu cần | DTO / kiểu | Entry point (Controller) |
|----------------|-------------|------------|---------------------------|
| `BookingView` — tab đặt trước | Dòng Gantt + cọc | `PendingDepositRowDto` (mở rộng tối thiểu nếu cần) | `initialize`, `handleReload`, `handleCollectDeposit`, handlers nút Gantt |
| Gantt filter `reservationId` | Filter theo mã phiếu | `List<PendingDepositRowDto>` hoặc DTO riêng `GanttRowDto` | TextField filter → `IBookingService.filterPreBookedForGantt(reservationId)` |
| Tab vãng lai | Phòng trống + booking WalkIn | DTO phòng | Click box → action methods |
| Thu cọc | staff, detailId, amount | fields theo form | `handleCollectDeposit` |
| (Tương lai) Hóa đơn | Folio lines | `InvoiceDto`, `InvoiceLineDto` | màn hóa đơn / overlay / popup |

**Migration contract:** Giữ chữ ký method public mà FXML đang gọi; khi refactor, controller gọi qua **IBookingService** để không phá UI.

---

## 5) Phase plan cực nhỏ (vertical slices)

> Nguyên tắc: một phase = một lát dọc chạy được (Controller + View nếu cần + Service + DAO + DTO).  
> Không nhảy phase. Mỗi phase có test tối thiểu.

---

## Phase 1: Chuẩn hóa DAO + Service theo interface (không đổi hành vi)

### Goal
Thiết lập chuẩn **DAO interface + DAO implementation** và **Service interface + Service implementation** theo “Quy ước CHỐT” (có thư mục `interfaces/` và `impl/`), nhưng **không đổi hành vi** để GUI chạy như cũ.

### Related screens (view)
- `fxml/booking/BookingView.fxml` (không bắt buộc đổi ở phase này).

### Endpoints (controller)
- Không đổi FXML handlers.
- Chỉ đổi wiring trong `BookingController`: dùng `IBookingService` thay vì gọi class/DAO trực tiếp.

### Service
- **Interface:** `com.levitim.services.interfaces.IBookingService`
- **Implementation:** `com.levitim.services.impl.BookingService` (move body từ class hiện tại, hoặc tạo mới rồi chuyển dần)
- **Business rules applied:** Không thêm rule mới.

### DAO
- **Interfaces** (folder `com.levitim.dao.interfaces`):
  - `IRoomTypeDAO`, `IRoomDAO`, `IRoomRateDAO`, `IDepositReceiptDAO`
- **Implementations** (folder `com.levitim.dao.impl`):
  - `RoomTypeDAO`, `RoomDAO`, `RoomRateDAO`, `DepositReceiptDAO`
- **Queries:** Giữ nguyên SQL đang dùng trong DAO hiện tại, chỉ “đóng gói” theo interface.

### DTOs
- Không đổi DTO ở phase này.

### DB impact
- **Tables read/write:** Không đổi so với hiện tại.
- **State transitions:** Không.

### Files to change
- `src/main/java/com/levitim/dao/interfaces/*.java` (mới: các interface `I...DAO`)
- `src/main/java/com/levitim/dao/impl/*.java` (di chuyển/cắt từ DAO hiện tại sang đây)
- `src/main/java/com/levitim/services/interfaces/IBookingService.java` (mới)
- `src/main/java/com/levitim/services/impl/BookingService.java` (di chuyển/cắt từ service hiện tại sang đây)
- `src/main/java/com/levitim/controller/booking/BookingController.java` (đổi phụ thuộc sang `IBookingService`)

### Acceptance criteria
- `mvn test` + `mvn compile` chạy OK.
- Mở app, tab booking vẫn:
  - load dữ liệu Gantt như cũ
  - thu cọc như cũ (nếu tính năng hiện có)

### Test cases
- **Happy:** `BookingService.getPendingDepositRows()` trả list hợp lệ.
- **Edge:** DAO ném SQLException → Service bọc thành `ServiceException` (không rơi stacktrace thẳng ra UI).

### Rollback / compatibility
- Không đổi FXML signatures; không đổi hành vi; chỉ đổi cấu trúc thư mục + interface.

---

## Phase 2: Gantt filter theo `reservationId` (`main.md` F)

### Goal
Nối TextField “Mã phiếu…” trên `BookingView` với service; filter **chỉ** các `ReservationDetail` thuộc `reservationId` (PreBooked) trong cửa sổ hiển thị.

### Related screens (view)
- `fxml/booking/BookingView.fxml`: thêm `fx:id` cho TextField filter + nút “Tìm” (nếu chưa có).

### Endpoints (controller)
- `BookingController`: handler `applyGanttReservationFilter` hoặc listener TextField.

### Service
- Interface: `IBookingService`
- Implementation: `BookingService`
- Rule: chuỗi rỗng → hiển thị tất cả; trim; so khớp theo `reservationId` đúng DB (case-sensitive trừ khi bạn yêu cầu khác).

### DAO
- Ưu tiên filter in-memory dựa trên list đã load để giảm query.
- Nếu performance cần tối ưu, thêm method DAO ở phase sau (không bắt buộc ngay).

### DTOs
- Dùng lại `PendingDepositRowDto` (hoặc tạo `GanttRowDto` nếu cần tách bạch).

### DB impact
- Không ghi DB.

### Acceptance criteria
- Nhập `reservationId` hợp lệ → Gantt chỉ còn dòng thuộc phiếu đó.
- Clear filter → hiển thị lại đầy đủ.

### Test cases
- **Happy:** 1 phiếu nhiều phòng.
- **Edge:** không có kết quả; ký tự lạ; nhập ID thuộc WalkIn không làm ảnh hưởng tab đặt trước.

---

## Phase 3: `Reservation` + `ReservationDetail` DAO đọc/ghi tối thiểu (chuẩn bị nghiệp vụ)

### Goal
Tách logic đọc/ghi `Reservation`/`ReservationDetail` khỏi các query tổng hợp; tạo các method nền tảng phục vụ check-in/out, hủy, đổi phòng.

### DAO (dự kiến tối thiểu)
- `IReservationDAO` + `ReservationDAO`:
  - `findById(reservationId)`
  - `updateStatusReservation(reservationId, status)`
- `IReservationDetailDAO` + `ReservationDetailDAO`:
  - `findByReservationId(reservationId)`
  - `updateStatusRD(detailId, statusRD)`
  - `updateCheckIn(detailId, actualCheckInTime, statusRD)`
  - `updateCheckOut(detailId, actualCheckOutTime, statusRD)`
  - `updateRoomAndPrice(detailId, newRoomId, newActualRentalPrice, ...)` (tùy schema snapshot)

### Service
- Có thể giữ trong `IBookingService` nếu chưa tách module; nếu file quá lớn mới tách `IReservationService`.

### Acceptance criteria
- Unit test hoặc integration test: update `statusRD` không vi phạm CHECK constraint.

---

## Phase 4: Check-in đặt trước (`main.md` D)

### Goal
Nút “Nhận phòng” trên Gantt: cập nhật `actualCheckInTime` và `statusRD` theo quy ước map UI→DB.

### Ghi chú bắt buộc
`main.md` dùng nhãn UI “Đang lưu trú” nhưng DB có `CheckedIn` và `InHouse`.  
→ Cần bạn chốt mapping trong mục 8 trước khi implement final.

### DB writes
- `ReservationDetail.actualCheckInTime`
- `ReservationDetail.statusRD`

---

## Phase 5: Phụ thu vào sớm — snapshot (`main.md` H + `SurchargePolicy`)
- Sau check-in, nếu check-in sớm theo quy định: tạo `SurchargeRecord` + `TimeSurchargeDetail` snapshot theo policy hiệu lực.

---

## Phase 6–N (mỗi use case = 1 phase riêng theo template)
- Hủy + hoàn + hóa đơn phần giữ lại (B1): `RefundReceipt`, `Invoice`, `InvoiceDetail`
- No-show tự động (B2): chỉ làm sau khi chốt mục 8 (mâu thuẫn header + mốc giờ)
- Đổi phòng (B3/C/K): `RoomChangeRecord` + update `ReservationDetail` + có/không `DepositReceipt`
- Kiểm tra / Trả / Phụ thu (E/L): `SurchargeRecord` + details + update `statusRD`
- Hóa đơn tổng hợp (G/M): `Invoice` + `InvoiceDetail` + `ShiftRecord`
- Walk-in đặt phòng (J): insert `Reservation` + `ReservationDetail`, không `DepositReceipt`
- Gia hạn (N): `StayExtension`
- Import khách (D): CSV/XLSX → `Guest` (chỉ thêm POI khi phase được duyệt)

---

## 6) Quy ước code bắt buộc (lặp lại ngắn gọn để kiểm tra)

- **DAO**
  - Interface: `com.levitim.dao.interfaces`
  - Implementation: `com.levitim.dao.impl`
  - Tên: `I<TableName>DAO` + `<TableName>DAO`
  - Cấm: `Jdbc*`, cấm DAO không map bảng trong `final.sql`

- **Service**
  - Interface: `com.levitim.services.interfaces`
  - Implementation: `com.levitim.services.impl`
  - Tên: `I<Domain>Service` + `<Domain>Service`
  - Cấm: `*Impl`

- **Controller**
  - Không SQL
  - Không `new DAO`
  - Chỉ gọi Service interface

---

## 7) Hạng mục khó — kế hoạch

| Hạng mục | Hiện trạng `src` | Kế hoạch |
|----------|------------------|----------|
| No-show (B2) | Chưa có scheduler | Sau khi chốt mâu thuẫn header + mốc giờ: thiết kế job định kỳ gọi `ReservationService.processNoShowDue(now)`; ưu tiên time-injection để test. |
| PDF hóa đơn (G) | Chưa có mẫu | Phase riêng: tạo interface `InvoicePdfExporter` + `NoOpInvoicePdfExporter`; implement khi có mẫu PDF. |
| Chuyển khoản pending (G) | Có PayOS dependency | Không nối cho đến khi bạn chốt lưu pending trong DB hay xử lý ngoài DB. |

---

## 8) Câu hỏi bắt buộc (thiếu dữ liệu — KHÔNG đoán)

1. **% hoàn & mốc giờ theo “pdf”**: repo không có PDF. Bạn cung cấp bảng quy định % hoàn theo thời điểm hủy, hay xác nhận 1 mức % cố định và ghi trực tiếp trong `main.md`?
2. **No-show (B2)**: `Reservation.statusReservation` không có `NoShow`. Bạn muốn:
   - chỉ cập nhật tất cả `ReservationDetail.statusRD = NoShow` và header giữ `Pending`?
   - hay map header sang `Cancelled`/`CheckedOut`?
   - hay bạn sẽ cập nhật schema?
3. **Mapping “Đang lưu trú”**: sau check-in dùng `CheckedIn` hay `InHouse` để hiển thị tương ứng UI?
4. **Invoice.shiftRecordId**: quy tắc lấy ca hiện tại của nhân viên đăng nhập là gì? (từ `ShiftRecord` nào nếu có nhiều bản ghi?)
5. **Chuyển khoản pending**: có thêm cột trạng thái trong `Invoice`/`DepositReceipt` không, hay xử lý pending ngoài DB?
6. **UserAccount PK**: `final.sql` có chỗ ghi PK là `accountId` thay vì `username` (hoặc ngược lại). Bạn xác nhận PK thật để implement DAO/auth đúng.

---

# Change log (bản cập nhật kế hoạch)

| Nhóm | Nội dung |
|------|----------|
| **Documentation** | Đồng bộ lại toàn bộ kế hoạch sang quy ước CHỐT: có thư mục `interfaces/` & `impl/`, bỏ hoàn toàn `Jdbc*` và `*Impl`. |
| **Architecture** | Chốt pattern “TS-like structure” cho Java: `I...` interface + implementation cùng tên không `Impl`. |
| **Business** | Chưa implement code; chỉ mô tả align theo `main.md` + `final.sql`. |
| **DTO security** | DTO tối thiểu; không lộ field nhạy cảm (password/hash). |

# Mapping rename (main_mau → `final.sql` / `src` đề xuất)

| main_mau (tượng trưng) | `final.sql` |
|------------------------|-------------|
| `PhieuDatPhong` | `Reservation` |
| `ChiTietPhieuDatPhong` | `ReservationDetail` |
| `PhieuThu` (cọc) | `DepositReceipt` |
| `PhieuHoanTien` | `RefundReceipt` |
| `PhieuDoiPhong` | `RoomChangeRecord` |
| `PhieuPhuThu` (tổng) | `SurchargeRecord` + chi tiết |
| `KhachHang` | `Guest` |

---

**Trạng thái:** Kế hoạch đã đủ để bắt đầu **Phase 1** trong `src`.  
**Chưa** kết luận “đã hoàn thành nghiệp vụ” cho đến khi các phase 4+ được implement và các câu hỏi mục 8 được chốt.
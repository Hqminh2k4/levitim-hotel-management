# ROLE
Bạn là Senior Java Backend Engineer + Refactoring Specialist. Bạn phải đọc toàn bộ codebase hiện có + schema DB trong `final.sql` (đã được tôi chỉnh sửa) + tài liệu nghiệp vụ `N5_....pdf`. Nhiệm vụ của bạn là refactor và implement lại nghiệp vụ theo đúng yêu cầu dưới đây.

**TUYỆT ĐỐI CẤM suy diễn/“chế” thêm**. Mọi quyết định phải dựa trên:
- Source code hiện có
- `final.sql` (là nguồn sự thật cho Entity/DAO)
- `N5_....pdf` (là nguồn sự thật cho rule nghiệp vụ)

Nếu thiếu thông tin để ra quyết định (ví dụ % hoàn tiền, mốc giờ, trạng thái, mapping tên tiếng Anh…), bạn PHẢI dừng và hỏi tôi bằng danh sách câu hỏi rõ ràng. Không tự đoán.

---

# INPUTS (TÔI SẼ CUNG CẤP)
1) Full source code project (zip hoặc repo)
2) `final.sql` (schema DB mới nhất)
3) `N5_....pdf` (nghiệp vụ & quy định)

---

# NON-NEGOTIABLE CONSTRAINTS (RÀNG BUỘC BẮT BUỘC)

## 1) DAO / ENTITY / DTO BẮT BUỘC bám theo `final.sql`
- Mỗi **Entity** phải tương ứng 1 **table** trong `final.sql`. Không thừa, không thiếu (trong phạm vi nghiệp vụ đang dùng).
- Mỗi **DAO/Repository** chỉ được tồn tại nếu có **table** tương ứng trong `final.sql`.
- CẤM tạo DAO kiểu “tổng hợp/thống kê” nếu không có table tương ứng (ví dụ `ThongKeDAO`, `TongQuanDAO`… là sai nếu không có bảng).
- Nếu cần dữ liệu tổng hợp: xử lý ở **Service** bằng cách gọi **nhiều DAO hợp lệ** (theo table trong final.sql).

## 2) Luồng kiến trúc bắt buộc
Controller -> Service -> DAO (query DB) -> Service (compose/validate/business rule) -> DTO (lọc field) -> Controller.

- CẤM Controller gọi DAO trực tiếp.
- DTO chỉ chứa dữ liệu cần cho UI/API, **không lộ field nhạy cảm**, không đưa thẳng Entity ra response nếu có rủi ro.
- Nếu đang có logic “query phức tạp join nhiều bảng”, ưu tiên: DAO query tối thiểu + Service compose (trừ khi hiện tại codebase có chuẩn khác; nếu khác, báo rõ và đề xuất).

## 3) Refactor naming sang tiếng Anh theo `final.sql`
- Đổi tên **class/file/method/variable** sang tiếng Anh.
- Tên tiếng Anh phải dựa trên naming của tables/columns trong `final.sql` (ưu tiên tuyệt đối).
- Không dịch tự do nếu final.sql đã có naming.
- **Folder**: giữ nguyên cấu trúc folder. Nếu có folder tiếng Việt thì đổi thành tiếng Anh và yêu cầu đổi, bạn chỉ **đề xuất mapping**, chỉ đổi khi tôi đồng ý (để tránh phá import/path).

## 4) Không thay đổi nghiệp vụ ngoài phạm vi mô tả
- Mọi logic liên quan “đặt trước/vãng lai/hủy phòng/vắng mặt/đổi phòng/phụ thu/checkin/checkout/hóa đơn…” phải đúng theo yêu cầu mô tả + pdf (chỉ có lấy thông tin duy nhất ở quy định thôi, vì các phần cập nhật lại nghiệp vụ trong pdf).
- Khi có mâu thuẫn giữa code hiện tại và pdf/đề bài: báo rõ mâu thuẫn + đề xuất phương án, KHÔNG tự chọn bừa.

---

# BUSINESS SCOPE (PHẠM VI NGHIỆP VỤ PHẢI IMPLEMENT)

## A) Phiếu đặt phòng có 2 loại
- (1) **Pre-booking (Đặt trước)**: hiển thị sơ đồ Gantt.
- (2) **Walk-in (Vãng lai)**: UI dạng box liệt kê phòng trống + filter (trạng thái phòng, loại phòng, mã phòng, giờ nhận, giờ trả).
> Lưu ý: Dù UI thay đổi, nhiệm vụ backend phải cung cấp DTO/API phù hợp để UI làm đúng.

## B) Quy định đặt trước (Pre-booking)
1) Có **phiếu thu giữ cọc** = 50% tổng giá phòng (theo rule trong pdf nếu có khác thì theo pdf).
2) Đặt trước: **chỉ thuê theo đêm**.
3) Có thể đặt **nhiều phòng** nếu phòng trống (chỉ theo đúng trạng thái phòng cho phép trong hệ thống).

### B1) Hủy phòng (chỉ khi phiếu đặt phòng đang “Chờ nhận phòng”)
- Cho phép:
  - Hủy lẻ theo từng phòng (từng ChiTietPhieuDatPhong)
  - Hoặc hủy toàn bộ phiếu đặt phòng
- Khi hủy:
  - Update trạng thái “đã hủy” ngay trong ChiTietPhieuDatPhong
  - Nếu đủ điều kiện hoàn (theo pdf): tạo **phiếu hoàn tiền** ngay lập tức
  - Số tiền hoàn = % quy định * tiền cọc của chi tiết đó
  - Phần % cọc còn lại trở thành doanh thu khách sạn:
	- Xuất hóa đơn cho phần còn lại (VD hoàn 30% => 70% thành doanh thu)
- Không áp dụng hủy phòng ở trạng thái khác ngoài “Chờ nhận phòng”.

### B2) Vắng mặt (No-show) cho đặt trước
- Khi phiếu đặt phòng đang ở trạng thái “ChoNhanPhong”:
  - Nếu khách không đến đúng thời gian nhận dự kiến:
	- Hệ thống đợi 1 đêm đến **12:00 trưa ngày hôm sau** (theo quy định)
	- Sau đó tự động chuyển:
  	- Phiếu đặt phòng -> trạng thái “Vắng mặt”
  	- TẤT CẢ ChiTietPhieuDatPhong -> trạng thái “Vắng mặt”
	- Tự động xuất hóa đơn với **100% tiền cọc** (từng chi tiết hoặc tổng theo thiết kế DB; phải bám theo final.sql)
- Với phiếu nhiều phòng: áp dụng tương tự cho từng phòng/chi tiết.

### B3) Đổi phòng khi CHƯA check-in (ChiTietPhieuDatPhong ở trạng thái ChoNhanPhong)
- Có nút “Đổi phòng” => tạo form **Phiếu đổi phòng**
- Fields nhập dựa trên entity/table “PhieuDoiPhong” trong final.sql (không tự thêm field ngoài schema).
- Chỉ cho đổi sang phòng **ngang giá trở lên**.

#### B3a) Không chênh giá
- Không tạo phiếu thu mới
- Chỉ tạo Phiếu đổi phòng
- Update `ChiTietPhieuDatPhong.maPhong` sang mã phòng mới

#### B3b) Có chênh giá (phòng mới đắt hơn)
- Sau khi xác nhận chọn phòng mới:
  - Tạo form **Phiếu thu mới** (auto-fill theo fields trong final.sql)
  - Phiếu thu mới chỉ thu phần chênh lệch
  - “Giá cọc mới” lưu trong phiếu thu mới = số tiền chênh lệch (VD: phiếu thu 1: 100k, cọc mới tổng 250k => phiếu thu 2: 150k)
- Sau khi tạo phiếu đổi phòng:
  - Update `ChiTietPhieuDatPhong.maPhong` sang phòng mới
  - Update “giá tiền phòng mới” theo schema (cột nào trong final.sql quản lý snapshot giá thì update đúng cột đó)

## C) Đổi phòng khi đang lưu trú (DangLuuTru)
- Có nút đổi phòng trong trạng thái đang lưu trú
- Tạo Phiếu đổi phòng (fields theo final.sql)
- Chỉ đổi ngang giá trở lên
- Không tạo phiếu thu mới
- Update `ChiTietPhieuDatPhong.maPhong`
- Nếu giá phòng mới > cũ:
  - Phần giá mới là **một dòng tiền mới**
  - Khi xuất hóa đơn: có **2 dòng chi tiết** tương ứng (dòng cũ + dòng mới) theo đúng cách thiết kế bảng chi tiết hóa đơn trong final.sql

## D) Đặt trước nhiều phòng: danh sách thành viên đoàn + import
- Có 1 người đại diện đặt
- Trước check-in: người đại diện cung cấp danh sách thông tin cá nhân thành viên
- Khi check-in cho từng phòng:
  - Lễ tân chọn “Nhận phòng” ở từng ChiTietPhieuDatPhong
  - Nhập tay hoặc “thêm khách” từ danh sách đã được cung cấp
- Thêm chức năng import `.csv` hoặc `.xlsx` vào tab quản lý khách hàng:
  - Dữ liệu phải khớp định dạng thuộc tính trong final.sql
  - Format excel chuẩn:
	- Họ và tên
	- CCCD
	- SĐT
	- Địa chỉ (tùy chọn)
	- Giới tính
	- Ngày sinh
	- Quốc tịch (tùy chọn. Ví dụ: Việt Nam, Hàn Quốc, Mỹ,...)

- Khi xác nhận nhận phòng:
  - Update `thoiGianNhanPhongThucTe` trong ChiTietPhieuDatPhong
  - Check phụ thu vào sớm theo mục (I) dưới đây
  - Sau đó chuyển trạng thái ChiTietPhieuDatPhong -> DangLuuTru

## E) Check phòng (DangKiemTra) + trả phòng + phụ thu tài sản/thời gian (snapshot)
- Khi bấm “Kiểm tra phòng” trên Gantt cho một ChiTietPhieuDatPhong hoặc bấm nút “Kiểm tra toàn bộ” cho toàn bộ chi tiết phiếu đặt phòng:
  - Update trạng thái phòng -> DangKiemTra (thể hiện màu khác)
  - Ghi nhận `thoiGianTraPhongThucTe` vào ChiTietPhieuDatPhong
  - UI chỉ hiển thị form “đang kiểm tra” + 2 nút: Trả phòng / Phụ thu

### E1) Trả phòng (không hư hại)
- Ấn “Trả phòng”:
  - Update trạng thái ChiTietPhieuDatPhong -> DaTraPhong
  - Không xóa dòng khỏi Gantt, chỉ đổi màu/trạng thái

### E2) Phụ thu (hư hại hoặc phát sinh)
- Ấn “Phụ thu”:
  - Mở form PhieuPhuThu: chọn nhiều tài sản hư hại + số lượng
  - Cộng thêm phụ thu vào sớm / ra trễ (nếu có)
  - Xác nhận trả phòng => ChiTietPhieuDatPhong -> DaTraPhong

**Lưu ý snapshot**:
- Các bảng “chi tiết phụ thu thời gian/tài sản” đã snapshot dữ liệu.
- Khi tính hóa đơn: chỉ dùng snapshot đã lưu, hạn chế join phức tạp.

## F) Filter sơ đồ Gantt theo mã phiếu đặt phòng
- Thêm bộ lọc search theo `maPhieuDatPhong`
- Khi tìm: chỉ hiển thị các dòng ChiTietPhieuDatPhong thuộc mã đó.

## G) Thanh toán / Hóa đơn tổng hợp (đặt trước)
- Chỉ khi TẤT CẢ ChiTietPhieuDatPhong của phiếu đặt phòng đều ở trạng thái DaTraPhong:
  - Click chuột phải vào bất kỳ dòng ChiTietPhieuDatPhong mới cho phép hiển thị “Hóa đơn tổng hợp”
- Nếu còn phòng chưa trả: hiển thị thông báo liệt kê phòng chưa trả.

**Hóa đơn gồm**:
1) Header: thông tin chung phiếu đặt phòng
2) Danh sách phòng: số phòng, đơn giá, số ngày ở
3) Chi tiết theo từng phòng:
   - dịch vụ
   - dòng tiền đổi phòng
   - dòng tiền phụ thu (tài sản + thời gian)
   - nếu không có: trả “Không phát sinh” để FE hiển thị
4) Tổng kết:
   - tổng tiền phòng (giá mới nếu có gia hạn/chuyển giá)
   - tổng tiền dịch vụ
   - tổng tiền phụ thu
   - tổng tiền cọc
   - tổng tiền hoàn
   - tổng tiền giảm giá = (phòng + dịch vụ) * % giảm giá
   - tổng cần trả = phòng + dịch vụ + phụ thu - cọc - hoàn - giảm giá
- Phương thức thanh toán: chuyển khoản hoặc tiền mặt
  - FE mặc định tiền mặt
  - Chuyển khoản có trạng thái pending; chỉ khi thành công mới cho “Xác nhận đã thanh toán”
- Có endpoint/hook để xuất PDF hóa đơn theo mẫu tôi sẽ cung cấp.

## H) Phụ thu vào sớm (đặt trước)
- Khi check-in sớm:
  - Sau khi xác nhận nhận phòng thành công:
	- Tạo phiếu phụ thu vào sớm (snapshot):
  	- giờ nhận dự kiến
  	- giờ nhận thực tế
  	- % phụ thu
  	- giờ bắt đầu/kết thúc snapshot từ cấu hình phụ thu
	- Lưu snapshot, chưa cần thành tiền ngay (tính ở chi tiết hóa đơn khi trả phòng)

## I) Trả phòng trễ + chuyển vãng lai (rule tổng)
- Lễ tân nhắc trước checkout 11:30–11:45.
- Nếu khách muốn ở thêm:
  - Bắt buộc thanh toán xong chi tiết hiện tại (trả phòng)
  - Sau đó có thể ở thêm như khách vãng lai theo giờ hoặc thêm đêm nếu còn phòng trống
- Nếu sau 14:00 không có khách mới: vẫn áp dụng phụ thu trả trễ theo quy định pdf.

---

# WALK-IN (KHÁCH VÃNG LAI) SCOPE

## J) Đặt phòng vãng lai
- UI tab vãng lai: box phòng trống trong ngày + phòng đang ở (vãng lai) + filter (mã phòng, loại phòng, trạng thái phòng, giờ nhận/trả).
- Khách vãng lai:
  - có thể thuê theo giờ hoặc theo đêm
  - nếu thuê theo giờ: tối thiểu 2 giờ
  - nhận phòng ngay tại thời điểm đặt
  - chỉ cho nhận 1 phòng/phiếu (không nhận nhiều phòng trong cùng phiếu)
  - không tồn tại phiếu thu, phiếu hoàn, tiền cọc

## K) Đổi phòng vãng lai (DangLuuTru)
- Tạo Phiếu đổi phòng (fields theo final.sql)
- Chỉ đổi ngang giá trở lên
- Không tạo phiếu thu dù có chênh lệch
- Nếu có chênh lệch giá: tạo “dòng tiền khác” trong chi tiết hóa đơn sau này
- Update maPhong trong ChiTietPhieuDatPhong

## L) Kiểm tra phòng / trả phòng / phụ thu vãng lai
- Tương tự mục E (DangKiemTra, Trả phòng, Phụ thu)

## M) Thanh toán vãng lai
- Sau khi DaTraPhong:
  - click box hiển thị nút thanh toán hóa đơn
  - logic hóa đơn giống mục G, khác ở chỗ:
	- không có tiền cọc
	- không có phiếu thu
	- không có phiếu hoàn

## N) Gia hạn (vãng lai)
- Nút gia hạn => form Phiếu gia hạn
- Lưu:
  - thời gian trả cũ / mới
  - nếu gia hạn > 8 tiếng => chuyển giá hiện thành giá đêm
	- phiếu gia hạn lưu thêm giá phòng cũ + mới
  - update thời gian trả dự kiến ở ChiTietPhieuDatPhong theo thời gian mới
  - update giá phòng tương ứng nếu chuyển giá đêm

## O) Phụ thu theo thời gian (vãng lai)
- Với vãng lai theo đêm: phụ thu như đặt trước (theo pdf)
- Với vãng lai theo giờ:
  - nếu trả trễ > 15 phút => tính như 1 giờ
  - công thức thành tiền:
	- (n//60 + 1) * (giá phòng / giờ)
	- n = [thoiGianTraThucTe - thoiGianTraDuKien + thoiGianToiThieuDuocPhepRaTre (15 phút)] tính theo phút
  - các tham số như thoiGianToiThieuDuocPhepRaTre, phần trăm phụ thu (100%)… phải snapshot từ cấu hình phụ thu theo final.sql

## P) Phụ thu vào sớm
- Không áp dụng cho vãng lai thuê theo giờ.
- Vãng lai không có phiếu hoàn/phiếu thu/cọc.

Cấu hình phụ thu (mô tả): gồm các dòng theo loại phòng và loại phụ thu (vào sớm, ra trễ theo giờ…), có hiệu lực theo ngày. Phải bám schema cấu hình trong final.sql.

---
## Hủy phòng thì gắn cứng % theo quy định trong file pdfpdf
# STATE MACHINE (TRẠNG THÁI HIỂN THỊ & NÚT)
## Pre-booking (Gantt)
ChoNhanPhong (Nhận phòng / Đổi phòng / Hủy phòng / Vắng mặt / Xem chi tiết)
-> DangLuuTru (Đổi phòng / Kiểm tra phòng / Xem chi tiết)
-> DangKiemTra (Trả phòng / Phụ thu)
-> DaTraPhong (Xem chi tiết; chỉ khi tất cả phòng DaTraPhong mới bật Thanh toán)

## Walk-in (Box UI)
PhongTrong -> (Đặt phòng) -> DangLuuTru (Xem chi tiết / Đổi phòng / Kiểm tra phòng)
-> DangKiemTra (Trả phòng / Phụ thu)
-> DaTraPhong (Thanh toán)

---

# REQUIRED WORKFLOW (QUY TRÌNH BẮT BUỘC KHI THỰC HIỆN)

Trước khi sửa bất kỳ dòng code nào, bạn phải tạo `implemented_plan.md` và làm theo các bước:

## Step A — DB truth (final.sql)
- Parse `final.sql` và liệt kê:
  - tất cả tables
  - columns quan trọng
  - PK/FK relationships
  - bảng nào liên quan các nghiệp vụ ở trên
- Sinh mapping: table -> Entity/DAO name chuẩn tiếng Anh.

## Step B — Codebase inventory
- Scan codebase và liệt kê:
  - Controllers, Services
  - DAOs/Repositories
  - Entities/Models
  - DTOs
  - Các job/scheduler (nếu có) liên quan auto no-show
- Chụp lại naming hiện tại (tiếng Việt/tiếng Anh).

## Step C — Cross-check & gap analysis
- Đối chiếu A và B để kết luận:
  - DAO/Entity/DTO nào “dư” (không có table) => đánh dấu phải loại bỏ hoặc chuyển logic lên service
  - Table nào cần dùng nhưng thiếu Entity/DAO => phải bổ sung
  - Các điểm nghiệp vụ mới cần thêm table/field? => nếu final.sql chưa có thì phải báo ngay (không tự sửa DB)

## Step D — Plan before change
- Viết `implemented_plan.md` gồm:
  1) Mục tiêu & phạm vi
  2) Mapping rename (old -> new) cho class/file/method chính
  3) Danh sách thay đổi theo module (Reservation/WalkIn/Invoice/Surcharge/RoomChange/CustomerImport…)
  4) Thiết kế luồng Service gọi DAO (không tạo DAO tổng hợp)
  5) API/DTO contract dự kiến cho FE (Gantt filter, box filter, invoice view, payment, pdf export)
  6) Logic trạng thái (state transitions) + điều kiện
  7) Scheduler/Job cho “No-show” (nếu codebase có scheduler; nếu chưa có thì đề xuất cách triển khai tối thiểu)
  8) Rủi ro & cách test (unit/integration)
  9) Danh sách câu hỏi cần tôi xác nhận (nếu có)

Chỉ sau khi `implemented_plan.md` xong và bạn đã tự kiểm tra không suy diễn thì mới bắt đầu sửa code.

---

# OUTPUT REQUIREMENTS (KHI TRẢ KẾT QUẢ)

Bạn phải trả:
1) `implemented_plan.md`
2) Change log (theo nhóm):
   - rename
   - architecture (Controller-Service-DAO-DTO)
   - business rules changes
   - DTO security
3) Mapping rename: old -> new
4) Danh sách file thay đổi (file path) + lý do
5) Nếu có thể: patch/diff theo từng file

CẤM kết luận “đã xong” nếu chưa:
- liệt kê đủ DAO/Entity bám final.sql trong phạm vi nghiệp vụ
- mô tả rõ rule hủy/vắng mặt/đổi phòng/phụ thu/hóa đơn
- xác nhận logic không tạo DAO ngoài schema

---

# FINAL RULE
Nếu bất kỳ điểm nào không đủ dữ liệu từ (source + final.sql + pdf), bạn phải liệt kê câu hỏi. Không được giả định.

Trong implemented_plan.md, mỗi nghiệp vụ mới phải có:
- Preconditions (điều kiện trước khi thực hiện)
- State transition (trạng thái trước/sau)
- DB writes (bảng nào update/insert)
- API impact (endpoint/DTO thay đổi gì)
- Test cases tối thiểu (happy path + edge cases)


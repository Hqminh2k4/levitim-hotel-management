# PHẠM VI NGHIỆP VỤ (CHỈ BACKEND - KHÔNG BAO GỒM UI)

## A) Loại đặt phòng

Hệ thống hỗ trợ 2 loại:

1. Đặt trước (Pre-booking)
2. Khách vãng lai (Walk-in)

Backend phải cung cấp DTO/API đầy đủ để client xử lý.

---

## B) Quy định Đặt trước (Pre-booking)

1) Yêu cầu đặt cọc = 50% tổng tiền phòng (hoặc theo cấu hình nếu có).
2) Chỉ cho thuê theo đêm.
3) Cho phép đặt nhiều phòng nếu còn trống.

---

## B1) Hủy phòng (chỉ khi trạng thái: ChoNhanPhong)

- Hỗ trợ:

  - Hủy từng phòng (ChiTietPhieuDatPhong)
  - Hủy toàn bộ phiếu
- Khi hủy:

  - Cập nhật trạng thái ChiTietPhieuDatPhong = "DaHuy"
  - Nếu đủ điều kiện hoàn tiền:

    - Tạo phiếu hoàn tiền ngay
    - Số tiền hoàn = % quy định * tiền cọc của phòng đó
  - Phần cọc còn lại:

    - Tính là doanh thu và xuất hóa đơn

---

## B2) Xử lý vắng mặt (No-show)

Điều kiện:

- Phiếu ở trạng thái "ChoNhanPhong"
- Khách không đến

Xử lý:

- Đợi đến 12:00 trưa ngày hôm sau
- Sau đó:

  - Phiếu đặt phòng → "VangMat"
  - Tất cả ChiTietPhieuDatPhong → "VangMat"
  - Xuất hóa đơn với 100% tiền cọc (không hoàn)

---

## B3) Đổi phòng TRƯỚC khi nhận phòng (ChoNhanPhong)

- Chỉ cho đổi sang phòng ngang giá hoặc cao hơn

### Trường hợp 1: Không chênh lệch giá

- Tạo Phiếu đổi phòng
- Cập nhật maPhong
- Không tạo phiếu thu

### Trường hợp 2: Có chênh lệch giá

- Tạo phiếu thu mới:

  - Thu phần chênh lệch (giá cọc mới - cọc cũ)
- Tạo Phiếu đổi phòng
- Cập nhật:

  - maPhong
  - giá phòng snapshot

---

## C) Đổi phòng TRONG khi lưu trú (DangLuuTru)

- Chỉ đổi ngang giá hoặc cao hơn
- Không tạo phiếu thu

Nếu giá mới cao hơn:

- Tạo thêm dòng giá mới (snapshot)
- Khi xuất hóa đơn:

  - Có 2 dòng: giá cũ + giá mới

---

## D) Đặt trước nhiều phòng (đoàn)

- Có 1 người đại diện
- Khi check-in từng phòng:

  - Gán khách vào phòng
- Hỗ trợ import CSV/XLSX với các field:

  - Họ và tên
  - CCCD
  - SĐT
  - Địa chỉ (tuỳ chọn)
  - Giới tính
  - Ngày sinh
  - Quốc tịch (tuỳ chọn)

---

## E) Kiểm tra phòng / Trả phòng / Phụ thu

Khi kiểm tra phòng:

- Trạng thái → DangKiemTra
- Ghi nhận thoiGianTraPhongThucTe

### E1) Trả phòng

- Cập nhật trạng thái → DaTraPhong

### E2) Phụ thu

- Tạo phiếu phụ thu:

  - tài sản hư hại
  - phụ thu thời gian (vào sớm / ra trễ)
- Sau khi xác nhận:

  - trạng thái → DaTraPhong

Lưu ý:

- Tất cả dữ liệu phụ thu phải là SNAPSHOT
- Khi tính hóa đơn chỉ sử dụng dữ liệu snapshot

---

## F) Hóa đơn (Pre-booking)

Điều kiện:

- Tất cả ChiTietPhieuDatPhong đều ở trạng thái DaTraPhong

Hóa đơn gồm:

1) Thông tin chung
2) Danh sách phòng:

   - số phòng
   - giá
   - số ngày
3) Chi tiết từng phòng:

   - dịch vụ
   - dòng tiền đổi phòng
   - phụ thu
4) Tổng kết:

   - tổng tiền phòng
   - tổng dịch vụ
   - tổng phụ thu
   - tổng tiền cọc
   - tổng tiền hoàn
   - giảm giá = (phòng + dịch vụ) * %
   - tổng thanh toán =

     phòng + dịch vụ + phụ thu - cọc - hoàn - giảm giá

Thanh toán:

- tiền mặt hoặc chuyển khoản

---

## G) Phụ thu vào sớm (Pre-booking)

Khi check-in sớm:

- Tạo snapshot:

  - giờ nhận dự kiến
  - giờ nhận thực tế
  - % phụ thu
  - cấu hình áp dụng
- Chưa cần tính tiền ngay

---

## H) Trả phòng trễ + chuyển vãng lai

Nếu khách muốn ở thêm:

- Bắt buộc trả phòng hiện tại trước
- Sau đó tạo booking mới dạng vãng lai

---

# KHÁCH VÃNG LAI (WALK-IN)

## J) Đặt phòng vãng lai

Quy định:

- Mỗi phiếu chỉ 1 phòng
- Có thể thuê theo giờ hoặc theo đêm
- Thuê giờ tối thiểu 2 giờ
- Nhận phòng ngay
- Không có cọc / hoàn tiền

---

## K) Đổi phòng (Vãng lai)

- Chỉ đổi ngang giá hoặc cao hơn
- Không tạo phiếu thu

Nếu giá cao hơn:

- Thêm dòng tiền vào hóa đơn

---

## L) Trả phòng / Phụ thu

Áp dụng giống mục E

---

## M) Hóa đơn (Vãng lai)

- Sau khi DaTraPhong:

  - Tạo hóa đơn

Khác với đặt trước:

- Không có cọc
- Không có hoàn tiền
- Không có phiếu thu

---

## N) Gia hạn (Vãng lai)

Lưu:

- thời gian trả cũ
- thời gian trả mới

Nếu gia hạn > 8 giờ:

- chuyển sang giá theo đêm
- lưu giá cũ và mới

Cập nhật:

- thoiGianTraDuKien
- giá phòng

---

## O) Phụ thu theo thời gian (Vãng lai)

### Thuê theo đêm:

- Giống đặt trước

### Thuê theo giờ:

Nếu trễ > 15 phút:

- tính thành 1 giờ

Công thức:

- tiền = (n // 60 + 1) * giá giờ
- n = (giờ trả thực tế - giờ dự kiến + 15 phút)

Toàn bộ dữ liệu phải snapshot

---

## P) Phụ thu vào sớm (Vãng lai)

- Không áp dụng cho thuê theo giờ

---

# STATE MACHINE

## Đặt trước

ChoNhanPhong

→ DangLuuTru

→ DangKiemTra

→ DaTraPhong

## Vãng lai

PhongTrong

→ DangLuuTru

→ DangKiemTra

→ DaTraPhong

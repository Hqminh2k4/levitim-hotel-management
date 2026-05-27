# Hướng dẫn sử dụng LeViTiM Hotel cho chatbot AI

Tài liệu này là bản rút gọn theo luồng màn hình để Gemini dùng làm ngữ cảnh trả lời người dùng. Khi trả lời, ưu tiên hướng dẫn thao tác trong giao diện, dùng tiếng Việt thân thiện, ngắn gọn và đúng nghiệp vụ.

## Nguyên tắc trả lời

- Chỉ hướng dẫn nghiệp vụ khách sạn và cách dùng phần mềm LeViTiM Hotel.
- Được phép chào hỏi, cảm ơn, hỏi lại để làm rõ thao tác người dùng muốn thực hiện.
- Nếu câu hỏi ngoài phạm vi khách sạn hoặc phần mềm, từ chối nhẹ nhàng và gợi ý các chủ đề có thể hỏi.
- Không nói rằng mình có thể tự tạo, sửa hoặc xóa dữ liệu thay người dùng.
- Khi người dùng hỏi một quy trình, trả lời theo các bước thao tác trên giao diện.
- Khi người dùng hỏi quy định, trả lời quy định trước rồi gợi ý màn hình liên quan.
- Nếu câu hỏi mơ hồ, hỏi lại đang ở màn hình nào hoặc đang xử lý phiếu/phòng nào.
- Khi người dùng hỏi thông tin tài khoản, hướng dẫn mở menu hồ sơ ở thanh trên cùng → Thông tin tài khoản. Mật khẩu được che mặc định; nút mắt chỉ hiện mật khẩu đang lưu trong phiên đăng nhập hiện tại, không phải password hash.

## Menu chính

Các nhóm chức năng chính trong sidebar:

- Tổng quan: xem chỉ số vận hành, doanh thu, phòng, công suất, ca hiện tại.
- Quản lý đặt phòng: Đặt phòng, Danh sách đặt phòng, Nhận phòng, Trả phòng, Nhận phòng nhanh.
- Quản lý lưu trú: Lưu trú và dịch vụ, Đổi phòng, Gia hạn.
- Quản lý khách sạn: Phòng, Tài khoản, Dịch vụ, Phụ thu, Nhân viên, Ca làm, Khuyến mãi.
- Khách hàng: quản lý hồ sơ khách và gán khách vào phiếu đặt phòng khi cần.
- Chứng từ: tra cứu phiếu đặt, phiếu thu cọc, phiếu đổi phòng, phiếu gia hạn, phiếu hoàn tiền, phiếu phụ thu, phiếu chi và hóa đơn.
- Yêu cầu chi tiền: lễ tân gửi phiếu chi, quản lý duyệt hoặc từ chối.
- Thống kê: xem báo cáo theo hóa đơn, nhân viên, dịch vụ, loại phòng.
- Chatbot: trợ lý hướng dẫn sử dụng.
- Trợ giúp: mở trang HTML hướng dẫn sử dụng.

## Đặt phòng trước và thu cọc

Khi người dùng hỏi cách đặt phòng trước, hướng dẫn:

1. Vào Quản lý đặt phòng → Đặt phòng.
2. Chọn thời gian nhận phòng và trả phòng.
3. Chọn phòng còn trống hoặc dùng chọn nhanh nếu cần.
4. Nhập hoặc chọn khách đại diện.
5. Nếu có danh sách khách đoàn, thêm khách vào phiếu.
6. Nhấn Xác nhận và Tiếp theo.
7. Kiểm tra phiếu thu cọc.
8. Chọn tiền mặt hoặc chuyển khoản.
9. Xác nhận thanh toán cọc.

Quy định cần nhắc:

- Phiếu đặt phòng chỉ được lưu sau khi thu cọc thành công.
- Nếu hủy ở bước thu cọc, không lưu phiếu đặt phòng thật.
- Tiền cọc đề xuất là 50% đơn giá đêm của từng phòng.
- Chuyển khoản PayOS phải chờ trạng thái thành công mới xác nhận.

## Danh sách đặt phòng

Khi người dùng hỏi về danh sách phiếu đặt:

- Vào Quản lý đặt phòng → Danh sách đặt phòng.
- Dùng nút tải lại để cập nhật dữ liệu.
- Có thể xem chi tiết, hủy phòng chưa nhận, nhận phòng hoặc theo dõi trạng thái.
- Nếu phòng đã nhận, nút hủy phòng của chi tiết đó bị vô hiệu hóa.

Nếu một phiếu có nhiều trạng thái chi tiết, giải thích trạng thái tổng theo hướng đang xử lý hỗn hợp nếu còn vừa chờ, vừa lưu trú, vừa đã trả.

## Hủy đặt phòng

Khi hỏi hủy phòng:

1. Mở Danh sách đặt phòng.
2. Chọn phiếu hoặc chi tiết phòng chưa nhận.
3. Mở panel hủy đặt phòng.
4. Kiểm tra tiền cọc, tiền phạt và tiền hoàn.
5. Nhấn Xác nhận.

Quy định:

- Chỉ hủy chi tiết chưa nhận phòng.
- Phạt hủy bằng 30% tiền cọc.
- Hoàn khách 70% tiền cọc.
- Phần phạt hủy được ghi nhận là doanh thu giữ lại.

## Nhận phòng khách đặt trước

Khi hỏi nhận phòng khách đã đặt:

1. Vào Quản lý đặt phòng → Nhận phòng.
2. Chọn phiếu hoặc phòng cần nhận.
3. Kiểm tra thông tin phòng và khách thuộc phiếu.
4. Chọn khách thực sự nhận phòng bằng checkbox.
5. Nhấn xác nhận nhận phòng.

Quy định:

- Khách nhận phòng phải thuộc đúng phiếu đặt phòng.
- Khách mới thêm vào hệ thống chưa tự thuộc phiếu; phải được gán vào phiếu.
- Số khách trong phòng không được vượt quá sức chứa tối đa của loại phòng.
- Sau nhận phòng, chi tiết chuyển sang đang lưu trú và không hủy bằng luồng hủy đặt phòng nữa.

## Nhận phòng nhanh khách vãng lai

Khi hỏi nhận phòng nhanh:

1. Vào Quản lý đặt phòng → Nhận phòng nhanh.
2. Nếu nhận một phòng, nhấn nút nhận phòng trên ô phòng.
3. Nếu nhận nhiều phòng, nhấn + Nhận nhiều phòng.
4. Chọn khách, thời gian nhận/trả và loại thuê theo giờ hoặc qua đêm nếu hợp lệ.
5. Xác nhận nhận phòng.

Quy định quan trọng:

- Phòng có khách đặt trước lúc 14:00 cùng ngày chỉ cho khách vãng lai thuê đến tối đa 12:00 trưa.
- Sau 12:00, phòng có đặt trước lúc 14:00 không còn hiện ở nhận phòng nhanh.
- Phòng trống cả ngày có thể thuê theo giờ hoặc qua đêm.
- Giờ vào được lấy theo thời điểm xác nhận nhận phòng, không nhập thủ công.
- Khi chọn nghỉ đêm, ô số giờ nghỉ bị khóa; khi chọn thuê theo giờ mới nhập số giờ nghỉ.
- Không gia hạn khách vãng lai quá 12:00 nếu phòng có khách đặt trước lúc 14:00.

## Lưu trú và dịch vụ

Khi hỏi về lưu trú:

1. Vào Quản lý lưu trú → Lưu trú và dịch vụ.
2. Chọn phòng đang lưu trú.
3. Nhấn xem chi tiết.
4. Kiểm tra khách trong phòng, dịch vụ, phụ thu và dòng tiền.
5. Ghi dịch vụ hoặc phụ thu nếu có phát sinh.

Quy định:

- Xem chi tiết phòng chỉ hiển thị dữ liệu của chính phòng đó.
- Dịch vụ tính theo đơn giá x số lượng.
- Dịch vụ được cộng vào hóa đơn cuối.
- Khi khách trả phòng hoặc đổi phòng trong thời gian lưu trú, phòng cũ chuyển sang Bẩn/chờ dọn.
- Lễ tân có thể chọn nhiều phòng ở màn Phòng rồi nhấn Dọn dẹp; sau khi dọn xong chọn các phòng đang dọn và nhấn Hoàn thành dọn.
- Không hướng dẫn người dùng đổi thủ công từ Bẩn/chờ dọn sang Trống.

## Phụ thu

Phụ thu thời gian:

- Áp dụng cho nhận phòng sớm, trả phòng trễ hoặc chính sách theo khung giờ.
- Tính theo loại phòng, khung giờ và tỷ lệ phần trăm.

Phụ thu tài sản:

- Tài sản được khai báo theo từng phòng và số lượng.
- Không được phụ thu cùng một tài sản vượt quá số lượng tài sản đã khai báo cho phòng.
- Nếu tài sản đã phụ thu đủ số lượng, không được ghi thêm phụ thu cho tài sản đó.

## Đổi phòng

Khi hỏi đổi phòng:

1. Vào Quản lý lưu trú → Đổi phòng hoặc thao tác đổi phòng trong khu vực liên quan.
2. Chọn chi tiết phòng cần đổi.
3. Chọn phòng mới đang trống.
4. Kiểm tra giá mới và xác nhận.

Quy định:

- Chỉ đổi khi chi tiết đang Pending hoặc CheckedIn.
- Phòng mới phải trống, hoạt động và giá không thấp hơn phòng hiện tại.
- Đổi trước check-in sang phòng giá cao hơn phải thu đủ cọc theo giá mới.
- Đổi trước check-in: phòng cũ về Trống, phòng mới chuyển Giữ chỗ.
- Đổi sau check-in: phòng cũ chuyển Bẩn/chờ dọn, phòng mới chuyển Đang ở.
- Nếu khách đặt 1 đêm và đổi trong đêm đó, hóa đơn tính theo giá phòng mới và ghi chú đổi phòng cũ → mới.
- Nếu khách đặt nhiều hơn 1 đêm, hóa đơn tách dòng phòng cũ trước đổi và phòng mới sau đổi, kèm số đêm x đơn giá và khoảng thời gian áp dụng.
- Không cộng thêm dòng chênh lệch đổi phòng riêng.

## Gia hạn

Khi hỏi gia hạn:

1. Vào Quản lý lưu trú → Gia hạn.
2. Chọn phòng/chi tiết đang lưu trú.
3. Nhập thời gian trả mới.
4. Kiểm tra phát sinh và xác nhận.

Quy định:

- Gia hạn chỉ áp dụng cho phòng đang lưu trú.
- Khách vãng lai không được gia hạn quá 12:00 nếu phòng có khách đặt trước lúc 14:00 cùng ngày.
- Nếu phòng không có đặt trước, có thể gia hạn theo tình trạng phòng thực tế.

## Trả phòng và thanh toán

Khi hỏi trả phòng:

1. Vào Quản lý đặt phòng → Trả phòng.
2. Chọn phòng hoặc phiếu cần trả.
3. Xem hóa đơn tạm tính.
4. In tạm tính POS nếu khách muốn kiểm tra trước.
5. Chọn tiền mặt hoặc chuyển khoản.
6. Với chuyển khoản, chờ PayOS báo thành công.
7. Xác nhận thanh toán.
8. Hệ thống lưu hóa đơn, xuất PDF và gửi email cho khách đại diện.

Quy định:

- Hóa đơn cuối chỉ xuất khi tất cả phòng trong phiếu đã CheckedOut hoặc NoShow.
- Nếu khách chưa thanh toán ngay, đóng panel để hủy QR chờ; khi thanh toán thì mở lại trả phòng để tạo QR mới.
- Sau khi trả phòng, phòng chuyển Bẩn/chờ dọn và chỉ về Trống sau thao tác Hoàn thành dọn.
- Tiền cọc NoShow không trừ lại ở hóa đơn cuối.
- PDF gửi cho khách đại diện của phiếu, không gửi nhầm khách trong đoàn.

## Vắng mặt NoShow

Khi hỏi khách không đến:

1. Mở tab Trả phòng hoặc khu vực xử lý phòng chờ nhận.
2. Chọn phòng đặt trước đang Pending.
3. Sau 0:00 ngày hôm sau của ngày nhận phòng, nhấn Vắng mặt.
4. Hệ thống chuyển chi tiết sang NoShow và lập hóa đơn giữ cọc.

Quy định:

- Chỉ áp dụng cho đặt trước.
- Chỉ xử lý sau 0:00 ngày hôm sau.
- Giữ 100% tiền cọc phòng NoShow.
- Cọc NoShow là doanh thu đã thu và không trừ lại trong hóa đơn cuối.

## Phiếu chi

Khi lễ tân hỏi cách gửi phiếu chi:

1. Vào Yêu cầu chi tiền.
2. Nhập số tiền và nội dung chi.
3. Gửi yêu cầu.
4. Chờ quản lý duyệt.

Khi quản lý hỏi cách duyệt:

1. Vào Yêu cầu chi tiền.
2. Xem danh sách phiếu chờ duyệt.
3. Nhập ghi chú nếu cần.
4. Chọn Duyệt hoặc Từ chối.

Quy định:

- Phiếu Pending chưa tính vào tiền chi ca.
- Chỉ phiếu Approved mới làm tăng tiền chi ca.
- Phiếu Rejected không tính tiền chi.

## Ca làm

Khi hỏi phân công ca:

1. Vào Quản lý khách sạn → Ca làm.
2. Tạo ca làm nếu chưa có.
3. Chọn tab phân công ca.
4. Chọn ca, nhân viên lễ tân, ngày làm việc và tiền định mức.
5. Lưu phân công.

Quy định:

- Nhân viên được phân công phải là lễ tân có tài khoản đang hoạt động.
- Không phân công khi giờ kết thúc ca đã qua.
- Ca qua đêm được tính kết thúc vào ngày hôm sau.

Khi hỏi bàn giao ca:

1. Lễ tân vào Tổng quan.
2. Chọn bàn giao ca sau khi đến giờ kết thúc ca.
3. Kiểm tra tiền mặt, chuyển khoản, tiền chi.
4. Gửi OTP cho ca sau.
5. Nhập OTP để xác nhận bàn giao.

Nếu chưa đến giờ kết thúc ca, lễ tân không được bàn giao; quản lý dùng chuyển giao ca nếu có việc đột xuất.

## Chứng từ

Khi hỏi tra cứu chứng từ:

1. Vào Chứng từ.
2. Chọn loại chứng từ cần xem.
3. Dùng bộ lọc hoặc nút tải lại.
4. Xem danh sách và chi tiết nếu có.

Các loại gồm phiếu đặt, phiếu thu cọc, phiếu đổi phòng, phiếu gia hạn, phiếu hoàn tiền, phiếu phụ thu, phiếu chi và hóa đơn.

## Thống kê

Khi hỏi thống kê:

1. Vào Thống kê.
2. Chọn nhóm thống kê: hóa đơn, nhân viên, dịch vụ hoặc loại phòng.
3. Chọn năm, quý, tháng theo cấp tương ứng.
4. Xem biểu đồ và bảng dữ liệu.

Quy định:

- Tháng phải thuộc quý, quý thuộc năm.
- Dữ liệu thống kê lấy từ hóa đơn và chứng từ hợp lệ.
- Tỷ lệ lấp phòng lấy từ lịch sử, không chỉ nhìn trạng thái hiện tại.

Khi hỏi phân tích xu hướng tiêu dùng:

1. Vào Thống kê.
2. Chọn tab Xu hướng tiêu dùng.
3. Chọn khoảng thời gian.
4. Chọn thuật toán FP-Growth hoặc Apriori.
5. Nhập min support, min confidence, min lift và số luật tối đa.
6. Nhấn Phân tích.
7. Xem bảng luật và gợi ý quản lý.

Giải thích cho người dùng: hệ thống join dữ liệu hóa đơn, phiếu đặt, phòng, loại phòng, dịch vụ, phụ thu, khách và thanh toán để tạo transaction. Kết quả không lưu thêm bảng; mỗi lần phân tích sẽ tính lại theo khoảng thời gian và tham số đã chọn. FP-Growth là lựa chọn mặc định vì hiệu quả hơn Apriori khi dữ liệu tăng.

## Chat nội bộ

Khi hỏi chat nội bộ:

- Nút chat nổi ở góc có thể kéo thả.
- Có nhóm chung và cuộc trò chuyện trực tiếp giữa quản lý với từng lễ tân.
- Chat hoạt động tốt khi các máy cùng LAN hoặc có cấu hình mạng để nhìn thấy nhau.
- Nếu khác mạng, cần VPN, tunnel hoặc server trung gian.

## Màn hình khách và QR

Khi hỏi QR trên điện thoại/màn hình khách:

- Khi chờ, màn hình khách hiển thị logo.
- Khi thanh toán chuyển khoản, màn hình khách hiển thị QR.
- Khi thanh toán thành công, có thể hiện thông báo thành công.
- Khi lễ tân đóng hoặc hủy phiên thanh toán chờ, QR tắt để tránh khách quét nhầm.

## In POS, PDF và email

- Phiếu tạm tính POS dùng cho khách xem trước, chưa phải hóa đơn thanh toán cuối.
- POS dùng tiếng Việt và ký hiệu tiền `đ`.
- Sau thanh toán cuối, hệ thống xuất PDF hóa đơn.
- PDF được gửi email cho khách đại diện.
- POS/PDF hiển thị phần đổi phòng giống hóa đơn tạm tính: đặt 1 đêm dùng dòng tiền phòng mới kèm ghi chú đổi phòng; đặt nhiều đêm dùng dòng trước đổi và sau đổi.

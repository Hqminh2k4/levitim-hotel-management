# Quy trình nghiệp vụ hệ thống LeViTiM Hotel

Tài liệu này mô tả các quy trình nghiệp vụ đang được ứng dụng hỗ trợ. Nội dung bám theo các module trong màn hình chính, các service xử lý nghiệp vụ và các thay đổi mới nhất của hệ thống.

## 1. Đăng nhập, phân quyền và phiên làm việc

Người dùng đăng nhập bằng tài khoản đã được cấp trong hệ thống. Tài khoản phải đang hoạt động thì mới được phép vào ứng dụng. Mật khẩu tài khoản được lưu bằng BCrypt; dữ liệu cũ dạng mật khẩu thường nếu còn tồn tại sẽ được nâng cấp sang BCrypt sau khi đăng nhập thành công.

Trong thanh trên cùng, người dùng có thể mở menu hồ sơ và chọn Thông tin tài khoản để xem thông tin cá nhân cùng thông tin đăng nhập của chính mình. Mật khẩu mặc định được che bằng dấu chấm; người dùng có thể bấm nút mắt để xem mật khẩu đang được giữ trong phiên đăng nhập hiện tại, nếu phiên còn lưu.

Sau khi đăng nhập, hệ thống nhận diện vai trò và vị trí nhân viên để hiển thị menu phù hợp:

- Quản lý hoặc admin: xem tổng quan quản lý, quản lý khách sạn, chứng từ, yêu cầu chi tiền, thống kê, tài khoản, nhân viên, ca làm.
- Lễ tân: thao tác đặt phòng, nhận phòng, trả phòng, lưu trú, dịch vụ, yêu cầu chi tiền, ca làm của bản thân.

Nếu người dùng là lễ tân và đang có phân công ca hợp lệ, hệ thống mở hoặc nhận diện ca làm đang mở để phục vụ ghi nhận doanh thu, thu cọc, thanh toán, chi tiền và bàn giao ca.

## 2. Tổng quan

Màn hình tổng quan hiển thị các chỉ số điều hành như doanh thu, số phòng đã đặt, tỷ lệ lấp phòng, doanh thu F&B, công suất phòng và biểu đồ doanh thu. Các phần trăm so sánh được tính từ dữ liệu thực tế theo kỳ đối chiếu, không phải số tĩnh. Tỷ lệ lấp phòng được tính lại từ lịch sử lưu trú và hóa đơn thay vì chỉ nhìn trạng thái phòng hiện tại.

Đối với lễ tân, tổng quan tập trung vào ca làm hiện tại: tiền mặt thu trong ca, chuyển khoản, tiền chi đã được duyệt, doanh thu ca, tiền cọc còn đang giữ, ca trước, ca sau và thao tác bàn giao ca.

## 3. Đặt phòng trước

Quy trình đặt phòng trước bắt đầu ở tab Đặt phòng:

1. Lễ tân chọn ngày giờ nhận phòng và ngày giờ trả phòng.
2. Hệ thống tải danh sách phòng còn phù hợp theo khoảng thời gian đã chọn.
3. Lễ tân chọn một hoặc nhiều phòng.
4. Lễ tân nhập hoặc chọn khách đại diện.
5. Có thể thêm danh sách khách thuộc phiếu đặt phòng nếu khách đã cung cấp thông tin.
6. Khi nhấn Xác nhận và Tiếp theo, hệ thống mở phiếu thu cọc.
7. Phiếu đặt phòng chỉ được lưu chính thức sau khi xác nhận thanh toán cọc thành công.

Tiền dự kiến được tính theo giá phòng, số đêm và phụ thu nhận phòng sớm nếu giờ nhận phòng nằm trong khung phụ thu. Tiền cọc đề xuất cho đặt trước là 50% đơn giá đêm của từng phòng. Với đặt trước, hệ thống không lưu phiếu đặt phòng thật vào cơ sở dữ liệu nếu người dùng hủy ở bước thu cọc.

## 4. Thu cọc đặt phòng

Phiếu thu cọc có thể thanh toán bằng tiền mặt hoặc chuyển khoản. Với chuyển khoản, hệ thống tạo phiên thanh toán PayOS và hiển thị QR cho lễ tân hoặc màn hình khách. Nút xác nhận thanh toán bị vô hiệu hóa cho đến khi PayOS trả về trạng thái thanh toán thành công.

Nếu lễ tân đóng hoặc hủy trong lúc thanh toán PayOS còn chờ, hệ thống hủy trạng thái chờ trong ứng dụng và hủy payment link trên PayOS nếu phiên PayOS có đủ thông tin để hủy. Nếu hủy thao tác thu cọc, hệ thống hiển thị hộp thoại xác nhận trước khi đóng.

Sau khi thu cọc thành công, hệ thống lưu phiếu đặt phòng, chi tiết đặt phòng và phiếu thu cọc. Nếu thanh toán bằng chuyển khoản, trạng thái được xác nhận theo phản hồi PayOS. Nếu thanh toán tiền mặt, lễ tân xác nhận trực tiếp.

## 5. Danh sách phiếu đặt phòng

Tab danh sách phiếu đặt phòng dùng để theo dõi, tải lại và thao tác với các phiếu đặt. Phiếu có thể gồm nhiều phòng nên trạng thái tổng của phiếu được hiểu theo trạng thái của các chi tiết phòng:

- Tất cả chi tiết chờ nhận phòng: phiếu đang chờ nhận phòng.
- Có phòng đang lưu trú và có phòng chờ: phiếu đang xử lý một phần.
- Có phòng đã trả và còn phòng đang lưu trú hoặc chờ: phiếu đang xử lý hỗn hợp.
- Tất cả phòng đã trả hoặc đã vắng mặt: phiếu đủ điều kiện hoàn tất thanh toán cuối.
- Tất cả phòng bị hủy hoặc vắng mặt: phiếu kết thúc theo trạng thái hủy/vắng mặt.

Khi một phòng trong phiếu đã nhận phòng, nút hủy phòng của chi tiết đó bị vô hiệu hóa vì không còn là đặt chỗ thuần túy.

## 6. Hủy đặt phòng và hoàn tiền

Hủy đặt phòng áp dụng cho chi tiết phòng chưa nhận phòng. Hệ thống dựa trên tiền cọc đã thu của chi tiết đó để tính:

- Tiền phạt hủy: 30% tiền cọc.
- Tiền hoàn: 70% tiền cọc.
- Tiền giữ lại: phần phạt hủy được xem là doanh thu giữ lại.

Nếu không có tiền cần hoàn, nút trong panel hủy vẫn là Xác nhận để tránh hiểu nhầm rằng luôn có hoàn tiền. Sau khi hủy, phòng trở về trạng thái trống nếu không còn ràng buộc khác.

## 7. Nhận phòng khách đặt trước

Tab nhận phòng xử lý các phiếu đặt trước đang đến hạn. Lễ tân chọn phiếu hoặc phòng cần nhận, kiểm tra thông tin khách và xác nhận nhận phòng.

Khách được nhận vào phòng phải thuộc phiếu đặt phòng tương ứng. Nếu khách đoàn chưa cung cấp danh sách từ trước, lễ tân có thể thêm khách mới ở module khách hàng rồi gán khách đó vào đúng phiếu đặt phòng. Hệ thống không tự xem mọi khách mới thêm là khách của phiếu đặt.

Trong panel nhận phòng, hệ thống hiển thị danh sách khách thuộc phiếu đặt phòng. Lễ tân chọn một hoặc nhiều khách bằng checkbox để ghi nhận khách nào thực sự nhận phòng. Số khách trong phòng không được vượt quá sức chứa tối đa của loại phòng.

Sau khi nhận phòng, chi tiết phòng chuyển sang đang lưu trú, phòng chuyển sang đang sử dụng, và các thao tác chỉ dành cho phòng chưa nhận sẽ bị khóa.

## 8. Nhận phòng nhanh cho khách vãng lai

Nhận phòng nhanh dùng cho khách không đặt trước. Có hai cách thao tác:

- Nhấn nút nhận phòng trên một ô phòng: chỉ nhận đúng phòng đó.
- Nhấn nút + Nhận nhiều phòng: cho phép chọn nhiều phòng.

Hệ thống hiển thị phòng trống trong ngày theo quy tắc:

- Phòng trống cả ngày, không có khách đặt trước: có thể nhận theo giờ hoặc qua đêm nếu khoảng thời gian hợp lệ.
- Phòng có khách đặt trước lúc 14:00 cùng ngày: từ 0:00 đến trước 12:00 có thể cho khách vãng lai thuê theo giờ, nhưng giờ trả dự kiến không được vượt quá 12:00.
- Sau 12:00, phòng đã có khách đặt trước lúc 14:00 sẽ không còn xuất hiện ở tab nhận phòng nhanh.

Khách đang lưu trú ở phòng khác không được nhận phòng nhanh thêm nếu nghiệp vụ đó tạo ra trùng lưu trú không hợp lệ.

Với nhận phòng nhanh, giờ vào không cho nhập thủ công. Hệ thống lấy giờ thực tế tại thời điểm lễ tân xác nhận nhận phòng. Nếu chọn nghỉ đêm, ô số giờ nghỉ bị vô hiệu hóa vì giờ trả được tính theo chính sách qua đêm; nếu chọn thuê theo giờ, lễ tân mới nhập số giờ nghỉ.

## 9. Lưu trú và dịch vụ

Tab Lưu trú và dịch vụ hiển thị các phòng đang lưu trú. Khi xem chi tiết một phòng, hệ thống chỉ hiển thị dữ liệu của chính phòng đó trong phiếu đặt, không trộn toàn bộ chi tiết của cả phiếu. Panel chi tiết hiển thị thông tin phòng, khách trong phòng, dịch vụ đã dùng, phụ thu và các dòng tiền liên quan.

Lễ tân có thể ghi nhận dịch vụ cho phòng đang lưu trú. Dịch vụ được tính theo số lượng, đơn giá hiện hành và được cộng vào hóa đơn khi trả phòng.

Khi khách trả phòng hoặc đổi phòng trong thời gian đang lưu trú, phòng cũ không được chuyển thẳng về trống. Phòng phải chuyển sang trạng thái bẩn/chờ dọn. Lễ tân hoặc nhân viên buồng phòng chọn một hoặc nhiều phòng rồi nhấn Dọn dẹp để chuyển sang đang dọn; sau khi hoàn tất, nhấn Hoàn thành dọn để phòng trở về trống và sẵn sàng bán. Không được đổi thủ công từ bẩn/chờ dọn sang trống nếu chưa qua bước dọn phòng.

## 10. Phụ thu thời gian và phụ thu tài sản

Phụ thu thời gian áp dụng cho các trường hợp như nhận phòng sớm, trả phòng trễ hoặc các chính sách thời gian khác. Mức phụ thu được xác định từ chính sách phụ thu theo loại phòng, khung giờ hiệu lực và tỷ lệ phần trăm trên cơ sở tính tiền phòng.

Phụ thu tài sản áp dụng khi khách làm hư hỏng hoặc mất tài sản của phòng. Tài sản và phòng có quan hệ nhiều-nhiều thông qua bảng chi tiết tài sản theo phòng, gồm mã phòng, mã tài sản và số lượng. Khi ghi phụ thu tài sản, hệ thống kiểm tra số lượng tài sản còn được phép phụ thu của phòng đó. Một tài sản không được phụ thu vượt quá số lượng đã khai báo cho phòng, kể cả khi ghi nhiều lần.

## 11. Đổi phòng

Đổi phòng có hai nhóm nghiệp vụ:

### Đổi phòng trước khi nhận phòng

Chi tiết đặt phòng còn Pending có thể đổi sang phòng trống khác. Phòng mới phải đang hoạt động, đang trống và có giá không thấp hơn phòng hiện tại. Nếu phòng mới có giá cao hơn, hệ thống yêu cầu thu đủ phần cọc cần thiết theo giá mới trước khi đổi.

Sau khi đổi, phòng cũ trở về trống, phòng mới chuyển sang giữ chỗ. Phiếu đổi phòng được lưu để phục vụ chứng từ.

### Đổi phòng sau khi nhận phòng

Chi tiết đang lưu trú có thể đổi sang phòng trống khác. Khi đổi, hệ thống lưu thời điểm hiệu lực `effectiveFrom`, chuyển phòng cũ sang bẩn/chờ dọn và chuyển phòng mới sang đang sử dụng. Hóa đơn trả phòng dùng thời điểm đổi phòng để trình bày tiền phòng rõ ràng:

- Nếu khách đặt 1 đêm và đổi phòng trong đêm đó, tiền phòng áp dụng theo phòng mới; hóa đơn ghi một dòng tiền phòng mới và ghi chú đổi phòng cũ → mới.
- Nếu khách đặt nhiều hơn 1 đêm, các đêm trước ngày đổi phòng áp dụng giá phòng cũ; từ đêm đổi phòng trở đi áp dụng giá phòng mới.

Hóa đơn không cộng thêm dòng chênh lệch đổi phòng riêng. Các hóa đơn tạm tính, hóa đơn tổng hợp cuối, POS và PDF giữ cùng cách diễn giải phần đổi phòng để khách dễ hiểu.

## 12. Gia hạn lưu trú

Gia hạn dùng khi khách muốn kéo dài thời gian lưu trú. Với khách vãng lai theo giờ, nếu phòng có khách đặt trước lúc 14:00 cùng ngày thì không được gia hạn quá 12:00 trưa cùng ngày. Nếu phòng không có đặt trước trong ngày, khách có thể gia hạn vượt 12:00 theo tình trạng phòng thực tế.

Khi gia hạn, hệ thống lưu chứng từ gia hạn, thời gian trả cũ, thời gian trả mới và giá liên quan. Phần tiền phát sinh được tính vào hóa đơn cuối.

## 13. Trả phòng và thanh toán

Trả phòng bắt đầu ở tab Trả phòng. Lễ tân chọn phòng hoặc phiếu cần trả, hệ thống dựng hóa đơn tạm tính. Lễ tân có thể in phiếu tạm tính POS để đưa khách xem trước. Nếu khách chưa thanh toán ngay, lễ tân có thể đóng hoặc hủy panel; nếu đang có PayOS chờ thì QR và payment link được hủy. Khi khách quay lại thanh toán, lễ tân mở lại trả phòng và hệ thống tạo phiên thanh toán mới với số tiền hiện tại.

Hóa đơn cuối chỉ được xuất khi tất cả chi tiết phòng của phiếu đã CheckedOut hoặc NoShow. Hệ thống hỗ trợ thanh toán tiền mặt và chuyển khoản. Với chuyển khoản, nút xác nhận thanh toán chỉ sáng khi PayOS xác nhận thành công.

Sau khi thanh toán thành công:

- Hóa đơn được lưu.
- Trạng thái phiếu được cập nhật.
- Phòng đã trả chuyển sang bẩn/chờ dọn và chỉ trở lại trống sau thao tác hoàn thành dọn phòng.
- PDF hóa đơn được xuất bằng tiếng Việt và gửi email cho khách đại diện.
- Màn hình khách có thể hiển thị trạng thái thanh toán hoặc QR theo luồng thanh toán.

## 14. Xử lý vắng mặt

Vắng mặt áp dụng cho khách đặt trước không đến nhận phòng. Nếu khách không nhận phòng từ 14:00 ngày nhận phòng đến 0:00 ngày hôm sau, lễ tân có thể đánh dấu chi tiết phòng là NoShow.

Khi đánh dấu vắng mặt:

- Chi tiết phòng chuyển sang NoShow.
- Phòng trở về trống.
- Hệ thống lập hóa đơn giữ 100% tiền cọc của phòng đó.
- Tiền cọc NoShow được xem là doanh thu đã thu và không bị cộng lại vào khoản cần thanh toán cuối cùng.

Nếu một phiếu có nhiều phòng, một số phòng đã nhận và trả, một số phòng vắng mặt, hóa đơn cuối chỉ thu phần tiền của các phòng thực sự đã nhận và các dịch vụ/phụ thu tương ứng. Tiền cọc của phòng NoShow chỉ hiển thị để giải thích dòng tiền, không trừ lại lần nữa.

## 15. Chứng từ

Tab Chứng từ dùng để tra cứu các chứng từ phát sinh trong hệ thống:

- Phiếu đặt phòng.
- Phiếu thu cọc.
- Phiếu đổi phòng.
- Phiếu gia hạn.
- Phiếu hoàn tiền.
- Phiếu phụ thu.
- Phiếu chi.
- Hóa đơn.

Các bảng chứng từ có bộ lọc và nút tải lại. Dữ liệu hiển thị bằng tiếng Việt, hạn chế mã nội bộ khi có tên hiển thị tương ứng.

## 16. Phiếu chi và phê duyệt chi tiền

Lễ tân gửi yêu cầu chi tiền từ menu Yêu cầu chi tiền. Hệ thống bắt buộc lễ tân phải có ca đang mở. Sau khi gửi:

- Phiếu chi được tạo ở trạng thái Pending.
- Quản lý nhận thông báo nội bộ và email nếu có cấu hình email.
- Tiền chưa được tính là đã chi cho đến khi quản lý duyệt.

Quản lý xem danh sách phiếu chờ duyệt, nhập ghi chú và chọn Duyệt hoặc Từ chối. Khi duyệt, trạng thái phiếu chuyển sang Approved và tiền chi ca của ca liên quan được cập nhật. Khi từ chối, phiếu chuyển sang Rejected và không làm tăng tiền chi.

## 17. Ca làm, bàn giao ca và nộp két

Quản lý tạo ca làm, cấu hình tiền định mức và phân công ca cho lễ tân. Nhân viên được phân công ca phải là lễ tân và phải có tài khoản đang hoạt động. Không được phân công hoặc chuyển giao một ca nếu giờ kết thúc của ca đó đã qua.

Ca qua đêm được xử lý theo khoảng thời gian thực tế. Ví dụ ca 22:00 đến 06:00 được xem là kéo qua ngày hôm sau, nên hệ thống xét cả ngày làm việc và giờ kết thúc để xác định hợp lệ.

Lễ tân chỉ được bàn giao ca sau khi đã đến thời điểm kết thúc ca. Nếu có việc đột xuất trước giờ kết thúc, lễ tân liên hệ quản lý để dùng chức năng chuyển giao ca. Bàn giao ca dùng OTP gửi cho lễ tân ca sau. Sau khi xác thực OTP, hệ thống ghi giờ đóng ca, tiền mặt, chuyển khoản, tiền chi và ghi chú bàn giao.

Nộp két là thao tác riêng trong quản lý ca làm. Quản lý chọn một phân công ca rồi nhấn Nộp két để chuyển trạng thái đã nộp két. Hệ thống không tự nộp két khi chỉ bấm vào dòng.

## 18. Quản lý khách sạn

Nhóm Quản lý khách sạn gồm:

- Phòng và loại phòng.
- Tài khoản.
- Dịch vụ.
- Phụ thu và tài sản.
- Nhân viên.
- Ca làm.
- Khuyến mãi.

Quản lý có thể thêm, sửa, khóa hoặc ngưng dùng dữ liệu danh mục tùy loại. Khi dữ liệu đã phát sinh chứng từ, hệ thống ưu tiên khóa/ngưng dùng thay vì xóa cứng để không phá vỡ lịch sử.

Riêng trạng thái phòng không được sửa tự do để nhảy thẳng từ bẩn/chờ dọn sang trống. Màn phòng vận hành của lễ tân cho phép chọn nhiều phòng cùng lúc rồi dùng nút Dọn dẹp hoặc Hoàn thành dọn. Màn quản lý phòng của admin tập trung vào danh mục/phòng và không thay thế luồng dọn phòng vận hành.

## 19. Khuyến mãi

Khuyến mãi được dùng để giảm giá tự động khi tổng tiền phòng và dịch vụ thỏa điều kiện. Giảm giá không tính trên tiền cọc, tiền hoàn hoặc khoản giữ cọc NoShow. Khi lập hóa đơn, hệ thống xác định khuyến mãi phù hợp theo thời điểm thanh toán và giá trị hóa đơn.

## 20. Thống kê

Module thống kê hỗ trợ xem dữ liệu theo hóa đơn, nhân viên, dịch vụ và loại phòng. Bộ lọc thời gian được tổ chức theo cấp:

- Năm.
- Quý thuộc năm.
- Tháng thuộc quý tương ứng.

Cách lọc này giúp tránh mâu thuẫn giữa tháng, quý và năm. Các biểu đồ và bảng thống kê lấy dữ liệu từ hóa đơn, chi tiết hóa đơn, dịch vụ, loại phòng và ca làm.

Tab Xu hướng tiêu dùng dùng Weka để khai phá luật kết hợp bằng FP-Growth hoặc Apriori. Hệ thống không lưu thêm bảng kết quả; khi quản lý nhấn Phân tích, dữ liệu được join từ các phiếu/hóa đơn đã hoàn tất rồi chuyển thành transaction basket. Mỗi transaction tương ứng với một phiếu đặt phòng đã có hóa đơn, các item được tổng hợp từ loại phòng, kiểu đặt, hình thức thuê, thời lượng lưu trú, số khách, dịch vụ, phụ thu, thanh toán, cọc, hoàn tiền, khuyến mãi và mức doanh thu. Kết quả hiển thị support, confidence, lift và gợi ý quản lý để tạo combo, tư vấn bán kèm hoặc nhận diện xu hướng phát sinh phụ thu.

## 21. Chat nội bộ

Chat nội bộ chạy trong mạng LAN thông qua server thông báo cục bộ. Giao diện có nút chat nổi có thể kéo thả để tránh che nội dung. Chat hỗ trợ:

- Nhóm chung cho quản lý và các lễ tân.
- Cuộc trò chuyện trực tiếp giữa quản lý và từng lễ tân.

Khi gửi yêu cầu chi tiền, hệ thống đẩy thông báo về phía quản lý thay vì tự hiện lại cho chính lễ tân.

## 22. Chatbot hướng dẫn sử dụng

Chatbot dùng Gemini API để hỗ trợ người dùng hỏi về cách sử dụng phần mềm và nghiệp vụ khách sạn trong phạm vi LeViTiM Hotel. Bot cho phép chào hỏi và giao tiếp cơ bản để thân thiện hơn, nhưng từ chối các chủ đề ngoài phạm vi vận hành khách sạn hoặc phần mềm.

Nếu chưa cấu hình API key, chatbot hiển thị hướng dẫn cấu hình trong file `.env`.

## 23. Màn hình khách và QR thanh toán

Hệ thống có màn hình khách dùng để hiển thị logo khách sạn khi chờ và hiển thị QR khi thanh toán cọc hoặc thanh toán trả phòng bằng chuyển khoản. Màn hình này có thể chạy qua thiết bị trong cùng mạng hoặc qua thiết lập hiển thị phù hợp. Khi thanh toán bị hủy hoặc panel thanh toán bị đóng, QR chờ thanh toán được tắt để tránh khách quét vào phiên không còn hợp lệ.

## 24. In POS, PDF và email

Hệ thống hỗ trợ in phiếu tạm tính POS khổ 80mm và xuất PDF hóa đơn. Phiếu POS dùng tiếng Việt nhất quán, định dạng tiền bằng `đ`, có nhân viên lập và thời gian lập. PDF hóa đơn dùng font hỗ trợ tiếng Việt để tránh lỗi dấu. Khi thanh toán cuối thành công, hệ thống gửi PDF cho khách đại diện của phiếu đặt phòng. Phần đổi phòng trên POS/PDF phải hiển thị theo cùng format với hóa đơn tạm tính: phòng cũ trước đổi, phòng mới sau đổi, số đêm x đơn giá và khoảng thời gian áp dụng; trường hợp một đêm chỉ hiển thị tiền phòng mới kèm ghi chú đổi phòng.

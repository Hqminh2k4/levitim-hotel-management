# Quy định nghiệp vụ hệ thống LeViTiM Hotel

Tài liệu này tập hợp các quy định nghiệp vụ đang được áp dụng trong ứng dụng. Các quy định được viết theo nhóm để dễ kiểm tra khi vận hành, kiểm thử và bảo trì.

## 1. Quy định tài khoản và bảo mật

- Chỉ tài khoản đang hoạt động mới được đăng nhập.
- Mật khẩu mới phải có tối thiểu 6 ký tự.
- Mật khẩu được lưu bằng BCrypt có salt.
- Dữ liệu tài khoản cũ nếu còn lưu mật khẩu thường sẽ được xác thực theo cơ chế tương thích cũ, sau đó nâng cấp sang BCrypt khi đăng nhập thành công.
- Người dùng có thể xem panel Thông tin tài khoản từ menu hồ sơ. Mật khẩu phải được che mặc định; nút mắt chỉ được hiện mật khẩu đang lưu trong phiên đăng nhập hiện tại, không hiển thị password hash.
- Nhân viên chưa có tài khoản đang hoạt động không được phân công ca và không được nhận chuyển giao ca.
- Một nhân viên chỉ được gắn với một tài khoản trong danh sách tài khoản.

## 2. Quy định phân quyền

- Lễ tân thao tác đặt phòng, nhận phòng, trả phòng, lưu trú, dịch vụ, yêu cầu chi tiền và ca làm cá nhân.
- Quản lý hoặc admin quản trị danh mục, nhân viên, tài khoản, ca làm, chứng từ, thống kê và phê duyệt phiếu chi.
- Các màn hình được ẩn hoặc hiện theo vai trò và vị trí nhân viên.

## 3. Quy định phòng và trạng thái phòng

- Phòng chỉ được dùng trong nghiệp vụ nếu đang hoạt động.
- Phòng trống có trạng thái Vacant.
- Phòng được đặt trước và giữ chỗ có trạng thái Reserved.
- Phòng đang có khách lưu trú có trạng thái Occupied.
- Khi hủy hoặc NoShow trước khi khách sử dụng phòng, phòng được trả về Vacant nếu không còn chi tiết nào giữ trạng thái sử dụng.
- Khi khách trả phòng hoặc đổi phòng trong thời gian lưu trú, phòng cũ bắt buộc chuyển Dirty.
- Dirty chỉ được chuyển sang Cleaning bằng thao tác Dọn dẹp.
- Cleaning chỉ được chuyển sang Vacant bằng thao tác Hoàn thành dọn hoặc Phòng đã sẵn sàng.
- Không được đổi trạng thái thủ công từ Dirty sang Vacant.
- Màn phòng vận hành của lễ tân phải hỗ trợ chọn nhiều phòng rồi thực hiện Dọn dẹp hoặc Hoàn thành dọn theo lô.
- Màn quản lý phòng của admin không dùng để thực hiện dọn phòng hàng loạt; admin không được bỏ qua quy trình Dirty → Cleaning → Vacant.
- Không được đổi sang phòng không hoạt động hoặc không trống.

## 4. Quy định đặt phòng trước

- Đặt phòng trước yêu cầu có thời gian nhận phòng và trả phòng hợp lệ.
- Giờ trả phải sau giờ nhận.
- Một phiếu đặt phòng có thể có nhiều phòng.
- Phiếu đặt phòng chỉ được lưu chính thức sau khi thu cọc thành công.
- Nếu người dùng hủy ở bước phiếu thu cọc, hệ thống không tạo phiếu đặt phòng thật.
- Tiền cọc đề xuất cho đặt trước là 50% đơn giá đêm của từng phòng.
- Nếu nhận phòng sớm thuộc khung phụ thu, tiền dự kiến có thể cộng thêm phụ thu nhận phòng sớm.

## 5. Quy định thu cọc

- Lễ tân phải có ca làm đang mở để thu cọc.
- Phiếu thu cọc gắn với từng chi tiết đặt phòng.
- Có thể thu cọc bằng tiền mặt hoặc chuyển khoản.
- Với chuyển khoản PayOS, không được xác nhận thanh toán trước khi PayOS trả về trạng thái thành công.
- Khi hủy hoặc đóng phiên PayOS đang chờ, hệ thống phải hủy trạng thái chờ trong ứng dụng và hủy payment link nếu có thông tin phiên.
- Tiền cọc đã thu được dùng để trừ ở hóa đơn cuối, trừ trường hợp NoShow vì NoShow chuyển cọc thành doanh thu giữ lại.

## 6. Quy định nhận phòng khách đặt trước

- Chỉ chi tiết đặt phòng ở trạng thái Pending mới được nhận phòng.
- Khách nhận phòng phải thuộc phiếu đặt phòng tương ứng.
- Khách mới thêm vào hệ thống không tự động được xem là khách của phiếu đặt; phải được gán vào đúng phiếu hoặc chi tiết.
- Danh sách khách trong panel nhận phòng chỉ lấy từ khách thuộc phiếu đang xử lý.
- Số khách nhận vào một phòng không được vượt quá sức chứa tối đa của loại phòng.
- Khi nhận phòng thành công, chi tiết chuyển sang CheckedIn và phòng chuyển sang Occupied.
- Sau khi đã nhận phòng, không được hủy chi tiết đó bằng luồng hủy đặt phòng.

## 7. Quy định nhận phòng nhanh cho khách vãng lai

- Khách vãng lai tạo phiếu loại WalkIn.
- Nhấn nhận phòng trên một ô phòng chỉ nhận phòng đó.
- Nút + Nhận nhiều phòng mới mở luồng chọn nhiều phòng.
- Nếu phòng không có khách đặt trước trong ngày, khách vãng lai có thể thuê theo giờ hoặc qua đêm theo tình trạng phòng.
- Nếu phòng có khách đặt trước lúc 14:00 cùng ngày, từ 0:00 đến trước 12:00 phòng có thể hiện để nhận khách vãng lai theo giờ.
- Với phòng đã có khách đặt trước 14:00 cùng ngày, giờ trả dự kiến của khách vãng lai không được vượt quá 12:00 trưa cùng ngày.
- Sau 12:00 trưa, phòng đã có khách đặt trước 14:00 cùng ngày không hiển thị ở tab nhận phòng nhanh.
- Giờ vào của nhận phòng nhanh không nhập tay; hệ thống lấy thời điểm thực tế khi xác nhận nhận phòng.
- Khi chọn nghỉ đêm, ô số giờ nghỉ phải bị vô hiệu hóa; khi thuê theo giờ mới cho nhập số giờ nghỉ.
- Khách vãng lai không được gia hạn quá 12:00 nếu phòng có khách đặt trước 14:00 cùng ngày.
- Nếu khách muốn ở thêm nhưng phòng bị chặn bởi đặt trước, khách phải trả phòng và thanh toán phòng cũ, sau đó nhận phòng mới nếu còn phòng hợp lệ.
- Không cho tạo lưu trú vãng lai mâu thuẫn với khách đang lưu trú ở phòng khác.

## 8. Quy định vắng mặt

- Vắng mặt chỉ áp dụng cho phiếu đặt trước.
- Chỉ chi tiết đang Pending mới được chuyển sang NoShow.
- Khách được xem là vắng mặt nếu không nhận phòng từ 14:00 ngày nhận đến 0:00 ngày hôm sau.
- Không được đánh dấu NoShow trước 0:00 ngày hôm sau của ngày nhận phòng dự kiến.
- Khi NoShow, phòng được trả về Vacant.
- Khi NoShow, hệ thống lập hóa đơn giữ 100% tiền cọc của phòng đó.
- Tiền cọc NoShow được xem là doanh thu đã thu, không được cộng vào tiền phòng phải thu cuối và không được trừ thêm lần nữa ở hóa đơn cuối.
- Nếu phiếu có cả phòng đã lưu trú và phòng NoShow, hóa đơn cuối chỉ tính tiền phòng, dịch vụ và phụ thu của các phòng đã nhận; phần NoShow chỉ được trình bày như doanh thu giữ cọc.

## 9. Quy định hủy phòng và hoàn tiền

- Chỉ được hủy chi tiết chưa nhận phòng.
- Tiền phạt hủy bằng 30% tiền cọc đã thu của chi tiết.
- Tiền hoàn bằng 70% tiền cọc đã thu của chi tiết.
- Phần phạt hủy được xem là doanh thu giữ lại.
- Nếu chi tiết đã CheckedIn, CheckedOut hoặc NoShow thì không dùng luồng hủy đặt phòng thông thường.

## 10. Quy định đổi phòng

- Chỉ đổi phòng khi chi tiết đang Pending hoặc CheckedIn.
- Phòng mới phải đang hoạt động và Vacant.
- Phòng mới không được trùng phòng hiện tại.
- Giá phòng mới không được thấp hơn giá phòng hiện tại.
- Nếu đổi trước check-in sang phòng giá cao hơn, phải thu đủ cọc theo giá mới trước khi đổi.
- Khi đổi trước check-in, phòng cũ chuyển Vacant và phòng mới chuyển Reserved.
- Khi đổi sau check-in, phòng cũ chuyển Dirty và phòng mới chuyển Occupied.
- Mỗi phiếu đổi phòng phải lưu phòng cũ, phòng mới, giá cũ, giá mới, nhân viên, ghi chú, thời điểm tạo và thời điểm hiệu lực `effectiveFrom`.
- Với đổi phòng sau check-in, hóa đơn trình bày tiền phòng theo trước đổi và sau đổi dựa trên `effectiveFrom`.
- Khi đã tách tiền phòng theo phần trước/sau đổi phòng, không cộng thêm dòng chênh lệch đổi phòng riêng.

## 11. Quy định tính tiền phòng khi đổi phòng sau check-in

- Nếu khách đặt 1 đêm và đổi phòng trong thời gian nghỉ của đêm đó, áp dụng giá phòng mới cho toàn bộ tiền phòng của đêm đó; hóa đơn ghi một dòng tiền phòng mới và ghi chú đổi phòng cũ → mới.
- Nếu khách đặt nhiều hơn 1 đêm, các đêm trước đêm đổi phòng áp dụng giá phòng cũ.
- Từ đêm khách yêu cầu đổi phòng trở đi, áp dụng giá phòng mới và sinh dòng tiền phòng mới.
- Hóa đơn phải giữ thời gian đổi phòng/khung thời gian áp dụng để khách hiểu vì sao có dòng trước đổi và sau đổi.
- Nếu có nhiều lần đổi phòng, các mốc `effectiveFrom` được sắp xếp theo thời gian để chia các phần trước/sau tương ứng.

## 12. Quy định gia hạn

- Gia hạn chỉ áp dụng cho chi tiết đang lưu trú.
- Với khách vãng lai, gia hạn phải kiểm tra đặt trước trong ngày của phòng.
- Nếu phòng có đặt trước lúc 14:00 cùng ngày, không được gia hạn quá 12:00.
- Nếu không có đặt trước trong ngày, có thể gia hạn qua 12:00 nếu phòng vẫn hợp lệ.
- Gia hạn phải lưu chứng từ gồm giờ trả cũ, giờ trả mới, giá cũ, giá mới, nhân viên và thời điểm tạo.

## 13. Quy định dịch vụ

- Dịch vụ chỉ được ghi cho phòng đang lưu trú hoặc chi tiết còn hợp lệ.
- Tiền dịch vụ = đơn giá x số lượng.
- Dịch vụ được cộng vào hóa đơn cuối.
- Khi chi tiết phòng bị hủy, dịch vụ của chi tiết đó không được tính vào hóa đơn thanh toán cuối.

## 14. Quy định phụ thu thời gian

- Phụ thu thời gian được xác định theo loại phòng, loại phụ thu, khung giờ hiệu lực và tỷ lệ phần trăm.
- Phụ thu nhận phòng sớm có thể được đưa vào ước tính lúc đặt phòng nếu giờ nhận thuộc khung chính sách.
- Phụ thu trả trễ của khách thuê giờ được tính khi trả thực tế muộn hơn giờ trả dự kiến.
- Với khách thuê giờ, nếu thời gian phát sinh vượt ngưỡng nghiệp vụ đang cấu hình thì hệ thống có thể chuyển sang cách tính tương ứng theo đêm hoặc phụ thu theo giờ tùy luồng xử lý.

## 15. Quy định phụ thu tài sản

- Tài sản phòng được khai báo theo quan hệ nhiều-nhiều giữa phòng và tài sản.
- Bảng chi tiết tài sản theo phòng chứa mã phòng, mã tài sản và số lượng.
- Khi ghi phụ thu hư hại tài sản, hệ thống kiểm tra số lượng tài sản của phòng.
- Tổng số lượng đã phụ thu của một tài sản trong một phòng không được vượt quá số lượng khai báo của tài sản đó trong phòng.
- Không được phụ thu vô hạn cùng một tài sản nếu số lượng tài sản không còn.
- Tiền phụ thu tài sản = đơn giá đền bù x số lượng.

## 16. Quy định thanh toán trả phòng

- Hóa đơn cuối chỉ được xác nhận khi mọi chi tiết phòng trong phiếu đã CheckedOut hoặc NoShow.
- Lễ tân phải có ca làm đang mở để lập hóa đơn.
- Hóa đơn tạm tính có thể in POS cho khách xem trước.
- Đóng hoặc hủy panel thanh toán khi đang chờ chuyển khoản phải hủy phiên chờ để tránh tạo hóa đơn giả.
- Với PayOS, nút xác nhận thanh toán chỉ được bật khi có phản hồi thành công.
- Với tiền mặt, lễ tân xác nhận trực tiếp sau khi nhận đủ tiền.
- Sau khi thanh toán thành công, hệ thống lưu hóa đơn, cập nhật trạng thái và gửi PDF cho khách đại diện.
- Sau khi trả phòng, phòng chuyển Dirty; phòng chỉ trở lại Vacant sau thao tác hoàn thành dọn phòng.

## 17. Quy định tổng tiền hóa đơn đặt trước

- Tổng tiền phòng thực tế chỉ tính các phòng đã nhận và không bị hủy.
- Tổng tiền dịch vụ chỉ tính dịch vụ hợp lệ của các phòng được tính tiền.
- Tổng tiền phụ thu gồm phụ thu thời gian và tài sản hợp lệ.
- Tiền phạt hủy phòng là doanh thu giữ lại từ cọc của phòng bị hủy.
- Giảm giá tính trên tiền phòng và dịch vụ nếu đủ điều kiện khuyến mãi.
- Tổng doanh thu thực tế = tổng phát sinh - giảm giá.
- Tổng tiền cọc đã thu chỉ dùng để trừ cho các phòng không NoShow.
- Tiền cọc của phòng NoShow đã chuyển doanh thu nên không trừ lại.
- Tổng thanh toán cuối = doanh thu thực tế + tiền hoàn trả khách - tiền cọc được phép trừ.
- Nếu tổng thanh toán cuối âm, hệ thống đưa về 0 trong luồng thanh toán.

## 18. Quy định tổng tiền hóa đơn vãng lai

- Hóa đơn vãng lai không hiển thị tiền cọc và tiền hoàn.
- Tiền phòng thuê đêm = đơn giá đêm x số đêm.
- Tiền phòng thuê giờ = đơn giá giờ x số giờ tính tiền.
- Phụ thu trả trễ thuê giờ được cộng nếu trả muộn.
- Tổng thanh toán = tiền phòng + dịch vụ + phụ thu - giảm giá hợp lệ.

## 19. Quy định khuyến mãi

- Khuyến mãi chỉ áp dụng khi còn hiệu lực và thỏa điều kiện.
- Cơ sở tính giảm giá là tiền phòng và dịch vụ.
- Không tính giảm giá trên tiền cọc, tiền hoàn, tiền phạt hủy hoặc khoản giữ cọc NoShow.
- Hệ thống tự xác định khuyến mãi phù hợp tại thời điểm lập hóa đơn.

## 20. Quy định phiếu chi

- Lễ tân chỉ gửi yêu cầu chi tiền khi có ca đang mở.
- Số tiền yêu cầu chi phải lớn hơn 0.
- Khi gửi yêu cầu, phiếu chi ở trạng thái Pending.
- Phiếu chi Pending chưa làm tăng tiền chi ca và chưa được xem là dòng tiền ra chính thức.
- Chỉ quản lý hoặc admin duyệt hoặc từ chối phiếu chi.
- Khi duyệt, trạng thái chuyển Approved và tiền chi ca được cập nhật.
- Khi từ chối, trạng thái chuyển Rejected và không ghi nhận tiền chi.
- Phiếu chi đã duyệt hoặc từ chối không được duyệt lại bằng luồng Pending.

## 21. Quy định ca làm

- Chỉ nhân viên lễ tân có tài khoản đang hoạt động mới được phân công ca.
- Không phân công trùng nhân viên, ca và ngày làm nếu đã có phân công tương ứng.
- Không được phân công khi giờ kết thúc ca đã qua.
- Với ca qua đêm, giờ kết thúc được hiểu là ngày hôm sau nếu giờ kết thúc nhỏ hơn hoặc bằng giờ bắt đầu.
- Chuyển giao ca chỉ thay đổi nhân viên phụ trách phân công ca, không tạo ca mới.
- Không được chuyển giao cho chính nhân viên hiện tại.
- Không được chuyển giao khi giờ kết thúc ca đã qua.
- Lễ tân chỉ được bàn giao ca sau giờ kết thúc ca.
- Bàn giao ca cần OTP của lễ tân ca sau.
- Nộp két chỉ được thực hiện khi quản lý chọn phân công và nhấn nút Nộp két.

## 22. Quy định chứng từ

- Chứng từ phải giữ dữ liệu lịch sử, không phụ thuộc hoàn toàn vào tên hiện tại của danh mục.
- Dữ liệu chứng từ hiển thị bằng tiếng Việt.
- PDF hóa đơn phải dùng font hỗ trợ tiếng Việt.
- Khi lưu dữ liệu tiếng Việt vào SQL Server, chuỗi Unicode phải được truyền đúng kiểu để không bị biến thành dấu hỏi.
- Hóa đơn tạm tính, hóa đơn tổng hợp cuối, POS và PDF phải dùng cùng format cho phần đổi phòng.
- Với đặt 1 đêm có đổi phòng, hóa đơn hiển thị tiền phòng mới và ghi chú đổi phòng cũ → mới.
- Với đặt nhiều đêm có đổi phòng, hóa đơn hiển thị dòng phòng cũ trước đổi và dòng phòng mới sau đổi, gồm số đêm x đơn giá và khoảng thời gian áp dụng.

## 23. Quy định email và PDF

- Hóa đơn PDF sau thanh toán cuối gửi cho khách đại diện của phiếu đặt phòng.
- Không gửi nhầm cho khách thành viên đoàn nếu người đó không phải đại diện.
- Email yêu cầu duyệt phiếu chi gửi đến nhân viên quản lý có email.
- Email OTP bàn giao ca gửi cho lễ tân ca sau.

## 24. Quy định chat nội bộ

- Chat nội bộ hoạt động trong mạng LAN hoặc qua cấu hình peer URL.
- Có nhóm chung và các cuộc trò chuyện trực tiếp với quản lý.
- Thông báo phiếu chi phải đến đúng phía quản lý hoặc admin.
- Nếu hai máy khác mạng, chat không hoạt động nếu không có VPN, tunnel hoặc server trung gian để hai bên nhìn thấy địa chỉ của nhau.

## 25. Quy định chatbot AI

- Chatbot chỉ hướng dẫn nghiệp vụ khách sạn và cách sử dụng phần mềm LeViTiM Hotel.
- Chatbot được phép chào hỏi, trả lời xã giao cơ bản và hỏi lại để làm rõ thao tác người dùng cần.
- Chatbot phải từ chối các chủ đề ngoài phạm vi khách sạn, phần mềm, vận hành, đặt phòng, nhận phòng, trả phòng, hóa đơn, phiếu chi, ca làm và thống kê.
- Chatbot không thay đổi dữ liệu thật; chỉ hướng dẫn thao tác.
- Nếu chưa cấu hình Gemini API key, chatbot phải báo rõ cách cấu hình.

## 26. Quy định màn hình khách và QR

- Màn hình khách ở trạng thái chờ hiển thị logo khách sạn.
- Khi thanh toán chuyển khoản, màn hình khách hiển thị QR để khách quét.
- Khi thanh toán thành công, có thể hiển thị trạng thái thành công.
- Khi lễ tân hủy hoặc đóng phiên thanh toán đang chờ, QR phải được tắt.
- Không giữ QR của phiên đã hủy để tránh khách thanh toán vào payment link không còn hợp lệ.

## 27. Quy định thống kê

- Bộ lọc thống kê theo thời gian phải có quan hệ rõ ràng: tháng thuộc quý, quý thuộc năm.
- Thống kê hóa đơn, nhân viên, dịch vụ và loại phòng dùng cùng nguyên tắc thời gian nhưng không ép người dùng chọn các bộ lọc mâu thuẫn.
- Chỉ dữ liệu đã phát sinh hợp lệ mới được đưa vào thống kê doanh thu.
- Tỷ lệ lấp phòng phải lấy từ lịch sử lưu trú/hóa đơn, không chỉ lấy trạng thái phòng hiện tại.
- Luật kết hợp xu hướng tiêu dùng chỉ dùng dữ liệu phiếu đặt phòng đã có hóa đơn.
- Khi khai phá luật kết hợp, không đưa dữ liệu định danh như tên khách, số điện thoại, email, CCCD, mã hóa đơn hoặc ghi chú tự do vào item.
- Item dùng cho Apriori/FP-Growth phải là dữ liệu đã tổng hợp như loại phòng, kiểu đặt, thời lượng, nhóm khách, dịch vụ, phụ thu, thanh toán, cọc, hoàn tiền, khuyến mãi và mức doanh thu.
- Kết quả luật kết hợp được tính realtime theo khoảng thời gian và tham số phân tích, không lưu vào bảng nghiệp vụ khi chỉ phục vụ demo/phân tích.
- FP-Growth là thuật toán mặc định vì phù hợp hơn khi dữ liệu tăng; Apriori được giữ để so sánh và phục vụ giải thích học thuật.

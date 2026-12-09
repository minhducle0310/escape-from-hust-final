# Escape from HUST: thiết kế

Game platform chạy-bắn và đánh boss, lối chơi giống Cuphead, lấy bối cảnh Đại học Bách khoa Hà Nội. Viết bằng Java Swing, 1 người chơi, giao diện tiếng Việt. Khung hình logic 960×540, đồ họa pixel art dạng sprite.

## Nhân vật

Sinh viên mặc áo khoác Bách Khoa đỏ `#CD1628`, huy hiệu đỏ vàng (`#F3C309`) ở bắp tay, quần thể thao đen 2 sọc trắng. Sprite ở `assets/hero/` và các bộ ảnh trong `assets/art/`.

- 3 tim (nội tại có thể đổi). Bắn 8 hướng, giữ C để đứng khóa hướng, dash có bất tử ngắn, nhảy đôi.
- Bấm Space trên không để parry. Chạm vật màu hồng thì nảy lên, nhận 1 thẻ và có thể nhảy đôi lại.
- Ba tầng: mặt đất, tầng 2 (cao 100, nhảy một lần là tới), tầng 3 (cao 206, phải đi từ tầng 2 lên). Nhảy đơn cao khoảng 115, nhảy đôi thêm khoảng 77. Bồn cây và bàn chắn ngang. Mái, ban công và kệ là bục một chiều.
- Thanh 5 thẻ "Định lý" nạp bằng bắn trúng và parry. Mỗi vũ khí có 1 chiêu: tốn 1 thẻ cho bản thường, đủ 5 thẻ (hoặc 3 thẻ với nội tại "Học hành khoa học") cho bản mạnh.

| Vũ khí | Bắn thường | Chiêu |
|---|---|---|
| `+` Cộng | thẳng, nhanh | dấu cộng khổng lồ xuyên mục tiêu |
| `×` Nhân | tỏa 3 tia tầm ngắn | bom nổ chéo |
| `∫` Tích phân | đạn tự tìm | vùng sát thương bám mục tiêu |
| `π` | vòng ra rồi quay về | vòng tròn quay quanh người chặn đạn |

Trước khi vào màn chính, chọn 2 trong 4 vũ khí có sẵn và 1 nội tại. Dùng mũi tên để chạy và ngắm, Space để nhảy và parry, Z để bắn, Shift để lướt, C để khóa hướng, V để ngắm thẳng lên, X để dùng chiêu, Tab để đổi vũ khí và Esc để tạm dừng. Đổi phím được trong Cài đặt.

## Nội tại

| Nội tại | Hiệu ứng | Cách có |
|---|---|---|
| 1 Đêm là đủ | trúng đòn: 50% không mất máu, 25% mất 1 tim, 25% mất 2 tim | Có sẵn |
| XTTN 1.3 | 4 tim, sát thương giảm 10% | Có sẵn |
| Học hành khoa học | 6 ô thẻ, chiêu mạnh chỉ tốn 3 | Có sẵn |
| Học sinh nghèo vượt khó | 5 tim, sát thương +25%, chỉ 1 lần hồi sinh | Có sẵn |
| Năm đầu, cứ chơi đi | thêm 1 lần hồi sinh, lần thua đầu chỉ "trượt 7 tín" | Có sẵn |
| Học bá | parry được mọi loại đạn, chỉ 2 tim | thoát khỏi HUST ở mức Khó |

## Luật chung

- Mỗi màn có 3 lần hồi sinh ở bảng "Điểm danh" gần nhất, mỗi lần chết là một mức cảnh cáo. Chết lần thứ tư thì bị đuổi học.
- Chạm bảng Điểm danh lần đầu hồi 1 tim. Hạ mini-boss hay boss thì hiện bảng "Điểm tích cực", chạm vào hồi 1 tim.
- Màn 1 giấu 5 Điểm cộng. Số đã nhặt được lưu và hiển thị trong HUD và bảng điểm.
- Hai mức, mức nào boss cũng đủ phase:
  - Thường: boss và mini-boss chậm hơn 15%, nhận thêm 20% sát thương.
  - Khó: đúng như thiết kế.
- Bảng điểm sau màn chấm thang 10 theo thời gian, tim còn lại, số lần parry, số thẻ đã dùng và độ khó (Thường 1 điểm, Khó 2 điểm).

## Màn 1: Nhập môn Lập trình

Ban ngày, từ cổng Trần Đại Nghĩa qua đường phượng, khu D, thư viện Tạ Quang Bửu và hồ, dãy C, tới quảng trường C1.

- Quái: số 0 lăn, dấu "+" phi tiêu, phân số ½ (bắn vỡ thành số 1 và số 2), biến "x" nhảy cóc, tháp pháo "÷".
- Mini-boss Ma trận 3×3: 9 ô số bắn riêng từng ô.
- Boss TV CRT (1950 máu). Phase 1 Biên dịch: dòng code bay theo làn, lồng ngoặc { } khép lại (parry vật hồng để thoát), bọ BUG. Phase 2 Runtime Error: cửa sổ lỗi thành bục tạm, vòng lặp bit 0/1, cột stack overflow. Phase 3 màn hình xanh: tia quét, con trỏ chuột, phích cắm "404". Phase 4 FORMAT C: đấu trường mất điện và chớp sáng ngắn. TV ném ba phím theo vòng cung, trong đó có một phím hồng để parry. Loạt ném xen với sóng AC sát sàn và sàn nứt.

## Trận cuối và đoạn kết

Sau khi TV CRT bị hạ, nhân vật tự đi về phía cổng Parabol. GOAT rơi xuống trước mặt và nói “Em nghĩ nơi này dễ thoát thế sao”. Khi câu thoại kết thúc, game chuyển sang Phòng GOAT.

GOAT có 3600 máu và hai pha. Pha 1 có ném giấy, chuỗi sáu cú đập tay, laptop và thang máy. Pha 2 mở đầu bằng đợt né biểu tượng thích và tim rơi theo sáu làn, sau đó tiếp tục với bình luận, mưa lượt thích, tim và thang máy.

Thắng trận mở cảnh tốt nghiệp rồi hiện bảng điểm. Nếu thua GOAT, nhân vật về quê trồng rau, nuôi cá và game trở về menu sau comic.

## Giao diện

Menu chính có Chơi, Hướng dẫn, Cài đặt và Thoát. Lần đầu chọn Chơi sẽ vào hướng dẫn trong giảng đường, sau đó chọn trang bị. Những lần sau đi thẳng đến chọn trang bị. Độ khó ở Cài đặt. Có một ô lưu (`save.json`).

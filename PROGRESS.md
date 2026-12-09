# Tiến độ

Chi tiết lối chơi xem [docs/DESIGN.md](docs/DESIGN.md).

## Tuyến chơi hiện tại

- [x] Hướng dẫn, Màn 1 với boss TV CRT và GOAT chặn đường ra cổng Parabol. Trận GOAT có hai đoạn kết: tốt nghiệp khi thắng, về quê khi thua.
- [x] Nút Chơi mở thẳng hướng dẫn hoặc trang bị. Độ khó nằm trong Cài đặt.

## Màn 1

- [x] Engine 960×540, camera cuộn ngang, nền parallax ghép từ các lớp ảnh.
- [x] Map màn 1 dài 13 700, đi theo đường thật trong trường. 3 tầng bục, hố sửa đường, 3 bảng Điểm danh, 5 Điểm cộng đặt ở chỗ phải leo trèo.
- [x] Chạy, nhảy giữ phím, nhảy đôi, dash, cúi, nhảy xuống bục.
- [x] Bắn 8 hướng, khóa hướng, parry, thẻ Định lý và 4 vũ khí có sẵn để chọn trước mỗi màn.
- [x] Màn hướng dẫn trong giảng đường, có bài parry riêng. Màn 1 có 18 vật hồng xếp thành chuỗi để parry.
- [x] 5 loại quái và mini-boss Ma trận 3×3.
- [x] Boss TV CRT, 4 phase. Đòn ngoặc { } thành cái lồng khép lại, thoát ra bằng 2 vật hồng.

## Giao diện và hệ thống

- [x] Tiêu đề, menu, chọn trang bị, tạm dừng, bảng điểm, cài đặt, đổi phím.
- [x] Hiệu ứng âm thanh và 3 bản nhạc chiptune tổng hợp bằng code.
- [x] Lưu tiến độ ngay khi nhặt Điểm cộng, qua màn hay đổi cài đặt.
- [x] Cảnh cáo thay mạng: 3 lần hồi sinh, mỗi lần một tiếng chuông. Lần thứ tư là quyết định đuổi học.
- [x] Điểm danh và Điểm tích cực hồi 1 tim. Cảnh chết có hồn ma bay lên.
- [x] Nội tại "Học bá" mở sau khi thoát khỏi HUST ở mức Khó.
- [x] Truyện tranh mở đầu, cảnh tốt nghiệp và comic về quê trồng rau, nuôi cá.
- [x] Dev setting mở khóa nội tại và tăng máu để kiểm thử.
- [x] Đóng gói thành 1 file exe chạy luôn, không cần cài.

## Kiểm tra

Bot tự chơi và bài kiểm tra menu nằm trong `tests/`, chạy bằng `.\tools\run-tests.ps1`.

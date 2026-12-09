# Escape from HUST

Game chạy-bắn và đánh boss lấy bối cảnh Đại học Bách khoa Hà Nội. Người chơi dùng vũ khí toán học để vượt qua màn **Nhập môn Lập trình**, hạ boss TV CRT và chạy về phía cổng Parabol. GOAT chặn đường và kéo người chơi vào trận cuối. Nút **Chơi** mở bài hướng dẫn ở lần đầu, sau đó đưa người chơi đến màn trang bị. Độ khó nằm trong **Cài đặt**.

## Cách chạy game

Yêu cầu **JDK 17 trở lên**. Chạy lệnh trong thư mục gốc của dự án (thư mục chứa `src` và `assets`).

**Windows (PowerShell):**

```powershell
javac -encoding UTF-8 -d out (Get-ChildItem src -Recurse -Filter *.java).FullName
java -cp out Main
```

**macOS / Linux:**

```bash
javac -encoding UTF-8 -d out $(find src -name "*.java")
java -cp out Main
```

### Mở bằng IDE

Mở đúng thư mục gốc của dự án (nếu giải nén file zip từ GitHub mà có thư mục lồng nhau thì mở thư mục bên trong):

- **VS Code:** cài *Extension Pack for Java*, mở thư mục và bấm **Run** trên cấu hình `"Escape from HUST"`.
- **IntelliJ IDEA:** chọn **Open** thư mục, chọn JDK 17+ khi được hỏi và chạy cấu hình `"Escape from HUST"`.

## Tài nguyên truyện

Game phát các đoạn truyện từ `assets/art/story/`. Các lớp ảnh dùng để chỉnh sửa truyện và cảnh tốt nghiệp nằm trong `tools/art-source/` và chỉ dùng khi biên tập.

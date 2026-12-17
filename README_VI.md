# Candy Master AI – bộ mã nguồn thử nghiệm 0.1

## Bản này làm được gì?
- Vivo xin quyền chia sẻ màn hình Android bằng MediaProjection.
- Vivo phát hình ảnh dạng MJPEG qua HTTP trong cùng mạng Wi-Fi.
- iPhone mở Safari tới địa chỉ IP mà ứng dụng Vivo hiển thị để xem trực tiếp.

**Chưa có AI nhận diện kẹo, chưa tính nước đi và chưa điều khiển game.** Đây là bước kiểm tra đường truyền trước.

## Tạo APK chỉ bằng hai điện thoại
1. Mở https://github.com trên iPhone hoặc Vivo, đăng nhập/tạo tài khoản.
2. Tạo repository mới tên `CandyMasterAI`.
3. Tải toàn bộ file trong ZIP này lên repository, giữ nguyên cấu trúc thư mục.
4. Mở tab **Actions** → workflow **Build Candy Stream APK** → **Run workflow**.
5. Chờ chạy xong. Mở lần chạy thành công → **Artifacts** → tải `CandyStream-debug-apk`.
6. Trên Vivo, giải nén artifact và mở `app-debug.apk`.
7. Nếu Android hỏi, cho phép trình duyệt/tệp cài ứng dụng không rõ nguồn gốc. Chỉ cài APK do repository của bạn tạo ra.

## Thử truyền màn hình
1. Kết nối Vivo và iPhone vào cùng một Wi-Fi.
2. Mở Candy Stream trên Vivo.
3. Bấm **BẮT ĐẦU CHIA SẺ MÀN HÌNH**, chấp thuận hộp thoại hệ thống.
4. Địa chỉ nội bộ sẽ hiện trong ứng dụng, dạng `http://192.168.x.x:8080`.
5. Nhập địa chỉ đó vào Safari trên iPhone.
6. Nếu màn hình Vivo xuất hiện và cập nhật liên tục, bước truyền hình ảnh đã hoạt động.
7. Dừng chia sẻ bằng nút trong Candy Stream.

## Lưu ý
- Chỉ dùng trên Wi-Fi riêng đáng tin cậy. Bản thử nghiệm chưa có xác thực/mã hóa.
- Không dùng Wi-Fi công cộng.
- Một số router bật AP/client isolation sẽ chặn hai thiết bị liên lạc.
- Android yêu cầu người dùng cấp quyền MediaProjection mỗi phiên chia sẻ.
- Chưa đo độ trễ thực tế; MJPEG là lựa chọn dễ thử nghiệm, chưa tối ưu băng thông như WebRTC.
- Nếu trang không mở, kiểm tra hai máy cùng Wi-Fi, địa chỉ IP, và thử tắt VPN trên hai máy.
- Không cài APK lấy từ người lạ.

## Cấu trúc
- `android/`: dự án Android.
- `.github/workflows/android-build.yml`: GitHub Actions build APK trên máy chủ cloud.

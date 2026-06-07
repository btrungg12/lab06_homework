# AndroidDocumentFilter

Ứng dụng Android cho bài tập khử bóng trên ảnh trang sách/tài liệu.

## Chức năng

- Chọn ảnh từ thư viện bằng bộ chọn ảnh hệ thống.
- Hiển thị ảnh gốc và ảnh sau khi xử lý.
- Khử bóng bằng xử lý ảnh thuần Kotlin trên `Bitmap`, không cần cài OpenCV.
- Lưu ảnh kết quả vào `Pictures/AndroidDocumentFilter`.

## Screenshot

![AndroidDocumentFilter screenshot](screenshots/app_screenshot.png)

## Ý tưởng thuật toán

1. Đọc ảnh và giới hạn kích thước tối đa để tránh tốn bộ nhớ.
2. Tính độ sáng của từng pixel.
3. Dùng box blur bán kính lớn để ước lượng nền/ánh sáng cục bộ của trang giấy.
4. Chuẩn hóa từng kênh màu theo nền cục bộ để vùng bóng được nâng sáng.
5. Tăng tương phản nhẹ để chữ và đường kẻ vẫn rõ sau khi làm sáng.

## Chạy project

Mở thư mục này bằng Android Studio, chờ Gradle sync, sau đó chạy app trên máy ảo hoặc điện thoại Android.

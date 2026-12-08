# 日本語 Reader

Ứng dụng desktop-local để đọc PDF, tra từ Nhật bằng Jisho, lưu thư viện, ôn flashcard và xuất Excel.

## Yêu cầu
- JDK 21 trở lên
- Windows 10/11
- Kết nối Internet lần build đầu (tải Gradle và dependency); khi tra từ cần truy cập được jisho.org

## Chạy
Mở terminal trong thư mục project và chạy:

```bat
gradlew.bat bootRun
```

Sau đó mở http://127.0.0.1:8080 . Dừng máy chủ bằng Ctrl+C.

## Build jar

```bat
gradlew.bat bootJar
```

File chạy được tạo tại `build\libs\nihongo-reader-1.0.0.jar`. Khởi động bằng `java -jar build\libs\nihongo-reader-1.0.0.jar`.

## Cấu trúc
- `src/main/resources/static/index.html`: giao diện hiện tại (giữ nguyên bố cục/màu sắc), PDF viewer, lưu thư viện và flashcard chạy trong trình duyệt.
- `src/main/java/vn/nihongo/reader/JishoController.java`: backend gọi Jisho để tra từ và Tatoeba để tự điền câu tiếng Nhật kèm bản dịch tiếng Anh. Kết quả được cache; giao diện dùng endpoint cùng origin để tránh lỗi CORS từ browser.
- `build.gradle`: cấu hình Java 21 và Spring Boot.

PDF và từ đã lưu vẫn ở trình duyệt; backend chỉ làm proxy tra cứu Jisho, không tải tài liệu lên server.


PDF text selection coordinates are mapped from the embedded viewer iframe into the main window before positioning the lookup popup.

## Deploy to Render
1. Push this project to a GitHub repository.
2. In Render, choose **New → Blueprint**, connect that repository, and apply `render.yaml`.
3. Render builds the Docker image and publishes the service URL shown in its dashboard.

The included free plan may sleep after 15 minutes without requests and take about a minute to wake. PDF files and saved vocabulary remain in each user's browser; the server handles dictionary and example lookups.
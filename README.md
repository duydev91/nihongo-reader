# 日本語 Reader

Ứng dụng đọc PDF, tra từ Nhật bằng Jisho, lưu thư viện, ôn flashcard và xuất Excel. Cần đăng ký/đăng nhập để lưu từ; mỗi tài khoản có thư viện riêng được đồng bộ lên Firebase Firestore.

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
- `src/main/resources/static/index.html`: giao diện PDF, Firebase Auth, thư viện và flashcard.
- `src/main/java/vn/nihongo/reader/JishoController.java`: backend gọi Jisho và Tatoeba.
- `src/main/java/vn/nihongo/reader/LibraryController.java`: lưu thư viện vào `users/{uid}/words` trong Firestore.
- `src/main/java/vn/nihongo/reader/FirebaseTokenFilter.java`: xác thực Firebase ID token qua Spring Security trước khi truy cập thư viện.
- `build.gradle`: cấu hình Java 21 và Spring Boot.

PDF vẫn chỉ nằm trên thiết bị người dùng. Thư viện chỉ hiển thị và lưu cho tài khoản đang đăng nhập; danh sách tải từ Firestore và bộ nhớ cục bộ được tách theo UID của từng tài khoản.


PDF text selection coordinates are mapped from the embedded viewer iframe into the main window before positioning the lookup popup.

## Deploy to Render
1. Push this project to a GitHub repository.
2. In Render, choose **New → Blueprint**, connect that repository, and apply `render.yaml`.
3. Render builds the Docker image and publishes the service URL shown in its dashboard.

The included free plan may sleep after 15 minutes without requests and take about a minute to wake.

## Cấu hình Firebase Auth và Firestore
1. Tạo Firebase project, đăng ký ứng dụng Web, bật **Authentication → Sign-in method → Email/Password**, và tạo Firestore database.
2. Trong Firebase Project settings → General, lấy Web app config. Đặt các biến môi trường sau cho app (cục bộ hoặc Render):
   - `FIREBASE_API_KEY`
   - `FIREBASE_AUTH_DOMAIN`
   - `FIREBASE_PROJECT_ID`
   - `FIREBASE_APP_ID`
3. Tạo service-account key trong Firebase Project settings → Service accounts. Đặt toàn bộ nội dung JSON vào biến bí mật `FIREBASE_SERVICE_ACCOUNT_JSON`. Không commit file/key này vào Git.
4. Khởi động lại/redeploy app. `/api/auth/config` báo cấu hình Web và Admin; thư viện yêu cầu cả hai. Spring Security xác thực Firebase ID token, rồi server chỉ đọc/ghi dưới UID trong token.

Không cần tạo Firestore collection thủ công; ứng dụng tự tạo `users/{uid}/words` khi người dùng lưu từ đầu tiên. Trước khi phát hành, nên giới hạn API key theo website và bật thông báo ngân sách trong Google Cloud.


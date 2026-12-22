# Mobile Data Guard

Ứng dụng Android (Kotlin + Jetpack Compose + Material 3) giúp theo dõi lưu lượng internet di động (4G/5G) & Wi-Fi hàng ngày, xem biểu đồ 7 ngày gần nhất, hỗ trợ nhận diện Dual-SIM và gửi thông báo cảnh báo khi sắp chạm hoặc vượt giới hạn ngày.

## Tính năng chính

- **Đo dung lượng 4G/5G & Wi-Fi theo ngày**: Sử dụng `NetworkStatsManager` để đo chính xác lượng dữ liệu tải xuống (Rx), tải lên (Tx) và tổng dung lượng trong ngày.
- **Cảnh báo thông minh chạy nền**:
  - Đặt giới hạn hàng ngày linh hoạt (preset `512 MB` – `5 GB` hoặc nhập số MB tùy chỉnh).
  - Ngưỡng cảnh báo sớm tùy chỉnh (`50%` – `95%`, mặc định `80%`) và cảnh báo khẩn khi đạt `100%`.
  - Chạy nền định kỳ mỗi 15 phút bằng `WorkManager`, tự động khôi phục lịch sau khi khởi động lại thiết bị (`BootReceiver`), không lặp thông báo spam trong cùng một ngày.
- **Biểu đồ lịch sử 7 ngày**:
  - Lọc theo **4G/5G**, **Wi-Fi**, hoặc **So sánh cả hai**.
  - Đường tham chiếu giới hạn hàng ngày, đổi màu thanh cột theo mức cảnh báo, chạm từng ngày để xem chi tiết tải lên/tải xuống.
- **Hỗ trợ Dual-SIM**:
  - Hiển thị danh sách SIM hoạt động qua `SubscriptionManager` và đánh dấu SIM data mặc định.
  - Tự động tương thích với cơ chế bảo mật của Android 10+ (fallback về tổng lưu lượng di động khi hệ điều hành giới hạn `subscriberId` đối với ứng dụng bên thứ ba).

## Yêu cầu môi trường

- Android Studio Ladybug / Meerkat trở lên
- JDK 17+
- Android SDK 35 (`minSdk = 26`, `targetSdk = 35`)

## Cấu trúc dự án

```text
app/src/main/java/com/dataguard/app/
├── domain/          # Model, AlertEvaluator, ByteFormatter, DateWindowCalculator
├── data/            # NetworkUsageRepository (NetworkStatsManager + Dual-SIM), DataStore, PermissionHelper
├── notification/    # UsageNotificationHelper (NotificationChannel Warning & Critical)
├── worker/          # DataUsageCheckWorker, MonitoringScheduler, BootReceiver
└── ui/              # Theme, MainViewModel, DashboardScreen, HistoryScreen, SettingsScreen, Charts
```

## Build & Kiểm thử

```bash
./gradlew testDebugUnitTest
./gradlew assembleDebug
```

## Quyền Android sử dụng

- `PACKAGE_USAGE_STATS` (Usage Access): Bắt buộc để đọc thống kê dung lượng mạng từ hệ thống.
- `POST_NOTIFICATIONS` (Android 13+): Gửi thông báo cảnh báo khi chạm/vượt ngưỡng.
- `READ_PHONE_STATE` (tùy chọn): Hiển thị tên nhà mạng và khe SIM cho chế độ Dual-SIM.
- `ACCESS_NETWORK_STATE` & `RECEIVE_BOOT_COMPLETED`: Nhận diện mạng hiện tại và khôi phục lịch kiểm tra sau khi khởi động lại máy.

# 🚀 BoostMyFone

**[Tiếng Việt](#-tiếng-việt) · [English](#-english)**

Công cụ tối ưu điện thoại Android: giải phóng RAM, dọn file rác, tìm file lớn, quản lý ứng dụng.
An Android phone optimizer: free up RAM, clean junk files, find large files, manage apps.

📥 **Tải APK / Download APK:** [Releases](../../releases/latest)

---

## 🇻🇳 Tiếng Việt

### Tính năng

| | Tính năng | Mô tả |
|---|---|---|
| ⚡ | **Tối ưu một chạm** | Đóng ứng dụng chạy nền để giải phóng RAM và xoá file rác an toàn chỉ với một nút bấm. |
| 🧠 | **Tăng tốc RAM** | Yêu cầu hệ thống đóng các tiến trình nền đang lưu đệm của mọi ứng dụng, hiển thị dung lượng RAM được giải phóng. |
| 🗑️ | **Dọn file rác** | Quét và xoá: cache ứng dụng, file tạm (`.tmp`, `.bak`, tải dở), file log, cache ảnh thu nhỏ (`.thumbnails`), file APK thừa, thư mục trống. |
| 🧹 | **Xoá cache mọi ứng dụng** | (Android 11+) Dùng hộp thoại chính thức của Android để xoá cache của **tất cả** ứng dụng cùng lúc, không mất dữ liệu. |
| 📦 | **Tìm file lớn** | Liệt kê file > 50 MB (video, file nén, tải xuống) để bạn chọn và xoá. |
| 📱 | **Quản lý ứng dụng** | Sắp xếp ứng dụng theo dung lượng, cache, mức độ ít dùng; gỡ cài đặt hoặc mở Thông tin ứng dụng nhanh. |
| 🛠️ | **Công cụ & mẹo** | Lối tắt tới Tùy chọn nhà phát triển (giảm hiệu ứng), tối ưu pin, quản lý bộ nhớ, cùng các mẹo tăng tốc. |
| 🌐 | **Song ngữ** | Giao diện tự động theo ngôn ngữ máy: Tiếng Việt hoặc English. |

### Cài đặt

1. Vào trang [Releases](../../releases/latest) và tải file `BoostMyFone-v*.apk`.
2. Mở file APK trên điện thoại. Nếu được hỏi, cho phép **"Cài đặt ứng dụng không rõ nguồn gốc"**.
3. Mở BoostMyFone và cấp quyền khi được yêu cầu:
   - **Quyền truy cập mọi tệp** – để quét và dọn file rác, file lớn.
   - **Quyền truy cập dữ liệu sử dụng** – để xem dung lượng ứng dụng và ứng dụng ít dùng.

Yêu cầu: **Android 8.0 (API 26)** trở lên.

### Lưu ý thật lòng

- Android hiện đại **tự quản lý RAM** rất tốt. "Giải phóng RAM" chỉ đóng các tiến trình nền đã lưu đệm; ứng dụng sẽ mở lại chậm hơn một chút lần sau. Hiệu quả rõ nhất trên máy RAM thấp hoặc khi máy báo "bộ nhớ thấp".
- Từ Android 11, ứng dụng bên thứ ba **không thể** tự đọc cache riêng của ứng dụng khác. BoostMyFone dùng hộp thoại hệ thống "Xoá cache của tất cả ứng dụng" để làm việc này một cách chính thức.
- Những thứ giúp máy nhanh hơn **thật sự**: giữ trống ≥ 15–20% bộ nhớ, gỡ ứng dụng không dùng, giảm hiệu ứng xuống 0.5x, khởi động lại máy định kỳ.
- File APK và file lớn **luôn cần xác nhận** trước khi xoá. Thư mục chuẩn (DCIM, Download, …) và thư mục `Android/` không bao giờ bị xoá.

### Tự build

```bash
# Cần JDK 17+ và Android SDK (platform 35)
./gradlew assembleDebug        # APK debug: app/build/outputs/apk/debug/
./gradlew assembleRelease      # APK release (cần keystore.properties, xem bên dưới)
```

Để ký bản release, tạo file `keystore.properties` ở thư mục gốc (file này **không** được commit):

```properties
storeFile=release-keys/boostmyfone-release.jks
storePassword=...
keyAlias=boostmyfone
keyPassword=...
```

Nếu không có file này, bản release sẽ được ký bằng khoá debug.

---

## 🇬🇧 English

### Features

| | Feature | Description |
|---|---|---|
| ⚡ | **One-tap optimize** | Closes background apps to free RAM and removes safe junk files with a single button. |
| 🧠 | **RAM booster** | Asks the system to stop cached background processes of every app and shows how much RAM was freed. |
| 🗑️ | **Junk cleaner** | Scans and removes app cache, temporary files (`.tmp`, `.bak`, partial downloads), log files, thumbnail caches (`.thumbnails`), leftover APKs and empty folders. |
| 🧹 | **Clear all app caches** | (Android 11+) Uses Android's official system dialog to clear the cache of **all** apps at once, with no data loss. |
| 📦 | **Large file finder** | Lists files over 50 MB (videos, archives, downloads) so you can review and delete them. |
| 📱 | **App manager** | Sort apps by size, cache or how long they have been unused; uninstall or open App info quickly. |
| 🛠️ | **Tools & tips** | Shortcuts to Developer options (animation scale), battery optimization, storage settings, plus speed-up tips. |
| 🌐 | **Bilingual** | UI follows the device language: Vietnamese or English. |

### Install

1. Open the [Releases](../../releases/latest) page and download `BoostMyFone-v*.apk`.
2. Open the APK on your phone. If prompted, allow **"Install unknown apps"**.
3. Launch BoostMyFone and grant the permissions it asks for:
   - **All files access** – to scan and clean junk and large files.
   - **Usage access** – to show app sizes and find unused apps.

Requires **Android 8.0 (API 26)** or newer.

### Honest notes

- Modern Android **manages RAM well on its own**. "Freeing RAM" stops cached background processes; those apps will start a little slower next time. It helps most on low-RAM phones or when the system reports low memory.
- Since Android 11, third-party apps **cannot** read other apps' private caches. BoostMyFone uses the system "Clear cache of all apps" dialog to do this the official way.
- What **really** makes a phone faster: keep ≥ 15–20 % storage free, uninstall unused apps, set animations to 0.5x, restart regularly.
- APK files and large files **always need confirmation** before deletion. Standard folders (DCIM, Download, …) and the `Android/` folder are never deleted.

### Build from source

```bash
# Requires JDK 17+ and the Android SDK (platform 35)
./gradlew assembleDebug        # debug APK: app/build/outputs/apk/debug/
./gradlew assembleRelease      # release APK (needs keystore.properties, see below)
```

To sign a release build, create `keystore.properties` in the project root (it is **not** committed):

```properties
storeFile=release-keys/boostmyfone-release.jks
storePassword=...
keyAlias=boostmyfone
keyPassword=...
```

Without it, the release build is signed with the debug key.

### Tech stack

Kotlin · Jetpack Compose · Material 3 · minSdk 26 · targetSdk 35

### Project structure

```
app/src/main/java/com/boostmyfone/app/
├── MainActivity.kt          # Navigation (Home / Clean / Apps / Tools)
├── MainViewModel.kt         # UI state & actions
├── core/
│   ├── SystemTools.kt       # RAM, storage, permissions, RAM boost
│   ├── JunkScanner.kt       # Junk & large-file scanning and deletion
│   └── AppScanner.kt        # Installed apps, sizes, last-used time
└── ui/                      # Compose screens & components
```

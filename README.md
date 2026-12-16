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
| 📱 | **Quản lý ứng dụng** | Xem ngày dùng cuối; sắp xếp theo ngày dùng cuối, dung lượng, cache, ngày cài, tên; chọn nhanh ứng dụng không dùng 30+/60+ ngày; gỡ, vô hiệu hoá, buộc dừng, xoá cache hàng loạt. |
| 🛠️ | **Công cụ & mẹo** | Lối tắt tới Tùy chọn nhà phát triển (giảm hiệu ứng), tối ưu pin, quản lý bộ nhớ, cùng các mẹo tăng tốc. |
| 🔓 | **Chế độ Shizuku** | Không cần root. Bật buộc dừng ứng dụng, vô hiệu hoá ứng dụng, xoá cache từng ứng dụng, dọn `Android/data`, xoá dữ liệu trình duyệt. |
| 🌐 | **Dọn trình duyệt** | Chrome, Cốc Cốc, Samsung Internet, Firefox, Edge…: xoá cache, hướng dẫn xoá lịch sử theo khoảng thời gian, xoá toàn bộ dữ liệu. |
| 📥 | **File cài đặt** | Liệt kê APK/XAPK/APKS kèm ngày tải, dung lượng, đánh dấu "Đã cài"; chọn nhiều để xoá. |
| 🌐 | **Song ngữ** | Giao diện tự động theo ngôn ngữ máy: Tiếng Việt hoặc English. |

### Cài đặt

1. Vào trang [Releases](../../releases/latest) và tải file `BoostMyFone-v*.apk`.
2. Mở file APK trên điện thoại. Nếu được hỏi, cho phép **"Cài đặt ứng dụng không rõ nguồn gốc"**.
3. Mở BoostMyFone và cấp quyền khi được yêu cầu:
   - **Quyền truy cập mọi tệp** – để quét và dọn file rác, file lớn.
   - **Quyền truy cập dữ liệu sử dụng** – để xem dung lượng ứng dụng và ứng dụng ít dùng.

Yêu cầu: **Android 8.0 (API 26)** trở lên.

### 🔓 Chế độ Shizuku (khuyên dùng)

Android không cho ứng dụng thường dừng, vô hiệu hoá hay xoá cache của ứng dụng khác. [Shizuku](https://shizuku.rikka.app/) (miễn phí, **không cần root**) cấp quyền cấp ADB để BoostMyFone làm được việc đó thật sự.

1. Cài Shizuku từ Google Play.
2. Bật **Tùy chọn nhà phát triển**: Cài đặt › Thông tin điện thoại › chạm "Số hiệu bản tạo" 7 lần.
3. Tùy chọn nhà phát triển › bật **Gỡ lỗi không dây**.
4. Mở Shizuku › **Khởi động qua Gỡ lỗi không dây** › Ghép nối bằng mã.
5. Mở BoostMyFone › bấm **Cấp quyền** trên thẻ Shizuku.

Sau mỗi lần khởi động lại máy, mở Shizuku và bấm Khởi động lại.

| Tính năng | Không Shizuku | Có Shizuku |
|---|---|---|
| Giải phóng RAM | Nhẹ (chỉ tiến trình nền đã lưu đệm) | Mạnh (buộc dừng ứng dụng, chừa app gắn ⭐) |
| Xoá cache mọi ứng dụng | Hộp thoại hệ thống (Android 11+) | Tức thì |
| Xoá cache từng ứng dụng | Mở Thông tin ứng dụng | Tự động (Android 14+) |
| Vô hiệu hoá / buộc dừng | Mở Thông tin ứng dụng lần lượt | Tự động, hàng loạt |
| Dọn `Android/data` (Zalo, TikTok…) | Không được (Android 11+) | Được |
| Xoá toàn bộ dữ liệu trình duyệt | Mở Thông tin ứng dụng | Một chạm |
| Xoá lịch sử Chrome cũ hơn N ngày | Không được | Không được (cần root) – dùng tuỳ chọn khoảng thời gian trong Chrome |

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

### Phát hành bản mới (Release tự động)

Workflow `.github/workflows/release.yml` tự build APK đã ký và tạo GitHub Release khi đẩy tag `v*`. Cần thêm 4 secrets một lần (Settings › Secrets and variables › Actions): `BMF_KEYSTORE_BASE64`, `BMF_STORE_PASSWORD`, `BMF_KEY_ALIAS`, `BMF_KEY_PASSWORD`.

```bash
git tag v1.2.0 && git push origin v1.2.0
# hoặc / or: GitHub › Actions › Release APK › Run workflow › tag = v1.2.0
```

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
| 📱 | **App manager** | Shows last-used date; sort by last used, size, cache, install date or name; quick-select apps unused for 30+/60+ days; batch uninstall, disable, force stop, clear cache. |
| 🛠️ | **Tools & tips** | Shortcuts to Developer options (animation scale), battery optimization, storage settings, plus speed-up tips. |
| 🔓 | **Shizuku mode** | No root needed. Enables force stop, disabling apps, per-app cache clearing, `Android/data` cleaning and browser data wiping. |
| 🌐 | **Browser cleaning** | Chrome, Cốc Cốc, Samsung Internet, Firefox, Edge…: clear cache, guided history deletion by time range, wipe all data. |
| 📥 | **Installer files** | Lists APK/XAPK/APKS with download date, size and an "Installed" badge; multi-select delete. |
| 🌐 | **Bilingual** | UI follows the device language: Vietnamese or English. |

### Install

1. Open the [Releases](../../releases/latest) page and download `BoostMyFone-v*.apk`.
2. Open the APK on your phone. If prompted, allow **"Install unknown apps"**.
3. Launch BoostMyFone and grant the permissions it asks for:
   - **All files access** – to scan and clean junk and large files.
   - **Usage access** – to show app sizes and find unused apps.

Requires **Android 8.0 (API 26)** or newer.

### 🔓 Shizuku mode (recommended)

Android does not allow normal apps to stop, disable or clean the cache of other apps. [Shizuku](https://shizuku.rikka.app/) (free, **no root**) grants ADB-level access so BoostMyFone can really do it.

1. Install Shizuku from Google Play.
2. Enable **Developer options**: Settings › About phone › tap "Build number" 7 times.
3. Developer options › turn on **Wireless debugging**.
4. Open Shizuku › **Start via Wireless debugging** › pair with the code.
5. Open BoostMyFone › tap **Grant** on the Shizuku card.

After every reboot, open Shizuku and tap Start again.

| Feature | Without Shizuku | With Shizuku |
|---|---|---|
| Free RAM | Mild (cached background processes only) | Strong (force-stops apps, keeps ⭐ starred) |
| Clear cache of all apps | System dialog (Android 11+) | Instant |
| Clear cache of one app | Opens App info | Automatic (Android 14+) |
| Disable / force stop | Opens App info one by one | Automatic, in batch |
| Clean `Android/data` (Zalo, TikTok…) | Not possible (Android 11+) | Yes |
| Wipe all browser data | Opens App info | One tap |
| Delete Chrome history older than N days | Not possible | Not possible (needs root) – use Chrome's time ranges |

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

### Publishing a release (automated)

`.github/workflows/release.yml` builds a signed APK and publishes a GitHub Release when a `v*` tag is pushed. Add 4 repository secrets once (Settings › Secrets and variables › Actions): `BMF_KEYSTORE_BASE64`, `BMF_STORE_PASSWORD`, `BMF_KEY_ALIAS`, `BMF_KEY_PASSWORD`. Release notes are read from `docs/release-notes/<tag>.md`.

```bash
git tag v1.2.0 && git push origin v1.2.0
# hoặc / or: GitHub › Actions › Release APK › Run workflow › tag = v1.2.0
```

### Tech stack

Kotlin · Jetpack Compose · Material 3 · Shizuku API · minSdk 26 · targetSdk 35

### Project structure

```
app/src/main/java/com/boostmyfone/app/
├── MainActivity.kt          # Navigation (Home / Clean / Apps / Tools)
├── MainViewModel.kt         # UI state & actions
├── core/
│   ├── SystemTools.kt       # RAM, storage, permissions, RAM boost
│   ├── Shell.kt             # Shizuku shell commands (force-stop, disable, caches…)
│   ├── Prefs.kt             # Keep-running list
│   ├── JunkScanner.kt       # Junk & large-file scanning and deletion
│   └── AppScanner.kt        # Installed apps, sizes, last-used time, browsers
└── ui/                      # Compose screens & components
```

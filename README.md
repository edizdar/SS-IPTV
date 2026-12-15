<p align="center">
  <img src="docs/logo.svg" alt="SS IPTV Logo" width="110" height="110" />
</p>

<h1 align="center">SS IPTV (Modern Android TV & Mobile)</h1>

<p align="center">
  <strong>Sürüm / Version:</strong> <code>v1.0.0</code> &nbsp;|&nbsp;
  <strong>Lisans / License:</strong> MIT &nbsp;|&nbsp;
  <a href="https://github.com/edizdar/SS-IPTV/releases/latest"><strong>İndir / Download APK</strong></a>
</p>

<p align="center">
  <img src="docs/preview-tv.svg" alt="SS IPTV Preview" width="720" />
</p>

---

## Türkçe (TR)

Orijinal `SS_IPTV_v1.0.apk` (Android 5.0 / API 21, 32-bit) mimarisi ve web/JavaScript köprü protokolü korunarak modern Android ve Android TV cihazlar için güncellenmiş iki farklı sürüm tek depoda sunulur:

| Sürüm | Paket Adı | Oynatıcı Motoru | Boyut | Kullanım Amacı |
| :--- | :--- | :--- | :--- | :--- |
| **Hybrid** | `tr.dizdar.ssiptv` | **Media3 ExoPlayer 1.5.1 + LibVLC 3.6.0** | ~47 MB | Tüm modern ve eski kodekler (AC-3, E-AC-3, DTS, MP2, MPEG-2, FLV, UDP) |
| **Lite** | `tr.dizdar.ssiptv.lite` | **Media3 ExoPlayer 1.5.1** | ~7 MB | Yalnızca güncel yayınlar (HLS, DASH, RTSP, H.264/H.265/AAC), hafif APK |

### Öne Çıkan Özellikler
- **Orijinal SS IPTV Arayüzü & Çoklu Dil:** `https://app.ss-iptv.com/tv.js` (yedek `http://`) üzerinden tüm resmi SS IPTV dilleri ve özellikleri eksiksiz çalışır.
- **Modern Android Uyumluluğu:** `minSdk 21` – `targetSdk 35` (Android 5–15+). Hybrid sürüm `arm64-v8a` ve `armeabi-v7a` mimarilerini içerir.
- **Otomatik Yedeklemeli Hibrit Oynatıcı:** Hybrid sürümde yayın önce Media3 ExoPlayer ile açılır; çözücü hatası oluşursa otomatik olarak LibVLC'ye geçer.
- **Kararlı Cihaz Eşleştirme:** Android 10+ MAC kısıtlamalarına takılmayan kalıcı cihaz kimliği (`DeviceInfoProvider`).
- **TV Kumandası & Dokunmatik Uyumu:** `Menu`, `Info`, `Settings`, `Guide` tuşu veya sağ üst ayar simgesiyle yerel menü (`TR` / `EN` menü dili, motor seçimi, önbellek temizleme, güncelleme kontrolü).

### Kurulum ve Kullanım Adımları
1. [GitHub Releases](https://github.com/edizdar/SS-IPTV/releases/latest) sayfasından ihtiyacınıza göre **Hybrid** (`SS-IPTV-Hybrid-v1.0.0-debug.apk`) veya **Lite** (`SS-IPTV-Lite-v1.0.0-debug.apk`) dosyasını indirin.
2. Android TV veya telefon/tablet cihazınızda **"Bilinmeyen Kaynaklar"** kurulumuna izin verip APK'yı yükleyin (iki sürüm farklı paket adına sahip olduğu için yan yana kurulabilir).
3. Uygulamayı açtığınızda SS IPTV'nin kendi arayüzü ve eşleştirme kodu ekrana gelir.
4. Yerel ayarlar menüsünü açmak için TV kumandasında `Menu` / `Info` / `Settings` tuşuna basın veya dokunmatik ekranda sağ üstteki dişli simgesine dokunun.

### Kaynaktan Derleme
```powershell
cd D:\Projeler\Projeler\SS-IPTV
.\gradlew.bat testHybridDebugUnitTest testLiteDebugUnitTest assembleHybridDebug assembleLiteDebug
```
Çıktı APK'lar:
- `app/build/outputs/apk/hybrid/debug/SS-IPTV-Hybrid-v1.0.0-debug.apk`
- `app/build/outputs/apk/lite/debug/SS-IPTV-Lite-v1.0.0-debug.apk`

---

## English (EN)

Modernized Android TV & Mobile builds preserving the original `SS_IPTV_v1.0.apk` web/JavaScript bridge protocol, offered in two editions in a single repository:

| Edition | Package Name | Player Engine | Size | Best For |
| :--- | :--- | :--- | :--- | :--- |
| **Hybrid** | `tr.dizdar.ssiptv` | **Media3 ExoPlayer 1.5.1 + LibVLC 3.6.0** | ~47 MB | Full legacy + modern codec support (AC-3, E-AC-3, DTS, MP2, MPEG-2, FLV, UDP) |
| **Lite** | `tr.dizdar.ssiptv.lite` | **Media3 ExoPlayer 1.5.1** | ~7 MB | Modern streams only (HLS, DASH, RTSP, H.264/H.265/AAC), lightweight APK |

### Key Features
- **Original SS IPTV UI & Multi-Language Support:** Loads `https://app.ss-iptv.com/tv.js` (with `http://` fallback), keeping all native SS IPTV languages and features intact.
- **Modern Android Compatibility:** `minSdk 21` – `targetSdk 35` (Android 5–15+). Hybrid bundles both `arm64-v8a` (64-bit) and `armeabi-v7a` (32-bit) native libraries.
- **Auto-Fallback Hybrid Playback:** Hybrid starts playback on Media3 ExoPlayer and automatically falls back to LibVLC on codec/stream errors.
- **Stable Device Pairing:** Persistent device identifier (`DeviceInfoProvider`) compatible with Android 10+ MAC restrictions.
- **TV Remote & Touch Support:** Open the native tools/about dialog (`TR` / `EN` menu language, engine selector, cache clear, update checker) via `Menu` / `Info` / `Settings` / `Guide` key or the top-right gear icon.

### Installation & Usage Guide
1. Download either **Hybrid** (`SS-IPTV-Hybrid-v1.0.0-debug.apk`) or **Lite** (`SS-IPTV-Lite-v1.0.0-debug.apk`) from [GitHub Releases](https://github.com/edizdar/SS-IPTV/releases/latest).
2. Enable **Install unknown apps** on your Android TV or mobile device and install the APK (both editions use distinct package IDs and can be installed side by side).
3. Launch the app to load the SS IPTV interface and your device pairing code.
4. Press `Menu` / `Info` / `Settings` on your TV remote or tap the top-right gear icon to open the native tools menu.

### Build from Source
```powershell
cd D:\Projeler\Projeler\SS-IPTV
.\gradlew.bat testHybridDebugUnitTest testLiteDebugUnitTest assembleHybridDebug assembleLiteDebug
```
Output APKs:
- `app/build/outputs/apk/hybrid/debug/SS-IPTV-Hybrid-v1.0.0-debug.apk`
- `app/build/outputs/apk/lite/debug/SS-IPTV-Lite-v1.0.0-debug.apk`

---

## Geliştirici / Developer
**Erol Dizdar** — [https://www.eroldizdar.tr](https://www.eroldizdar.tr)

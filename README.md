<p align="center">
  <img src="docs/logo.png" alt="SS IPTV Logo" width="110" height="110" />
</p>

<h1 align="center">SS IPTV (Modern Android TV & Mobile)</h1>

<p align="center">
  <strong>Sürüm / Version:</strong> <code>v1.1.0</code> &nbsp;|&nbsp;
  <strong>Lisans / License:</strong> <a href="LICENSE">MIT</a> &nbsp;|&nbsp;
  <a href="https://github.com/edizdar/SS-IPTV/releases/latest"><strong>İndir / Download APK</strong></a>
</p>

<p align="center">
  <img src="docs/screenshots/main-screen.png" alt="Ana Ekran / Main Screen" width="32%" />
  <img src="docs/screenshots/local-playlist.png" alt="Yerel M3U Listesi / Local Playlist" width="32%" />
  <img src="docs/screenshots/player-osd.png" alt="Tam Ekran Oynatıcı OSD / Player OSD" width="32%" />
</p>

---

## Türkçe (TR)

Orijinal `SS_IPTV_v1.0.apk` (Android 5.0 / API 21, 32-bit) mimarisi ve web/JavaScript köprü protokolü korunarak modern Android, Android TV, Google TV, TV Box, telefon ve tablet cihazlar için güncellenmiş iki farklı sürüm tek depoda sunulur:

| Sürüm | Paket Adı | Oynatıcı Motoru | Boyut | Kullanım Amacı |
| :--- | :--- | :--- | :--- | :--- |
| **Hybrid** | `tr.dizdar.ssiptv` | **Media3 ExoPlayer 1.5.1 + LibVLC 3.6.0** | ~47 MB | Tüm modern ve eski kodekler (AC-3, E-AC-3, DTS, MP2, MPEG-2, FLV, UDP) |
| **Lite** | `tr.dizdar.ssiptv.lite` | **Media3 ExoPlayer 1.5.1** | ~7 MB | Yalnızca güncel yayınlar (HLS, DASH, RTSP, H.264/H.265/AAC), hafif APK |

### Öne Çıkan Özellikler
- **Orijinal SS IPTV Arayüzü, İkonu & Çoklu Dil:** Orijinal uygulama ikonu ve TV banner'ı korundu. `https://app.ss-iptv.com/tv.js` (yedek `http://`) üzerinden tüm resmi SS IPTV dilleri eksiksiz çalışır; ilk kurulumdaki EULA ve 12 ülkelik sağlayıcı sihirbazı otomatik atlanarak doğrudan Ana Ekran açılır.
- **Android 5.0–16+ Uyumluluğu:** `minSdk 21` – `targetSdk 36` (Android 5–16+). Hybrid sürüm `arm64-v8a` ve `armeabi-v7a` mimarilerini içerir.
- **Dahili Yerel M3U / M3U8 Yöneticisi:** Ana Ekrandaki **Yerel IPTV Listesi** düğmesiyle cihaz depolamasındaki `.m3u` / `.m3u8` dosyaları otomatik taranır; dosya yöneticisi olmayan Android TV'lerde bile çalışan dahili **Yerel Dosya Seçicisi (Klasör Gezgini)**, URL'den yükleme ve yerel HTTP yayını (`http://127.0.0.1:8977/local.m3u`) sunulur.
- **Tam Ekran Yerel Oynatıcı OSD & Kanal Değiştirme:** Yerel listeden açılan yayınlarda tam ekran üzerinde `◀ Önceki`, `⏸ Duraklat`, `☰ Liste`, `Sonraki ▶`, `✕ Kapat` denetimleri ile kumandadan `CH+` / `CH-` / `Yön` / `OK` / `Geri` tuşlarıyla hızlı kanal geçişi sağlanır.
- **Düşük İnternet Hızlarına Uyumlu Oynatma:** ExoPlayer için 15s–50s tampon, 5 otomatik yeniden deneme ve 20s bağlantı/okuma zaman aşımı; LibVLC için `2000ms` ağ önbelleği ve otomatik yeniden bağlanma (`--http-reconnect`) yapılandırıldı.
- **Akıllı Otomatik Oynatıcı Motoru:** Hybrid sürümde varsayılan **Oto** mod yayınları en hızlı motor olan Media3 ExoPlayer ile açar; kodek/akış hatasında otomatik LibVLC'ye geçer.
- **TV Kumandası Odak Yönetimi:** Alt hızlı erişim çubuğu, menüler ve listeler için yüksek kontrastlı odak çerçeveleri ve yakalama fazlı (`capture-phase`) D-pad yönlendirmesi eklendi.
- **Güncel Bilgi & Yardım Ekranları:** Sağ üstteki Zarf (Son Haberler) ve Soru İşareti (`?`) ekranları seçilen dile (`TR` / `EN`) göre anlık olarak desteklenen cihazları, GitHub adresini ve geliştirici bilgilerini gösterir.
- **Kararlı Cihaz Eşleştirme:** Android 10+ MAC kısıtlamalarına takılmayan kalıcı cihaz kimliği (`DeviceInfoProvider`).

### v1.1.0 Yenilikleri
- **Android 16 (API 36) Hedefleme:** `compileSdk = 36`, `targetSdk = 36` yükseltmesi (`minSdk = 21` korunarak).
- **Orijinal Görünüm & Doğrudan Ana Ekran:** Orijinal ikon/banner geri yüklendi; açılış sihirbazı otomatik geçilerek doğrudan Ana Ekran ve **Yerel IPTV Listesi** / **Oynatıcı & Bilgi** çubuğu eklendi.
- **Dahili Yerel Dosya Seçicisi & Yerel Oynatıcı OSD:** Sistem dosya yöneticisine bağımlı olmayan klasör gezgini, aktif liste vurgulama, `TextureView` tabanlı tam ekran OSD ve kanal zapping (`CH+` / `CH-`).
- **D-pad, Dil & Düşük Hız İyileştirmeleri:** TV kumandasıyla alt çubuk ve menülere sorunsuz erişim, anlık `TR` / `EN` menü ve bilgi ekranları, yüksek tamponlu düşük hız optimizasyonu, oynatıcı örneği yeniden kullanımı ve bellek/thread güvenliği düzeltmeleri.

### Kurulum ve Kullanım Adımları
1. [GitHub Releases](https://github.com/edizdar/SS-IPTV/releases/latest) sayfasından ihtiyacınıza göre **Hybrid** (`SS-IPTV-Hybrid-v1.1.0-debug.apk`) veya **Lite** (`SS-IPTV-Lite-v1.1.0-debug.apk`) dosyasını indirin.
2. Android TV, TV Box veya telefon/tablet cihazınızda **"Bilinmeyen Kaynaklar"** kurulumuna izin verip APK'yı yükleyin (iki sürüm farklı paket adına sahip olduğu için yan yana kurulabilir).
3. Uygulamayı açtığınızda doğrudan Ana Ekran ve eşleştirme kodunuz görüntülenir.
4. Yerel `.m3u` / `.m3u8` listelerinizi açmak için alt çubuktaki **Yerel IPTV Listesi** düğmesine basın; kanal oynatılırken `OK` veya yön tuşlarıyla OSD'yi açıp kanallar arasında geçiş yapabilirsiniz.
5. Oynatıcı motorunu seçmek, menü dilini (`TR` / `EN`) değiştirmek, önbelleği temizlemek veya güncelleme kontrolü yapmak için **Oynatıcı & Bilgi** düğmesini ya da kumandadaki `Menu` / `Info` / `Settings` tuşunu kullanın.

### Kaynaktan Derleme
```bash
git clone https://github.com/edizdar/SS-IPTV.git
cd SS-IPTV
./gradlew testHybridDebugUnitTest testLiteDebugUnitTest assembleHybridDebug assembleLiteDebug
# Windows: .\gradlew.bat testHybridDebugUnitTest testLiteDebugUnitTest assembleHybridDebug assembleLiteDebug
```
Çıktı APK'lar:
- `app/build/outputs/apk/hybrid/debug/SS-IPTV-Hybrid-v1.1.0-debug.apk`
- `app/build/outputs/apk/lite/debug/SS-IPTV-Lite-v1.1.0-debug.apk`

---

## English (EN)

Modernized Android TV, Google TV, TV Box, phone, and tablet builds preserving the original `SS_IPTV_v1.0.apk` web/JavaScript bridge protocol, offered in two editions in a single repository:

| Edition | Package Name | Player Engine | Size | Best For |
| :--- | :--- | :--- | :--- | :--- |
| **Hybrid** | `tr.dizdar.ssiptv` | **Media3 ExoPlayer 1.5.1 + LibVLC 3.6.0** | ~47 MB | Full legacy + modern codec support (AC-3, E-AC-3, DTS, MP2, MPEG-2, FLV, UDP) |
| **Lite** | `tr.dizdar.ssiptv.lite` | **Media3 ExoPlayer 1.5.1** | ~7 MB | Modern streams only (HLS, DASH, RTSP, H.264/H.265/AAC), lightweight APK |

### Key Features
- **Original SS IPTV UI, Icon & Multi-Language Support:** Preserves the original app icon and TV banner. Loads `https://app.ss-iptv.com/tv.js` (with `http://` fallback), keeping all official SS IPTV languages intact while auto-skipping the legacy EULA and 12-country wizard straight to the Main Screen.
- **Android 5.0–16+ Compatibility:** `minSdk 21` – `targetSdk 36` (Android 5–16+). Hybrid bundles both `arm64-v8a` (64-bit) and `armeabi-v7a` (32-bit) native libraries.
- **Built-in Local M3U / M3U8 Manager:** Auto-scans device storage for `.m3u` / `.m3u8` playlists, includes a built-in folder browser (**Local File Picker**) that works even on Android TV boxes without a system file manager, supports loading from HTTP/HTTPS URLs, and exposes `http://127.0.0.1:8977/local.m3u`.
- **Full-Screen Local Player OSD & Channel Zapping:** Live local playback displays an interactive OSD (`◀ Previous`, `⏸ Pause`, `☰ Playlist`, `Next ▶`, `✕ Close`) and supports `CH+` / `CH-` / D-pad / `OK` / `Back` remote navigation.
- **Low-Bandwidth & Slow-Network Tuning:** Configured ExoPlayer with 15s–50s buffering, 5 automatic retries, and 20s connect/read timeouts, plus LibVLC `2000ms` network caching and `--http-reconnect`.
- **Auto-Fallback Hybrid Playback:** Hybrid defaults to **Auto** mode, starting streams on Media3 ExoPlayer and automatically falling back to LibVLC on codec/stream errors.
- **TV Remote D-pad Focus Navigation:** Capture-phase D-pad navigation for the bottom quick bar and high-contrast focus borders across menus and playlists.
- **Updated Envelope & Help Screens:** Instant language-matched (`TR` / `EN`) device support info, GitHub link, and developer details.
- **Stable Device Pairing:** Persistent device identifier (`DeviceInfoProvider`) compatible with Android 10+ MAC restrictions.

### What's New in v1.1.0
- **Android 16 (API 36) Support:** Upgraded `compileSdk = 36` and `targetSdk = 36` while keeping `minSdk = 21`.
- **Original Branding & Direct Main Screen:** Restored original icons/banner, auto-skipped onboarding wizard, and added the Main Screen quick bar (**Local IPTV Playlist** / **Player & Info**).
- **Built-in File Browser & Local Player OSD:** Replaced system document-picker failures on TV with an internal folder browser, active list highlighting, `TextureView`-backed OSD, and `CH+` / `CH-` zapping.
- **D-pad, Language, Slow-Network & Stability Fixes:** Seamless TV remote focus, instant `TR` / `EN` switching, high-buffer slow-network tuning, player instance reuse, and thread-safety/leak fixes.

### Installation & Usage Guide
1. Download either **Hybrid** (`SS-IPTV-Hybrid-v1.1.0-debug.apk`) or **Lite** (`SS-IPTV-Lite-v1.1.0-debug.apk`) from [GitHub Releases](https://github.com/edizdar/SS-IPTV/releases/latest).
2. Enable **Install unknown apps** on your Android TV or mobile device and install the APK (both editions use distinct package IDs and can be installed side by side).
3. Launch the app to open the Main Screen directly with your pairing code.
4. Select **Local IPTV Playlist** on the bottom bar to browse/load `.m3u` / `.m3u8` files; during playback, press `OK` or D-pad keys to control channels via the OSD.
5. Open **Player & Info** (or press `Menu` / `Info` / `Settings` on your remote) to switch menu language (`TR` / `EN`), choose the player engine, clear cache, or check for updates.

### Build from Source
```bash
git clone https://github.com/edizdar/SS-IPTV.git
cd SS-IPTV
./gradlew testHybridDebugUnitTest testLiteDebugUnitTest assembleHybridDebug assembleLiteDebug
# Windows: .\gradlew.bat testHybridDebugUnitTest testLiteDebugUnitTest assembleHybridDebug assembleLiteDebug
```
Output APKs:
- `app/build/outputs/apk/hybrid/debug/SS-IPTV-Hybrid-v1.1.0-debug.apk`
- `app/build/outputs/apk/lite/debug/SS-IPTV-Lite-v1.1.0-debug.apk`

---

## Geliştirici / Developer & Lisans / License
- **Geliştirici / Developer:** **Erol Dizdar** — [https://www.eroldizdar.tr](https://www.eroldizdar.tr)
- **Lisans / License:** [MIT License](LICENSE)

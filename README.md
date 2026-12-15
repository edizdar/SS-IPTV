<p align="center">
  <img src="docs/logo.png" alt="SS IPTV Logo" width="110" height="110" />
</p>

<h1 align="center">SS IPTV (Modern Android TV & Mobile)</h1>

<p align="center">
  <strong>Sürüm / Version:</strong> <code>v1.3.0</code> &nbsp;|&nbsp;
  <strong>Lisans / License:</strong> <a href="LICENSE">MIT</a> &nbsp;|&nbsp;
  <a href="https://github.com/edizdar/SS-IPTV/releases/latest"><strong>İndir / Download APK</strong></a>
</p>

<p align="center">
  <img src="docs/screenshots/main-screen.png" alt="Ana Ekran / Main Screen" width="24%" />
  <img src="docs/screenshots/live-tv-dialog.png" alt="Canlı TV İzle / Watch Live TV" width="24%" />
  <img src="docs/screenshots/settings-update-edapps.png" alt="Ayarlar Güncelleme & ED Uygulamaları / Settings Update & ED Apps" width="24%" />
  <img src="docs/screenshots/ed-apps-store.png" alt="ED Uygulamaları Mağazası / ED Apps Store" width="24%" />
</p>

---

## Türkçe (TR)

Bu proje, **[SS IPTV](https://ss-iptv.com)** (`https://ss-iptv.com`) için hazırlanmış orijinal Android TV uygulamasının (`SS_IPTV_v1.0.apk`) arayüzü, eşleştirme kodu ve web/JavaScript köprü protokolü korunarak modern Android, Android TV, Google TV, TV Box, telefon ve tablet cihazlar için **güncellenmiş, iyileştirilmiş ve ek özelliklerle geliştirilmiş** halidir. Tek depoda iki farklı sürüm sunulur:

| Sürüm | Paket Adı | Oynatıcı Motoru | Boyut | Kullanım Amacı |
| :--- | :--- | :--- | :--- | :--- |
| **Hybrid** | `tr.dizdar.ssiptv` | **Media3 ExoPlayer 1.5.1 + LibVLC 3.6.0** | ~47 MB | Tüm modern ve eski kodekler (AC-3, E-AC-3, DTS, MP2, MPEG-2, FLV, UDP) |
| **Lite** | `tr.dizdar.ssiptv.lite` | **Media3 ExoPlayer 1.5.1** | ~7 MB | Yalnızca güncel yayınlar (HLS, DASH, RTSP, H.264/H.265/AAC), hafif APK |

### Öne Çıkan Özellikler
- **Canlı TV İzle (Famelack — 176 Ülke):** Ana Ekrandaki **Canlı TV İzle** düğmesiyle [Famelack](https://github.com/famelack/famelack-data) açık veri kaynağından 176 ülkenin canlı TV kanallarına doğrudan erişilir (`TR` en üstte sabitlenir, son seçilen ülke hatırlanır). Sol panelde ülkeler, sağ panelde kanallar ve üstte anlık arama kutusu ile kumandadan tek tuşla geçiş yapılır; yayın hatasında otomatik yedek akış denenir.
- **Orijinal SS IPTV Arayüzü, İkonu & Çoklu Dil:** Orijinal uygulama ikonu ve TV banner'ı korundu. `https://app.ss-iptv.com/tv.js` (yedek `http://`) üzerinden tüm resmi SS IPTV dilleri eksiksiz çalışır; ilk kurulumdaki EULA ve 12 ülkelik sağlayıcı sihirbazı otomatik atlanarak doğrudan Ana Ekran açılır.
- **Android 5.0–16+ Uyumluluğu:** `minSdk 21` – `targetSdk 36` (Android 5–16+). Hybrid sürüm `arm64-v8a` ve `armeabi-v7a` mimarilerini içerir.
- **Dahili Yerel M3U / M3U8 Yöneticisi:** Ana Ekrandaki **Yerel IPTV Listesi** düğmesiyle cihaz depolamasındaki `.m3u` / `.m3u8` dosyaları otomatik taranır; dosya yöneticisi olmayan Android TV'lerde bile çalışan dahili **Yerel Dosya Seçicisi (Klasör Gezgini)**, URL'den yükleme ve yerel HTTP yayını (`http://127.0.0.1:8977/local.m3u`) sunulur.
- **Tam Ekran Oynatıcı OSD & Kanal Değiştirme:** Yerel listeden veya Canlı TV'den açılan yayınlarda tam ekran üzerinde `◀ Önceki`, `⏸ Duraklat`, `☰ Ülke / Kanal` (veya `☰ Liste`), `Sonraki ▶`, `✕ Kapat` denetimleri ile kumandadan `CH+` / `CH-` / `Yön` / `OK` / `Geri` tuşlarıyla hızlı kanal geçişi sağlanır.
- **Düşük İnternet Hızlarına Uyumlu Oynatma:** ExoPlayer için 15s–50s tampon, 5 otomatik yeniden deneme ve 20s bağlantı/okuma zaman aşımı; LibVLC için `2000ms` ağ önbelleği ve otomatik yeniden bağlanma (`--http-reconnect`) yapılandırıldı.
- **Akıllı Otomatik Oynatıcı Motoru:** Hybrid sürümde varsayılan **Oto** mod yayınları en hızlı motor olan Media3 ExoPlayer ile açar; kodek/akış hatasında otomatik LibVLC'ye geçer.
- **TV Kumandası Odak Yönetimi:** Alt hızlı erişim çubuğu, menüler ve listeler için yüksek kontrastlı odak çerçeveleri ve yakalama fazlı (`capture-phase`) D-pad yönlendirmesi eklendi.
- **Uygulama İçi Güncelleme & ED Uygulamaları Mağazası:** SS IPTV **Ayarlar (`⚙`)** sol menüsünün en altında ve **Oynatıcı & Bilgi** menüsünde yer alan **Güncelleme (Sürüm Kontrolü)** ile yeni sürüm doğrudan uygulama içinden (`%` ilerlemeli `FileProvider` kurulumuyla) indirilir; **ED Uygulamaları (Mağaza)** ise `github.com/edizdar` üzerindeki tüm APK uygulamalarını otomatik listeleyip tek tıkla kurar.

### v1.3.0 Yenilikleri
- **Ayarlar Altına Güncelleme & ED Uygulamaları:** SS IPTV **Ayarlar (`⚙`)** sol menüsünde `Bilgi` altına **Güncelleme (Sürüm Kontrolü)** ve **ED Uygulamaları (Mağaza)** eklendi; `Oynatıcı & Bilgi` menüsünde de **Güncelleme** bölümü ayrılıp uygulama içi APK indirme/kurulum (`FileProvider`) eklendi.
- **Yardım (`?`) Ekranı Düzeltmesi:** Yardım sol menüsündeki tüm başlıkların (`Nasıl Başlamalı?`, `Sıkça Sorulan Sorular`, `Ana Ekran`, `Oynatma Listeleri`, `Ayarlar`, `İletişim`), sayfalama oklarının ve kaydırma oklarının orijinal `tv.js` içeriğiyle eksiksiz çalışması sağlandı.

### Kurulum ve Kullanım Adımları
1. [GitHub Releases](https://github.com/edizdar/SS-IPTV/releases/latest) sayfasından ihtiyacınıza göre **Hybrid** (`SS-IPTV-Hybrid-v1.3.0-debug.apk`) veya **Lite** (`SS-IPTV-Lite-v1.3.0-debug.apk`) dosyasını indirin.
2. Android TV, TV Box veya telefon/tablet cihazınızda **"Bilinmeyen Kaynaklar"** kurulumuna izin verip APK'yı yükleyin (iki sürüm farklı paket adına sahip olduğu için yan yana kurulabilir).
3. Uygulamayı açtığınızda doğrudan Ana Ekran ve eşleştirme kodunuz görüntülenir.
4. Dünya kanallarını izlemek için alt çubuktaki **Canlı TV İzle** düğmesine basın; sol panelden ülke, sağ panelden kanal seçip `OK` ile yayını başlatın. Yayın sırasında `CH+` / `CH-` veya OSD üzerinden kanal ve ülke değiştirebilirsiniz.
5. Kendi `.m3u` / `.m3u8` listeleriniz için **Yerel IPTV Listesi** düğmesini, motor/dil (`TR` / `EN`) ve önbellek araçları için **Oynatıcı & Bilgi** düğmesini (veya kumandadaki `Menu` / `Info` / `Settings` tuşunu) kullanın.

### Kaynaktan Derleme
```bash
git clone https://github.com/edizdar/SS-IPTV.git
cd SS-IPTV
./gradlew testHybridDebugUnitTest testLiteDebugUnitTest assembleHybridDebug assembleLiteDebug
# Windows: .\gradlew.bat testHybridDebugUnitTest testLiteDebugUnitTest assembleHybridDebug assembleLiteDebug
```
Çıktı APK'lar:
- `app/build/outputs/apk/hybrid/debug/SS-IPTV-Hybrid-v1.3.0-debug.apk`
- `app/build/outputs/apk/lite/debug/SS-IPTV-Lite-v1.3.0-debug.apk`

---

## English (EN)

This project is an **updated, improved, and feature-enhanced** Android & Android TV build of the original **[SS IPTV](https://ss-iptv.com)** (`https://ss-iptv.com`) application (`SS_IPTV_v1.0.apk`), preserving the official SS IPTV interface, pairing code, and web/JavaScript bridge protocol while adding modern codecs, Android 16 support, local M3U management, and built-in Live TV. Two editions are provided in a single repository:

| Edition | Package Name | Player Engine | Size | Best For |
| :--- | :--- | :--- | :--- | :--- |
| **Hybrid** | `tr.dizdar.ssiptv` | **Media3 ExoPlayer 1.5.1 + LibVLC 3.6.0** | ~47 MB | Full legacy + modern codec support (AC-3, E-AC-3, DTS, MP2, MPEG-2, FLV, UDP) |
| **Lite** | `tr.dizdar.ssiptv.lite` | **Media3 ExoPlayer 1.5.1** | ~7 MB | Modern streams only (HLS, DASH, RTSP, H.264/H.265/AAC), lightweight APK |

### Key Features
- **Watch Live TV (Famelack — 176 Countries):** Open **Watch Live TV** on the Main Screen to browse live streams from 176 countries via [Famelack](https://github.com/famelack/famelack-data) (`TR` pinned first, remembers last country). Two-pane **Countries / Channels** layout with instant search and automatic fallback to backup stream URLs.
- **Original SS IPTV UI, Icon & Multi-Language Support:** Preserves the original app icon and TV banner. Loads `https://app.ss-iptv.com/tv.js` (with `http://` fallback), keeping all official SS IPTV languages intact while auto-skipping the legacy EULA and 12-country wizard straight to the Main Screen.
- **Android 5.0–16+ Compatibility:** `minSdk 21` – `targetSdk 36` (Android 5–16+). Hybrid bundles both `arm64-v8a` (64-bit) and `armeabi-v7a` (32-bit) native libraries.
- **Built-in Local M3U / M3U8 Manager:** Auto-scans device storage for `.m3u` / `.m3u8` playlists, includes a built-in folder browser (**Local File Picker**) that works even on Android TV boxes without a system file manager, supports HTTP/HTTPS URL loading, and exposes `http://127.0.0.1:8977/local.m3u`.
- **Full-Screen Player OSD & Channel Zapping:** Interactive OSD (`◀ Previous`, `⏸ Pause`, `☰ Country / Ch` or `☰ List`, `Next ▶`, `✕ Close`) with `CH+` / `CH-` / D-pad / `OK` / `Back` remote support.
- **Low-Bandwidth & Slow-Network Tuning:** Configured ExoPlayer with 15s–50s buffering, 5 automatic retries, and 20s connect/read timeouts, plus LibVLC `2000ms` network caching and `--http-reconnect`.
- **Auto-Fallback Hybrid Playback:** Hybrid defaults to **Auto** mode, starting streams on Media3 ExoPlayer and automatically falling back to LibVLC on codec/stream errors.
- **TV Remote D-pad Focus Navigation:** Capture-phase D-pad navigation for the bottom quick bar and high-contrast focus borders across menus and playlists.
- **In-App Updater & ED Apps Store:** Dedicated **Update (Check & Install)** and **ED Apps (GitHub Store)** entries at the bottom of SS IPTV's **Settings (`⚙`)** sidebar and in **Player & Info**, supporting direct APK download (`%` progress via `FileProvider`) and automatic discovery of all `.apk` releases on `github.com/edizdar`.

### What's New in v1.3.0
- **Settings Update & ED Apps Store:** Added **Update (Check & Install)** (`UpdateDialog`) and **ED Apps (GitHub Store)** (`EdAppsDialog`) directly below `Information` in SS IPTV's **Settings (`⚙`)** sidebar, plus in-app APK download/install in `AppMenuDialog`.
- **Help (`?`) Screen Restored:** Removed destructive DOM patching so all native `tv.js` Help topics, pagination arrows, and scroll controls work properly while updating only the contact email leaf node.

### Installation & Usage Guide
1. Download either **Hybrid** (`SS-IPTV-Hybrid-v1.3.0-debug.apk`) or **Lite** (`SS-IPTV-Lite-v1.3.0-debug.apk`) from [GitHub Releases](https://github.com/edizdar/SS-IPTV/releases/latest).
2. Enable **Install unknown apps** on your Android TV or mobile device and install the APK (both editions use distinct package IDs and can be installed side by side).
3. Launch the app to open the Main Screen directly with your pairing code.
4. Select **Watch Live TV** on the bottom bar to pick a country and channel; use `CH+` / `CH-` or the OSD to switch channels or countries during playback.
5. Select **Local IPTV Playlist** for `.m3u` / `.m3u8` files, or **Player & Info** (`Menu` / `Info` / `Settings` remote key) for menu language (`TR` / `EN`), engine selection, cache clearing, and update checks.

### Build from Source
```bash
git clone https://github.com/edizdar/SS-IPTV.git
cd SS-IPTV
./gradlew testHybridDebugUnitTest testLiteDebugUnitTest assembleHybridDebug assembleLiteDebug
# Windows: .\gradlew.bat testHybridDebugUnitTest testLiteDebugUnitTest assembleHybridDebug assembleLiteDebug
```
Output APKs:
- `app/build/outputs/apk/hybrid/debug/SS-IPTV-Hybrid-v1.3.0-debug.apk`
- `app/build/outputs/apk/lite/debug/SS-IPTV-Lite-v1.3.0-debug.apk`

---

## Geliştirici / Developer & Lisans / License
- **Geliştirici / Developer:** **Erol Dizdar** — [https://www.eroldizdar.tr](https://www.eroldizdar.tr)
- **Lisans / License:** [MIT License](LICENSE)

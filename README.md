<p align="center">
  <img src="docs/logo.png" alt="SS IPTV Logo" width="110" height="110" />
</p>

<h1 align="center">SS IPTV (Modern Android TV & Mobile)</h1>

<p align="center">
  <strong>Sürüm / Version:</strong> <code>v1.3.21</code> &nbsp;|&nbsp;
  <strong>Lisans / License:</strong> <a href="LICENSE">MIT</a> &nbsp;|&nbsp;
  <a href="https://github.com/edizdar/SS-IPTV/releases/latest"><strong>İndir / Download APK</strong></a> &nbsp;|&nbsp;
  <a href="https://github.com/edizdar/SS-IPTV/wiki"><strong>Wiki / Rehber</strong></a> &nbsp;|&nbsp;
  <a href="CHANGELOG.md"><strong>Changelog</strong></a>
</p>

<p align="center">
  <img src="docs/screenshots/main-screen.png" alt="Ana Ekran / Main Screen" width="24%" />
  <img src="docs/screenshots/live-tv-countries.png" alt="Canlı TV Ülkeler / Live TV Countries" width="24%" />
  <img src="docs/screenshots/live-tv-dialog.png" alt="Canlı TV Kanallar / Live TV Channels" width="24%" />
  <img src="docs/screenshots/live-tv-player.png" alt="Canlı TV Yarı Saydam Yan Liste / Live TV Side Drawer" width="24%" />
</p>

---

## Türkçe (TR)

Bu proje, **[SS IPTV](https://ss-iptv.com)** (`https://ss-iptv.com`) için hazırlanmış orijinal Android TV uygulamasının (`SS_IPTV_v1.0.apk`) arayüzü ve web/JavaScript köprü protokolü korunarak modern Android, Android TV, Google TV, TV Box, telefon ve tablet cihazlar için **reklamsız, güncellenmiş, iyileştirilmiş ve ek özelliklerle geliştirilmiş** açık kaynak (MIT) sürümüdür. Tek depoda iki farklı sürüm sunulur:

| Sürüm | Paket Adı | Oynatıcı Motoru | Boyut | Kullanım Amacı |
| :--- | :--- | :--- | :--- | :--- |
| **Hybrid** | `tr.dizdar.ssiptv` | **Media3 ExoPlayer 1.5.1 + LibVLC 3.6.0** | ~47 MB | Tüm modern ve eski kodekler (AC-3, E-AC-3, DTS, MP2, MPEG-2, FLV, UDP) |
| **Lite** | `tr.dizdar.ssiptv.lite` | **Media3 ExoPlayer 1.5.1** | ~7 MB | Yalnızca güncel yayınlar (HLS, DASH, RTSP, H.264/H.265/AAC), hafif APK |

### Öne Çıkan Özellikler
- **3 Katmanlı Reklam Engelleme:** Resmi uzaktan yüklenen `app.ss-iptv.com/tv.js` paketindeki açılış video reklamları (`getAd`, `VAST`, `AdFox`, `Google IMA`), takip istekleri (`api.ss-iptv.com/log/`) ve banner iframe öğeleri engellenir. Uygulama reklamsız doğrudan Ana Ekran ile açılır.
- **Sade ve Uyumlu 3'lü Ana Ekran:** Gereksiz `TV'yi Aç` karosu ve alttaki kısayol kodu (`UVBTJIxRUFs`) kaldırıldı. Soldan sağa 3 eşit karo (**Oynatma Listem** | **Yerel Liste** | **Canlı TV**) ve sağ üstte `Yenile` düğmesinin yanında **Menü** düğmesi yer alır. Karışmaması için **Oynatma Listem** karosunda SS IPTV logosu gösterilir.
- **Canlı TV (Famelack — 175+ Ülke, 2 Aşamalı Izgara):** **Canlı TV** karosundan önce 4 sütunlu **Ülkeler** ızgarası (`TR` en üstte sabitlenir, son seçilen ülke kısayol olarak gösterilir), ülke seçildiğinde ise 4 sütunlu **Kanallar** ızgarası açılır.
- **Yarı Saydam Sol Yan Kanal Listesi & Çoklu Kaynak Seçimi:** Canlı yayın izlerken alt menüden **Kanallar** seçildiğinde sağdaki yayın karartılmadan solda yarı saydam, tek satırlı sıkı kanal listesi (aynı anda ~14 kanal) açılır. Birden fazla kaynağı olan kanallarda alt menüdeki **`Kaynaklar (1/2)`** düğmesinden veya yan listede **uzun OK** ile açılan küçük seçici pencereden kaynak değiştirilir.
- **Dahili Yerel M3U / M3U8 Yöneticisi:** **Yerel Liste** karosu önce **M3U Listesi Ekle** penceresini açar (en üstte tek tıkla **Aktif Liste**, altında otomatik taranan `.m3u` / `.m3u8` dosyaları, dosya yöneticisi gerektirmeyen **Klasörler** gezgini ve **URL Ekle**). Seçilen liste 4 sütunlu kanal ızgarasında arama kutusuyla açılır ve `http://127.0.0.1:8977/local.m3u` üzerinden de sunulur.
- **Akıllı TV Kumandası (D-pad) Yönetimi:** `tv.js`'in gerçek odak sinyalleri okunur; her an yalnızca **tek** seçili öğe net çerçeveyle vurgulanır. Gizli alt menüyü **OK** ile açarken yanlışlıkla kanal değişmesi engellendi; yan listeden **Geri** tuşu doğrudan yayına döndürür.
- **Düşük İnternet Hızlarına Uyumlu Hibrit Oynatıcı:** ExoPlayer için 15s–50s tampon, 5 otomatik yeniden deneme ve 20s zaman aşımı; LibVLC için `2000ms` ağ önbelleği ve `--http-reconnect`. Hybrid sürümde **Oto** mod kodek/akış hatasında otomatik LibVLC'ye geçer.
- **Uygulama İçi Güncelleme & ED Uygulamaları Mağazası:** **Menü** ve SS IPTV **Ayarlar (`⚙`)** alt çubuğundaki **Güncelleme** (ilerleme çubuklu atomik `FileProvider` APK kurulumu) ve **ED Uygulamaları** (30 dk kalıcı önbellekli `github.com/edizdar` APK mağazası).
- **Android 5.0–16+ Uyumluluğu:** `minSdk 21` – `targetSdk 36`. Hybrid sürüm `arm64-v8a` ve `armeabi-v7a` mimarilerini destekler.

### v1.3.21 Değişiklik Özeti (v1.3.12 → v1.3.21)
- **SSIPTV Listem & Yeni Cihaz Uyumu:** Boş cihazlarda da gerçek mor **SSIPTV Listem** kartı (SS IPTV SVG logosuyla) 1. sırada görünür; `Yerel Liste` ve `Canlı TV` tam sağında hizalanır.
- **Olay Tabanlı Senkronizasyon & Kararlılık:** `AdBlocker.kt` `tv.js` kancalarıyla (`__dizdarOnTitle`, `__dizdarOnPreloader`, `__dizdarOnScreen`) bomboş ekran, erken overlay, çıkış gecikmesi, üst çubuk (`Zarf`/`Ayarlar`/`?`) kaybolma ve modal `z-index` çakışması giderildi.
- **Yerel Liste & Canlı TV UX:** Kayıtlı yerel liste varken `Yerel Liste` doğrudan ızgarayı açar; yayın sırasında `Liste` ve tek tuş `DPAD_LEFT` sol yanda yarı saydam dikey liste açar (`LiveTvSideDrawer.showLocal`); Canlı TV son seçilen ülkeyi hatırlar.
- **Kumanda & Odak:** `Yenile` tuşundaki sarı WebView focus çerçevesi kaldırıldı; alt OSD'de `‹ Önceki` / `Sonraki ›` tıklandığında odak bulunduğu butonda kalır.
- **Android 5–16+ Uyumluluğu:** `minSdk = 21` API düzeltmeleri (`TextViewCompat.setLineHeight`, `contentLengthLong`, `WebResourceError`), Android 8+ `canRequestPackageInstalls()` yönlendirmesi, `LocalHttpServer` ve `LocalPlaylistStore` sertleştirmesi eklendi.

### v1.3.12 Değişiklik Özeti (v1.3.8 → v1.3.12)
- **Ayarlar Sol Menü Erişimi (v1.3.12):** Dişli çark ile açılan Ayarlar sol menüsünde **Bilgi** öğesinden **Aşağı** tuşuyla **Güncelleme** ve **ED Uygulamaları** düğmelerine doğrudan iniş ve **Yukarı** ile geri dönüş düzeltildi (`#255c81` / `imgStepGlow` odak algılaması).
- **Canlı TV Kumanda Düzeltmeleri (v1.3.10):** Alt OSD açıkken ilk **Geri (Back)** yalnızca alt menüyü kapatır (ikinci **Geri** kanal ızgarasına döner). Alt OSD gizliyken **Yukarı/Aşağı** ok tuşları kanal değiştirmez; yalnızca alt menüyü açar (`CH+`/`CH-` ve `PageUp`/`PageDown` kanal değiştirir).
- **Oynatma Listem İzolasyonu (v1.3.9):** **Oynatma Listem** içine girildiğinde **Yerel Liste**, **Canlı TV**, **Menü** ve SS IPTV logo katmanlarının görünmesi engellendi; `isMain` yalnızca Ana Ekran başlığında etkin olur.

### v1.3.8 Değişiklik Özeti (v1.3.0 → v1.3.8)
- **Reklamsız Açılış:** `AdBlocker.kt` + `WebViewClient.shouldInterceptRequest` + CSS kuralıyla `tv.js` içindeki Rusça açılış reklamları (`getAd`/`VAST`/`AdFox`/`IMA`) ve takip istekleri engellendi.
- **Yenilenen Ana Ekran:** `TV'yi Aç` ve alt kısayol kodu kaldırıldı; `Oynatma Listem` karosuna SS IPTV logosu konuldu; **Oynatma Listem | Yerel Liste | Canlı TV** 3 eşit karo tek satıra ve **Menü** sağ üst araç çubuğuna taşındı; tek odaklı net kumanda geçişi sağlandı.
- **Izgara Görünüm & M3U Akışı:** Canlı TV **Ülkeler → Kanallar** ve **Yerel Liste** 4 sütunlu tam ızgaraya (`GridView`) çevrildi; `Yerel Liste` önce `Aktif Liste` kartlı M3U seçici penceresini açar.
- **Yarı Saydam Yan Liste & Kaynak Seçici:** Yayın sırasında sol tarafta yarı saydam tek satırlı kanal listesi (`LiveTvSideDrawer`), `Geri` tuşu koruması, OSD düğme sırası (**`Kanallar` | `Kaynaklar` | `‹ Önceki` | `Sonraki ›` | `Duraklat` | `Kapat`**), küçük kaynak seçici penceresi ve OK bırakma kanal atlama düzeltmesi eklendi.
- **Tema & Kararlılık İyileştirmeleri:** Mat koyu gri + SS IPTV turkuazı (`TvUiTheme.kt`) tüm pencerelere uygulandı; `ApplicationBridge`, `ExoMediaPlayer`, `MediaController`, `LocalPlaylistStore`, `LocalHttpServer` ve `UpdateChecker` (atomik `.tmp` indirme + 30 dk ED Apps önbelleği) sertleştirildi.

### Kurulum ve Kullanım Adımları
Detaylı rehber için **[GitHub Wiki — Kullanım Rehberi (TR)](https://github.com/edizdar/SS-IPTV/wiki/Kullanim-Rehberi-TR)** sayfasına da göz atabilirsiniz.

1. [GitHub Releases](https://github.com/edizdar/SS-IPTV/releases/latest) sayfasından **Hybrid** (`SS-IPTV-Hybrid-v1.3.21-android-universal.apk`) veya **Lite** (`SS-IPTV-Lite-v1.3.21-android-universal.apk`) dosyasını indirin.
2. Android TV, TV Box veya telefon/tablet cihazınızda **"Bilinmeyen Kaynaklar"** kurulumuna izin verip APK'yı yükleyin (iki sürüm yan yana kurulabilir).
3. Uygulama açıldığında doğrudan reklamsız **Ana Ekran** gelir: **Oynatma Listem**, **Yerel Liste**, **Canlı TV** ve sağ üstte **Menü**.
4. Dünya kanalları için **Canlı TV**'den ülke ve kanal seçin. Yayın sırasında **OK** ile alt menüyü açıp **Kanallar** (yarı saydam sol liste), **Kaynaklar** (çoklu kaynak seçici) veya **Önceki / Sonraki** düğmelerini kullanın.
5. Kendi `.m3u` / `.m3u8` listeleriniz için **Yerel Liste**'yi; dil (`TR` / `EN`), oynatıcı motoru, güncelleme ve ED Uygulamaları için sağ üstteki **Menü** düğmesini kullanın.

### Kaynaktan Derleme
```bash
git clone https://github.com/edizdar/SS-IPTV.git
cd SS-IPTV
./gradlew testHybridDebugUnitTest testLiteDebugUnitTest assembleHybridDebug assembleLiteDebug
# Windows: .\gradlew.bat testHybridDebugUnitTest testLiteDebugUnitTest assembleHybridDebug assembleLiteDebug
```
Çıktı APK'lar:
- `app/build/outputs/apk/hybrid/debug/SS-IPTV-Hybrid-v1.3.21-debug.apk`
- `app/build/outputs/apk/lite/debug/SS-IPTV-Lite-v1.3.21-debug.apk`

---

## English (EN)

This project is an **ad-free, updated, and feature-enhanced** open-source (MIT) Android & Android TV build of the original **[SS IPTV](https://ss-iptv.com)** (`https://ss-iptv.com`) app (`SS_IPTV_v1.0.apk`), preserving the core SS IPTV interface and JS bridge while adding modern codecs, Android 16 support, local M3U management, and built-in worldwide Live TV. Two editions are provided in one repository:

| Edition | Package Name | Player Engine | Size | Best For |
| :--- | :--- | :--- | :--- | :--- |
| **Hybrid** | `tr.dizdar.ssiptv` | **Media3 ExoPlayer 1.5.1 + LibVLC 3.6.0** | ~47 MB | Full legacy + modern codec support (AC-3, E-AC-3, DTS, MP2, MPEG-2, FLV, UDP) |
| **Lite** | `tr.dizdar.ssiptv.lite` | **Media3 ExoPlayer 1.5.1** | ~7 MB | Modern streams only (HLS, DASH, RTSP, H.264/H.265/AAC), lightweight APK |

### Key Features
- **3-Layer Ad Blocking:** Neutralizes startup video ads (`getAd`, `VAST`, `AdFox`, `Google IMA`), telemetry (`api.ss-iptv.com/log/`), and banner iframes injected by the remote `app.ss-iptv.com/tv.js` bundle, opening straight to the Home Screen.
- **Clean 3-Tile Home Row:** Removed the default `Open TV` tile and bottom shortcut code (`UVBTJIxRUFs`). Shows three equal tiles side by side (**My Playlist** | **Local List** | **Live TV**) and a native-style **Menu** button in the top-right toolbar. Replaces the bar-chart icon on **My Playlist** with the SS IPTV logo for clarity.
- **Live TV (Famelack — 175+ Countries, Two-Step Grid):** Browse a 4-column **Countries** grid (`TR` pinned first, last country shortcut) and drill into a 4-column **Channels** grid.
- **Translucent Left Side Drawer & Multi-Source Picker:** Pressing **Channels** on the playback OSD opens a compact single-line translucent side drawer (~14 visible channels) without dimming the video. Multi-source channels include a **`Sources (1/2)`** OSD button and long-OK picker popup.
- **Built-in Local M3U / M3U8 Manager:** **Local List** opens the M3U picker hub first (with an **Active List** button on top, auto-scanned storage files, built-in **Folders** browser, and **Add URL**). Selected playlists open in a searchable 4-column channel grid and are served at `http://127.0.0.1:8977/local.m3u`.
- **Reliable TV Remote (D-pad) Focus:** Reads native `tv.js` focus indicators directly so only **one** element is ever highlighted. Pressing **OK** to reveal the OSD no longer skips channels, and **Back** in the side drawer returns cleanly to the live stream.
- **Slow-Network Tuning & Hybrid Auto-Fallback:** ExoPlayer 15s–50s buffer, 5 retries, and 20s timeouts; LibVLC `2000ms` cache and `--http-reconnect`. Hybrid defaults to **Auto** mode (ExoPlayer → LibVLC fallback).
- **In-App Updater & ED Apps Store:** Atomic `.tmp` APK downloads with `FileProvider` install and progress bar, plus a 30-minute cached `github.com/edizdar` APK store in **Menu** and SS IPTV **Settings (`⚙`)**.
- **Android 5.0–16+ Compatibility:** `minSdk 21` – `targetSdk 36`. Hybrid includes `arm64-v8a` and `armeabi-v7a` native libraries.

### What's New in v1.3.21 (Since v1.3.12)
- **SSIPTV Playlist & New Devices:** Keeps the real purple **SSIPTV Listem** / **SSIPTV Playlist** tile (with inline SS IPTV SVG logo) visible even on new devices with no channels synced yet, aligned with **Local List** and **Live TV**.
- **Event-Driven Overlay Sync:** Added `tv.js` title/preloader/home hooks (`AdBlocker.kt`) to eliminate blank relaunches, premature loading overlays, 2–3s back lag, toolbar focus vanishing overlays, and modal z-index overlap.
- **Local List & Live TV UX:** Opens saved local playlists straight to the grid; adds a translucent left side drawer for Local M3U playback (`DPAD_LEFT` shortcut when OSD is hidden); remembers the last Live TV country.
- **Remote Focus Polish:** Removed the yellow WebView focus ring on `Refresh` and kept OSD focus on `‹ Prev` / `Next ›` when zapping channels.
- **Android 5–16+ Hardening:** Added API 21–27 guards (`TextViewCompat.setLineHeight`, `contentLengthLong`, `WebResourceError`), Android 8+ `canRequestPackageInstalls()` prompt, `LocalHttpServer` socket error handling, and `LocalPlaylistStore` URL validation.

### What's New in v1.3.12 (Since v1.3.8)
- **Settings Left Menu Navigation (v1.3.12):** Fixed pressing **Down** from **Information** (`Bilgi`) in the Settings left menu so focus moves cleanly to **Update** (`Güncelleme`) and **ED Apps** (`ED Uygulamaları`), with **Up** returning to **Information** (`#255c81` / `imgStepGlow` detection).
- **Live TV Remote Fixes (v1.3.10):** First **Back** press while the bottom OSD is open now closes only the OSD (second **Back** returns to the channel grid). Pressing **Up/Down** while the OSD is hidden now opens the OSD without switching channels (`CH+`/`CH-` and `PageUp`/`PageDown` still zap channels).
- **My Playlist Overlay Isolation (v1.3.9):** Fixed **Local List**, **Live TV**, **Menu**, and SS IPTV logo overlays appearing inside **My Playlist** sub-screens by restricting `isMain` to the Home title.

### What's New in v1.3.8 (Since v1.3.0)
- **Ad-Free Launch:** Added `AdBlocker.kt`, `WebViewClient.shouldInterceptRequest` filtering, and defensive CSS to remove remote `tv.js` startup video ads and tracking.
- **Home Screen Redesign:** Removed `Open TV` and bottom shortcut code; added SS IPTV logo on `My Playlist`; aligned **My Playlist | Local List | Live TV** in one row with top-right **Menu** and deterministic D-pad navigation.
- **Grid Browsers & M3U Hub:** Upgraded Live TV (**Countries → Channels**) and **Local List** to 4-column `GridView` layouts; **Local List** opens the M3U picker hub first.
- **Side Drawer & OSD Polish:** Added translucent single-line `LiveTvSideDrawer`, Back-key guard, reordered OSD (**`Channels` | `Sources` | `‹ Prev` | `Next ›` | `Pause` | `Close`**), compact source picker popup, and OK-release channel-skip fix.
- **Theme & Reliability:** Unified matte charcoal + teal theme (`TvUiTheme.kt`); hardened `ApplicationBridge`, `ExoMediaPlayer`, `MediaController`, `LocalPlaylistStore`, `LocalHttpServer`, and `UpdateChecker`.

### Installation & Usage Guide
See the **[GitHub Wiki — User Guide (EN)](https://github.com/edizdar/SS-IPTV/wiki/User-Guide-EN)** for full instructions.

1. Download **Hybrid** (`SS-IPTV-Hybrid-v1.3.21-android-universal.apk`) or **Lite** (`SS-IPTV-Lite-v1.3.21-android-universal.apk`) from [GitHub Releases](https://github.com/edizdar/SS-IPTV/releases/latest).
2. Allow **Install unknown apps** and install the APK (both editions can be installed side by side).
3. Launch straight into the ad-free **Home Screen** (**My Playlist**, **Local List**, **Live TV**, and top-right **Menu**).
4. Open **Live TV**, pick a country and channel, then press **OK** during playback to open the OSD for **Channels** (side drawer), **Sources** (picker popup), or **Prev / Next**.
5. Use **Local List** for `.m3u` / `.m3u8` playlists and top-right **Menu** for `TR` / `EN` language, player engine, updates, and ED Apps.

### Build from Source
```bash
git clone https://github.com/edizdar/SS-IPTV.git
cd SS-IPTV
./gradlew testHybridDebugUnitTest testLiteDebugUnitTest assembleHybridDebug assembleLiteDebug
# Windows: .\gradlew.bat testHybridDebugUnitTest testLiteDebugUnitTest assembleHybridDebug assembleLiteDebug
```
Output APKs:
- `app/build/outputs/apk/hybrid/debug/SS-IPTV-Hybrid-v1.3.21-debug.apk`
- `app/build/outputs/apk/lite/debug/SS-IPTV-Lite-v1.3.21-debug.apk`

---

## Geliştirici / Developer & Lisans / License
- **Geliştirici / Developer:** **Erol Dizdar** — [https://www.eroldizdar.tr](https://www.eroldizdar.tr)
- **Lisans / License:** [MIT License](LICENSE)

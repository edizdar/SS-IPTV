# Changelog / Değişiklik Günlüğü

## v1.3.21 — 2027-01-01

### Yeni Özellikler / New Features
- **TR:** Yerel Liste oynatımında OSD `Liste` düğmesi artık Canlı TV'deki gibi sol yanda yarı saydam, dikey ve tek satırlı kanal listesi açıyor (`LiveTvSideDrawer.showLocal`, `Izgara` kısayoluyla tam ekran ızgaraya geçiş).
- **TR:** Yayın sırasında alt OSD gizliyken tek tuş `DPAD_LEFT` ile sol yan şeffaf kanal listesi doğrudan açılır (`DPAD_RIGHT` veya `Geri` ile gizlenir).
- **TR:** Canlı TV son seçilen ülkeyi hafızada tutarak (`FamelackRepository.hasSavedCountryCode`) doğrudan o ülkenin kanal ızgarasında açılır.
- **TR:** Kayıtlı yerel M3U listesi varken `Yerel Liste` karosu dosya seçiciyi atlayıp doğrudan kanal ızgarasını açar (`M3U Ekle / Değiştir` sağ üstte).
- **EN:** Local M3U playback now opens a translucent single-line left side drawer (`LiveTvSideDrawer.showLocal`) matching Live TV, with a `Grid` button to jump back to the full grid.
- **EN:** Pressing `DPAD_LEFT` while the OSD is hidden during playback opens the left side drawer directly (`DPAD_RIGHT` or `Back` hides it).
- **EN:** Live TV remembers the last selected country and opens directly in its channel grid.
- **EN:** Clicking `Local List` with a saved playlist opens the channel grid directly.

### Hata Düzeltmeleri / Bug Fixes
- **TR:** Yeni cihazlarda `SSIPTV Listem` (`type 1`) listesi boşken `tv.js` tarafından gizlenmesi (`0<l.length` / `0<this.getContentCount`) ve sadece sahte mor simge görünmesi düzeltildi.
- **TR:** Yeniden açılışta bomboş ekran sorunu, açılışta erken overlay görünmesi ve `Oynatma Listem` çıkışında 2–3 saniyelik gecikme olay tabanlı `tv.js` kancalarıyla (`__dizdarOnTitle`, `__dizdarOnPreloader`, `__dizdarOnScreen`) giderildi.
- **TR:** Sağ üst araç çubuğunda `Zarf` / `Ayarlar` / `?` / `X` geçişlerinde `Yerel Liste`, `Canlı TV` ve `Menü` öğelerinin kaybolması düzeltildi.
- **TR:** `tv.js` uyarı/modal katmanının (`z-index: 11000`) kartların altında kalması (`z-index: 9000`) ve odak sırasında `Menü` düğmesinin `Yenile` üstüne binmesi düzeltildi.
- **TR:** Kumanda ile `Yerel Liste`'ye geçildiğinde `Yenile` düğmesi etrafında kalan sarı WebView focus çerçevesi (`outline: none !important` + `activeElement.blur()`) kaldırıldı.
- **TR:** Oynatıcı alt OSD'sinde `‹ Önceki` / `Sonraki ›` tıklandığında odağın `Kanallar`/`Liste` düğmesine geri atlaması (`focusList = false`) düzeltildi.
- **TR:** `Oynatma Listem`'den geri dönüşte SS IPTV logosunun çubuk grafiğe dönmesi (`data-dizdar-logo` kilidi) düzeltildi.
- **TR:** `minSdk = 21` (Android 5.0–7.1) uyumluluk düzeltmeleri (`TextViewCompat.setLineHeight`, `Build.VERSION_CODES.N` `contentLengthLong`, `Build.VERSION_CODES.M` `WebResourceError`).
- **EN:** Fixed empty `SSIPTV Playlist` (`type 1`) hiding on new devices, blank relaunch screen, premature/laggy overlays, toolbar focus hiding overlays, modal z-index overlap, `Menu` button overlap, yellow WebView focus ring on `Refresh`, OSD focus jumping back to `Channels`/`List` on `Prev`/`Next`, SS IPTV logo reverting after `Back`, and API 21–27 compatibility checks.

### İyileştirmeler / Improvements
- **TR:** En soldaki mor kart başlığı **`SSIPTV Listem`** (`SSIPTV Playlist`) olarak güncellendi; çubuk grafik ikonu inline SS IPTV SVG logosuyla değiştirildi.
- **TR:** Overlay ikon boyutları `clamp(...)` ile responsive yapıldı; `resize` dinleyicisi eklendi.
- **TR:** `UpdateChecker` Android 8+ `canRequestPackageInstalls()` yönlendirmesi, `LocalHttpServer` socket kopma koruması, `LocalPlaylistStore` `http`/`https` URL doğrulaması ve `MainActivity` `onDestroy()` `removeView` + WebView hata loglaması eklendi.
- **TR:** Yeni `AdBlocker` yamaları için birim testleri eklendi (`BridgeAndUtilsTest.kt`).
- **EN:** Renamed the first purple tile to **SSIPTV Listem** / **SSIPTV Playlist** with an inline SS IPTV SVG logo; made overlay icons responsive with `clamp(...)`; added `canRequestPackageInstalls()` handling, `LocalHttpServer` socket safety, `LocalPlaylistStore` URL validation, WebView error logging, safe `destroy()`, and new unit tests.

## v1.3.12 — 2026-12-27
- **TR/EN:** Settings left menu `Down` navigation from **Information** (`Bilgi`) to **Update** and **ED Apps**, Live TV `Back`/`DPAD` OSD fixes, and overlay isolation inside **My Playlist**.

## v1.3.8 — 2026-12-26
- **TR/EN:** 3-layer ad blocking for remote `tv.js`, 3-tile home row, 4-column Live TV & Local M3U grids, translucent Live TV side drawer, multi-source picker, and matte dark theme.

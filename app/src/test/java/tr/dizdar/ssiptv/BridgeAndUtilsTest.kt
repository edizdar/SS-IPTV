package tr.dizdar.ssiptv

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import tr.dizdar.ssiptv.adblock.AdBlocker
import tr.dizdar.ssiptv.bridge.ApplicationBridge
import tr.dizdar.ssiptv.bridge.DeviceInfoProvider
import tr.dizdar.ssiptv.livetv.FamelackRepository
import tr.dizdar.ssiptv.player.EngineMode
import tr.dizdar.ssiptv.player.MediaController
import tr.dizdar.ssiptv.player.MediaState
import tr.dizdar.ssiptv.playlist.M3uParser
import tr.dizdar.ssiptv.update.VersionComparator

class BridgeAndUtilsTest {

    @Test
    fun escapeJsString_handlesSpecialCharacters() {
        val raw = "a\\b'c\nd\re\tf"
        val escaped = ApplicationBridge.escapeJsString(raw)
        assertEquals("a\\\\b\\'c\\nd\\re\\tf", escaped)
    }

    @Test
    fun buildEventJson_formatsEnvelopeCorrectly() {
        val data = JSONObject().apply {
            put("type", "keyUp")
            put("key", "back")
        }
        val parsed = JSONObject(ApplicationBridge.buildEventJson("system", data))
        assertEquals("system", parsed.getString("type"))
        assertEquals("keyUp", parsed.getJSONObject("data").getString("type"))
        assertEquals("back", parsed.getJSONObject("data").getString("key"))
    }

    @Test
    fun mediaState_matchesOriginalApkConstants() {
        assertEquals(0, MediaState.STATE_STOPPED)
        assertEquals(1, MediaState.STATE_PLAYING)
        assertEquals(2, MediaState.STATE_PAUSED)
        assertEquals(3, MediaState.STATE_CONNECTING)
        assertEquals(4, MediaState.STATE_BUFFERING)
        assertEquals(5, MediaState.STATE_FINISHED)
        assertEquals(6, MediaState.STATE_ERROR)
        assertEquals(7, MediaState.STATE_SUBTITLE)
        assertEquals(8, MediaState.STATE_INFO)
    }

    @Test
    fun deviceInfo_pseudoMacAndFormatValidation() {
        assertEquals("", DeviceInfoProvider.formatMacBytes(byteArrayOf(2, 0, 0, 0, 0, 0)))
        assertEquals("", DeviceInfoProvider.formatMacBytes(byteArrayOf(0, 0, 0, 0, 0, 0)))
        assertEquals(
            "aa:bb:cc:dd:ee:ff",
            DeviceInfoProvider.formatMacBytes(
                byteArrayOf(0xAA.toByte(), 0xBB.toByte(), 0xCC.toByte(), 0xDD.toByte(), 0xEE.toByte(), 0xFF.toByte())
            )
        )

        val mac1 = DeviceInfoProvider.buildPseudoMac("seed-1")
        val mac2 = DeviceInfoProvider.buildPseudoMac("seed-1")
        val mac3 = DeviceInfoProvider.buildPseudoMac("seed-2")
        assertEquals(mac1, mac2)
        assertNotEquals(mac1, mac3)
        assertTrue(mac1.matches(Regex("^[0-9a-f]{2}(:[0-9a-f]{2}){5}$")))
    }

    @Test
    fun versionComparator_comparesSemverProperly() {
        assertTrue(VersionComparator.isNewer("v1.0.1", "1.0.0"))
        assertTrue(VersionComparator.isNewer("1.2.0", "1.1.9"))
        assertFalse(VersionComparator.isNewer("v1.0.0", "1.0.0"))
        assertFalse(VersionComparator.isNewer("0.9.9", "1.0.0"))
    }

    @Test
    fun engineMode_parsesPreferencesSafely() {
        assertEquals(EngineMode.AUTO_HYBRID, EngineMode.fromPref("auto"))
        assertEquals(EngineMode.EXO_ONLY, EngineMode.fromPref("exo"))
        assertEquals(EngineMode.VLC_ONLY, EngineMode.fromPref("vlc"))
        assertEquals(EngineMode.AUTO_HYBRID, EngineMode.fromPref("unknown"))
        assertEquals(EngineMode.AUTO_HYBRID, EngineMode.fromPref(null))
    }

    @Test
    fun resolveUseVlc_respectsFlavorAndMode() {
        // Lite flavor (hasVlc = false) never uses VLC regardless of mode or JS request
        assertFalse(MediaController.resolveUseVlc(false, EngineMode.AUTO_HYBRID, "vlc"))
        assertFalse(MediaController.resolveUseVlc(false, EngineMode.VLC_ONLY, "exo"))
        assertFalse(MediaController.resolveUseVlc(false, EngineMode.EXO_ONLY, "native"))

        // Hybrid flavor (hasVlc = true)
        assertFalse(MediaController.resolveUseVlc(true, EngineMode.AUTO_HYBRID, ""))
        assertFalse(MediaController.resolveUseVlc(true, EngineMode.AUTO_HYBRID, "exo"))
        assertTrue(MediaController.resolveUseVlc(true, EngineMode.AUTO_HYBRID, "vlc"))
        assertTrue(MediaController.resolveUseVlc(true, EngineMode.AUTO_HYBRID, "native"))
        assertTrue(MediaController.resolveUseVlc(true, EngineMode.VLC_ONLY, "exo"))
        assertFalse(MediaController.resolveUseVlc(true, EngineMode.EXO_ONLY, "vlc"))
    }

    @Test
    fun m3uParser_parsesChannelsAndGroupsProperly() {
        val sample = "#EXTM3U\r\n" +
            "#EXTINF:-1 group-title=\"Ulusal\",TRT 1 HD\r\n" +
            "https://example.com/trt1.m3u8\r\n" +
            "\r\n" +
            "#EXTINF:-1,Haber Global\r\n" +
            "http://example.com/haberglobal.ts\r\n" +
            "# Comment line\r\n" +
            "rtsp://example.com/live\r\n"

        val channels = M3uParser.parse(sample)
        assertEquals(3, channels.size)
        assertEquals("TRT 1 HD", channels[0].name)
        assertEquals("Ulusal", channels[0].group)
        assertEquals("https://example.com/trt1.m3u8", channels[0].url)

        assertEquals("Haber Global", channels[1].name)
        assertEquals("", channels[1].group)
        assertEquals("http://example.com/haberglobal.ts", channels[1].url)

        assertEquals("Channel 3", channels[2].name)
        assertEquals("rtsp://example.com/live", channels[2].url)
        assertTrue(M3uParser.parse("").isEmpty())
    }

    @Test
    fun famelackParser_filtersAndPinsTurkeyFirst() {
        val countriesJson = """
            {
              "DE": {"country":"Germany","hasChannels":true,"channelCount":140},
              "AI": {"country":"Anguilla","hasChannels":false,"channelCount":0},
              "TR": {"country":"Turkey","hasChannels":true,"channelCount":176},
              "AZ": {"country":"Azerbaijan","hasChannels":true,"channelCount":25}
            }
        """.trimIndent()
        val countries = FamelackRepository.parseCountriesJson(countriesJson)
        assertEquals(3, countries.size)
        assertEquals("TR", countries[0].code)
        assertEquals("AZ", countries[1].code)
        assertEquals("DE", countries[2].code)

        val channelsJson = """
            [
              {
                "nanoid": "ch1",
                "name": "24 TV",
                "sources": {
                  "streams": [
                    "https://example.com/24tv.m3u8",
                    "https://backup.example.com/24tv.m3u8"
                  ],
                  "youtube": ["https://youtube.com/embed/123"]
                },
                "isGeoBlocked": false
              },
              {
                "nanoid": "ch2",
                "name": "YT Only",
                "sources": {
                  "streams": [],
                  "youtube": ["https://youtube.com/embed/456"]
                },
                "isGeoBlocked": false
              }
            ]
        """.trimIndent()
        val channels = FamelackRepository.parseChannelsJson(channelsJson, "tr")
        assertEquals(1, channels.size)
        assertEquals("24 TV", channels[0].name)
        assertEquals("TR", channels[0].countryCode)
        assertEquals(2, channels[0].streamUrls.size)
    }

    @Test
    fun adBlocker_matchesTvJsUrlOnly() {
        assertTrue(AdBlocker.isTvScriptUrl("https://app.ss-iptv.com/tv.js"))
        assertTrue(AdBlocker.isTvScriptUrl("http://app.ss-iptv.com/tv.js?v=123"))
        assertFalse(AdBlocker.isTvScriptUrl("https://app.ss-iptv.com/other.js"))
        assertFalse(AdBlocker.isTvScriptUrl("https://example.com/tv.js"))
        assertFalse(AdBlocker.isTvScriptUrl(""))
    }

    @Test
    fun adBlocker_blocksAdAndTelemetryHostsAndAllowsCoreHosts() {
        // Blocked ad/tracking URLs
        assertTrue(AdBlocker.isBlockedAdUrl("https://imasdk.googleapis.com/js/sdkloader/ima3.js"))
        assertTrue(AdBlocker.isBlockedAdUrl("https://ads.adfox.ru/12345/getCode"))
        assertTrue(AdBlocker.isBlockedAdUrl("https://an.yandex.ru/system/context.js"))
        assertTrue(AdBlocker.isBlockedAdUrl("https://securepubads.g.doubleclick.net/gampad/ads"))
        assertTrue(AdBlocker.isBlockedAdUrl("https://yastatic.net/pcode/adfox/loader.js"))
        assertTrue(AdBlocker.isBlockedAdUrl("https://vk.com/rtrg?p=123"))
        assertTrue(AdBlocker.isBlockedAdUrl("http://api.ss-iptv.com/log/"))

        // Allowed core SS IPTV & playlist URLs
        assertFalse(AdBlocker.isBlockedAdUrl("https://app.ss-iptv.com/tv.js"))
        assertFalse(AdBlocker.isBlockedAdUrl("https://api.ss-iptv.com/tv/"))
        assertFalse(AdBlocker.isBlockedAdUrl("https://epg.ss-iptv.com/epg.json"))
        assertFalse(AdBlocker.isBlockedAdUrl("https://img.ss-iptv.com/?action=getChannelLogo&id=1"))
        assertFalse(AdBlocker.isBlockedAdUrl("https://cloud-api.yandex.net/v1/disk/public/resources/download"))
        assertFalse(AdBlocker.isBlockedAdUrl("https://raw.githubusercontent.com/famelack/famelack-data/main/tv/countries_metadata.json"))
        assertFalse(AdBlocker.isBlockedAdUrl("http://127.0.0.1:8977/local.m3u"))
        assertFalse(AdBlocker.isBlockedAdUrl("https://stream.example.com/live/channel.m3u8"))
    }

    @Test
    fun adBlocker_patchesTvJsWithArbitraryMinifiedNames() {
        val sample = """
            var x={serviceCall:function(p1,p2,p3,p4,cb){run(p1,cb)},getAdContent:function(d,e,l,o){load(l)},getLoadAdContentHandler:function(ev){if(ev.ok){showAd()}}};
        """.trimIndent()
        val patched = AdBlocker.patchTvJs(sample)
        assertTrue(patched.contains("""if(p1&&"getAd"==p1.action){setTimeout(function(){cb({success:!1,list:[]})},0);return;}"""))
        assertTrue(patched.contains("""null!=d&&null!=e&&d.dispatchEvent(e);return;"""))
        assertTrue(patched.contains("""getLoadAdContentHandler:function(ev){if(!1&&"""))
    }

    @Test
    fun adBlocker_removesShortcutCodeAndOpenTvTile() {
        val sample = """
            showHandler:function(a){this.view.lblInfo.set_text(this.getShortCutInfo(z.getInstance().get_deviceId()));};
            if("home"==a.data.type){this.view.btnNewsSearch.get_glyph().set_frame(2);for(var e=v.get("main.tiles.layout",{}),g=[],h=0;null!=t.field(e,h);)g.push(t.field(e,h++));e=0;for(h=c.length<g.length?c.length:g.length;e<h;){d[e]=g[e++]}}
        """.trimIndent()
        val patched = AdBlocker.patchTvJs(sample)
        assertTrue(patched.contains("""lblInfo.set_text("");"""))
        assertFalse(patched.contains("getShortCutInfo"))
        assertTrue(patched.contains("""window.__dizdarOnScreen&&window.__dizdarOnScreen("home");"""))
        assertTrue(patched.contains("c=c.filter(function(x)"))
        assertTrue(patched.contains("""tl!=="open tv""""))
    }

    @Test
    fun adBlocker_keepsEmptyMyPlaylistAndHooksScreenTransitions() {
        val sample = """
            0<l.length&&(0<=m?this._content[m]={id:h.id,list:l,type:k}:this._content.push({id:h.id,list:l,type:k}))
            if(null!=k&&(k.type==a&&0<this.getContentCount(k.type)||5==a&&0<e.length)){}
            setApplicationTitle:function(a,b){this.get_platform().set_title(a)}
            getShowPreloader:function(a){this.view.get_application().get_preloader().set_visible(a)}
        """.trimIndent()
        val patched = AdBlocker.patchTvJs(sample)
        assertTrue(patched.contains("(1==k||0<l.length)&&("))
        assertTrue(patched.contains("k.type==a&&(1==a||0<this.getContentCount(k.type))"))
        assertTrue(patched.contains("window.__dizdarOnTitle&&window.__dizdarOnTitle(a,b);"))
        assertTrue(patched.contains("window.__dizdarOnPreloader&&window.__dizdarOnPreloader(!!a);"))
    }
}

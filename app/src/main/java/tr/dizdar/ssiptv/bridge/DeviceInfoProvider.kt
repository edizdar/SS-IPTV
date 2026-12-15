package tr.dizdar.ssiptv.bridge

import android.annotation.SuppressLint
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.provider.Settings
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.Inet4Address
import java.net.NetworkInterface
import java.security.MessageDigest
import java.util.Locale
import java.util.UUID

/**
 * Provides device, network, and safe local file information to the SS IPTV web layer.
 */
class DeviceInfoProvider(private val context: Context) {

    companion object {
        private const val PREFS_NAME = "ssiptv_device_prefs"
        private const val KEY_STABLE_MAC = "stable_mac"
        private const val INVALID_MAC_1 = "02:00:00:00:00:00"
        private const val INVALID_MAC_2 = "00:00:00:00:00:00"

        fun formatMacBytes(bytes: ByteArray?): String {
            if (bytes == null || bytes.isEmpty()) return ""
            val formatted = bytes.joinToString(":") { b -> String.format(Locale.US, "%02x", b) }
            return if (formatted == INVALID_MAC_1 || formatted == INVALID_MAC_2) "" else formatted
        }

        fun buildPseudoMac(seed: String): String {
            val digest = MessageDigest.getInstance("SHA-256").digest(seed.toByteArray(Charsets.UTF_8))
            val b0 = (digest[0].toInt() and 0xFC) or 0x02 // locally administered unicast
            return String.format(
                Locale.US,
                "%02x:%02x:%02x:%02x:%02x:%02x",
                b0,
                digest[1].toInt() and 0xFF,
                digest[2].toInt() and 0xFF,
                digest[3].toInt() and 0xFF,
                digest[4].toInt() and 0xFF,
                digest[5].toInt() and 0xFF
            )
        }
    }

    @SuppressLint("HardwareIds")
    private fun getOrCreateStableMac(): String {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val existing = prefs.getString(KEY_STABLE_MAC, null)
        if (!existing.isNullOrBlank()) return existing

        val androidId = runCatching {
            Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID)
        }.getOrNull().orEmpty()

        val seed = if (androidId.isNotBlank() && androidId != "9774d56d682e549c") {
            "ssiptv-$androidId-${context.packageName}"
        } else {
            "ssiptv-${UUID.randomUUID()}"
        }
        val mac = buildPseudoMac(seed)
        prefs.edit().putString(KEY_STABLE_MAC, mac).apply()
        return mac
    }

    fun getNetworkInfo(): String {
        val root = JSONObject()
        val info = JSONObject()
        val list = JSONArray()

        var wirelessMac = ""
        var wiredMac = ""
        var defaultInterface = ""
        var interfaceIndex = -1

        runCatching {
            val interfaces = NetworkInterface.getNetworkInterfaces()
            while (interfaces != null && interfaces.hasMoreElements()) {
                val nif = interfaces.nextElement()
                if (nif.isLoopback) continue

                val hwAddr = formatMacBytes(runCatching { nif.hardwareAddress }.getOrNull())
                val ifaceObj = JSONObject().apply {
                    put("name", nif.name ?: "")
                    put("displayName", nif.displayName ?: "")
                    put("hwaddress", hwAddr)
                    put("index", nif.index)
                    put("isLoopback", nif.isLoopback)
                    put("isUp", nif.isUp)
                    put("isP2P", nif.isPointToPoint)
                    put("isVirtual", nif.isVirtual)
                }

                val addresses = JSONArray()
                for (ia in nif.interfaceAddresses) {
                    val addr = ia.address
                    if (addr is Inet4Address && !addr.isLoopbackAddress) {
                        addresses.put(JSONObject().apply {
                            put("ip", addr.hostAddress ?: "")
                            put("prefix", ia.networkPrefixLength.toInt())
                        })
                        if (defaultInterface.isEmpty() && nif.isUp) {
                            defaultInterface = nif.name ?: ""
                            interfaceIndex = nif.index
                        }
                    }
                }
                ifaceObj.put("addresses", addresses)
                list.put(ifaceObj)

                val lowerName = (nif.name ?: "").lowercase(Locale.US)
                if (hwAddr.isNotEmpty()) {
                    when {
                        lowerName.startsWith("wlan") || lowerName.startsWith("wifi") -> wirelessMac = hwAddr
                        lowerName.startsWith("eth") || lowerName.startsWith("en") -> wiredMac = hwAddr
                    }
                }
            }
        }

        val connectionType = detectConnectionType()
        val fallbackMac = getOrCreateStableMac()
        if (wirelessMac.isEmpty() && connectionType == "wireless") {
            wirelessMac = fallbackMac
        }
        if (wiredMac.isEmpty() && connectionType == "wired") {
            wiredMac = fallbackMac
        }
        if (wirelessMac.isEmpty() && wiredMac.isEmpty()) {
            wirelessMac = fallbackMac
        }

        info.put("list", list)
        info.put("defaultInterface", defaultInterface)
        info.put("defaultGateway", "")
        info.put("dns1", "")
        info.put("dns2", "")
        info.put("interfaceIndex", interfaceIndex)
        info.put("wirelessMAC", wirelessMac)
        info.put("wiredMAC", wiredMac)
        info.put("connectionType", connectionType)

        root.put("success", true)
        root.put("info", info)
        return root.toString()
    }

    private fun detectConnectionType(): String {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return "wireless"
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val net = cm.activeNetwork ?: return "wireless"
            val caps = cm.getNetworkCapabilities(net) ?: return "wireless"
            when {
                caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "wired"
                caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "wireless"
                caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "cellular"
                else -> "wireless"
            }
        } else {
            @Suppress("DEPRECATION")
            when (cm.activeNetworkInfo?.type) {
                ConnectivityManager.TYPE_ETHERNET -> "wired"
                ConnectivityManager.TYPE_WIMAX -> "wimax"
                ConnectivityManager.TYPE_MOBILE -> "cellular"
                else -> "wireless"
            }
        }
    }

    fun getSystemInfo(): String {
        val locale = Locale.getDefault()
        val sys = JSONObject().apply {
            put("model", Build.MODEL ?: "")
            put("board", Build.BOARD ?: "")
            put("bootloader", Build.BOOTLOADER ?: "")
            put("brand", Build.BRAND ?: "")
            put("device", Build.DEVICE ?: "")
            put("hardware", Build.HARDWARE ?: "")
            put("release", Build.VERSION.RELEASE ?: "")
            put("incremental", Build.VERSION.INCREMENTAL ?: "")
            put("user", Build.USER ?: "")
            put("type", Build.TYPE ?: "")
            put("manufacturer", Build.MANUFACTURER ?: "")
            put("id", Build.ID ?: "")
            put("serial", getOrCreateStableMac().replace(":", ""))
            put("fingerprint", Build.FINGERPRINT ?: "")
            put("host", Build.HOST ?: "")
            put("base", Build.VERSION_CODES.BASE)
            put("language", locale.language ?: "en")
            put("country", locale.country ?: "")
            put("appId", context.packageName)
        }
        return JSONObject().apply {
            put("success", true)
            put("systemInfo", sys)
        }.toString()
    }

    /**
     * Reads a text file only from the app's private filesDir or assets, blocking path traversal.
     */
    fun getLoadStringFromFile(path: String): String {
        if (path.isBlank() || path.contains("..")) return ""
        val cleanPath = path.trimStart('/')

        val privateFile = runCatching {
            val base = context.filesDir.canonicalFile
            val target = File(base, cleanPath).canonicalFile
            if (target.path.startsWith(base.path + File.separator) && target.isFile) target else null
        }.getOrNull()

        if (privateFile != null) {
            return runCatching { privateFile.readText(Charsets.UTF_8) }.getOrDefault("")
        }

        return runCatching {
            context.assets.open(cleanPath).bufferedReader(Charsets.UTF_8).use { it.readText() }
        }.getOrDefault("")
    }
}

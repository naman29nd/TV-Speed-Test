package com.clayspeed.tv.network

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.wifi.WifiInfo
import android.net.wifi.WifiManager
import android.os.Build
import com.clayspeed.tv.domain.NetworkSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.CacheControl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.Inet4Address
import java.net.Inet6Address
import java.util.concurrent.TimeUnit

class NetworkInfoProvider(context: Context) {

    private val appContext = context.applicationContext
    private val connectivityManager =
        appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    private val wifiManager =
        appContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager

    fun isConnected(): Boolean {
        val active = connectivityManager.activeNetwork ?: return false
        val caps = connectivityManager.getNetworkCapabilities(active) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    fun getConnectionTypeLabel(): String {
        val active = connectivityManager.activeNetwork ?: return "Disconnected"
        val caps = connectivityManager.getNetworkCapabilities(active) ?: return "Disconnected"
        return when {
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Cellular"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN) -> "VPN"
            else -> "Network"
        }
    }

    @Suppress("DEPRECATION")
    fun captureSnapshot(currentPublicIp: String = "Tap Check to load"): NetworkSnapshot {
        val active = connectivityManager.activeNetwork
        val caps = active?.let { connectivityManager.getNetworkCapabilities(it) }
        val linkProps = active?.let { connectivityManager.getLinkProperties(it) }

        val hasInternet = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
        val isValidated = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true
        val isWifi = caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
        val isEthernet = caps?.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) == true

        val typeLabel = when {
            !hasInternet -> "Disconnected"
            isEthernet -> "Ethernet"
            isWifi -> "Wi-Fi"
            caps?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true -> "Cellular"
            else -> "Connected"
        }

        val addrs = linkProps?.linkAddresses.orEmpty().map { it.address }
        val ipv4 = addrs.firstOrNull { it is Inet4Address && !it.isLoopbackAddress }?.hostAddress
            ?: "Unavailable"
        val ipv6 = addrs.firstOrNull { it is Inet6Address && !it.isLinkLocalAddress && !it.isLoopbackAddress }
            ?.hostAddress
            ?: addrs.firstOrNull { it is Inet6Address && !it.isLoopbackAddress }?.hostAddress
            ?: "Unavailable"

        val dns = linkProps?.dnsServers.orEmpty()
            .mapNotNull { it.hostAddress }
            .distinct()
            .take(3)
            .joinToString(", ")
            .ifBlank { "Unavailable" }

        var ssid = if (isEthernet) "Wired Ethernet" else "Unavailable"
        var rssi: Int? = null
        var signalLabel = if (isEthernet) "Wired (N/A)" else "Unavailable"
        var band = if (isEthernet) "Wired (N/A)" else "Unavailable"
        var linkSpeed: Int? = null

        if (isWifi) {
            val wifiInfo: WifiInfo? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                (caps?.transportInfo as? WifiInfo) ?: wifiManager?.connectionInfo
            } else {
                wifiManager?.connectionInfo
            }

            wifiInfo?.let { info ->
                val rawSsid = info.ssid?.removeSurrounding("\"")
                ssid = when {
                    rawSsid.isNullOrBlank() -> "Unavailable"
                    rawSsid == "<unknown ssid>" || rawSsid == WifiManager.UNKNOWN_SSID ->
                        "Hidden by Android (no location permission)"
                    else -> rawSsid
                }

                if (info.rssi in -120..-1) {
                    rssi = info.rssi
                    signalLabel = when {
                        info.rssi >= -55 -> "Excellent (${info.rssi} dBm)"
                        info.rssi >= -67 -> "Good (${info.rssi} dBm)"
                        info.rssi >= -78 -> "Fair (${info.rssi} dBm)"
                        else -> "Weak (${info.rssi} dBm)"
                    }
                }

                if (info.linkSpeed > 0) {
                    linkSpeed = info.linkSpeed
                }

                val freq = info.frequency
                band = when {
                    freq in 2400..2500 -> "2.4 GHz ($freq MHz)"
                    freq in 4900..5900 -> "5 GHz ($freq MHz)"
                    freq in 5925..7125 -> "6 GHz ($freq MHz)"
                    else -> "Unavailable"
                }
            }
        }

        return NetworkSnapshot(
            isConnected = hasInternet,
            isValidated = isValidated,
            connectionType = typeLabel,
            wifiSsid = ssid,
            localIpv4 = ipv4,
            localIpv6 = ipv6,
            publicIp = currentPublicIp,
            signalStrengthDbm = rssi,
            signalQualityLabel = signalLabel,
            wifiFrequencyBand = band,
            wifiLinkSpeedMbps = linkSpeed,
            dnsServers = dns
        )
    }

    suspend fun fetchPublicIp(httpClient: OkHttpClient): String = withContext(Dispatchers.IO) {
        try {
            val client = httpClient.newBuilder()
                .connectTimeout(5, TimeUnit.SECONDS)
                .readTimeout(5, TimeUnit.SECONDS)
                .build()
            val req = Request.Builder()
                .url("https://api64.ipify.org?format=json")
                .cacheControl(CacheControl.FORCE_NETWORK)
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext "Unavailable"
                val json = JSONObject(resp.body?.string().orEmpty())
                json.optString("ip").ifBlank { "Unavailable" }
            }
        } catch (_: Exception) {
            "Unavailable"
        }
    }

    /**
     * Monitors network loss or transport switching during an active speed test.
     * Returns an unregister lambda.
     */
    fun observeActiveNetworkChanges(
        onLost: () -> Unit,
        onTransportChanged: () -> Unit
    ): () -> Unit {
        val initialNetwork = connectivityManager.activeNetwork
        val initialCaps = initialNetwork?.let { connectivityManager.getNetworkCapabilities(it) }
        val initialWifi = initialCaps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
        val initialEth = initialCaps?.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) == true

        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                if (initialNetwork != null && network != initialNetwork) {
                    onTransportChanged()
                }
            }

            override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
                if (network == initialNetwork) {
                    val nowWifi = caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
                    val nowEth = caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
                    if (nowWifi != initialWifi || nowEth != initialEth) {
                        onTransportChanged()
                    }
                }
            }

            override fun onLost(network: Network) {
                if (network == initialNetwork || connectivityManager.activeNetwork == null) {
                    onLost()
                }
            }
        }

        val request = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()
        connectivityManager.registerNetworkCallback(request, callback)

        return {
            runCatching { connectivityManager.unregisterNetworkCallback(callback) }
        }
    }
}

package com.example.data.network

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class NetworkTransport(val label: String) {
  WIFI("Wi-Fi"),
  ETHERNET("Ethernet"),
  CELLULAR("Cellular"),
  OFFLINE("Offline"),
}

data class NetworkSnapshot(
  val isConnected: Boolean = true,
  val transport: NetworkTransport = NetworkTransport.WIFI,
  val isMetered: Boolean = false,
  val downstreamKbps: Int = 0,
) {
  val recommendedParallelDownloads: Int
    get() =
      when {
        !isConnected -> 0
        transport == NetworkTransport.WIFI || transport == NetworkTransport.ETHERNET -> 3
        !isMetered -> 2
        else -> 1
      }

  val recommendedThreadsPerDownload: Int
    get() =
      when {
        !isConnected -> 1
        transport == NetworkTransport.WIFI || transport == NetworkTransport.ETHERNET -> 4
        !isMetered -> 2
        else -> 1
      }
}

class NetworkMonitor(context: Context) {
  private val connectivityManager: ConnectivityManager? =
    runCatching {
      context.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    }.getOrNull()

  private val _networkState = MutableStateFlow(readCurrentSnapshot())
  val networkState: StateFlow<NetworkSnapshot> = _networkState.asStateFlow()

  private val callback =
    object : ConnectivityManager.NetworkCallback() {
      override fun onAvailable(network: Network) {
        _networkState.value = readCurrentSnapshot()
      }

      override fun onCapabilitiesChanged(
        network: Network,
        networkCapabilities: NetworkCapabilities,
      ) {
        _networkState.value = readCurrentSnapshot()
      }

      override fun onLost(network: Network) {
        _networkState.value = readCurrentSnapshot()
      }
    }

  init {
    runCatching { connectivityManager?.registerDefaultNetworkCallback(callback) }
  }

  fun refresh(): NetworkSnapshot {
    val snap = readCurrentSnapshot()
    _networkState.value = snap
    return snap
  }

  fun unregister() {
    runCatching { connectivityManager?.unregisterNetworkCallback(callback) }
  }

  private fun readCurrentSnapshot(): NetworkSnapshot {
    val cm = connectivityManager ?: return NetworkSnapshot()
    return try {
      val active =
        cm.activeNetwork
          ?: return NetworkSnapshot(
            isConnected = false,
            transport = NetworkTransport.OFFLINE,
            isMetered = true,
          )
      val caps =
        cm.getNetworkCapabilities(active)
          ?: return NetworkSnapshot(
            isConnected = false,
            transport = NetworkTransport.OFFLINE,
            isMetered = true,
          )

      val hasInternet =
        caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
          caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)

      val transport =
        when {
          caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> NetworkTransport.WIFI
          caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> NetworkTransport.ETHERNET
          caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> NetworkTransport.CELLULAR
          hasInternet -> NetworkTransport.WIFI
          else -> NetworkTransport.OFFLINE
        }

      val isMetered = !caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)

      NetworkSnapshot(
        isConnected = hasInternet || transport != NetworkTransport.OFFLINE,
        transport = transport,
        isMetered = isMetered,
        downstreamKbps = caps.linkDownstreamBandwidthKbps,
      )
    } catch (_: Throwable) {
      NetworkSnapshot(isConnected = true, transport = NetworkTransport.WIFI, isMetered = false)
    }
  }
}

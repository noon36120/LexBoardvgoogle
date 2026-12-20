package com.example.data

import android.app.ActivityManager
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.example.model.MemorySnapshot

class MemoryMonitor(private val context: Context) {

  fun snapshot(activeModelRamMb: Int = 0): MemorySnapshot {
    val activityManager =
      context.applicationContext.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
    val info = ActivityManager.MemoryInfo()
    activityManager.getMemoryInfo(info)

    val totalMb = info.totalMem / (1024L * 1024L)
    val availMb = info.availMem / (1024L * 1024L)
    val recommended = when {
      info.lowMemory || availMb < 1400 -> "Tiny"
      availMb < 2600 -> "Base"
      else -> "Small"
    }

    return MemorySnapshot(
      totalRamMb = totalMb,
      availableRamMb = availMb,
      lowMemory = info.lowMemory,
      activeModelRamMb = activeModelRamMb,
      recommendedWhisperTier = recommended,
    )
  }

  fun isInternetAvailable(): Boolean {
    val cm = context.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    val network = cm.activeNetwork ?: return false
    val caps = cm.getNetworkCapabilities(network) ?: return false
    return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
      caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
  }
}

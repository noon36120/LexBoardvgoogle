package com.example.data

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import com.example.model.ClipboardEntry
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

class ClipboardRepository(context: Context) {
  private val appContext = context.applicationContext
  private val clipboardManager =
    appContext.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager

  private val _entries = MutableStateFlow<List<ClipboardEntry>>(emptyList())
  val entries: StateFlow<List<ClipboardEntry>> = _entries.asStateFlow()

  private var historyEnabled: Boolean = true
  private var maxRetention: Int = 20

  fun configure(enabled: Boolean, retentionCount: Int) {
    historyEnabled = enabled
    maxRetention = retentionCount.coerceIn(5, 50)
    if (!enabled) {
      _entries.value = _entries.value.filter { it.isPinned }
    } else {
      trimEntries()
    }
  }

  fun syncFromSystem(): String? {
    val text = runCatching {
      val clip = clipboardManager.primaryClip
      if (clip != null && clip.itemCount > 0) {
        clip.getItemAt(0).coerceToText(appContext)?.toString()
      } else {
        null
      }
    }.getOrNull()

    if (!text.isNullOrBlank()) {
      recordInternal(text)
    }
    return text
  }

  fun readLatest(): String? {
    val systemText = syncFromSystem()
    if (!systemText.isNullOrBlank()) return systemText
    return _entries.value.firstOrNull()?.text
  }

  fun copyToSystem(text: String) {
    if (text.isEmpty()) return
    runCatching {
      clipboardManager.setPrimaryClip(ClipData.newPlainText("LexBoard", text))
    }
    recordInternal(text)
  }

  private fun recordInternal(text: String) {
    if (!historyEnabled) return
    val current = _entries.value
    val existing = current.firstOrNull { it.text == text }
    val updated = if (existing != null) {
      listOf(existing.copy(timestampMillis = System.currentTimeMillis())) +
        current.filterNot { it.id == existing.id }
    } else {
      listOf(
        ClipboardEntry(
          id = UUID.randomUUID().toString(),
          text = text,
          timestampMillis = System.currentTimeMillis(),
          isPinned = false,
        )
      ) + current
    }
    _entries.value = updated.sortedByDescending { it.isPinned }
    trimEntries()
  }

  fun togglePin(id: String) {
    _entries.value = _entries.value
      .map { entry -> if (entry.id == id) entry.copy(isPinned = !entry.isPinned) else entry }
      .sortedWith(compareByDescending<ClipboardEntry> { it.isPinned }.thenByDescending { it.timestampMillis })
  }

  fun delete(id: String) {
    _entries.value = _entries.value.filterNot { it.id == id }
  }

  fun clearUnpinned() {
    _entries.value = _entries.value.filter { it.isPinned }
  }

  fun clearAll() {
    _entries.value = emptyList()
  }

  private fun trimEntries() {
    val pinned = _entries.value.filter { it.isPinned }
    val unpinned = _entries.value.filterNot { it.isPinned }.take(maxRetention)
    _entries.value = pinned + unpinned
  }
}

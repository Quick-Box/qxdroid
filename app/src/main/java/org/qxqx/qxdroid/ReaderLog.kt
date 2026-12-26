package org.qxqx.qxdroid

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.qxqx.qxdroid.si.SiReadOut

/** Where a readout or a device log message comes from. */
enum class ReaderSource(val label: String) {
    USB("USB"),
    BT("BT"),
    TEST("Test"),
}

data class ReadOutLogEntry(
    val timestamp: Long,
    val source: ReaderSource,
    val readOut: SiReadOut,
)

/** Raw data or connection message of an SI reader. */
data class DeviceLogEntry(
    val timestamp: Long,
    val message: String,
)

/** In-memory ring buffer exposed as a [StateFlow]. */
class RingLog<T>(private val capacity: Int) {
    private val _entries = MutableStateFlow<List<T>>(emptyList())
    val entries: StateFlow<List<T>> = _entries.asStateFlow()

    fun add(entry: T) {
        _entries.update { (it + entry).takeLast(capacity) }
    }

    fun clear() {
        _entries.value = emptyList()
    }
}

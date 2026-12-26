package org.qxqx.qxdroid.si

import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import org.qxqx.qxdroid.ConnectionStatus
import org.qxqx.qxdroid.DeviceLogEntry
import org.qxqx.qxdroid.QxService
import org.qxqx.qxdroid.ReaderSource

class SiViewModel : ViewModel() {
    var connectionStatus by mutableStateOf<ConnectionStatus>(ConnectionStatus.Disconnected("Not connected"))
        private set

    private val _deviceLog = MutableStateFlow<List<DeviceLogEntry>>(emptyList())
    val deviceLog: StateFlow<List<DeviceLogEntry>> = _deviceLog.asStateFlow()

    private var qxService: QxService? = null
    private var serviceCollectorsJob: Job? = null

    fun setService(service: QxService) {
        qxService = service
        serviceCollectorsJob?.cancel()
        serviceCollectorsJob = viewModelScope.launch {
            launch {
                service.siConnectionStatus.collectLatest {
                    connectionStatus = it
                }
            }
            launch {
                service.usbDeviceLogEntries.collect { _deviceLog.value = it }
            }
        }
    }

    fun clearDeviceLog() {
        qxService?.clearDeviceLog(ReaderSource.USB)
    }
}

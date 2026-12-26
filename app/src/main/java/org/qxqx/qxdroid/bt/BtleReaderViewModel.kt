package org.qxqx.qxdroid.bt

import android.app.Application

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.qxqx.qxdroid.ConnectionStatus
import org.qxqx.qxdroid.DeviceLogEntry
import org.qxqx.qxdroid.QxService
import org.qxqx.qxdroid.ReaderSource
import org.qxqx.qxdroid.bytesToHex

class BtleReaderViewModel(application: Application) : AndroidViewModel(application) {

    var connectionStatus by mutableStateOf<ConnectionStatus>(ConnectionStatus.Disconnected("Not connected"))
        private set

    var isScanning by mutableStateOf(false)
        private set

    val isBluetoothEnabled: Boolean
        get() = manager.isBluetoothEnabled

    private val _deviceLog = MutableStateFlow<List<DeviceLogEntry>>(emptyList())
    val deviceLog: StateFlow<List<DeviceLogEntry>> = _deviceLog.asStateFlow()

    private var qxService: QxService? = null
    private var deviceLogJob: Job? = null

    fun setService(service: QxService) {
        qxService = service
        deviceLogJob?.cancel()
        deviceLogJob = viewModelScope.launch {
            service.btDeviceLogEntries.collect { _deviceLog.value = it }
        }
    }

    fun clearDeviceLog() {
        qxService?.clearDeviceLog(ReaderSource.BT)
    }

    private val manager = BtleReaderManager(
        context = application.applicationContext,

        onConnectionStatus = { status ->
            connectionStatus = status
            isScanning = status is ConnectionStatus.Connecting &&
                status.progress == "scanning for Reader BT"
        },
        onConnectionLog = { message -> qxService?.logDevice(ReaderSource.BT, message) },
        onRawData = { data -> qxService?.logDevice(ReaderSource.BT, bytesToHex(data)) },
        onReadOut = { readOut -> qxService?.publishReadOut(readOut, ReaderSource.BT) },
    )

    fun startScan() {
        isScanning = true
        manager.startScan()
    }

    fun stopScan() {
        manager.stopScan()
        isScanning = false
    }

    override fun onCleared() {
        manager.stopScan()
        manager.disconnect()
    }
}

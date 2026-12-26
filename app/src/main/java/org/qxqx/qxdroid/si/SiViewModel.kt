package org.qxqx.qxdroid.si

import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import org.qxqx.qxdroid.ConnectionStatus
import org.qxqx.qxdroid.QxService
import java.time.LocalTime

class SiViewModel : ViewModel() {
    val readOutLog = mutableStateListOf<SiReadOut>()
    private val _readOutEvents = MutableSharedFlow<SiReadOut>()
    val readOutEvents = _readOutEvents.asSharedFlow()
    val hexLog = mutableStateListOf<String>()
    
    var connectionStatus by mutableStateOf<ConnectionStatus>(ConnectionStatus.Disconnected("Not connected"))
        private set

    private var qxService: QxService? = null
    private var serviceCollectorsJob: Job? = null

    fun setService(service: QxService) {
        serviceCollectorsJob?.cancel()
        qxService = service
        serviceCollectorsJob = viewModelScope.launch {
            launch {
                service.siConnectionStatus.collectLatest {
                    connectionStatus = it
                }
            }
            launch {
                service.readOutEvents.collect {
                    readOutLog.add(it)
                    _readOutEvents.emit(it)
                }
            }
            launch {
                service.usbHexLog.collect {
                    hexLog.add(it)
                }
            }
        }
    }

    /** Publishes a fake live punch, for testing without SI hardware in debug builds. */
    fun sendTestPunch() {
        val now = SiMillis((LocalTime.now().toNanoOfDay() / 1_000_000).toInt())
        qxService?.publishReadOut(SiReadOut.Punch(SiLivePunch(TEST_CARD_NUMBER, SiPunch(TEST_STATION_CODE, now))))
    }

    fun clearLogs() {
        readOutLog.clear()
        hexLog.clear()
    }

    private companion object {
        const val TEST_STATION_CODE = 42
        const val TEST_CARD_NUMBER = 123456L
    }
}

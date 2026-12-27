package org.qxqx.qxdroid

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.qxqx.qxdroid.si.CardKind
import org.qxqx.qxdroid.si.SiCard
import org.qxqx.qxdroid.si.SiLivePunch
import org.qxqx.qxdroid.si.SiMillis
import org.qxqx.qxdroid.si.SiPunch
import org.qxqx.qxdroid.si.SiReadOut
import java.time.LocalTime

/** Readouts of all the readers (USB and BT). */
class LogViewModel : ViewModel() {
    private val _readOutLog = MutableStateFlow<List<ReadOutLogEntry>>(emptyList())
    val readOutLog: StateFlow<List<ReadOutLogEntry>> = _readOutLog.asStateFlow()

    private var qxService: QxService? = null
    private var serviceCollectorsJob: Job? = null

    fun setService(service: QxService) {
        qxService = service
        serviceCollectorsJob?.cancel()
        serviceCollectorsJob = viewModelScope.launch {
            service.readOutLogEntries.collect { _readOutLog.value = it }
        }
    }

    fun clearLogs() {
        qxService?.clearReadOutLog()
    }

    /** Publishes a fake live punch, for testing without SI hardware in debug builds. */
    fun sendTestPunch() {
        val now = SiMillis((LocalTime.now().toNanoOfDay() / 1_000_000).toInt())
        qxService?.publishReadOut(
            SiReadOut.Punch(SiLivePunch(TEST_CARD_NUMBER, SiPunch(TEST_STATION_CODE, now))),
            ReaderSource.TEST,
        )
    }

    /**
     * Publishes a fake card readout, for testing without SI hardware in debug builds.
     * Check 2 min before start, start 30 min ago, a punch every 6 min, finish now.
     */
    fun sendTestReadCard() {
        val nowSec = LocalTime.now().toSecondOfDay()
        fun minutesAgo(minutes: Int) =
            SiMillis(Math.floorMod(nowSec - minutes * 60, SECONDS_PER_DAY) * 1000)
        val punches = TEST_CONTROL_CODES.mapIndexed { index, code ->
            SiPunch(code, minutesAgo(TEST_RACE_MINUTES - (index + 1) * 6))
        }
        val card = SiCard(
            cardKind = CardKind.fromCardNumber(TEST_CARD_NUMBER),
            cardNumber = TEST_CARD_NUMBER,
            checkTime = minutesAgo(TEST_RACE_MINUTES + 2),
            startTime = minutesAgo(TEST_RACE_MINUTES),
            finishTime = minutesAgo(0),
            punches = punches.toTypedArray(),
        )
        qxService?.publishReadOut(SiReadOut.Card(card), ReaderSource.TEST)
    }

    private companion object {
        const val TEST_STATION_CODE = 42
        const val TEST_CARD_NUMBER = 123456L
        const val TEST_RACE_MINUTES = 30
        val TEST_CONTROL_CODES = listOf(31, 32, 33, 34)
        const val SECONDS_PER_DAY = 24 * 3600
    }
}

package org.qxqx.qxdroid.si

import org.qxqx.qxdroid.bytesFromHex
import org.qxqx.qxdroid.shv.RpcValue
import org.qxqx.qxdroid.timeToString
import java.time.LocalDate

enum class SiCmd(val code: Int) {
    INVALID(0),
    STATION_BEEP(0x06),
    TRANSMIT_RECORD(0xD3),
    GET_CARD_5(0xB1),
    GET_CARD_6(0xE1),
    CARD_DETECTED_5(0xE5),
    CARD_DETECTED_6(0xE6),
    CARD_REMOVED(0xE7),
    CARD_DETECTED_89pt(0xE8),
    SIAC_MEASURE_BATTERY(0xEA),
    GET_CARD_89pt(0xEF),
    ;

    companion object {
        fun fromCode(code: Int): SiCmd =
            entries.firstOrNull { it.code == code } ?: INVALID
    }
}

enum class CardKind(val code: UInt) {
    CARD_5(0u),
    CARD_6(0x55u),
    CARD_8(2u),
    CARD_9(1u),
    CARD_10(15u),
    CARD_11(15u),
    PCARD(4u),
    TCARD(6u),
    SIAC(15u);

    companion object {
        fun fromCode(code: UInt): CardKind? =
            entries.firstOrNull { it.code == code }

        fun fromCardNumber(number: Long): CardKind {
            // see https://docs.sportident.com/products/cards/cards-overview
            if (number < 500000L) {
                return CARD_5
            }
            if (number < 1000000L || (number in 2003000L..<2004000L)) {
                return CARD_6
            }
            if ((number in 2000000L..<2003000L) || (number in 2004000L..<3000000L)) {
                return CARD_8
            }
            if (number in 1000000L .. 2000000L) {
                return CARD_9
            }
            if (number in 4000000L..<5000000L) {
                return PCARD
            }
            if (number in 6000000L..<7000000L) {
                return TCARD
            }
            if (number in 7000000L..<8000000L) {
                return CARD_10
            }
            if (number in 8000000L..<9000000L) {
                return SIAC
            }
            if (number in 9000000L..<10000000L) {
                return CARD_11
            }
            return CARD_5
        }
    }
}

sealed class SiRecCommand()

data class SiCardDetected(
    val command: SiCmd,
    val stationNumber: UInt,
    val cardSerie: Int,
    val cardNumber: Long,
) : SiRecCommand() {
    override fun toString(): String {
        return "Detected: $command, $cardSerie $cardNumber sn: $stationNumber"
    }
}

data class SiCardRemoved(
    val stationNumber: UInt,
    val cardSerie: Int,
    val cardNumber: Long,
) : SiRecCommand() {
    override fun toString(): String {
        return "Removed: $cardSerie $cardNumber sn: $stationNumber"
    }
}

/**
 * Live punch sent by a station in autosend mode (transmit record, command 0xD3).
 */
data class SiLivePunch(
    val cardNumber: Long,
    val punch: SiPunch,
) : SiRecCommand() {
    fun toRpcValue(): RpcValue {
        return RpcValue.Map(
            mapOf(
                "cardNumber" to RpcValue.Int(cardNumber),
                "code" to RpcValue.Int(punch.code),
                "time" to timeToRpcValue(punch.time),
            )
        )
    }

    override fun toString(): String {
        return "Punch: card $cardNumber code: ${punch.code} time: ${timeToString(punch.time)}"
    }
}

private fun timeToRpcValue(time: SiMillis?): RpcValue = time?.toRpcValue() ?: RpcValue.Null()

/** [time] is `null` if there is none. */
data class SiPunch(
    val code: Int,
    val time: SiMillis?,
) {
    fun toRpcValue(): RpcValue {
        return RpcValue.Map(
            mapOf(
                "code" to RpcValue.Int(code),
                "time" to timeToRpcValue(time),
            )
        )
    }
}

data class SiacBatteryStatus(
    val voltage: Double,
    val isLow: Boolean,
    val replaceDate: LocalDate,
) {
    fun toRpcValue(): RpcValue {
        return RpcValue.Map(
            mapOf(
                "voltage" to RpcValue.Double(voltage),
                "isLow" to RpcValue.Bool(isLow),
                "replaceDate" to RpcValue.String(replaceDate.toString()),
            )
        )
    }
}
/** Times are `null` if the card does not have them. */
data class SiCard(
    val cardKind: CardKind,
    val cardNumber: Long,
    val checkTime: SiMillis?,
    val startTime: SiMillis?,
    val finishTime: SiMillis?,
    val punches: Array<SiPunch>,
) : SiRecCommand() {
    var baterry: SiacBatteryStatus? = null

    fun toRpcValue(): RpcValue {
        return RpcValue.Map(
            mapOf(
                "cardKind" to RpcValue.String(cardKind.toString()),
                "cardNumber" to RpcValue.Int(cardNumber),
                "checkTime" to timeToRpcValue(checkTime),
                "startTime" to timeToRpcValue(startTime),
                "finishTime" to timeToRpcValue(finishTime),
                "punches" to RpcValue.List(punches.map { punch ->
                    punch.toRpcValue()
                }),
                "battery" to (baterry?.toRpcValue() ?: RpcValue.Null()),
            )
        )
    }

    override fun toString(): String {
        var punchesStr = ""
        var no = 0
        punches.forEach { punch ->
            run {
                no += 1
                punchesStr += "\n%4d. %4d    %s".format(no, punch.code,
                    timeToString(punch.time)
                )
            }
        }
        return """---------------------------
SI CARD $cardNumber
checkTime: ${timeToString(checkTime)}
startTime: ${timeToString(startTime)}
finishTime: ${timeToString(finishTime)}
$punchesStr
---------------------------
"""
    }
}

/**
 * Card readout in the qxeventd `ReadCard` format, the `card` field of the `eventctl:pushReadCard` param.
 * Times are milliseconds since midnight, times the card does not have are omitted.
 */
fun SiCard.toQxReadCard(): RpcValue {
    val card = mutableMapOf<String, RpcValue>("cardNumber" to RpcValue.Int(cardNumber))
    checkTime?.let { card["checkTime"] = it.toRpcValue() }
    startTime?.let { card["startTime"] = it.toRpcValue() }
    finishTime?.let { card["finishTime"] = it.toRpcValue() }
    // qxeventd requires a time for each punch, punches without time are not sent
    card["punches"] = RpcValue.List(punches.mapNotNull { punch ->
        punch.time?.let { time ->
            RpcValue.Map(mapOf("code" to RpcValue.Int(punch.code.toLong()), "time" to time.toRpcValue()))
        }
    })
    return RpcValue.Map(card)
}

/**
 * Live punch in the qxeventd `LivePunch` format, the `punch` field of the `eventctl:pushLivePunch` param.
 * Time is milliseconds since midnight, `null` if the punch has no time, qxeventd requires it.
 */
fun SiLivePunch.toQxLivePunch(): RpcValue? {
    val time = punch.time ?: return null
    return RpcValue.Map(
        mapOf(
            "cardNumber" to RpcValue.Int(cardNumber),
            "code" to RpcValue.Int(punch.code.toLong()),
            "time" to time.toRpcValue(),
        )
    )
}

data class GetSiCardResp(
    val command: SiCmd,
    val stationNumber: Int,
    val blockNumber: Int,
    val data: ByteArray
) : SiRecCommand()

class SiacMeasureBatteryVoltageResp() : SiRecCommand()

private fun parseDataLayoutCardDetectedRemoved(data: ByteArray): Triple<Int, UInt, Long> {
    // Assumed layout: [stationNumber: 2 bytes BE, cardNumber: 4 bytes BE]
    if (data.size != 6) {
        throw IllegalArgumentException("Data length must be 6 bytes")
    }

    val stationNumber = (data[0].toUInt() and 0xFFu shl 8) or (data[1].toUInt() and 0xFFu)

    val cardSerie = (data[2].toUInt() and 0xFFu).toInt()
    val cardNumber = ((data[5].toUInt() and 0xFFu)) or
            ((data[4].toUInt() and 0xFFu) shl 8) or
            ((data[3].toUInt() and 0xFFu) shl 16)

    return Triple(cardSerie, stationNumber, cardNumber.toLong())
}

/** Card number from SI3..SI0 bytes, SI-Card 5 numbers are encoded as series * 100000 + number. */
private fun decodeCardNumber(data: ByteArray, offset: Int): Long {
    val number = getUInt24(data, offset + 1).toLong()
    if (number < 500000L) {
        val series = getUByte(data, offset + 1).toInt()
        val cardNumber = getUInt16(data, offset + 2).toLong()
        return if (series < 2) cardNumber else series * 100000L + cardNumber
    }
    return number
}

private fun parseLivePunch(data: ByteArray): SiLivePunch {
    // CN1, CN0, SI3, SI2, SI1, SI0, TD, TH, TL, TSS, MEM2, MEM1, MEM0
    if (data.size < 9) {
        throw IllegalArgumentException("Transmit record data length must be at least 9 bytes")
    }
    val stationCode = getUInt16(data, 0).toInt()
    val cardNumber = decodeCardNumber(data, 2)
    val td = getUByte(data, 6).toInt()
    // TH, TL is 12h time, TD bit 0 is set for PM
    val time12h = SiMillis.fromSiSeconds(getUInt16(data, 7).toInt())
    // TSS is the fraction of a second in 1/256 sec, if the station sends it
    val fractionMs = if (data.size > 9) getUByte(data, 9).toInt() * 1000 / 256 else 0
    val time = time12h?.let { SiMillis(it.msec + (td and 1) * SiMillis.MSEC_PER_DAY / 2 + fractionMs) }
    return SiLivePunch(cardNumber, SiPunch(stationCode, time))
}

fun toSiRecCommand(frame: SiDataFrame): SiRecCommand {
    return when (val command = SiCmd.fromCode(frame.command)) {
        SiCmd.TRANSMIT_RECORD -> parseLivePunch(frame.data)
        SiCmd.CARD_REMOVED -> {
            val (cardSerie, stationNumber, cardNumber) = parseDataLayoutCardDetectedRemoved(frame.data)
            SiCardRemoved( stationNumber, cardSerie, cardNumber)
        }
        SiCmd.CARD_DETECTED_5, SiCmd.CARD_DETECTED_6, SiCmd.CARD_DETECTED_89pt -> {
            val (cardSerie, stationNumber, cardNumber) = parseDataLayoutCardDetectedRemoved(frame.data)
            SiCardDetected(command, stationNumber, cardSerie, cardNumber)
        }
        SiCmd.GET_CARD_5 -> {
            // STX, 0xB1, 0x82,
            // CN1, CN0,
            // 128 byte,
            // CRC1, CRC0, ETX
            if (frame.data.size != 128 + 2) {
                throw IllegalArgumentException("Data length must be 130 bytes")
            }
            val stationNumber = getUInt16(frame.data, 0).toInt()
            val data = frame.data.sliceArray(2..129)
            assert(data.size == 128)
            GetSiCardResp(command, stationNumber, 0, data)
        }
        SiCmd.GET_CARD_6, SiCmd.GET_CARD_89pt -> {
            // STX, 0xEF, 0x83,
            // CN1, CN0,
            // BN
            // 128 byte,
            // CRC1, CRC0, ETX
            if (frame.data.size != 128 + 3) {
                throw IllegalArgumentException("Data length must be 131 bytes")
            }
            val stationNumber = getUInt16(frame.data, 0).toInt()
            val blockNumber = getUByte(frame.data, 2).toInt()
            val data = frame.data.sliceArray(3..130)
            assert(data.size == 128)
            GetSiCardResp(command, stationNumber, blockNumber, data)
        }
        SiCmd.SIAC_MEASURE_BATTERY -> {
            SiacMeasureBatteryVoltageResp()
        }
        else -> throw IllegalArgumentException("Unknown command 0x${frame.command.toString(16)}")
    }
}

sealed class SiSendCommand(val command: SiCmd) {
    abstract fun toSiFrame(): SiDataFrame

    override fun toString(): String {
        return toSiFrame().toString()
    }
}

open class SiacMeasureBatteyVoltage(
) : SiSendCommand(SiCmd.SIAC_MEASURE_BATTERY) {
    override fun toSiFrame(): SiDataFrame {
        // 02 EA 05 7E 05 05 05 05 B2 31 03 - EA - PROBABLY SIAC battery measurement request
        return SiDataFrame(command.code, bytesFromHex("7E 05 05 05 05"))
    }
}

open class GetSiCardBlock(
    cmd: SiCmd,
    val blockNumber: Byte,
) : SiSendCommand(cmd) {
    override fun toSiFrame(): SiDataFrame {
        return SiDataFrame(command.code, byteArrayOf(blockNumber))
    }
}

// STX, 0xB1, 0x00, CRC1, CRC0, ETX
class GetSiCard5Rq() : GetSiCardBlock(SiCmd.GET_CARD_5, 0)

// STX, 0xE1, 0x01, BN, CRC1, CRC0, ETX
class GetSiCard6Rq(
    blockNumber: Byte
) : GetSiCardBlock(SiCmd.GET_CARD_6, blockNumber)

// STX, 0xEF, 0x01, BN, CRC1, CRC0, ETX
class GetSiCard89ptRq(
    blockNumber: Int
) : GetSiCardBlock(SiCmd.GET_CARD_89pt, blockNumber.toByte())

class StationBeepRq() : SiSendCommand(SiCmd.STATION_BEEP) {
    override fun toSiFrame(): SiDataFrame {
        return SiDataFrame(command.code, bytesFromHex(""))
    }
}

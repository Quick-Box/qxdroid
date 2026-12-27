package org.qxqx.qxdroid

import org.json.JSONArray
import org.json.JSONObject
import org.qxqx.qxdroid.shv.RpcValue
import org.qxqx.qxdroid.si.SiReadOut
import java.math.BigDecimal
import java.time.Instant
import java.time.OffsetDateTime
import java.time.ZoneId

/** Indented JSON array of the readout log entries. */
fun List<ReadOutLogEntry>.toJson(): String =
    JSONArray(map { it.toJsonObject() }).toString(2)

/**
 * `{"timestamp": ISO date time, "source": "USB"|"BT"|"Test", "type": ..., "data": readout}`,
 * the data is the same as published to SHV.
 */
private fun ReadOutLogEntry.toJsonObject(): JSONObject = JSONObject().apply {
    put("timestamp", OffsetDateTime.ofInstant(Instant.ofEpochMilli(timestamp), ZoneId.systemDefault()).toString())
    put("source", source.label)
    put("type", when (readOut) {
        is SiReadOut.Card -> "card"
        is SiReadOut.Punch -> "punch"
        is SiReadOut.CardDetected -> "detected"
        is SiReadOut.CardRemoved -> "removed"
    })
    put("data", readOut.toRpcValue().toJsonValue())
}

/** Converts to a value accepted by [JSONObject.put] and [JSONArray.put]. */
private fun RpcValue.toJsonValue(): Any = when (this) {
    is RpcValue.Null -> JSONObject.NULL
    is RpcValue.Bool -> value
    is RpcValue.Int -> value
    is RpcValue.UInt -> if (value <= Long.MAX_VALUE.toULong()) value.toLong() else value.toString()
    is RpcValue.Double -> value
    is RpcValue.String -> value
    is RpcValue.Blob -> bytesToHex(value)
    is RpcValue.List -> JSONArray(value.map { it.toJsonValue() })
    is RpcValue.Map -> JSONObject().also { obj -> value.forEach { (k, v) -> obj.put(k, v.toJsonValue()) } }
    is RpcValue.IMap -> JSONObject().also { obj -> value.forEach { (k, v) -> obj.put(k.toString(), v.toJsonValue()) } }
    is RpcValue.Decimal -> BigDecimal.valueOf(mantissa).scaleByPowerOfTen(exponent)
    is RpcValue.DateTime -> toJavaDateTime().toString()
}

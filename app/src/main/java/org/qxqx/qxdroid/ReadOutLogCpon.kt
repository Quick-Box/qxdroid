package org.qxqx.qxdroid

import org.qxqx.qxdroid.shv.RpcValue
import org.qxqx.qxdroid.shv.toCponIndented
import org.qxqx.qxdroid.si.SiReadOut
import java.util.TimeZone

/** Indented CPON list of the readout log entries. */
fun List<ReadOutLogEntry>.toCpon(): String =
    RpcValue.List(map { it.toRpcValue() }).toCponIndented()

/**
 * `{"timestamp": date time, "source": "USB"|"BT"|"Test", "type": ..., "data": readout}`,
 * the data is the same as published to SHV.
 */
private fun ReadOutLogEntry.toRpcValue(): RpcValue = RpcValue.Map(
    mapOf(
        "timestamp" to RpcValue.DateTime(timestamp, TimeZone.getDefault().getOffset(timestamp) / 60_000),
        "source" to RpcValue.String(source.label),
        "type" to RpcValue.String(
            when (readOut) {
                is SiReadOut.Card -> "card"
                is SiReadOut.Punch -> "punch"
                is SiReadOut.CardDetected -> "detected"
                is SiReadOut.CardRemoved -> "removed"
            }
        ),
        "data" to readOut.toRpcValue(),
    )
)

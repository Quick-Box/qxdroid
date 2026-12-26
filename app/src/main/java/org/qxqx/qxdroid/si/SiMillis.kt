package org.qxqx.qxdroid.si

import org.qxqx.qxdroid.shv.RpcValue

/** Time of day in msec since midnight, mirrors `SiMillis` of qxeventd. A missing time is `null`. */
@JvmInline
value class SiMillis(val msec: Int) : Comparable<SiMillis> {
    override fun compareTo(other: SiMillis): Int = msec.compareTo(other.msec)

    /** Time elapsed since [earlier], over midnight if [earlier] is later in the day. */
    fun since(earlier: SiMillis): SiMillis {
        val diff = msec - earlier.msec
        return SiMillis(if (diff < 0) diff + MSEC_PER_DAY else diff)
    }

    fun toRpcValue(): RpcValue = RpcValue.Int(msec.toLong())

    /** `HH:MM:SS`, with `.mmm` appended if there is a fraction of a second. */
    override fun toString(): String {
        val time = msec / 1000
        val hms = "%02d:%02d:%02d".format((time / 3600) % 24, (time / 60) % 60, time % 60)
        val fraction = msec % 1000
        return if (fraction == 0) hms else "$hms.%03d".format(fraction)
    }

    companion object {
        const val MSEC_PER_DAY = 24 * 3600 * 1000

        /** Raw SI time value of stations and cards meaning there is no time. */
        const val SI_NO_TIME = 0xEEEE

        /** Converts the raw SI time in seconds, `null` for [SI_NO_TIME]. */
        fun fromSiSeconds(seconds: Int): SiMillis? = if (seconds == SI_NO_TIME) null else SiMillis(seconds * 1000)
    }
}

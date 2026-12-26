package org.qxqx.qxdroid

import org.qxqx.qxdroid.si.SiMillis
import java.security.MessageDigest

// This function is now available anywhere in the project
fun bytesToHex(bytes: ByteArray): String {
    return bytes.joinToString("") { "%02x".format(it).uppercase() }
}

fun bytesFromHex(hexString: String): ByteArray {
    val hexstr = hexString.replace(Regex("\\s"), "")
    require(hexstr.length % 2 == 0) { "Hex string must have an even length" }
    return hexstr.chunked(2)
        .map { it.toInt(16).toByte() }
        .toByteArray()
}

/** Formats the time of day as `HH:MM:SS[.mmm]`, `--:--:--` if there is no time. */
fun timeToString(time: SiMillis?): String = time?.toString() ?: "--:--:--"

fun sha1(input: String): String {
    val digest = MessageDigest.getInstance("SHA-1")
    val hash = digest.digest(input.toByteArray())
    return hash.joinToString("") { "%02x".format(it) }
}


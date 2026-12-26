package org.qxqx.qxdroid

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val deviceLogTimeFormat = object : ThreadLocal<SimpleDateFormat>() {
    override fun initialValue() = SimpleDateFormat("HH:mm:ss.SSS", Locale.getDefault())
}

/** Formats a log entry timestamp as `HH:mm:ss.SSS`. */
fun logTimestampToString(timestamp: Long): String = deviceLogTimeFormat.get()!!.format(Date(timestamp))

fun DeviceLogEntry.format(): String = "${logTimestampToString(timestamp)} $message"

/** Scrolling list of a reader's raw data and connection messages, follows the newest entry. */
@Composable
fun DeviceLog(
    entries: List<DeviceLogEntry>,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    LaunchedEffect(entries.size) {
        if (entries.isNotEmpty()) {
            listState.animateScrollToItem(entries.lastIndex)
        }
    }
    LazyColumn(modifier = modifier, state = listState) {
        items(entries) { entry ->
            Text(
                text = entry.format(),
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
            )
        }
    }
}

fun shareDeviceLog(context: Context, entries: List<DeviceLogEntry>) {
    shareText(context, entries.joinToString("\n") { it.format() })
}

/** Opens the system share sheet with plain [text]. */
fun shareText(context: Context, text: String) {
    val sendIntent = Intent().apply {
        action = Intent.ACTION_SEND
        putExtra(Intent.EXTRA_TEXT, text)
        type = "text/plain"
    }
    context.startActivity(Intent.createChooser(sendIntent, null))
}

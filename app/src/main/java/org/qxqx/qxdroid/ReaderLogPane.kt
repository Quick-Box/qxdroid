package org.qxqx.qxdroid

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.qxqx.qxdroid.si.CardKind
import org.qxqx.qxdroid.si.SiReadOut
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ReaderLogPane(
    viewModel: LogViewModel,
    modifier: Modifier = Modifier,
) {
    val readOutLog by viewModel.readOutLog.collectAsState()

    var isMenuExpanded by remember { mutableStateOf(false) }
    val readOutLogState = rememberLazyListState()
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val fileTimestampFormat = remember { SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US) }

    LaunchedEffect(readOutLog.size) {
        if (readOutLog.isNotEmpty()) {
            readOutLogState.animateScrollToItem(readOutLog.lastIndex)
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Card Readout",
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            Box {
                IconButton(onClick = { isMenuExpanded = true }) {
                    Icon(imageVector = Icons.Default.Menu, contentDescription = "Menu")
                }
                DropdownMenu(
                    expanded = isMenuExpanded,
                    onDismissRequest = { isMenuExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Share Log") },
                        onClick = {
                            isMenuExpanded = false
                            shareText(context, readOutLog.joinToString("\n") { it.format() })
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Share Log JSON") },
                        onClick = {
                            isMenuExpanded = false
                            val log = readOutLog
                            val fileName = "readout-log-${fileTimestampFormat.format(Date())}.json"
                            coroutineScope.launch {
                                shareFile(context, fileName, "application/json") { log.toJson() }
                            }
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Clear Log") },
                        onClick = {
                            isMenuExpanded = false
                            viewModel.clearLogs()
                        }
                    )
                    if (BuildConfig.DEBUG) {
                        DropdownMenuItem(
                            text = { Text("Test Punch") },
                            onClick = {
                                isMenuExpanded = false
                                viewModel.sendTestPunch()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Test Read Card") },
                            onClick = {
                                isMenuExpanded = false
                                viewModel.sendTestReadCard()
                            }
                        )
                    }
                }
            }
        }
        HorizontalDivider()
        ReadActivityLog(
            log = readOutLog,
            listState = readOutLogState,
            modifier = Modifier.weight(1f),
        )
    }
}

private fun ReadOutLogEntry.format(): String =
    "${logTimestampToString(timestamp)} [${source.label}] ${readOut.describe()}"

private fun SiReadOut.describe(): String = when (this) {
    is SiReadOut.Card -> card.toString()
    is SiReadOut.Punch -> punch.toString()
    is SiReadOut.CardDetected -> command.toString()
    is SiReadOut.CardRemoved -> command.toString()
}

@Composable
fun ReadActivityLog(
    log: List<ReadOutLogEntry>,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState()
) {
    var expandedItemIndex by rememberSaveable { mutableStateOf<Int?>(null) }

    LazyColumn(modifier = modifier, state = listState) {
        itemsIndexed(log) { index, entry ->
            val activity = entry.readOut
            val source = entry.source.label
            Column(
                modifier = Modifier
                    .background(if (index % 2 == 0)
                        Color.Transparent
                    else
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    )
            ) {
                when (activity) {
                    is SiReadOut.Card -> {
                        val card = activity.card
                        val isExpanded = expandedItemIndex == index

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    expandedItemIndex = if (isExpanded) null else index
                                }
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                Text(
                                    text = "Card ${card.cardNumber}",
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "$source ${card.cardKind}"
                                )
                            }
                            Text(
                                text = "Start: ${timeToString(card.startTime)}, Finish: ${timeToString(card.finishTime)}, Check: ${timeToString(card.checkTime)}"
                            )

                            if (isExpanded) {
                                Spacer(modifier = Modifier.height(8.dp))
                                card.punches.forEachIndexed { punchIndex, punch ->
                                    val prevTime = if (punchIndex == 0) card.startTime else card.punches[punchIndex - 1].time
                                    val diffTime = prevTime?.let { prev -> punch.time?.since(prev) }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${punchIndex + 1}.",
                                            modifier = Modifier.width(32.dp)
                                        )
                                        Text(
                                            text = "${punch.code}",
                                            modifier = Modifier.width(48.dp)
                                        )
                                        Text(
                                            text = timeToString(punch.time),
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = timeToString(diffTime),
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                                if (card.baterry != null) {
                                    Text(
                                        text = "Battery: ${"%.2f".format(card.baterry!!.voltage)}V, Low: ${card.baterry!!.isLow}"
                                    )
                                    Text(
                                        text = "Battery replace date: ${card.baterry!!.replaceDate}"
                                    )
                                }
                            }
                        }
                    }
                    is SiReadOut.CardDetected -> {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Text(
                                text = "Detected ${activity.command.cardNumber}",
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "$source ${CardKind.fromCardNumber(activity.command.cardNumber)}"
                            )
                        }
                    }
                    is SiReadOut.CardRemoved -> {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Text(
                                text = "Removed ${activity.command.cardNumber}",
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "$source ${CardKind.fromCardNumber(activity.command.cardNumber)}"
                            )
                        }
                    }
                    is SiReadOut.Punch -> {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Text(
                                text = activity.toString(),
                                modifier = Modifier.weight(1f)
                            )
                            Text(text = source)
                        }
                    }
                }
                HorizontalDivider()
            }
        }
    }
}

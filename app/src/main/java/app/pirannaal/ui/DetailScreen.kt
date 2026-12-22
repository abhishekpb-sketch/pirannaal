package app.pirannaal.ui

import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.unit.sp
import android.content.Intent
import androidx.compose.foundation.background
import app.pirannaal.ui.theme.LocalWorld
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.pirannaal.R
import app.pirannaal.astro.Malayalam
import app.pirannaal.domain.OccType
import app.pirannaal.domain.ReminderPlan
import app.pirannaal.domain.Zodiac
import java.time.temporal.ChronoUnit
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue

@Composable
fun DetailScreen(vm: MainViewModel, id: Long, nav: Nav) {
    val ctx = LocalContext.current
    val all by vm.allEvents.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val calc by vm.calc.collectAsStateWithLifecycle()
    val today by vm.today.collectAsStateWithLifecycle()
    val labels = rememberLabels(settings)
    val event = all?.firstOrNull { it.id == id }
    var confirmDelete by remember { mutableStateOf(false) }
    var showHow by rememberSaveable { mutableStateOf(false) }
    var showLater by rememberSaveable { mutableStateOf(false) }

    if (all != null && event == null) {
        LaunchedEffect(Unit) { nav.back() }
        return
    }
    event ?: return

    // Worked out with the page rather than a frame or two later, when it would arrive mid-slide and make the
    // page lay itself out again.
    val upcoming = remember(event, calc, today) { calc.occ.upcoming(event, today, 5) }
    val nextDate = upcoming.firstOrNull { it.type == OccType.DATE }
    val nextPir = upcoming.firstOrNull { it.type == OccType.PIRANNAAL }

    Scaffold(topBar = {
        BackTopBar("", onBack = { nav.back() }) {
            IconButton(onClick = {
                val text = buildString {
                    append(event.name)
                    nextDate?.let { append("\n").append(labels.title(it)).append(" — ").append(labels.dateFull(it.date)) }
                    nextPir?.let { append("\n").append(labels.title(it)).append(" (").append(labels.starInMonth(event.star!!, event.malMonth!!)).append(") — ").append(labels.dateFull(it.date)) }
                }
                ctx.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text), null))
            }) { Icon(Icons.Outlined.Share, stringResource(R.string.share)) }
            IconButton(onClick = { nav.edit(event.id, null) }) { Icon(Icons.Outlined.Edit, stringResource(R.string.edit)) }
            if (event.deletedAt == null) IconButton(onClick = { confirmDelete = true }) { Icon(Icons.Outlined.Delete, stringResource(R.string.delete)) }
        }
    }) { pad ->
        LazyColumn(Modifier.padding(pad).fillMaxSize(), contentPadding = PaddingValues(bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                val w = LocalWorld.current
                Column(
                    Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 12.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        EventBadge(event.color, event.initial, event.hasPirannaal && settings.malayalam, 68.dp, photoOf = event.id)
                        Spacer(Modifier.width(18.dp))
                        Column(Modifier.weight(1f)) {
                            Text(event.name, style = MaterialTheme.typography.headlineLarge, color = w.ink)
                            Text(labels.kind(event), style = MaterialTheme.typography.titleSmall, color = w.muted)
                        }
                    }
                    // The nearest day leads the page, as on the home screen: how long to go, large and in ink, and
                    // whose day it is.
                    val lead = listOfNotNull(nextDate, nextPir).minByOrNull { it.date }
                    if (lead != null) {
                        val type = MaterialTheme.typography
                        val d = ChronoUnit.DAYS.between(today, lead.date).toInt()
                        Column(Modifier.padding(top = 22.dp)) {
                            if (d == 0) Text(labels.relative(0), style = type.headlineLarge, color = w.ink)
                            else CountLine(d.toString(), type.displayMedium, ctx.resources.getQuantityString(R.plurals.days_unit, d), type.titleLarge, w.ink)
                            Text(
                                labels.title(lead) + SEP + labels.dateNoYear(lead.date).replace(' ', '\u00A0'),
                                style = type.bodyMedium, color = w.muted,
                            )
                        }
                    }
                    val phone = event.phone
                    if (!phone.isNullOrBlank()) {
                        Spacer(Modifier.height(16.dp))
                        // Three equal tiles, label under the icon: a long label shrinks a little, it never wraps.
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            ReachTile(Icons.AutoMirrored.Outlined.Chat, stringResource(R.string.whatsapp), Modifier.weight(1f), primary = true) { app.pirannaal.io.Reach.whatsApp(ctx, phone) }
                            ReachTile(Icons.Outlined.Call, stringResource(R.string.call), Modifier.weight(1f)) { app.pirannaal.io.Reach.call(ctx, phone) }
                            ReachTile(Icons.Outlined.Sms, stringResource(R.string.message), Modifier.weight(1f)) { app.pirannaal.io.Reach.sms(ctx, phone) }
                        }
                    }
                    // When this person's dates will be announced, so there are no surprises (or missed gifts).
                    Spacer(Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.Top) {
                        Icon(
                            if (event.notify) Icons.Outlined.Notifications else Icons.Outlined.NotificationsOff, null,
                            Modifier.padding(top = 1.dp).size(16.dp), tint = w.muted,
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (!event.notify) stringResource(R.string.reminders_off_person)
                            else labels.leads(ReminderPlan.leadsFor(event, settings.remindLeads)),
                            style = MaterialTheme.typography.bodySmall, color = w.muted,
                        )
                    }
                }
            }

            if (event.hasDate) item {
                InfoCard(Modifier.padding(horizontal = 16.dp)) {
                    Text(stringResource(if (settings.malayalam) R.string.english_date else R.string.date_plain), style = MaterialTheme.typography.titleSmall, color = LocalWorld.current.muted)
                    Spacer(Modifier.height(6.dp))
                    val dateText = event.fullDate?.let { labels.dateFull(it) } ?: labels.dayMonth(java.time.LocalDate.of(2000, event.month!!, event.day!!))
                    Text(dateText, style = MaterialTheme.typography.titleMedium)
                    nextDate?.let { o ->
                        Spacer(Modifier.height(10.dp))
                        NextLine(labels.title(o), labels.dateFull(o.date), labels.relative(ChronoUnit.DAYS.between(today, o.date).toInt()))
                    }
                    if (!event.trackDate) Text(stringResource(R.string.not_reminded), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (settings.showZodiac || settings.showChineseZodiac) {
                        Spacer(Modifier.height(10.dp))
                        if (settings.showZodiac) {
                            val z = Zodiac.western(event.month!!, event.day!!)
                            Text("${z.symbol}  ${z.name}", style = MaterialTheme.typography.bodyMedium)
                        }
                        if (settings.showChineseZodiac && event.year != null) {
                            val z = Zodiac.chinese(event.year, event.month!!, event.day!!)
                            Text("${z.symbol}  ${stringResource(R.string.chinese_year_of, z.name)}", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }

            if (event.hasPirannaal && settings.malayalam) item {
                InfoCard(Modifier.padding(horizontal = 16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        StarDiamond(14.dp)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.pirannaal_heading), style = MaterialTheme.typography.titleSmall, color = LocalWorld.current.muted)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(labels.starInMonth(event.star!!, event.malMonth!!), style = MaterialTheme.typography.titleMedium)
                    Text(
                        "${Malayalam.stars[event.star].ml} · ${Malayalam.months[event.malMonth].ml}",
                        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (!event.trackPirannaal) Text(stringResource(R.string.not_reminded), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    val p = nextPir?.pirannaal
                    if (nextPir != null && p != null) {
                        Spacer(Modifier.height(10.dp))
                        NextLine(labels.title(nextPir), labels.dateFull(nextPir.date) + "\n" + labels.malDate(p), labels.relative(ChronoUnit.DAYS.between(today, nextPir.date).toInt()))
                        if (p.isCloseCall) {
                            Spacer(Modifier.height(10.dp))
                            Row(
                                Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.tertiaryContainer).padding(12.dp),
                                verticalAlignment = Alignment.Top,
                            ) {
                                Icon(Icons.Outlined.WarningAmber, null, tint = MaterialTheme.colorScheme.onTertiaryContainer, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    stringResource(R.string.close_call_body, p.alternatives.joinToString(" / ") { labels.dateNoYear(it.date) }),
                                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onTertiaryContainer,
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { showHow = !showHow }.padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(stringResource(R.string.how_worked_out), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, modifier = Modifier.weight(1f))
                            ExpandChevron(showHow, tint = MaterialTheme.colorScheme.primary)
                        }
                        Reveal(showHow) {
                            Column {
                                val lines = remember(p, labels) { labels.explain(p) }
                                lines.forEachIndexed { i, l ->
                                    Row(Modifier.padding(vertical = 4.dp)) {
                                        Text(
                                            if (l.warning) "!" else "${i + 1}.",
                                            style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold,
                                            color = if (l.warning) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.width(24.dp),
                                        )
                                        Text(l.text, style = MaterialTheme.typography.bodyMedium)
                                    }
                                }
                            }
                        }
                        val later = upcoming.filter { it.type == OccType.PIRANNAAL }.drop(1).take(4)
                        if (later.isNotEmpty()) {
                            Row(
                                Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { showLater = !showLater }.padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(stringResource(R.string.next_pirannaals), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, modifier = Modifier.weight(1f))
                                ExpandChevron(showLater, tint = MaterialTheme.colorScheme.primary)
                            }
                            Reveal(showLater) {
                                Column {
                                    later.forEach { o ->
                                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                        Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Column(Modifier.weight(1f)) {
                                                Text(labels.dateMedium(o.date), style = MaterialTheme.typography.bodyLarge)
                                                Text(
                                                    labels.malDate(o.pirannaal!!) + if (o.pirannaal.isCloseCall) SEP + stringResource(R.string.close_call_chip) else "",
                                                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                            o.ordinal?.let { Text(labels.ordinal(it), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        Spacer(Modifier.height(8.dp))
                        Text(stringResource(R.string.out_of_range), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
                    }
                }
            }

            if (event.notes.isNotBlank()) item {
                InfoCard(Modifier.padding(horizontal = 16.dp)) {
                    Text(stringResource(R.string.notes), style = MaterialTheme.typography.titleSmall, color = LocalWorld.current.muted)
                    Spacer(Modifier.height(6.dp))
                    Text(event.notes, style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
    }

    if (confirmDelete) AlertDialog(
        onDismissRequest = { confirmDelete = false },
        title = { Text(stringResource(R.string.delete_title, event.name)) },
        text = { Text(stringResource(R.string.delete_body)) },
        confirmButton = { TextButton(onClick = { confirmDelete = false; vm.delete(event.id); nav.back() }) { Text(stringResource(R.string.delete)) } },
        dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text(stringResource(R.string.cancel)) } },
    )
}

@Composable
private fun NextLine(title: String, date: String, relative: String) {
    // How far away shares the small line above, so the date itself has the tile's full width.
    Column {
        Row(verticalAlignment = Alignment.Bottom) {
            Text(title, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.width(12.dp))
            Text(relative, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        }
        Text(date, style = MaterialTheme.typography.titleMedium.copy(lineBreak = androidx.compose.ui.text.style.LineBreak.Heading))
    }
}

/**
 * A way to reach the person. The main one (WhatsApp) is the screen's one lit element, filled with the
 * colourway; the others sit on graphite.
 */
@Composable
private fun ReachTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    modifier: Modifier,
    primary: Boolean = false,
    onClick: () -> Unit,
) {
    val w = LocalWorld.current
    val ink = if (primary) w.onPlate else w.ink
    val style = MaterialTheme.typography.labelLarge
    Column(
        modifier.heightIn(min = 72.dp).clip(RoundedCornerShape(20.dp)).background(if (primary) w.plate else w.tile)
            .clickable(role = androidx.compose.ui.semantics.Role.Button, onClick = onClick).padding(horizontal = 8.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(icon, null, Modifier.size(22.dp), tint = ink)
        Spacer(Modifier.height(6.dp))
        androidx.compose.foundation.text.BasicText(
            label, maxLines = 1, style = style.copy(color = ink),
            autoSize = androidx.compose.foundation.text.TextAutoSize.StepBased(minFontSize = 10.sp, maxFontSize = style.fontSize, stepSize = 0.5.sp),
        )
    }
}

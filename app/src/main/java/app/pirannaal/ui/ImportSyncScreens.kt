package app.pirannaal.ui

import android.Manifest
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.background
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.pirannaal.R
import app.pirannaal.data.Event
import app.pirannaal.data.EventKind
import app.pirannaal.io.DataIO
import app.pirannaal.ui.theme.PersonColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

// ====================================================================== Import

@Composable
fun ImportScreen(vm: MainViewModel, nav: Nav) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val events by vm.events.collectAsStateWithLifecycle()
    val s by vm.settings.collectAsStateWithLifecycle()
    val labels = rememberLabels(s)
    var contacts by remember { mutableStateOf<List<DataIO.ContactDate>?>(null) }
    val selected = remember { mutableStateListOf<String>() }
    var loading by remember { mutableStateOf(false) }

    fun loadContacts() {
        loading = true
        scope.launch {
            val list = withContext(Dispatchers.IO) { DataIO.readContacts(ctx) }
            val existing = events.mapNotNull { it.contactKey }.toSet()
            val fresh = list.filter { it.key !in existing && events.none { e -> e.name.equals(it.name, true) && e.day == it.day && e.month == it.month } }
            contacts = list
            selected.clear(); selected.addAll(fresh.map { it.key })
            loading = false
        }
    }
    val perm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) loadContacts() else Toast.makeText(ctx, ctx.getString(R.string.permission_needed), Toast.LENGTH_LONG).show()
    }
    val openFile = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val text = ctx.contentResolver.openInputStream(uri)!!.use { it.readBytes().toString(Charsets.UTF_8) }.removePrefix("﻿")
                    if (text.trimStart().startsWith("{")) DataIO.fromJson(text) else DataIO.fromCsv(text)
                }
            }
            result.onSuccess { list ->
                val fresh = list.filter { n -> events.none { e -> e.name.equals(n.name, true) && e.day == n.day && e.month == n.month && e.star == n.star } }
                withContext(Dispatchers.IO) { vm.app.db.events().insertAll(fresh) }
                Toast.makeText(ctx, ctx.getString(R.string.imported_n, fresh.size, list.size - fresh.size), Toast.LENGTH_LONG).show()
                if (fresh.isNotEmpty()) nav.back()
            }.onFailure {
                Toast.makeText(ctx, ctx.getString(R.string.import_failed), Toast.LENGTH_LONG).show()
            }
        }
    }

    Scaffold(topBar = { BackTopBar(stringResource(R.string.menu_import), onBack = { nav.back() }) }) { pad ->
        val list = contacts
        if (list == null) {
            Column(Modifier.padding(pad).fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                InfoCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Contacts, null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(12.dp))
                        Text(stringResource(R.string.import_contacts_title), style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(stringResource(R.string.import_contacts_body), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(12.dp))
                    Button(onClick = {
                        if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED) loadContacts()
                        else perm.launch(Manifest.permission.READ_CONTACTS)
                    }) { Text(stringResource(R.string.choose_contacts)) }
                }
                InfoCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.FileOpen, null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(12.dp))
                        Text(stringResource(R.string.import_file_title), style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(stringResource(R.string.import_file_body), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(12.dp))
                    FilledTonalButton(onClick = { openFile.launch(arrayOf("application/json", "text/*", "text/csv", "text/comma-separated-values", "application/octet-stream")) }) {
                        Text(stringResource(R.string.choose_file))
                    }
                }
                if (loading) Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            }
        } else {
            Column(Modifier.padding(pad).fillMaxSize()) {
                if (list.isEmpty()) {
                    Text(stringResource(R.string.no_contact_dates), Modifier.padding(20.dp))
                } else {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = { selected.clear(); selected.addAll(list.map { it.key }) }) { Text(stringResource(R.string.select_all)) }
                        TextButton(onClick = { selected.clear() }) { Text(stringResource(R.string.select_none)) }
                    }
                    LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(bottom = 16.dp)) {
                        items(list, key = { it.key }) { c ->
                            Row(
                                Modifier.fillMaxWidth().clickable { if (c.key in selected) selected.remove(c.key) else selected.add(c.key) }.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Checkbox(checked = c.key in selected, onCheckedChange = { if (it) selected.add(c.key) else selected.remove(c.key) })
                                Column(Modifier.weight(1f)) {
                                    Text(c.name, style = MaterialTheme.typography.bodyLarge)
                                    val date = c.year?.let { labels.dateMedium(LocalDate.of(it, c.month, c.day)) } ?: labels.dayMonth(LocalDate.of(2000, c.month, c.day))
                                    Text(
                                        "${stringResource(if (c.kind == EventKind.ANNIVERSARY) R.string.kind_anniversary else if (c.kind == EventKind.BIRTHDAY) R.string.kind_birthday else R.string.kind_other)} · $date",
                                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
                Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(onClick = { contacts = null }) { Text(stringResource(R.string.cancel)) }
                    Button(enabled = selected.isNotEmpty(), modifier = Modifier.weight(1f), onClick = {
                        scope.launch {
                            val chosen = list.filter { it.key in selected }
                            val newEvents = chosen.mapIndexed { i, c ->
                                Event(
                                    name = c.name, kind = c.kind.name, day = c.day, month = c.month, year = c.year,
                                    color = PersonColors[(events.size + i) % PersonColors.size], contactKey = c.key, phone = c.phone,
                                )
                            }
                            withContext(Dispatchers.IO) { vm.app.db.events().insertAll(newEvents) }
                            Toast.makeText(ctx, ctx.getString(R.string.imported_n, newEvents.size, 0), Toast.LENGTH_LONG).show()
                            nav.back()
                        }
                    }) { Text(stringResource(R.string.import_n, selected.size)) }
                }
            }
        }
    }
}

// ====================================================================== Sync to phone calendar

@Composable
fun SyncScreen(vm: MainViewModel, nav: Nav) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val s by vm.settings.collectAsStateWithLifecycle()
    val events by vm.events.collectAsStateWithLifecycle()
    val calc by vm.calc.collectAsStateWithLifecycle()
    val labels = rememberLabels(s)
    var granted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.WRITE_CALENDAR) == PackageManager.PERMISSION_GRANTED &&
                ContextCompat.checkSelfPermission(ctx, Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED
        )
    }
    var calendars by remember { mutableStateOf<List<DataIO.PhoneCalendar>>(emptyList()) }
    var busy by remember { mutableStateOf(false) }
    var count by remember { mutableIntStateOf(DataIO.syncedCount(ctx)) }
    var years by remember { mutableIntStateOf(3) }
    val perm = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { r -> granted = r.values.all { it } }

    LaunchedEffect(granted) { if (granted) calendars = withContext(Dispatchers.IO) { DataIO.calendars(ctx) } }

    Scaffold(topBar = { BackTopBar(stringResource(R.string.menu_sync), onBack = { nav.back() }) }) { pad ->
        LazyColumn(Modifier.padding(pad).fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Text(stringResource(R.string.sync_body), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (!granted) item {
                Button(onClick = { perm.launch(arrayOf(Manifest.permission.READ_CALENDAR, Manifest.permission.WRITE_CALENDAR)) }) { Text(stringResource(R.string.allow_calendar)) }
            } else {
                item { SectionTitle(stringResource(R.string.choose_calendar), Modifier.padding(start = 0.dp)) }
                items(calendars, key = { it.id }) { c ->
                    Row(
                        Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).clickable { vm.updateSettings { it.copy(calendarId = c.id) } }.padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = s.calendarId == c.id, onClick = { vm.updateSettings { it.copy(calendarId = c.id) } })
                        Box(Modifier.size(12.dp).clip(CircleShape).background(Color(c.color)))
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(c.name, style = MaterialTheme.typography.bodyLarge)
                            Text(c.account, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(R.string.years_ahead), Modifier.weight(1f))
                        for (y in listOf(1, 3, 5)) {
                            FilterChip(selected = years == y, onClick = { years = y }, label = { Text("$y") }, modifier = Modifier.padding(start = 8.dp))
                        }
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Button(enabled = !busy && calendars.any { it.id == s.calendarId }, onClick = {
                            busy = true
                            scope.launch {
                                val today = LocalDate.now()
                                val n = withContext(Dispatchers.IO) {
                                    val occ = calc.occ.between(events, today, today.plusYears(years.toLong()))
                                    DataIO.syncToCalendar(ctx, s.calendarId, occ, labels)
                                }
                                count = n; busy = false
                                Toast.makeText(ctx, ctx.getString(R.string.synced_n, n), Toast.LENGTH_LONG).show()
                            }
                        }) { Text(stringResource(R.string.sync_now)) }
                        OutlinedButton(enabled = !busy && count > 0, onClick = {
                            busy = true
                            scope.launch {
                                val n = withContext(Dispatchers.IO) { DataIO.removeFromCalendar(ctx) }
                                count = 0; busy = false
                                Toast.makeText(ctx, ctx.getString(R.string.removed_n, n), Toast.LENGTH_LONG).show()
                            }
                        }) { Text(stringResource(R.string.remove_from_calendar)) }
                    }
                }
                item {
                    val last = DataIO.lastSync(ctx)
                    if (count > 0 && last > 0) Text(
                        stringResource(R.string.sync_status, count, labels.dateMedium(java.time.Instant.ofEpochMilli(last).atZone(java.time.ZoneId.systemDefault()).toLocalDate())),
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (busy) item { CircularProgressIndicator() }
            }
        }
    }
}

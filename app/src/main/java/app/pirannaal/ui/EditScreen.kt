package app.pirannaal.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DisplayMode
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.pirannaal.R
import app.pirannaal.astro.Malayalam
import app.pirannaal.astro.OutOfRangeException
import app.pirannaal.astro.StarSpan
import app.pirannaal.data.DatePickerStyle
import app.pirannaal.data.Event
import app.pirannaal.data.EventKind
import app.pirannaal.ui.theme.PersonColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset

private data class Suggest(val month: Int?, val stars: List<StarSpan>, val atTime: Int?, val beforeSunrise: Boolean)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EditScreen(vm: MainViewModel, id: Long, prefill: LocalDate?, nav: Nav) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val calc by vm.calc.collectAsStateWithLifecycle()
    val labels = rememberLabels(settings)

    var loaded by rememberSaveable { mutableStateOf(id == 0L) }
    var original by remember { mutableStateOf<Event?>(null) }
    var name by rememberSaveable { mutableStateOf("") }
    var kind by rememberSaveable { mutableStateOf(EventKind.BIRTHDAY) }
    var label by rememberSaveable { mutableStateOf("") }
    var day by rememberSaveable { mutableStateOf(prefill?.dayOfMonth) }
    var month by rememberSaveable { mutableStateOf(prefill?.monthValue) }
    var year by rememberSaveable { mutableStateOf<Int?>(null) }
    var trackDate by rememberSaveable { mutableStateOf(true) }
    var star by rememberSaveable { mutableStateOf<Int?>(null) }
    var malMonth by rememberSaveable { mutableStateOf<Int?>(null) }
    var trackPir by rememberSaveable { mutableStateOf(true) }
    var color by rememberSaveable { mutableIntStateOf(PersonColors.random()) }
    var notes by rememberSaveable { mutableStateOf("") }
    var notify by rememberSaveable { mutableStateOf(true) }
    var birthTime by rememberSaveable { mutableStateOf<String?>(null) }
    // Pirannaal is opt-in: only some families (Hindu, Kerala) keep it.
    var pirOn by rememberSaveable { mutableStateOf(false) }
    var phone by rememberSaveable { mutableStateOf("") }
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val pickContact = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult()) { r ->
        val uri = r.data?.data ?: return@rememberLauncherForActivityResult
        val (n, num) = app.pirannaal.io.Reach.readPicked(ctx, uri)
        if (!num.isNullOrBlank()) phone = num
        if (name.isBlank() && !n.isNullOrBlank()) name = n
    }
    var dateDialog by remember { mutableStateOf(false) }
    var timeDialog by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(id) {
        if (id != 0L && !loaded) {
            vm.get(id)?.let { e ->
                original = e; name = e.name; kind = e.eventKind; label = e.label
                day = e.day; month = e.month; year = e.year; trackDate = e.trackDate
                star = e.star; malMonth = e.malMonth; trackPir = e.trackPirannaal || !e.hasPirannaal
                color = e.color; notes = e.notes; notify = e.notify
                pirOn = e.hasPirannaal; phone = e.phone.orEmpty()
            }
            loaded = true
        } else if (id != 0L) {
            original = vm.get(id)
        }
    }

    val dob: LocalDate? = if (day != null && month != null && year != null) runCatching { LocalDate.of(year!!, month!!, day!!) }.getOrNull() else null

    // Suggestions from the date (and time) of birth.
    val suggest by produceState<Suggest?>(null, dob, birthTime, calc) {
        value = if (dob == null) null else withContext(Dispatchers.Default) {
            try {
                val e = calc.engine
                val mode = settings.rules.sunrise
                val t = birthTime?.let { LocalTime.parse(it) }
                val instant = t?.let { dob.atTime(it).atZone(settings.place.zone).toEpochSecond() }
                val beforeSunrise = instant != null && instant < e.sunrise(dob, mode)
                // The Malayalam day starts at sunrise: a birth before sunrise belongs to the previous day.
                val mDay = if (beforeSunrise) dob.minusDays(1) else dob
                Suggest(e.monthSpanContaining(mDay, mode).month, e.starsOnDay(dob), instant?.let { e.starAt(it).star }, beforeSunrise)
            } catch (_: OutOfRangeException) { null }
        }
    }

    fun save() {
        val n = name.trim()
        val hasDate = day != null && month != null
        val st = if (pirOn) star else null
        val mm = if (pirOn) malMonth else null
        val hasPir = st != null && mm != null
        error = when {
            n.isEmpty() -> labels.text(R.string.err_name)
            pirOn && (st == null || mm == null) -> labels.text(R.string.err_pirannaal_partial)
            !hasDate && !hasPir -> labels.text(R.string.err_nothing)
            else -> null
        }
        if (error != null) return
        val base = original ?: Event(name = n, color = color)
        vm.save(
            base.copy(
                name = n, kind = kind.name, label = if (kind == EventKind.OTHER) label.trim() else "",
                day = day, month = month, year = if (hasDate) year else null, trackDate = hasDate && trackDate,
                star = st, malMonth = mm, trackPirannaal = hasPir && trackPir,
                color = color, notes = notes.trim(), notify = notify, phone = phone.trim().ifBlank { null },
            )
        ) { nav.back() }
    }

    Scaffold(topBar = {
        BackTopBar(stringResource(if (id == 0L) R.string.new_event else R.string.edit_event), onBack = { nav.back() }) {
            TextButton(onClick = { save() }) { Text(stringResource(R.string.save)) }
        }
    }) { pad ->
        if (!loaded) return@Scaffold
        Column(
            Modifier.padding(pad).fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            OutlinedTextField(
                value = name, onValueChange = { name = it }, label = { Text(stringResource(R.string.name)) },
                singleLine = true, modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
            )
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                val kinds = listOf(EventKind.BIRTHDAY to R.string.kind_birthday, EventKind.ANNIVERSARY to R.string.kind_anniversary, EventKind.OTHER to R.string.kind_other)
                kinds.forEachIndexed { i, (k, res) ->
                    SegmentedButton(selected = kind == k, onClick = { kind = k }, shape = SegmentedButtonDefaults.itemShape(i, kinds.size)) {
                        Text(stringResource(res), maxLines = 1)
                    }
                }
            }
            if (kind == EventKind.OTHER) OutlinedTextField(
                value = label, onValueChange = { label = it }, label = { Text(stringResource(R.string.label_hint)) },
                singleLine = true, modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = phone, onValueChange = { phone = it }, label = { Text(stringResource(R.string.phone_label)) },
                supportingText = { Text(stringResource(R.string.phone_help)) },
                singleLine = true, modifier = Modifier.fillMaxWidth(),
                leadingIcon = { Icon(Icons.Rounded.Phone, null) },
                trailingIcon = {
                    IconButton(onClick = {
                        runCatching { pickContact.launch(android.content.Intent(android.content.Intent.ACTION_PICK, android.provider.ContactsContract.CommonDataKinds.Phone.CONTENT_URI)) }
                    }) { Icon(Icons.Rounded.Contacts, stringResource(R.string.pick_contact)) }
                },
                keyboardOptions = KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Phone),
            )

            // ---------------- English date
            InfoCard {
                Text(stringResource(R.string.english_date), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(onClick = { dateDialog = true }, modifier = Modifier.weight(1f)) {
                        Text(
                            when {
                                day == null || month == null -> stringResource(R.string.add_date)
                                year == null -> labels.dayMonth(LocalDate.of(2000, month!!, day!!)) + " · " + stringResource(R.string.year_unknown)
                                else -> labels.dateMedium(LocalDate.of(year!!, month!!, day!!))
                            }
                        )
                    }
                    if (day != null) IconButton(onClick = { day = null; month = null; year = null }) { Icon(Icons.Rounded.Close, stringResource(R.string.clear)) }
                }
                if (day != null) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
                        Text(stringResource(R.string.remind_on_date), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = trackDate, onCheckedChange = { trackDate = it })
                    }
                }
            }

            // ---------------- Pirannaal
            InfoCard {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().clickable { pirOn = !pirOn }) {
                    StarDiamond(14.dp)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.also_pirannaal), style = MaterialTheme.typography.titleSmall)
                        Text(stringResource(R.string.also_pirannaal_sub), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = pirOn, onCheckedChange = { pirOn = it })
                }
                if (pirOn) {
                Spacer(Modifier.height(10.dp))
                Text(stringResource(R.string.pirannaal_help), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(10.dp))
                NameDropdown(stringResource(R.string.malayalam_month), Malayalam.months, malMonth) { malMonth = it }
                Spacer(Modifier.height(10.dp))
                NameDropdown(stringResource(R.string.birth_star), Malayalam.stars, star) { star = it }

                val sg = suggest
                if (sg != null) {
                    Spacer(Modifier.height(12.dp))
                    Text(stringResource(R.string.from_dob), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(4.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        sg.month?.let { m ->
                            FilterChip(selected = malMonth == m, onClick = { malMonth = m }, label = { Text(labels.month(m)) })
                        }
                        for (sp in sg.stars) {
                            val range = when {
                                sp.start < (dob!!.atStartOfDay(settings.place.zone).toEpochSecond()) && sp.end > dob.plusDays(1).atStartOfDay(settings.place.zone).toEpochSecond() -> stringResource(R.string.all_day)
                                sp.start < dob.atStartOfDay(settings.place.zone).toEpochSecond() -> stringResource(R.string.until_time, labels.time(sp.end))
                                else -> stringResource(R.string.from_time, labels.time(sp.start))
                            }
                            FilterChip(
                                selected = star == sp.star, onClick = { star = sp.star },
                                label = { Text("${labels.star(sp.star)} · $range") },
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AssistChip(
                            onClick = { timeDialog = true },
                            label = { Text(birthTime?.let { stringResource(R.string.born_at, labels.time(dob!!.atTime(LocalTime.parse(it)).atZone(settings.place.zone).toEpochSecond())) } ?: stringResource(R.string.add_birth_time)) },
                            leadingIcon = { Icon(Icons.Rounded.Schedule, null, Modifier.size(18.dp)) },
                        )
                        if (birthTime != null) IconButton(onClick = { birthTime = null }) { Icon(Icons.Rounded.Close, stringResource(R.string.clear)) }
                    }
                    if (sg.atTime != null) {
                        Text(
                            stringResource(R.string.star_at_birth, labels.star(sg.atTime)) +
                                if (sg.beforeSunrise) "\n" + stringResource(R.string.before_sunrise_note) else "",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        if (star != sg.atTime) TextButton(onClick = { star = sg.atTime; sg.month?.let { malMonth = it } }) { Text(stringResource(R.string.use_this)) }
                    }
                    Text(stringResource(R.string.suggest_note, settings.place.name), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (star != null && malMonth != null) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 6.dp)) {
                        Text(stringResource(R.string.remind_on_pirannaal), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = trackPir, onCheckedChange = { trackPir = it })
                    }
                }
                }
            }

            InfoCard {
                Text(stringResource(R.string.colour), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(10.dp))
                ColorSwatches(PersonColors, color) { color = it }
            }

            OutlinedTextField(
                value = notes, onValueChange = { notes = it }, label = { Text(stringResource(R.string.notes)) },
                modifier = Modifier.fillMaxWidth(), minLines = 2,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.notify_person), Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                Switch(checked = notify, onCheckedChange = { notify = it })
            }
            error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium) }
            Spacer(Modifier.height(32.dp))
        }
    }

    if (dateDialog) {
        DateDialog(settings.datePicker, day, month, year, labels, onDismiss = { dateDialog = false }) { d, m, y ->
            day = d; month = m; year = y; dateDialog = false
        }
    }
    if (timeDialog) {
        val init = birthTime?.let { LocalTime.parse(it) } ?: LocalTime.of(6, 0)
        val st = rememberTimePickerState(init.hour, init.minute)
        AlertDialog(
            onDismissRequest = { timeDialog = false },
            title = { Text(stringResource(R.string.birth_time)) },
            text = { TimePicker(st) },
            confirmButton = { TextButton(onClick = { birthTime = LocalTime.of(st.hour, st.minute).toString(); timeDialog = false }) { Text(stringResource(R.string.ok)) } },
            dismissButton = { TextButton(onClick = { timeDialog = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NameDropdown(title: String, names: List<Malayalam.Name>, selected: Int?, onSelect: (Int) -> Unit) {
    var open by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = open, onExpandedChange = { open = it }) {
        OutlinedTextField(
            value = selected?.let { "${names[it].en} · ${names[it].ml}" } ?: "",
            onValueChange = {}, readOnly = true, label = { Text(title) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(open) },
            modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
        )
        DropdownMenu(expanded = open, onDismissRequest = { open = false }, modifier = Modifier.exposedDropdownSize()) {
            names.forEachIndexed { i, n ->
                DropdownMenuItem(
                    text = {
                        Column {
                            Text("${n.en} · ${n.ml}")
                            Text(n.alt, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    },
                    onClick = { onSelect(i); open = false },
                )
            }
        }
    }
}

// ====================================================================== date pickers

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateDialog(
    style: DatePickerStyle, day: Int?, month: Int?, year: Int?, labels: Labels,
    onDismiss: () -> Unit, onPick: (Int, Int, Int?) -> Unit,
) {
    val today = LocalDate.now()
    if (style == DatePickerStyle.WHEEL) {
        var d by remember { mutableIntStateOf(day ?: today.dayOfMonth) }
        var m by remember { mutableIntStateOf(month ?: today.monthValue) }
        var y by remember { mutableStateOf(year) }
        val years = remember { listOf<Int?>(null) + (today.year + 1 downTo 1901).toList() }
        AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text(stringResource(R.string.pick_date)) },
            text = {
                Row(Modifier.fillMaxWidth()) {
                    Wheel((1..31).map { it.toString() }, d - 1, Modifier.weight(0.8f)) { d = it + 1 }
                    Wheel((1..12).map { labels.monthShort(it) }, m - 1, Modifier.weight(1f)) { m = it + 1 }
                    Wheel(years.map { it?.toString() ?: "—" }, years.indexOf(y).coerceAtLeast(0), Modifier.weight(1.1f)) { y = years[it] }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val maxDay = if (y == null) java.time.Month.of(m).maxLength() else LocalDate.of(y!!, m, 1).lengthOfMonth()
                    onPick(d.coerceAtMost(maxDay), m, y)
                }) { Text(stringResource(R.string.ok)) }
            },
            dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
        )
    } else {
        val init = LocalDate.of(year ?: today.year, month ?: today.monthValue, (day ?: today.dayOfMonth).coerceAtMost(28))
            .let { if (day != null && month != null) runCatching { LocalDate.of(year ?: 2000, month, day) }.getOrDefault(it) else it }
        val state = rememberDatePickerState(
            initialSelectedDateMillis = init.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
            initialDisplayMode = if (style == DatePickerStyle.TYPING) DisplayMode.Input else DisplayMode.Picker,
            yearRange = 1901..(today.year + 1),
        )
        var noYear by remember { mutableStateOf(day != null && year == null) }
        DatePickerDialog(
            onDismissRequest = onDismiss,
            confirmButton = {
                TextButton(onClick = {
                    val ms = state.selectedDateMillis ?: return@TextButton
                    val ld = java.time.Instant.ofEpochMilli(ms).atZone(ZoneOffset.UTC).toLocalDate()
                    onPick(ld.dayOfMonth, ld.monthValue, if (noYear) null else ld.year)
                }) { Text(stringResource(R.string.ok)) }
            },
            dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
        ) {
            Column {
                DatePicker(state, Modifier.weight(1f, fill = false))
                Row(Modifier.fillMaxWidth().clickable { noYear = !noYear }.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = noYear, onCheckedChange = { noYear = it })
                    Text(stringResource(R.string.year_not_known))
                }
            }
        }
    }
}

/** A scroll wheel that snaps to one item; the middle row is the selection. */
@Composable
fun Wheel(items: List<String>, initial: Int, modifier: Modifier = Modifier, onSelect: (Int) -> Unit) {
    val itemH = 44.dp
    val itemPx = with(LocalDensity.current) { itemH.toPx() }
    val state = rememberLazyListState(initialFirstVisibleItemIndex = initial.coerceIn(0, items.lastIndex))
    val fling = rememberSnapFlingBehavior(lazyListState = state)
    val center by remember {
        derivedStateOf {
            (state.firstVisibleItemIndex + if (state.firstVisibleItemScrollOffset > itemPx / 2) 1 else 0).coerceIn(0, items.lastIndex)
        }
    }
    LaunchedEffect(center) { onSelect(center) }
    Box(modifier.height(itemH * 5)) {
        Box(
            Modifier.align(Alignment.Center).fillMaxWidth().padding(horizontal = 2.dp).height(itemH)
                .clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.secondaryContainer),
        )
        LazyColumn(state = state, flingBehavior = fling, contentPadding = PaddingValues(vertical = itemH * 2), modifier = Modifier.fillMaxSize()) {
            itemsIndexed(items) { i, t ->
                Box(Modifier.height(itemH).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text(
                        t, style = if (i == center) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.alpha(if (i == center) 1f else 0.45f), maxLines = 1,
                    )
                }
            }
        }
    }
}

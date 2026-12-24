package app.pirannaal.ui

import androidx.compose.material.icons.outlined.AddAPhoto
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Delete
import kotlinx.coroutines.launch
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.semantics.Role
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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.Contacts
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.Schedule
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
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.TextField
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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
import app.pirannaal.domain.Lead
import app.pirannaal.domain.ReminderPlan
import app.pirannaal.ui.theme.PersonColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Button

/**
 * What the date (and time) of birth says about the pirannaal. A list with one entry is certain.
 * Two months only on the day a month begins: before sunrise it was still the last day of the old one.
 */
private class BirthHints(
    val dob: LocalDate,
    val months: List<Int>,
    val sunrise: Long,
    val stars: List<StarSpan>,
    /** Birth time known, before sunrise, on the day a month begins: the earlier month was used. */
    val beforeSunriseChangedMonth: Boolean,
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EditScreen(vm: MainViewModel, id: Long, prefill: LocalDate?, nav: Nav, grown: Boolean = false) {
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
    // This person's own reminder times; null follows the setting for everyone (Settings → Reminders).
    var reminders by rememberSaveable { mutableStateOf<String?>(null) }
    // Month and star filled in from the date of birth (not chosen by hand), so they may follow it.
    var autoMonth by rememberSaveable { mutableStateOf(false) }
    var autoStar by rememberSaveable { mutableStateOf(false) }
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val pickContact = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult()) { r ->
        val uri = r.data?.data ?: return@rememberLauncherForActivityResult
        val (n, num) = app.pirannaal.io.Reach.readPicked(ctx, uri)
        if (!num.isNullOrBlank()) phone = num
        if (name.isBlank() && !n.isNullOrBlank()) name = n
    }
    // A photo picked here waits in the cache (already cropped and scaled) until Save; Remove marks the saved one to go.
    var photoPath by rememberSaveable { mutableStateOf<String?>(null) }
    var photoRemoved by rememberSaveable { mutableStateOf(false) }
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val pickPhoto = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch {
            app.pirannaal.data.Photos.prepare(ctx, uri)?.let { photoPath = it.path; photoRemoved = false }
        }
    }
    val savedPhoto = rememberPhoto(if (photoRemoved || photoPath != null) 0L else id, small = false)
    val pendingPhoto by produceState<androidx.compose.ui.graphics.ImageBitmap?>(null, photoPath) {
        value = photoPath?.let { app.pirannaal.data.Photos.loadPending(it) }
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
                pirOn = e.hasPirannaal; phone = e.phone.orEmpty(); reminders = e.reminders
            }
            loaded = true
        } else if (id != 0L) {
            original = vm.get(id)
        }
    }

    val dob: LocalDate? = if (day != null && month != null && year != null) runCatching { LocalDate.of(year!!, month!!, day!!) }.getOrNull() else null

    // What the date (and time) of birth says about the month and star.
    val hints by produceState<BirthHints?>(null, dob, birthTime, calc) {
        value = if (dob == null || !settings.malayalam) null else withContext(Dispatchers.Default) {
            try {
                val e = calc.engine
                val mode = settings.rules.sunrise
                val rise = e.sunrise(dob, mode)
                val instant = birthTime?.let { dob.atTime(LocalTime.parse(it)).atZone(settings.place.zone).toEpochSecond() }
                val months = e.birthMonths(dob, mode, instant)
                val stars = if (instant != null) listOf(e.starAt(instant)) else e.starsOnDay(dob)
                val monthDay = e.birthMonths(dob, mode).size > 1
                BirthHints(dob, months, rise, stars, monthDay && instant != null && instant < rise)
            } catch (_: OutOfRangeException) { BirthHints(dob, emptyList(), 0, emptyList(), false) }
        }
    }
    val hint = hints?.takeIf { it.dob == dob }

    // When the date of birth settles the month or the star, fill it in; never over a choice made by hand.
    // If the date changes so it no longer settles it, take back what was filled in.
    LaunchedEffect(hint, pirOn, loaded) {
        if (!settings.malayalam || !pirOn || !loaded || (dob != null && hint == null)) return@LaunchedEffect
        val m = hint?.months?.singleOrNull()
        if (malMonth == null || autoMonth) { malMonth = m; autoMonth = m != null }
        val st = hint?.stars?.singleOrNull()?.star
        if (star == null || autoStar) { star = st; autoStar = st != null }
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
            !hasDate && !hasPir -> labels.text(if (settings.malayalam) R.string.err_nothing else R.string.err_no_date)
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
                reminders = reminders,
            ),
            photo = photoPath?.let { MainViewModel.PhotoChange.Set(java.io.File(it)) }
                ?: if (photoRemoved) MainViewModel.PhotoChange.Remove else null,
        ) { nav.back() }
    }

    val formReady = rememberAfterFirstFrame()
    // Opened from the add button, the form grows out of it (Motion.kt).
    Scaffold(modifier = Modifier.addFormContainer(grown), topBar = {
        BackTopBar(stringResource(if (id == 0L) R.string.new_event else R.string.edit_event), onBack = { nav.back() }) {
            // Saving is this screen's one solid plate.
            val w = app.pirannaal.ui.theme.LocalWorld.current
            Button(
                onClick = { save() }, modifier = Modifier.padding(end = 8.dp),
                colors = ButtonDefaults.buttonColors(containerColor = w.plate, contentColor = w.onPlate),
                contentPadding = PaddingValues(horizontal = 22.dp),
            ) { Text(stringResource(R.string.save)) }
        }
    }) { pad ->
        // The form is built a frame after its frame and bar: it is still hidden then (under the add button's colour,
        // or at the start of the slide), and the first frame of the move stays short.
        if (!loaded || !formReady) return@Scaffold
        Column(
            Modifier.padding(pad).fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                PhotoSpot(
                    pendingPhoto ?: savedPhoto,
                    onPick = { pickPhoto.launch(androidx.activity.result.PickVisualMediaRequest(androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    onRemove = { photoPath = null; photoRemoved = true },
                )
                TextField(
                    value = name, onValueChange = { name = it }, label = { Text(stringResource(R.string.name)) },
                    singleLine = true, modifier = Modifier.weight(1f), shape = FieldShape, colors = fieldColors(),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                )
            }
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                val kinds = listOf(EventKind.BIRTHDAY to R.string.kind_birthday, EventKind.ANNIVERSARY to R.string.kind_anniversary, EventKind.OTHER to R.string.kind_other)
                kinds.forEachIndexed { i, (k, res) ->
                    SegmentedButton(
                        selected = kind == k, onClick = { kind = k }, shape = SegmentedButtonDefaults.itemShape(i, kinds.size),
                        colors = app.pirannaal.ui.theme.LocalWorld.current.let { w ->
                            SegmentedButtonDefaults.colors(
                                activeContainerColor = chosenContainer(), activeContentColor = w.accent, activeBorderColor = Color.Transparent,
                                inactiveContainerColor = w.tile, inactiveContentColor = w.muted, inactiveBorderColor = Color.Transparent,
                            )
                        },
                    ) {
                        Text(stringResource(res), maxLines = 1)
                    }
                }
            }
            Reveal(kind == EventKind.OTHER) {
                TextField(
                    value = label, onValueChange = { label = it }, label = { Text(stringResource(R.string.label_hint)) },
                    singleLine = true, modifier = Modifier.fillMaxWidth(), shape = FieldShape, colors = fieldColors(),
                )
            }
            TextField(
                value = phone, onValueChange = { phone = it }, label = { Text(stringResource(R.string.phone_label)) },
                supportingText = { Text(stringResource(R.string.phone_help)) },
                singleLine = true, modifier = Modifier.fillMaxWidth(), shape = FieldShape, colors = fieldColors(),
                leadingIcon = { Icon(Icons.Outlined.Phone, null) },
                trailingIcon = {
                    IconButton(onClick = {
                        runCatching { pickContact.launch(android.content.Intent(android.content.Intent.ACTION_PICK, android.provider.ContactsContract.CommonDataKinds.Phone.CONTENT_URI)) }
                    }) { Icon(Icons.Outlined.Contacts, stringResource(R.string.pick_contact)) }
                },
                keyboardOptions = KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Phone),
            )

            // ---------------- English date
            InfoCard {
                Text(stringResource(if (settings.malayalam) R.string.english_date else R.string.date_plain), style = MaterialTheme.typography.titleSmall, color = app.pirannaal.ui.theme.LocalWorld.current.muted)
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    FilledTonalButton(
                        onClick = { dateDialog = true }, modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(containerColor = chosenContainer(), contentColor = app.pirannaal.ui.theme.LocalWorld.current.accent),
                    ) {
                        Text(
                            when {
                                day == null || month == null -> stringResource(if (settings.malayalam) R.string.add_date else R.string.add_date_plain)
                                year == null -> labels.dayMonth(LocalDate.of(2000, month!!, day!!)) + SEP + stringResource(R.string.year_unknown)
                                else -> labels.dateMedium(LocalDate.of(year!!, month!!, day!!))
                            }
                        )
                    }
                    if (day != null) IconButton(onClick = { day = null; month = null; year = null }) { Icon(Icons.Outlined.Close, stringResource(R.string.clear)) }
                }
                Reveal(day != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(top = 4.dp).toggleable(trackDate, role = Role.Switch) { trackDate = it },
                    ) {
                        Text(stringResource(R.string.remind_on_date), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = trackDate, onCheckedChange = null, colors = switchColors())
                    }
                }
            }

            // ---------------- Pirannaal (only with the Malayalam calendar on; a pirannaal saved before is kept, unseen)
            if (settings.malayalam) InfoCard {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().toggleable(pirOn, role = Role.Switch) { pirOn = it }) {
                    StarDiamond(14.dp)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.also_pirannaal), style = MaterialTheme.typography.titleSmall)
                        Text(stringResource(R.string.also_pirannaal_sub), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Spacer(Modifier.width(12.dp))
                    Switch(checked = pirOn, onCheckedChange = null, colors = switchColors())
                }
                Reveal(pirOn) {
                    Column {
                        Spacer(Modifier.height(10.dp))
                        Text(stringResource(R.string.pirannaal_help), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(10.dp))
                        val fromDob = stringResource(R.string.from_dob)
                        val zone = settings.place.zone
                        NameDropdown(
                            stringResource(R.string.malayalam_month), Malayalam.months, malMonth,
                            note = if (autoMonth && malMonth != null) fromDob else null,
                        ) { malMonth = it; autoMonth = false }
                        val h = hint
                        // Born on the day a month begins, with no time: either month is possible.
                        if (h != null && h.months.size > 1) {
                            ChoiceChips(h.months.mapIndexed { i, m ->
                                val at = labels.time(h.sunrise)
                                Triple(m, labels.month(m), stringResource(if (i == 0) R.string.until_time else R.string.from_time, at))
                            }, malMonth) { malMonth = it; autoMonth = false }
                        }
                        Spacer(Modifier.height(10.dp))
                        NameDropdown(
                            stringResource(R.string.birth_star), Malayalam.stars, star,
                            note = if (autoStar && star != null) fromDob else null,
                        ) { star = it; autoStar = false }
                        // Two (rarely three) stars ran that day: the birth time decides.
                        if (h != null && h.stars.size > 1) {
                            val dayStart = h.dob.atStartOfDay(zone).toEpochSecond()
                            val dayEnd = h.dob.plusDays(1).atStartOfDay(zone).toEpochSecond()
                            ChoiceChips(h.stars.map { sp ->
                                val range = when {
                                    sp.start < dayStart -> stringResource(R.string.until_time, labels.time(sp.end))
                                    sp.end > dayEnd -> stringResource(R.string.from_time, labels.time(sp.start))
                                    else -> "${labels.time(sp.start)}–${labels.time(sp.end)}"
                                }
                                Triple(sp.star, labels.star(sp.star), range)
                            }, star) { star = it; autoStar = false }
                        }

                        if (h != null && (h.months.size > 1 || h.stars.size > 1 || birthTime != null)) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 6.dp)) {
                                AssistChip(
                                    onClick = { timeDialog = true },
                                    label = { Text(birthTime?.let { stringResource(R.string.born_at, labels.time(h.dob.atTime(LocalTime.parse(it)).atZone(zone).toEpochSecond())) } ?: stringResource(R.string.add_birth_time)) },
                                    leadingIcon = { Icon(Icons.Outlined.Schedule, null, Modifier.size(18.dp)) },
                                )
                                if (birthTime != null) IconButton(onClick = { birthTime = null }) { Icon(Icons.Outlined.Close, stringResource(R.string.clear)) }
                            }
                            if (h.beforeSunriseChangedMonth) {
                                Text(stringResource(R.string.before_sunrise_note), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        if (h != null && (h.months.isNotEmpty() || h.stars.isNotEmpty())) {
                            Text(
                                stringResource(R.string.suggest_note, settings.place.name), style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp),
                            )
                        }
                        Reveal(star != null && malMonth != null) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(top = 6.dp).toggleable(trackPir, role = Role.Switch) { trackPir = it },
                            ) {
                                Text(stringResource(R.string.remind_on_pirannaal), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                                Switch(checked = trackPir, onCheckedChange = null, colors = switchColors())
                            }
                        }
                    }
                }
            }

            // ---------------- Reminders
            // Null goes back to the setting for everyone. Otherwise the set is this person's own, even if it matches
            // that setting today; nothing ticked means no reminders for them.
            RemindersCard(notify, reminders, settings.remindLeads, labels) { own ->
                notify = ReminderPlan.notifyFor(own)
                reminders = ReminderPlan.storedFor(own)
            }

            TextField(
                value = notes, onValueChange = { notes = it }, label = { Text(stringResource(R.string.notes)) },
                modifier = Modifier.fillMaxWidth(), minLines = 2, shape = FieldShape, colors = fieldColors(),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            )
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
            confirmButton = {
                TextButton(onClick = {
                    // The time is given to settle the star (and month), so it may replace a choice.
                    birthTime = LocalTime.of(st.hour, st.minute).toString(); autoMonth = true; autoStar = true; timeDialog = false
                }) { Text(stringResource(R.string.ok)) }
            },
            dismissButton = { TextButton(onClick = { timeDialog = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

/**
 * When this person's dates are announced. Closed, it is one line saying what will happen and whether that is the
 * setting for everyone or their own; open, a switch between the two and one checkbox per choice. Changing a
 * checkbox makes the reminders their own; ticking nothing turns them off for this person.
 */
@Composable
private fun RemindersCard(notify: Boolean, stored: String?, everyone: Set<Int>, labels: Labels, onChange: (Set<Int>?) -> Unit) {
    val follows = ReminderPlan.followsEveryone(notify, stored)
    val chosen = if (!notify) emptySet() else Lead.decode(stored) ?: everyone
    var open by rememberSaveable { mutableStateOf(false) }
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    fun toggle(l: Int) = onChange(if (l in chosen) chosen - l else chosen + l)
    InfoCard {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(10.dp))
                .clickable(onClickLabel = stringResource(R.string.reminders_title)) { open = !open },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                if (chosen.isEmpty()) Icons.Outlined.NotificationsOff else Icons.Outlined.Notifications, null,
                tint = if (chosen.isEmpty()) muted else app.pirannaal.ui.theme.LocalWorld.current.accent,
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.reminders_title), style = MaterialTheme.typography.titleSmall)
                Text(labels.personLeads(notify, stored, everyone), style = MaterialTheme.typography.bodySmall, color = muted)
            }
            ExpandChevron(open, tint = muted)
        }
        Reveal(open) {
            Column(Modifier.padding(top = 6.dp)) {
                val row = Modifier.clip(RoundedCornerShape(10.dp))
                Row(
                    row.fillMaxWidth().heightIn(min = 48.dp)
                        .toggleable(follows, role = Role.Switch) { on -> onChange(if (on) null else everyone) }
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.same_as_everyone), style = MaterialTheme.typography.bodyLarge)
                        Text(labels.leads(everyone), style = MaterialTheme.typography.bodySmall, color = muted)
                    }
                    Spacer(Modifier.width(12.dp))
                    Switch(checked = follows, onCheckedChange = null, colors = switchColors())
                }
                for (l in Lead.DAYS) CheckboxRow(labels.lead(l), null, l in chosen, row, start = 0.dp) { toggle(l) }
                Text(
                    stringResource(R.string.midnight_wish), style = MaterialTheme.typography.labelMedium, color = muted,
                    modifier = Modifier.padding(top = 12.dp, bottom = 2.dp),
                )
                for (l in Lead.EVES) {
                    CheckboxRow(labels.lead(l), stringResource(R.string.night_before_at, labels.clock(24 * 60 + l)), l in chosen, row, start = 0.dp) { toggle(l) }
                }
            }
        }
    }
}

/** One choice the date of birth can't settle on its own, with the part of the day it applies to. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChoiceChips(options: List<Triple<Int, String, String>>, selected: Int?, onPick: (Int) -> Unit) {
    FlowRow(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        for ((value, name, range) in options) {
            val on = selected == value
            FilterChip(
                selected = on, onClick = { onPick(value) }, label = { Text("$name · $range") },
                leadingIcon = if (on) { { Icon(Icons.Outlined.Check, null, Modifier.size(18.dp)) } } else null,
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = chosenContainer(),
                    selectedLabelColor = app.pirannaal.ui.theme.LocalWorld.current.accent,
                    selectedLeadingIconColor = app.pirannaal.ui.theme.LocalWorld.current.accent,
                ),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NameDropdown(title: String, names: List<Malayalam.Name>, selected: Int?, note: String? = null, onSelect: (Int) -> Unit) {
    var open by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = open, onExpandedChange = { open = it }) {
        TextField(
            value = selected?.let { "${names[it].en} · ${names[it].ml}" } ?: "",
            onValueChange = {}, readOnly = true, label = { Text(title) },
            shape = FieldShape, colors = fieldColors(app.pirannaal.ui.theme.LocalWorld.current.tileHigh),
            supportingText = note?.let { { Text(it) } },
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
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(noYear, role = Role.Checkbox) { noYear = it }.padding(horizontal = 28.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(checked = noYear, onCheckedChange = null)
                    Spacer(Modifier.width(12.dp))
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

/** The person's photo beside their name: a tile with a camera to add one; once set, a tap offers Change or Remove. */
@Composable
private fun PhotoSpot(photo: androidx.compose.ui.graphics.ImageBitmap?, onPick: () -> Unit, onRemove: () -> Unit) {
    val w = app.pirannaal.ui.theme.LocalWorld.current
    var menu by remember { mutableStateOf(false) }
    val label = stringResource(if (photo == null) R.string.add_photo else R.string.change_photo)
    Box {
        Box(
            Modifier.size(56.dp).clip(androidx.compose.foundation.shape.CircleShape).background(w.tile)
                .clickable(onClickLabel = label, role = androidx.compose.ui.semantics.Role.Button) { if (photo == null) onPick() else menu = true }
                .semantics { contentDescription = label },
            contentAlignment = Alignment.Center,
        ) {
            if (photo != null) androidx.compose.foundation.Image(photo, null, Modifier.matchParentSize(), contentScale = androidx.compose.ui.layout.ContentScale.Crop)
            else Icon(Icons.Outlined.AddAPhoto, null, Modifier.size(24.dp), tint = w.accent)
        }
        DropdownMenu(
            expanded = menu, onDismissRequest = { menu = false },
            shape = androidx.compose.foundation.shape.RoundedCornerShape(20.dp), containerColor = w.tile, tonalElevation = 0.dp, shadowElevation = if (w.dark) 0.dp else 8.dp,
        ) {
            val colors = androidx.compose.material3.MenuDefaults.itemColors(textColor = w.ink, leadingIconColor = w.muted)
            DropdownMenuItem(
                text = { Text(stringResource(R.string.change_photo), style = MaterialTheme.typography.bodyLarge) },
                leadingIcon = { Icon(Icons.Outlined.Image, null) },
                onClick = { menu = false; onPick() }, colors = colors, contentPadding = PaddingValues(horizontal = 18.dp),
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.remove_photo), style = MaterialTheme.typography.bodyLarge) },
                leadingIcon = { Icon(Icons.Outlined.Delete, null) },
                onClick = { menu = false; onRemove() }, colors = colors, contentPadding = PaddingValues(horizontal = 18.dp),
            )
        }
    }
}

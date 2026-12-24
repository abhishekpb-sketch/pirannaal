package app.pirannaal.ui

import androidx.compose.material.icons.outlined.Widgets
import app.pirannaal.widget.Widgets as HomeWidgets
import android.graphics.Typeface
import android.text.Spanned
import android.text.style.StyleSpan
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.app.AlarmManager
import android.app.LocaleManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.LocationManager
import android.net.Uri
import android.os.Build
import android.os.LocaleList
import android.os.PowerManager
import android.provider.Settings as AndroidSettings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.BatteryAlert
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.CalendarViewWeek
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Error
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import app.pirannaal.BuildConfig
import app.pirannaal.R
import app.pirannaal.astro.Place
import app.pirannaal.astro.StarRule
import app.pirannaal.astro.SunCalc
import app.pirannaal.astro.TwiceRule
import app.pirannaal.data.DarkMode
import app.pirannaal.data.DatePickerStyle
import app.pirannaal.data.NameStyle
import app.pirannaal.data.Places
import app.pirannaal.domain.Lead
import app.pirannaal.notify.Notifier
import app.pirannaal.notify.ReminderScheduler
import app.pirannaal.ui.theme.ThemeColors
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle

// ====================================================================== Settings

@Composable
fun SettingsScreen(vm: MainViewModel, nav: Nav) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val s by vm.settings.collectAsStateWithLifecycle()
    val labels = rememberLabels(s)
    var dialog by remember { mutableStateOf<String?>(null) }

    Scaffold(topBar = { BackTopBar(stringResource(R.string.menu_settings), onBack = { nav.back() }) }) { pad ->
        LazyColumn(Modifier.padding(pad).fillMaxSize(), contentPadding = PaddingValues(bottom = 32.dp)) {
            item { SectionTitle(stringResource(R.string.sec_calendar)) }
            item {
                SettingItem(stringResource(R.string.week_start), s.weekStart.getDisplayName(TextStyle.FULL, labels.locale), Icons.Outlined.CalendarViewWeek, { dialog = "week" })
            }
            item {
                SettingItem(
                    stringResource(R.string.date_picker), stringResource(
                        when (s.datePicker) { DatePickerStyle.WHEEL -> R.string.picker_wheel; DatePickerStyle.CALENDAR -> R.string.picker_calendar; DatePickerStyle.TYPING -> R.string.picker_typing }
                    ), Icons.Outlined.DateRange, { dialog = "picker" },
                )
            }
            item { SwitchItem(stringResource(R.string.show_zodiac), null, s.showZodiac, inset = true) { v -> vm.updateSettings { it.copy(showZodiac = v) } } }
            item { SwitchItem(stringResource(R.string.chinese_zodiac), null, s.showChineseZodiac, inset = true) { v -> vm.updateSettings { it.copy(showChineseZodiac = v) } } }
            // The launcher's own dialog places it, showing the widget with the real days in it.
            if (HomeWidgets.canPin(ctx)) item {
                SettingItem(stringResource(R.string.widget_setting), stringResource(R.string.widget_setting_sub), Icons.Outlined.Widgets, {
                    scope.launch { HomeWidgets.requestPin(ctx) }
                })
            }

            item { SectionTitle(stringResource(R.string.sec_malayalam)) }
            // The master switch: on, everything Malayalam is lit (dates and stars on the calendar, pirannaals in
            // every list, reminder and export, and the settings beneath it, which unfold under the switch); off,
            // the app is a plain birthday calendar.
            item(key = "malayalam") {
                Column {
                    SwitchItem(stringResource(R.string.malayalam_switch), stringResource(R.string.malayalam_switch_sub), s.malayalam, Icons.Outlined.NightsStay) { v ->
                        vm.updateSettings { it.copy(malayalam = v) }
                    }
                    Reveal(s.malayalam) {
                        Column {
                            SettingItem(stringResource(R.string.location), stringResource(R.string.location_sub, s.place.name), Icons.Outlined.Place, { nav.go(Routes.LOCATION) })
                            SettingItem(stringResource(R.string.sunrise_setting), labels.sunriseMode(s.rules.sunrise).cap(labels), Icons.Outlined.WbSunny, { dialog = "sunrise" })
                            SettingItem(
                                stringResource(R.string.star_rule), stringResource(if (s.rules.star == StarRule.SIX_NAZHIKA) R.string.rule_six else R.string.rule_tenth),
                                Icons.Outlined.Star, { dialog = "star" },
                            )
                            SettingItem(
                                stringResource(R.string.twice_rule), stringResource(
                                    when (s.rules.twice) {
                                        TwiceRule.SECOND_UNLESS_SANKRANTI -> R.string.twice_kerala
                                        TwiceRule.ALWAYS_FIRST -> R.string.twice_first
                                        TwiceRule.ALWAYS_SECOND -> R.string.twice_second
                                    }
                                ), Icons.Outlined.DateRange, { dialog = "twice" },
                            )
                            SettingItem(
                                stringResource(R.string.name_style), stringResource(
                                    when (s.nameStyle) { NameStyle.ENGLISH -> R.string.names_en; NameStyle.MALAYALAM -> R.string.names_ml; NameStyle.BOTH -> R.string.names_both }
                                ), Icons.Outlined.Translate, { dialog = "names" },
                            )
                            SettingItem(stringResource(R.string.how_title), stringResource(R.string.how_sub), Icons.Outlined.Info, { nav.go(Routes.info("how")) })
                        }
                    }
                }
            }

            item { SectionTitle(stringResource(R.string.sec_appearance)) }
            item {
                Column(Modifier.padding(horizontal = 20.dp, vertical = 10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Palette, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(18.dp))
                        Text(stringResource(R.string.app_colour), style = MaterialTheme.typography.bodyLarge)
                    }
                    Spacer(Modifier.height(12.dp))
                    ColorSwatches(
                        ThemeColors, s.themeColor.takeIf { it in ThemeColors } ?: ThemeColors[0],
                        listOf(R.string.colour_blue, R.string.colour_green, R.string.colour_plum, R.string.colour_red).map { stringResource(it) },
                        Modifier.padding(start = 40.dp),
                    ) { c ->
                        vm.updateSettings { it.copy(themeColor = c, dynamicColor = false) }
                    }
                }
            }
            item {
                SettingItem(
                    stringResource(R.string.day_night), stringResource(
                        when (s.darkMode) { DarkMode.SYSTEM -> R.string.by_system; DarkMode.LIGHT -> R.string.light; DarkMode.DARK -> R.string.dark }
                    ), Icons.Outlined.DarkMode, { dialog = "dark" },
                )
            }
            item {
                SettingItem(stringResource(R.string.language), AppLocale.label(ctx), Icons.Outlined.Language, { dialog = "lang" })
            }

            item { SectionTitle(stringResource(R.string.sec_notifications)) }
            item { SettingItem(stringResource(R.string.menu_notifications), stringResource(R.string.everyone_is, labels.leads(s.remindLeads)), Icons.Outlined.Notifications, { nav.go(Routes.REMINDERS) }) }
            item { SwitchItem(stringResource(R.string.notification_sound), null, s.notificationSound, Icons.AutoMirrored.Outlined.VolumeUp) { v -> vm.updateSettings { it.copy(notificationSound = v) } } }
            item { SettingItem(stringResource(R.string.troubleshoot), stringResource(R.string.troubleshoot_sub), Icons.Outlined.BugReport, { nav.go(Routes.TROUBLESHOOT) }) }

            item { SectionTitle(stringResource(R.string.sec_data)) }
            item { SwitchItem(stringResource(R.string.show_deleted), stringResource(R.string.show_deleted_sub), s.showDeleted, inset = true) { v -> vm.updateSettings { it.copy(showDeleted = v) } } }
            item { SettingItem(stringResource(R.string.recently_deleted), null, Icons.Outlined.Delete, { nav.go(Routes.TRASH) }) }

            item { SectionTitle(stringResource(R.string.sec_about)) }
            item { SettingItem(stringResource(R.string.privacy), null, Icons.Outlined.PrivacyTip, { nav.go(Routes.info("privacy")) }) }
            item { SettingItem(stringResource(R.string.licenses), null, Icons.Outlined.Description, { nav.go(Routes.info("licenses")) }) }
            item { SettingItem(stringResource(R.string.app_version), "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})", Icons.Outlined.Info) }
            item {
                SettingItem(stringResource(R.string.check_updates), app.pirannaal.update.Updater.RELEASES_PAGE.removePrefix("https://"), Icons.Outlined.SystemUpdate, {
                    vm.checkForUpdate(manual = true) { found ->
                        when (found) {
                            null -> Toast.makeText(ctx, ctx.getString(R.string.update_offline), Toast.LENGTH_SHORT).show()
                            false -> Toast.makeText(ctx, ctx.getString(R.string.up_to_date, BuildConfig.VERSION_NAME), Toast.LENGTH_SHORT).show()
                            true -> Unit
                        }
                    }
                })
            }
        }
    }

    when (dialog) {
        "sunrise" -> ChoiceDialog(
            stringResource(R.string.sunrise_setting),
            listOf(SunCalc.Mode.TRADITIONAL to stringResource(R.string.sunrise_traditional_short).cap(labels), SunCalc.Mode.APPARENT to stringResource(R.string.sunrise_apparent_short).cap(labels)),
            s.rules.sunrise, { dialog = null },
            subtitles = mapOf(SunCalc.Mode.TRADITIONAL to stringResource(R.string.sunrise_traditional_sub), SunCalc.Mode.APPARENT to stringResource(R.string.sunrise_apparent_sub)),
        ) { v -> vm.updateSettings { it.copy(rules = it.rules.copy(sunrise = v)) } }
        "star" -> ChoiceDialog(
            stringResource(R.string.star_rule),
            listOf(StarRule.SIX_NAZHIKA to stringResource(R.string.rule_six), StarRule.TENTH_OF_STAR to stringResource(R.string.rule_tenth)),
            s.rules.star, { dialog = null },
            subtitles = mapOf(StarRule.SIX_NAZHIKA to stringResource(R.string.rule_six_sub), StarRule.TENTH_OF_STAR to stringResource(R.string.rule_tenth_sub)),
        ) { v -> vm.updateSettings { it.copy(rules = it.rules.copy(star = v)) } }
        "twice" -> ChoiceDialog(
            stringResource(R.string.twice_rule),
            listOf(
                TwiceRule.SECOND_UNLESS_SANKRANTI to stringResource(R.string.twice_kerala),
                TwiceRule.ALWAYS_FIRST to stringResource(R.string.twice_first),
                TwiceRule.ALWAYS_SECOND to stringResource(R.string.twice_second),
            ),
            s.rules.twice, { dialog = null },
            subtitles = mapOf(TwiceRule.SECOND_UNLESS_SANKRANTI to stringResource(R.string.twice_kerala_sub)),
        ) { v -> vm.updateSettings { it.copy(rules = it.rules.copy(twice = v)) } }
        "names" -> ChoiceDialog(
            stringResource(R.string.name_style),
            listOf(NameStyle.ENGLISH to stringResource(R.string.names_en), NameStyle.MALAYALAM to stringResource(R.string.names_ml), NameStyle.BOTH to stringResource(R.string.names_both)),
            s.nameStyle, { dialog = null },
        ) { v -> vm.updateSettings { it.copy(nameStyle = v) } }
        "week" -> ChoiceDialog(
            stringResource(R.string.week_start),
            listOf(DayOfWeek.SUNDAY, DayOfWeek.MONDAY, DayOfWeek.SATURDAY).map { it to it.getDisplayName(TextStyle.FULL, labels.locale) },
            s.weekStart, { dialog = null },
        ) { v -> vm.updateSettings { it.copy(weekStart = v) } }
        "picker" -> ChoiceDialog(
            stringResource(R.string.date_picker),
            listOf(
                DatePickerStyle.WHEEL to stringResource(R.string.picker_wheel),
                DatePickerStyle.CALENDAR to stringResource(R.string.picker_calendar),
                DatePickerStyle.TYPING to stringResource(R.string.picker_typing),
            ),
            s.datePicker, { dialog = null },
        ) { v -> vm.updateSettings { it.copy(datePicker = v) } }
        "dark" -> ChoiceDialog(
            stringResource(R.string.day_night),
            listOf(DarkMode.SYSTEM to stringResource(R.string.by_system), DarkMode.LIGHT to stringResource(R.string.light), DarkMode.DARK to stringResource(R.string.dark)),
            s.darkMode, { dialog = null },
        ) { v -> vm.updateSettings { it.copy(darkMode = v) } }
        "lang" -> ChoiceDialog(
            stringResource(R.string.language),
            listOf("" to stringResource(R.string.by_system), "en" to "English", "ml" to "മലയാളം"),
            AppLocale.current(ctx), { dialog = null },
        ) { v -> AppLocale.set(ctx, v) }
    }
}

/** In-app language: the system per-app language on Android 13+, a stored choice before that. */
object AppLocale {
    private const val PREF = "app_locale"

    fun current(ctx: Context): String =
        if (Build.VERSION.SDK_INT >= 33) ctx.getSystemService(LocaleManager::class.java).applicationLocales.toLanguageTags().substringBefore('-')
        else ctx.getSharedPreferences(PREF, 0).getString("tag", "")!!

    fun label(ctx: Context): String = when (current(ctx)) {
        "en" -> "English"
        "ml" -> "മലയാളം"
        else -> ctx.getString(R.string.by_system)
    }

    fun set(ctx: Context, tag: String) {
        if (Build.VERSION.SDK_INT >= 33) {
            ctx.getSystemService(LocaleManager::class.java).applicationLocales =
                if (tag.isEmpty()) LocaleList.getEmptyLocaleList() else LocaleList.forLanguageTags(tag)
        } else {
            ctx.getSharedPreferences(PREF, 0).edit().putString("tag", tag).commit()
            (ctx as? Activity)?.recreate()
        }
    }

    /** Before Android 13, wrap the activity context with the stored language. */
    fun wrap(base: Context): Context {
        if (Build.VERSION.SDK_INT >= 33) return base
        val tag = base.getSharedPreferences(PREF, 0).getString("tag", "")!!
        if (tag.isEmpty()) return base
        val conf = android.content.res.Configuration(base.resources.configuration)
        conf.setLocale(java.util.Locale.forLanguageTag(tag))
        return base.createConfigurationContext(conf)
    }
}

// ====================================================================== Reminders

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RemindersScreen(vm: MainViewModel, nav: Nav) {
    val ctx = LocalContext.current
    val s by vm.settings.collectAsStateWithLifecycle()
    var timeDialog by remember { mutableStateOf(false) }
    var canPost by remember { mutableStateOf(Notifier.canPost(ctx)) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { canPost = Notifier.canPost(ctx) }
    val labels = rememberLabels(s)
    val timeText = labels.clock(s.remindAt)

    Scaffold(topBar = { BackTopBar(stringResource(R.string.menu_notifications), onBack = { nav.back() }) }) { pad ->
        LazyColumn(Modifier.padding(pad).fillMaxSize(), contentPadding = PaddingValues(bottom = 32.dp)) {
            if (!canPost) item {
                InfoCard(Modifier.padding(16.dp), container = MaterialTheme.colorScheme.errorContainer) {
                    Text(stringResource(R.string.notifications_blocked), color = MaterialTheme.colorScheme.onErrorContainer)
                    Spacer(Modifier.height(8.dp))
                    Button(onClick = {
                        if (Build.VERSION.SDK_INT >= 33) permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                        else ctx.startActivity(Intent(AndroidSettings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(AndroidSettings.EXTRA_APP_PACKAGE, ctx.packageName))
                    }) { Text(stringResource(R.string.allow)) }
                }
            }
            item { SettingItem(stringResource(R.string.remind_time), timeText, Icons.Outlined.AccessTime, { timeDialog = true }) }
            item {
                Column {
                    SectionTitle(stringResource(R.string.remind_when))
                    Text(
                        stringResource(R.string.remind_when_sub), style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 4.dp),
                    )
                }
            }
            fun toggle(l: Int) = vm.updateSettings { it.copy(remindLeads = if (l in it.remindLeads) it.remindLeads - l else it.remindLeads + l) }
            items(Lead.DAYS, key = { it }) { l -> CheckboxRow(labels.lead(l), null, l in s.remindLeads) { toggle(l) } }
            item {
                Column {
                    SectionTitle(stringResource(R.string.midnight_wish))
                    Text(
                        stringResource(R.string.midnight_wish_sub), style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 4.dp),
                    )
                }
            }
            items(Lead.EVES, key = { it }) { l ->
                CheckboxRow(labels.lead(l), stringResource(R.string.night_before_at, labels.clock(24 * 60 + l)), l in s.remindLeads) { toggle(l) }
            }
            item { SectionTitle(stringResource(R.string.remind_what)) }
            item { SwitchItem(stringResource(if (s.malayalam) R.string.remind_dates else R.string.remind_dates_plain), null, s.remindDates, inset = true) { v -> vm.updateSettings { it.copy(remindDates = v) } } }
            if (s.malayalam) item { SwitchItem(stringResource(R.string.remind_pirannaals), null, s.remindPirannaals, inset = true) { v -> vm.updateSettings { it.copy(remindPirannaals = v) } } }
            item { SwitchItem(stringResource(R.string.notification_sound), null, s.notificationSound, inset = true) { v -> vm.updateSettings { it.copy(notificationSound = v) } } }
            item {
                SwitchItem(stringResource(R.string.alarm_on_day), stringResource(R.string.alarm_on_day_sub), s.alarmOnDay, inset = true) { v ->
                    vm.updateSettings { it.copy(alarmOnDay = v) }
                    if (v) Notifier.createAlarmChannel(ctx)
                }
            }
            item {
                FlowRow(Modifier.padding(20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    FilledTonalButton(onClick = { Notifier.test(ctx) }) { Text(stringResource(R.string.send_test), maxLines = 1) }
                    TextButton(onClick = { nav.go(Routes.TROUBLESHOOT) }) { Text(stringResource(R.string.troubleshoot), maxLines = 1) }
                }
            }
        }
    }
    if (timeDialog) {
        val st = rememberTimePickerState(s.remindAt / 60, s.remindAt % 60)
        AlertDialog(
            onDismissRequest = { timeDialog = false },
            title = { Text(stringResource(R.string.remind_time)) },
            text = { TimePicker(st) },
            confirmButton = { TextButton(onClick = { vm.updateSettings { it.copy(remindAt = st.hour * 60 + st.minute) }; timeDialog = false }) { Text(stringResource(R.string.ok)) } },
            dismissButton = { TextButton(onClick = { timeDialog = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

// ====================================================================== Troubleshoot

@SuppressLint("BatteryLife")
@Composable
fun TroubleshootScreen(vm: MainViewModel, nav: Nav) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val s by vm.settings.collectAsStateWithLifecycle()
    var tick by remember { mutableIntStateOf(0) }
    val lifecycle = LocalLifecycleOwner.current
    LaunchedEffect(Unit) { lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) { tick++ } }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { tick++ }

    val notifOk = remember(tick) { Notifier.canPost(ctx) }
    val exactOk = remember(tick) { Build.VERSION.SDK_INT < 31 || ctx.getSystemService(AlarmManager::class.java).canScheduleExactAlarms() }
    val batteryOk = remember(tick) { ctx.getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(ctx.packageName) }
    val next = remember(tick, s) { ReminderScheduler.nextTrigger(ctx) }
    val labels = rememberLabels(s)

    Scaffold(topBar = { BackTopBar(stringResource(R.string.troubleshoot), onBack = { nav.back() }) }) { pad ->
        Column(Modifier.padding(pad).fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            CheckRow(notifOk, stringResource(R.string.ts_notifications), stringResource(if (notifOk) R.string.ts_ok else R.string.ts_notifications_fix)) {
                if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED)
                    permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                else ctx.startActivity(Intent(AndroidSettings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(AndroidSettings.EXTRA_APP_PACKAGE, ctx.packageName))
            }
            CheckRow(exactOk, stringResource(R.string.ts_alarms), stringResource(if (exactOk) R.string.ts_ok else R.string.ts_alarms_fix)) {
                if (Build.VERSION.SDK_INT >= 31) ctx.startActivity(Intent(AndroidSettings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${ctx.packageName}")))
            }
            CheckRow(batteryOk, stringResource(R.string.ts_battery), stringResource(if (batteryOk) R.string.ts_ok else R.string.ts_battery_fix), warnOnly = true) {
                runCatching { ctx.startActivity(Intent(AndroidSettings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:${ctx.packageName}"))) }
                    .onFailure { ctx.startActivity(Intent(AndroidSettings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)) }
            }
            InfoCard {
                Text(stringResource(R.string.ts_next), style = MaterialTheme.typography.titleSmall, color = app.pirannaal.ui.theme.LocalWorld.current.muted)
                Text(labels.dateFull(next.toLocalDate()) + SEP + labels.clock(next.toLocalTime().toSecondOfDay() / 60), style = MaterialTheme.typography.bodyLarge)
            }
            InfoCard {
                Text(stringResource(R.string.ts_oem), style = MaterialTheme.typography.bodyMedium)
                TextButton(onClick = {
                    ctx.startActivity(Intent(AndroidSettings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${ctx.packageName}")))
                }) { Text(stringResource(R.string.ts_open_app_settings)) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                FilledTonalButton(onClick = { Notifier.test(ctx) }) { Text(stringResource(R.string.send_test)) }
                TextButton(onClick = {
                    scope.launch {
                        ReminderScheduler.deliver(ctx, LocalDate.now(), force = true)
                        Toast.makeText(ctx, ctx.getString(R.string.ts_ran_today), Toast.LENGTH_SHORT).show()
                    }
                }) { Text(stringResource(R.string.ts_run_today)) }
            }
        }
    }
}

@Composable
private fun CheckRow(ok: Boolean, title: String, body: String, warnOnly: Boolean = false, fix: () -> Unit) {
    InfoCard {
        Row(verticalAlignment = Alignment.Top) {
            Icon(
                when { ok -> Icons.Outlined.CheckCircle; warnOnly -> Icons.Outlined.BatteryAlert; else -> Icons.Outlined.Error },
                null,
                tint = when { ok -> MaterialTheme.colorScheme.primary; warnOnly -> MaterialTheme.colorScheme.tertiary; else -> MaterialTheme.colorScheme.error },
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (!ok) TextButton(onClick = fix) { Text(stringResource(R.string.fix)) }
            }
        }
    }
}

// ====================================================================== Location

@Composable
fun LocationScreen(vm: MainViewModel, nav: Nav) {
    val ctx = LocalContext.current
    val s by vm.settings.collectAsStateWithLifecycle()
    var query by remember { mutableStateOf("") }
    var custom by remember { mutableStateOf(false) }

    fun choose(p: Place) { vm.updateSettings { it.copy(place = p, placeTipDismissed = true) }; nav.back() }

    @SuppressLint("MissingPermission")
    fun useMyLocation() {
        val lm = ctx.getSystemService(LocationManager::class.java)
        val loc = lm.getProviders(true).mapNotNull { runCatching { lm.getLastKnownLocation(it) }.getOrNull() }.maxByOrNull { it.time }
        if (loc == null) {
            Toast.makeText(ctx, ctx.getString(R.string.no_location), Toast.LENGTH_LONG).show(); return
        }
        val name = ctx.getString(R.string.my_location) + " (%.2f, %.2f)".format(loc.latitude, loc.longitude)
        choose(Place(name, loc.latitude, loc.longitude, ZoneId.systemDefault().id))
    }
    val perm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted -> if (granted) useMyLocation() }

    Scaffold(topBar = { BackTopBar(stringResource(R.string.location), onBack = { nav.back() }) }) { pad ->
        LazyColumn(Modifier.padding(pad).fillMaxSize(), contentPadding = PaddingValues(bottom = 32.dp)) {
            item {
                Text(
                    stringResource(R.string.location_explain), style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                )
            }
            item {
                SettingItem(stringResource(R.string.current), "${s.place.name} · %.4f, %.4f · %s".format(s.place.lat, s.place.lon, s.place.zoneId), Icons.Outlined.CheckCircle)
            }
            item {
                SettingItem(stringResource(R.string.use_my_location), stringResource(R.string.use_my_location_sub), Icons.Outlined.MyLocation, {
                    if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED) useMyLocation()
                    else perm.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                })
            }
            item { SettingItem(stringResource(R.string.enter_coordinates), null, Icons.Outlined.Place, { custom = true }) }
            item {
                SearchField(query, { query = it }, stringResource(R.string.search_city), Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
            }
            val q = query.trim().lowercase()
            val kerala = Places.kerala.filter { q.isEmpty() || it.name.lowercase().contains(q) }
            val other = Places.elsewhere.filter { q.isEmpty() || it.name.lowercase().contains(q) }
            if (kerala.isNotEmpty()) item { SectionTitle(stringResource(R.string.kerala)) }
            items(kerala) { p -> PlaceRow(p, p == s.place) { choose(p) } }
            if (other.isNotEmpty()) item { SectionTitle(stringResource(R.string.elsewhere)) }
            items(other) { p -> PlaceRow(p, p == s.place) { choose(p) } }
        }
    }

    if (custom) {
        var name by remember { mutableStateOf("") }
        var lat by remember { mutableStateOf("") }
        var lon by remember { mutableStateOf("") }
        var zone by remember { mutableStateOf(ZoneId.systemDefault().id) }
        val valid = lat.toDoubleOrNull()?.let { it in -66.0..66.0 } == true && lon.toDoubleOrNull()?.let { it in -180.0..180.0 } == true &&
            runCatching { ZoneId.of(zone) }.isSuccess
        AlertDialog(
            onDismissRequest = { custom = false },
            title = { Text(stringResource(R.string.enter_coordinates)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(name, { name = it }, label = { Text(stringResource(R.string.name)) }, singleLine = true)
                    OutlinedTextField(lat, { lat = it }, label = { Text(stringResource(R.string.latitude)) }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                    OutlinedTextField(lon, { lon = it }, label = { Text(stringResource(R.string.longitude)) }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                    OutlinedTextField(zone, { zone = it }, label = { Text(stringResource(R.string.time_zone)) }, singleLine = true)
                }
            },
            confirmButton = {
                TextButton(enabled = valid, onClick = {
                    custom = false
                    choose(Place(name.ifBlank { "%.3f, %.3f".format(lat.toDouble(), lon.toDouble()) }, lat.toDouble(), lon.toDouble(), zone))
                }) { Text(stringResource(R.string.ok)) }
            },
            dismissButton = { TextButton(onClick = { custom = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

@Composable
private fun PlaceRow(p: Place, selected: Boolean, onClick: () -> Unit) {
    // Every row keeps the check's column, so choosing a place does not shift its name. The time zone is shown
    // only where it differs from India's, since every Kerala place shares it.
    val zone = p.zoneId.takeIf { it != "Asia/Kolkata" }?.let { java.util.TimeZone.getTimeZone(it).getDisplayName(false, java.util.TimeZone.LONG, LocalConfiguration.current.locales[0]) }
    SettingItem(p.name, zone, if (selected) Icons.Outlined.CheckCircle else null, onClick, inset = true)
}

// ====================================================================== Trash

@Composable
fun TrashScreen(vm: MainViewModel, nav: Nav) {
    val deleted by vm.deleted.collectAsStateWithLifecycle()
    val s by vm.settings.collectAsStateWithLifecycle()
    val labels = rememberLabels(s)
    var confirm by remember { mutableStateOf(false) }
    Scaffold(topBar = {
        BackTopBar(stringResource(R.string.recently_deleted), onBack = { nav.back() }) {
            if (deleted.isNotEmpty()) TextButton(onClick = { confirm = true }) { Text(stringResource(R.string.empty_trash)) }
        }
    }) { pad ->
        LazyColumn(Modifier.padding(pad).fillMaxSize(), contentPadding = PaddingValues(16.dp)) {
            item {
                Text(stringResource(R.string.trash_note), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(bottom = 12.dp))
            }
            if (deleted.isEmpty()) item { Text(stringResource(R.string.trash_empty), Modifier.padding(vertical = 24.dp)) }
            items(deleted, key = { it.id }) { e ->
                Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    EventBadge(e.color, e.initial, e.hasPirannaal && s.malayalam, 40.dp, photoOf = e.id)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(e.name, style = MaterialTheme.typography.titleMedium)
                        Text(labels.kind(e), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    TextButton(onClick = { vm.restore(e.id) }) { Icon(Icons.Outlined.Restore, null, Modifier.size(18.dp)); Spacer(Modifier.width(4.dp)); Text(stringResource(R.string.restore)) }
                    TextButton(onClick = { vm.deleteForever(e.id) }) { Icon(Icons.Outlined.DeleteSweep, stringResource(R.string.delete_forever)) }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
        }
    }
    if (confirm) AlertDialog(
        onDismissRequest = { confirm = false },
        title = { Text(stringResource(R.string.empty_trash)) },
        text = { Text(stringResource(R.string.empty_trash_body)) },
        confirmButton = { TextButton(onClick = { vm.emptyTrash(); confirm = false }) { Text(stringResource(R.string.delete_forever)) } },
        dismissButton = { TextButton(onClick = { confirm = false }) { Text(stringResource(R.string.cancel)) } },
    )
}

// ====================================================================== Info pages

@Composable
fun InfoScreen(kind: String, nav: Nav) {
    val (title, body) = when (kind) {
        "privacy" -> R.string.privacy to R.string.privacy_body
        "licenses" -> R.string.licenses to R.string.licenses_body
        else -> R.string.how_title to R.string.how_body
    }
    val ctx = LocalContext.current
    // Paragraphs apart, the bold lead of each section kept, and bullets hung so a wrapped line starts under
    // its words, not under the dot.
    val text = remember(body, ctx) { ctx.resources.getText(body).toAnnotated() }
    Scaffold(topBar = { BackTopBar(stringResource(title), onBack = { nav.back() }) }) { pad ->
        Column(
            Modifier.padding(pad).fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            for (para in text.splitOn("\n\n")) Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for (line in para.splitOn("\n")) {
                    if (line.text.startsWith("• ")) Row {
                        Text("•", Modifier.width(18.dp), style = MaterialTheme.typography.bodyLarge)
                        Text(line.subSequence(2, line.length), style = MaterialTheme.typography.bodyLarge)
                    } else Text(line, style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
    }
}

private fun CharSequence.toAnnotated(): AnnotatedString = buildAnnotatedString {
    append(this@toAnnotated.toString())
    val spanned = this@toAnnotated as? Spanned ?: return@buildAnnotatedString
    for (span in spanned.getSpans(0, spanned.length, StyleSpan::class.java)) if (span.style == Typeface.BOLD) {
        addStyle(SpanStyle(fontWeight = FontWeight.SemiBold), spanned.getSpanStart(span), spanned.getSpanEnd(span))
    }
}

private fun AnnotatedString.splitOn(sep: String): List<AnnotatedString> {
    val out = mutableListOf<AnnotatedString>()
    var start = 0
    while (true) {
        val i = text.indexOf(sep, start)
        if (i < 0) { out += subSequence(start, length); return out.filter { it.text.isNotBlank() } }
        out += subSequence(start, i)
        start = i + sep.length
    }
}

/** A setting's value shown on its own, as a label, starts with a capital; the same words mid-sentence do not. */
private fun String.cap(labels: Labels) = replaceFirstChar { it.titlecase(labels.locale) }

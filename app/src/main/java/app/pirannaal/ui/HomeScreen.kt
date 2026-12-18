package app.pirannaal.ui

import android.content.Context
import android.content.Intent
import android.print.PrintAttributes
import android.print.PrintManager
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.animateColor
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.pirannaal.R
import app.pirannaal.astro.Malayalam
import app.pirannaal.astro.OutOfRangeException
import app.pirannaal.data.Event
import app.pirannaal.data.NameStyle
import app.pirannaal.data.Settings
import app.pirannaal.domain.OccType
import app.pirannaal.domain.Occurrence
import app.pirannaal.domain.Zodiac
import app.pirannaal.io.DataIO
import app.pirannaal.ui.theme.Anek
import app.pirannaal.ui.theme.LocalWorld
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import kotlin.math.sign
import java.time.format.TextStyle as JTextStyle

const val MIN_YEAR = 1901
const val MAX_YEAR = 2148

enum class Tab { CALENDAR, UPCOMING, PEOPLE }

/**
 * False for the first frame, then true: lets off-screen pages wait until the visible one is on screen,
 * both at app start and when coming back to the home screen (where the return animation is running).
 */
@Composable
fun rememberAfterFirstFrame(): Boolean {
    var ready by remember { mutableStateOf(false) }
    if (!ready) LaunchedEffect(Unit) { withFrameNanos { }; ready = true }
    return ready
}

@Composable
fun rememberLabels(settings: Settings): Labels {
    val ctx = LocalContext.current
    val conf = LocalConfiguration.current
    return remember(settings, conf) { Labels(ctx, settings) }
}

// ====================================================================== shell

@Composable
fun HomeScreen(vm: MainViewModel, nav: Nav) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val events by vm.events.collectAsStateWithLifecycle()
    val upcoming by vm.upcoming.collectAsStateWithLifecycle()
    val today by vm.today.collectAsStateWithLifecycle()
    val calc by vm.calc.collectAsStateWithLifecycle()
    val labels = rememberLabels(settings)
    val w = LocalWorld.current

    // Tabs are pages: swipe left/right between Calendar, Upcoming and People, or tap the bottom bar.
    val tabs = rememberPagerState(initialPage = 0) { Tab.entries.size }
    val warm = rememberAfterFirstFrame()
    var dialog by remember { mutableStateOf<String?>(null) }
    var printYear by remember { mutableStateOf(today.year) }
    BackHandler(enabled = tabs.currentPage != 0) { scope.launch { tabs.animateScrollToPage(0) } }

    fun toast(msg: String) = Toast.makeText(ctx, msg, Toast.LENGTH_LONG).show()
    val exportJson = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        scope.launch {
            val all = withContext(Dispatchers.IO) { vm.app.db.events().all() }
            withContext(Dispatchers.IO) { ctx.contentResolver.openOutputStream(uri)?.use { it.write(DataIO.toJson(all).toByteArray()) } }
            toast(ctx.getString(R.string.exported_n, all.size))
        }
    }
    val exportCsv = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        scope.launch {
            withContext(Dispatchers.IO) { ctx.contentResolver.openOutputStream(uri)?.use { it.write(DataIO.toCsv(events).toByteArray()) } }
            toast(ctx.getString(R.string.exported_n, events.size))
        }
    }
    val exportIcs = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/calendar")) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        scope.launch {
            val text = withContext(Dispatchers.Default) { DataIO.toIcs(events, calc.occ, labels, today, 10) }
            withContext(Dispatchers.IO) { ctx.contentResolver.openOutputStream(uri)?.use { it.write(text.toByteArray()) } }
            toast(ctx.getString(R.string.exported_n, events.size))
        }
    }
    val onMenu: (String) -> Unit = { key ->
        when (key) {
            "reminders" -> nav.go(Routes.REMINDERS)
            "import" -> nav.go(Routes.IMPORT)
            "sync" -> nav.go(Routes.SYNC)
            "settings" -> nav.go(Routes.SETTINGS)
            "add" -> nav.edit(0, null)
            else -> dialog = key
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        bottomBar = {
            NavigationBar(containerColor = w.shell) {
                val items = listOf(
                    Triple(Tab.CALENDAR, Icons.Rounded.CalendarMonth, R.string.tab_calendar),
                    Triple(Tab.UPCOMING, Icons.Rounded.Celebration, R.string.tab_upcoming),
                    Triple(Tab.PEOPLE, Icons.Rounded.Groups, R.string.tab_people),
                )
                for ((t, icon, label) in items) NavigationBarItem(
                    selected = tabs.targetPage == t.ordinal, onClick = { scope.launch { tabs.animateScrollToPage(t.ordinal) } },
                    icon = { Icon(icon, null) }, label = { Text(stringResource(label)) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Color(0xFF161311), selectedTextColor = w.onShell,
                        indicatorColor = w.shellAccent, unselectedIconColor = w.onShellMuted, unselectedTextColor = w.onShellMuted,
                    ),
                )
            }
        },
        floatingActionButton = { AddButton { nav.edit(0, null) } },
    ) { pad ->
        HorizontalPager(tabs, Modifier.padding(pad).fillMaxSize(), beyondViewportPageCount = if (warm) 2 else 0, key = { it }) { page ->
            when (Tab.entries[page]) {
                Tab.CALENDAR -> CalendarTab(vm, nav, events, calc, settings, today, labels, onMenu, onSearch = { scope.launch { tabs.animateScrollToPage(Tab.UPCOMING.ordinal) } }) { printYear = it }
                Tab.UPCOMING -> UpcomingTab(vm, nav, upcoming, events, calc, settings, today, labels, onMenu)
                Tab.PEOPLE -> PeopleTab(vm, nav, settings, labels, onMenu)
            }
        }
    }

    when (dialog) {
        "export" -> ActionDialog(
            stringResource(R.string.menu_export), onDismiss = { dialog = null },
            options = listOf(
                stringResource(R.string.export_json) to stringResource(R.string.export_json_sub),
                stringResource(R.string.export_csv) to stringResource(R.string.export_csv_sub),
                stringResource(R.string.export_ics) to stringResource(R.string.export_ics_sub),
            ),
        ) { i ->
            dialog = null
            when (i) {
                0 -> exportJson.launch("pirannaal-backup-$today.json")
                1 -> exportCsv.launch("pirannaal-$today.csv")
                2 -> exportIcs.launch("pirannaal-$today.ics")
            }
        }
        "share" -> ActionDialog(
            stringResource(R.string.menu_share), onDismiss = { dialog = null },
            options = listOf(
                stringResource(R.string.share_text) to stringResource(R.string.share_text_sub),
                stringResource(R.string.share_ics) to stringResource(R.string.share_ics_sub),
                stringResource(R.string.share_backup) to stringResource(R.string.share_backup_sub),
            ),
        ) { i ->
            dialog = null
            scope.launch {
                when (i) {
                    0 -> {
                        val text = DataIO.shareText(upcoming.orEmpty(), labels)
                        ctx.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text), null))
                    }
                    1 -> {
                        val text = withContext(Dispatchers.Default) { DataIO.toIcs(events, calc.occ, labels, today, 10) }
                        shareFile(ctx, "pirannaal.ics", "text/calendar", text)
                    }
                    2 -> {
                        val all = withContext(Dispatchers.IO) { vm.app.db.events().all() }
                        shareFile(ctx, "pirannaal-backup.json", "application/json", DataIO.toJson(all))
                    }
                }
            }
        }
        "print" -> ActionDialog(
            stringResource(R.string.menu_print), onDismiss = { dialog = null },
            options = listOf(
                stringResource(R.string.print_year, printYear) to stringResource(R.string.print_year_sub),
                stringResource(R.string.print_year, printYear + 1) to stringResource(R.string.print_year_sub),
            ),
        ) { i ->
            dialog = null
            scope.launch {
                val y = printYear + i
                val data = vm.yearOccurrences(y, events, calc)
                printHtml(ctx, DataIO.printHtml(y, data, labels, settings.weekStart, ctx.getString(R.string.app_name)), "Pirannaal $y")
            }
        }
    }
}

/**
 * The red-ochre add button. Tapping it opens the new-person form out of the button itself: the button
 * grows to fill the screen while its pigment gives way to the ground the form is painted on, and the
 * form shrinks back into it on Back or Save.
 */
@Composable
private fun AddButton(onClick: () -> Unit) {
    val w = LocalWorld.current
    val ground = MaterialTheme.colorScheme.background
    val add = rememberAddButtonContainer()
    val t = LocalNavScope.current?.transition
    val container: Color
    val mark: Float
    if (t != null) {
        // Visible = resting on the home screen. Only the add form (a shared-bounds match) morphs the button.
        val c by t.animateColor(
            transitionSpec = { if (targetState == EnterExitState.Visible) tween(Motion.ADD_CLOSE - 60, delayMillis = 60) else tween(200) },
            label = "addColor",
        ) { st -> if (st == EnterExitState.Visible || !add.morphing) w.ochre else ground }
        val a by t.animateFloat(
            transitionSpec = { if (targetState == EnterExitState.Visible) tween(140, delayMillis = Motion.ADD_CLOSE - 140) else tween(90) },
            label = "addMark",
        ) { st -> if (st == EnterExitState.Visible || !add.morphing) 1f else 0f }
        container = c; mark = a
    } else {
        container = w.ochre; mark = 1f
    }
    FloatingActionButton(
        onClick = onClick, containerColor = container, contentColor = Color.White, shape = add.shape,
        modifier = add.modifier.border(2.dp, w.contour.copy(alpha = w.contour.alpha * mark), add.shape),
    ) { Icon(Icons.Rounded.Add, stringResource(R.string.add), Modifier.size(30.dp).alpha(mark)) }
}

@Composable
private fun OverflowMenu(onMenu: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { open = true }) { Icon(Icons.Rounded.MoreVert, stringResource(R.string.more)) }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            val rows = listOf(
                Triple("reminders", Icons.Rounded.Notifications, R.string.menu_notifications),
                Triple("import", Icons.Rounded.Download, R.string.menu_import),
                Triple("share", Icons.Rounded.Share, R.string.menu_share),
                Triple("export", Icons.Rounded.Upload, R.string.menu_export),
                Triple("print", Icons.Rounded.Print, R.string.menu_print),
                Triple("sync", Icons.Rounded.Sync, R.string.menu_sync),
                Triple("settings", Icons.Rounded.Settings, R.string.menu_settings),
            )
            for ((key, icon, text) in rows) DropdownMenuItem(
                text = { Text(stringResource(text)) }, leadingIcon = { Icon(icon, null) },
                onClick = { open = false; onMenu(key) },
            )
        }
    }
}

@Composable
private fun ActionDialog(title: String, options: List<Pair<String, String>>, onDismiss: () -> Unit, onPick: (Int) -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                options.forEachIndexed { i, (t, sub) ->
                    ListItem(
                        headlineContent = { Text(t) }, supportingContent = { Text(sub) },
                        modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable { onPick(i) },
                    )
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

private fun shareFile(ctx: Context, name: String, mime: String, text: String) {
    val dir = File(ctx.cacheDir, "shared").apply { mkdirs() }
    val f = File(dir, name).apply { writeText(text) }
    val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.files", f)
    val send = Intent(Intent.ACTION_SEND).setType(mime).putExtra(Intent.EXTRA_STREAM, uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    ctx.startActivity(Intent.createChooser(send, null))
}

private var printWebView: WebView? = null

fun printHtml(ctx: Context, html: String, job: String) {
    val wv = WebView(ctx)
    printWebView = wv
    wv.webViewClient = object : WebViewClient() {
        override fun onPageFinished(view: WebView, url: String?) {
            val pm = ctx.getSystemService(Context.PRINT_SERVICE) as PrintManager
            pm.print(job, view.createPrintDocumentAdapter(job), PrintAttributes.Builder().setMediaSize(PrintAttributes.MediaSize.ISO_A4).build())
            printWebView = null
        }
    }
    wv.loadDataWithBaseURL(null, html, "text/html", "utf-8", null)
}

/** What the header title shows, and where it sits in time (so a change can slide the way time moved). */
private data class TitleState(val text: String, val order: Int = 0, val mode: Int = 0)

/** The green header that opens every tab. */
@Composable
private fun TabHeader(
    title: String,
    subtitle: String?,
    onMenu: (String) -> Unit,
    titleClick: (() -> Unit)? = null,
    titleExpanded: Boolean? = null,
    titleOrder: Int = 0,
    titleMode: Int = 0,
    leading: @Composable () -> Unit = {},
    trailing: @Composable () -> Unit = {},
    titleTrailing: @Composable () -> Unit = {},
    below: @Composable () -> Unit = {},
) {
    val w = LocalWorld.current
    Surface(color = w.shell, contentColor = w.onShell) {
        Column(Modifier.fillMaxWidth().statusBarsPadding().padding(bottom = 14.dp)) {
            Row(Modifier.fillMaxWidth().height(52.dp).padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                leading()
                Spacer(Modifier.weight(1f))
                trailing()
                OverflowMenu(onMenu)
            }
            Row(Modifier.fillMaxWidth().padding(start = 14.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Row(
                    Modifier.weight(1f).clip(RoundedCornerShape(10.dp))
                        .then(if (titleClick != null) Modifier.clickable(onClick = titleClick) else Modifier)
                        .padding(horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // Next month slides in from the right, the previous one from the left; month ⇄ year cross-fades.
                    AnimatedContent(
                        TitleState(title, titleOrder, titleMode), Modifier.weight(1f, fill = false),
                        transitionSpec = {
                            val dir = (targetState.order - initialState.order).sign
                            if (targetState.mode != initialState.mode || dir == 0) {
                                fadeIn(tween(200, delayMillis = 60)) togetherWith fadeOut(tween(90))
                            } else {
                                (slideInHorizontally(tween(280, easing = Motion.EmphasizedDecelerate)) { it * dir / 5 } + fadeIn(tween(200, delayMillis = 40))) togetherWith
                                    (slideOutHorizontally(tween(200, easing = Motion.Emphasized)) { -it * dir / 5 } + fadeOut(tween(100)))
                            } using SizeTransform(clip = false) { _, _ -> tween(260, easing = Motion.Emphasized) }
                        },
                        contentAlignment = Alignment.CenterStart, label = "title",
                    ) { t ->
                        BasicText(
                            t.text, maxLines = 1,
                            style = MaterialTheme.typography.displaySmall.copy(color = w.onShell),
                            autoSize = TextAutoSize.StepBased(minFontSize = 22.sp, maxFontSize = 36.sp, stepSize = 1.sp),
                        )
                    }
                    if (titleExpanded != null) ExpandChevron(titleExpanded, Modifier.padding(start = 4.dp), tint = w.onShellMuted, size = 28.dp)
                }
                titleTrailing()
            }
            if (subtitle != null) Crossfade(subtitle, animationSpec = tween(220), label = "subtitle") { sub ->
                Text(
                    sub, style = MaterialTheme.typography.titleSmall, color = w.shellAccent,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 2.dp), maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
            below()
        }
    }
}

// ====================================================================== calendar

private fun monthIndex(ym: YearMonth) = (ym.year - MIN_YEAR) * 12 + ym.monthValue - 1
private fun monthAt(index: Int) = YearMonth.of(MIN_YEAR + index / 12, index % 12 + 1)
private const val MONTH_PAGES = (MAX_YEAR - MIN_YEAR + 1) * 12

/** Star or month name for a tight space: Malayalam script unless English names are chosen in an English UI. */
private fun Labels.short(names: List<Malayalam.Name>, i: Int, style: NameStyle): String =
    if (locale.language == "ml" || style != NameStyle.ENGLISH) names[i].ml else names[i].en

@Composable
private fun CalendarTab(
    vm: MainViewModel, nav: Nav, events: List<Event>, calc: MainViewModel.Calc, settings: Settings,
    today: LocalDate, labels: Labels, onMenu: (String) -> Unit, onSearch: () -> Unit, onYearShown: (Int) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val pager = rememberPagerState(initialPage = monthIndex(YearMonth.from(today))) { MONTH_PAGES }
    val warm = rememberAfterFirstFrame()
    val shown = monthAt(pager.currentPage)
    var yearMode by rememberSaveable { mutableStateOf(false) }
    var yearShown by rememberSaveable { mutableStateOf(today.year) }
    var daySheet by remember { mutableStateOf<LocalDate?>(null) }
    val yearForPrint = if (yearMode) yearShown else shown.year
    SideEffect { onYearShown(yearForPrint) }

    val span by produceState<String?>(null, shown, calc, yearMode, yearShown) {
        value = withContext(Dispatchers.Default) {
            try {
                val e = calc.engine
                val mode = calc.settings.rules.sunrise
                if (yearMode) {
                    val a = e.malayalamDate(LocalDate.of(yearShown, 1, 1), mode)
                    val b = e.malayalamDate(LocalDate.of(yearShown, 12, 31), mode)
                    labels.text(R.string.kollam_years, a.meYear, b.meYear)
                } else {
                    val a = e.malayalamDate(shown.atDay(1), mode)
                    val b = e.malayalamDate(shown.atEndOfMonth(), mode)
                    "${labels.month(a.month)} ${a.day} – ${labels.month(b.month)} ${b.day} · ${b.meYear}"
                }
            } catch (_: OutOfRangeException) { null }
        }
    }

    Column(Modifier.fillMaxSize()) {
        TabHeader(
            title = if (yearMode) yearShown.toString() else "${labels.monthName(shown.monthValue)} ${shown.year}",
            subtitle = span ?: " ",
            onMenu = onMenu,
            titleClick = { if (yearMode) yearMode = false else { yearShown = shown.year; yearMode = true } },
            titleExpanded = yearMode,
            titleOrder = if (yearMode) yearShown else pager.currentPage,
            titleMode = if (yearMode) 1 else 0,
            titleTrailing = {
                IconButton(onClick = {
                    if (yearMode) yearShown = (yearShown - 1).coerceAtLeast(MIN_YEAR)
                    else scope.launch { pager.animateScrollToPage((pager.currentPage - 1).coerceAtLeast(0)) }
                }) { Icon(Icons.Rounded.ChevronLeft, stringResource(R.string.previous)) }
                IconButton(onClick = {
                    if (yearMode) yearShown = (yearShown + 1).coerceAtMost(MAX_YEAR)
                    else scope.launch { pager.animateScrollToPage((pager.currentPage + 1).coerceAtMost(MONTH_PAGES - 1)) }
                }) { Icon(Icons.Rounded.ChevronRight, stringResource(R.string.next)) }
            },
            trailing = {
                val onToday = !yearMode && shown == YearMonth.from(today)
                AnimatedVisibility(
                    !onToday,
                    enter = fadeIn(tween(Motion.QUICK)) + scaleIn(tween(Motion.QUICK, easing = Motion.EmphasizedDecelerate), initialScale = 0.85f),
                    exit = fadeOut(tween(110)) + scaleOut(tween(110), targetScale = 0.85f),
                ) {
                    TextButton(
                        onClick = { yearMode = false; scope.launch { pager.scrollToPage(monthIndex(YearMonth.from(today))) } },
                        colors = ButtonDefaults.textButtonColors(contentColor = LocalWorld.current.onShell),
                    ) {
                        Icon(Icons.Rounded.Today, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text(stringResource(R.string.today))
                    }
                }
                IconButton(onClick = onSearch) { Icon(Icons.Rounded.Search, stringResource(R.string.search)) }
            },
        )
        AnimatedContent(
            yearMode, Modifier.fillMaxSize(),
            transitionSpec = {
                // Zooming out to the year: it settles from slightly larger; back in, the month grows into place.
                fadeIn(tween(210, delayMillis = 70)) + scaleIn(tween(280, delayMillis = 40, easing = Motion.EmphasizedDecelerate), initialScale = if (targetState) 1.04f else 0.96f) togetherWith
                    fadeOut(tween(90))
            },
            label = "yearMode",
        ) { showYear ->
            if (showYear) {
                YearOverview(vm, yearShown, events, calc, settings, today, labels) { ym ->
                    yearMode = false
                    scope.launch { pager.scrollToPage(monthIndex(ym)) }
                }
            } else {
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                    WeekdayRow(settings.weekStart, labels)
                    BoxWithConstraints(Modifier.fillMaxWidth()) {
                        val cellW = (maxWidth - 16.dp) / 7
                        val fontScale = LocalDensity.current.fontScale
                        val cellH = maxOf(cellW * 1.08f, 58.dp * fontScale.coerceIn(1f, 1.4f))
                        val weeks = (Math.floorMod(shown.atDay(1).dayOfWeek.value - settings.weekStart.value, 7) + shown.lengthOfMonth() + 6) / 7
                        val gridH by animateDpAsState(cellH * weeks + 8.dp, tween(240), label = "gridH")
                        HorizontalPager(pager, Modifier.fillMaxWidth().height(gridH), beyondViewportPageCount = if (warm) 1 else 0, key = { it }, verticalAlignment = Alignment.Top) { page ->
                            MonthGrid(vm, monthAt(page), events, calc, settings, today, labels, cellW, cellH) { daySheet = it }
                        }
                    }
                    MonthList(vm, nav, shown, events, calc, settings, today, labels)
                    Spacer(Modifier.height(96.dp))
                }
            }
        }
    }
    daySheet?.let { d -> DaySheet(vm, d, events, calc, settings, labels, today, nav) { daySheet = null } }
}

@Composable
private fun WeekdayRow(weekStart: DayOfWeek, labels: Labels) {
    val w = LocalWorld.current
    Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp).padding(top = 10.dp, bottom = 2.dp)) {
        for (i in 0 until 7) {
            val dow = weekStart.plus(i.toLong())
            Text(
                dow.getDisplayName(JTextStyle.SHORT, labels.locale).take(if (labels.locale.language == "ml") 3 else 2),
                modifier = Modifier.weight(1f), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelMedium,
                color = if (dow == DayOfWeek.SUNDAY) w.ochreInk else MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1,
            )
        }
    }
}

@Composable
private fun MonthGrid(
    vm: MainViewModel, ym: YearMonth, events: List<Event>, calc: MainViewModel.Calc, settings: Settings,
    today: LocalDate, labels: Labels, cellW: Dp, cellH: Dp, onDay: (LocalDate) -> Unit,
) {
    // A month seen before draws complete in its first frame; a new one fills in as soon as it is worked out.
    val days by produceState(remember(ym, events, calc) { vm.cachedMonthDays(ym, events, calc) }, ym, events, calc) {
        value = vm.monthDays(ym, events, calc)
    }
    val lead = Math.floorMod(ym.atDay(1).dayOfWeek.value - settings.weekStart.value, 7)
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val texts = days.orEmpty().map { cellLabel(it, labels, settings) }
    val labelSize = remember(texts, cellW, density) {
        // These corner labels are kept at a fixed physical size (not font-scaled) so they always fit;
        // the day sheet repeats them at readable size.
        val avail = with(density) { (cellW - 6.dp).toPx() }
        val fs = density.fontScale
        fun width(t: String, size: Float) = measurer.measure(t, TextStyle(fontFamily = Anek, fontSize = (size / fs).sp), softWrap = false).size.width
        val top = 10.5f
        val widest = texts.maxOfOrNull { width(it, top) } ?: 0
        var size = top
        if (widest > avail) {
            // Width grows in proportion to size: start from the size that fits the widest label, then confirm.
            size = (kotlin.math.floor(top * avail / widest * 2f) / 2f).coerceIn(5.5f, top)
            while (size > 5.5f && texts.any { width(it, size) > avail }) size -= 0.5f
        }
        (size / fs).sp
    }
    val weeks = (lead + ym.lengthOfMonth() + 6) / 7
    Column(Modifier.padding(horizontal = 8.dp).padding(top = 4.dp)) {
        var i = 1 - lead
        repeat(weeks) {
            Row {
                repeat(7) {
                    Box(Modifier.width(cellW).height(cellH)) {
                        if (i in 1..ym.lengthOfMonth()) {
                            val date = ym.atDay(i)
                            DayCell(date, days?.getOrNull(i - 1), date == today, date.isBefore(today), settings, labels, labelSize, onDay)
                        }
                    }
                    i++
                }
            }
        }
    }
}

private fun cellLabel(info: DayInfo, labels: Labels, settings: Settings): String = when {
    info.malDay <= 0 -> ""
    else -> "${info.malDay} ${info.star?.let { labels.short(Malayalam.stars, it, settings.nameStyle) } ?: ""}"
}

@Composable
private fun DayCell(date: LocalDate, info: DayInfo?, isToday: Boolean, isPast: Boolean, settings: Settings, labels: Labels, labelSize: androidx.compose.ui.unit.TextUnit, onDay: (LocalDate) -> Unit) {
    val w = LocalWorld.current
    val occ = info?.occ.orEmpty()
    val sunday = date.dayOfWeek == DayOfWeek.SUNDAY
    val colors = occ.map { Color(it.event.color) }.distinct().take(4)
    val star = occ.any { it.type == OccType.PIRANNAAL }
    val monthStart = info?.malMonthStart
    Box(Modifier.fillMaxSize()) {
    if (monthStart != null) {
        // The Malayalam month changes here: a turmeric line runs down the grid between the two months' days.
        Box(Modifier.align(Alignment.CenterStart).width(2.5.dp).fillMaxSize().background(w.turmeric.copy(alpha = 0.9f)).clip(RoundedCornerShape(2.dp)))
        Text(
            labels.short(Malayalam.months, monthStart, settings.nameStyle),
            style = TextStyle(fontFamily = Anek, fontWeight = FontWeight.Bold, fontSize = labelSize, color = w.turmeric),
            modifier = Modifier.align(Alignment.TopStart).padding(start = 5.dp), maxLines = 1, softWrap = false,
        )
    }
    Column(
        Modifier.fillMaxSize().padding(1.dp).clip(RoundedCornerShape(12.dp)).clickable { onDay(date) }.padding(top = 3.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(38.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.size(38.dp).alpha(if (isPast && !isToday) 0.45f else 1f)) {
                val r = size.minDimension / 2f
                val c = Offset(r, r)
                val ring = 3.2.dp.toPx()
                val hair = 1.2.dp.toPx()
                if (isToday) drawCircle(w.ochre, radius = r - (if (colors.isEmpty()) 2.dp.toPx() else ring + hair * 2), center = c)
                if (colors.isNotEmpty()) {
                    val rr = r - ring / 2 - hair
                    val sweep = 360f / colors.size
                    colors.forEachIndexed { k, col ->
                        drawArc(col, -90f + k * sweep, sweep, false, topLeft = Offset(c.x - rr, c.y - rr), size = Size(rr * 2, rr * 2), style = Stroke(ring))
                    }
                    drawCircle(w.groundContour, radius = rr + ring / 2 + hair / 2, center = c, style = Stroke(hair))
                    drawCircle(w.groundContour, radius = rr - ring / 2 - hair / 2, center = c, style = Stroke(hair))
                }
            }
            Text(
                date.dayOfMonth.toString(),
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp),
                fontWeight = if (isToday || colors.isNotEmpty()) FontWeight.Bold else FontWeight.SemiBold,
                color = when {
                    isToday -> Color.White
                    isPast -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.42f)
                    sunday -> w.ochreInk
                    else -> MaterialTheme.colorScheme.onSurface
                },
                maxLines = 1, softWrap = false,
                textDecoration = if (isPast && colors.isNotEmpty()) TextDecoration.LineThrough else null,
            )
            if (star) StarDiamond(11.dp, Modifier.align(Alignment.TopEnd))
        }
        if (info != null && info.malDay > 0) {
            Text(
                cellLabel(info, labels, settings),
                modifier = Modifier.fillMaxWidth(),
                style = TextStyle(
                    fontFamily = Anek, textAlign = TextAlign.Center, fontSize = labelSize,
                    fontWeight = if (monthStart != null) FontWeight.Bold else FontWeight.Normal,
                    color = if (monthStart != null) w.turmeric else w.muted.copy(alpha = if (isPast) 0.6f else 1f),
                ),
                maxLines = 1, softWrap = false, overflow = TextOverflow.Clip,
            )
        }
    }
    }
}

@Composable
private fun MonthList(
    vm: MainViewModel, nav: Nav, ym: YearMonth, events: List<Event>, calc: MainViewModel.Calc,
    settings: Settings, today: LocalDate, labels: Labels,
) {
    val isCurrent = ym == YearMonth.from(today)
    val upcoming by vm.upcoming.collectAsStateWithLifecycle()
    fun inMonth(year: Map<LocalDate, List<Occurrence>>) = year.filterKeys { YearMonth.from(it) == ym }.toSortedMap().values.flatten()
    val monthOcc by produceState(remember(ym, events, calc) { vm.cachedYear(ym.year, events, calc)?.let(::inMonth) }, ym, events, calc) {
        value = inMonth(vm.yearOccurrences(ym.year, events, calc))
    }
    // On this month the panel answers "who's next" (from today, spilling into next month); on other months it lists that month.
    val occ = if (isCurrent) upcoming?.take(3) else monthOcc
    Panel(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
        PanelTitle(if (isCurrent) stringResource(R.string.next_up) else stringResource(R.string.in_month, labels.monthName(ym.monthValue)))
        val list = occ
        when {
            list == null -> Box(Modifier.fillMaxWidth().height(48.dp))
            events.isEmpty() -> {
                Text(stringResource(R.string.empty_title), style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(4.dp))
                Text(stringResource(R.string.empty_body), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(onClick = { nav.edit(0, null) }) { Text(stringResource(R.string.add_first)) }
                    OutlinedButton(onClick = { nav.go(Routes.IMPORT) }) { Text(stringResource(R.string.import_from_contacts)) }
                }
            }
            list.isEmpty() -> Text(stringResource(R.string.month_empty), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            else -> list.forEachIndexed { i, o ->
                if (i > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(MaterialTheme.colorScheme.outlineVariant))
                OccurrenceLine(o, today, labels, settings) { nav.event(o.event.id) }
            }
        }
    }
}

// ====================================================================== year overview

@Composable
private fun YearOverview(
    vm: MainViewModel, year: Int, events: List<Event>, calc: MainViewModel.Calc, settings: Settings,
    today: LocalDate, labels: Labels, onMonth: (YearMonth) -> Unit,
) {
    val data by produceState(remember(year, events, calc) { vm.cachedYear(year, events, calc) } ?: emptyMap(), year, events, calc) {
        value = vm.yearOccurrences(year, events, calc)
    }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val cols = if (maxWidth > 600.dp) 4 else 3
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 10.dp, vertical = 12.dp)) {
            for (rowStart in 1..12 step cols) {
                Row(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                    for (m in rowStart until rowStart + cols) {
                        Box(Modifier.weight(1f).padding(horizontal = 4.dp)) {
                            if (m <= 12) MiniMonth(YearMonth.of(year, m), data, settings, today, labels) { onMonth(YearMonth.of(year, m)) }
                        }
                    }
                }
            }
            Row(Modifier.padding(start = 8.dp, top = 8.dp, bottom = 96.dp), verticalAlignment = Alignment.CenterVertically) {
                EventBadge(0xFF2F5FA7.toInt(), "A", false, 22.dp)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.legend_date), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.width(20.dp))
                EventBadge(0xFF2F5FA7.toInt(), "A", true, 22.dp)
                Spacer(Modifier.width(10.dp))
                Text(stringResource(R.string.legend_pirannaal), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun MiniMonth(ym: YearMonth, data: Map<LocalDate, List<Occurrence>>, settings: Settings, today: LocalDate, labels: Labels, onClick: () -> Unit) {
    val w = LocalWorld.current
    val density = LocalDensity.current
    // Fixed (not font-scaled) sizes: this is an overview; the month view carries the readable sizes.
    val numSize = with(density) { 10.5.dp.toSp() }
    val lead = Math.floorMod(ym.atDay(1).dayOfWeek.value - settings.weekStart.value, 7)
    Column(Modifier.clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick).padding(4.dp)) {
        Text(
            labels.monthName(ym.monthValue), style = MaterialTheme.typography.titleMedium,
            color = if (YearMonth.from(today) == ym) w.ochreInk else MaterialTheme.colorScheme.onSurface, maxLines = 1,
        )
        Spacer(Modifier.height(4.dp))
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val cell = maxWidth / 7
            Column {
                var d = 1 - lead
                while (d <= ym.lengthOfMonth()) {
                    Row {
                        repeat(7) {
                            Box(Modifier.width(cell).height(cell), contentAlignment = Alignment.Center) {
                                if (d in 1..ym.lengthOfMonth()) {
                                    val date = ym.atDay(d)
                                    val occ = data[date].orEmpty()
                                    val isToday = date == today
                                    if (occ.isNotEmpty() || isToday) Canvas(Modifier.size(cell)) {
                                        val r = size.minDimension / 2f
                                        if (isToday) drawCircle(w.ochre, r * 0.94f)
                                        if (occ.isNotEmpty()) {
                                            // Ring sits outside the numeral's box: stroke from 0.84r to 0.98r, digits stay inside 0.72r.
                                            drawCircle(Color(occ.first().event.color), r * 0.90f, style = Stroke(r * 0.14f))
                                            drawCircle(w.groundContour, r * 0.99f, style = Stroke(r * 0.045f))
                                        }
                                    }
                                    Text(
                                        d.toString(), fontSize = if (occ.isNotEmpty()) numSize * 0.86f else numSize, maxLines = 1, softWrap = false,
                                        fontWeight = if (isToday) FontWeight.Bold else if (occ.isNotEmpty()) FontWeight.SemiBold else FontWeight.Normal,
                                        color = when {
                                            isToday -> Color.White
                                            date.dayOfWeek == DayOfWeek.SUNDAY -> w.ochreInk
                                            else -> MaterialTheme.colorScheme.onSurface
                                        },
                                        style = TextStyle(fontFamily = Anek, fontFeatureSettings = "tnum"),
                                    )
                                }
                            }
                            d++
                        }
                    }
                }
            }
        }
    }
}

// ====================================================================== day sheet

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DaySheet(
    vm: MainViewModel, date: LocalDate, events: List<Event>, calc: MainViewModel.Calc, settings: Settings,
    labels: Labels, today: LocalDate, nav: Nav, onDismiss: () -> Unit,
) {
    val occ by produceState(remember(date, events, calc) { vm.cachedYear(date.year, events, calc)?.get(date) }.orEmpty(), date, events, calc) {
        value = vm.yearOccurrences(date.year, events, calc)[date].orEmpty()
    }
    val info by produceState<List<String>?>(null, date, calc) {
        value = withContext(Dispatchers.Default) {
            try {
                val e = calc.engine
                val mode = settings.rules.sunrise
                val md = e.malayalamDate(date, mode)
                val sr = e.sunrise(date, mode)
                val s = e.starAt(sr)
                val until = if (labels.localDate(s.end) == date) labels.time(s.end) else labels.weekdayTime(s.end)
                val starLine = if (s.end < sr + 86_400) labels.text(R.string.star_until_then, labels.star(s.star), until, labels.star((s.star + 1) % 27))
                else labels.star(s.star)
                listOf(labels.malDate(md), starLine, labels.text(R.string.sunrise_at, labels.time(sr), settings.place.name))
            } catch (_: OutOfRangeException) { null }
        }
    }
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.surface) {
        Column(Modifier.padding(horizontal = 24.dp).padding(bottom = 24.dp).navigationBarsPadding()) {
            Text(labels.dateFull(date), style = MaterialTheme.typography.headlineSmall)
            info?.let { lines ->
                Spacer(Modifier.height(6.dp))
                Text(lines[0], style = MaterialTheme.typography.titleMedium, color = LocalWorld.current.turmeric)
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
                    StarDiamond(12.dp); Spacer(Modifier.width(8.dp))
                    Text(lines[1], style = MaterialTheme.typography.bodyMedium)
                }
                Text(lines[2], style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 2.dp, start = 20.dp))
            }
            Spacer(Modifier.height(16.dp))
            if (occ.isEmpty()) {
                Text(stringResource(R.string.nothing_on_day), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else for (o in occ) OccurrenceLine(o, today, labels, settings) { onDismiss(); nav.event(o.event.id) }
            Spacer(Modifier.height(16.dp))
            FilledTonalButton(onClick = { onDismiss(); nav.edit(0, date) }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Icon(Icons.Rounded.Add, null); Spacer(Modifier.width(8.dp)); Text(stringResource(R.string.add_on_day))
            }
        }
    }
}

// ====================================================================== shared rows

/** One celebration: badge, title, detail, and how far away. Past ones are struck through, never hidden. */
@Composable
fun OccurrenceLine(o: Occurrence, today: LocalDate, labels: Labels, settings: Settings, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val w = LocalWorld.current
    val days = ChronoUnit.DAYS.between(today, o.date).toInt()
    val past = days < 0
    Row(
        modifier.fillMaxWidth().heightIn(min = 64.dp).clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick)
            .padding(vertical = 10.dp).alpha(if (past) 0.55f else 1f),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        EventBadge(o.event.color, o.event.initial, o.type == OccType.PIRANNAAL, 42.dp)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                labels.title(o), style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis,
                textDecoration = if (past) TextDecoration.LineThrough else null,
            )
            // Each detail line stays whole on its own row (star · Malayalam date / English date).
            DetailLines(labels.subtitleParts(o))
            if (o.pirannaal?.isCloseCall == true) {
                Text(
                    stringResource(R.string.close_call_chip).uppercase(), style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                    modifier = Modifier.padding(top = 4.dp).clip(RoundedCornerShape(6.dp)).background(MaterialTheme.colorScheme.tertiaryContainer).padding(horizontal = 6.dp, vertical = 2.dp),
                )
            }
        }
        Spacer(Modifier.width(10.dp))
        Column(horizontalAlignment = Alignment.End) {
            Text(
                labels.relative(days), style = MaterialTheme.typography.labelLarge,
                color = if (days in 0..7) w.ochreInk else MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.End,
            )
            val e = o.event
            if (o.type == OccType.DATE && e.day != null && e.month != null) {
                val signs = buildString {
                    if (settings.showZodiac) append(Zodiac.western(e.month, e.day).symbol)
                    if (settings.showChineseZodiac && e.year != null) append(Zodiac.chinese(e.year, e.month, e.day).symbol)
                }
                if (signs.isNotEmpty()) Text(signs, fontSize = 16.sp)
            }
        }
    }
}

/**
 * Detail lines of a row. The first line's parts ("star", "Vrischikam 25") share one line joined by " · "
 * when they fit; otherwise each takes its own line with no separator. Values never break or ellipsize inside.
 */
@Composable
private fun DetailLines(lines: List<List<String>>) {
    val style = MaterialTheme.typography.bodyMedium
    val color = MaterialTheme.colorScheme.onSurfaceVariant
    Column {
        for (parts in lines) {
            if (parts.size < 2) Text(parts.joinToString(" · "), style = style, color = color, maxLines = 1, overflow = TextOverflow.Ellipsis)
            else JoinedOrStacked(parts, style, color)
        }
    }
}

/**
 * "a · b" on one line when it fits the row, else a and b on lines of their own. Decided in a single
 * layout pass from the joined line's natural width (rows in long lists stay cheap to scroll).
 */
@Composable
private fun JoinedOrStacked(parts: List<String>, style: TextStyle, color: Color) {
    Layout(content = {
        Text(parts.joinToString(" · "), style = style, color = color, maxLines = 1, softWrap = false)
        for (p in parts) Text(p, style = style, color = color, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }) { measurables, constraints ->
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        if (measurables[0].maxIntrinsicWidth(Constraints.Infinity) <= constraints.maxWidth) {
            val p = measurables[0].measure(loose)
            layout(p.width, p.height) { p.place(0, 0) }
        } else {
            val ps = measurables.drop(1).map { it.measure(loose) }
            layout(ps.maxOf { it.width }, ps.sumOf { it.height }) {
                var y = 0
                for (p in ps) { p.place(0, y); y += p.height }
            }
        }
    }
}

// ====================================================================== upcoming

@Composable
private fun SearchField(query: String, onQuery: (String) -> Unit) {
    val w = LocalWorld.current
    TextField(
        value = query, onValueChange = onQuery, singleLine = true,
        placeholder = { Text(stringResource(R.string.search_hint), color = w.onShellMuted) },
        leadingIcon = { Icon(Icons.Rounded.Search, null, tint = w.onShellMuted) },
        trailingIcon = { if (query.isNotEmpty()) IconButton(onClick = { onQuery("") }) { Icon(Icons.Rounded.Close, stringResource(R.string.clear), tint = w.onShell) } },
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(top = 12.dp),
        shape = RoundedCornerShape(28.dp),
        textStyle = MaterialTheme.typography.bodyLarge,
        colors = TextFieldDefaults.colors(
            focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent,
            focusedContainerColor = w.onShell.copy(alpha = 0.14f), unfocusedContainerColor = w.onShell.copy(alpha = 0.12f),
            focusedTextColor = w.onShell, unfocusedTextColor = w.onShell, cursorColor = w.shellAccent,
        ),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
    )
}

@Composable
private fun UpcomingTab(
    vm: MainViewModel, nav: Nav, upcoming: List<Occurrence>?, events: List<Event>, calc: MainViewModel.Calc,
    settings: Settings, today: LocalDate, labels: Labels, onMenu: (String) -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    val earlier by produceState<List<Occurrence>>(emptyList(), events, calc, today) {
        value = if (today.dayOfMonth == 1) emptyList() else withContext(Dispatchers.Default) {
            calc.occ.between(events, today.withDayOfMonth(1), today.minusDays(1))
        }
    }
    // Guide words: each month header names the Malayalam months it spans.
    val guide by produceState<Map<YearMonth, String>>(emptyMap(), upcoming, calc) {
        value = withContext(Dispatchers.Default) {
            upcoming.orEmpty().map { YearMonth.from(it.date) }.distinct().associateWith { ym ->
                try {
                    val a = calc.engine.malayalamDate(ym.atDay(1), calc.settings.rules.sunrise)
                    val b = calc.engine.malayalamDate(ym.atEndOfMonth(), calc.settings.rules.sunrise)
                    "${labels.month(a.month)} – ${labels.month(b.month)}"
                } catch (_: OutOfRangeException) { "" }
            }
        }
    }
    Column(Modifier.fillMaxSize()) {
        TabHeader(stringResource(R.string.tab_upcoming), null, onMenu, below = { SearchField(query) { query = it } })
        val list = upcoming
        if (list == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            return@Column
        }
        val q = query.trim().lowercase()
        val (shown, past, groups) = remember(list, earlier, q, labels) {
            fun match(o: Occurrence) = q.isEmpty() || o.event.name.lowercase().contains(q) || o.event.notes.lowercase().contains(q) ||
                (o.type == OccType.PIRANNAAL && labels.star(o.event.star!!).lowercase().contains(q))
            val shown = list.filter(::match)
            Triple(shown, earlier.filter(::match), shown.groupBy { YearMonth.from(it.date) })
        }
        val showTip = !settings.placeTipDismissed && events.any { it.pirannaalOn } && q.isEmpty()
        LazyColumn(contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 112.dp)) {
            if (showTip) item(key = "tip") { PlaceTip(settings, vm, nav) }
            if (events.isEmpty()) item { EmptyHint(nav) }
            if (shown.isEmpty() && q.isNotEmpty()) item {
                Text(stringResource(R.string.no_results), Modifier.padding(vertical = 24.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (past.isNotEmpty()) {
                item(key = "earlier") { GuideHeader(stringResource(R.string.earlier_this_month), null) }
                items(past, key = { "p" + it.key }) { o -> OccurrenceLine(o, today, labels, settings, Modifier.animateItem()) { nav.event(o.event.id) } }
            }
            for ((ym, items) in groups) {
                stickyHeader(key = "h$ym") { GuideHeader("${labels.monthName(ym.monthValue)} ${ym.year}", guide[ym]) }
                items(items, key = { it.key }) { o -> OccurrenceLine(o, today, labels, settings, Modifier.animateItem()) { nav.event(o.event.id) } }
            }
        }
    }
}

@Composable
private fun GuideHeader(title: String, guide: String?) {
    Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(top = 18.dp, bottom = 6.dp), verticalAlignment = Alignment.Bottom) {
            Text(title.uppercase(), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            if (!guide.isNullOrEmpty()) {
                Spacer(Modifier.width(10.dp))
                Text(guide, style = MaterialTheme.typography.labelMedium, color = LocalWorld.current.turmeric, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun PlaceTip(settings: Settings, vm: MainViewModel, nav: Nav) {
    Panel(Modifier.padding(top = 14.dp), container = MaterialTheme.colorScheme.tertiaryContainer) {
        Row(verticalAlignment = Alignment.Top) {
            Icon(Icons.Rounded.Place, null, tint = MaterialTheme.colorScheme.onTertiaryContainer)
            Spacer(Modifier.width(12.dp))
            Column {
                Text(stringResource(R.string.place_tip, settings.place.name), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onTertiaryContainer)
                Row {
                    TextButton(onClick = { nav.go(Routes.LOCATION) }) { Text(stringResource(R.string.change)) }
                    TextButton(onClick = { vm.updateSettings { it.copy(placeTipDismissed = true) } }) { Text(stringResource(R.string.got_it)) }
                }
            }
        }
    }
}

@Composable
private fun EmptyHint(nav: Nav) {
    Panel(Modifier.padding(top = 16.dp)) {
        Text(stringResource(R.string.empty_title), style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(4.dp))
        Text(stringResource(R.string.empty_body), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(onClick = { nav.edit(0, null) }) { Text(stringResource(R.string.add_first)) }
            OutlinedButton(onClick = { nav.go(Routes.IMPORT) }) { Text(stringResource(R.string.import_from_contacts)) }
        }
    }
}

// ====================================================================== people

@Composable
private fun PeopleTab(vm: MainViewModel, nav: Nav, settings: Settings, labels: Labels, onMenu: (String) -> Unit) {
    val events by vm.events.collectAsStateWithLifecycle()
    val deleted by vm.deleted.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf("") }
    val q = query.trim().lowercase()
    val list = remember(events, q) { events.filter { q.isEmpty() || it.name.lowercase().contains(q) || it.notes.lowercase().contains(q) } }
    Column(Modifier.fillMaxSize()) {
        TabHeader(
            stringResource(R.string.tab_people),
            LocalContext.current.resources.getQuantityString(R.plurals.n_people, events.size, events.size),
            onMenu, below = { SearchField(query) { query = it } },
        )
        LazyColumn(contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 112.dp)) {
            if (events.isEmpty()) item { EmptyHint(nav) }
            items(list, key = { it.id }) { e -> PersonLine(e, labels, Modifier.animateItem()) { nav.event(e.id) } }
            if (settings.showDeleted && deleted.isNotEmpty() && q.isEmpty()) {
                item { GuideHeader(stringResource(R.string.recently_deleted), null) }
                items(deleted, key = { "d${it.id}" }) { e ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.weight(1f).alpha(0.55f)) { PersonLine(e, labels) { nav.event(e.id) } }
                        TextButton(onClick = { vm.restore(e.id) }) {
                            Icon(Icons.Rounded.Restore, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text(stringResource(R.string.restore))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PersonLine(e: Event, labels: Labels, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val detail = buildList {
        if (e.hasDate) add(e.fullDate?.let { labels.dateMedium(it) } ?: labels.dayMonth(LocalDate.of(2000, e.month!!, e.day!!)))
        if (e.hasPirannaal) add(labels.starInMonth(e.star!!, e.malMonth!!))
    }.joinToString(" · ")
    Row(
        modifier.fillMaxWidth().heightIn(min = 64.dp).clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick).padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        EventBadge(e.color, e.initial, e.hasPirannaal, 42.dp)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(e.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("${labels.kind(e)} · $detail", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

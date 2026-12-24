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
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.Transition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.rememberTransition
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material.icons.outlined.Celebration
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.layout.Layout
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.pirannaal.R
import app.pirannaal.astro.Malayalam
import app.pirannaal.astro.OutOfRangeException
import app.pirannaal.data.Event
import app.pirannaal.data.NameStyle
import app.pirannaal.data.Photos
import app.pirannaal.data.Settings
import app.pirannaal.domain.OccType
import app.pirannaal.domain.Occurrence
import app.pirannaal.domain.Zodiac
import app.pirannaal.io.DataIO
import app.pirannaal.ui.theme.AnekCondensed
import app.pirannaal.io.Reach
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
import androidx.compose.ui.composed
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.collapse
import androidx.compose.ui.semantics.expand
import kotlin.math.abs
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.animation.animateContentSize
import java.time.format.TextStyle as JTextStyle
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.Brush
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.material3.MenuDefaults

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

/**
 * Home, and the new-person form that grows out of its add button. This sits beneath the navigation host
 * and is never torn down: as the host's screens come and go over it, it slides and fades just as the
 * host would have moved it, and it is not drawn while a screen or the form covers it whole.
 */
@Composable
fun HomeLayer(vm: MainViewModel, nav: Nav, controller: NavHostController) {
    val entry = controller.currentBackStackEntryAsState()
    val shown by remember(entry) { derivedStateOf { entry.value?.destination?.route.let { it == null || it == Routes.HOME } } }
    val t = updateTransition(shown, label = "home")
    val shift = t.animateFloat({ tween(280, easing = Motion.EmphasizedDecelerate) }, label = "shift") { if (it) 0f else 1f }
    val fade = t.animateFloat({ if (targetState) tween(200, delayMillis = 40) else tween(100) }, label = "fade") { if (it) 1f else 0f }
    val adding = remember { MutableTransitionState(nav.addOpen) }
    adding.targetState = nav.addOpen
    val add = rememberTransition(adding, label = "add")
    val active = remember(nav) { { shown && !nav.addOpen } }

    Box(
        Modifier.fillMaxSize()
            .graphicsLayer {
                translationX = -size.width / 10f * shift.value
                alpha = fade.value
                // While a screen slides past, what it slides over holds still: drawn once into a layer and then
                // only moved, instead of redrawing every glyph on every frame of the motion.
                compositingStrategy = if (t.isRunning) CompositingStrategy.Offscreen else CompositingStrategy.Auto
            }
            .then(if (shown) Modifier else Modifier.clearAndSetSemantics { }),
    ) {
        Box(
            Modifier
                .graphicsLayer {
                    // Under the open form, home is not drawn at all; while the form grows or shrinks over it,
                    // it is held in a layer like the above.
                    alpha = if (adding.isIdle && adding.currentState) 0f else 1f
                    compositingStrategy = if (adding.isIdle) CompositingStrategy.Auto else CompositingStrategy.Offscreen
                }
                .then(if (nav.addOpen) Modifier.clearAndSetSemantics { } else Modifier),
        ) {
            HomeScreen(vm, nav, add, active)
        }
        BackHandler(enabled = shown && nav.addOpen) { nav.back() }
        add.AnimatedVisibility(visible = { it }, enter = EnterTransition.None, exit = ExitTransition.None) {
            CompositionLocalProvider(LocalNavScope provides this) {
                // Home dims under the form as it grows, and comes back up as it shrinks home.
                val scrim = Color.Black.copy(alpha = if (LocalWorld.current.dark) 0.6f else 0.3f)
                Box(
                    Modifier.fillMaxSize()
                        .animateEnterExit(enter = fadeIn(tween(Motion.ADD_OPEN)), exit = fadeOut(tween(Motion.ADD_CLOSE)))
                        .drawBehind { drawRect(scrim) },
                )
                EditScreen(vm, 0, null, nav, grown = true)
            }
        }
    }
}

/** A back handler whose condition is read here, so a change to it recomposes only this. */
@Composable
private fun HomeBack(enabled: () -> Boolean, onBack: () -> Unit) = BackHandler(enabled(), onBack)

@Composable
private fun HomeScreen(vm: MainViewModel, nav: Nav, add: Transition<Boolean>, active: () -> Boolean) {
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
    HomeBack({ active() && tabs.currentPage != 0 }) { scope.launch { tabs.animateScrollToPage(0) } }

    fun toast(msg: String) = Toast.makeText(ctx, msg, Toast.LENGTH_LONG).show()
    val exportJson = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        scope.launch {
            val all = withContext(Dispatchers.IO) { vm.app.db.events().all() }
            val mine = DataIO.settingsToJson(settings, AppLocale.current(ctx))
            withContext(Dispatchers.IO) { ctx.contentResolver.openOutputStream(uri)?.use { out -> DataIO.writeBackup(out, all, mine) { Photos.bytes(ctx, it) } } }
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
            "add" -> nav.add()
            else -> dialog = key
        }
    }

    Box(Modifier.fillMaxSize()) {
    Scaffold(
        contentWindowInsets = WindowInsets(0),
        bottomBar = {
            NavigationBar(containerColor = w.bar) {
                // The chosen tab's icon is filled and the others outlined, as the platform does it.
                val items = listOf(
                    Triple(Tab.CALENDAR, Icons.Rounded.CalendarMonth to Icons.Outlined.CalendarMonth, R.string.tab_calendar),
                    Triple(Tab.UPCOMING, Icons.Rounded.Celebration to Icons.Outlined.Celebration, R.string.tab_upcoming),
                    Triple(Tab.PEOPLE, Icons.Rounded.Groups to Icons.Outlined.Groups, R.string.tab_people),
                )
                for ((t, icons, label) in items) NavigationBarItem(
                    selected = tabs.targetPage == t.ordinal, onClick = { scope.launch { tabs.animateScrollToPage(t.ordinal) } },
                    icon = { Icon(if (tabs.targetPage == t.ordinal) icons.first else icons.second, null) }, label = { Text(stringResource(label)) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = w.ink, selectedTextColor = w.ink,
                        indicatorColor = w.tileHigh, unselectedIconColor = w.muted, unselectedTextColor = w.muted,
                    ),
                )
            }
        },
    ) { pad ->
        // Whether the Calendar tab is what is on screen: home on top, the tab chosen and at rest.
        val calendarShown = remember(tabs) { { active() && tabs.currentPage == Tab.CALENDAR.ordinal && !tabs.isScrollInProgress } }
        CompositionLocalProvider(LocalCalendarShown provides calendarShown) {
        HorizontalPager(tabs, Modifier.padding(pad).fillMaxSize(), beyondViewportPageCount = if (warm) 2 else 0, key = { it }) { page ->
            when (Tab.entries[page]) {
                Tab.CALENDAR -> CalendarTab(vm, nav, events, calc, settings, today, labels, { active() && tabs.currentPage == Tab.CALENDAR.ordinal }, onMenu, onSearch = { scope.launch { tabs.animateScrollToPage(Tab.UPCOMING.ordinal) } }) { printYear = it }
                Tab.UPCOMING -> UpcomingTab(vm, nav, upcoming, events, calc, settings, today, labels, onMenu)
                Tab.PEOPLE -> PeopleTab(vm, nav, settings, labels, onMenu)
            }
        }
        }
    }
    // One add button for every tab, in the top bar's action row: each tab header leaves its place free.
    // It is away while the form is open: the form grows out of it and shrinks back into it.
    add.AnimatedVisibility(
        visible = { !it }, Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(top = 2.dp, end = 52.dp),
        enter = EnterTransition.None, exit = ExitTransition.None,
    ) {
        CompositionLocalProvider(LocalNavScope provides this) { AddButton { nav.add() } }
    }
    }

    when (dialog) {
        "export" -> ActionDialog(
            stringResource(R.string.menu_export), onDismiss = { dialog = null },
            options = listOf(
                stringResource(R.string.export_json) to stringResource(R.string.export_json_sub),
                stringResource(R.string.export_csv) to stringResource(R.string.export_csv_sub),
                stringResource(R.string.export_ics) to stringResource(if (settings.malayalam) R.string.export_ics_sub else R.string.export_ics_sub_plain),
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
                        sharedFile(ctx, "pirannaal.ics").writeText(text)
                        shareFile(ctx, "pirannaal.ics", "text/calendar")
                    }
                    2 -> {
                        val all = withContext(Dispatchers.IO) { vm.app.db.events().all() }
                        // Usually for someone else's phone, so without the settings: they can hold your exact location.
                        withContext(Dispatchers.IO) { sharedFile(ctx, "pirannaal-backup.json").outputStream().use { out -> DataIO.writeBackup(out, all, null) { Photos.bytes(ctx, it) } } }
                        shareFile(ctx, "pirannaal-backup.json", "application/json")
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
 * The add button: a filled ink circle in the top bar. Tapping it opens the new-person form out of the
 * button itself: the circle grows into a graphite card over the dimming home, and the card becomes the
 * form's ground as it fills the screen. On Back or Save the form shrinks back the same way.
 */
@Composable
private fun AddButton(modifier: Modifier = Modifier, onClick: () -> Unit) {
    val w = LocalWorld.current
    val ground = MaterialTheme.colorScheme.background
    val add = rememberAddButtonContainer()
    val plus = rememberVectorPainter(Icons.Outlined.Add)
    val label = stringResource(R.string.add)
    Box(
        modifier.size(48.dp).clip(CircleShape).clickable(role = Role.Button, onClick = onClick).semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        // Colour and mark follow the button's size, not a clock, so they agree with the shape however the
        // transform is driven or interrupted: ink at the button's own size, a graphite card on the way, and
        // the form's ground only as it nears full screen, so the form never flashes a colour as it comes or goes.
        Box(
            add.modifier.size(40.dp).clip(add.shape).drawBehind {
                val grown = add.progress(size.width)
                drawRect(
                    if (grown < 0.05f) lerp(w.ink, w.tile, grown / 0.05f)
                    else lerp(w.tile, ground, ((grown - 0.55f) / 0.4f).coerceIn(0f, 1f)),
                    alpha = add.veil(),
                )
                val markAlpha = 1f - (grown / 0.04f).coerceIn(0f, 1f)
                if (markAlpha > 0f) {
                    val s = 24.dp.toPx()
                    translate((size.width - s) / 2f, (size.height - s) / 2f) {
                        with(plus) { draw(Size(s, s), alpha = markAlpha, colorFilter = ColorFilter.tint(ground)) }
                    }
                }
            },
        )
    }
}

/** An icon button drawn as a graphite circle: the month arrows, search and the menu, beside the ink add button. */
@Composable
private fun RoundIconButton(icon: androidx.compose.ui.graphics.vector.ImageVector, description: String, onClick: () -> Unit) {
    val w = LocalWorld.current
    IconButton(onClick = onClick) {
        Box(Modifier.size(36.dp).clip(CircleShape).background(w.tile), contentAlignment = Alignment.Center) {
            Icon(icon, description, Modifier.size(22.dp), tint = w.ink)
        }
    }
}

@Composable
private fun OverflowMenu(onMenu: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        RoundIconButton(Icons.Outlined.MoreVert, stringResource(R.string.more)) { open = true }
        val w = LocalWorld.current
        DropdownMenu(
            expanded = open, onDismissRequest = { open = false },
            shape = RoundedCornerShape(20.dp), containerColor = w.tile, tonalElevation = 0.dp, shadowElevation = if (w.dark) 0.dp else 8.dp,
        ) {
            val rows = listOf(
                Triple("reminders", Icons.Outlined.Notifications, R.string.menu_notifications),
                Triple("import", Icons.Outlined.Download, R.string.menu_import),
                Triple("share", Icons.Outlined.Share, R.string.menu_share),
                Triple("export", Icons.Outlined.Upload, R.string.menu_export),
                Triple("print", Icons.Outlined.Print, R.string.menu_print),
                Triple("sync", Icons.Outlined.Sync, R.string.menu_sync),
                Triple("settings", Icons.Outlined.Settings, R.string.menu_settings),
            )
            for ((key, icon, text) in rows) DropdownMenuItem(
                text = { Text(stringResource(text), style = MaterialTheme.typography.bodyLarge) }, leadingIcon = { Icon(icon, null) },
                onClick = { open = false; onMenu(key) },
                colors = MenuDefaults.itemColors(textColor = w.ink, leadingIconColor = w.muted),
                contentPadding = PaddingValues(horizontal = 18.dp),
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
            // One grouped list: a small gap between the choices, round outer corners, tight inner ones.
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                options.forEachIndexed { i, (t, sub) ->
                    val top = if (i == 0) 18.dp else 5.dp
                    val bottom = if (i == options.lastIndex) 18.dp else 5.dp
                    ListItem(
                        headlineContent = { Text(t) }, supportingContent = { Text(sub) },
                        modifier = Modifier.clip(RoundedCornerShape(top, top, bottom, bottom)).clickable { onPick(i) },
                    )
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

private fun sharedFile(ctx: Context, name: String) = File(File(ctx.cacheDir, "shared").apply { mkdirs() }, name)

private fun shareFile(ctx: Context, name: String, mime: String) {
    val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.files", sharedFile(ctx, name))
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

/** The header that opens every tab: on the stage itself, the month in large type with the year in grey. */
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
    Surface(color = w.ground, contentColor = w.ink) {
        Column(Modifier.fillMaxWidth().statusBarsPadding().padding(bottom = 8.dp)) {
            Row(Modifier.fillMaxWidth().height(52.dp).padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                leading()
                Spacer(Modifier.weight(1f))
                trailing()
                Spacer(Modifier.width(48.dp)) // the add button sits here, drawn once over all tabs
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
                        // "December 2026": the year steps back in grey.
                        val yearColor = w.muted
                        val text = remember(t.text, yearColor) {
                            val cut = t.text.lastIndexOf(' ')
                            if (cut > 0 && t.text.substring(cut + 1).all { it.isDigit() }) buildAnnotatedString {
                                append(t.text.substring(0, cut + 1))
                                withStyle(SpanStyle(color = yearColor)) { append(t.text.substring(cut + 1)) }
                            } else AnnotatedString(t.text)
                        }
                        BasicText(
                            text, maxLines = 1,
                            style = MaterialTheme.typography.displaySmall.copy(color = w.ink),
                            autoSize = TextAutoSize.StepBased(minFontSize = 22.sp, maxFontSize = 34.sp, stepSize = 1.sp),
                        )
                    }
                    if (titleExpanded != null) ExpandChevron(titleExpanded, Modifier.padding(start = 4.dp), tint = w.muted, size = 28.dp)
                }
                titleTrailing()
            }
            if (subtitle != null) Crossfade(subtitle, animationSpec = tween(220), label = "subtitle") { sub ->
                Text(
                    sub, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, color = w.muted,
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
    today: LocalDate, labels: Labels, onTop: () -> Boolean, onMenu: (String) -> Unit, onSearch: () -> Unit, onYearShown: (Int) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val pager = rememberPagerState(initialPage = monthIndex(YearMonth.from(today))) { MONTH_PAGES }
    val warm = rememberAfterFirstFrame()
    val shown = monthAt(pager.currentPage)
    var yearMode by rememberSaveable { mutableStateOf(false) }
    var yearShown by rememberSaveable { mutableStateOf(today.year) }
    var daySheet by remember { mutableStateOf<LocalDate?>(null) }
    // Back in the year view closes it, as tapping its title does.
    HomeBack({ yearMode && onTop() }) { yearMode = false }
    val yearForPrint = if (yearMode) yearShown else shown.year
    SideEffect { onYearShown(yearForPrint) }

    val span by produceState<String?>(null, shown, calc, yearMode, yearShown) {
        value = if (!calc.settings.malayalam) null else withContext(Dispatchers.Default) {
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

    val shownDays by produceState(remember(shown, events, calc) { vm.cachedMonthDays(shown, events, calc) }, shown, events, calc) {
        value = vm.monthDays(shown, events, calc)
    }

    Column(Modifier.fillMaxSize()) {
        TabHeader(
            title = if (yearMode) yearShown.toString() else "${labels.monthName(shown.monthValue)} ${shown.year}",
            subtitle = if (settings.malayalam) span ?: " " else null,
            onMenu = onMenu,
            titleClick = { if (yearMode) yearMode = false else { yearShown = shown.year; yearMode = true } },
            titleExpanded = yearMode,
            titleOrder = if (yearMode) yearShown else pager.currentPage,
            titleMode = if (yearMode) 1 else 0,
            titleTrailing = {
                RoundIconButton(Icons.Outlined.ChevronLeft, stringResource(R.string.previous)) {
                    if (yearMode) yearShown = (yearShown - 1).coerceAtLeast(MIN_YEAR)
                    else scope.launch { pager.animateScrollToPage((pager.currentPage - 1).coerceAtLeast(0)) }
                }
                RoundIconButton(Icons.Outlined.ChevronRight, stringResource(R.string.next)) {
                    if (yearMode) yearShown = (yearShown + 1).coerceAtMost(MAX_YEAR)
                    else scope.launch { pager.animateScrollToPage((pager.currentPage + 1).coerceAtMost(MONTH_PAGES - 1)) }
                }
            },
            trailing = {
                val onToday = !yearMode && shown == YearMonth.from(today)
                AnimatedVisibility(
                    !onToday,
                    enter = fadeIn(tween(Motion.QUICK)) + scaleIn(tween(Motion.QUICK, easing = Motion.EmphasizedDecelerate), initialScale = 0.85f),
                    exit = fadeOut(tween(110)) + scaleOut(tween(110), targetScale = 0.85f),
                ) {
                    // A graphite pill, the same family as the round buttons beside it.
                    Row(
                        Modifier.minimumInteractiveComponentSize().height(36.dp).clip(CircleShape).background(LocalWorld.current.tile)
                            .clickable(role = Role.Button) { yearMode = false; scope.launch { pager.scrollToPage(monthIndex(YearMonth.from(today))) } }
                            .padding(start = 12.dp, end = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Outlined.Today, null, Modifier.size(18.dp), tint = LocalWorld.current.ink); Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.today), style = MaterialTheme.typography.labelLarge, color = LocalWorld.current.ink)
                    }
                }
                RoundIconButton(Icons.Outlined.Search, stringResource(R.string.search), onSearch)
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
                // Back from the year view, the month is built over three frames while it is still invisible (its
                // fade starts late): first nothing heavy, then the month shown, then its neighbours and the list
                // beneath, so the switch never stalls on one long frame. On first launch it is all built at once.
                val returning = remember { warm }
                val stage by produceState(if (returning) 0 else 2) {
                    if (value < 2) { withFrameNanos { }; value = 1; withFrameNanos { }; value = 2 }
                }
                // The weekday names stay with the month header; the grid and list scroll beneath them and fade
                // out under that edge instead of being cut by it.
                val scroll = rememberScrollState()
                val scrolled by remember { derivedStateOf { scroll.value > 0 } }
                val ground = LocalWorld.current.ground
                Column(Modifier.fillMaxSize()) {
                WeekdayRow(settings.weekStart, labels)
                Column(
                    Modifier.fillMaxSize().drawWithContent {
                        drawContent()
                        if (scrolled) {
                            val fade = 28.dp.toPx()
                            drawRect(Brush.verticalGradient(0f to ground, 0.3f to ground, 1f to ground.copy(alpha = 0f), endY = fade), size = Size(size.width, fade))
                        }
                    }.verticalScroll(scroll),
                ) {
                    BoxWithConstraints(Modifier.fillMaxWidth()) {
                        val cellW = (maxWidth - 16.dp) / 7
                        val fontScale = LocalDensity.current.fontScale
                        // Only the numeral grows with the text size (the star line is fitted to the cell), so rows grow by less.
                        // Without the Malayalam calendar there is no line under the numeral, so the rows are shorter.
                        val grow = 1f + (fontScale.coerceIn(1f, 1.4f) - 1f) * 0.35f
                        val cellH = if (settings.malayalam) maxOf(cellW * 1.08f, 62.dp * grow) else maxOf(cellW, 54.dp * grow)
                        val lead = Math.floorMod(shown.atDay(1).dayOfWeek.value - settings.weekStart.value, 7)
                        val weeks = (lead + shown.lengthOfMonth() + 6) / 7
                        val lanes = monthLaneRows(shownDays, lead).size
                        val gridH by animateDpAsState(cellH * weeks + MonthLane * lanes + 8.dp, tween(240), label = "gridH")
                        HorizontalPager(pager, Modifier.fillMaxWidth().height(gridH), beyondViewportPageCount = if (warm && stage == 2) 1 else 0, key = { it }, verticalAlignment = Alignment.Top) { page ->
                            if (stage >= 1) MonthGrid(vm, monthAt(page), events, calc, settings, today, labels, cellW, cellH) { daySheet = it }
                        }
                    }
                    if (stage == 2) MonthList(vm, nav, shown, events, calc, settings, today, labels)
                    Spacer(Modifier.height(24.dp))
                }
                }
            }
        }
    }
    daySheet?.let { d -> DaySheet(vm, d, events, calc, settings, labels, today, nav) { daySheet = null } }
}

/**
 * A week in which a Malayalam month begins is this much taller: the month's name sits in the strip, right on top
 * of the day it begins, with the week above kept clear of it.
 */
private val MonthLane = 8.dp

/** Widths of day-label parts already measured (see MonthGrid); read and written only while composing. */
private val LabelPartWidths = HashMap<String, Int>()

/** The weeks (rows) of a month grid in which a Malayalam month begins. */
private fun monthLaneRows(days: List<DayInfo>?, lead: Int): Set<Int> =
    days.orEmpty().withIndex().filter { it.value.malMonthStart != null }.map { (it.index + lead) / 7 }.toSet()

@Composable
private fun WeekdayRow(weekStart: DayOfWeek, labels: Labels) {
    val w = LocalWorld.current
    Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp).padding(top = 8.dp, bottom = 4.dp)) {
        for (i in 0 until 7) {
            val dow = weekStart.plus(i.toLong())
            Text(
                dow.getDisplayName(JTextStyle.SHORT, labels.locale).take(if (labels.locale.language == "ml") 3 else 2),
                modifier = Modifier.weight(1f), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelMedium,
                color = w.muted, maxLines = 1,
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
        val avail = with(density) { (cellW - 6.dp).toPx() } - 1f // a pixel spare: parts are measured apart
        val fs = density.fontScale
        // A label is "day star": its two parts are measured once and remembered, so a new month costs no
        // measuring once its stars have been seen (it used to measure all 30 labels while the month slid in).
        fun part(t: String, size: Float) = LabelPartWidths.getOrPut("$t|$size|${density.density}|$fs") {
            measurer.measure(t, TextStyle(fontFamily = AnekCondensed, fontSize = (size / fs).sp), softWrap = false).size.width
        }
        fun width(t: String, size: Float): Int {
            val cut = t.indexOf(' ')
            return if (cut < 0) part(t, size) else part(t.substring(0, cut + 1), size) + part(t.substring(cut + 1), size)
        }
        val top = 11f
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
    val laneRows = monthLaneRows(days, lead)
    Column(Modifier.padding(horizontal = 8.dp).padding(top = 4.dp)) {
        var i = 1 - lead
        for (row in 0 until weeks) {
            val lane by animateDpAsState(if (row in laneRows) MonthLane else 0.dp, tween(240), label = "lane")
            Row {
                repeat(7) {
                    Box(Modifier.width(cellW).height(cellH + lane)) {
                        if (i in 1..ym.lengthOfMonth()) {
                            val date = ym.atDay(i)
                            DayCell(date, days?.getOrNull(i - 1), date == today, date.isBefore(today), settings, labels, labelSize, lane, onDay)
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
private fun DayCell(date: LocalDate, info: DayInfo?, isToday: Boolean, isPast: Boolean, settings: Settings, labels: Labels, labelSize: androidx.compose.ui.unit.TextUnit, lane: Dp, onDay: (LocalDate) -> Unit) {
    val w = LocalWorld.current
    val occ = info?.occ.orEmpty()
    val initials = occ.map { it.event.initial }.distinct()
    val marked = occ.isNotEmpty()
    val gone = isPast && !isToday
    val names = occ.map { it.event.name }.distinct().joinToString(", ")
    val monthStart = info?.malMonthStart
    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier.fillMaxSize().padding(1.dp).clip(RoundedCornerShape(12.dp)).clickable { onDay(date) }
                .then(if (names.isEmpty()) Modifier else Modifier.semantics { contentDescription = names })
                .padding(top = lane + 9.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(Modifier.size(36.dp), contentAlignment = Alignment.Center) {
                // Someone's day is the colour on the grid, as in the year view: a solid mark in the colourway (a disc
                // for a date, a rounded square for a pirannaal), graphite once it has passed. Today is the ink disc;
                // when it is also someone's day, an ink ring round their mark.
                if (marked || isToday) Canvas(Modifier.matchParentSize()) {
                    val r = size.minDimension / 2f
                    if (marked) YearMark(occ.any { it.type != OccType.PIRANNAAL }, r * (if (isToday) 0.74f else 1f), if (gone) w.tileHigh else w.accent)
                    if (isToday) {
                        if (marked) drawCircle(w.ink, r * 0.94f, style = Stroke(r * 0.12f)) else drawCircle(w.ink, r)
                    }
                }
                Text(
                    date.dayOfMonth.toString(),
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = if (marked && isToday) 15.sp else 19.sp, letterSpacing = (-0.4).sp),
                    fontWeight = if (marked) FontWeight.Bold else FontWeight.SemiBold,
                    color = when {
                        marked && gone -> w.muted
                        marked -> onAccent(w.accent)
                        isToday -> w.ground
                        isPast -> w.faint
                        else -> w.ink
                    },
                    maxLines = 1, softWrap = false,
                )
            }
            if (info != null && info.malDay > 0) {
                Text(
                    cellLabel(info, labels, settings),
                    modifier = Modifier.fillMaxWidth(),
                    style = TextStyle(
                        fontFamily = AnekCondensed, textAlign = TextAlign.Center, fontSize = labelSize,
                        // The first day of a Malayalam month is found by weight alone: the colour is for people's days.
                        fontWeight = if (monthStart != null || isToday) FontWeight.SemiBold else FontWeight.Normal,
                        color = when {
                            isToday -> w.ink
                            isPast -> w.faint
                            else -> w.muted
                        },
                    ),
                    maxLines = 1, softWrap = false, overflow = TextOverflow.Clip,
                )
            }
        }
        if (initials.isNotEmpty()) {
            // On the numeral's top-right shoulder, but drawn outside the cell's rounded clip and kept inside the
            // cell, so a wide letter or a pair is never cut off on a narrow phone. The cell reads the names aloud.
            InitialMark(
                initials, gone,
                Modifier.clearAndSetSemantics {}.layout { m, c ->
                    val p = m.measure(Constraints())
                    layout(c.maxWidth, p.height) {
                        val right = minOf(c.maxWidth / 2 + 26.dp.roundToPx(), c.maxWidth - 1.dp.roundToPx())
                        p.place(right - p.width, (lane + 6.dp).roundToPx())
                    }
                },
            )
        }
        if (monthStart != null) {
            // The Malayalam month begins on this day: its name sits in its week's strip, just over the numeral
            // (over today's disc or someone's mark, when there is one, rather than across it), in grey, so it
            // guides without competing with the days that are someone's. A long name may run past the cell's
            // edges into the empty strip.
            val clearOfMark = isToday || marked
            Text(
                labels.short(Malayalam.months, monthStart, settings.nameStyle).uppercase(labels.locale),
                style = TextStyle(fontFamily = AnekCondensed, fontWeight = FontWeight.Bold, fontSize = labelSize * 0.92f, letterSpacing = 0.4.sp, color = if (gone) w.faint else w.muted),
                modifier = Modifier.align(Alignment.TopCenter).offset(y = if (clearOfMark) lane - 5.dp else lane + 5.dp).wrapContentWidth(unbounded = true),
                maxLines = 1, softWrap = false,
            )
        }
    }
}

/**
 * Whose day it is: their initial on the shoulder of the day's mark, in ink (graphite once the day has passed).
 * Two people show both initials; more show the first and a plus.
 */
@Composable
private fun InitialMark(initials: List<String>, past: Boolean, modifier: Modifier = Modifier) {
    val w = LocalWorld.current
    val fill = if (past) w.tileHigh else w.ink
    val text = if (initials.size <= 2) initials.joinToString("") else initials.first() + "+"
    // A fixed physical size, like the corner labels: the day sheet repeats the names at reading size.
    val size = with(LocalDensity.current) { 10.dp.toSp() }
    // A ring in the ground's colour cuts the mark out of whatever it overlaps (the day's mark, today's disc).
    Box(modifier.clip(CircleShape).background(w.ground).padding(1.5.dp)) {
        Box(
            Modifier.heightIn(min = 16.dp).widthIn(min = 16.dp).clip(CircleShape).background(fill).padding(horizontal = 3.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text, color = if (past) w.muted else inkOn(fill), maxLines = 1, softWrap = false,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = size, lineHeight = size, fontWeight = FontWeight.Bold, letterSpacing = 0.sp),
            )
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
    val list = if (isCurrent) upcoming else monthOcc
    when {
        events.isEmpty() -> EmptyHint(nav, settings.malayalam, Modifier.padding(horizontal = 14.dp, vertical = 10.dp))
        list == null -> Box(Modifier.fillMaxWidth().height(48.dp))
        // This month answers "who's next": the next celebration lit, the two after it as a pair, then a few rows.
        isCurrent -> if (list.isNotEmpty()) {
            // With large text a pair would squeeze its words, so one full-width tile follows the lit one.
            val stacked = LocalDensity.current.fontScale > 1.15f
            val tiles = if (stacked) 2 else 3
            Spotlight(list.take(tiles), stacked, today, labels, nav, Modifier.padding(horizontal = 14.dp).padding(top = 12.dp))
            val rest = list.drop(tiles).take(5 - tiles)
            if (rest.isNotEmpty()) Rows(rest, today, labels, settings, nav, Modifier.padding(horizontal = 14.dp).padding(top = 10.dp))
        }
        // Other months list their own dates.
        else -> Panel(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
            PanelTitle(stringResource(R.string.in_month, labels.monthName(ym.monthValue)))
            if (list.isEmpty()) Text(stringResource(R.string.month_empty), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            else list.forEachIndexed { i, o ->
                if (i > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(LocalWorld.current.ground))
                OccurrenceLine(o, today, labels, settings) { nav.event(o.event.id) }
            }
        }
    }
}

/** A few celebrations as rows on one graphite tile, divided by hairlines cut in the ground's colour. */
@Composable
private fun Rows(list: List<Occurrence>, today: LocalDate, labels: Labels, settings: Settings, nav: Nav, modifier: Modifier = Modifier) {
    val w = LocalWorld.current
    // A tile that loses or gains a row (a search narrowing the list) eases to its new height.
    Column(
        modifier.fillMaxWidth().animateContentSize(tween(220, easing = Motion.Emphasized)).clip(RoundedCornerShape(24.dp)).background(w.tile)
            .padding(horizontal = 16.dp, vertical = 2.dp),
    ) {
        CompositionLocalProvider(LocalSurface provides w.tile) { list.forEachIndexed { i, o ->
            if (i > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(w.ground))
            OccurrenceLine(o, today, labels, settings) { nav.event(o.event.id) }
        } }
    }
}

/**
 * The signature tiles: the next celebration lit in the colourway across the full width, its number at full
 * size, with WhatsApp and Call; the two after it on graphite as an equal pair beneath. Each tile is as tall as
 * its own content, so every one keeps the same rhythm (count, 10dp, title, date) and none is stretched open
 * by a neighbour.
 */
@Composable
private fun Spotlight(items: List<Occurrence>, stacked: Boolean, today: LocalDate, labels: Labels, nav: Nav, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        val first = items.first()
        Box(Modifier.fillMaxWidth()) {
            SpotTile(first, today, labels, lit = true, Modifier.fillMaxWidth()) { nav.event(first.event.id) }
            // On someone's day, a burst of confetti out of their tile, once that day (Confetti.kt).
            if (first.date == today) DayConfetti(today, Modifier.matchParentSize())
        }
        val side = items.drop(1)
        if (side.size == 2 && !stacked) {
            // A pair shares one height (the taller's); a shorter title leaves its room below the date.
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                side.forEach { o -> SpotTile(o, today, labels, lit = false, Modifier.weight(1f).fillMaxHeight()) { nav.event(o.event.id) } }
            }
        } else side.forEach { o -> SpotTile(o, today, labels, lit = false, Modifier.fillMaxWidth()) { nav.event(o.event.id) } }
    }
}

@Composable
private fun SpotTile(o: Occurrence, today: LocalDate, labels: Labels, lit: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val w = LocalWorld.current
    val ctx = LocalContext.current
    val days = ChronoUnit.DAYS.between(today, o.date).toInt()
    val ink = if (lit) w.onPlate else w.ink
    val soft = if (lit) w.onPlateMuted else w.muted
    // Today the number is the age or year count ("25"), when known; otherwise it is the days to go ("2 days").
    val countToday = o.ordinal.takeIf { days == 0 && o.type == OccType.DATE }
    val big = when {
        countToday != null -> countToday.toString()
        days == 0 -> labels.relative(0)
        else -> days.toString()
    }
    val bigIsWord = days == 0 && countToday == null
    // With the number standing alone, the title drops it: "Meera's birthday" under "25".
    val title = if (countToday != null) labels.title(o.copy(ordinal = null)) else labels.title(o)
    val detail = buildList {
        if (days == 0 && !bigIsWord) add(labels.relative(0))
        if (o.type == OccType.PIRANNAAL) add(labels.star(o.event.star!!))
        // A date never breaks inside itself ("Wed, 12 May"): a long line breaks only between its parts.
        add((if (lit) labels.dateNoYear(o.date) else labels.dateShortNoYear(o.date)).replace(' ', '\u00A0'))
    }.joinToString(SEP)
    // Four clear steps: the count, its unit (read with the count, so larger than the caption), whose day it
    // is, then when. The graphite tile is plainly the second: its count is under half the lit one's (30 to 64),
    // with a quiet unit beside it, so the two counts never compete.
    val type = MaterialTheme.typography
    val countStyle = when {
        bigIsWord -> if (lit) type.headlineLarge else type.headlineSmall
        lit -> type.displayLarge
        else -> type.headlineLarge
    }
    val phone = o.event.phone?.takeIf { lit && it.isNotBlank() }
    // The person's actions sit on the right, beside their words, where the wide tile is otherwise empty. With
    // large text that column would squeeze the name, so there they go under it instead.
    val side = phone != null && LocalDensity.current.fontScale <= 1.15f
    Column(
        modifier.clip(RoundedCornerShape(26.dp)).background(if (lit) w.plate else w.tile).clickable(onClick = onClick)
            .padding(start = 18.dp, end = 14.dp, top = 12.dp, bottom = 16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                CountLine(
                    big, countStyle, if (days > 0) ctx.resources.getQuantityString(R.plurals.days_unit, days) else null,
                    if (lit) type.headlineSmall else type.titleSmall.copy(fontWeight = FontWeight.Medium), ink,
                    unitColor = if (lit) ink else soft,
                )
                // One rhythm in every tile: the words sit a fixed step under the count, never pushed to the foot.
                Spacer(Modifier.height(10.dp))
                Text(title, style = if (lit) type.titleMedium else type.titleSmall, fontWeight = FontWeight.SemiBold, color = ink, maxLines = 3, overflow = TextOverflow.Ellipsis)
                Text(detail, style = if (lit) type.bodyMedium else type.bodySmall, color = soft, modifier = Modifier.padding(top = 2.dp))
            }
            if (side) {
                Spacer(Modifier.width(12.dp))
                // One column of equal pills, as wide as the wider label (a long translation shrinks its words).
                Column(Modifier.widthIn(max = 168.dp).width(IntrinsicSize.Max)) {
                    TilePill(Icons.AutoMirrored.Outlined.Chat, stringResource(R.string.whatsapp), solid = true, Modifier.fillMaxWidth()) { Reach.whatsApp(ctx, phone!!) }
                    TilePill(Icons.Outlined.Call, stringResource(R.string.call), solid = false, Modifier.fillMaxWidth()) { Reach.call(ctx, phone!!) }
                }
            }
        }
        if (phone != null && !side) {
            Row(Modifier.padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                TilePill(Icons.AutoMirrored.Outlined.Chat, stringResource(R.string.whatsapp), solid = true, Modifier.weight(1f, fill = false)) { Reach.whatsApp(ctx, phone) }
                TilePill(Icons.Outlined.Call, stringResource(R.string.call), solid = false, Modifier.weight(1f, fill = false)) { Reach.call(ctx, phone) }
            }
        }
    }
}

/** A pill on the lit tile: white with the colourway as its ink, or translucent white for the second action. */
@Composable
private fun TilePill(
    icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, solid: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit,
) {
    val w = LocalWorld.current
    val c = if (solid) w.plate else w.onPlate
    val style = MaterialTheme.typography.labelLarge
    Row(
        modifier.minimumInteractiveComponentSize().heightIn(min = 40.dp).clip(CircleShape).background(if (solid) w.onPlate else w.onPlate.copy(alpha = 0.16f))
            .clickable(role = Role.Button, onClick = onClick).padding(horizontal = 14.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, Modifier.size(17.dp), tint = c)
        Spacer(Modifier.width(6.dp))
        BasicText(
            label, maxLines = 1, style = style.copy(color = c),
            autoSize = TextAutoSize.StepBased(minFontSize = 11.sp, maxFontSize = style.fontSize, stepSize = 0.5.sp),
        )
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
    // Fixed (not font-scaled) sizes: this is an overview; the month view carries the readable sizes.
    val numSize = with(LocalDensity.current) { 10.5.dp.toSp() }
    val measurer = rememberTextMeasurer(cacheSize = 0)
    val family = MaterialTheme.typography.bodyMedium.fontFamily
    val numerals = remember(measurer, numSize, family) { Numerals(measurer, numSize, family) }
    // Built over two frames while the view is still invisible (its fade starts late), so opening it never
    // stalls on one long frame.
    val built by produceState(6) { withFrameNanos { }; value = 12 }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val cols = if (maxWidth > 600.dp) 4 else 3
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 10.dp, vertical = 12.dp)) {
            for (rowStart in 1..12 step cols) {
                Row(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                    for (m in rowStart until rowStart + cols) {
                        Box(Modifier.weight(1f).padding(horizontal = 4.dp)) {
                            if (m <= built) MiniMonth(YearMonth.of(year, m), data, settings, today, labels, numerals) { onMonth(YearMonth.of(year, m)) }
                        }
                    }
                }
            }
            // With the Malayalam calendar off every mark is a date's disc, and there is nothing to tell apart.
            if (built == 12) {
                if (settings.malayalam) Row(Modifier.padding(start = 8.dp, top = 8.dp, bottom = 96.dp), verticalAlignment = Alignment.CenterVertically) {
                    YearLegendMark(byDate = true)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.legend_date), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.width(20.dp))
                    YearLegendMark(byDate = false)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.legend_pirannaal), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else Spacer(Modifier.height(96.dp))
            }
        }
    }
}

/**
 * The day numbers of the year overview, laid out once for the whole year and drawn straight onto each month's
 * canvas: twelve months of separate number texts were the one heavy frame of switching to the year view.
 */
private class Numerals(private val measurer: TextMeasurer, private val size: TextUnit, private val family: androidx.compose.ui.text.font.FontFamily?) {
    // Plain, today, marked and marked-today (bold, a little smaller inside a mark).
    private val cache = Array(4) { arrayOfNulls<TextLayoutResult>(32) }
    private val scale = floatArrayOf(1f, 1f, 0.86f, 0.78f)

    fun get(d: Int, kind: Int): TextLayoutResult = cache[kind][d] ?: measurer.measure(
        d.toString(),
        // Proportional digits, drawn in a little: each number centres in its own cell, and tabular digits made
        // neighbours run together ("1112131415").
        TextStyle(fontFamily = family, fontSize = size * scale[kind], fontWeight = if (kind == 0) FontWeight.Normal else FontWeight.Bold, letterSpacing = (-0.4).sp),
        softWrap = false, maxLines = 1,
    ).also { cache[kind][d] = it }
}

@Composable
private fun MiniMonth(ym: YearMonth, data: Map<LocalDate, List<Occurrence>>, settings: Settings, today: LocalDate, labels: Labels, numerals: Numerals, onClick: () -> Unit) {
    val w = LocalWorld.current
    val lead = Math.floorMod(ym.atDay(1).dayOfWeek.value - settings.weekStart.value, 7)
    val weeks = (lead + ym.lengthOfMonth() + 6) / 7
    Column(Modifier.clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick).padding(4.dp)) {
        Text(
            labels.monthName(ym.monthValue), style = MaterialTheme.typography.titleMedium,
            color = if (YearMonth.from(today) == ym) w.accent else MaterialTheme.colorScheme.onSurface, maxLines = 1,
        )
        Spacer(Modifier.height(4.dp))
        Canvas(Modifier.fillMaxWidth().aspectRatio(7f / weeks)) {
            val c = size.width / 7f
            val r = c / 2f
            for (d in 1..ym.lengthOfMonth()) {
                val i = lead + d - 1
                val centre = Offset((i % 7) * c + r, (i / 7) * c + r)
                val date = ym.atDay(d)
                val occ = data[date].orEmpty()
                val isToday = date == today
                val marked = occ.isNotEmpty()
                if (marked) YearMark(occ.any { it.type != OccType.PIRANNAAL }, r * (if (isToday) 0.74f else 0.94f), w.accent, centre)
                // Today is the ink disc, as in the month; when it is also someone's day, an ink ring round the mark.
                if (isToday) {
                    if (marked) drawCircle(w.ink, r * 0.96f, centre, style = Stroke(r * 0.12f)) else drawCircle(w.ink, r * 0.94f, centre)
                }
                val t = numerals.get(d, if (marked) (if (isToday) 3 else 2) else if (isToday) 1 else 0)
                drawText(
                    t,
                    // The other days step back to grey, so the marked ones are what the eye finds.
                    color = when { marked -> onAccent(w.accent); isToday -> w.ground; else -> w.muted },
                    topLeft = Offset(centre.x - t.size.width / 2f, centre.y - t.size.height / 2f),
                )
            }
        }
    }
}

/**
 * A marked day in the year overview: a solid mark in the colourway, a disc for an English date and a rounded
 * square for a pirannaal (a day by the star), so every marked day is found at a glance and the two still differ.
 */
private fun DrawScope.YearMark(byDate: Boolean, radius: Float, color: Color, c: Offset = Offset(size.width / 2f, size.height / 2f)) {
    if (byDate) drawCircle(color, radius, c)
    else drawRoundRect(color, topLeft = Offset(c.x - radius, c.y - radius), size = Size(radius * 2, radius * 2), cornerRadius = CornerRadius(radius * 0.42f))
}

/** The legend's sample of [YearMark], with a day number on it. */
@Composable
private fun YearLegendMark(byDate: Boolean) {
    val w = LocalWorld.current
    Box(Modifier.size(22.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(22.dp)) { YearMark(byDate, size.minDimension / 2f * 0.94f, w.accent) }
        Text("9", color = onAccent(w.accent), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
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
        value = if (!settings.malayalam) null else withContext(Dispatchers.Default) {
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
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = LocalWorld.current.tile) {
        CompositionLocalProvider(LocalSurface provides LocalWorld.current.tile) {
        Column(Modifier.padding(horizontal = 24.dp).padding(bottom = 24.dp).navigationBarsPadding()) {
            Text(labels.dateFull(date), style = MaterialTheme.typography.titleLarge.copy(lineBreak = LineBreak.Heading))
            info?.let { lines ->
                Spacer(Modifier.height(6.dp))
                Text(lines[0], style = MaterialTheme.typography.titleMedium, color = LocalWorld.current.accent)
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
                Icon(Icons.Outlined.Add, null); Spacer(Modifier.width(8.dp)); Text(stringResource(R.string.add_on_day))
            }
        }
        }
    }
}

// ====================================================================== shared rows

/** One celebration: badge, title, detail, and how far away. Past ones are dimmed, never hidden. */
@Composable
fun OccurrenceLine(o: Occurrence, today: LocalDate, labels: Labels, settings: Settings, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val days = ChronoUnit.DAYS.between(today, o.date).toInt()
    val past = days < 0
    val large = LocalDensity.current.fontScale > 1.15f
    Row(
        modifier.fillMaxWidth().heightIn(min = 64.dp).clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick)
            .padding(vertical = 10.dp).alpha(if (past) 0.55f else 1f),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        EventBadge(o.event.color, o.event.initial, o.type == OccType.PIRANNAAL, 40.dp, photoOf = o.event.id)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                labels.title(o), style = MaterialTheme.typography.titleMedium.copy(lineBreak = LineBreak.Heading),
                maxLines = if (large) 3 else 2, overflow = TextOverflow.Ellipsis,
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
        Spacer(Modifier.width(12.dp))
        Column(horizontalAlignment = Alignment.End) {
            DaysCount(days, labels)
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
 * How far away, as a narrow column: the number over its unit ("66" / "days"), as the home tiles count, so the
 * name beside it keeps the row's width. "Today" stands alone. Within a week the number takes the accent;
 * otherwise it stays grey, a step behind the name. Read aloud as one phrase ("in 66 days").
 */
@Composable
private fun DaysCount(days: Int, labels: Labels) {
    val w = LocalWorld.current
    val res = LocalContext.current.resources
    val type = MaterialTheme.typography
    val spoken = labels.relative(days)
    Column(Modifier.clearAndSetSemantics { contentDescription = spoken }, horizontalAlignment = Alignment.End) {
        if (days == 0) Text(spoken, style = type.titleSmall, fontWeight = FontWeight.Bold, color = w.accent, maxLines = 1)
        else {
            val n = abs(days)
            Text(
                n.toString(), style = type.titleMedium.copy(lineHeight = 20.sp), fontWeight = FontWeight.SemiBold,
                color = if (days in 1..7) w.accent else w.muted, maxLines = 1,
            )
            Text(
                res.getQuantityString(if (days < 0) R.plurals.days_ago_unit else R.plurals.days_unit, n),
                style = type.labelSmall, color = w.muted, maxLines = 1,
            )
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
            if (parts.size < 2) Text(parts.joinToString(SEP), style = style, color = color, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
        Text(parts.joinToString(SEP), style = style, color = color, maxLines = 1, softWrap = false)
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

/** The app's one search field: a graphite pill, the hint kept to one line even with large text. */
@Composable
fun SearchField(
    query: String,
    onQuery: (String) -> Unit,
    hint: String = stringResource(R.string.search_hint),
    modifier: Modifier = Modifier.padding(horizontal = 16.dp).padding(top = 12.dp),
) {
    val w = LocalWorld.current
    TextField(
        value = query, onValueChange = onQuery, singleLine = true,
        placeholder = { Text(hint, color = w.muted, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        leadingIcon = { Icon(Icons.Outlined.Search, null, tint = w.muted) },
        trailingIcon = { if (query.isNotEmpty()) IconButton(onClick = { onQuery("") }) { Icon(Icons.Outlined.Close, stringResource(R.string.clear), tint = w.ink) } },
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        textStyle = MaterialTheme.typography.bodyLarge,
        colors = TextFieldDefaults.colors(
            focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent,
            focusedContainerColor = w.tileHigh, unfocusedContainerColor = w.tile,
            focusedTextColor = w.ink, unfocusedTextColor = w.ink, cursorColor = w.accent,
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
    // Null until first worked out: the list waits for it, or the line added above would land off the top
    // (a list keeps its first row in place when something is inserted before it).
    val earlier by produceState<List<Occurrence>?>(null, events, calc, today) {
        value = if (today.dayOfMonth == 1) emptyList() else withContext(Dispatchers.Default) {
            calc.occ.between(events, today.withDayOfMonth(1), today.minusDays(1))
        }
    }
    // Guide words: each month header names the Malayalam months it spans.
    val guide by produceState<Map<YearMonth, String>>(emptyMap(), upcoming, calc) {
        value = if (!calc.settings.malayalam) emptyMap() else withContext(Dispatchers.Default) {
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
        TabHeader(stringResource(R.string.tab_upcoming), null, onMenu, below = { SearchField(query, { query = it }, searchHint(settings)) })
        val list = upcoming
        val before = earlier
        if (list == null || before == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            return@Column
        }
        val q = query.trim().lowercase()
        val (shown, past, groups) = remember(list, before, q, labels) {
            fun match(o: Occurrence) = q.isEmpty() || o.event.name.lowercase().contains(q) || o.event.notes.lowercase().contains(q) ||
                (o.type == OccType.PIRANNAAL && labels.star(o.event.star!!).lowercase().contains(q))
            val shown = list.filter(::match)
            Triple(shown, before.filter(::match), shown.groupBy { YearMonth.from(it.date) })
        }
        val showTip = settings.malayalam && !settings.placeTipDismissed && events.any { it.pirannaalOn } && q.isEmpty()
        // Days already passed this month fold into one quiet line, so the screen opens on what is coming.
        // A search opens them, so a match is never hidden.
        var earlierOpen by rememberSaveable { mutableStateOf(false) }
        val listState = rememberLazyListState()
        LazyColumn(
            Modifier.fillMaxSize().fadeUnderTop { listState.canScrollBackward },
            state = listState, contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 112.dp),
        ) {
            if (showTip) item(key = "tip") { PlaceTip(settings, vm, nav) }
            if (events.isEmpty()) item { EmptyHint(nav, settings.malayalam) }
            if (shown.isEmpty() && past.isEmpty() && q.isNotEmpty()) item {
                Text(stringResource(R.string.no_results), Modifier.padding(horizontal = 4.dp, vertical = 24.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (past.isNotEmpty()) item(key = "earlier") {
                EarlierGroup(past, earlierOpen || q.isNotEmpty(), { earlierOpen = !earlierOpen }, today, labels, settings, nav, Modifier.animateItem())
            }
            // Each month is one graphite tile under a small heading, as on the calendar: the months read as
            // groups, and a heading never weighs as much as the names beneath it.
            groups.entries.forEachIndexed { i, (ym, items) ->
                item(key = "h$ym") {
                    MonthHeading(ym, today, labels, guide[ym], first = i == 0 && past.isEmpty() && !showTip, Modifier.animateItem())
                }
                item(key = "m$ym") { Rows(items, today, labels, settings, nav, Modifier.animateItem()) }
            }
        }
    }
}

/** The ground fades in over the top edge once the list has scrolled, so rows slip under the header instead of being cut. */
fun Modifier.fadeUnderTop(scrolled: () -> Boolean): Modifier = composed {
    val ground = LocalWorld.current.ground
    drawWithContent {
        drawContent()
        if (scrolled()) {
            val fade = 24.dp.toPx()
            drawRect(Brush.verticalGradient(0f to ground, 0.25f to ground, 1f to ground.copy(alpha = 0f), endY = fade), size = Size(size.width, fade))
        }
    }
}

/** "February 2027  Makaram – Kumbham": the month in ink with its year in grey, the Malayalam months it spans after it. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MonthHeading(ym: YearMonth, today: LocalDate, labels: Labels, guide: String?, first: Boolean, modifier: Modifier = Modifier) {
    val w = LocalWorld.current
    val title = remember(ym, labels, w.muted) {
        buildAnnotatedString {
            append(labels.monthName(ym.monthValue))
            if (ym.year != today.year) withStyle(SpanStyle(color = w.muted)) { append(" ${ym.year}") }
        }
    }
    // The Malayalam months drop to their own line when large text leaves no room, rather than being cut.
    FlowRow(
        modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, top = if (first) 10.dp else 24.dp, bottom = 8.dp).semantics(mergeDescendants = true) { heading() },
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(title, Modifier.alignByBaseline(), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = w.ink)
        if (!guide.isNullOrEmpty()) Text(guide, Modifier.alignByBaseline(), style = MaterialTheme.typography.bodySmall, color = w.muted)
    }
}

/**
 * "Earlier this month · 2" with a chevron: tap to unfold the days already passed, dimmed on their own tile.
 * TalkBack offers expand or collapse.
 */
@Composable
private fun EarlierGroup(
    past: List<Occurrence>, open: Boolean, onToggle: () -> Unit, today: LocalDate, labels: Labels, settings: Settings, nav: Nav,
    modifier: Modifier = Modifier,
) {
    val w = LocalWorld.current
    Column(modifier.fillMaxWidth().padding(top = 6.dp)) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(14.dp)).clickable(onClick = onToggle)
                .semantics { if (open) collapse { onToggle(); true } else expand { onToggle(); true } }
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(R.string.earlier_this_month), Modifier.weight(1f), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = w.muted)
            Text(past.size.toString(), style = MaterialTheme.typography.labelLarge, color = w.muted)
            ExpandChevron(open, Modifier.padding(start = 6.dp), tint = w.muted, size = 22.dp)
        }
        Reveal(open) { Rows(past, today, labels, settings, nav, Modifier.padding(top = 2.dp)) }
    }
}

@Composable
private fun PlaceTip(settings: Settings, vm: MainViewModel, nav: Nav) {
    Panel(Modifier.padding(top = 14.dp)) {
        Row(verticalAlignment = Alignment.Top) {
            Icon(Icons.Outlined.Place, null, tint = LocalWorld.current.accent)
            Spacer(Modifier.width(12.dp))
            Column {
                Text(stringResource(R.string.place_tip, settings.place.name), style = MaterialTheme.typography.bodyMedium)
                Row {
                    TextButton(onClick = { nav.go(Routes.LOCATION) }) { Text(stringResource(R.string.change)) }
                    TextButton(onClick = { vm.updateSettings { it.copy(placeTipDismissed = true) } }) { Text(stringResource(R.string.got_it)) }
                }
            }
        }
    }
}

/** The search hint names stars only when there are stars to search. */
@Composable
private fun searchHint(settings: Settings) = stringResource(if (settings.malayalam) R.string.search_hint else R.string.search_hint_plain)

@Composable
private fun EmptyHint(nav: Nav, malayalam: Boolean, modifier: Modifier = Modifier.padding(top = 16.dp)) {
    Panel(modifier) {
        Text(stringResource(if (malayalam) R.string.empty_title else R.string.empty_title_plain), style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(4.dp))
        Text(stringResource(if (malayalam) R.string.empty_body else R.string.empty_body_plain), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(onClick = { nav.add() }) { Text(stringResource(R.string.add_first)) }
            FilledTonalButton(onClick = { nav.go(Routes.IMPORT) }) { Text(stringResource(R.string.menu_import)) }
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
    val list = remember(events, q, labels) {
        events.filter { e ->
            q.isEmpty() || e.name.lowercase().contains(q) || e.notes.lowercase().contains(q) ||
                (labels.malayalam && e.hasPirannaal && labels.star(e.star!!).lowercase().contains(q))
        }
    }
    Column(Modifier.fillMaxSize()) {
        TabHeader(
            stringResource(R.string.tab_people),
            LocalContext.current.resources.getQuantityString(R.plurals.n_people, events.size, events.size),
            onMenu, below = { SearchField(query, { query = it }, searchHint(settings)) },
        )
        val listState = rememberLazyListState()
        LazyColumn(
            Modifier.fillMaxSize().fadeUnderTop { listState.canScrollBackward },
            state = listState, contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 112.dp),
        ) {
            if (events.isEmpty()) item { EmptyHint(nav, settings.malayalam) }
            items(list, key = { it.id }) { e -> PersonLine(e, labels, Modifier.animateItem()) { nav.event(e.id) } }
            if (settings.showDeleted && deleted.isNotEmpty() && q.isEmpty()) {
                item {
                    Text(
                        stringResource(R.string.recently_deleted), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold,
                        color = LocalWorld.current.muted, modifier = Modifier.padding(start = 4.dp, top = 24.dp, bottom = 4.dp).semantics { heading() },
                    )
                }
                items(deleted, key = { "d${it.id}" }) { e ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.weight(1f).alpha(0.55f)) { PersonLine(e, labels) { nav.event(e.id) } }
                        TextButton(onClick = { vm.restore(e.id) }) {
                            Icon(Icons.Outlined.Restore, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text(stringResource(R.string.restore))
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
        if (e.hasPirannaal && labels.malayalam) add(labels.starInMonth(e.star!!, e.malMonth!!))
    }.joinToString(SEP)
    Row(
        modifier.fillMaxWidth().heightIn(min = 64.dp).clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick).padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        EventBadge(e.color, e.initial, e.hasPirannaal && labels.malayalam, 42.dp, photoOf = e.id)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(e.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("${labels.kind(e)} · $detail", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

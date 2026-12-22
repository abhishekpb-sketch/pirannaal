package app.pirannaal

import android.Manifest
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import android.graphics.Color
import androidx.compose.foundation.isSystemInDarkTheme
import app.pirannaal.data.DarkMode
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.runtime.CompositionLocalProvider
import app.pirannaal.ui.LocalSharedScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.fillMaxSize
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import app.pirannaal.notify.Notifier
import app.pirannaal.ui.AppLocale
import app.pirannaal.ui.DetailScreen
import app.pirannaal.ui.EditScreen
import app.pirannaal.ui.HomeLayer
import app.pirannaal.ui.ImportScreen
import app.pirannaal.ui.InfoScreen
import app.pirannaal.ui.LocationScreen
import app.pirannaal.ui.MainViewModel
import app.pirannaal.ui.Nav
import app.pirannaal.ui.RemindersScreen
import app.pirannaal.ui.Routes
import app.pirannaal.ui.SettingsScreen
import app.pirannaal.ui.SyncScreen
import app.pirannaal.ui.TrashScreen
import app.pirannaal.ui.TroubleshootScreen
import app.pirannaal.ui.theme.PirannaalTheme
import java.time.LocalDate

class MainActivity : ComponentActivity() {

    private val vm: MainViewModel by viewModels()
    private val openEvent = mutableStateOf<Long?>(null)

    private val askNotifications = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLocale.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        openEvent.value = intent.getLongExtra(EXTRA_EVENT_ID, -1).takeIf { it > 0 }

        // Ask once for notification permission (Android 13+), since reminders are the point of the app.
        val prefs = getSharedPreferences("app", MODE_PRIVATE)
        if (Build.VERSION.SDK_INT >= 33 && !Notifier.canPost(this) && !prefs.getBoolean("askedNotifications", false)) {
            prefs.edit().putBoolean("askedNotifications", true).apply()
            askNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
        }

        setContent {
            val settings by vm.settings.collectAsStateWithLifecycle()
            val dark = when (settings.darkMode) {
                DarkMode.SYSTEM -> isSystemInDarkTheme()
                DarkMode.LIGHT -> false
                DarkMode.DARK -> true
            }
            LaunchedEffect(dark) {
                // The screens sit straight on the stage (black in dark, white in light): system icons follow it.
                val bars = if (dark) SystemBarStyle.dark(Color.TRANSPARENT) else SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
            }
            PirannaalTheme(settings) {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    val controller = rememberNavController()
                    val adding = rememberSaveable { mutableStateOf(false) }
                    val nav = remember(controller) { Nav(controller, adding) }
                    val pending by openEvent
                    LaunchedEffect(pending) {
                        pending?.let { nav.event(it); openEvent.value = null }
                    }
                    AppNavHost(controller, nav, vm)
                    app.pirannaal.ui.UpdateDialog(vm)
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        intent.getLongExtra(EXTRA_EVENT_ID, -1).takeIf { it > 0 }?.let { openEvent.value = it }
    }

    override fun onResume() {
        super.onResume()
        vm.refreshToday()
        vm.resumePendingInstall(this)
        vm.checkForUpdate()
    }

    companion object {
        const val EXTRA_EVENT_ID = "eventId"
    }
}

private val EmphasizedDecelerate = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)

@OptIn(ExperimentalSharedTransitionApi::class)
@androidx.compose.runtime.Composable
private fun AppNavHost(controller: NavHostController, nav: Nav, vm: MainViewModel) {
    SharedTransitionLayout {
        CompositionLocalProvider(LocalSharedScope provides this) {
            Box(Modifier.fillMaxSize()) {
                // Home lives beneath the host rather than in it: the host would drop it whenever another screen
                // covered it and build it again on Back, freezing the first frames of every return.
                HomeLayer(vm, nav, controller)
                NavHost(
                    controller, startDestination = Routes.HOME,
                    enterTransition = { slideInHorizontally(tween(280, easing = EmphasizedDecelerate)) { it / 10 } + fadeIn(tween(200, delayMillis = 40)) },
                    exitTransition = { slideOutHorizontally(tween(280, easing = EmphasizedDecelerate)) { -it / 10 } + fadeOut(tween(100)) },
                    popEnterTransition = { slideInHorizontally(tween(280, easing = EmphasizedDecelerate)) { -it / 10 } + fadeIn(tween(200, delayMillis = 40)) },
                    popExitTransition = { slideOutHorizontally(tween(280, easing = EmphasizedDecelerate)) { it / 10 } + fadeOut(tween(100)) },
                ) {
                    // An empty stand-in: HomeLayer draws home, and moves it as the other screens come and go.
                    composable(
                        Routes.HOME,
                        enterTransition = { EnterTransition.None }, exitTransition = { ExitTransition.None },
                        popEnterTransition = { EnterTransition.None }, popExitTransition = { ExitTransition.None },
                    ) { }
                    composable("event/{id}", arguments = listOf(navArgument("id") { type = NavType.LongType })) {
                        DetailScreen(vm, it.arguments!!.getLong("id"), nav)
                    }
                    composable(
                        "edit/{id}?date={date}",
                        arguments = listOf(
                            navArgument("id") { type = NavType.LongType },
                            navArgument("date") { type = NavType.StringType; nullable = true; defaultValue = null },
                        ),
                    ) {
                        val date = it.arguments?.getString("date")?.let { s -> runCatching { LocalDate.parse(s) }.getOrNull() }
                        EditScreen(vm, it.arguments!!.getLong("id"), date, nav)
                    }
                    composable(Routes.SETTINGS) { SettingsScreen(vm, nav) }
                    composable(Routes.REMINDERS) { RemindersScreen(vm, nav) }
                    composable(Routes.TROUBLESHOOT) { TroubleshootScreen(vm, nav) }
                    composable(Routes.LOCATION) { LocationScreen(vm, nav) }
                    composable(Routes.TRASH) { TrashScreen(vm, nav) }
                    composable(Routes.IMPORT) { ImportScreen(vm, nav) }
                    composable(Routes.SYNC) { SyncScreen(vm, nav) }
                    composable("info/{kind}") { InfoScreen(it.arguments?.getString("kind") ?: "how", nav) }
                }
            }
        }
    }
}

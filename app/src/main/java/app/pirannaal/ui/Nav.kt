package app.pirannaal.ui

import androidx.compose.runtime.MutableState
import androidx.navigation.NavHostController
import java.time.LocalDate

object Routes {
    const val HOME = "home"
    const val SETTINGS = "settings"
    const val REMINDERS = "reminders"
    const val TROUBLESHOOT = "troubleshoot"
    const val LOCATION = "location"
    const val TRASH = "trash"
    const val IMPORT = "import"
    const val SYNC = "sync"
    fun info(kind: String) = "info/$kind"
}

/**
 * [adding] is the new-person form opened from the add button. It is not a destination: home draws it
 * over itself (HomeLayer), so home is never torn down while it is open, nor rebuilt on Back.
 */
class Nav(private val c: NavHostController, private val adding: MutableState<Boolean>) {
    val addOpen: Boolean get() = adding.value
    fun add() { adding.value = true }
    fun go(route: String) = c.navigate(route) { launchSingleTop = true }
    fun back() {
        if (adding.value && c.currentBackStackEntry?.destination?.route == Routes.HOME) adding.value = false
        else c.popBackStack()
    }
    fun event(id: Long) = c.navigate("event/$id") { launchSingleTop = true }
    fun edit(id: Long, date: LocalDate?) = c.navigate("edit/$id" + (date?.let { "?date=$it" } ?: "")) { launchSingleTop = true }
}

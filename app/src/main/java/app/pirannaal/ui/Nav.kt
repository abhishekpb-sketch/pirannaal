package app.pirannaal.ui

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

class Nav(private val c: NavHostController) {
    fun go(route: String) = c.navigate(route) { launchSingleTop = true }
    fun back() { c.popBackStack() }
    fun event(id: Long) = c.navigate("event/$id") { launchSingleTop = true }
    fun edit(id: Long, date: LocalDate?) = c.navigate("edit/$id" + (date?.let { "?date=$it" } ?: "")) { launchSingleTop = true }
}

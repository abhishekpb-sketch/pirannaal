package app.pirannaal.data

import android.content.Context
import android.content.SharedPreferences
import app.pirannaal.astro.Place
import app.pirannaal.astro.Rules
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.DayOfWeek

enum class DarkMode { SYSTEM, LIGHT, DARK }
enum class DatePickerStyle { WHEEL, CALENDAR, TYPING }
enum class NameStyle { ENGLISH, MALAYALAM, BOTH }

data class Settings(
    /**
     * The master switch for everything Malayalam: the Malayalam date and star under each day, the month marks,
     * pirannaals (in the calendar, lists, reminders and exports) and their settings. Off, the app is a plain
     * birthday calendar; a pirannaal saved meanwhile is kept, only hidden.
     */
    val malayalam: Boolean = true,
    val weekStart: DayOfWeek = DayOfWeek.SUNDAY,
    val notificationSound: Boolean = true,
    val showZodiac: Boolean = false,
    val showChineseZodiac: Boolean = false,
    val datePicker: DatePickerStyle = DatePickerStyle.WHEEL,
    val themeColor: Int = DEFAULT_THEME_COLOR,
    val dynamicColor: Boolean = false,
    val darkMode: DarkMode = DarkMode.SYSTEM,
    val nameStyle: NameStyle = NameStyle.ENGLISH,
    val showDeleted: Boolean = false,
    val place: Place = Places.default,
    val placeTipDismissed: Boolean = false,
    val rules: Rules = Rules(),
    /** Default reminder times for everyone (see [app.pirannaal.domain.Lead]): 0 = on the day. */
    val remindLeads: Set<Int> = setOf(0, 1),
    /** Minutes after midnight. */
    val remindAt: Int = 9 * 60,
    val remindDates: Boolean = true,
    val remindPirannaals: Boolean = true,
    /** On the day itself, the reminder rings with the alarm sound until it is seen (off unless chosen). */
    val alarmOnDay: Boolean = false,
    val calendarId: Long = -1,
) {
    companion object {
        const val DEFAULT_THEME_COLOR = 0xFF2141B0.toInt()
    }
}

/** Settings in SharedPreferences, exposed as a StateFlow. */
class SettingsStore(private val context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
    private val _flow = MutableStateFlow(read())
    val flow: StateFlow<Settings> = _flow.asStateFlow()
    val value: Settings get() = _flow.value

    fun update(f: (Settings) -> Settings) {
        val new = f(_flow.value)
        write(new)
        _flow.value = new
    }

    private fun read(): Settings {
        val d = Settings()
        val p = prefs
        return Settings(
            malayalam = if (p.contains("malayalam")) p.getBoolean("malayalam", true) else firstMalayalam(),
            weekStart = enumOr(p.getString("weekStart", null), d.weekStart),
            notificationSound = p.getBoolean("notificationSound", d.notificationSound),
            showZodiac = p.getBoolean("showZodiac", d.showZodiac),
            showChineseZodiac = p.getBoolean("showChineseZodiac", d.showChineseZodiac),
            datePicker = enumOr(p.getString("datePicker", null), d.datePicker),
            themeColor = p.getInt("themeColor", d.themeColor),
            dynamicColor = p.getBoolean("dynamicColor", d.dynamicColor),
            darkMode = enumOr(p.getString("darkMode", null), d.darkMode),
            nameStyle = enumOr(p.getString("nameStyle", null), d.nameStyle),
            showDeleted = p.getBoolean("showDeleted", d.showDeleted),
            place = Place(
                name = p.getString("placeName", d.place.name)!!,
                lat = p.getFloat("placeLat", d.place.lat.toFloat()).toDouble(),
                lon = p.getFloat("placeLon", d.place.lon.toFloat()).toDouble(),
                zoneId = p.getString("placeZone", d.place.zoneId)!!,
            ).let { if (p.contains("placeLatD")) it.copy(lat = Double.fromBits(p.getLong("placeLatD", 0)), lon = Double.fromBits(p.getLong("placeLonD", 0))) else it },
            placeTipDismissed = p.getBoolean("placeTipDismissed", false),
            rules = Rules(
                sunrise = enumOr(p.getString("sunriseMode", null), d.rules.sunrise),
                star = enumOr(p.getString("starRule", null), d.rules.star),
                twice = enumOr(p.getString("twiceRule", null), d.rules.twice),
            ),
            // Stored under the old key: earlier versions kept only days-before here, which are still valid leads.
            remindLeads = p.getStringSet("remindDays", null)?.mapNotNull { it.toIntOrNull() }?.let(app.pirannaal.domain.Lead::normalize) ?: d.remindLeads,
            remindAt = p.getInt("remindAt", d.remindAt),
            remindDates = p.getBoolean("remindDates", d.remindDates),
            remindPirannaals = p.getBoolean("remindPirannaals", d.remindPirannaals),
            alarmOnDay = p.getBoolean("alarmOnDay", d.alarmOnDay),
            calendarId = p.getLong("calendarId", -1),
        )
    }

    private fun write(s: Settings) {
        prefs.edit()
            .putBoolean("malayalam", s.malayalam)
            .putString("weekStart", s.weekStart.name)
            .putBoolean("notificationSound", s.notificationSound)
            .putBoolean("showZodiac", s.showZodiac)
            .putBoolean("showChineseZodiac", s.showChineseZodiac)
            .putString("datePicker", s.datePicker.name)
            .putInt("themeColor", s.themeColor)
            .putBoolean("dynamicColor", s.dynamicColor)
            .putString("darkMode", s.darkMode.name)
            .putString("nameStyle", s.nameStyle.name)
            .putBoolean("showDeleted", s.showDeleted)
            .putString("placeName", s.place.name)
            .putFloat("placeLat", s.place.lat.toFloat())
            .putFloat("placeLon", s.place.lon.toFloat())
            .putLong("placeLatD", s.place.lat.toBits())
            .putLong("placeLonD", s.place.lon.toBits())
            .putString("placeZone", s.place.zoneId)
            .putBoolean("placeTipDismissed", s.placeTipDismissed)
            .putString("sunriseMode", s.rules.sunrise.name)
            .putString("starRule", s.rules.star.name)
            .putString("twiceRule", s.rules.twice.name)
            .putStringSet("remindDays", s.remindLeads.map { it.toString() }.toSet())
            .putInt("remindAt", s.remindAt)
            .putBoolean("remindDates", s.remindDates)
            .putBoolean("remindPirannaals", s.remindPirannaals)
            .putBoolean("alarmOnDay", s.alarmOnDay)
            .putLong("calendarId", s.calendarId)
            .apply()
    }

    /**
     * Decided once and kept: an install that was already in use (it has settings, or it was updated rather than
     * freshly installed) keeps everything Malayalam it had; a new one starts with it only in a Malayalam phone.
     */
    private fun firstMalayalam(): Boolean {
        val used = prefs.all.isNotEmpty() || runCatching {
            val info = context.packageManager.getPackageInfo(context.packageName, 0)
            info.lastUpdateTime > info.firstInstallTime
        }.getOrDefault(false)
        val on = used || java.util.Locale.getDefault().language == "ml"
        prefs.edit().putBoolean("malayalam", on).apply()
        return on
    }

    private inline fun <reified E : Enum<E>> enumOr(v: String?, d: E): E =
        v?.let { runCatching { enumValueOf<E>(it) }.getOrNull() } ?: d
}

object Places {
    private const val IST = "Asia/Kolkata"
    val kerala = listOf(
        Place("Thiruvananthapuram", 8.5241, 76.9366, IST),
        Place("Kollam", 8.8932, 76.6141, IST),
        Place("Pathanamthitta", 9.2648, 76.7870, IST),
        Place("Alappuzha", 9.4981, 76.3388, IST),
        Place("Kottayam", 9.5916, 76.5222, IST),
        Place("Thodupuzha (Idukki)", 9.8959, 76.7184, IST),
        Place("Kochi", 9.9312, 76.2673, IST),
        Place("Thrissur", 10.5276, 76.2144, IST),
        Place("Guruvayur", 10.5947, 76.0410, IST),
        Place("Palakkad", 10.7867, 76.6548, IST),
        Place("Malappuram", 11.0510, 76.0711, IST),
        Place("Kozhikode", 11.2588, 75.7804, IST),
        Place("Kalpetta (Wayanad)", 11.6085, 76.0830, IST),
        Place("Kannur", 11.8745, 75.3704, IST),
        Place("Kasaragod", 12.4996, 74.9869, IST),
    )
    val elsewhere = listOf(
        Place("Bengaluru", 12.9716, 77.5946, IST),
        Place("Chennai", 13.0827, 80.2707, IST),
        Place("Mangaluru", 12.9141, 74.8560, IST),
        Place("Coimbatore", 11.0168, 76.9558, IST),
        Place("Hyderabad", 17.3850, 78.4867, IST),
        Place("Mumbai", 19.0760, 72.8777, IST),
        Place("Pune", 18.5204, 73.8567, IST),
        Place("Delhi", 28.6139, 77.2090, IST),
        Place("Dubai", 25.2048, 55.2708, "Asia/Dubai"),
        Place("Abu Dhabi", 24.4539, 54.3773, "Asia/Dubai"),
        Place("Sharjah", 25.3463, 55.4209, "Asia/Dubai"),
        Place("Doha", 25.2854, 51.5310, "Asia/Qatar"),
        Place("Muscat", 23.5880, 58.3829, "Asia/Muscat"),
        Place("Riyadh", 24.7136, 46.6753, "Asia/Riyadh"),
        Place("Jeddah", 21.4858, 39.1925, "Asia/Riyadh"),
        Place("Kuwait City", 29.3759, 47.9774, "Asia/Kuwait"),
        Place("Manama", 26.2285, 50.5860, "Asia/Bahrain"),
        Place("Singapore", 1.3521, 103.8198, "Asia/Singapore"),
        Place("Kuala Lumpur", 3.1390, 101.6869, "Asia/Kuala_Lumpur"),
        Place("London", 51.5074, -0.1278, "Europe/London"),
        Place("Dublin", 53.3498, -6.2603, "Europe/Dublin"),
        Place("Berlin", 52.5200, 13.4050, "Europe/Berlin"),
        Place("New York", 40.7128, -74.0060, "America/New_York"),
        Place("Houston", 29.7604, -95.3698, "America/Chicago"),
        Place("San Francisco", 37.7749, -122.4194, "America/Los_Angeles"),
        Place("Toronto", 43.6532, -79.3832, "America/Toronto"),
        Place("Sydney", -33.8688, 151.2093, "Australia/Sydney"),
        Place("Melbourne", -37.8136, 144.9631, "Australia/Melbourne"),
        Place("Auckland", -36.8485, 174.7633, "Pacific/Auckland"),
    )
    val default: Place = kerala.first { it.name == "Kochi" }
}

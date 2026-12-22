package app.pirannaal

import android.app.Application
import android.content.Context
import androidx.room.Room
import app.pirannaal.astro.EphemerisTables
import app.pirannaal.astro.PirannaalEngine
import app.pirannaal.astro.Place
import app.pirannaal.data.AppDatabase
import app.pirannaal.data.SettingsStore
import app.pirannaal.domain.Occurrences
import app.pirannaal.notify.Notifier
import app.pirannaal.notify.ReminderScheduler
import app.pirannaal.widget.Widgets
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.launch

class PirannaalApp : Application() {

    val db: AppDatabase by lazy {
        Room.databaseBuilder(this, AppDatabase::class.java, "pirannaal.db")
            .addMigrations(AppDatabase.MIGRATION_1_2, AppDatabase.MIGRATION_2_3)
            .build()
    }
    val settings: SettingsStore by lazy { SettingsStore(this) }

    val tables: EphemerisTables by lazy {
        EphemerisTables(assets.open("nakshatra.bin"), assets.open("sankranti.bin"))
    }

    @Volatile private var cachedEngine: PirannaalEngine? = null

    fun engine(place: Place = settings.value.place): PirannaalEngine {
        cachedEngine?.let { if (it.place == place) return it }
        // One engine per place, so its sunrise and month caches are shared by every caller.
        synchronized(this) {
            cachedEngine?.let { if (it.place == place) return it }
            return PirannaalEngine(tables, place).also { cachedEngine = it }
        }
    }

    fun occurrences(): Occurrences {
        val s = settings.value
        return Occurrences(engine(s.place), s.rules, s.malayalam)
    }

    override fun onCreate() {
        super.onCreate()
        // Load the star tables and open the database off the main thread while the first screen is being built.
        Thread({ engine(); db.openHelper.writableDatabase }, "warm-up").apply { priority = Thread.NORM_PRIORITY + 1 }.start()
        Notifier.createChannels(this)
        ReminderScheduler.schedule(this)
        watchForWidget()
    }

    /**
     * Keeps the home screen widget in step with the data: any change to the people or the settings redraws it,
     * once things have been still for a moment (an import is one redraw, not hundreds).
     */
    @OptIn(kotlinx.coroutines.FlowPreview::class)
    private fun watchForWidget() {
        CoroutineScope(SupervisorJob() + Dispatchers.Default).launch {
            combine(db.events().observeAll(), settings.flow) { e, s -> e to s }
                .debounce(400)
                .collect { Widgets.refresh(this@PirannaalApp) }
        }
    }

    companion object {
        fun from(context: Context) = context.applicationContext as PirannaalApp
    }
}

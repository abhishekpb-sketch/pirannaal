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
        return Occurrences(engine(s.place), s.rules)
    }

    override fun onCreate() {
        super.onCreate()
        // Load the star tables and open the database off the main thread while the first screen is being built.
        Thread({ engine(); db.openHelper.writableDatabase }, "warm-up").apply { priority = Thread.NORM_PRIORITY + 1 }.start()
        Notifier.createChannels(this)
        ReminderScheduler.schedule(this)
    }

    companion object {
        fun from(context: Context) = context.applicationContext as PirannaalApp
    }
}

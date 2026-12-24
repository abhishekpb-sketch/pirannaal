package app.pirannaal.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.pirannaal.PirannaalApp
import app.pirannaal.astro.PirannaalEngine
import app.pirannaal.data.Event
import app.pirannaal.data.Photos
import java.io.File
import app.pirannaal.data.Settings
import app.pirannaal.domain.Occurrence
import app.pirannaal.domain.Occurrences
import app.pirannaal.io.DataIO
import app.pirannaal.notify.ReminderScheduler
import app.pirannaal.update.Updater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.YearMonth
import app.pirannaal.astro.OutOfRangeException

/** What a calendar cell shows: Malayalam day, the star at sunrise, and whose day it is. */
data class DayInfo(val date: LocalDate, val malDay: Int, val malMonthStart: Int?, val star: Int?, val occ: List<Occurrence>)

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(application: Application) : AndroidViewModel(application) {

    val app = application as PirannaalApp
    private val dao = app.db.events()

    val settings: StateFlow<Settings> = app.settings.flow

    val allEvents: StateFlow<List<Event>?> = dao.observeAll()
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val events: StateFlow<List<Event>> = allEvents.map { list -> list.orEmpty().filter { it.deletedAt == null } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val deleted: StateFlow<List<Event>> = allEvents.map { list -> list.orEmpty().filter { it.deletedAt != null } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val today = MutableStateFlow(LocalDate.now())

    fun refreshToday() {
        val now = LocalDate.now()
        if (now != today.value) today.value = now
    }

    /** Engine + rules snapshot that matches the current settings. */
    data class Calc(val settings: Settings, val occ: Occurrences, val engine: PirannaalEngine)

    val calc: StateFlow<Calc> = settings.map { s ->
        Calc(s, Occurrences(app.engine(s.place), s.rules, s.malayalam), app.engine(s.place))
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.Eagerly, initialCalc())

    private fun initialCalc(): Calc {
        val s = app.settings.value
        return Calc(s, Occurrences(app.engine(s.place), s.rules, s.malayalam), app.engine(s.place))
    }

    /** Everything in the next 12 months (plus a little), sorted. Null while loading. */
    val upcoming: StateFlow<List<Occurrence>?> = combine(events, calc, today, allEvents) { ev, c, t, loaded ->
        if (loaded == null) null else Triple(ev, c, t)
    }.mapLatest { x ->
        x?.let { (ev, c, t) -> withContext(Dispatchers.Default) { c.occ.between(ev, t, t.plusYears(1).minusDays(1)) } }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val yearCache = HashMap<String, Map<LocalDate, List<Occurrence>>>()

    private fun yearKey(year: Int, ev: List<Event>, c: Calc) = "$year/${ev.hashCode()}/${c.settings.place}/${c.settings.rules}/${c.settings.malayalam}"

    /** Already worked out, or null: lets a screen draw at once instead of filling in a frame later. */
    fun cachedYear(year: Int, ev: List<Event>, c: Calc): Map<LocalDate, List<Occurrence>>? =
        synchronized(yearCache) { yearCache[yearKey(year, ev, c)] }

    suspend fun yearOccurrences(year: Int, ev: List<Event>, c: Calc): Map<LocalDate, List<Occurrence>> {
        val key = yearKey(year, ev, c)
        synchronized(yearCache) { yearCache[key]?.let { return it } }
        val result = withContext(Dispatchers.Default) {
            c.occ.between(ev, LocalDate.of(year, 1, 1), LocalDate.of(year, 12, 31)).groupBy { it.date }
        }
        synchronized(yearCache) {
            if (yearCache.size > 12) yearCache.clear()
            yearCache[key] = result
        }
        return result
    }

    /** A day's Malayalam date and star at sunrise: the same whoever is in the calendar. */
    data class DayAstro(val malDay: Int, val malMonthStart: Int?, val star: Int?)

    // Months already worked out, so swiping back and forth (or jumping to Today) never recomputes them.
    private val monthCache = object : LinkedHashMap<String, List<DayAstro>>(64, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, List<DayAstro>>?) = size > 60
    }

    private fun monthKey(ym: YearMonth, c: Calc) = "$ym/${c.settings.place}/${c.settings.rules.sunrise}/${c.settings.malayalam}"

    private fun computeMonth(ym: YearMonth, c: Calc): List<DayAstro> {
        // With the Malayalam calendar off, a day carries no Malayalam date or star, so none is worked out.
        if (!c.settings.malayalam) return List(ym.lengthOfMonth()) { DayAstro(0, null, null) }
        val e = c.engine
        val mode = c.settings.rules.sunrise
        return (1..ym.lengthOfMonth()).map { d ->
            val date = ym.atDay(d)
            try {
                val md = e.malayalamDate(date, mode)
                DayAstro(md.day, if (md.day == 1) md.month else null, e.starAtSunrise(date, mode).star)
            } catch (_: OutOfRangeException) { DayAstro(0, null, null) }
        }
    }

    private fun join(ym: YearMonth, astro: List<DayAstro>, occ: Map<LocalDate, List<Occurrence>>): List<DayInfo> =
        astro.mapIndexed { i, a -> val date = ym.atDay(i + 1); DayInfo(date, a.malDay, a.malMonthStart, a.star, occ[date].orEmpty()) }

    fun cachedMonthDays(ym: YearMonth, ev: List<Event>, c: Calc): List<DayInfo>? {
        val astro = synchronized(monthCache) { monthCache[monthKey(ym, c)] } ?: return null
        val occ = cachedYear(ym.year, ev, c) ?: return null
        return join(ym, astro, occ)
    }

    suspend fun monthDays(ym: YearMonth, ev: List<Event>, c: Calc): List<DayInfo> {
        val occ = yearOccurrences(ym.year, ev, c)
        val key = monthKey(ym, c)
        val astro = synchronized(monthCache) { monthCache[key] }
            ?: withContext(Dispatchers.Default) { computeMonth(ym, c) }.also { synchronized(monthCache) { monthCache[key] = it } }
        return join(ym, astro, occ)
    }

    // ---------------------------------------------------------------- edits

    /** A change to the person's photo made in the form, applied when the person is saved. */
    sealed interface PhotoChange {
        data class Set(val file: File) : PhotoChange
        data object Remove : PhotoChange
    }

    fun save(e: Event, photo: PhotoChange? = null, done: (Long) -> Unit = {}) = viewModelScope.launch {
        val now = System.currentTimeMillis()
        val id = if (e.id == 0L) dao.insert(e.copy(createdAt = now, updatedAt = now))
        else { dao.update(e.copy(updatedAt = now)); e.id }
        when (photo) {
            is PhotoChange.Set -> Photos.commit(app, id, photo.file)
            PhotoChange.Remove -> Photos.remove(app, id)
            null -> {}
        }
        ReminderScheduler.schedule(app)
        done(id)
    }

    /** Imported people go by the setting for everyone; scheduling now arms a reminder that is due as soon as tonight. */
    suspend fun addAll(list: List<Event>) {
        dao.insertAll(list)
        ReminderScheduler.schedule(app)
    }

    data class Added(val people: Int, val skipped: Int, val photos: Int)

    /**
     * Brings in the people of a file, leaving out those already in the app. Someone already here still gets the
     * file's photo when they have none: a phone set up from Google's backup has the people but not the photos.
     */
    suspend fun addFromFile(people: List<DataIO.Person>): Added = withContext(Dispatchers.IO) {
        val here = dao.all()
        val known = people.associateWith { p ->
            val n = p.event
            here.filter { e -> e.name.equals(n.name, true) && e.day == n.day && e.month == n.month && e.star == n.star }
                // Someone only in "Recently deleted" here comes back from a file that has them; one deleted there too stays there.
                .let { same -> same.firstOrNull { it.deletedAt == null } ?: same.firstOrNull().takeIf { n.deletedAt != null } }
        }
        val fresh = people.filter { known[it] == null }
        val ids = dao.insertAll(fresh.map { it.event })
        ReminderScheduler.schedule(app)
        val owners = fresh.zip(ids) + people.mapNotNull { p -> known[p]?.takeIf { (it.deletedAt == null) == (p.event.deletedAt == null) }?.let { p to it.id } }
        val photos = owners.count { (p, id) -> id !in Photos.ids.value && p.photoBytes()?.let { Photos.restore(app, id, it) } == true }
        Added(fresh.size, people.size - fresh.size, photos)
    }

    fun delete(id: Long) = viewModelScope.launch { dao.setDeleted(id, System.currentTimeMillis()) }
    fun restore(id: Long) = viewModelScope.launch { dao.setDeleted(id, null); ReminderScheduler.schedule(app) }
    fun deleteForever(id: Long) = viewModelScope.launch { dao.deleteForever(id); prunePhotos() }
    fun emptyTrash() = viewModelScope.launch { dao.emptyTrash(); prunePhotos() }

    private suspend fun prunePhotos() = Photos.prune(app, dao.all().map { it.id }.toSet())

    suspend fun get(id: Long): Event? = dao.get(id)

    fun updateSettings(f: (Settings) -> Settings) {
        app.settings.update(f)
        ReminderScheduler.schedule(app)
    }

    // ---------------------------------------------------------------- app updates (GitHub releases)

    val update = MutableStateFlow<UpdateState>(UpdateState.Idle)
    private var lastCheck = 0L

    /** Called every time the app comes to the foreground; at most once every 15 minutes. */
    fun checkForUpdate(manual: Boolean = false, onResult: (Boolean?) -> Unit = {}) {
        val now = System.currentTimeMillis()
        if (!manual && now - lastCheck < 15 * 60_000L) return
        lastCheck = now
        viewModelScope.launch {
            val rel = Updater.latest()
            when {
                rel == null -> onResult(null)
                Updater.isNewer(rel.version) -> { update.value = UpdateState.Available(rel); onResult(true) }
                else -> onResult(false)
            }
        }
    }

    fun dismissUpdate() { update.value = UpdateState.Idle }

    fun downloadUpdate(ctx: android.content.Context, rel: Updater.Release) {
        viewModelScope.launch {
            update.value = UpdateState.Downloading(rel, 0f)
            val apk = runCatching { Updater.download(ctx, rel) { p -> update.value = UpdateState.Downloading(rel, p) } }.getOrNull()
            update.value = when {
                apk == null -> UpdateState.Failed(rel)
                Updater.canInstall(ctx) -> { Updater.install(ctx, apk); UpdateState.Idle }
                else -> UpdateState.NeedsPermission(rel, apk)
            }
        }
    }

    /** After the user allows installs in Settings and comes back, continue the install. */
    fun resumePendingInstall(ctx: android.content.Context) {
        val s = update.value
        if (s is UpdateState.NeedsPermission && Updater.canInstall(ctx)) {
            update.value = UpdateState.Idle
            Updater.install(ctx, s.apk)
        }
    }

    init {
        viewModelScope.launch {
            Photos.init(app)
            // Items stay in "Recently deleted" for 30 days.
            dao.purgeTrashOlderThan(System.currentTimeMillis() - 30L * 86_400_000L)
            prunePhotos()
        }
    }
}

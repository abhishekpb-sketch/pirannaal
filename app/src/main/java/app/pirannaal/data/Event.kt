package app.pirannaal.data

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

enum class EventKind { BIRTHDAY, ANNIVERSARY, OTHER }

/**
 * A person or occasion. It can be remembered by its English date, by its pirannaal
 * (birth star in a Malayalam month), or both. The year is optional.
 */
@Entity(tableName = "events", indices = [Index("deletedAt")])
data class Event(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val kind: String = EventKind.BIRTHDAY.name,
    /** Custom label for OTHER (e.g. "Housewarming"). */
    val label: String = "",
    val day: Int? = null,
    val month: Int? = null,
    val year: Int? = null,
    /** Remind on the English date every year. */
    val trackDate: Boolean = true,
    /** Birth star 0..26 (0 = Ashwathi). */
    val star: Int? = null,
    /** Malayalam month 0..11 (0 = Chingam). */
    val malMonth: Int? = null,
    /** Remind on the pirannaal every year. */
    val trackPirannaal: Boolean = false,
    val color: Int,
    val notes: String = "",
    val notify: Boolean = true,
    val contactKey: String? = null,
    /** Phone number for WhatsApp / call / message, as typed or picked from contacts. */
    val phone: String? = null,
    /** This person's own reminder times (see [app.pirannaal.domain.Lead]); null = the default from Settings. */
    val reminders: String? = null,
    val deletedAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
) {
    val eventKind: EventKind get() = runCatching { EventKind.valueOf(kind) }.getOrDefault(EventKind.OTHER)
    val hasDate: Boolean get() = day != null && month != null
    val hasPirannaal: Boolean get() = star != null && malMonth != null
    val datesOn: Boolean get() = hasDate && trackDate
    val pirannaalOn: Boolean get() = hasPirannaal && trackPirannaal

    /** The full English date if the year is known. */
    val fullDate: LocalDate?
        get() {
            val d = day ?: return null
            val m = month ?: return null
            val y = year ?: return null
            return runCatching { LocalDate.of(y, m, d) }.getOrNull()
        }

    val initial: String get() = name.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "?"
}

@Dao
interface EventDao {
    @Query("SELECT * FROM events ORDER BY name COLLATE NOCASE")
    fun observeAll(): Flow<List<Event>>

    @Query("SELECT * FROM events WHERE deletedAt IS NULL ORDER BY name COLLATE NOCASE")
    suspend fun active(): List<Event>

    @Query("SELECT * FROM events ORDER BY name COLLATE NOCASE")
    suspend fun all(): List<Event>

    @Query("SELECT * FROM events WHERE id = :id")
    suspend fun get(id: Long): Event?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(e: Event): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(e: List<Event>): List<Long>

    @Update
    suspend fun update(e: Event)

    @Query("UPDATE events SET deletedAt = :at WHERE id = :id")
    suspend fun setDeleted(id: Long, at: Long?)

    @Query("DELETE FROM events WHERE id = :id")
    suspend fun deleteForever(id: Long)

    @Query("DELETE FROM events WHERE deletedAt IS NOT NULL")
    suspend fun emptyTrash()

    @Query("DELETE FROM events WHERE deletedAt IS NOT NULL AND deletedAt < :before")
    suspend fun purgeTrashOlderThan(before: Long)
}

@Database(entities = [Event::class], version = 3, exportSchema = true)
abstract class AppDatabase : RoomDatabase() {
    abstract fun events(): EventDao

    companion object {
        /** v2 adds the phone number. Existing rows keep everything and get no phone. */
        val MIGRATION_1_2 = object : androidx.room.migration.Migration(1, 2) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE events ADD COLUMN phone TEXT")
            }
        }

        /** v3 adds per-person reminder times. Existing rows get null, which means "use the default". */
        val MIGRATION_2_3 = object : androidx.room.migration.Migration(2, 3) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE events ADD COLUMN reminders TEXT")
            }
        }
    }
}

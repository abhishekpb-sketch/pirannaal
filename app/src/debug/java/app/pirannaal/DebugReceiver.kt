package app.pirannaal

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import app.pirannaal.data.Event
import app.pirannaal.data.EventKind
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** Debug builds only. Demo people are tagged contactKey = "demo" so they can be removed exactly. */
class DebugReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        val dao = PirannaalApp.from(context).db.events()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val demo = dao.all().filter { it.contactKey == TAG }
                when (intent.action) {
                    "SEED_DEMO" -> if (demo.isEmpty()) dao.insertAll(
                        listOf(
                            Event(name = "Achan", day = 11, month = 12, year = 1965, star = 19, malMonth = 3, trackPirannaal = true, trackDate = false, color = 0xFF2F5FA7.toInt(), contactKey = TAG),
                            Event(name = "Amma & Achan", kind = EventKind.ANNIVERSARY.name, day = 18, month = 12, year = 1994, color = 0xFFB4381F.toInt(), contactKey = TAG),
                            Event(name = "Ammooma", star = 5, malMonth = 4, trackPirannaal = true, color = 0xFF1F7A5C.toInt(), contactKey = TAG, notes = "Thiruvathira in Dhanu"),
                            Event(name = "Ajmal", day = 2, month = 12, year = 1996, star = 10, malMonth = 3, trackPirannaal = true, color = 0xFFD9822B.toInt(), contactKey = TAG),
                            Event(name = "Meera", day = 22, month = 12, year = 2001, color = 0xFFC2456B.toInt(), contactKey = TAG),
                            Event(name = "Sahil", day = 13, month = 5, year = 1999, star = 9, malMonth = 9, trackPirannaal = true, color = 0xFF8A3E8F.toInt(), contactKey = TAG),
                        )
                    )
                    "REMOVE_DEMO" -> demo.forEach { dao.deleteForever(it.id) }
                    "NAMES" -> {
                        val style = app.pirannaal.data.NameStyle.valueOf(intent.getStringExtra("style") ?: "ENGLISH")
                        PirannaalApp.from(context).settings.update { it.copy(nameStyle = style) }
                    }
                }
                Log.i("PirannaalDebug", "${intent.action} done; demo before=${demo.size}")
            } finally { pending.finish() }
        }
    }
    companion object { const val TAG = "demo" }
}

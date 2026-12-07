package app.pirannaal.io

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.ContactsContract
import android.telephony.TelephonyManager
import android.widget.Toast
import app.pirannaal.R

/** One-tap ways to reach a person: WhatsApp chat, phone call, SMS. No permissions needed. */
object Reach {

    private val callingCodes = mapOf(
        "in" to "91", "ae" to "971", "qa" to "974", "sa" to "966", "om" to "968", "kw" to "965", "bh" to "973",
        "us" to "1", "ca" to "1", "gb" to "44", "au" to "61", "nz" to "64", "sg" to "65", "my" to "60",
        "ie" to "353", "de" to "49", "fr" to "33", "it" to "39", "nl" to "31", "ch" to "41", "se" to "46",
        "lk" to "94", "mv" to "960",
    )

    private fun homeCode(ctx: Context): String {
        val tm = ctx.getSystemService(TelephonyManager::class.java)
        val iso = (tm?.networkCountryIso?.takeIf { it.isNotBlank() } ?: tm?.simCountryIso ?: "in").lowercase()
        return callingCodes[iso] ?: "91"
    }

    /**
     * International digits for WhatsApp (no "+", no spaces). Numbers saved without a country code are
     * assumed to be from the phone's own country (India when unknown).
     */
    fun internationalDigits(ctx: Context, raw: String): String? {
        val t = raw.trim()
        val digits = t.filter { it.isDigit() }
        if (digits.length < 6) return null
        return when {
            t.startsWith("+") -> digits
            digits.startsWith("00") -> digits.drop(2)
            digits.startsWith("0") && digits.length == 11 -> homeCode(ctx) + digits.drop(1)
            digits.length == 10 -> homeCode(ctx) + digits
            else -> digits
        }
    }

    fun whatsAppIntent(ctx: Context, raw: String): Intent? {
        val d = internationalDigits(ctx, raw) ?: return null
        return Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$d")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    fun callIntent(raw: String): Intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + Uri.encode(raw.trim()))).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    fun smsIntent(raw: String): Intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:" + Uri.encode(raw.trim()))).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    fun whatsApp(ctx: Context, raw: String) {
        val i = whatsAppIntent(ctx, raw) ?: run { Toast.makeText(ctx, R.string.bad_number, Toast.LENGTH_SHORT).show(); return }
        // Prefer the WhatsApp app (personal, then business); wa.me opens in the browser otherwise.
        for (pkg in listOf("com.whatsapp", "com.whatsapp.w4b")) {
            try { ctx.startActivity(Intent(i).setPackage(pkg)); return } catch (_: ActivityNotFoundException) { }
        }
        start(ctx, i)
    }

    fun call(ctx: Context, raw: String) = start(ctx, callIntent(raw))
    fun sms(ctx: Context, raw: String) = start(ctx, smsIntent(raw))

    private fun start(ctx: Context, i: Intent) {
        try { ctx.startActivity(i) } catch (_: ActivityNotFoundException) {
            Toast.makeText(ctx, R.string.no_app_for_this, Toast.LENGTH_SHORT).show()
        }
    }

    /** Reads name and number from a row returned by the system contact picker (ACTION_PICK on Phone). */
    fun readPicked(ctx: Context, uri: Uri): Pair<String?, String?> {
        ctx.contentResolver.query(
            uri, arrayOf(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME, ContactsContract.CommonDataKinds.Phone.NUMBER),
            null, null, null,
        )?.use { c -> if (c.moveToFirst()) return Pair(c.getString(0), c.getString(1)) }
        return Pair(null, null)
    }
}

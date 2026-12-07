package app.pirannaal.astro

/** Names used in Kerala. Index 0 of [stars] is Ashwathi; index 0 of [months] is Chingam. */
object Malayalam {

    data class Name(val en: String, val ml: String, val alt: String)

    val stars = listOf(
        Name("Ashwathi", "അശ്വതി", "Ashwini"),
        Name("Bharani", "ഭരണി", "Bharani"),
        Name("Karthika", "കാർത്തിക", "Krittika"),
        Name("Rohini", "രോഹിണി", "Rohini"),
        Name("Makayiram", "മകയിരം", "Mrigashira"),
        Name("Thiruvathira", "തിരുവാതിര", "Ardra"),
        Name("Punartham", "പുണർതം", "Punarvasu"),
        Name("Pooyam", "പൂയം", "Pushya"),
        Name("Ayilyam", "ആയില്യം", "Ashlesha"),
        Name("Makam", "മകം", "Magha"),
        Name("Pooram", "പൂരം", "Purva Phalguni"),
        Name("Uthram", "ഉത്രം", "Uttara Phalguni"),
        Name("Atham", "അത്തം", "Hasta"),
        Name("Chithira", "ചിത്തിര", "Chitra"),
        Name("Chothi", "ചോതി", "Swati"),
        Name("Vishakham", "വിശാഖം", "Vishakha"),
        Name("Anizham", "അനിഴം", "Anuradha"),
        Name("Thrikketta", "തൃക്കേട്ട", "Jyeshtha"),
        Name("Moolam", "മൂലം", "Mula"),
        Name("Pooradam", "പൂരാടം", "Purva Ashadha"),
        Name("Uthradam", "ഉത്രാടം", "Uttara Ashadha"),
        Name("Thiruvonam", "തിരുവോണം", "Shravana"),
        Name("Avittam", "അവിട്ടം", "Dhanishta"),
        Name("Chathayam", "ചതയം", "Shatabhisha"),
        Name("Pooruruttathi", "പൂരുരുട്ടാതി", "Purva Bhadrapada"),
        Name("Uthrattathi", "ഉത്രട്ടാതി", "Uttara Bhadrapada"),
        Name("Revathi", "രേവതി", "Revati"),
    )

    /** Malayalam months starting from Chingam (the Kollam-era new year). */
    val months = listOf(
        Name("Chingam", "ചിങ്ങം", "Simha"),
        Name("Kanni", "കന്നി", "Kanya"),
        Name("Thulam", "തുലാം", "Tula"),
        Name("Vrischikam", "വൃശ്ചികം", "Vrischika"),
        Name("Dhanu", "ധനു", "Dhanu"),
        Name("Makaram", "മകരം", "Makara"),
        Name("Kumbham", "കുംഭം", "Kumbha"),
        Name("Meenam", "മീനം", "Meena"),
        Name("Medam", "മേടം", "Mesha"),
        Name("Edavam", "ഇടവം", "Vrishabha"),
        Name("Mithunam", "മിഥുനം", "Mithuna"),
        Name("Karkidakam", "കർക്കടകം", "Karka"),
    )

    /** Sidereal sign (0 = Mesha) the Sun is in during Malayalam month [month] (0 = Chingam). */
    fun signOfMonth(month: Int) = (month + 4) % 12

    fun monthOfSign(sign: Int) = Math.floorMod(sign - 4, 12)

    fun starName(i: Int, malayalamScript: Boolean) = if (malayalamScript) stars[i].ml else stars[i].en
    fun monthName(i: Int, malayalamScript: Boolean) = if (malayalamScript) months[i].ml else months[i].en
}

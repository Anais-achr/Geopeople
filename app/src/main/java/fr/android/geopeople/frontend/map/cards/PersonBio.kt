package fr.android.geopeople.frontend.map.cards

object PersonBio {
    fun initials(prenom: String?, nom: String?, fullName: String): String? {
        val p = prenom?.trim()?.firstOrNull()?.uppercaseChar()
        val n = nom?.trim()?.firstOrNull()?.uppercaseChar()
        if (p != null && n != null) return "$p$n"
        val parts = fullName.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        if (parts.size >= 2) {
            return "${parts.first().first().uppercaseChar()}${parts.last().first().uppercaseChar()}"
        }
        return null
    }

    fun parseYmd(raw: String?): Triple<Int, Int, Int>? {
        if (raw.isNullOrBlank() || raw.length < 10) return null
        val parts = raw.substring(0, 10).split("-")
        if (parts.size != 3) return null
        return try {
            Triple(parts[0].toInt(), parts[1].toInt(), parts[2].toInt())
        } catch (_: NumberFormatException) {
            null
        }
    }

    fun formatDayMonth(month: Int, day: Int): String {
        val mois = when (month) {
            1 -> "janvier"
            2 -> "février"
            3 -> "mars"
            4 -> "avril"
            5 -> "mai"
            6 -> "juin"
            7 -> "juillet"
            8 -> "août"
            9 -> "septembre"
            10 -> "octobre"
            11 -> "novembre"
            else -> "décembre"
        }
        return "$day $mois"
    }

    fun birthDayLabel(raw: String?): String? =
        parseYmd(raw)?.let { (_, month, day) -> formatDayMonth(month, day) }

    fun birthYear(raw: String?): Int? = parseYmd(raw)?.first

    fun deathDayLabel(raw: String?): String? =
        parseYmd(raw)?.let { (_, month, day) -> formatDayMonth(month, day) }

    fun deathYear(raw: String?): Int? = parseYmd(raw)?.first
}

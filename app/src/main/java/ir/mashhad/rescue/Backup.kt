package ir.mashhad.rescue

import org.json.JSONArray
import org.json.JSONObject

data class Backup(val theme: Int, val profile: Profile, val folders: List<Folder>, val shifts: List<Shift>) {
    fun encode(): String = JSONObject()
        .put("app", APP).put("version", 1).put("theme", theme)
        .put("profile", JSONObject().put("first", profile.first).put("last", profile.last)
            .put("gender", profile.gender).put("code", profile.code).put("base", profile.base))
        .put("folders", JSONArray(folders.map { JSONObject().put("year", it.year).put("month", it.month) }))
        .put("shifts", JSONArray(shifts.map { s ->
            JSONObject().put("id", s.id).put("year", s.year).put("month", s.month).put("day", s.day)
                .put("hours", s.hours).put("duty", s.duty).put("g1", s.g1).put("g2", s.g2)
                .put("r1", s.r1).put("r2", s.r2).put("t1", s.t1).put("gc", s.gc).put("rc", s.rc)
                .put("report", s.report).put("changes", s.changes)
        })).toString(2)

    companion object {
        private const val APP = "ir.mashhad.rescue"
        private fun JSONArray.objects() = (0 until length()).map { getJSONObject(it) }

        /** هر خطا استثنا می‌دهد تا پیش از دست‌زدن به داده‌ها متوقف شود. */
        fun decode(text: String): Backup {
            val o = JSONObject(text)
            require(o.getString("app") == APP && o.getInt("version") == 1)
            val theme = o.getInt("theme").also { require(it in 0..2) }
            val p = o.getJSONObject("profile")
            val profile = Profile(p.getString("first"), p.getString("last"), p.getString("gender"), p.getString("code"), p.getString("base"))
            require(profile.gender in listOf("", "خانم", "آقا"))
            val folders = o.getJSONArray("folders").objects().map {
                val y = it.getInt("year"); val m = it.getInt("month")
                require(y in Jalali.years && m in 1..12)
                folder(y, m)
            }
            val shifts = o.getJSONArray("shifts").objects().map {
                val s = Shift(it.getLong("id"), it.getInt("year"), it.getInt("month"), it.getInt("day"), it.getInt("hours"),
                    duty = it.getInt("duty"), g1 = it.getString("g1"), g2 = it.getString("g2"),
                    r1 = it.getString("r1"), r2 = it.getString("r2"), t1 = it.getString("t1"),
                    gc = it.getInt("gc"), rc = it.getInt("rc"),
                    report = it.getString("report"), changes = it.getString("changes"))
                require(s.id > 0 && Jalali.valid(s.year, s.month, s.day) && s.hours in listOf(8, 16, 24))
                require(s.duty in 0..2 && s.gc in 1..2 && s.rc in 1..2)
                s
            }
            require(shifts.map { it.id }.distinct().size == shifts.size)
            return Backup(theme, profile, folders, shifts)
        }
    }
}

package app.ourdays.data

import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.time.LocalDate
import java.time.LocalTime

/** Aufbau der Sicherungsdatei (ZIP): backup.json plus die Fotos in photos/, slides/ und moments/. */
object Backup {
    const val MIME = "application/zip"
    const val JSON = "backup.json"
    const val PHOTOS = "photos"
    const val SLIDES = "slides"
    const val MOMENTS = "moments"
    val FOLDERS = setOf(PHOTOS, SLIDES, MOMENTS)

    /** Größte erlaubte backup.json, schützt vor kaputten oder untergeschobenen Dateien */
    private const val MAX_JSON_BYTES = 5 * 1024 * 1024

    private val SAFE_NAME = Regex("[A-Za-z0-9_-][A-Za-z0-9._-]{0,127}")

    fun fileName(today: LocalDate) = "our-days-backup-$today.zip"

    /** Nur einfache Dateinamen ohne Ordner oder „..“, damit nichts außerhalb des App-Speichers landet */
    fun isSafeName(name: String) = SAFE_NAME.matches(name) && name != "." && name != ".."

    internal fun readLimited(input: InputStream): ByteArray {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        while (true) {
            val n = input.read(buffer)
            if (n < 0) break
            out.write(buffer, 0, n)
            if (out.size() > MAX_JSON_BYTES) throw IOException("backup.json too large")
        }
        return out.toByteArray()
    }
}

/**
 * Wandelt die Daten in das JSON der Sicherung um und zurück. Fotos stehen darin nur mit
 * Dateinamen, die Pfade im App-Speicher setzt erst die Wiederherstellung.
 */
object BackupCodec {
    private const val APP = "app.ourdays"
    /** 2 = mit Menschen und Beziehungen (Poly-Modus), 1 = nur zwei Namen und ein Datum */
    const val FORMAT = 2

    fun encode(s: LoveSettings): String = JSONObject()
        .put("app", APP)
        .put("format", FORMAT)
        .put("people", JSONArray(PeopleCodec.encodePeople(s.people)))
        .put("relationships", JSONArray(PeopleCodec.encodeRelationships(s.relationships)))
        .put("selected", s.selected)
        .put("widgetRelationship", s.widgetRelationship)
        .put("discreet", s.discreet)
        .put("photo", s.photoPath?.let { File(it).name } ?: JSONObject.NULL)
        .put(
            "photos",
            JSONObject().apply { s.photos.forEach { (id, path) -> put(id, File(path).name) } },
        )
        .put("preset", s.presetIndex)
        .put("focusX", s.focusX.toDouble())
        .put("focusY", s.focusY.toDouble())
        .put("zoom", s.zoom.toDouble())
        .put("notifications", s.notificationsEnabled)
        .put("notifyHour", s.notifyHour)
        .put("notifyMinute", s.notifyMinute)
        .put("remindBefore", s.remindBefore)
        .put("font", s.font)
        .put("homePage", s.homePage)
        .put("updateCheck", s.updateCheck)
        .put("showMoments", s.showMoments)
        .put("showLive", s.showLive)
        .put("showFun", s.showFun)
        .put("showFacts", s.showFacts)
        .put("celebrate", s.celebrate)
        .put("slides", JSONArray().apply { s.slides.forEach { put(File(it).name) } })
        .put(
            "slidesByRelationship",
            JSONObject().apply {
                s.slidesByRelationship.forEach { (id, paths) ->
                    put(id, JSONArray().apply { paths.forEach { put(File(it).name) } })
                }
            },
        )
        .put(
            "moments",
            JSONArray(MomentCodec.encode(s.moments.map { m -> m.copy(photoPaths = m.photoPaths.map { File(it).name }) })),
        )
        .put(
            "lastMet",
            JSONObject().apply { s.lastMet.forEach { (id, day) -> put(id, day) } },
        )
        .put(
            "kisses",
            JSONObject().apply { s.kisses.forEach { (id, count) -> put(id, count) } },
        )
        .put(
            "missLevels",
            JSONObject().apply { s.missLevels.forEach { (id, level) -> put(id, level) } },
        )
        .put("surprises", JSONArray(SurpriseCodec.encode(s.surprises)))
        .toString(2)

    /** Liest eine Sicherung; wirft eine Exception, wenn es keine (passende) Sicherung von Since Us ist. */
    fun decode(json: String): LoveSettings {
        val o = JSONObject(json)
        require(o.optString("app") == APP || o.optString("app") == "app.sinceus") { "not an Our Days backup" }
        require(o.optInt("format", 0) in 1..FORMAT) { "unsupported backup format" }
        val d = LoveSettings()
        val people: List<Person>
        val relationships: List<Relationship>
        if (o.has("people")) {
            people = PeopleCodec.decodePeople(o.optJSONArray("people")?.toString()).orEmpty()
            relationships = PeopleCodec.decodeRelationships(o.optJSONArray("relationships")?.toString()).orEmpty()
        } else {
            // Format 1: ein Paar
            people = listOf(
                Person(PeopleCodec.FIRST_ID, o.optString("name1").trim()),
                Person(PeopleCodec.SECOND_ID, o.optString("name2").trim()),
            )
            relationships = listOf(
                Relationship(
                    PeopleCodec.MAIN_ID,
                    listOf(PeopleCodec.FIRST_ID, PeopleCodec.SECOND_ID),
                    LocalDate.ofEpochDay(o.getLong("startDate")),
                    if (o.isNull("startTime")) null else LocalTime.ofSecondOfDay(o.getLong("startTime")),
                ),
            )
        }
        require(people.size >= 2 && people.all { it.name.isNotEmpty() }) { "names missing" }
        require(relationships.any { r -> r.members.count { id -> people.any { it.id == id } } >= 2 }) { "relationship missing" }
        val (cleanPeople, cleanRelationships) = PeopleCodec.sanitize(people, relationships, LocalDate.now())
        val selected = o.optString("selected")
            .takeIf { id -> id == ALL_RELATIONSHIPS || cleanRelationships.any { it.id == id } }
            ?: cleanRelationships.first().id
        fun fileName(value: String?) = value?.takeIf { Backup.isSafeName(it) }
        val photos = o.optJSONObject("photos")?.let { obj ->
            obj.keys().asSequence().mapNotNull { id ->
                val name = obj.optString(id).takeIf { Backup.isSafeName(it) } ?: return@mapNotNull null
                id to name
            }.toMap()
        }.orEmpty().filterKeys { id -> cleanRelationships.any { it.id == id } }
        val slides = o.optJSONArray("slides")
        val slidesByRelationship = o.optJSONObject("slidesByRelationship")?.let { obj ->
            obj.keys().asSequence().mapNotNull { id ->
                val arr = obj.optJSONArray(id) ?: return@mapNotNull null
                val names = (0 until arr.length()).mapNotNull { fileName(arr.optString(it)) }
                    .distinct().take(MAX_SLIDES)
                id to names
            }.toMap()
        }.orEmpty().filterKeys { id -> cleanRelationships.any { it.id == id } }
            .filterValues { it.isNotEmpty() }
        fun longMap(key: String): Map<String, Long> {
            val obj = o.optJSONObject(key) ?: return emptyMap()
            return obj.keys().asSequence().mapNotNull { id ->
                if (!obj.has(id)) return@mapNotNull null
                id to obj.optLong(id)
            }.toMap()
        }
        fun intMap(key: String): Map<String, Int> {
            val obj = o.optJSONObject(key) ?: return emptyMap()
            return obj.keys().asSequence().mapNotNull { id ->
                if (!obj.has(id)) return@mapNotNull null
                id to obj.optInt(id)
            }.toMap()
        }
        val lastMet = longMap("lastMet")
            .filterKeys { id -> cleanRelationships.any { it.id == id } }
            .filterValues { it in 0..LocalDate.now().toEpochDay() }
        val kisses = intMap("kisses")
            .filterKeys { id -> cleanRelationships.any { it.id == id } }
            .mapValues { (_, v) -> v.coerceAtLeast(0) }
        val missLevels = intMap("missLevels")
            .filterKeys { id -> cleanRelationships.any { it.id == id } }
            .filterValues { it in 1..5 }
        val surprises = SurpriseCodec.decode(o.optJSONArray("surprises")?.toString())
            .filter { s -> cleanRelationships.any { it.id == s.relationshipId } }
        return LoveSettings(
            people = cleanPeople,
            relationships = cleanRelationships,
            selected = selected,
            widgetRelationship = o.optString("widgetRelationship").takeIf { id -> cleanRelationships.any { it.id == id } }.orEmpty(),
            discreet = o.optBoolean("discreet", false),
            photoPath = if (o.isNull("photo")) null else fileName(o.optString("photo")),
            photos = photos,
            presetIndex = o.optInt("preset", d.presetIndex),
            notificationsEnabled = o.optBoolean("notifications", d.notificationsEnabled),
            notifyHour = o.optInt("notifyHour", d.notifyHour).coerceIn(0, 23),
            notifyMinute = o.optInt("notifyMinute", d.notifyMinute).coerceIn(0, 59),
            remindBefore = o.optInt("remindBefore", d.remindBefore).takeIf { it in REMIND_OPTIONS } ?: 0,
            font = o.optString("font", d.font).take(40),
            focusX = o.optDouble("focusX", d.focusX.toDouble()).toFloat().coerceIn(-1f, 1f),
            focusY = o.optDouble("focusY", d.focusY.toDouble()).toFloat().coerceIn(-1f, 1f),
            zoom = o.optDouble("zoom", d.zoom.toDouble()).toFloat().coerceIn(1f, 4f),
            onboardingDone = true,
            homePage = o.optInt("homePage", d.homePage).coerceAtLeast(0),
            updateCheck = o.optBoolean("updateCheck", d.updateCheck),
            moments = MomentCodec.decode(o.optJSONArray("moments")?.toString())
                .map { m -> m.copy(photoPaths = m.photoPaths.mapNotNull { fileName(it) }) }
                .sortedBy { it.date },
            showMoments = o.optBoolean("showMoments", d.showMoments),
            showLive = o.optBoolean("showLive", d.showLive),
            showFun = o.optBoolean("showFun", d.showFun),
            showFacts = o.optBoolean("showFacts", d.showFacts),
            celebrate = o.optBoolean("celebrate", d.celebrate),
            slides = (0 until (slides?.length() ?: 0))
                .mapNotNull { fileName(slides?.optString(it)) }
                .distinct()
                .take(MAX_SLIDES),
            slidesByRelationship = slidesByRelationship,
            lastMet = lastMet,
            kisses = kisses,
            missLevels = missLevels,
            surprises = surprises,
        )
    }
}

/** Diashow je Beziehung als JSON-Text (Beziehungs-ID → Pfade im App-Speicher) */
object SlideMapCodec {
    fun encode(slides: Map<String, List<String>>): String =
        JSONObject().apply {
            slides.forEach { (id, paths) ->
                put(id, JSONArray().apply { paths.forEach { put(it) } })
            }
        }.toString()

    fun decode(json: String?): Map<String, List<String>> {
        if (json.isNullOrBlank()) return emptyMap()
        val obj = runCatching { JSONObject(json) }.getOrNull() ?: return emptyMap()
        return obj.keys().asSequence().mapNotNull { id ->
            val arr = obj.optJSONArray(id) ?: return@mapNotNull null
            val paths = (0 until arr.length()).mapNotNull { arr.optString(it).ifBlank { null } }
            id to paths
        }.toMap()
    }
}

/** Foto je Beziehung als JSON-Text (Beziehungs-ID → Pfad im App-Speicher) */
object PhotoMapCodec {
    fun encode(photos: Map<String, String>): String =
        JSONObject().apply { photos.forEach { (id, path) -> put(id, path) } }.toString()

    fun decode(json: String?): Map<String, String> {
        if (json.isNullOrBlank()) return emptyMap()
        val obj = runCatching { JSONObject(json) }.getOrNull() ?: return emptyMap()
        return obj.keys().asSequence().mapNotNull { id ->
            val path = obj.optString(id).ifBlank { null } ?: return@mapNotNull null
            id to path
        }.toMap()
    }
}

/** Liste von Dateipfaden als JSON-Text, für die Diashow-Fotos */
object PathListCodec {
    fun encode(paths: List<String>): String = JSONArray().apply { paths.forEach { put(it) } }.toString()

    fun decode(json: String?): List<String> {
        if (json.isNullOrBlank()) return emptyList()
        val array = runCatching { JSONArray(json) }.getOrNull() ?: return emptyList()
        return (0 until array.length()).mapNotNull { array.optString(it).ifBlank { null } }
    }
}

/** Tageszahlen (seit 1970) je Beziehung als JSON-Text, für das letzte Treffen */
object LongMapCodec {
    fun encode(map: Map<String, Long>): String =
        JSONObject().apply { map.forEach { (id, value) -> put(id, value) } }.toString()

    fun decode(json: String?): Map<String, Long> {
        if (json.isNullOrBlank()) return emptyMap()
        val obj = runCatching { JSONObject(json) }.getOrNull() ?: return emptyMap()
        return obj.keys().asSequence().mapNotNull { id ->
            if (!obj.has(id)) return@mapNotNull null
            id to obj.optLong(id)
        }.toMap()
    }
}

/** Zähler je Beziehung als JSON-Text, für Küsse und die Vermissen-Stufe */
object IntMapCodec {
    fun encode(map: Map<String, Int>): String =
        JSONObject().apply { map.forEach { (id, value) -> put(id, value) } }.toString()

    fun decode(json: String?): Map<String, Int> {
        if (json.isNullOrBlank()) return emptyMap()
        val obj = runCatching { JSONObject(json) }.getOrNull() ?: return emptyMap()
        return obj.keys().asSequence().mapNotNull { id ->
            if (!obj.has(id)) return@mapNotNull null
            id to obj.optInt(id)
        }.toMap()
    }
}

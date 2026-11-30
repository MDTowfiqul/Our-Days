package app.ourdays.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.first
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject

/**
 * Live-game sync over the Firebase Realtime Database REST API.
 *
 * The web games (docs/games/shared.js) use the Firebase JS SDK; the app has
 * no Firebase SDK dependency (build.gradle.kts is out of scope for this
 * round), so this client speaks the same database over plain HTTPS with the
 * OkHttp dependency the app already has. Protocol and paths are identical
 * to the web pages, so a native phone and a web page in the same room keep
 * working together:
 *
 *   rooms/<code>/players/<uid>   = {"joinedAt": {".sv": "timestamp"}}
 *   rooms/<code>/wyr             = {round, genre, "<round>": {"answers": {<uid>: "a"|"b"}}}
 *   rooms/<code>/quiz            = {round, "<round>": {"answer": Int, "guess": Int}}
 *   rooms/<code>/nhie            = {round, "<round>": {"answers": {<uid>: "have"|"never"}}}
 *   rooms/<code>/tot             = {round, "<round>": {"answers": {<uid>: "a"|"b"}}}
 *   rooms/<code>/tt              = {round, "<round>": {"statements": [..], "lie": Int, "guess": Int}}
 *   rooms/<code>/focus           = {start: server-ms, minutes, dead, deadReason}
 *   rooms/<code>/presence/<uid>  = {"present": true, "lastSeen": server-ms}
 *   rooms/<code>/watch           = {videoId, state, positionSec, updatedAt, by}
 *
 * The RTDB rules require auth (auth != null), so this client signs in
 * anonymously through the Identity Toolkit REST endpoint, exactly like the
 * web's signInAnonymously(). The anonymous UID, ID token and refresh token
 * are stored in the app's DataStore so the same UID — the key under which a
 * phone's answers are stored — survives app restarts, like Firebase Auth's
 * persistence on the web. These are anonymous game tokens, not user
 * credentials, and the Firebase web config below is the same public client
 * config published in docs/games/firebase-config.js.
 *
 * Live updates are polling (GET every [POLL_MS]) instead of the JS SDK's
 * websocket listener: same data, at most ~2 s behind. Presence cannot use
 * onDisconnect over REST, so each phone heartbeats its presence row (with a
 * server timestamp) and a partner counts as gone when its lastSeen is older
 * than [PRESENCE_STALE_MS]; the web pages write a plain `true` there and
 * read it as truthy, so both shapes interoperate.
 */
class GameSync(private val context: Context) {

    private val http = OkHttpClient()

    /** Anonymous Firebase UID for this phone; null until [ensureAuth] runs. */
    var uid: String? = null
        private set

    private var idToken: String? = null
    private var tokenExpiryMs: Long = 0L

    /**
     * Signs in anonymously (or refreshes the stored token). Returns false
     * when there is no network / Firebase refuses, so callers can show an
     * offline error instead of spinning forever.
     */
    suspend fun ensureAuth(): Boolean {
        if (idToken != null && System.currentTimeMillis() < tokenExpiryMs - 60_000) return true
        val prefs = context.dataStore.data.first()
        val storedUid = prefs[KEY_UID]
        val storedToken = prefs[KEY_ID_TOKEN]
        val storedRefresh = prefs[KEY_REFRESH_TOKEN]
        val storedExpiry = prefs[KEY_TOKEN_EXPIRY] ?: 0L
        if (storedUid != null && storedToken != null && storedRefresh != null &&
            System.currentTimeMillis() < storedExpiry - 60_000
        ) {
            uid = storedUid
            idToken = storedToken
            tokenExpiryMs = storedExpiry
            return true
        }
        if (storedRefresh != null) {
            if (refreshToken(storedRefresh)) return true
        }
        return signUpAnonymously()
    }

    private suspend fun signUpAnonymously(): Boolean {
        val body = JSONObject().put("returnSecureToken", true).toString()
            .toRequestBody("application/json".toMediaType())
        val request = Request.Builder()
            .url("$IDENTITY_TOOLKIT_URL/v1/accounts:signUp?key=$FIREBASE_API_KEY")
            .post(body)
            .build()
        val json = runCatching { http.newCall(request).execute().use { it.body?.string() } }
            .getOrNull() ?: return false
        val obj = runCatching { JSONObject(json) }.getOrNull() ?: return false
        val token = obj.optString("idToken").ifBlank { return false }
        val refresh = obj.optString("refreshToken").ifBlank { return false }
        val newUid = obj.optString("localId").ifBlank { return false }
        val expiresIn = obj.optLong("expiresIn", 3600) * 1000L
        return saveAuth(newUid, token, refresh, System.currentTimeMillis() + expiresIn)
    }

    private suspend fun refreshToken(refresh: String): Boolean {
        val body = "grant_type=refresh_token&refresh_token=$refresh"
            .toRequestBody("application/x-www-form-urlencoded".toMediaType())
        val request = Request.Builder()
            .url("$SECURE_TOKEN_URL/v1/token?key=$FIREBASE_API_KEY")
            .post(body)
            .build()
        val json = runCatching { http.newCall(request).execute().use { it.body?.string() } }
            .getOrNull() ?: return false
        val obj = runCatching { JSONObject(json) }.getOrNull() ?: return false
        val token = obj.optString("id_token").ifBlank { return false }
        val newRefresh = obj.optString("refresh_token").ifBlank { return false }
        val newUid = obj.optString("user_id").ifBlank { return false }
        val expiresIn = obj.optLong("expires_in", 3600) * 1000L
        return saveAuth(newUid, token, newRefresh, System.currentTimeMillis() + expiresIn)
    }

    private suspend fun saveAuth(newUid: String, token: String, refresh: String, expiryMs: Long): Boolean {
        uid = newUid
        idToken = token
        tokenExpiryMs = expiryMs
        context.dataStore.edit {
            it[KEY_UID] = newUid
            it[KEY_ID_TOKEN] = token
            it[KEY_REFRESH_TOKEN] = refresh
            it[KEY_TOKEN_EXPIRY] = expiryMs
        }
        return true
    }

    /** GET rooms/<roomCode>/<path>. Returns null when the node does not exist. */
    suspend fun getNode(roomCode: String, path: String): JSONObject? {
        if (!ensureAuth()) return null
        val url = "$DATABASE_URL/rooms/$roomCode/$path.json?auth=$idToken"
        val json = get(url) ?: return null
        if (json == "null") return null
        return runCatching { JSONObject(json) }.getOrNull()
    }

    /** GET a node that holds a single JSON value (string / number / boolean). */
    suspend fun getValue(roomCode: String, path: String): String? {
        if (!ensureAuth()) return null
        val json = get("$DATABASE_URL/rooms/$roomCode/$path.json?auth=$idToken") ?: return null
        if (json == "null") return null
        return json
    }

    /**
     * PUT: replaces the node. [body] is a raw JSON string — a quoted string
     * for a single value ("a"), a number, an object, or "null" (same as
     * [deleteNode]). The special object {".sv": "timestamp"} is resolved by
     * the server to its clock, like the web's serverTimestamp().
     */
    suspend fun putNode(roomCode: String, path: String, body: String): Boolean {
        if (!ensureAuth()) return false
        val request = Request.Builder()
            .url("$DATABASE_URL/rooms/$roomCode/$path.json?auth=$idToken")
            .put(body.toRequestBody("application/json".toMediaType()))
            .build()
        return runCatching {
            http.newCall(request).execute().use { it.isSuccessful }
        }.getOrDefault(false)
    }

    /** PATCH: merges the given object fields into the node (web `update`). */
    suspend fun patchNode(roomCode: String, path: String, fields: JSONObject): Boolean {
        if (!ensureAuth()) return false
        val request = Request.Builder()
            .url("$DATABASE_URL/rooms/$roomCode/$path.json?auth=$idToken")
            .patch(fields.toString().toRequestBody("application/json".toMediaType()))
            .build()
        return runCatching {
            http.newCall(request).execute().use { it.isSuccessful }
        }.getOrDefault(false)
    }

    /** DELETE: removes the node (web `set(ref, null)`). */
    suspend fun deleteNode(roomCode: String, path: String): Boolean {
        if (!ensureAuth()) return false
        val request = Request.Builder()
            .url("$DATABASE_URL/rooms/$roomCode/$path.json?auth=$idToken")
            .delete()
            .build()
        return runCatching {
            http.newCall(request).execute().use { it.isSuccessful }
        }.getOrDefault(false)
    }

    /**
     * Joins the room as a player (web shared.js joinRoom). Returns "joined"
     * or "full" (two players already, and this UID is not one of them).
     */
    suspend fun joinRoom(roomCode: String): String {
        val me = uid ?: return "full"
        val players = getNode(roomCode, "players") ?: JSONObject()
        if (players.has(me)) return "joined"
        if (players.length() >= 2) return "full"
        val body = JSONObject().put(
            "joinedAt",
            JSONObject().put(".sv", "timestamp"),
        ).toString()
        putNode(roomCode, "players/$me", body)
        return "joined"
    }

    /** Sorted player UIDs in the room (web: Object.keys(players).sort()). */
    suspend fun players(roomCode: String): List<String> {
        val node = getNode(roomCode, "players") ?: return emptyList()
        val list = mutableListOf<String>()
        val keys = node.keys()
        while (keys.hasNext()) list.add(keys.next())
        return list.sorted()
    }

    /**
     * RTDB server-time offset in ms (web .info/serverTimeOffset): server ms
     * minus local ms, so focus/watch timers use the server clock, not the
     * phone clock. 0 when unreachable.
     */
    suspend fun serverOffsetMs(): Long {
        if (!ensureAuth()) return 0L
        val json = get("$DATABASE_URL/.info/serverTimeOffset.json?auth=$idToken") ?: return 0L
        return json.trim().toLongOrNull() ?: 0L
    }

    private fun get(url: String): String? {
        val request = Request.Builder().url(url).get().build()
        return runCatching {
            http.newCall(request).execute().use { response ->
                if (!response.isSuccessful) null else response.body?.string()
            }
        }.getOrNull()
    }

    companion object {
        /** Public client config — same values as docs/games/firebase-config.js. */
        const val FIREBASE_API_KEY = "AIzaSyCjQur9RjL9S3qrxYQ0M_3KIexGl-SMrNk"
        const val DATABASE_URL =
            "https://our-days-767b2-default-rtdb.asia-southeast1.firebasedatabase.app"
        private const val IDENTITY_TOOLKIT_URL = "https://identitytoolkit.googleapis.com"
        private const val SECURE_TOKEN_URL = "https://securetoken.googleapis.com"

        /** Poll interval for room nodes (the web SDK pushes live; REST polls). */
        const val POLL_MS = 2000L

        /** A partner whose presence heartbeat is older than this counts as gone. */
        const val PRESENCE_STALE_MS = 30_000L

        private val KEY_UID = stringPreferencesKey("game_firebase_uid")
        private val KEY_ID_TOKEN = stringPreferencesKey("game_firebase_id_token")
        private val KEY_REFRESH_TOKEN = stringPreferencesKey("game_firebase_refresh_token")
        private val KEY_TOKEN_EXPIRY = longPreferencesKey("game_firebase_token_expiry")
    }
}

/** Server time from the offset: the web's serverNow() (Date.now() + offset). */
fun serverNowMs(offsetMs: Long): Long = System.currentTimeMillis() + offsetMs

/** JSONObject helpers: the web reads missing values as null, never crashes. */
fun JSONObject.optStringOrNull(key: String): String? =
    if (isNull(key)) null else optString(key).takeIf { it.isNotEmpty() }

fun JSONObject.optLongOrNull(key: String): Long? =
    if (isNull(key)) null else optLong(key)

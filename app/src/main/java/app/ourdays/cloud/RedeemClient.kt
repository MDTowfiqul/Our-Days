package app.ourdays.cloud

import app.ourdays.data.RedeemCode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject

/**
 * Redeem codes without the Firebase Android SDK (the app has none, and there is
 * no google-services.json to add): plain RTDB REST calls over the existing
 * [cloudHttp] client, plus one anonymous sign-in through the Identity Toolkit
 * REST endpoint, because the database rules require `auth != null`.
 *
 * The claim is atomic in the REST sense: the code node is read together with
 * its ETag (`X-Firebase-ETag: true`), then the whole node is written back with
 * `usedCount + 1` under `if-match: <etag>`. If another device claimed a use in
 * between, the server answers 412 and the read is retried (up to 3 times).
 * The RTDB rules must additionally enforce `usedCount` growing by exactly 1
 * and staying within `maxUses` — see the rules change in the polish report.
 *
 * The API key below is the public web client key from
 * docs/games/firebase-config.js (same key the games already ship) — a client
 * identifier, not a secret. No code is ever baked into the app.
 */
object RedeemClient {
    private const val API_KEY = "AIzaSyCjQur9RjL9S3qrxYQ0M_3KIexGl-SMrNk"
    private const val DATABASE_URL =
        "https://our-days-767b2-default-rtdb.asia-southeast1.firebasedatabase.app"
    private const val MAX_ATTEMPTS = 3
    private val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()

    private enum class ClaimResult { OK, CONFLICT, FAILED }

    /** What a redeem attempt ended with — the app shows a different message per case. */
    sealed interface RedeemResult {
        /** One use claimed; [code] is the stored node (carries durationDays) */
        data class Success(val code: RedeemCode) : RedeemResult

        /** The code exists but every use is spent */
        object AlreadyUsed : RedeemResult

        /** No such code, or expired */
        object Invalid : RedeemResult

        /** Network / sign-in / claim failure — retryable */
        object Failed : RedeemResult
    }

    /** Claims one use of the code. The result tells the UI which message to show. */
    suspend fun redeem(rawCode: String): RedeemResult = withContext(Dispatchers.IO) {
        val code = RedeemCode.normalize(rawCode)
        if (code.isEmpty()) return@withContext RedeemResult.Invalid
        val token = signInAnonymously() ?: return@withContext RedeemResult.Failed
        repeat(MAX_ATTEMPTS) {
            val (stored, etag) = fetchCode(code, token) ?: return@withContext RedeemResult.Invalid
            if (stored.usedCount >= stored.maxUses) return@withContext RedeemResult.AlreadyUsed
            if (!stored.isUsable()) return@withContext RedeemResult.Invalid
            when (claim(code, token, etag, stored)) {
                ClaimResult.OK -> return@withContext RedeemResult.Success(stored)
                ClaimResult.CONFLICT -> Unit // re-read and retry with the fresh count
                ClaimResult.FAILED -> return@withContext RedeemResult.Failed
            }
        }
        RedeemResult.Failed
    }

    /** Anonymous sign-in; needs the Anonymous provider enabled in the Firebase console. */
    private fun signInAnonymously(): String? {
        val body = """{"returnSecureToken":true}""".toRequestBody(JSON_MEDIA)
        val request = Request.Builder()
            .url("https://identitytoolkit.googleapis.com/v1/accounts:signUp?key=$API_KEY")
            .post(body)
            .build()
        return runCatching {
            cloudHttp.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) return null
                JSONObject(resp.body!!.string()).optString("idToken").takeIf { it.isNotBlank() }
            }
        }.getOrNull()
    }

    /** The stored code plus the ETag of its node; null on any failure (incl. missing code). */
    private fun fetchCode(code: String, token: String): Pair<RedeemCode, String>? {
        val request = Request.Builder()
            .url("$DATABASE_URL/redeemCodes/$code.json?auth=$token")
            .header("X-Firebase-ETag", "true")
            .get()
            .build()
        return runCatching {
            cloudHttp.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val stored = RedeemCode.parse(resp.body!!.string()) ?: return null
                val etag = resp.header("ETag") ?: return null
                stored to etag
            }
        }.getOrNull()
    }

    /** Whole-node write with the ETag from the read: 412 = someone else claimed first. */
    private fun claim(code: String, token: String, etag: String, stored: RedeemCode): ClaimResult {
        val updated = JSONObject()
            .put("maxUses", stored.maxUses)
            .put("usedCount", stored.usedCount + 1)
        stored.expiresAtMillis?.let { updated.put("expiresAtMillis", it) }
        stored.note?.let { updated.put("note", it) }
        stored.durationDays?.let { updated.put("durationDays", it) }
        val request = Request.Builder()
            .url("$DATABASE_URL/redeemCodes/$code.json?auth=$token")
            .header("if-match", etag)
            .put(updated.toString().toRequestBody(JSON_MEDIA))
            .build()
        return runCatching {
            cloudHttp.newCall(request).execute().use { resp ->
                when (resp.code) {
                    200 -> ClaimResult.OK
                    412 -> ClaimResult.CONFLICT
                    else -> ClaimResult.FAILED
                }
            }
        }.getOrDefault(ClaimResult.FAILED)
    }
}

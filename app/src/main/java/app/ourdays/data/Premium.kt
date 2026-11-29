package app.ourdays.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import ourdays.app.BuildConfig

private val PREMIUM_REDEEMED = booleanPreferencesKey("premium_redeemed")

/**
 * Premium: one flag for everything. Redeem codes set it now; Play purchases
 * will set the same flag later. Nothing is sold in this round — codes are the
 * only unlock. All premium gates check this one flag (plus [isPremiumAvailable]
 * for whether the build has Premium at all).
 */
object Premium {
    /** Free users can add this many people (own + 2 others) */
    const val FREE_MAX_PEOPLE = 3

    /** Free users can add this many relationships */
    const val FREE_MAX_RELATIONSHIPS = 2

    /**
     * True when this build has Premium at all: Play builds always, debug builds
     * for testing, GitHub/F-Droid release builds never (no premium UI there).
     */
    fun isPremiumAvailable(): Boolean = BuildConfig.HAS_PREMIUM || BuildConfig.DEBUG

    /** Flow of the redeemed flag from the existing `love` DataStore */
    fun isPremiumFlow(context: Context): Flow<Boolean> =
        context.dataStore.data.map { it[PREMIUM_REDEEMED] ?: false }

    /** Set by a successful redeem (and later by a Play purchase) */
    suspend fun setRedeemed(context: Context, redeemed: Boolean = true) {
        context.dataStore.edit { it[PREMIUM_REDEEMED] = redeemed }
    }

    /** Only the ADD flow is gated; existing data keeps working untouched */
    fun canAddPerson(count: Int, premium: Boolean): Boolean = premium || count < FREE_MAX_PEOPLE

    /** Only the ADD flow is gated; existing data keeps working untouched */
    fun canAddRelationship(count: Int, premium: Boolean): Boolean = premium || count < FREE_MAX_RELATIONSHIPS
}

/**
 * A redeem code as stored in Firebase RTDB under `redeemCodes/{CODE}`:
 * `{maxUses, usedCount, expiresAtMillis?, note?}`. Codes are never baked into
 * the app — they live only in the database.
 */
data class RedeemCode(
    val maxUses: Int,
    val usedCount: Int,
    val expiresAtMillis: Long? = null,
    val note: String? = null,
) {
    companion object {
        /** Codes are typed by hand: upper-case ASCII letters and digits, no spaces or dashes */
        fun normalize(raw: String): String =
            raw.uppercase().filter { it in 'A'..'Z' || it in '0'..'9' }

        /**
         * Hand-rolled for this one flat object: org.json.JSONObject is an
         * Android framework stub in local unit tests, so parsing must stay
         * pure Kotlin. null when the node does not exist ("null" body) or is
         * unreadable.
         */
        fun parse(json: String?): RedeemCode? {
            if (json.isNullOrBlank() || json.trim() == "null") return null
            val maxUses = intField(json, "maxUses") ?: return null
            val usedCount = intField(json, "usedCount") ?: 0
            if (maxUses < 1 || usedCount < 0) return null
            return RedeemCode(
                maxUses = maxUses,
                usedCount = usedCount,
                expiresAtMillis = longField(json, "expiresAtMillis"),
                note = stringField(json, "note")?.takeIf { it.isNotBlank() },
            )
        }

        private fun intField(json: String, name: String): Int? =
            longField(json, name)?.takeIf { it in Int.MIN_VALUE..Int.MAX_VALUE }?.toInt()

        private fun longField(json: String, name: String): Long? =
            Regex(""""$name"\s*:\s*(-?\d+)""").find(json)?.groupValues?.get(1)?.toLongOrNull()

        private fun stringField(json: String, name: String): String? {
            val raw = Regex(""""$name"\s*:\s*"((?:[^"\\]|\\.)*)"""")
                .find(json)?.groupValues?.get(1) ?: return null
            return raw.replace("\\\"", "\"").replace("\\\\", "\\")
        }
    }

    /** Exists, not expired, and has uses left */
    fun isUsable(nowMillis: Long = System.currentTimeMillis()): Boolean =
        (expiresAtMillis == null || nowMillis < expiresAtMillis) && usedCount < maxUses
}

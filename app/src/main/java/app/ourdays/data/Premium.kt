package app.ourdays.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import ourdays.app.BuildConfig
import java.time.LocalDate

/** One-time Play Billing product for premium. Never a subscription. */
const val PREMIUM_PRODUCT_ID = "premium_lifetime"

private val PREMIUM_REDEEMED = booleanPreferencesKey("premium_redeemed")
private val PREMIUM_ENTITLEMENT = stringPreferencesKey("premium_entitlement")
/** Epoch millis when time-limited premium ends; absent = lifetime */
private val PREMIUM_UNTIL = longPreferencesKey("premium_until_millis")

/** Proof that premium was unlocked. It lives on the device (never in a backup). */
data class PremiumEntitlement(
    /** Play order ID, or "code:<payload>" for a manual unlock code */
    val orderId: String,
    val purchasedAt: Long,
    /** "play" or "code" */
    val source: String,
)

object PremiumEntitlementCodec {
    fun encode(e: PremiumEntitlement): String =
        """{"order":"${e.orderId.replace("\\", "\\\\").replace("\"", "\\\"")}","at":${e.purchasedAt},"src":"${e.source}"}"""

    /**
     * Null for missing or unreadable data. Hand-rolled like [RedeemCode.parse]:
     * org.json.JSONObject is an Android framework stub in local unit tests.
     */
    fun decode(json: String?): PremiumEntitlement? {
        if (json.isNullOrBlank()) return null
        val order = Regex(""""order"\s*:\s*"((?:[^"\\]|\\.)*)"""")
            .find(json)?.groupValues?.get(1)
            ?.replace("\\\"", "\"")?.replace("\\\\", "\\")
            ?.takeIf { it.isNotBlank() } ?: return null
        val at = Regex(""""at"\s*:\s*(-?\d+)""").find(json)
            ?.groupValues?.get(1)?.toLongOrNull() ?: 0L
        val src = Regex(""""src"\s*:\s*"((?:[^"\\]|\\.)*)"""")
            .find(json)?.groupValues?.get(1)?.takeIf { it.isNotBlank() } ?: "play"
        return PremiumEntitlement(order, at, src)
    }
}

/** A Fun feature that is free once a day for free users (Nov 29 model). */
enum class FunFeature(val key: String) {
    MISS("miss"),
    LOVE("love"),
    DATE("date"),
    TRIP("trip"),
}

private fun funUseKey(feature: FunFeature) =
    stringPreferencesKey("fun_last_used_${feature.key}")

/**
 * Premium: one flag for everything. Redeem codes set it, and Play purchases
 * set the same flag (plus the entitlement proof). All premium gates check
 * this one flag (plus [isPremiumAvailable] for whether the build has
 * Premium at all).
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

    /** Pure expiry check: lifetime when until is null, expired once now passes it */
    fun isPremiumActive(redeemed: Boolean, untilMillis: Long?, nowMillis: Long = System.currentTimeMillis()): Boolean =
        redeemed && (untilMillis == null || nowMillis < untilMillis)

    /** Flow of the redeemed flag from the existing `love` DataStore, expiry-aware */
    fun isPremiumFlow(context: Context): Flow<Boolean> =
        context.dataStore.data.map { prefs ->
            isPremiumActive(prefs[PREMIUM_REDEEMED] ?: false, prefs[PREMIUM_UNTIL])
        }

    /** When time-limited premium ends, null when lifetime / not premium */
    fun premiumUntilFlow(context: Context): Flow<Long?> =
        context.dataStore.data.map { it[PREMIUM_UNTIL] }

    /**
     * Set by a successful redeem (and later by a Play purchase). [untilMillis]
     * is the epoch millis when time-limited premium ends; null means lifetime
     * and clears any previous expiry.
     *
     * Lifetime guard: a time-limited code never overwrites a stored lifetime
     * entitlement (redeemed with no expiry). Such a redeem is ignored and
     * this returns false, so the caller can tell the user they already have
     * lifetime. A lifetime redeem (null) and a redeem while time-limited or
     * not premium always apply and return true.
     */
    suspend fun setRedeemed(context: Context, untilMillis: Long? = null): Boolean {
        var applied = true
        context.dataStore.edit { prefs ->
            val hasLifetime = (prefs[PREMIUM_REDEEMED] ?: false) && prefs[PREMIUM_UNTIL] == null
            if (untilMillis != null && hasLifetime) {
                // Lifetime already stored: ignore the time-limited code.
                applied = false
            } else {
                prefs[PREMIUM_REDEEMED] = true
                if (untilMillis == null) prefs.remove(PREMIUM_UNTIL) else prefs[PREMIUM_UNTIL] = untilMillis
            }
        }
        return applied
    }

    /** The stored purchase/code proof, if any */
    fun entitlementFlow(context: Context): Flow<PremiumEntitlement?> =
        context.dataStore.data.map { PremiumEntitlementCodec.decode(it[PREMIUM_ENTITLEMENT]) }

    /** Store the proof alongside the flag (called after a purchase or a redeem) */
    suspend fun setEntitlement(context: Context, entitlement: PremiumEntitlement) {
        context.dataStore.edit { it[PREMIUM_ENTITLEMENT] = PremiumEntitlementCodec.encode(entitlement) }
    }

    /** Today's date as yyyy-MM-dd (device local date) */
    fun todayString(): String = LocalDate.now().toString()

    /** Free users get each Fun feature once a day; premium is unlimited */
    fun funDailyAllowed(lastUsedDay: String?, today: String, premium: Boolean): Boolean =
        premium || lastUsedDay != today

    /** Last day a Fun feature was used, null when never */
    fun funLastUsedFlow(context: Context, feature: FunFeature): Flow<String?> =
        context.dataStore.data.map { it[funUseKey(feature)] }

    /** All features' last-used days at once (for the shared Fun gate) */
    fun funAllLastUsedFlow(context: Context): Flow<Map<FunFeature, String?>> =
        context.dataStore.data.map { prefs ->
            FunFeature.entries.associateWith { prefs[funUseKey(it)] }
        }

    /** Record that a Fun feature was used today */
    suspend fun recordFunUse(context: Context, feature: FunFeature, today: String = todayString()) {
        context.dataStore.edit { it[funUseKey(feature)] = today }
    }

    /** Only the ADD flow is gated; existing data keeps working untouched */
    fun canAddPerson(count: Int, premium: Boolean): Boolean = premium || count < FREE_MAX_PEOPLE

    /** Only the ADD flow is gated; existing data keeps working untouched */
    fun canAddRelationship(count: Int, premium: Boolean): Boolean = premium || count < FREE_MAX_RELATIONSHIPS
}

/**
 * A redeem code as stored in Firebase RTDB under `redeemCodes/{CODE}`:
 * `{maxUses, usedCount, expiresAtMillis?, note?, durationDays?}`. Codes are
 * never baked into the app — they live only in the database.
 * [durationDays]: days of premium the code grants; null = lifetime.
 */
data class RedeemCode(
    val maxUses: Int,
    val usedCount: Int,
    val expiresAtMillis: Long? = null,
    val note: String? = null,
    val durationDays: Int? = null,
) {
    companion object {
        /** Codes are typed by hand: upper-case ASCII letters and digits, no spaces.
                 * Dashes are kept: one-time codes are issued as OUR-XXXX-XXXX and the
         * database key carries the dashes, so stripping them looks up a node
         * that does not exist. */
        fun normalize(raw: String): String =
        
            raw.uppercase().filter { it in 'A'..'Z' || it in '0'..'9' || it == '-' }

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
                durationDays = intField(json, "durationDays")?.takeIf { it > 0 },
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

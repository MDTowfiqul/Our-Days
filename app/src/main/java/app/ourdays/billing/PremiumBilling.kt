package app.ourdays.billing

import android.app.Activity
import android.content.Context
import app.ourdays.data.Premium
import app.ourdays.data.PremiumEntitlement

/**
 * Buying premium. Only the Play flavor has a real implementation
 * ([PlayPremiumBilling]); the other flavors return [NoPremiumBilling]
 * through their own [PremiumBillingProvider], so no Play Billing code is
 * ever compiled into the GitHub or F-Droid builds.
 */
interface PremiumBilling {
    /** Premium already owned on this device, null = none. */
    suspend fun queryOwned(): PremiumEntitlement?

    /**
     * Starts the purchase flow. Returns the entitlement, null when the user
     * cancels. Throws on errors (e.g. product missing in Play Console).
     */
    suspend fun launchPurchase(activity: Activity): PremiumEntitlement?
}

/** Flavor without Play Billing: no purchase possible, code unlock only. */
object NoPremiumBilling : PremiumBilling {
    override suspend fun queryOwned(): PremiumEntitlement? = null

    override suspend fun launchPurchase(activity: Activity): PremiumEntitlement? =
        throw java.io.IOException("Play Billing is not available in this flavor")
}

/** Outcome of one buy attempt, for the UI to react to. */
enum class BuyResult { SUCCESS, CANCELLED, ERROR }

/**
 * One buy, end to end: purchase flow, then the same flag + entitlement proof
 * the redeem codes set. CANCELLED when the user backs out of the Play sheet;
 * ERROR when the flow itself fails (no connection, product missing in
 * Play Console, …). Used by the Settings buy button and the Fun upsell.
 */
suspend fun unlockPremium(context: Context, activity: Activity): BuyResult {
    val entitlement = try {
        PremiumBillingProvider.create(context).launchPurchase(activity)
    } catch (e: Exception) {
        return BuyResult.ERROR
    } ?: return BuyResult.CANCELLED
    Premium.setRedeemed(context)
    Premium.setEntitlement(context, entitlement)
    return BuyResult.SUCCESS
}

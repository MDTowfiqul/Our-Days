package app.ourdays.ui

import android.app.Activity
import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.ourdays.billing.BuyResult
import app.ourdays.billing.unlockPremium
import app.ourdays.data.FunFeature
import app.ourdays.data.Premium
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import ourdays.app.BuildConfig
import ourdays.app.R

/**
 * The once-a-day free gate for Fun features (Nov 29 model): each feature is
 * free once a day, unlimited with Premium. Shared by FunTab (Miss You /
 * Send love) and FunScreen (plan a date / trip). A use is recorded when the
 * kiss / date plan / surprise is actually SENT ([markSent]), not when the
 * flow opens — opening and cancelling must not burn the free day.
 */
class FunGateState(
    private val context: Context,
    private val scope: CoroutineScope,
    val isPremium: Boolean,
    private val lastUsed: Map<FunFeature, String?>,
) {
    var upsellFeature by mutableStateOf<FunFeature?>(null)
        private set

    /**
     * Opens the flow when the free daily use is still available (or the user
     * is premium); otherwise shows the upsell. Records nothing — the use is
     * only spent when the feature is sent, via [markSent].
     */
    fun tryOpen(feature: FunFeature, onOpen: () -> Unit) {
        if (Premium.funDailyAllowed(lastUsed[feature], Premium.todayString(), isPremium)) {
            onOpen()
        } else {
            upsellFeature = feature
        }
    }

    /** Record the free daily use: call this when the kiss / plan / surprise is actually sent. */
    fun markSent(feature: FunFeature) {
        scope.launch { Premium.recordFunUse(context, feature) }
    }

    fun dismissUpsell() {
        upsellFeature = null
    }

    fun bought(feature: FunFeature, onOpen: () -> Unit) {
        scope.launch { Premium.recordFunUse(context, feature) }
        upsellFeature = null
        onOpen()
    }
}

@Composable
fun rememberFunGate(): FunGateState {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isPremium by Premium.isPremiumFlow(context).collectAsState(initial = false)
    val lastUsed by Premium.funAllLastUsedFlow(context).collectAsState(initial = emptyMap())
    return remember(context, scope, isPremium, lastUsed) {
        FunGateState(context, scope, isPremium, lastUsed)
    }
}

/** Premium upsell shown when a free user has already used a feature today. */
@Composable
fun FunUpsellDialog(gate: FunGateState, onOpenFeature: (FunFeature) -> Unit) {
    val feature = gate.upsellFeature ?: return
    val context = LocalContext.current
    val activity = context as? Activity
    val scope = rememberCoroutineScope()
    var buyBusy by remember { mutableStateOf(false) }
    var buyFailed by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = { gate.dismissUpsell() },
        icon = { Icon(Icons.Rounded.CardGiftcard, null) },
        title = { Text(stringResource(R.string.premium_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.premium_upsell_fun))
                if (buyFailed) {
                    Text(
                        stringResource(R.string.premium_buy_error),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            // Buying exists only in the Play flavor; other builds just dismiss.
            if (BuildConfig.HAS_PREMIUM) {
                TextButton(
                    onClick = {
                        val act = activity ?: return@TextButton
                        buyBusy = true
                        buyFailed = false
                        scope.launch {
                            when (unlockPremium(context, act)) {
                                BuyResult.SUCCESS -> gate.bought(feature) { onOpenFeature(feature) }
                                BuyResult.ERROR -> buyFailed = true
                                BuyResult.CANCELLED -> Unit
                            }
                            buyBusy = false
                        }
                    },
                    enabled = !buyBusy && activity != null,
                ) { Text(stringResource(R.string.premium_buy_button)) }
            }
        },
        dismissButton = {
            TextButton(onClick = { gate.dismissUpsell() }) {
                Text(stringResource(R.string.cancel))
            }
        },
    )
}

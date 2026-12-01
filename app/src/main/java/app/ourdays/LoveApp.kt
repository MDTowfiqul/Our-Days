package app.ourdays

import android.app.Application
import app.ourdays.billing.PremiumBillingProvider
import app.ourdays.data.LoveRepository
import app.ourdays.data.Premium
import app.ourdays.notify.DailyScheduler
import app.ourdays.notify.Notifier
import app.ourdays.update.UpdateChecker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class LoveApp : Application() {
    override fun attachBaseContext(base: android.content.Context) {
        super.attachBaseContext(AppLanguage.wrap(base))
    }

    override fun onCreate() {
        super.onCreate()
        Notifier.createChannel(this)
        CoroutineScope(SupervisorJob() + Dispatchers.Default).launch {
            DailyScheduler.schedule(this@LoveApp, LoveRepository(this@LoveApp).current())
            runCatching { UpdateChecker.checkIfDue(this@LoveApp) }
            // Premium restore: a Play purchase survives reinstalls, the
            // DataStore flag does not — re-check ownership every start.
            // NoPremiumBilling (GitHub/F-Droid) returns null immediately.
            runCatching {
                val owned = PremiumBillingProvider.create(this@LoveApp).queryOwned()
                if (owned != null) {
                    Premium.setRedeemed(this@LoveApp)
                    Premium.setEntitlement(this@LoveApp, owned)
                }
            }
        }
    }
}

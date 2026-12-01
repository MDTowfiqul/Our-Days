package app.ourdays.billing

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertNull
import org.junit.Test

class BillingTest {
    @Test
    fun noBillingHasNothingOwned() = runBlocking {
        assertNull(NoPremiumBilling.queryOwned())
    }
}

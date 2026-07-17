package kz.dosym.ui.premium

import android.app.Activity
import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.android.billingclient.api.ProductDetails
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kz.dosym.billing.BillingManager
import kz.dosym.data.DosymRepository

class PremiumViewModel(
    private val repo: DosymRepository,
    appContext: Context,
) : ViewModel() {

    private val billing = BillingManager(appContext) { isPremium ->
        viewModelScope.launch { repo.setPlan(if (isPremium) "premium" else "free") }
    }

    val plan: StateFlow<String> =
        repo.plan.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "free")

    val products: StateFlow<List<ProductDetails>> = billing.products

    init {
        billing.start()
    }

    fun purchase(activity: Activity, product: ProductDetails) {
        val offerToken = product.subscriptionOfferDetails?.firstOrNull()?.offerToken ?: return
        billing.launchPurchase(activity, product, offerToken)
    }

    fun restore() = billing.refreshPurchases()

    override fun onCleared() {
        billing.release()
        super.onCleared()
    }
}

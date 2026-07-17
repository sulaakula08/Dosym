package kz.dosym.ui.premium

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.android.billingclient.api.ProductDetails
import kz.dosym.R
import kz.dosym.ui.dosymViewModel

@Composable
fun PaywallScreen() {
    val appContext = LocalContext.current.applicationContext
    val vm: PremiumViewModel = dosymViewModel { PremiumViewModel(it, appContext) }
    val plan by vm.plan.collectAsStateWithLifecycle()
    val products by vm.products.collectAsStateWithLifecycle()
    val activity = LocalContext.current.findActivity()

    val features = listOf(
        R.string.premium_feature_unlimited,
        R.string.premium_feature_scans,
        R.string.premium_feature_letters,
        R.string.premium_feature_gmail,
        R.string.premium_feature_wakeword,
        R.string.premium_feature_pro,
    )

    Column(
        Modifier.fillMaxSize().padding(20.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(stringResource(R.string.premium_title), style = MaterialTheme.typography.headlineMedium)
        Text(stringResource(R.string.premium_subtitle), color = MaterialTheme.colorScheme.onSurfaceVariant)

        Spacer(Modifier.height(4.dp))
        features.forEach { res ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Check, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                Spacer(Modifier.size(10.dp))
                Text(stringResource(res))
            }
        }

        Spacer(Modifier.height(8.dp))

        if (plan == "premium") {
            Text(stringResource(R.string.premium_active), color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleMedium)
        } else if (products.isEmpty()) {
            Text(stringResource(R.string.premium_unavailable), color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            products.forEach { product ->
                Button(
                    onClick = { activity?.let { vm.purchase(it, product) } },
                    enabled = activity != null,
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(purchaseLabel(product)) }
            }
        }

        OutlinedButton(onClick = { vm.restore() }, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.premium_restore))
        }
    }
}

/** Builds a "Name — price" label from the first base-plan offer's phase. */
private fun purchaseLabel(product: ProductDetails): String {
    val price = product.subscriptionOfferDetails
        ?.firstOrNull()
        ?.pricingPhases
        ?.pricingPhaseList
        ?.firstOrNull()
        ?.formattedPrice
    return if (price != null) "${product.name} — $price" else product.name
}

private fun Context.findActivity(): Activity? {
    var ctx: Context? = this
    while (ctx is ContextWrapper) {
        if (ctx is Activity) return ctx
        ctx = ctx.baseContext
    }
    return null
}

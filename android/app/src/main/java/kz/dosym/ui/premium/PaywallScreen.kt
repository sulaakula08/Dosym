package kz.dosym.ui.premium

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.android.billingclient.api.ProductDetails
import kz.dosym.R
import kz.dosym.ui.components.DosymMark
import kz.dosym.ui.components.ScreenBody
import kz.dosym.ui.components.ScreenScaffold
import kz.dosym.ui.theme.Radius
import kz.dosym.ui.theme.Space

@Composable
fun PaywallScreen(navController: NavHostController) {
    val appContext = LocalContext.current.applicationContext
    val vm: PremiumViewModel = dosymViewModelPremium(appContext)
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

    ScreenScaffold(
        title = stringResource(R.string.premium_title),
        onBack = { navController.popBackStack() },
    ) {
        Column(Modifier.verticalScroll(rememberScrollState())) {
            ScreenBody(spacing = Space.lg) {
                // The pitch leads, not the feature list — a paywall has to argue
                // for itself before it asks for money.
                Column(
                    Modifier.fillMaxWidth().padding(vertical = Space.sm),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    DosymMark(size = 56.dp)
                    Spacer(Modifier.height(Space.md))
                    Text(
                        stringResource(R.string.premium_headline),
                        style = MaterialTheme.typography.headlineSmall,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(Space.xs))
                    Text(
                        stringResource(R.string.premium_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }

                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(Radius.sheet))
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(Space.lg),
                    verticalArrangement = Arrangement.spacedBy(Space.md),
                ) {
                    features.forEach { res ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Filled.Check,
                                null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(17.dp),
                            )
                            Spacer(Modifier.size(Space.md))
                            Text(stringResource(res), style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }

                when {
                    plan == "premium" -> ActiveBadge()

                    products.isEmpty() -> Column {
                        Text(
                            stringResource(R.string.premium_unavailable),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    else -> products.forEach { product ->
                        Button(
                            onClick = { activity?.let { vm.purchase(it, product) } },
                            enabled = activity != null,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(Radius.control),
                        ) { Text(purchaseLabel(product)) }
                    }
                }

                TextButton(onClick = { vm.restore() }, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        stringResource(R.string.premium_restore),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Spacer(Modifier.height(Space.xl))
            }
        }
    }
}

@Composable
private fun ActiveBadge() {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Radius.block))
            .background(MaterialTheme.colorScheme.primaryContainer)
            .padding(Space.lg),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(
            Icons.Filled.Check,
            null,
            tint = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.size(Space.sm))
        Text(
            stringResource(R.string.premium_active),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
        )
    }
}

/** "Name — price" from the first base-plan offer's phase. */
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

/** PremiumViewModel needs a Context, which the shared helper doesn't pass. */
@Composable
private fun dosymViewModelPremium(appContext: Context): PremiumViewModel =
    kz.dosym.ui.dosymViewModel { PremiumViewModel(it, appContext) }

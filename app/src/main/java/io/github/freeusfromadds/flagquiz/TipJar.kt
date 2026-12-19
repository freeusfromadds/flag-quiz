package io.github.freeusfromadds.flagquiz

import android.app.Activity
import android.content.Context
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.ConsumeParams
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams

/**
 * The tip product IDs. Create in-app products with exactly these IDs in the
 * Google Play Console (Monetize > Products > In-app products) and set their
 * prices there. See the README.
 */
val TIP_PRODUCT_IDS = listOf("tip_small", "tip_medium", "tip_large")

data class TipOption(val id: String, val label: String, val price: String, internal val details: ProductDetails)

sealed interface TipState {
    data object Loading : TipState

    /** Google Play billing isn't usable here, e.g. no Play Store or not installed from Play. */
    data class Unavailable(val reason: String) : TipState

    data class Ready(val options: List<TipOption>) : TipState
}

/**
 * Tips as consumable Google Play in-app products. A tip unlocks nothing: once
 * Play confirms the payment, the purchase is consumed straight away so the
 * same tip can be given again. Nothing is stored and nothing is sent anywhere
 * except through Google Play itself.
 */
class TipJar(
    context: Context,
    private val onState: (TipState) -> Unit,
    /** Called once a tip has gone through and been consumed. */
    private val onThanks: () -> Unit,
    /** Called when a payment is pending (e.g. paying with cash at a shop). */
    private val onPending: () -> Unit,
) {
    private val client: BillingClient = BillingClient.newBuilder(context.applicationContext)
        .setListener { result, purchases ->
            if (result.responseCode == BillingClient.BillingResponseCode.OK) purchases?.forEach(::handle)
        }
        .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
        .enableAutoServiceReconnection()
        .build()

    private var started = false

    fun start() {
        if (started) return
        started = true
        onState(TipState.Loading)
        client.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(result: BillingResult) {
                if (result.responseCode != BillingClient.BillingResponseCode.OK) {
                    onState(TipState.Unavailable(UNAVAILABLE))
                    return
                }
                finishOldPurchases()
                loadProducts()
            }

            override fun onBillingServiceDisconnected() {
                // enableAutoServiceReconnection() reconnects on the next call.
            }
        })
    }

    fun tip(activity: Activity, option: TipOption) {
        val params = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(
                listOf(BillingFlowParams.ProductDetailsParams.newBuilder().setProductDetails(option.details).build()),
            )
            .build()
        client.launchBillingFlow(activity, params)
    }

    fun close() {
        if (started) client.endConnection()
    }

    private fun loadProducts() {
        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(
                TIP_PRODUCT_IDS.map {
                    QueryProductDetailsParams.Product.newBuilder()
                        .setProductId(it)
                        .setProductType(BillingClient.ProductType.INAPP)
                        .build()
                },
            )
            .build()
        client.queryProductDetailsAsync(params) { result, productResult ->
            val details = productResult.productDetailsList
            if (result.responseCode != BillingClient.BillingResponseCode.OK || details.isEmpty()) {
                onState(TipState.Unavailable(NOT_SET_UP))
                return@queryProductDetailsAsync
            }
            val options = details
                .mapNotNull { d ->
                    val price = d.oneTimePurchaseOfferDetails ?: return@mapNotNull null
                    TipOption(d.productId, d.name, price.formattedPrice, d) to price.priceAmountMicros
                }
                .sortedBy { it.second }
                .map { it.first }
            onState(if (options.isEmpty()) TipState.Unavailable(NOT_SET_UP) else TipState.Ready(options))
        }
    }

    /** Consumes tips that were paid while the app was closed (or were pending). */
    private fun finishOldPurchases() {
        val params = QueryPurchasesParams.newBuilder().setProductType(BillingClient.ProductType.INAPP).build()
        client.queryPurchasesAsync(params) { result, purchases ->
            if (result.responseCode == BillingClient.BillingResponseCode.OK) purchases.forEach(::handle)
        }
    }

    private fun handle(purchase: Purchase) {
        when (purchase.purchaseState) {
            Purchase.PurchaseState.PURCHASED -> {
                // Consuming also acknowledges the purchase, so Play won't refund it after 3 days.
                val params = ConsumeParams.newBuilder().setPurchaseToken(purchase.purchaseToken).build()
                client.consumeAsync(params) { result, _ ->
                    if (result.responseCode == BillingClient.BillingResponseCode.OK) onThanks()
                }
            }
            Purchase.PurchaseState.PENDING -> onPending()
            else -> Unit
        }
    }

    private companion object {
        const val UNAVAILABLE = "Tips work when the app is installed from Google Play."
        const val NOT_SET_UP = "Tips aren't available yet. They work once the app is on Google Play."
    }
}

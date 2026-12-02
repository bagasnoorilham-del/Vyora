package com.vyora.editor.engine.billing

import android.app.Activity
import android.content.Context
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class EntitlementState(
    val isPro: Boolean = false,
    val isBillingConnected: Boolean = false,
    val availableProducts: List<ProductDetails> = emptyList(),
    val statusMessage: String = "Menghubungkan ke Google Play Billing..."
)

class EntitlementManager(context: Context) : PurchasesUpdatedListener {

    companion object {
        const val PRODUCT_PRO_MONTHLY = "vyora_pro_monthly"
        const val PRODUCT_PRO_YEARLY = "vyora_pro_yearly"
    }

    private val _state = MutableStateFlow(EntitlementState())
    val state: StateFlow<EntitlementState> = _state.asStateFlow()

    private val billingClient: BillingClient = BillingClient.newBuilder(context.applicationContext)
        .setListener(this)
        .enablePendingPurchases(
            com.android.billingclient.api.PendingPurchasesParams.newBuilder()
                .enableOneTimeProducts()
                .enablePrepaidPlans()
                .build()
        )
        .build()

    fun connect() {
        if (billingClient.isReady) {
            refreshEntitlements()
            return
        }
        billingClient.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(result: BillingResult) {
                if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                    _state.value = _state.value.copy(
                        isBillingConnected = true,
                        statusMessage = "Terhubung ke Google Play Billing."
                    )
                    refreshEntitlements()
                } else {
                    _state.value = _state.value.copy(
                        isBillingConnected = false,
                        statusMessage = "Google Play Billing belum aktif (${result.debugMessage.ifBlank { "perlu konfigurasi Play Console" }})."
                    )
                }
            }

            override fun onBillingServiceDisconnected() {
                _state.value = _state.value.copy(
                    isBillingConnected = false,
                    statusMessage = "Koneksi Google Play Billing terputus."
                )
            }
        })
    }

    fun refreshEntitlements() {
        if (!billingClient.isReady) return

        // Query active subscriptions
        val purchaseParams = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.SUBS)
            .build()
        billingClient.queryPurchasesAsync(purchaseParams) { result, purchases ->
            if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                val activePro = purchases.any {
                    it.purchaseState == Purchase.PurchaseState.PURCHASED &&
                        (it.products.contains(PRODUCT_PRO_MONTHLY) || it.products.contains(PRODUCT_PRO_YEARLY))
                }
                purchases.filter { !it.isAcknowledged && it.purchaseState == Purchase.PurchaseState.PURCHASED }
                    .forEach { acknowledge(it) }
                _state.value = _state.value.copy(isPro = activePro)
            }
        }

        // Query product catalog from Play Console
        val productList = listOf(PRODUCT_PRO_MONTHLY, PRODUCT_PRO_YEARLY).map { id ->
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(id)
                .setProductType(BillingClient.ProductType.SUBS)
                .build()
        }
        val detailsParams = QueryProductDetailsParams.newBuilder()
            .setProductList(productList)
            .build()
        billingClient.queryProductDetailsAsync(detailsParams) { result, detailsList ->
            if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                _state.value = _state.value.copy(
                    availableProducts = detailsList,
                    statusMessage = if (detailsList.isEmpty()) {
                        "Produk VYORA Pro belum dipublikasikan di Google Play Console."
                    } else {
                        "Paket VYORA Pro siap melalui Google Play."
                    }
                )
            }
        }
    }

    fun launchSubscriptionFlow(activity: Activity, productDetails: ProductDetails) {
        val offerToken = productDetails.subscriptionOfferDetails?.firstOrNull()?.offerToken ?: return
        val productParams = BillingFlowParams.ProductDetailsParams.newBuilder()
            .setProductDetails(productDetails)
            .setOfferToken(offerToken)
            .build()
        val flowParams = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(listOf(productParams))
            .build()
        billingClient.launchBillingFlow(activity, flowParams)
    }

    override fun onPurchasesUpdated(result: BillingResult, purchases: MutableList<Purchase>?) {
        if (result.responseCode == BillingClient.BillingResponseCode.OK && purchases != null) {
            for (purchase in purchases) {
                if (purchase.purchaseState == Purchase.PurchaseState.PURCHASED) {
                    acknowledge(purchase)
                    _state.value = _state.value.copy(
                        isPro = true,
                        statusMessage = "VYORA Pro aktif."
                    )
                }
            }
        } else if (result.responseCode == BillingClient.BillingResponseCode.USER_CANCELED) {
            _state.value = _state.value.copy(statusMessage = "Pembelian dibatalkan.")
        }
    }

    private fun acknowledge(purchase: Purchase) {
        val params = AcknowledgePurchaseParams.newBuilder()
            .setPurchaseToken(purchase.purchaseToken)
            .build()
        billingClient.acknowledgePurchase(params) { }
    }

    fun endConnection() {
        if (billingClient.isReady) {
            billingClient.endConnection()
        }
    }
}

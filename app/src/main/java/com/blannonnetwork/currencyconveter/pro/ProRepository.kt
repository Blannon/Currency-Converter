package com.blannonnetwork.currencyconveter.pro

import android.app.Activity
import android.content.Context
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Pro status and purchases through Google Play Billing. Play keeps the purchases, so there is no
 * server and no account. The last known status is cached so Pro works offline.
 */
class ProRepository(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _isPro = MutableStateFlow(prefs.getBoolean(KEY_IS_PRO, false))
    val isPro: StateFlow<Boolean> = _isPro.asStateFlow()

    private val _plans = MutableStateFlow<List<PlanOption>>(emptyList())
    val plans: StateFlow<List<PlanOption>> = _plans.asStateFlow()

    private var subscriptionDetails: ProductDetails? = null
    private var lifetimeDetails: ProductDetails? = null

    /** Purchases seen in this session, per product type, so one query can't hide the other's. */
    private val owned = mutableMapOf<String, Set<String>>()

    private val client: BillingClient =
        BillingClient
            .newBuilder(context.applicationContext)
            .setListener { result, purchases ->
                if (result.responseCode == BillingClient.BillingResponseCode.OK && purchases != null) {
                    onPurchases(purchases, merge = true)
                }
            }.enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
            .enableAutoServiceReconnection()
            .build()

    /** Connects to Play and loads plans and purchases. Safe to call more than once. */
    fun refresh() {
        if (client.isReady) {
            loadProducts()
            loadPurchases()
            return
        }
        client.startConnection(
            object : BillingClientStateListener {
                override fun onBillingSetupFinished(result: BillingResult) {
                    if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                        loadProducts()
                        loadPurchases()
                    }
                }

                override fun onBillingServiceDisconnected() = Unit
            },
        )
    }

    /** Opens Google Play's purchase sheet. Returns false when the plan isn't loaded yet. */
    fun buy(
        activity: Activity,
        plan: PlanOption,
    ): Boolean {
        val details = (if (plan.kind == PlanKind.LIFETIME) lifetimeDetails else subscriptionDetails) ?: return false
        val product =
            BillingFlowParams.ProductDetailsParams
                .newBuilder()
                .setProductDetails(details)
                .apply { plan.offerToken?.let { setOfferToken(it) } }
                .build()
        val params = BillingFlowParams.newBuilder().setProductDetailsParamsList(listOf(product)).build()
        return client.launchBillingFlow(activity, params).responseCode == BillingClient.BillingResponseCode.OK
    }

    private fun loadProducts() {
        query(ProProducts.SUBSCRIPTION, BillingClient.ProductType.SUBS) { details ->
            subscriptionDetails = details
            publishPlans()
        }
        query(ProProducts.LIFETIME, BillingClient.ProductType.INAPP) { details ->
            lifetimeDetails = details
            publishPlans()
        }
    }

    private fun query(
        productId: String,
        type: String,
        onResult: (ProductDetails?) -> Unit,
    ) {
        val product = QueryProductDetailsParams.Product.newBuilder().setProductId(productId).setProductType(type).build()
        val params = QueryProductDetailsParams.newBuilder().setProductList(listOf(product)).build()
        client.queryProductDetailsAsync(params) { result, details ->
            if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                onResult(details.productDetailsList.firstOrNull())
            }
        }
    }

    private fun publishPlans() {
        val offers =
            subscriptionDetails?.subscriptionOfferDetails.orEmpty().map { offer ->
                SubscriptionOffer(
                    basePlanId = offer.basePlanId,
                    offerId = offer.offerId,
                    offerToken = offer.offerToken,
                    phases =
                        offer.pricingPhases.pricingPhaseList.map {
                            PricePhase(it.priceAmountMicros, it.formattedPrice, it.billingPeriod)
                        },
                )
            }
        val lifetime =
            lifetimeDetails?.oneTimePurchaseOfferDetails?.let {
                PlanOption(PlanKind.LIFETIME, it.formattedPrice, trialDays = 0, offerToken = null)
            }
        _plans.value = PlanPicker.subscriptionPlans(offers) + listOfNotNull(lifetime)
    }

    private fun loadPurchases() {
        listOf(BillingClient.ProductType.SUBS, BillingClient.ProductType.INAPP).forEach { type ->
            val params = QueryPurchasesParams.newBuilder().setProductType(type).build()
            client.queryPurchasesAsync(params) { result, purchases ->
                if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                    owned[type] = paidProducts(purchases)
                    onPurchases(purchases, merge = false)
                }
            }
        }
    }

    @Synchronized
    private fun onPurchases(
        purchases: List<Purchase>,
        merge: Boolean,
    ) {
        purchases
            .filter { it.purchaseState == Purchase.PurchaseState.PURCHASED && !it.isAcknowledged }
            .forEach { acknowledge(it) }
        if (merge) owned[NEW_PURCHASES] = owned[NEW_PURCHASES].orEmpty() + paidProducts(purchases)
        // Only trust a "not Pro" answer once both product types have been checked.
        val bothChecked = owned.containsKey(BillingClient.ProductType.SUBS) && owned.containsKey(BillingClient.ProductType.INAPP)
        val pro = PlanPicker.ownsPro(owned.values.flatten())
        if (pro || bothChecked) setPro(pro)
    }

    private fun paidProducts(purchases: List<Purchase>) = purchases.filter { it.purchaseState == Purchase.PurchaseState.PURCHASED }.flatMap { it.products }.toSet()

    private fun acknowledge(purchase: Purchase) {
        // Play refunds purchases that aren't acknowledged within 3 days.
        val params = AcknowledgePurchaseParams.newBuilder().setPurchaseToken(purchase.purchaseToken).build()
        client.acknowledgePurchase(params) { }
    }

    private fun setPro(value: Boolean) {
        _isPro.value = value
        prefs.edit().putBoolean(KEY_IS_PRO, value).apply()
    }

    companion object {
        private const val PREFS_NAME = "pro"
        private const val KEY_IS_PRO = "is_pro"
        private const val NEW_PURCHASES = "new"
    }
}

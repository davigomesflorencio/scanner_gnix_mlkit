package com.davi.dev.scannermlkit.data.repository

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
import com.android.billingclient.api.acknowledgePurchase
import com.android.billingclient.api.queryProductDetails
import com.android.billingclient.api.queryPurchasesAsync
import com.davi.dev.scannermlkit.domain.repository.BillingEvent
import com.davi.dev.scannermlkit.domain.repository.BillingRepository
import com.davi.dev.scannermlkit.domain.repository.Plan
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

/** Product and base plan ids registered in the Play Console. */
const val PREMIUM_PRODUCT_ID = "1premium_monthly"
const val PREMIUM_BASE_PLAN_ID = "monthly"

internal fun Purchase.isPremiumProduct() = PREMIUM_PRODUCT_ID in products

/** A pending payment does not give access yet. */
internal fun hasActivePremium(purchases: List<Purchase>) = purchases.any { it.isPremiumProduct() && it.purchaseState == Purchase.PurchaseState.PURCHASED }

/** Play refunds a purchase that is not acknowledged within 3 days. */
internal fun toAcknowledge(purchases: List<Purchase>) = purchases.filter { it.isPremiumProduct() && it.purchaseState == Purchase.PurchaseState.PURCHASED && !it.isAcknowledged }

/**
 * shortcut: Premium is whatever Play reports on this device, with no server check, so a tampered app can fake it.
 * Add the Edge Function verification (plan step 4) before a public release.
 */
class PlayBillingRepository(
    context: Context,
) : BillingRepository {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    private val premium = MutableStateFlow(false)
    override val isPremium = premium.asStateFlow()

    private val billingEvents = MutableSharedFlow<BillingEvent>(extraBufferCapacity = 4)
    override val events = billingEvents.asSharedFlow()

    private val client =
        BillingClient
            .newBuilder(context.applicationContext)
            .setListener(::onPurchasesUpdated)
            .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
            .enableAutoServiceReconnection()
            .build()

    private val connecting = Mutex()

    // One at a time: a second startConnection while the first is still connecting fails, and Home and the paywall ask together.
    private suspend fun connect(): Boolean = connecting.withLock {
        client.isReady ||
            withTimeoutOrNull(TIMEOUT_MS) {
                suspendCancellableCoroutine { continuation ->
                    client.startConnection(
                        object : BillingClientStateListener {
                            override fun onBillingSetupFinished(result: BillingResult) {
                                // called again on automatic reconnections
                                if (continuation.isActive) continuation.resume(result.responseCode == BillingClient.BillingResponseCode.OK)
                            }

                            override fun onBillingServiceDisconnected() = Unit
                        },
                    )
                }
            } == true
    }

    override suspend fun refresh(): Boolean {
        if (!connect()) return premium.value
        val response =
            client.queryPurchasesAsync(
                QueryPurchasesParams.newBuilder().setProductType(BillingClient.ProductType.SUBS).build(),
            )
        if (response.billingResult.responseCode != BillingClient.BillingResponseCode.OK) return premium.value
        apply(response.purchasesList)
        premium.value = hasActivePremium(response.purchasesList)
        return premium.value
    }

    private suspend fun apply(purchases: List<Purchase>) {
        toAcknowledge(purchases).forEach {
            // a failure here is retried on the next refresh
            client.acknowledgePurchase(AcknowledgePurchaseParams.newBuilder().setPurchaseToken(it.purchaseToken).build())
        }
    }

    private suspend fun productDetails(): ProductDetails? {
        if (!connect()) return null
        val product =
            QueryProductDetailsParams.Product
                .newBuilder()
                .setProductId(PREMIUM_PRODUCT_ID)
                .setProductType(BillingClient.ProductType.SUBS)
                .build()
        return client
            .queryProductDetails(QueryProductDetailsParams.newBuilder().setProductList(listOf(product)).build())
            .productDetailsList
            ?.firstOrNull()
    }

    private fun ProductDetails.monthlyOffer() = chooseOffer(
        subscriptionOfferDetails
            .orEmpty()
            .filter { it.basePlanId == PREMIUM_BASE_PLAN_ID }
            .map { offer ->
                Offer(
                    offer.offerToken,
                    offer.offerId,
                    offer.pricingPhases.pricingPhaseList.map { Phase(it.priceAmountMicros, it.formattedPrice, it.billingPeriod) },
                )
            },
    )

    override suspend fun plan(): Plan? = productDetails()?.monthlyOffer()?.toPlan()

    override suspend fun purchase(
        activity: Activity,
        userId: String,
    ): Boolean {
        val details = productDetails() ?: return false
        val offer = details.monthlyOffer() ?: return false
        val params =
            BillingFlowParams
                .newBuilder()
                .setProductDetailsParamsList(
                    listOf(
                        BillingFlowParams.ProductDetailsParams
                            .newBuilder()
                            .setProductDetails(details)
                            .setOfferToken(offer.token)
                            .build(),
                    ),
                )
                // links the purchase to the app account; it is a random id, not personal data
                .setObfuscatedAccountId(userId)
                .build()
        val result = client.launchBillingFlow(activity, params)
        if (result.responseCode == BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED) return refresh()
        return result.responseCode == BillingClient.BillingResponseCode.OK
    }

    private fun onPurchasesUpdated(
        result: BillingResult,
        purchases: List<Purchase>?,
    ) {
        scope.launch {
            when (result.responseCode) {
                BillingClient.BillingResponseCode.OK -> {
                    val list = purchases.orEmpty()
                    apply(list)
                    if (hasActivePremium(list)) {
                        premium.value = true
                        billingEvents.emit(BillingEvent.PURCHASED)
                    } else if (list.any { it.purchaseState == Purchase.PurchaseState.PENDING }) {
                        billingEvents.emit(BillingEvent.PENDING)
                    }
                }

                BillingClient.BillingResponseCode.USER_CANCELED -> Unit

                BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> refresh()

                else -> billingEvents.emit(BillingEvent.ERROR)
            }
        }
    }

    companion object {
        private const val TIMEOUT_MS = 5_000L

        @Volatile private var instance: BillingRepository? = null

        fun default(context: Context): BillingRepository = instance ?: synchronized(this) {
            instance ?: PlayBillingRepository(context).also { instance = it }
        }
    }
}

package com.segugio.spike.billing

import android.app.Activity
import android.content.Context
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.segugio.spike.common.SecureLog

/**
 * Gestisce la connessione a Google Play Billing per "Segugio Plus":
 * un unico acquisto singolo (non un abbonamento), che sblocca le funzioni
 * di comodità (promemoria automatici, widget, notifica di stato, diario
 * illimitato) - mai i controlli di sicurezza, che restano gratis per
 * sempre.
 *
 * IMPORTANTE - da fare prima che questo funzioni davvero: il prodotto
 * "segugio_plus" deve essere creato manualmente nella Play Console
 * (Monetizzazione → Prodotti in-app), come "prodotto gestito" (una
 * tantum, non abbonamento). Il codice qui presuppone che esista già con
 * questo identificativo esatto.
 */
object BillingHelper {
    const val PLUS_PRODUCT_ID = "segugio_plus"

    private var billingClient: BillingClient? = null
    private val entitlementListeners = mutableListOf<(Boolean) -> Unit>()

    private val purchasesUpdatedListener = PurchasesUpdatedListener { billingResult, purchases ->
        if (billingResult.responseCode == BillingClient.BillingResponseCode.OK && purchases != null) {
            for (purchase in purchases) {
                handlePurchase(purchase)
            }
        } else if (billingResult.responseCode == BillingClient.BillingResponseCode.USER_CANCELED) {
            SecureLog.d("SegugioBilling", "Acquisto annullato dall'utente")
        } else {
            SecureLog.d("SegugioBilling", "Acquisto non completato: ${billingResult.debugMessage}")
        }
    }

    private lateinit var appContext: Context

    fun initialize(context: Context) {
        appContext = context.applicationContext
        if (billingClient?.isReady == true) return

        billingClient = BillingClient.newBuilder(appContext)
            .setListener(purchasesUpdatedListener)
            .enablePendingPurchases(
                PendingPurchasesParams.newBuilder().enableOneTimeProducts().build()
            )
            .build()

        billingClient?.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(billingResult: BillingResult) {
                if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                    refreshEntitlement { }
                }
            }

            override fun onBillingServiceDisconnected() {
                // Si riconnette da sola al prossimo tentativo di refreshEntitlement/acquisto.
            }
        })
    }

    /** Stato in cache, veloce e sincrono: usalo per decidere cosa mostrare nella UI. */
    fun isPlusUnlocked(context: Context): Boolean = PlusEntitlementStore.isUnlocked(context)

    /**
     * Chiede a Google Play quali acquisti risultano attivi per questo utente
     * su questo prodotto, e aggiorna la cache locale di conseguenza. Utile
     * anche come "Ripristina acquisti" se l'utente ha reinstallato l'app.
     */
    fun refreshEntitlement(onResult: (Boolean) -> Unit) {
        val client = billingClient
        if (client == null || !client.isReady) {
            onResult(PlusEntitlementStore.isUnlocked(appContext))
            return
        }

        val params = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.INAPP)
            .build()

        client.queryPurchasesAsync(params) { billingResult, purchases ->
            if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                val unlocked = purchases.any {
                    it.products.contains(PLUS_PRODUCT_ID) &&
                        it.purchaseState == Purchase.PurchaseState.PURCHASED
                }
                PlusEntitlementStore.setUnlocked(appContext, unlocked)
                purchases.forEach { if (unlocked) handlePurchase(it) }
                onResult(unlocked)
            } else {
                onResult(PlusEntitlementStore.isUnlocked(appContext))
            }
        }
    }

    /** Avvia il flusso di acquisto vero e proprio: mostra il foglio nativo di Google Play. */
    fun launchPurchaseFlow(activity: Activity, onError: (String) -> Unit) {
        val client = billingClient
        if (client == null || !client.isReady) {
            onError("Connessione a Google Play non pronta: riprova tra un momento.")
            return
        }

        val productList = listOf(
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(PLUS_PRODUCT_ID)
                .setProductType(BillingClient.ProductType.INAPP)
                .build()
        )
        val queryParams = QueryProductDetailsParams.newBuilder()
            .setProductList(productList)
            .build()

        client.queryProductDetailsAsync(queryParams) { billingResult, result ->
            // Dalla Billing Library 8.0.0 questo callback restituisce un
            // QueryProductDetailsResult: i prodotti trovati sono in
            // result.productDetailsList (quelli non trovati, con il motivo,
            // sono in result.unfetchedProductList - non ci serve qui).
            val productDetails = result.productDetailsList.firstOrNull()
            if (billingResult.responseCode != BillingClient.BillingResponseCode.OK || productDetails == null) {
                onError("Prodotto non trovato su Google Play (${billingResult.debugMessage}).")
                return@queryProductDetailsAsync
            }

            val productDetailsParams = BillingFlowParams.ProductDetailsParams.newBuilder()
                .setProductDetails(productDetails)
                .build()
            val billingFlowParams = BillingFlowParams.newBuilder()
                .setProductDetailsParamsList(listOf(productDetailsParams))
                .build()

            client.launchBillingFlow(activity, billingFlowParams)
        }
    }

    private fun handlePurchase(purchase: Purchase) {
        if (purchase.purchaseState != Purchase.PurchaseState.PURCHASED) return

        PlusEntitlementStore.setUnlocked(appContext, true)
        entitlementListeners.forEach { it(true) }

        if (!purchase.isAcknowledged) {
            val client = billingClient ?: return
            val ackParams = AcknowledgePurchaseParams.newBuilder()
                .setPurchaseToken(purchase.purchaseToken)
                .build()
            client.acknowledgePurchase(ackParams) { }
        }
    }

    /** Per far reagire una schermata aperta nel momento stesso in cui l'acquisto va a buon fine. */
    fun addEntitlementListener(listener: (Boolean) -> Unit) {
        entitlementListeners.add(listener)
    }

    fun removeEntitlementListener(listener: (Boolean) -> Unit) {
        entitlementListeners.remove(listener)
    }
}

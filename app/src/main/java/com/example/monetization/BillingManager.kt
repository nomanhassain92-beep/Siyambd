package com.example.monetization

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
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.android.billingclient.api.acknowledgePurchase
import com.android.billingclient.api.queryPurchasesAsync
import com.example.data.WorkspaceRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class BillingUiState(
  val isConnected: Boolean = false,
  val isPurchasing: Boolean = false,
  val formattedPrice: String? = null,
  val productTitle: String = "Remove Ads Forever",
  val statusMessage: String? = null,
)

class BillingManager(context: Context) : PurchasesUpdatedListener {

  companion object {
    const val PRODUCT_ID_REMOVE_ADS = "remove_ads_pro"
    const val PURCHASE_OPTION_ID_REMOVE_ADS = "buy-remove-ads-pro"
  }

  private val appContext = context.applicationContext
  private val repository = WorkspaceRepository(appContext)
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

  private val _billingState = MutableStateFlow(BillingUiState())
  val billingState: StateFlow<BillingUiState> = _billingState.asStateFlow()

  private var removeAdsProductDetails: ProductDetails? = null

  private val pendingPurchasesParams =
    PendingPurchasesParams.newBuilder().enableOneTimeProducts().build()

  private val billingClient: BillingClient =
    BillingClient.newBuilder(appContext)
      .setListener(this)
      .enablePendingPurchases(pendingPurchasesParams)
      .build()

  fun startConnection() {
    if (billingClient.isReady) {
      queryProductDetails()
      scope.launch { queryAndProcessExistingPurchases() }
      return
    }
    billingClient.startConnection(
      object : BillingClientStateListener {
        override fun onBillingSetupFinished(billingResult: BillingResult) {
          if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
            _billingState.update { it.copy(isConnected = true) }
            queryProductDetails()
            scope.launch { queryAndProcessExistingPurchases() }
          } else {
            _billingState.update {
              it.copy(isConnected = false)
            }
          }
        }

        override fun onBillingServiceDisconnected() {
          _billingState.update { it.copy(isConnected = false) }
        }
      }
    )
  }

  private fun queryProductDetails() {
    val productList =
      listOf(
        QueryProductDetailsParams.Product.newBuilder()
          .setProductId(PRODUCT_ID_REMOVE_ADS)
          .setProductType(BillingClient.ProductType.INAPP)
          .build()
      )
    val params = QueryProductDetailsParams.newBuilder().setProductList(productList).build()

    billingClient.queryProductDetailsAsync(params) { billingResult, queryResult ->
      if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
        val details = queryResult.productDetailsList.firstOrNull { it.productId == PRODUCT_ID_REMOVE_ADS }
        removeAdsProductDetails = details
        if (details != null) {
          val offerDetails = resolveOfferDetails(details)
          _billingState.update {
            it.copy(
              formattedPrice = offerDetails?.formattedPrice,
              productTitle = details.name.ifBlank { "Remove Ads Forever" },
            )
          }
        }
      }
    }
  }

  private fun resolveOfferDetails(
    details: ProductDetails
  ): ProductDetails.OneTimePurchaseOfferDetails? {
    val offerList = details.oneTimePurchaseOfferDetailsList
    return offerList?.firstOrNull { it.purchaseOptionId == PURCHASE_OPTION_ID_REMOVE_ADS }
      ?: offerList?.firstOrNull()
      ?: details.oneTimePurchaseOfferDetails
  }

  suspend fun queryAndProcessExistingPurchases() {
    if (!billingClient.isReady) return
    val params =
      QueryPurchasesParams.newBuilder()
        .setProductType(BillingClient.ProductType.INAPP)
        .build()
    val result = billingClient.queryPurchasesAsync(params)
    if (result.billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
      var hasActiveRemoveAds = false
      for (purchase in result.purchasesList) {
        if (
          purchase.products.contains(PRODUCT_ID_REMOVE_ADS) &&
            purchase.purchaseState == Purchase.PurchaseState.PURCHASED
        ) {
          hasActiveRemoveAds = true
          acknowledgeIfNeeded(purchase)
        }
      }
      if (hasActiveRemoveAds) {
        repository.setAdFree(true)
      }
    }
  }

  fun launchRemoveAdsPurchase(activity: Activity) {
    if (!billingClient.isReady) {
      startConnection()
      _billingState.update {
        it.copy(statusMessage = "Connecting to Google Play Billing. Please try again.")
      }
      return
    }

    val details = removeAdsProductDetails
    if (details == null) {
      queryProductDetails()
      _billingState.update {
        it.copy(
          statusMessage =
            "Product '$PRODUCT_ID_REMOVE_ADS' is not available yet. Configure it in Google Play Console and test via Internal Testing."
        )
      }
      return
    }

    val offerDetails = resolveOfferDetails(details)
    val productDetailsParamsBuilder =
      BillingFlowParams.ProductDetailsParams.newBuilder()
        .setProductDetails(details)
    val offerToken = offerDetails?.offerToken
    if (!offerToken.isNullOrBlank()) {
      productDetailsParamsBuilder.setOfferToken(offerToken)
    }
    val productDetailsParams = productDetailsParamsBuilder.build()
    val flowParams =
      BillingFlowParams.newBuilder()
        .setProductDetailsParamsList(listOf(productDetailsParams))
        .build()

    _billingState.update { it.copy(isPurchasing = true, statusMessage = null) }
    val launchResult = billingClient.launchBillingFlow(activity, flowParams)
    if (launchResult.responseCode != BillingClient.BillingResponseCode.OK) {
      _billingState.update {
        it.copy(isPurchasing = false, statusMessage = launchResult.debugMessage)
      }
    }
  }

  fun restorePurchases() {
    if (!billingClient.isReady) {
      startConnection()
      _billingState.update { it.copy(statusMessage = "Connecting to Play Store to restore...") }
      return
    }
    scope.launch {
      queryAndProcessExistingPurchases()
      _billingState.update { it.copy(statusMessage = "Purchase history checked.") }
    }
  }

  override fun onPurchasesUpdated(
    billingResult: BillingResult,
    purchases: MutableList<Purchase>?,
  ) {
    _billingState.update { it.copy(isPurchasing = false) }
    when (billingResult.responseCode) {
      BillingClient.BillingResponseCode.OK -> {
        if (purchases != null) {
          scope.launch {
            for (purchase in purchases) {
              handlePurchase(purchase)
            }
          }
        }
      }
      BillingClient.BillingResponseCode.USER_CANCELED -> {
        _billingState.update { it.copy(statusMessage = "Purchase canceled.") }
      }
      BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> {
        scope.launch {
          queryAndProcessExistingPurchases()
          _billingState.update { it.copy(statusMessage = "Ad-free Pro restored!") }
        }
      }
      else -> {
        _billingState.update {
          it.copy(statusMessage = billingResult.debugMessage.ifBlank { "Purchase failed." })
        }
      }
    }
  }

  private suspend fun handlePurchase(purchase: Purchase) {
    if (!purchase.products.contains(PRODUCT_ID_REMOVE_ADS)) return
    when (purchase.purchaseState) {
      Purchase.PurchaseState.PURCHASED -> {
        acknowledgeIfNeeded(purchase)
        repository.setAdFree(true)
        _billingState.update { it.copy(statusMessage = "Ads removed! Enjoy Folio PDF Pro.") }
      }
      Purchase.PurchaseState.PENDING -> {
        _billingState.update {
          it.copy(statusMessage = "Purchase pending. Ads will be removed once payment clears.")
        }
      }
    }
  }

  private suspend fun acknowledgeIfNeeded(purchase: Purchase) {
    if (!purchase.isAcknowledged) {
      val ackParams =
        AcknowledgePurchaseParams.newBuilder()
          .setPurchaseToken(purchase.purchaseToken)
          .build()
      billingClient.acknowledgePurchase(ackParams)
    }
  }

  fun consumeStatusMessage() {
    _billingState.update { it.copy(statusMessage = null) }
  }
}

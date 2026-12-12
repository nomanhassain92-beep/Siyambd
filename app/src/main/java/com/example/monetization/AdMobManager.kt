package com.example.monetization

import android.app.Activity
import android.content.Context
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class RewardedAdUiState(
  val isAdReady: Boolean = false,
  val isLoading: Boolean = false,
  val lastError: String? = null,
)

object AdMobManager {
  const val TEST_REWARDED_AD_UNIT_ID = "ca-app-pub-3940256099942544/5224354917"

  @Volatile private var sdkInitialized = false
  private var rewardedAd: RewardedAd? = null

  private val _adState = MutableStateFlow(RewardedAdUiState())
  val adState: StateFlow<RewardedAdUiState> = _adState.asStateFlow()

  fun initialize(context: Context) {
    if (!sdkInitialized) {
      synchronized(this) {
        if (!sdkInitialized) {
          sdkInitialized = true
          MobileAds.initialize(context.applicationContext) {
            loadRewardedAd(context.applicationContext)
          }
        }
      }
    } else if (rewardedAd == null && !_adState.value.isLoading) {
      loadRewardedAd(context.applicationContext)
    }
  }

  fun loadRewardedAd(context: Context) {
    if (_adState.value.isLoading || rewardedAd != null) return
    _adState.update { it.copy(isLoading = true, lastError = null) }

    val adRequest = AdRequest.Builder().build()
    RewardedAd.load(
      context.applicationContext,
      TEST_REWARDED_AD_UNIT_ID,
      adRequest,
      object : RewardedAdLoadCallback() {
        override fun onAdLoaded(ad: RewardedAd) {
          rewardedAd = ad
          _adState.update {
            it.copy(isAdReady = true, isLoading = false, lastError = null)
          }
        }

        override fun onAdFailedToLoad(loadAdError: LoadAdError) {
          rewardedAd = null
          _adState.update {
            it.copy(
              isAdReady = false,
              isLoading = false,
              lastError = loadAdError.message,
            )
          }
        }
      },
    )
  }

  fun showRewardedAd(
    activity: Activity,
    onRewardEarned: () -> Unit,
    onUnavailable: (String) -> Unit,
    onDismissedWithoutReward: () -> Unit = {},
  ) {
    val ad = rewardedAd
    if (ad == null) {
      loadRewardedAd(activity)
      onUnavailable("Test rewarded ad is still loading. Try again in a moment.")
      return
    }

    var earned = false
    ad.fullScreenContentCallback =
      object : FullScreenContentCallback() {
        override fun onAdShowedFullScreenContent() {
          rewardedAd = null
          _adState.update { it.copy(isAdReady = false) }
        }

        override fun onAdFailedToShowFullScreenContent(adError: AdError) {
          rewardedAd = null
          _adState.update { it.copy(isAdReady = false, lastError = adError.message) }
          loadRewardedAd(activity)
          onUnavailable("Could not display ad: ${adError.message}")
        }

        override fun onAdDismissedFullScreenContent() {
          loadRewardedAd(activity)
          if (!earned) {
            onDismissedWithoutReward()
          }
        }
      }

    ad.show(activity) { _ ->
      earned = true
      onRewardEarned()
    }
  }
}

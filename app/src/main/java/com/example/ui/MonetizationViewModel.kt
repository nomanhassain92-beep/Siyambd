package com.example.ui

import android.app.Activity
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.WorkspaceRepository
import com.example.monetization.AdMobManager
import com.example.monetization.BillingManager
import com.example.monetization.BillingUiState
import com.example.monetization.RewardedAdUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MonetizationViewModel(application: Application) : AndroidViewModel(application) {
  private val repository = WorkspaceRepository(application.applicationContext)
  private val billingManager = BillingManager(application.applicationContext)

  val isAdFree: StateFlow<Boolean> =
    repository.isAdFreeFlow.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

  val exportPasses: StateFlow<Int> =
    repository.exportPassesFlow.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

  val adState: StateFlow<RewardedAdUiState> = AdMobManager.adState
  val billingState: StateFlow<BillingUiState> = billingManager.billingState

  private val _feedbackMessage = MutableStateFlow<String?>(null)
  val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

  init {
    AdMobManager.initialize(application.applicationContext)
    billingManager.startConnection()
  }

  fun preloadRewardedAd() {
    AdMobManager.loadRewardedAd(getApplication())
  }

  fun watchRewardedAd(
    activity: Activity,
    onRewardGranted: () -> Unit = {},
  ) {
    AdMobManager.showRewardedAd(
      activity = activity,
      onRewardEarned = {
        viewModelScope.launch {
          repository.addExportPasses(1)
          _feedbackMessage.value = "Reward earned! +1 PDF export unlocked."
          onRewardGranted()
        }
      },
      onUnavailable = { reason ->
        _feedbackMessage.value = reason
      },
      onDismissedWithoutReward = {
        _feedbackMessage.value = "Watch the full ad to earn an export pass."
      },
    )
  }

  fun tryConsumeExportPass(): Boolean {
    if (isAdFree.value) return true
    if (exportPasses.value > 0) {
      viewModelScope.launch { repository.consumeExportPass() }
      return true
    }
    return false
  }

  fun buyRemoveAds(activity: Activity) {
    billingManager.launchRemoveAdsPurchase(activity)
  }

  fun restorePurchases() {
    billingManager.restorePurchases()
  }

  fun consumeMessages() {
    _feedbackMessage.value = null
    billingManager.consumeStatusMessage()
  }
}

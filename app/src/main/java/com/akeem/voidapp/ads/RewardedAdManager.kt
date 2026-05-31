package com.akeem.voidapp.ads

import android.app.Activity
import android.content.Context
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.OnUserEarnedRewardListener
import com.google.android.gms.ads.rewarded.RewardItem
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update

data class RewardedAdUiState(
    val isLoading: Boolean = false,
    val isAdReady: Boolean = false,
    val isShowing: Boolean = false,
    val lastErrorMessage: String? = null,
)

class RewardedAdManager(context: Context) {
    private val appContext = context.applicationContext
    private var rewardedAd: RewardedAd? = null

    private val mutableState = MutableStateFlow(RewardedAdUiState())
    val state: StateFlow<RewardedAdUiState> = mutableState
    fun loadRewardedAd(force: Boolean = false) {
        val current = mutableState.value
        if (!force && (current.isLoading || rewardedAd != null)) return

        mutableState.update {
            it.copy(isLoading = true, isAdReady = false, lastErrorMessage = null)
        }

        RewardedAd.load(
            appContext,
            REWARDED_AD_UNIT_ID,
            AdRequest.Builder().build(),
            object : RewardedAdLoadCallback() {
                override fun onAdLoaded(ad: RewardedAd) {
                    rewardedAd = ad
                    mutableState.update {
                        it.copy(isLoading = false, isAdReady = true, lastErrorMessage = null)
                    }
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    rewardedAd = null
                    mutableState.update {
                        it.copy(
                            isLoading = false,
                            isAdReady = false,
                            lastErrorMessage = error.message.ifBlank { "Reward ad is not available right now." },
                        )
                    }
                }
            },
        )
    }

    fun showRewardedAd(
        activity: Activity,
        onRewardEarned: (RewardItem) -> Unit,
        onAdClosed: () -> Unit,
        onFailure: (Throwable) -> Unit,
    ) {
        if (mutableState.value.isShowing) {
            onFailure(IllegalStateException("An ad is already open."))
            return
        }

        val ad = rewardedAd
        if (ad == null) {
            loadRewardedAd(force = true)
            onFailure(IllegalStateException("The reward ad is still preparing. Please try again in a moment."))
            return
        }

        mutableState.update { it.copy(isShowing = true, lastErrorMessage = null) }
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                disposeShownAd()
                onAdClosed()
            }

            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                val throwable = IllegalStateException(error.message)
                mutableState.update {
                    it.copy(lastErrorMessage = error.message.ifBlank { "Reward ad could not be shown." })
                }
                disposeShownAd()
                onFailure(throwable)
            }
        }

        ad.show(
            activity,
            OnUserEarnedRewardListener { reward ->
                onRewardEarned(reward)
            },
        )
    }

    private fun disposeShownAd() {
        rewardedAd = null
        mutableState.update { it.copy(isShowing = false, isAdReady = false) }
        loadRewardedAd(force = true)
    }

    private companion object {
        // TODO(AdMob): Replace this Google rewarded test ad unit with Void's production Android rewarded unit.
        const val REWARDED_AD_UNIT_ID = "ca-app-pub-3940256099942544/5224354917"
    }
}
